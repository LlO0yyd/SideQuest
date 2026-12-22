package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.engine.DateHelper
import com.example.data.engine.ProgressionEngine
import com.example.data.model.AccentKey
import com.example.data.model.AchievementProgress
import com.example.data.model.Category
import com.example.data.model.DashboardSection
import com.example.data.model.OccurrenceStatus
import com.example.data.model.QuestPriority
import com.example.data.model.RecurrenceType
import com.example.data.model.SideQuestEvent
import com.example.data.model.TaskDefinition
import com.example.data.model.TaskOccurrence
import com.example.data.model.ThemeMode
import com.example.data.model.UnlockedAchievement
import com.example.data.model.UserProfile
import com.example.data.model.XpTransaction
import com.example.data.repository.SideQuestRepository
import com.example.util.SoundEffectsManager
import com.example.util.SoundEvent
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface SideQuestUiState {
    data object Loading : SideQuestUiState
    data class Error(val message: String) : SideQuestUiState
    data class Ready(
        val profile: UserProfile,
        val categories: List<Category>,
        val tasks: List<TaskDefinition>,
        val occurrences: List<TaskOccurrence>,
        val transactions: List<XpTransaction>,
        val unlockedAchievements: List<UnlockedAchievement>,
        val achievementProgress: List<AchievementProgress>,
        val todayKey: String
    ) : SideQuestUiState
}

