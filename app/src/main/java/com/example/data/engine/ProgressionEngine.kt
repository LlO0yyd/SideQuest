package com.example.data.engine

import com.example.data.model.ACHIEVEMENT_CATALOG
import com.example.data.model.AchievementProgress
import com.example.data.model.Category
import com.example.data.model.OccurrenceStatus
import com.example.data.model.QuestPriority
import com.example.data.model.RecurrenceType
import com.example.data.model.ReportingPeriod
import com.example.data.model.TaskDefinition
import com.example.data.model.TaskOccurrence
import com.example.data.model.UnlockedAchievement
import com.example.data.model.UserProfile
import com.example.data.model.XpTransaction
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.floor
import kotlin.math.sqrt

/**
 * Centrally configurable progression curve per PRD Section 8.3:
 * Threshold(L) = BASE_XP_FACTOR * (L - 1)^2
 */
object ProgressionEngine {
    const val BASE_XP_FACTOR: Long = 100L
    const val MIN_LEVEL: Long = 1L
    const val MAX_EXPORT_SCHEMA_VERSION: Int = 1

    fun thresholdForLevel(level: Long): Long {
        if (level <= MIN_LEVEL) return 0L
        val n = level - 1L
        return BASE_XP_FACTOR * n * n
    }

    fun levelFromXp(rawXp: Long): Long {
        val xp = rawXp.coerceAtLeast(0L)
        val approx = floor(sqrt(xp.toDouble() / BASE_XP_FACTOR.toDouble())).toLong() + 1L
        var level = approx.coerceAtLeast(MIN_LEVEL)
        while (thresholdForLevel(level + 1L) <= xp) level++
        while (level > MIN_LEVEL && thresholdForLevel(level) > xp) level--
        return level
    }

    fun xpProgressWithinLevel(rawXp: Long): LevelProgress {
        val xp = rawXp.coerceAtLeast(0L)
        val level = levelFromXp(xp)
        val currentFloor = thresholdForLevel(level)
        val nextCeiling = thresholdForLevel(level + 1L)
        val span = (nextCeiling - currentFloor).coerceAtLeast(1L)
        val into = (xp - currentFloor).coerceIn(0L, span)
        return LevelProgress(
            totalXp = xp,
            level = level,
            xpIntoLevel = into,
            xpRequiredForNext = span,
            fraction = into.toFloat() / span.toFloat(),
            nextLevelTotalXp = nextCeiling
        )
    }

    fun computeAchievements(
        profile: UserProfile,
        categories: List<Category>,
        occurrences: List<TaskOccurrence>,
        existingUnlocked: Map<String, UnlockedAchievement>
    ): List<AchievementProgress> {
        val completed = occurrences.filter { OccurrenceStatus.fromRaw(it.status) == OccurrenceStatus.COMPLETED }
        val completedCount = completed.size
        val distinctCategories = completed.map { it.categoryId }.filter { it.isNotBlank() }.toSet().size
        val highPlusCount = completed.count {
            QuestPriority.fromRaw(it.priority).sortRank >= QuestPriority.HIGH.sortRank
        }
        val urgentCount = completed.count {
            QuestPriority.fromRaw(it.priority) == QuestPriority.URGENT
        }
        val maxCatLevel = categories.maxOfOrNull { it.categoryLevel.toInt() } ?: 1
        val maxSingleDay = completed.groupingBy { it.scheduledDate }.eachCount().values.maxOrNull() ?: 0
        val maxSingleWeek = completed.groupingBy { weekStartKey(it.scheduledDate) }.eachCount().values.maxOrNull() ?: 0

        return ACHIEVEMENT_CATALOG.map { def ->
            val rawCurrent = when (def.id) {
                "ach_first_quest", "ach_ten_quests", "ach_fifty_quests" -> completedCount
                "ach_three_categories" -> distinctCategories
                "ach_high_five" -> highPlusCount
                "ach_first_urgent", "ach_three_urgent" -> urgentCount
                "ach_global_lvl_3", "ach_global_lvl_5" -> profile.globalLevel.toInt()
                "ach_cat_lvl_3" -> maxCatLevel
                "ach_daily_three" -> maxSingleDay
                "ach_weekly_ten" -> maxSingleWeek
                "ach_xp_500", "ach_xp_2500" -> profile.globalXp.toInt()
                else -> 0
            }
            val prevUnlocked = existingUnlocked[def.id]
            val isUnlocked = prevUnlocked != null || rawCurrent >= def.targetValue
            AchievementProgress(
                definition = def,
                currentValue = rawCurrent.coerceAtMost(def.targetValue),
                unlocked = isUnlocked,
                unlockedAtMillis = prevUnlocked?.unlockedAtMillis ?: 0L
            )
        }
    }

