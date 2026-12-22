package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.engine.DateHelper
import com.example.data.engine.OperationType
import com.example.data.engine.ProgressionEngine
import com.example.data.engine.handleFirestoreError
import com.example.data.model.AccentKey
import com.example.data.model.AuditEvent
import com.example.data.model.Category
import com.example.data.model.DEFAULT_CATEGORIES
import com.example.data.model.DashboardSection
import com.example.data.model.OccurrenceStatus
import com.example.data.model.QuestPriority
import com.example.data.model.RecurrenceType
import com.example.data.model.TaskDefinition
import com.example.data.model.TaskOccurrence
import com.example.data.model.ThemeMode
import com.example.data.model.UnlockedAchievement
import com.example.data.model.UserProfile
import com.example.data.model.XpTransaction
import com.example.data.model.XpTxType
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONObject
import java.util.UUID

data class CompletionResult(
    val xpDelta: Long,
    val prevGlobalLevel: Long,
    val newGlobalLevel: Long,
    val prevCategoryLevel: Long,
    val newCategoryLevel: Long,
    val categoryName: String
)

data class SettlementSummary(
    val settledDays: Int,
    val missedCount: Int,
    val generatedOccurrences: Int,
    val totalPenaltyXp: Long
)

class SideQuestRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUid: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing SideQuest cloud data.")
        if (expectedUid != null) {
            check(uid == expectedUid) { "Signed-in user changed; refusing cross-user operation." }
        }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)
    private fun categoriesCol(uid: String) = userDoc(uid).collection("categories")
    private fun tasksCol(uid: String) = userDoc(uid).collection("tasks")
    private fun occurrencesCol(uid: String) = userDoc(uid).collection("occurrences")
    private fun txCol(uid: String) = userDoc(uid).collection("xpTransactions")
    private fun achievementsCol(uid: String) = userDoc(uid).collection("unlockedAchievements")
    private fun auditCol(uid: String) = userDoc(uid).collection("auditEvents")

    private fun <T> Flow<T>.logFirestoreErrors(uid: String, op: OperationType, path: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val ex = firestoreError ?: (error as? Exception)
            if (ex != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(ex, op, path)
            }
            throw error
        }

    fun observeProfile(uid: String): Flow<UserProfile?> = flow {
        requireUserId(uid)
        emitAll(
            userDoc(uid).snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .logFirestoreErrors(uid, OperationType.GET, "users/$uid")
        )
    }

    fun observeCategories(uid: String): Flow<List<Category>> = flow {
        requireUserId(uid)
        emitAll(
            categoriesCol(uid).snapshots()
                .map { snap ->
                    snap.toObjects(Category::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name.lowercase() }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "users/$uid/categories")
        )
    }

    fun observeTasks(uid: String): Flow<List<TaskDefinition>> = flow {
        requireUserId(uid)
        emitAll(
            tasksCol(uid).snapshots()
                .map { snap ->
                    snap.toObjects(TaskDefinition::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.LIST, "users/$uid/tasks")
        )
    }

    fun observeOccurrences(uid: String): Flow<List<TaskOccurrence>> = flow {
        requireUserId(uid)
        emitAll(
            occurrencesCol(uid).snapshots()
                .map { snap ->
                    snap.toObjects(TaskOccurrence::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.LIST, "users/$uid/occurrences")
        )
    }

    fun observeTransactions(uid: String): Flow<List<XpTransaction>> = flow {
        requireUserId(uid)
        emitAll(
            txCol(uid).snapshots()
                .map { snap ->
                    snap.toObjects(XpTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.LIST, "users/$uid/xpTransactions")
        )
    }

    fun observeUnlockedAchievements(uid: String): Flow<List<UnlockedAchievement>> = flow {
        requireUserId(uid)
        emitAll(
            achievementsCol(uid).snapshots()
                .map { snap ->
                    snap.toObjects(UnlockedAchievement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.LIST, "users/$uid/unlockedAchievements")
        )
    }

    suspend fun ensureUserDocumentExists(uid: String, defaultDisplayName: String): Result<UserProfile?> = try {
        requireUserId(uid)
        val ref = userDoc(uid)
        val snap = ref.get().await()
        if (!snap.exists()) {
            val cleanName = defaultDisplayName.ifBlank { "Adventurer" }.take(50)
            val cleanHandle = cleanName.lowercase().replace(Regex("[^a-z0-9_]"), "").take(20).ifBlank { "traveler" }
            val payload = mapOf(
                "userId" to uid,
                "username" to cleanHandle,
                "displayName" to cleanName,
                "bio" to "",
                "photoUrl" to "crest_default",
                "selectedTitle" to "Initiate",
                "globalXp" to 0L,
                "globalLevel" to 1L,
                "onboardingCompleted" to false,
                "tosAcceptedVersion" to "",
                "tosAcceptedAtMillis" to 0L,
                "themeMode" to ThemeMode.DARK.name,
                "accentKey" to AccentKey.QUEST_GOLD.name,
                "soundEnabled" to true,
                "soundVolume" to 0.7,
                "animationsEnabled" to true,
                "notificationsEnabled" to false,
                "taskRemindersEnabled" to true,
                "morningSummaryEnabled" to true,
                "weeklySummaryEnabled" to true,
                "morningSummaryHour" to 8L,
                "morningSummaryMinute" to 0L,
                "dashboardOrder" to DashboardSection.DEFAULT_ORDER.map { it.name },
                "lastSettledDate" to DateHelper.todayKey(),
                "effectiveTimeZone" to DateHelper.currentTimeZoneId(),
                "deletionRequestedAtMillis" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            val refreshed = ref.get().await()
            Result.success(refreshed.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE))
        } else {
            Result.success(snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE))
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "users/$uid")
        Result.failure(e)
    }

    suspend fun completeOnboarding(
        uid: String,
        username: String,
        displayName: String,
        bio: String,
        photoUrl: String,
        themeMode: ThemeMode,
        accentKey: AccentKey,
        soundEnabled: Boolean,
        animationsEnabled: Boolean,
        morningHour: Int,
        morningMinute: Int,
        selectedDefaultCategoryIds: Set<String>
    ): Result<Unit> = try {
        requireUserId(uid)
        val batch = db.batch()
        val safeDisplay = displayName.trim().ifBlank { "Adventurer" }.take(50)
        val safeUser = username.trim().ifBlank { "traveler" }.take(30)
        batch.update(
            userDoc(uid),
            mapOf(
                "username" to safeUser,
                "displayName" to safeDisplay,
                "bio" to bio.trim().take(240),
                "photoUrl" to photoUrl.take(500),
                "themeMode" to themeMode.name,
                "accentKey" to accentKey.name,
                "soundEnabled" to soundEnabled,
                "animationsEnabled" to animationsEnabled,
                "morningSummaryHour" to morningHour.coerceIn(0, 23).toLong(),
                "morningSummaryMinute" to morningMinute.coerceIn(0, 59).toLong(),
                "tosAcceptedVersion" to "1.0",
                "tosAcceptedAtMillis" to System.currentTimeMillis(),
                "onboardingCompleted" to true,
                "lastSettledDate" to DateHelper.todayKey(),
                "effectiveTimeZone" to DateHelper.currentTimeZoneId(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        val chosenTemplates = DEFAULT_CATEGORIES.filter { it.id in selectedDefaultCategoryIds }
            .ifEmpty { listOf(DEFAULT_CATEGORIES.first()) }
        chosenTemplates.forEach { tpl ->
            val ref = categoriesCol(uid).document(tpl.id)
            batch.set(
                ref,
                mapOf(
                    "userId" to uid,
                    "name" to tpl.name,
                    "description" to tpl.description,
                    "colorHex" to tpl.colorHex,
                    "iconKey" to tpl.iconKey,
                    "categoryXp" to 0L,
                    "categoryLevel" to 1L,
                    "archived" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            )
        }
        val auditRef = auditCol(uid).document("onb_${System.currentTimeMillis()}")
        batch.set(
            auditRef,
            mapOf(
                "userId" to uid,
                "eventType" to "ONBOARDING_COMPLETED",
                "detail" to "ToS v1.0 accepted; ${chosenTemplates.size} categories created",
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/$uid")
        Result.failure(e)
    }

    suspend fun updateProfileFields(uid: String, fields: Map<String, Any>): Result<Unit> = try {
        requireUserId(uid)
        val payload = fields.toMutableMap().apply {
            remove("userId")
            remove("createdAt")
            remove("id")
            put("updatedAt", FieldValue.serverTimestamp())
        }
        userDoc(uid).update(payload).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
        Result.failure(e)
    }

    // --- Categories ---

    suspend fun createCategory(
        uid: String,
        name: String,
        description: String,
        colorHex: String,
        iconKey: String
    ): Result<String> = try {
        requireUserId(uid)
        val trimmed = name.trim()
        require(trimmed.isNotEmpty() && trimmed.length <= 40) { "Category name must be 1–40 characters." }
        val catId = "cat_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val payload = mapOf(
            "userId" to uid,
            "name" to trimmed,
            "description" to description.trim().take(200),
            "colorHex" to normalizeHex(colorHex),
            "iconKey" to iconKey.ifBlank { "star" }.take(30),
            "categoryXp" to 0L,
            "categoryLevel" to 1L,
            "archived" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        categoriesCol(uid).document(catId).set(payload).await()
        Result.success(catId)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "users/$uid/categories")
        Result.failure(e)
    }

    suspend fun updateCategory(
        uid: String,
        categoryId: String,
        name: String,
        description: String,
        colorHex: String,
        iconKey: String
    ): Result<Unit> = try {
        requireUserId(uid)
        val trimmed = name.trim()
        require(trimmed.isNotEmpty() && trimmed.length <= 40) { "Category name must be 1–40 characters." }
        categoriesCol(uid).document(categoryId).update(
            mapOf(
                "name" to trimmed,
                "description" to description.trim().take(200),
                "colorHex" to normalizeHex(colorHex),
                "iconKey" to iconKey.ifBlank { "star" }.take(30),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/$uid/categories/$categoryId")
        Result.failure(e)
    }

    suspend fun setCategoryArchived(uid: String, categoryId: String, archived: Boolean): Result<Unit> = try {
        requireUserId(uid)
        categoriesCol(uid).document(categoryId).update(
            mapOf(
                "archived" to archived,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/$uid/categories/$categoryId")
        Result.failure(e)
    }

    /**
     * PRD Section 7.4: Delete category removes associated active tasks, history, and category XP/level,
     * while preserving previously accumulated global XP and already unlocked achievements.
     */
    suspend fun deleteCategoryCascade(uid: String, categoryId: String): Result<Unit> = try {
        requireUserId(uid)
        val tasksSnap = tasksCol(uid).whereEqualTo("categoryId", categoryId).get().await()
        val occSnap = occurrencesCol(uid).whereEqualTo("categoryId", categoryId).get().await()
        val refs = buildList {
            add(categoriesCol(uid).document(categoryId))
            addAll(tasksSnap.documents.map { it.reference })
            addAll(occSnap.documents.map { it.reference })
        }
        refs.chunked(400).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { batch.delete(it) }
            batch.commit().await()
        }
        auditCol(uid).document("catdel_${System.currentTimeMillis()}").set(
            mapOf(
                "userId" to uid,
                "eventType" to "CATEGORY_DELETED",
                "detail" to "Removed category $categoryId (${tasksSnap.size()} tasks, ${occSnap.size()} occurrences); global XP preserved",
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "users/$uid/categories/$categoryId")
        Result.failure(e)
    }

    // --- Tasks & Occurrences ---

    suspend fun createTask(
        uid: String,
        title: String,
        description: String,
        notes: String,
        categoryId: String,
        priority: QuestPriority,
        assignedDate: String,
        deadlineTime: String,
        recurring: Boolean,
        recurrenceType: RecurrenceType,
        recurrenceDays: List<Long>,
        recurrenceIntervalDays: Long,
        recurrenceCustomDates: List<String>,
        recurrenceEndDate: String
    ): Result<String> = try {
        requireUserId(uid)
        val cleanTitle = title.trim()
        require(cleanTitle.isNotEmpty() && cleanTitle.length <= 120) { "Title must be 1–120 characters." }
        require(categoryId.isNotBlank()) { "Please select a category." }
        val taskId = "tsk_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val effectiveRecType = if (recurring) recurrenceType else RecurrenceType.NONE
        val safeDate = if (assignedDate.length == 10) assignedDate else DateHelper.todayKey()
        val taskDef = TaskDefinition(
            id = taskId,
            userId = uid,
            title = cleanTitle,
            description = description.trim().take(500),
            notes = notes.trim().take(500),
            categoryId = categoryId,
            priority = priority.name,
            xpValue = priority.xpReward,
            assignedDate = safeDate,
            deadlineTime = deadlineTime.trim().take(10),
            recurring = recurring,
            recurrenceType = effectiveRecType.name,
            recurrenceDays = recurrenceDays.take(7),
            recurrenceIntervalDays = recurrenceIntervalDays.coerceIn(1L, 365L),
            recurrenceCustomDates = recurrenceCustomDates.take(31),
            recurrenceEndDate = recurrenceEndDate.trim().take(10),
            recurrencePaused = false,
            recurrenceRestartDate = "",
            active = true
        )

        val batch = db.batch()
        batch.set(
            tasksCol(uid).document(taskId),
            mapOf(
                "userId" to uid,
                "title" to taskDef.title,
                "description" to taskDef.description,
                "notes" to taskDef.notes,
                "categoryId" to taskDef.categoryId,
                "priority" to taskDef.priority,
                "xpValue" to taskDef.xpValue,
                "assignedDate" to taskDef.assignedDate,
                "deadlineTime" to taskDef.deadlineTime,
                "recurring" to taskDef.recurring,
                "recurrenceType" to taskDef.recurrenceType,
                "recurrenceDays" to taskDef.recurrenceDays,
                "recurrenceIntervalDays" to taskDef.recurrenceIntervalDays,
                "recurrenceCustomDates" to taskDef.recurrenceCustomDates,
                "recurrenceEndDate" to taskDef.recurrenceEndDate,
                "recurrencePaused" to false,
                "recurrenceRestartDate" to "",
                "active" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        val today = DateHelper.todayKey()
        val createInitialOccurrence = !recurring ||
            ProgressionEngine.shouldGenerateOnDate(taskDef, safeDate) ||
            safeDate == today
        if (createInitialOccurrence) {
            val occDate = if (recurring && !ProgressionEngine.shouldGenerateOnDate(taskDef, safeDate)) today else safeDate
            if (!recurring || ProgressionEngine.shouldGenerateOnDate(taskDef, occDate)) {
                val occId = "${taskId}_${occDate}"
                batch.set(
                    occurrencesCol(uid).document(occId),
                    mapOf(
                        "userId" to uid,
                        "taskId" to taskId,
                        "title" to taskDef.title,
                        "description" to taskDef.description,
                        "notes" to taskDef.notes,
                        "categoryId" to taskDef.categoryId,
                        "priority" to taskDef.priority,
                        "xpValue" to taskDef.xpValue,
                        "scheduledDate" to occDate,
                        "originalDate" to occDate,
                        "deadlineTime" to taskDef.deadlineTime,
                        "recurring" to taskDef.recurring,
                        "status" to OccurrenceStatus.PENDING.name,
                        "awardedXp" to 0L,
                        "completedAtMillis" to 0L,
                        "settledAtMillis" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        }
        batch.commit().await()
        Result.success(taskId)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "users/$uid/tasks")
        Result.failure(e)
    }

    /**
     * PRD Section 6.4 Editing Rules:
     * - Title/Description/Notes editable while incomplete (locked when completed)
     * - Category, assignedDate, deadlineTime ALWAYS locked
     * - Priority editable even after completion -> reverses original reward & applies new reward atomically!
     */
    suspend fun updateOccurrenceDetails(
        uid: String,
        occurrence: TaskOccurrence,
        newTitle: String,
        newDescription: String,
        newNotes: String,
        newPriority: QuestPriority
    ): Result<CompletionResult?> = try {
        requireUserId(uid)
        val status = OccurrenceStatus.fromRaw(occurrence.status)
        if (status == OccurrenceStatus.MISSED || status == OccurrenceStatus.DELETED) {
            return Result.failure(IllegalStateException("Historical settled tasks cannot be edited."))
        }

        if (status == OccurrenceStatus.PENDING) {
            val cleanTitle = newTitle.trim()
            require(cleanTitle.isNotEmpty() && cleanTitle.length <= 120) { "Title must be 1–120 characters." }
            val batch = db.batch()
            batch.update(
                occurrencesCol(uid).document(occurrence.id),
                mapOf(
                    "title" to cleanTitle,
                    "description" to newDescription.trim().take(500),
                    "notes" to newNotes.trim().take(500),
                    "priority" to newPriority.name,
                    "xpValue" to newPriority.xpReward,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            // Keep one-time definition synced too
            if (!occurrence.recurring) {
                batch.update(
                    tasksCol(uid).document(occurrence.taskId),
                    mapOf(
                        "title" to cleanTitle,
                        "description" to newDescription.trim().take(500),
                        "notes" to newNotes.trim().take(500),
                        "priority" to newPriority.name,
                        "xpValue" to newPriority.xpReward,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(null)
        } else {
            // COMPLETED: ONLY priority & XP recalculation allowed!
            val oldPriority = QuestPriority.fromRaw(occurrence.priority)
            if (oldPriority == newPriority) {
                return Result.success(null)
            }
            val result = db.runTransaction { tx ->
                val occRef = occurrencesCol(uid).document(occurrence.id)
                val userRef = userDoc(uid)
                val catRef = categoriesCol(uid).document(occurrence.categoryId)

                val occSnap = tx.get(occRef)
                val userSnap = tx.get(userRef)
                val catSnap = tx.get(catRef)

                if (!occSnap.exists() || occSnap.getString("status") != OccurrenceStatus.COMPLETED.name) {
                    throw IllegalStateException("Occurrence is no longer completed.")
                }
                val prevAwarded = occSnap.getLong("awardedXp") ?: oldPriority.xpReward
                val newReward = newPriority.xpReward
                val netDiff = newReward - prevAwarded

                val prevGlobalXp = userSnap.getLong("globalXp") ?: 0L
                val prevGlobalLevel = ProgressionEngine.levelFromXp(prevGlobalXp)
                val nextGlobalXp = (prevGlobalXp + netDiff).coerceAtLeast(0L)
                val nextGlobalLevel = ProgressionEngine.levelFromXp(nextGlobalXp)

                val prevCatXp = if (catSnap.exists()) catSnap.getLong("categoryXp") ?: 0L else 0L
                val prevCatLevel = ProgressionEngine.levelFromXp(prevCatXp)
                val nextCatXp = (prevCatXp + netDiff).coerceAtLeast(0L)
                val nextCatLevel = ProgressionEngine.levelFromXp(nextCatXp)
                val catName = if (catSnap.exists()) catSnap.getString("name") ?: "Category" else "Category"

                val stamp = System.currentTimeMillis()
                val revTxId = "rev_${occurrence.id}_$stamp"
                val newTxId = "recalc_${occurrence.id}_$stamp"

                tx.update(
                    occRef,
                    mapOf(
                        "priority" to newPriority.name,
                        "xpValue" to newReward,
                        "awardedXp" to newReward,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    userRef,
                    mapOf(
                        "globalXp" to nextGlobalXp,
                        "globalLevel" to nextGlobalLevel,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (catSnap.exists()) {
                    tx.update(
                        catRef,
                        mapOf(
                            "categoryXp" to nextCatXp,
                            "categoryLevel" to nextCatLevel,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                tx.set(
                    txCol(uid).document(revTxId),
                    mapOf(
                        "userId" to uid,
                        "occurrenceId" to occurrence.id,
                        "taskId" to occurrence.taskId,
                        "categoryId" to occurrence.categoryId,
                        "txType" to XpTxType.COMPLETION_REVERSAL.name,
                        "deltaXp" to (-prevAwarded).coerceIn(-150L, 150L),
                        "dateKey" to occurrence.scheduledDate,
                        "description" to "Reversed ${oldPriority.displayName} XP on ${occurrence.title}".take(200),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    txCol(uid).document(newTxId),
                    mapOf(
                        "userId" to uid,
                        "occurrenceId" to occurrence.id,
                        "taskId" to occurrence.taskId,
                        "categoryId" to occurrence.categoryId,
                        "txType" to XpTxType.PRIORITY_RECALCULATION.name,
                        "deltaXp" to newReward.coerceIn(-150L, 150L),
                        "dateKey" to occurrence.scheduledDate,
                        "description" to "Applied ${newPriority.displayName} XP on ${occurrence.title}".take(200),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                CompletionResult(
                    xpDelta = netDiff,
                    prevGlobalLevel = prevGlobalLevel,
                    newGlobalLevel = nextGlobalLevel,
                    prevCategoryLevel = prevCatLevel,
                    newCategoryLevel = nextCatLevel,
                    categoryName = catName
                )
            }.await()
            Result.success(result)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/$uid/occurrences/${occurrence.id}")
        Result.failure(e)
    }

    /**
     * Atomic idempotent task completion transaction.
     * Prevents duplicate XP rewards even on repeated rapid taps or offline reconnect.
     */
    suspend fun completeOccurrence(uid: String, occurrenceId: String): Result<CompletionResult> = try {
        requireUserId(uid)
        val result = db.runTransaction { tx ->
            val occRef = occurrencesCol(uid).document(occurrenceId)
            val txRef = txCol(uid).document("reward_$occurrenceId")
            val userRef = userDoc(uid)

            val occSnap = tx.get(occRef)
            val existingTx = tx.get(txRef)
            val userSnap = tx.get(userRef)

            if (!occSnap.exists()) throw IllegalStateException("Quest occurrence not found.")
            if (occSnap.getString("status") == OccurrenceStatus.COMPLETED.name || existingTx.exists()) {
                throw IllegalStateException("This quest has already been completed.")
            }
            if (occSnap.getString("status") != OccurrenceStatus.PENDING.name) {
                throw IllegalStateException("Only pending quests can be completed.")
            }

            val categoryId = occSnap.getString("categoryId") ?: ""
            val catRef = if (categoryId.isNotBlank()) categoriesCol(uid).document(categoryId) else null
            val catSnap = if (catRef != null) tx.get(catRef) else null

            val priority = QuestPriority.fromRaw(occSnap.getString("priority"))
            val rewardXp = priority.xpReward
            val taskId = occSnap.getString("taskId") ?: ""
            val title = occSnap.getString("title") ?: "Quest"
            val dateKey = occSnap.getString("scheduledDate") ?: DateHelper.todayKey()

            val prevGlobalXp = userSnap.getLong("globalXp") ?: 0L
            val prevGlobalLevel = ProgressionEngine.levelFromXp(prevGlobalXp)
            val nextGlobalXp = (prevGlobalXp + rewardXp).coerceAtLeast(0L)
            val nextGlobalLevel = ProgressionEngine.levelFromXp(nextGlobalXp)

            val prevCatXp = if (catSnap != null && catSnap.exists()) catSnap.getLong("categoryXp") ?: 0L else 0L
            val prevCatLevel = ProgressionEngine.levelFromXp(prevCatXp)
            val nextCatXp = (prevCatXp + rewardXp).coerceAtLeast(0L)
            val nextCatLevel = ProgressionEngine.levelFromXp(nextCatXp)
            val catName = if (catSnap != null && catSnap.exists()) catSnap.getString("name") ?: "Category" else "Category"

            tx.update(
                occRef,
                mapOf(
                    "status" to OccurrenceStatus.COMPLETED.name,
                    "awardedXp" to rewardXp,
                    "completedAtMillis" to System.currentTimeMillis(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            tx.set(
                txRef,
                mapOf(
                    "userId" to uid,
                    "occurrenceId" to occurrenceId,
                    "taskId" to taskId,
                    "categoryId" to categoryId,
                    "txType" to XpTxType.COMPLETION_REWARD.name,
                    "deltaXp" to rewardXp,
                    "dateKey" to dateKey,
                    "description" to "Completed: $title".take(200),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            tx.update(
                userRef,
                mapOf(
                    "globalXp" to nextGlobalXp,
                    "globalLevel" to nextGlobalLevel,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (catRef != null && catSnap != null && catSnap.exists()) {
                tx.update(
                    catRef,
                    mapOf(
                        "categoryXp" to nextCatXp,
                        "categoryLevel" to nextCatLevel,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            CompletionResult(
                xpDelta = rewardXp,
                prevGlobalLevel = prevGlobalLevel,
                newGlobalLevel = nextGlobalLevel,
                prevCategoryLevel = prevCatLevel,
                newCategoryLevel = nextCatLevel,
                categoryName = catName
            )
        }.await()
        Result.success(result)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/$uid/occurrences/$occurrenceId")
        Result.failure(e)
    }

    suspend fun rescheduleOccurrence(uid: String, occurrenceId: String, newDateKey: String): Result<Unit> = try {
        requireUserId(uid)
        require(newDateKey.length == 10) { "Invalid target date." }
        occurrencesCol(uid).document(occurrenceId).update(
            mapOf(
                "scheduledDate" to newDateKey,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/$uid/occurrences/$occurrenceId")
        Result.failure(e)
    }

    suspend fun deleteOccurrenceOnly(uid: String, occurrence: TaskOccurrence): Result<Unit> = try {
        requireUserId(uid)
        val batch = db.batch()
        if (occurrence.status == OccurrenceStatus.PENDING.name) {
            batch.update(
                occurrencesCol(uid).document(occurrence.id),
                mapOf(
                    "status" to OccurrenceStatus.DELETED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        } else {
            batch.delete(occurrencesCol(uid).document(occurrence.id))
        }
        if (!occurrence.recurring) {
            batch.update(
                tasksCol(uid).document(occurrence.taskId),
                mapOf(
                    "active" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "users/$uid/occurrences/${occurrence.id}")
        Result.failure(e)
    }

    suspend fun deleteRecurringTaskSeries(uid: String, taskId: String): Result<Unit> = try {
        requireUserId(uid)
        val pendingSnap = occurrencesCol(uid)
            .whereEqualTo("taskId", taskId)
            .get().await()
        val batch = db.batch()
        batch.update(
            tasksCol(uid).document(taskId),
            mapOf("active" to false, "updatedAt" to FieldValue.serverTimestamp())
        )
        pendingSnap.documents.forEach { doc ->
            if (doc.getString("status") == OccurrenceStatus.PENDING.name) {
                batch.update(
                    doc.reference,
                    mapOf("status" to OccurrenceStatus.DELETED.name, "updatedAt" to FieldValue.serverTimestamp())
                )
            }
        }
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "users/$uid/tasks/$taskId")
        Result.failure(e)
    }

    suspend fun updateRecurringSchedule(
        uid: String,
        taskId: String,
        paused: Boolean,
        restartDate: String,
        recurrenceType: RecurrenceType,
        recurrenceDays: List<Long>,
        recurrenceIntervalDays: Long,
        recurrenceEndDate: String
    ): Result<Unit> = try {
        requireUserId(uid)
        tasksCol(uid).document(taskId).update(
            mapOf(
                "recurrencePaused" to paused,
                "recurrenceRestartDate" to restartDate.take(10),
                "recurrenceType" to recurrenceType.name,
                "recurrenceDays" to recurrenceDays.take(7),
                "recurrenceIntervalDays" to recurrenceIntervalDays.coerceIn(1L, 365L),
                "recurrenceEndDate" to recurrenceEndDate.take(10),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/$uid/tasks/$taskId")
        Result.failure(e)
    }

    /**
     * PRD Section 6.7 Midnight Settlement & Recurring Occurrence Generation.
     * Evaluates incomplete past occurrences idempotently and generates today's scheduled occurrences.
     */
    suspend fun runSettlementAndGenerateToday(uid: String): Result<SettlementSummary> = try {
        requireUserId(uid)
        val today = DateHelper.todayKey()
        val userSnap = userDoc(uid).get().await()
        if (!userSnap.exists()) return Result.success(SettlementSummary(0, 0, 0, 0L))

        val lastSettled = userSnap.getString("lastSettledDate") ?: today
        val tasksSnap = tasksCol(uid).get().await()
        val tasks = tasksSnap.toObjects(TaskDefinition::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        val occSnap = occurrencesCol(uid).get().await()
        val occurrences = occSnap.toObjects(TaskOccurrence::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        val existingOccIds = occurrences.map { it.id }.toMutableSet()

        // 1. Settle any PENDING occurrences scheduled strictly before today
        val overdue = occurrences.filter {
            OccurrenceStatus.fromRaw(it.status) == OccurrenceStatus.PENDING &&
                it.scheduledDate < today
        }
        var missedCount = 0
        var totalPenalty = 0L

        for (occ in overdue) {
            val penaltyTxId = "penalty_${occ.id}"
            val applied = db.runTransaction { tx ->
                val occRef = occurrencesCol(uid).document(occ.id)
                val txRef = txCol(uid).document(penaltyTxId)
                val uRef = userDoc(uid)
                val cRef = if (occ.categoryId.isNotBlank()) categoriesCol(uid).document(occ.categoryId) else null

                val oSnap = tx.get(occRef)
                val existingTx = tx.get(txRef)
                val uSnap = tx.get(uRef)
                val cSnap = if (cRef != null) tx.get(cRef) else null

                if (!oSnap.exists() || existingTx.exists() ||
                    oSnap.getString("status") != OccurrenceStatus.PENDING.name
                ) {
                    return@runTransaction 0L
                }

                val priority = QuestPriority.fromRaw(oSnap.getString("priority"))
                val penalty = priority.xpPenalty // negative

                val gXp = ((uSnap.getLong("globalXp") ?: 0L) + penalty).coerceAtLeast(0L)
                val gLvl = ProgressionEngine.levelFromXp(gXp)

                tx.update(
                    occRef,
                    mapOf(
                        "status" to OccurrenceStatus.MISSED.name,
                        "awardedXp" to penalty,
                        "settledAtMillis" to System.currentTimeMillis(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "occurrenceId" to occ.id,
                        "taskId" to occ.taskId,
                        "categoryId" to occ.categoryId,
                        "txType" to XpTxType.MISSED_PENALTY.name,
                        "deltaXp" to penalty,
                        "dateKey" to occ.scheduledDate,
                        "description" to "Missed at midnight: ${occ.title}".take(200),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    uRef,
                    mapOf(
                        "globalXp" to gXp,
                        "globalLevel" to gLvl,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (cRef != null && cSnap != null && cSnap.exists()) {
                    val cXp = ((cSnap.getLong("categoryXp") ?: 0L) + penalty).coerceAtLeast(0L)
                    val cLvl = ProgressionEngine.levelFromXp(cXp)
                    tx.update(
                        cRef,
                        mapOf(
                            "categoryXp" to cXp,
                            "categoryLevel" to cLvl,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                if (!occ.recurring) {
                    tx.update(
                        tasksCol(uid).document(occ.taskId),
                        mapOf("active" to false, "updatedAt" to FieldValue.serverTimestamp())
                    )
                }
                penalty
            }.await()
            if (applied < 0L) {
                missedCount++
                totalPenalty += applied
            }
        }

        // 2. Generate today's recurring occurrences deterministically
        var generated = 0
        val batch = db.batch()
        tasks.filter { ProgressionEngine.shouldGenerateOnDate(it, today) }.forEach { task ->
            val occId = "${task.id}_$today"
            if (occId !in existingOccIds) {
                existingOccIds.add(occId)
                batch.set(
                    occurrencesCol(uid).document(occId),
                    mapOf(
                        "userId" to uid,
                        "taskId" to task.id,
                        "title" to task.title,
                        "description" to task.description,
                        "notes" to task.notes,
                        "categoryId" to task.categoryId,
                        "priority" to task.priority,
                        "xpValue" to task.xpValue,
                        "scheduledDate" to today,
                        "originalDate" to today,
                        "deadlineTime" to task.deadlineTime,
                        "recurring" to true,
                        "status" to OccurrenceStatus.PENDING.name,
                        "awardedXp" to 0L,
                        "completedAtMillis" to 0L,
                        "settledAtMillis" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                generated++
            }
        }

        val currentTz = DateHelper.currentTimeZoneId()
        if (lastSettled != today || generated > 0) {
            val userUpdates = mutableMapOf<String, Any>(
                "lastSettledDate" to today,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            // PRD Section 20: timezone change takes effect at beginning of next local day
            if (lastSettled < today) {
                userUpdates["effectiveTimeZone"] = currentTz
            }
            batch.update(userDoc(uid), userUpdates)
            batch.commit().await()
        }

        val daysDiff = if (lastSettled.length == 10 && lastSettled < today) {
            DateHelper.daysBetween(lastSettled, today).toInt().coerceAtLeast(0)
        } else 0
        Result.success(SettlementSummary(daysDiff, missedCount, generated, totalPenalty))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/$uid/settlement")
        Result.failure(e)
    }

    data class WidgetSyncData(
        val profile: UserProfile,
        val todayOccurrences: List<TaskOccurrence>,
        val todayKey: String,
        val settledForToday: Boolean
    )

    /**
     * Refreshes today's quests & progression quietly for home-screen widgets.
     * Reuses existing settlement + recurrence logic and gracefully reads Firestore cache if offline.
     */
    suspend fun syncTodayForWidget(uid: String): Result<WidgetSyncData> = try {
        requireUserId(uid)
        val today = DateHelper.todayKey()
        val settlementResult = runSettlementAndGenerateToday(uid)

        val userSnap = userDoc(uid).get().await()
        val profile = if (userSnap.exists()) {
            userSnap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        } else null

        if (profile == null) {
            Result.failure(IllegalStateException("User profile not initialized yet."))
        } else {
            val occSnap = occurrencesCol(uid)
                .whereEqualTo("scheduledDate", today)
                .get()
                .await()
            val occs = occSnap.toObjects(
                TaskOccurrence::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            val settled = settlementResult.isSuccess || profile.lastSettledDate == today
            Result.success(
                WidgetSyncData(
                    profile = profile,
                    todayOccurrences = occs,
                    todayKey = today,
                    settledForToday = settled
                )
            )
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun recordUnlockedAchievement(uid: String, achievementId: String, title: String): Result<Unit> = try {
        requireUserId(uid)
        val ref = achievementsCol(uid).document(achievementId)
        val snap = ref.get().await()
        if (!snap.exists()) {
            ref.set(
                mapOf(
                    "userId" to uid,
                    "achievementId" to achievementId,
                    "title" to title.take(80),
                    "unlockedAtMillis" to System.currentTimeMillis(),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "users/$uid/unlockedAchievements/$achievementId")
        Result.failure(e)
    }

    suspend fun importBackupJson(uid: String, jsonText: String, replaceExisting: Boolean): Result<Int> = try {
        requireUserId(uid)
        val root = JSONObject(jsonText)
        val schema = root.optInt("schemaVersion", 0)
        require(schema >= 1) { "Unsupported backup file format." }

        if (replaceExisting) {
            val existingCats = categoriesCol(uid).get().await().documents
            val existingTasks = tasksCol(uid).get().await().documents
            val existingOccs = occurrencesCol(uid).get().await().documents
            val existingTx = txCol(uid).get().await().documents
            val existingAch = achievementsCol(uid).get().await().documents
            val allRefs = (existingCats + existingTasks + existingOccs + existingTx + existingAch).map { it.reference }
            allRefs.chunked(400).forEach { chunk ->
                val delBatch = db.batch()
                chunk.forEach { delBatch.delete(it) }
                delBatch.commit().await()
            }
        }

        var importedCount = 0
        val batchOps = mutableListOf<Pair<com.google.firebase.firestore.DocumentReference, Map<String, Any>>>()

        root.optJSONArray("categories")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val id = sanitizeId(obj.optString("id"), "cat_imp_$i")
                val xp = obj.optLong("categoryXp", 0L).coerceAtLeast(0L)
                batchOps.add(
                    categoriesCol(uid).document(id) to mapOf(
                        "userId" to uid,
                        "name" to obj.optString("name", "Category").take(40).ifBlank { "Category" },
                        "description" to obj.optString("description", "").take(200),
                        "colorHex" to normalizeHex(obj.optString("colorHex", "#168BFF")),
                        "iconKey" to obj.optString("iconKey", "star").take(30).ifBlank { "star" },
                        "categoryXp" to xp,
                        "categoryLevel" to ProgressionEngine.levelFromXp(xp),
                        "archived" to obj.optBoolean("archived", false),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        }

        root.optJSONArray("tasks")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val id = sanitizeId(obj.optString("id"), "tsk_imp_$i")
                val prio = QuestPriority.fromRaw(obj.optString("priority"))
                val recType = RecurrenceType.fromRaw(obj.optString("recurrenceType"))
                val days = buildList {
                    obj.optJSONArray("recurrenceDays")?.let { da ->
                        for (j in 0 until da.length().coerceAtMost(7)) add(da.optLong(j))
                    }
                }
                val customDates = buildList {
                    obj.optJSONArray("recurrenceCustomDates")?.let { ca ->
                        for (j in 0 until ca.length().coerceAtMost(31)) add(ca.optString(j))
                    }
                }
                batchOps.add(
                    tasksCol(uid).document(id) to mapOf(
                        "userId" to uid,
                        "title" to obj.optString("title", "Quest").take(120).ifBlank { "Quest" },
                        "description" to obj.optString("description", "").take(500),
                        "notes" to obj.optString("notes", "").take(500),
                        "categoryId" to sanitizeId(obj.optString("categoryId"), "cat_personal"),
                        "priority" to prio.name,
                        "xpValue" to prio.xpReward,
                        "assignedDate" to validDateOrToday(obj.optString("assignedDate")),
                        "deadlineTime" to obj.optString("deadlineTime", "").take(10),
                        "recurring" to obj.optBoolean("recurring", false),
                        "recurrenceType" to recType.name,
                        "recurrenceDays" to days,
                        "recurrenceIntervalDays" to obj.optLong("recurrenceIntervalDays", 1L).coerceIn(1L, 365L),
                        "recurrenceCustomDates" to customDates,
                        "recurrenceEndDate" to obj.optString("recurrenceEndDate", "").take(10),
                        "recurrencePaused" to obj.optBoolean("recurrencePaused", false),
                        "recurrenceRestartDate" to obj.optString("recurrenceRestartDate", "").take(10),
                        "active" to obj.optBoolean("active", true),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        }

        root.optJSONArray("occurrences")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val id = sanitizeId(obj.optString("id"), "occ_imp_$i")
                val prio = QuestPriority.fromRaw(obj.optString("priority"))
                val status = OccurrenceStatus.fromRaw(obj.optString("status"))
                val sDate = validDateOrToday(obj.optString("scheduledDate"))
                val oDate = validDateOrToday(obj.optString("originalDate").ifBlank { sDate })
                batchOps.add(
                    occurrencesCol(uid).document(id) to mapOf(
                        "userId" to uid,
                        "taskId" to sanitizeId(obj.optString("taskId"), "tsk_imp_$i"),
                        "title" to obj.optString("title", "Quest").take(120).ifBlank { "Quest" },
                        "description" to obj.optString("description", "").take(500),
                        "notes" to obj.optString("notes", "").take(500),
                        "categoryId" to sanitizeId(obj.optString("categoryId"), "cat_personal"),
                        "priority" to prio.name,
                        "xpValue" to prio.xpReward,
                        "scheduledDate" to sDate,
                        "originalDate" to oDate,
                        "deadlineTime" to obj.optString("deadlineTime", "").take(10),
                        "recurring" to obj.optBoolean("recurring", false),
                        "status" to status.name,
                        "awardedXp" to obj.optLong("awardedXp", 0L).coerceIn(-150L, 150L),
                        "completedAtMillis" to obj.optLong("completedAtMillis", 0L).coerceAtLeast(0L),
                        "settledAtMillis" to obj.optLong("settledAtMillis", 0L).coerceAtLeast(0L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        }

        batchOps.chunked(350).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { (ref, payload) ->
                batch.set(ref, payload)
                importedCount++
            }
            batch.commit().await()
        }

        root.optJSONObject("profile")?.let { p ->
            val xp = p.optLong("globalXp", 0L).coerceAtLeast(0L)
            val profileUpdates = mutableMapOf<String, Any>(
                "displayName" to p.optString("displayName", "Adventurer").take(50).ifBlank { "Adventurer" },
                "username" to p.optString("username", "traveler").take(30),
                "bio" to p.optString("bio", "").take(240),
                "selectedTitle" to p.optString("selectedTitle", "Initiate").take(60),
                "globalXp" to xp,
                "globalLevel" to ProgressionEngine.levelFromXp(xp),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (p.has("themeMode")) {
                profileUpdates["themeMode"] = ThemeMode.fromRaw(p.optString("themeMode")).name
            }
            if (p.has("accentKey")) {
                profileUpdates["accentKey"] = AccentKey.fromRaw(p.optString("accentKey")).name
            }
            userDoc(uid).update(profileUpdates).await()
        }

        auditCol(uid).document("imp_${System.currentTimeMillis()}").set(
            mapOf(
                "userId" to uid,
                "eventType" to "DATA_IMPORTED",
                "detail" to "Imported $importedCount records (replace=$replaceExisting)",
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(importedCount)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/$uid/import")
        Result.failure(e)
    }

    suspend fun requestAccountDeletion(uid: String): Result<Unit> = try {
        requireUserId(uid)
        userDoc(uid).update(
            mapOf(
                "deletionRequestedAtMillis" to System.currentTimeMillis(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        auditCol(uid).document("delreq_${System.currentTimeMillis()}").set(
            mapOf(
                "userId" to uid,
                "eventType" to "ACCOUNT_DELETION_REQUESTED",
                "detail" to "3-day recovery window initiated",
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
        Result.failure(e)
    }

    suspend fun cancelAccountDeletion(uid: String): Result<Unit> = try {
        requireUserId(uid)
        userDoc(uid).update(
            mapOf(
                "deletionRequestedAtMillis" to 0L,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
        Result.failure(e)
    }

    private fun normalizeHex(raw: String): String {
        val cleaned = raw.trim()
        return if (Regex("^#[0-9A-Fa-f]{6}$").matches(cleaned)) cleaned.uppercase() else "#168BFF"
    }

    private fun sanitizeId(raw: String, fallback: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "").take(120)
        return cleaned.ifBlank { fallback }
    }

    private fun validDateOrToday(raw: String): String =
        if (Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(raw)) raw else DateHelper.todayKey()
}