class SideQuestViewModel(
    private val repository: SideQuestRepository,
    val currentUserId: String,
    private val initialDisplayName: String
) : ViewModel() {

    private val _events = MutableSharedFlow<SideQuestEvent>(extraBufferCapacity = 16)
    val events: SharedFlow<SideQuestEvent> = _events.asSharedFlow()

    private val _todayKey = MutableStateFlow(DateHelper.todayKey())
    val todayKey: StateFlow<String> = _todayKey.asStateFlow()

    private val _replayingTutorial = MutableStateFlow(false)
    val replayingTutorial: StateFlow<Boolean> = _replayingTutorial.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _lastExportJson = MutableStateFlow<String?>(null)
    val lastExportJson: StateFlow<String?> = _lastExportJson.asStateFlow()

    private var lastRecoverySnapshotJson: String? = null
    private var settledThisSession = false

    val uiState: StateFlow<SideQuestUiState> = combine(
        repository.observeProfile(currentUserId),
        repository.observeCategories(currentUserId),
        repository.observeTasks(currentUserId),
        repository.observeOccurrences(currentUserId),
        repository.observeTransactions(currentUserId),
        repository.observeUnlockedAchievements(currentUserId),
        _todayKey
    ) { arr ->
        val profile = arr[0] as? UserProfile
        @Suppress("UNCHECKED_CAST")
        val categories = arr[1] as List<Category>
        @Suppress("UNCHECKED_CAST")
        val tasks = arr[2] as List<TaskDefinition>
        @Suppress("UNCHECKED_CAST")
        val occurrences = arr[3] as List<TaskOccurrence>
        @Suppress("UNCHECKED_CAST")
        val transactions = arr[4] as List<XpTransaction>
        @Suppress("UNCHECKED_CAST")
        val unlocked = arr[5] as List<UnlockedAchievement>
        val today = arr[6] as String

        if (profile == null) {
            SideQuestUiState.Loading
        } else {
            val unlockedMap = unlocked.associateBy { it.achievementId }
            val progress = ProgressionEngine.computeAchievements(profile, categories, occurrences, unlockedMap)
            SideQuestUiState.Ready(
                profile = profile,
                categories = categories,
                tasks = tasks,
                occurrences = occurrences,
                transactions = transactions,
                unlockedAchievements = unlocked,
                achievementProgress = progress,
                todayKey = today
            ) as SideQuestUiState
        }
    }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Stream error in SideQuestViewModel", root)
            emit(SideQuestUiState.Error(root.localizedMessage ?: "Failed to sync SideQuest data."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = SideQuestUiState.Loading
        )

    init {
        viewModelScope.launch {
            repository.ensureUserDocumentExists(currentUserId, initialDisplayName)
                .onSuccess { profile ->
                    if (profile?.onboardingCompleted == true && !settledThisSession) {
                        settledThisSession = true
                        runMidnightSettlementInternal(profile)
                    }
                }
                .onFailure {
                    _events.tryEmit(SideQuestEvent.ErrorMessage("Unable to initialize account: ${it.localizedMessage}"))
                }
        }
    }

    fun refreshDayAndSettle() {
        val latestDay = DateHelper.todayKey()
        _todayKey.value = latestDay
        val ready = uiState.value as? SideQuestUiState.Ready ?: return
        if (ready.profile.onboardingCompleted) {
            viewModelScope.launch {
                runMidnightSettlementInternal(ready.profile)
            }
        }
    }

    private suspend fun runMidnightSettlementInternal(profile: UserProfile) {
        repository.runSettlementAndGenerateToday(currentUserId).onSuccess { summary ->
            if (summary.missedCount > 0) {
                _events.tryEmit(
                    SideQuestEvent.XpDeducted(
                        amount = summary.totalPenaltyXp,
                        reason = "${summary.missedCount} incomplete quest${if (summary.missedCount == 1) "" else "s"} settled at midnight"
                    )
                )
                SoundEffectsManager.play(SoundEvent.XP_DEDUCTED, profile.soundEnabled, profile.soundVolume.toFloat())
            }
        }
    }

    private fun currentProfile(): UserProfile? = (uiState.value as? SideQuestUiState.Ready)?.profile

    private fun syncNewAchievements() {
        val ready = uiState.value as? SideQuestUiState.Ready ?: return
        val existingIds = ready.unlockedAchievements.map { it.achievementId }.toSet()
        val newlyUnlocked = ready.achievementProgress.filter { it.unlocked && it.definition.id !in existingIds }
        if (newlyUnlocked.isEmpty()) return
        viewModelScope.launch {
            newlyUnlocked.forEach { prog ->
                repository.recordUnlockedAchievement(currentUserId, prog.definition.id, prog.definition.title)
                _events.tryEmit(
                    SideQuestEvent.AchievementUnlocked(prog.definition.title, prog.definition.rewardTitle)
                )
            }
            SoundEffectsManager.play(
                SoundEvent.ACHIEVEMENT_UNLOCKED,
                ready.profile.soundEnabled,
                ready.profile.soundVolume.toFloat()
            )
        }
    }

    fun setReplayingTutorial(replaying: Boolean) {
        _replayingTutorial.value = replaying
    }

    fun completeOnboarding(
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
        selectedCategoryIds: Set<String>
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.completeOnboarding(
                uid = currentUserId,
                username = username,
                displayName = displayName,
                bio = bio,
                photoUrl = photoUrl,
                themeMode = themeMode,
                accentKey = accentKey,
                soundEnabled = soundEnabled,
                animationsEnabled = animationsEnabled,
                morningHour = morningHour,
                morningMinute = morningMinute,
                selectedDefaultCategoryIds = selectedCategoryIds
            ).onSuccess {
                _events.tryEmit(SideQuestEvent.InfoMessage("Welcome to SideQuest! Your journey begins."))
            }.onFailure {
                _events.tryEmit(SideQuestEvent.ErrorMessage(it.localizedMessage ?: "Failed to save onboarding."))
            }
            _isBusy.value = false
        }
    }

    fun createTask(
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
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.createTask(
                uid = currentUserId,
                title = title,
                description = description,
                notes = notes,
                categoryId = categoryId,
                priority = priority,
                assignedDate = assignedDate,
                deadlineTime = deadlineTime,
                recurring = recurring,
                recurrenceType = recurrenceType,
                recurrenceDays = recurrenceDays,
                recurrenceIntervalDays = recurrenceIntervalDays,
                recurrenceCustomDates = recurrenceCustomDates,
                recurrenceEndDate = recurrenceEndDate
            ).onSuccess {
                _events.tryEmit(SideQuestEvent.InfoMessage("Quest forged: $title"))
            }.onFailure {
                _events.tryEmit(SideQuestEvent.ErrorMessage(it.localizedMessage ?: "Could not create quest."))
            }
            _isBusy.value = false
        }
    }

    fun completeOccurrence(occurrence: TaskOccurrence) {
        viewModelScope.launch {
            val profile = currentProfile()
            repository.completeOccurrence(currentUserId, occurrence.id).onSuccess { res ->
                _events.tryEmit(SideQuestEvent.XpEarned(res.xpDelta, occurrence.title))
                if (profile != null) {
                    SoundEffectsManager.play(SoundEvent.XP_EARNED, profile.soundEnabled, profile.soundVolume.toFloat())
                    if (res.newGlobalLevel > res.prevGlobalLevel) {
                        _events.tryEmit(SideQuestEvent.LevelUp("Global", res.newGlobalLevel))
                        SoundEffectsManager.play(SoundEvent.LEVEL_UP, profile.soundEnabled, profile.soundVolume.toFloat())
                    } else if (res.newCategoryLevel > res.prevCategoryLevel) {
                        _events.tryEmit(SideQuestEvent.LevelUp(res.categoryName, res.newCategoryLevel))
                        SoundEffectsManager.play(SoundEvent.LEVEL_UP, profile.soundEnabled, profile.soundVolume.toFloat())
                    }
                }
                kotlinx.coroutines.delay(250)
                syncNewAchievements()
            }.onFailure {
                _events.tryEmit(SideQuestEvent.ErrorMessage(it.localizedMessage ?: "Could not complete quest."))
            }
        }
    }

    fun updateOccurrence(
        occurrence: TaskOccurrence,
        title: String,
        description: String,
        notes: String,
        priority: QuestPriority
    ) {
        viewModelScope.launch {
            val profile = currentProfile()
            repository.updateOccurrenceDetails(currentUserId, occurrence, title, description, notes, priority)
                .onSuccess { res ->
                    if (res != null && res.xpDelta != 0L) {
                        if (res.xpDelta > 0) {
                            _events.tryEmit(SideQuestEvent.XpEarned(res.xpDelta, "Priority adjusted"))
                            if (profile != null) {
                                SoundEffectsManager.play(SoundEvent.XP_EARNED, profile.soundEnabled, profile.soundVolume.toFloat())
                            }
                        } else {
                            _events.tryEmit(SideQuestEvent.XpDeducted(res.xpDelta, "Priority adjusted"))
                            if (profile != null) {
                                SoundEffectsManager.play(SoundEvent.XP_DEDUCTED, profile.soundEnabled, profile.soundVolume.toFloat())
                            }
                        }
                        if (res.newGlobalLevel > res.prevGlobalLevel) {
                            _events.tryEmit(SideQuestEvent.LevelUp("Global", res.newGlobalLevel))
                        } else if (res.newGlobalLevel < res.prevGlobalLevel) {
                            _events.tryEmit(SideQuestEvent.LevelDown("Global", res.newGlobalLevel))
                            if (profile != null) {
                                SoundEffectsManager.play(SoundEvent.LEVEL_DOWN, profile.soundEnabled, profile.soundVolume.toFloat())
                            }
                        }
                        kotlinx.coroutines.delay(250)
                        syncNewAchievements()
                    } else {
                        _events.tryEmit(SideQuestEvent.InfoMessage("Quest updated."))
                    }
                }
                .onFailure {
                    _events.tryEmit(SideQuestEvent.ErrorMessage(it.localizedMessage ?: "Failed to update quest."))
                }
        }
    }

    fun rescheduleOccurrence(occurrenceId: String, newDateKey: String) {
        viewModelScope.launch {
            repository.rescheduleOccurrence(currentUserId, occurrenceId, newDateKey)
                .onSuccess { _events.tryEmit(SideQuestEvent.InfoMessage("Rescheduled to ${DateHelper.formatShortDate(newDateKey)}.")) }
                .onFailure { _events.tryEmit(SideQuestEvent.ErrorMessage(it.localizedMessage ?: "Failed to reschedule.")) }
        }
    }

    fun deleteOccurrenceOnly(occurrence: TaskOccurrence) {
        viewModelScope.launch {
            repository.deleteOccurrenceOnly(currentUserId, occurrence)
                .onSuccess { _events.tryEmit(SideQuestEvent.InfoMessage("Quest occurrence removed.")) }
                .onFailure { _events.tryEmit(SideQuestEvent.ErrorMessage(it.localizedMessage ?: "Could not delete quest.")) }
        }
    }

    fun deleteRecurringSeries(taskId: String) {
        viewModelScope.launch {
            repository.deleteRecurringTaskSeries(currentUserId, taskId)
                .onSuccess { _events.tryEmit(SideQuestEvent.InfoMessage("Recurring quest series removed.")) }
                .onFailure { _events.tryEmit(SideQuestEvent.ErrorMessage(it.localizedMessage ?: "Could not delete series.")) }
        }
    }

    fun updateRecurringSchedule(
        taskId: String,
        paused: Boolean,
        restartDate: String,
        recurrenceType: RecurrenceType,
        recurrenceDays: List<Long>,
        intervalDays: Long,
        endDate: String
    ) {
        viewModelScope.launch {
            repository.updateRecurringSchedule(
                currentUserId, taskId, paused, restartDate, recurrenceType, recurrenceDays, intervalDays, endDate
            ).onSuccess {
                _events.tryEmit(SideQuestEvent.InfoMessage(if (paused) "Recurring schedule paused." else "Recurring schedule updated."))
            }.onFailure {
                _events.tryEmit(SideQuestEvent.ErrorMessage(it.localizedMessage ?: "Could not update schedule."))
            }
        }
    }

    // --- Categories ---

    fun createCategory(name: String, description: String, colorHex: String, iconKey: String) {
        viewModelScope.launch {
            repository.createCategory(currentUserId, name, description, colorHex, iconKey)
                .onSuccess { _events.tryEmit(SideQuestEvent.InfoMessage("Category \"$name\" created.")) }
                .onFailure { _events.tryEmit(SideQuestEvent.ErrorMessage(it.localizedMessage ?: "Failed to create category.")) }
        }
    }

    fun updateCategory(categoryId: String, name: String, description: String, colorHex: String, iconKey: String) {
        viewModelScope.launch {
            repository.updateCategory(currentUserId, categoryId, name, description, colorHex, iconKey)
                .onSuccess { _events.tryEmit(SideQuestEvent.InfoMessage("Category updated.")) }
                .onFailure { _events.tryEmit(SideQuestEvent.ErrorMessage(it.localizedMessage ?: "Failed to update category.")) }
        }
    }

    fun setCategoryArchived(categoryId: String, archived: Boolean) {
        viewModelScope.launch {
            repository.setCategoryArchived(currentUserId, categoryId, archived)
                .onSuccess {
                    _events.tryEmit(
                        SideQuestEvent.InfoMessage(if (archived) "Category archived." else "Category restored.")
                    )
                }
                .onFailure { _events.tryEmit(SideQuestEvent.ErrorMessage(it.localizedMessage ?: "Update failed.")) }
        }
    }

    fun deleteCategory(categoryId: String) {
        viewModelScope.launch {
            repository.deleteCategoryCascade(currentUserId, categoryId)
                .onSuccess { _events.tryEmit(SideQuestEvent.InfoMessage("Category deleted. Global XP & achievements preserved.")) }
                .onFailure { _events.tryEmit(SideQuestEvent.ErrorMessage(it.localizedMessage ?: "Deletion failed.")) }
        }
    }

    // --- Profile & Settings ---

    fun updateProfile(fields: Map<String, Any>, message: String? = null) {
        viewModelScope.launch {
            repository.updateProfileFields(currentUserId, fields)
                .onSuccess { if (message != null) _events.tryEmit(SideQuestEvent.InfoMessage(message)) }
                .onFailure { _events.tryEmit(SideQuestEvent.ErrorMessage(it.localizedMessage ?: "Could not save settings.")) }
        }
    }

    fun testSound(volume: Float) {
        viewModelScope.launch {
            SoundEffectsManager.play(SoundEvent.ACHIEVEMENT_UNLOCKED, enabled = true, volume = volume)
        }
    }

    fun generateExportJson(): String? {
        val ready = uiState.value as? SideQuestUiState.Ready ?: return null
        val json = ProgressionEngine.buildExportJson(
            ready.profile,
            ready.categories,
            ready.tasks,
            ready.occurrences,
            ready.transactions,
            ready.unlockedAchievements
        )
        _lastExportJson.value = json
        return json
    }

    fun importBackup(jsonText: String, replaceExisting: Boolean) {
        val ready = uiState.value as? SideQuestUiState.Ready ?: return
        // Automatic recovery snapshot before import (PRD Section 19.3)
        lastRecoverySnapshotJson = ProgressionEngine.buildExportJson(
            ready.profile,
            ready.categories,
            ready.tasks,
            ready.occurrences,
            ready.transactions,
            ready.unlockedAchievements
        )
        viewModelScope.launch {
            _isBusy.value = true
            repository.importBackupJson(currentUserId, jsonText, replaceExisting)
                .onSuccess { count ->
                    _events.tryEmit(
                        SideQuestEvent.InfoMessage("Imported $count records. Recovery backup saved for this session.")
                    )
                }
                .onFailure {
                    _events.tryEmit(SideQuestEvent.ErrorMessage(it.localizedMessage ?: "Import failed. Invalid backup JSON."))
                }
            _isBusy.value = false
        }
    }

    fun requestAccountDeletion() {
        viewModelScope.launch {
            repository.requestAccountDeletion(currentUserId)
                .onSuccess { _events.tryEmit(SideQuestEvent.InfoMessage("Account deletion scheduled. 3-day recovery window active.")) }
                .onFailure { _events.tryEmit(SideQuestEvent.ErrorMessage(it.localizedMessage ?: "Request failed.")) }
        }
    }

    fun cancelAccountDeletion() {
        viewModelScope.launch {
            repository.cancelAccountDeletion(currentUserId)
                .onSuccess { _events.tryEmit(SideQuestEvent.InfoMessage("Account deletion cancelled. Welcome back.")) }
                .onFailure { _events.tryEmit(SideQuestEvent.ErrorMessage(it.localizedMessage ?: "Cancel failed.")) }
        }
    }

    private companion object {
        const val TAG = "SideQuestVM"
    }
}