    fun shouldGenerateOnDate(task: TaskDefinition, dateKey: String): Boolean {
        if (!task.active || !task.recurring || task.recurrencePaused) return false
        if (dateKey < task.assignedDate) return false
        if (task.recurrenceRestartDate.isNotBlank() && dateKey < task.recurrenceRestartDate) return false
        if (task.recurrenceEndDate.isNotBlank() && dateKey > task.recurrenceEndDate) return false

        val recType = RecurrenceType.fromRaw(task.recurrenceType)
        return when (recType) {
            RecurrenceType.NONE -> false
            RecurrenceType.DAILY -> true
            RecurrenceType.WEEKDAYS -> {
                val isoDay = DateHelper.isoDayOfWeek(dateKey).toLong()
                task.recurrenceDays.contains(isoDay)
            }
            RecurrenceType.WEEKLY -> {
                DateHelper.isoDayOfWeek(dateKey) == DateHelper.isoDayOfWeek(task.assignedDate)
            }
            RecurrenceType.CUSTOM_INTERVAL -> {
                val interval = task.recurrenceIntervalDays.coerceAtLeast(1L)
                val diff = DateHelper.daysBetween(task.assignedDate, dateKey)
                diff >= 0 && diff % interval == 0L
            }
            RecurrenceType.CUSTOM_DATES -> {
                task.recurrenceCustomDates.contains(dateKey)
            }
        }
    }

    fun buildPerformanceSnapshot(
        period: ReportingPeriod,
        todayKey: String,
        occurrences: List<TaskOccurrence>,
        transactions: List<XpTransaction>,
        categories: List<Category>,
        filterCategoryId: String? = null
    ): PerformanceSnapshot {
        val dateRange = periodDateKeys(period, todayKey)
        val dateSet = dateRange.toSet()

        val filteredOcc = occurrences.filter { occ ->
            occ.scheduledDate in dateSet &&
                OccurrenceStatus.fromRaw(occ.status) != OccurrenceStatus.DELETED &&
                (filterCategoryId == null || occ.categoryId == filterCategoryId)
        }
        val filteredTx = transactions.filter { tx ->
            tx.dateKey in dateSet &&
                (filterCategoryId == null || tx.categoryId == filterCategoryId)
        }

        val completed = filteredOcc.filter { OccurrenceStatus.fromRaw(it.status) == OccurrenceStatus.COMPLETED }
        val missed = filteredOcc.filter { OccurrenceStatus.fromRaw(it.status) == OccurrenceStatus.MISSED }
        val pending = filteredOcc.filter { OccurrenceStatus.fromRaw(it.status) == OccurrenceStatus.PENDING }
        val totalActionable = completed.size + missed.size + pending.size
        val completionRate = if (totalActionable == 0) 0f else completed.size.toFloat() / totalActionable.toFloat()

        val xpEarned = filteredTx.filter { it.deltaXp > 0L }.sumOf { it.deltaXp }
        val xpDeducted = filteredTx.filter { it.deltaXp < 0L }.sumOf { it.deltaXp } // negative number
        val netXp = xpEarned + xpDeducted

        val byPriority = QuestPriority.entries.map { p ->
            p to completed.count { QuestPriority.fromRaw(it.priority) == p }
        }

        val categoryBreakdown = categories
            .filter { filterCategoryId == null || it.id == filterCategoryId }
            .map { cat ->
                val catOcc = filteredOcc.filter { it.categoryId == cat.id }
                val catDone = catOcc.count { OccurrenceStatus.fromRaw(it.status) == OccurrenceStatus.COMPLETED }
                val catMissed = catOcc.count { OccurrenceStatus.fromRaw(it.status) == OccurrenceStatus.MISSED }
                val catPending = catOcc.count { OccurrenceStatus.fromRaw(it.status) == OccurrenceStatus.PENDING }
                val catTotal = catDone + catMissed + catPending
                val catXpNet = filteredTx.filter { it.categoryId == cat.id }.sumOf { it.deltaXp }
                CategoryStat(
                    category = cat,
                    completed = catDone,
                    incomplete = catMissed + catPending,
                    completionRate = if (catTotal == 0) 0f else catDone.toFloat() / catTotal.toFloat(),
                    netXp = catXpNet
                )
            }
            .sortedByDescending { it.category.categoryXp }

        // Bucket chart series (max ~12 buckets for crisp visual readability)
        val bucketPoints = buildChartBuckets(period, dateRange, filteredOcc, filteredTx)

        return PerformanceSnapshot(
            period = period,
            rangeStart = dateRange.firstOrNull() ?: todayKey,
            rangeEnd = dateRange.lastOrNull() ?: todayKey,
            xpEarned = xpEarned,
            xpDeducted = xpDeducted,
            netXp = netXp,
            completedCount = completed.size,
            incompleteCount = missed.size + pending.size,
            missedCount = missed.size,
            completionRate = completionRate,
            byPriority = byPriority,
            categoryBreakdown = categoryBreakdown,
            series = bucketPoints
        )
    }

    private fun buildChartBuckets(
        period: ReportingPeriod,
        dates: List<String>,
        occurrences: List<TaskOccurrence>,
        transactions: List<XpTransaction>
    ): List<ChartBucket> {
        val groupedDates: List<Pair<String, Set<String>>> = when (period) {
            ReportingPeriod.DAY -> dates.map { DateHelper.shortDayLabel(it) to setOf(it) }
            ReportingPeriod.WEEK -> dates.map { DateHelper.weekdayShort(it) to setOf(it) }
            ReportingPeriod.MONTH -> dates.chunked(5).mapIndexed { idx, chunk ->
                "W${idx + 1}" to chunk.toSet()
            }
            ReportingPeriod.YEAR -> {
                val byMonth = dates.groupBy { it.substring(0, 7) }
                byMonth.entries.map { (ym, list) ->
                    DateHelper.monthShort(ym) to list.toSet()
                }
            }
        }
        return groupedDates.map { (label, dateSet) ->
            val bucketTx = transactions.filter { it.dateKey in dateSet }
            val bucketOcc = occurrences.filter { it.scheduledDate in dateSet }
            ChartBucket(
                label = label,
                xpEarned = bucketTx.filter { it.deltaXp > 0 }.sumOf { it.deltaXp },
                xpDeducted = bucketTx.filter { it.deltaXp < 0 }.sumOf { -it.deltaXp },
                netXp = bucketTx.sumOf { it.deltaXp },
                completed = bucketOcc.count { OccurrenceStatus.fromRaw(it.status) == OccurrenceStatus.COMPLETED },
                incomplete = bucketOcc.count {
                    val st = OccurrenceStatus.fromRaw(it.status)
                    st == OccurrenceStatus.MISSED || st == OccurrenceStatus.PENDING
                }
            )
        }
    }

    private fun periodDateKeys(period: ReportingPeriod, todayKey: String): List<String> = when (period) {
        ReportingPeriod.DAY -> listOf(todayKey)
        ReportingPeriod.WEEK -> {
            // PRD Section 10.2: Weekly reporting runs Sunday through Saturday
            val start = DateHelper.sundayOfWeek(todayKey)
            (0..6).map { DateHelper.addDays(start, it) }
        }
        ReportingPeriod.MONTH -> (29 downTo 0).map { DateHelper.addDays(todayKey, -it) }
        ReportingPeriod.YEAR -> (364 downTo 0).map { DateHelper.addDays(todayKey, -it) }
    }

    private fun weekStartKey(dateKey: String): String =
        if (dateKey.length == 10) DateHelper.sundayOfWeek(dateKey) else dateKey

    fun buildExportJson(
        profile: UserProfile,
        categories: List<Category>,
        tasks: List<TaskDefinition>,
        occurrences: List<TaskOccurrence>,
        transactions: List<XpTransaction>,
        unlocked: List<UnlockedAchievement>
    ): String {
        val root = JSONObject()
        root.put("schemaVersion", MAX_EXPORT_SCHEMA_VERSION)
        root.put("exportedAtMillis", System.currentTimeMillis())
        root.put("app", "SideQuest")
        root.put("profile", JSONObject().apply {
            put("username", profile.username)
            put("displayName", profile.displayName)
            put("bio", profile.bio)
            put("photoUrl", profile.photoUrl)
            put("selectedTitle", profile.selectedTitle)
            put("globalXp", profile.globalXp)
            put("globalLevel", profile.globalLevel)
            put("themeMode", profile.themeMode)
            put("accentKey", profile.accentKey)
            put("soundEnabled", profile.soundEnabled)
            put("soundVolume", profile.soundVolume)
            put("animationsEnabled", profile.animationsEnabled)
            put("notificationsEnabled", profile.notificationsEnabled)
            put("morningSummaryHour", profile.morningSummaryHour)
            put("morningSummaryMinute", profile.morningSummaryMinute)
            put("dashboardOrder", JSONArray(profile.dashboardOrder))
        })
        root.put("categories", JSONArray().apply {
            categories.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("description", c.description)
                    put("colorHex", c.colorHex)
                    put("iconKey", c.iconKey)
                    put("categoryXp", c.categoryXp)
                    put("categoryLevel", c.categoryLevel)
                    put("archived", c.archived)
                })
            }
        })
        root.put("tasks", JSONArray().apply {
            tasks.forEach { t ->
                put(JSONObject().apply {
                    put("id", t.id)
                    put("title", t.title)
                    put("description", t.description)
                    put("notes", t.notes)
                    put("categoryId", t.categoryId)
                    put("priority", t.priority)
                    put("xpValue", t.xpValue)
                    put("assignedDate", t.assignedDate)
                    put("deadlineTime", t.deadlineTime)
                    put("recurring", t.recurring)
                    put("recurrenceType", t.recurrenceType)
                    put("recurrenceDays", JSONArray(t.recurrenceDays))
                    put("recurrenceIntervalDays", t.recurrenceIntervalDays)
                    put("recurrenceCustomDates", JSONArray(t.recurrenceCustomDates))
                    put("recurrenceEndDate", t.recurrenceEndDate)
                    put("recurrencePaused", t.recurrencePaused)
                    put("recurrenceRestartDate", t.recurrenceRestartDate)
                    put("active", t.active)
                })
            }
        })
        root.put("occurrences", JSONArray().apply {
            occurrences.forEach { o ->
                put(JSONObject().apply {
                    put("id", o.id)
                    put("taskId", o.taskId)
                    put("title", o.title)
                    put("description", o.description)
                    put("notes", o.notes)
                    put("categoryId", o.categoryId)
                    put("priority", o.priority)
                    put("xpValue", o.xpValue)
                    put("scheduledDate", o.scheduledDate)
                    put("originalDate", o.originalDate)
                    put("deadlineTime", o.deadlineTime)
                    put("recurring", o.recurring)
                    put("status", o.status)
                    put("awardedXp", o.awardedXp)
                    put("completedAtMillis", o.completedAtMillis)
                    put("settledAtMillis", o.settledAtMillis)
                })
            }
        })
        root.put("xpTransactions", JSONArray().apply {
            transactions.forEach { tx ->
                put(JSONObject().apply {
                    put("id", tx.id)
                    put("occurrenceId", tx.occurrenceId)
                    put("taskId", tx.taskId)
                    put("categoryId", tx.categoryId)
                    put("txType", tx.txType)
                    put("deltaXp", tx.deltaXp)
                    put("dateKey", tx.dateKey)
                    put("description", tx.description)
                })
            }
        })
        root.put("unlockedAchievements", JSONArray().apply {
            unlocked.forEach { u ->
                put(JSONObject().apply {
                    put("id", u.id)
                    put("achievementId", u.achievementId)
                    put("title", u.title)
                    put("unlockedAtMillis", u.unlockedAtMillis)
                })
            }
        })
        return root.toString(2)
    }
}

data class LevelProgress(
    val totalXp: Long,
    val level: Long,
    val xpIntoLevel: Long,
    val xpRequiredForNext: Long,
    val fraction: Float,
    val nextLevelTotalXp: Long
)

data class ChartBucket(
    val label: String,
    val xpEarned: Long,
    val xpDeducted: Long,
    val netXp: Long,
    val completed: Int,
    val incomplete: Int
)

data class CategoryStat(
    val category: Category,
    val completed: Int,
    val incomplete: Int,
    val completionRate: Float,
    val netXp: Long
)

data class PerformanceSnapshot(
    val period: ReportingPeriod,
    val rangeStart: String,
    val rangeEnd: String,
    val xpEarned: Long,
    val xpDeducted: Long,
    val netXp: Long,
    val completedCount: Int,
    val incompleteCount: Int,
    val missedCount: Int,
    val completionRate: Float,
    val byPriority: List<Pair<QuestPriority, Int>>,
    val categoryBreakdown: List<CategoryStat>,
    val series: List<ChartBucket>
)

object DateHelper {
    private val isoFormat: SimpleDateFormat
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getDefault()
        }

    fun todayKey(): String = isoFormat.format(Date())

    fun currentTimeZoneId(): String = TimeZone.getDefault().id

    fun parseDate(dateKey: String): Date =
        try {
            isoFormat.parse(dateKey) ?: Date()
        } catch (_: Exception) {
            Date()
        }

    fun addDays(dateKey: String, days: Int): String {
        val cal = Calendar.getInstance()
        cal.time = parseDate(dateKey)
        cal.add(Calendar.DAY_OF_YEAR, days)
        return isoFormat.format(cal.time)
    }

    fun daysBetween(startKey: String, endKey: String): Long {
        val s = Calendar.getInstance().apply {
            time = parseDate(startKey)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val e = Calendar.getInstance().apply {
            time = parseDate(endKey)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return (e.timeInMillis - s.timeInMillis) / (24L * 60L * 60L * 1000L)
    }

    /** ISO day of week: 1 = Monday .. 7 = Sunday */
    fun isoDayOfWeek(dateKey: String): Int {
        val cal = Calendar.getInstance().apply { time = parseDate(dateKey) }
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 1
            Calendar.TUESDAY -> 2
            Calendar.WEDNESDAY -> 3
            Calendar.THURSDAY -> 4
            Calendar.FRIDAY -> 5
            Calendar.SATURDAY -> 6
            Calendar.SUNDAY -> 7
            else -> 1
        }
    }

    /** Start of Sun-Sat week for a given date key */
    fun sundayOfWeek(dateKey: String): String {
        val cal = Calendar.getInstance().apply { time = parseDate(dateKey) }
        val dow = cal.get(Calendar.DAY_OF_WEEK) // Sunday = 1 .. Saturday = 7
        val offset = -(dow - Calendar.SUNDAY)
        cal.add(Calendar.DAY_OF_YEAR, offset)
        return isoFormat.format(cal.time)
    }

    fun formatDisplayDate(dateKey: String): String {
        val fmt = SimpleDateFormat("EEEE, MMMM d", Locale.getDefault())
        return fmt.format(parseDate(dateKey))
    }

    fun formatShortDate(dateKey: String): String {
        val fmt = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
        return fmt.format(parseDate(dateKey))
    }

    fun shortDayLabel(dateKey: String): String {
        val fmt = SimpleDateFormat("MMM d", Locale.getDefault())
        return fmt.format(parseDate(dateKey))
    }

    fun weekdayShort(dateKey: String): String {
        val fmt = SimpleDateFormat("EEE", Locale.getDefault())
        return fmt.format(parseDate(dateKey))
    }

    fun monthShort(yearMonth: String): String {
        val parser = SimpleDateFormat("yyyy-MM", Locale.US)
        val out = SimpleDateFormat("MMM", Locale.getDefault())
        return try {
            out.format(parser.parse(yearMonth) ?: Date())
        } catch (_: Exception) {
            yearMonth
        }
    }

    fun formatTime(hour: Int, minute: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
        }
        return SimpleDateFormat("h:mm a", Locale.getDefault()).format(cal.time)
    }
}
