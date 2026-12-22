package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class QuestPriority(
    val displayName: String,
    val xpReward: Long,
    val xpPenalty: Long,
    val sortRank: Int
) {
    LOW("Low", 5L, -5L, 1),
    MEDIUM("Medium", 20L, -20L, 2),
    HIGH("High", 40L, -40L, 3),
    VERY_HIGH("Very High", 60L, -60L, 4),
    URGENT("Urgent", 150L, -150L, 5);

    companion object {
        fun fromRaw(raw: String?): QuestPriority =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

enum class RecurrenceType(val displayName: String) {
    NONE("One-time"),
    DAILY("Daily"),
    WEEKDAYS("Selected weekdays"),
    WEEKLY("Weekly"),
    CUSTOM_INTERVAL("Custom interval"),
    CUSTOM_DATES("Custom dates");

    companion object {
        fun fromRaw(raw: String?): RecurrenceType =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class OccurrenceStatus {
    PENDING,
    COMPLETED,
    MISSED,
    DELETED;

    companion object {
        fun fromRaw(raw: String?): OccurrenceStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class XpTxType(val displayName: String) {
    COMPLETION_REWARD("Quest Completed"),
    MISSED_PENALTY("Missed Quest Penalty"),
    COMPLETION_REVERSAL("XP Reversal"),
    PRIORITY_RECALCULATION("Priority Recalculation");

    companion object {
        fun fromRaw(raw: String?): XpTxType =
            entries.firstOrNull { it.name == raw } ?: COMPLETION_REWARD
    }
}

enum class ThemeMode(val displayName: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("Automatic");

    companion object {
        fun fromRaw(raw: String?): ThemeMode =
            entries.firstOrNull { it.name == raw } ?: DARK
    }
}

enum class AccentKey(
    val displayName: String,
    val swatchHex: Long,
    val lightSwatchHex: Long
) {
    QUEST_GOLD("Quest Gold", 0xFFC9A45C, 0xFF7C5B16),
    ELECTRIC_BLUE("Electric Blue", 0xFF2563EB, 0xFF1D4ED8),
    ARCANE_CYAN("Arcane Cyan", 0xFF0891B2, 0xFF0E7490),
    EMERALD_SAGE("Emerald Sage", 0xFF10B981, 0xFF047857),
    ROYAL_VIOLET("Royal Violet", 0xFF8B5CF6, 0xFF6D28D9),
    CRIMSON_EMBER("Crimson Ember", 0xFFE11D48, 0xFFBE123C);

    companion object {
        fun fromRaw(raw: String?): AccentKey =
            entries.firstOrNull { it.name == raw } ?: QUEST_GOLD
    }
}

enum class DashboardSection(val label: String) {
    PROGRESSION("Level & XP Progression"),
    SUMMARY("Today's Summary"),
    INCOMPLETE("Active Quests"),
    COMPLETED("Completed Quests");

    companion object {
        val DEFAULT_ORDER = listOf(PROGRESSION, SUMMARY, INCOMPLETE, COMPLETED)
        fun fromOrder(raw: List<String>): List<DashboardSection> {
            val parsed = raw.mapNotNull { key -> entries.firstOrNull { it.name == key } }.distinct()
            val missing = DEFAULT_ORDER.filterNot { it in parsed }
            return (parsed + missing).ifEmpty { DEFAULT_ORDER }
        }
    }
}

enum class ReportingPeriod(val label: String, val days: Int) {
    DAY("1 Day", 1),
    WEEK("1 Week", 7),
    MONTH("1 Month", 30),
    YEAR("1 Year", 365)
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val displayName: String = "Adventurer",
    val bio: String = "",
    val photoUrl: String = "crest_default",
    val selectedTitle: String = "Initiate",
    val globalXp: Long = 0L,
    val globalLevel: Long = 1L,
    val onboardingCompleted: Boolean = false,
    val tosAcceptedVersion: String = "",
    val tosAcceptedAtMillis: Long = 0L,
    val themeMode: String = ThemeMode.DARK.name,
    val accentKey: String = AccentKey.QUEST_GOLD.name,
    val soundEnabled: Boolean = true,
    val soundVolume: Double = 0.7,
    val animationsEnabled: Boolean = true,
    val notificationsEnabled: Boolean = false,
    val taskRemindersEnabled: Boolean = true,
    val morningSummaryEnabled: Boolean = true,
    val weeklySummaryEnabled: Boolean = true,
    val morningSummaryHour: Long = 8L,
    val morningSummaryMinute: Long = 0L,
    val dashboardOrder: List<String> = DashboardSection.DEFAULT_ORDER.map { it.name },
    val lastSettledDate: String = "",
    val effectiveTimeZone: String = "",
    val deletionRequestedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Category(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val description: String = "",
    val colorHex: String = "#168BFF",
    val iconKey: String = "star",
    val categoryXp: Long = 0L,
    val categoryLevel: Long = 1L,
    val archived: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TaskDefinition(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val notes: String = "",
    val categoryId: String = "",
    val priority: String = QuestPriority.MEDIUM.name,
    val xpValue: Long = QuestPriority.MEDIUM.xpReward,
    val assignedDate: String = "",
    val deadlineTime: String = "",
    val recurring: Boolean = false,
    val recurrenceType: String = RecurrenceType.NONE.name,
    val recurrenceDays: List<Long> = emptyList(),
    val recurrenceIntervalDays: Long = 1L,
    val recurrenceCustomDates: List<String> = emptyList(),
    val recurrenceEndDate: String = "",
    val recurrencePaused: Boolean = false,
    val recurrenceRestartDate: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TaskOccurrence(
    @DocumentId val id: String = "",
    val userId: String = "",
    val taskId: String = "",
    val title: String = "",
    val description: String = "",
    val notes: String = "",
    val categoryId: String = "",
    val priority: String = QuestPriority.MEDIUM.name,
    val xpValue: Long = QuestPriority.MEDIUM.xpReward,
    val scheduledDate: String = "",
    val originalDate: String = "",
    val deadlineTime: String = "",
    val recurring: Boolean = false,
    val status: String = OccurrenceStatus.PENDING.name,
    val awardedXp: Long = 0L,
    val completedAtMillis: Long = 0L,
    val settledAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class XpTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val occurrenceId: String = "",
    val taskId: String = "",
    val categoryId: String = "",
    val txType: String = XpTxType.COMPLETION_REWARD.name,
    val deltaXp: Long = 0L,
    val dateKey: String = "",
    val description: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UnlockedAchievement(
    @DocumentId val id: String = "",
    val userId: String = "",
    val achievementId: String = "",
    val title: String = "",
    val unlockedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditEvent(
    @DocumentId val id: String = "",
    val userId: String = "",
    val eventType: String = "",
    val detail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class DefaultCategoryTemplate(
    val id: String,
    val name: String,
    val description: String,
    val colorHex: String,
    val iconKey: String,
    val selectedByDefault: Boolean = true
)

val DEFAULT_CATEGORIES = listOf(
    DefaultCategoryTemplate(
        id = "cat_fitness",
        name = "Fitness",
        description = "Gym sessions, basketball, runs, mobility, and recovery.",
        colorHex = "#E65C4F",
        iconKey = "fitness"
    ),
    DefaultCategoryTemplate(
        id = "cat_academic",
        name = "Academic",
        description = "Study blocks, lectures, assignments, and research.",
        colorHex = "#168BFF",
        iconKey = "academic"
    ),
    DefaultCategoryTemplate(
        id = "cat_work",
        name = "Work & Craft",
        description = "Projects, deadlines, career growth, and deep focus.",
        colorHex = "#E9A928",
        iconKey = "work"
    ),
    DefaultCategoryTemplate(
        id = "cat_personal",
        name = "Personal Growth",
        description = "Reading, mindfulness, journaling, and life skills.",
        colorHex = "#00C2D1",
        iconKey = "personal"
    ),
    DefaultCategoryTemplate(
        id = "cat_health",
        name = "Health & Recovery",
        description = "Sleep discipline, hydration, meals, and check-ups.",
        colorHex = "#2ECC71",
        iconKey = "health"
    ),
    DefaultCategoryTemplate(
        id = "cat_finance",
        name = "Finance",
        description = "Budgeting, bills, savings targets, and reviews.",
        colorHex = "#9B72FF",
        iconKey = "finance"
    )
)

enum class AchievementGroup(val label: String) {
    COMPLETION("Completion"),
    PRIORITY("Priority"),
    PROGRESSION("Progression"),
    CONSISTENCY("Consistency"),
    MILESTONES("Milestones")
}

data class AchievementDefinition(
    val id: String,
    val title: String,
    val description: String,
    val requirementLabel: String,
    val group: AchievementGroup,
    val rewardTitle: String?,
    val targetValue: Int
)

data class AchievementProgress(
    val definition: AchievementDefinition,
    val currentValue: Int,
    val unlocked: Boolean,
    val unlockedAtMillis: Long = 0L
) {
    val progressFraction: Float
        get() = if (definition.targetValue <= 0) 0f
        else (currentValue.toFloat() / definition.targetValue.toFloat()).coerceIn(0f, 1f)
}

val ACHIEVEMENT_CATALOG = listOf(
    AchievementDefinition(
        id = "ach_first_quest",
        title = "First Scroll Sealed",
        description = "Complete your very first quest.",
        requirementLabel = "Complete 1 task",
        group = AchievementGroup.COMPLETION,
        rewardTitle = "Quest Seeker",
        targetValue = 1
    ),
    AchievementDefinition(
        id = "ach_ten_quests",
        title = "Seasoned Wayfarer",
        description = "Complete ten quests across your journey.",
        requirementLabel = "Complete 10 tasks",
        group = AchievementGroup.COMPLETION,
        rewardTitle = "Wayfarer",
        targetValue = 10
    ),
    AchievementDefinition(
        id = "ach_fifty_quests",
        title = "Guild Veteran",
        description = "Maintain strong execution across fifty quests.",
        requirementLabel = "Complete 50 tasks",
        group = AchievementGroup.COMPLETION,
        rewardTitle = "Guild Veteran",
        targetValue = 50
    ),
    AchievementDefinition(
        id = "ach_three_categories",
        title = "Versatile Champion",
        description = "Complete quests in at least three distinct categories.",
        requirementLabel = "3 active categories completed",
        group = AchievementGroup.COMPLETION,
        rewardTitle = "All-Rounder",
        targetValue = 3
    ),
    AchievementDefinition(
        id = "ach_high_five",
        title = "High Stakes",
        description = "Conquer five High priority or above quests.",
        requirementLabel = "Complete 5 High+ tasks",
        group = AchievementGroup.PRIORITY,
        rewardTitle = "Vanguard",
        targetValue = 5
    ),
    AchievementDefinition(
        id = "ach_first_urgent",
        title = "Against the Clock",
        description = "Complete an Urgent priority quest (+150 XP).",
        requirementLabel = "Complete 1 Urgent task",
        group = AchievementGroup.PRIORITY,
        rewardTitle = "Clutch Finisher",
        targetValue = 1
    ),
    AchievementDefinition(
        id = "ach_three_urgent",
        title = "Apex Resolver",
        description = "Clear three Urgent quests without hesitation.",
        requirementLabel = "Complete 3 Urgent tasks",
        group = AchievementGroup.PRIORITY,
        rewardTitle = "Apex Resolver",
        targetValue = 3
    ),
    AchievementDefinition(
        id = "ach_global_lvl_3",
        title = "Rising Legend",
        description = "Ascend to Global Level 3.",
        requirementLabel = "Reach Global Level 3",
        group = AchievementGroup.PROGRESSION,
        rewardTitle = "Rising Legend",
        targetValue = 3
    ),
    AchievementDefinition(
        id = "ach_global_lvl_5",
        title = "Arcane Ascendant",
        description = "Ascend to Global Level 5.",
        requirementLabel = "Reach Global Level 5",
        group = AchievementGroup.PROGRESSION,
        rewardTitle = "Ascendant",
        targetValue = 5
    ),
    AchievementDefinition(
        id = "ach_cat_lvl_3",
        title = "Domain Adept",
        description = "Raise any single category to Level 3.",
        requirementLabel = "Any category Level 3",
        group = AchievementGroup.PROGRESSION,
        rewardTitle = "Domain Adept",
        targetValue = 3
    ),
    AchievementDefinition(
        id = "ach_daily_three",
        title = "Focused Day",
        description = "Finish at least three quests within a single local day.",
        requirementLabel = "3 quests in one day",
        group = AchievementGroup.CONSISTENCY,
        rewardTitle = null,
        targetValue = 3
    ),
    AchievementDefinition(
        id = "ach_weekly_ten",
        title = "Weekly Vanguard",
        description = "Complete ten quests during a Sun–Sat week.",
        requirementLabel = "10 quests in one week",
        group = AchievementGroup.CONSISTENCY,
        rewardTitle = null,
        targetValue = 10
    ),
    AchievementDefinition(
        id = "ach_xp_500",
        title = "Vault of Ember",
        description = "Amass 500 total global XP.",
        requirementLabel = "Reach 500 Global XP",
        group = AchievementGroup.MILESTONES,
        rewardTitle = "Ember Bearer",
        targetValue = 500
    ),
    AchievementDefinition(
        id = "ach_xp_2500",
        title = "Sovereign of Time",
        description = "Amass 2,500 total global XP.",
        requirementLabel = "Reach 2,500 Global XP",
        group = AchievementGroup.MILESTONES,
        rewardTitle = "Sovereign",
        targetValue = 2500
    )
)

data class CosmeticReward(
    val id: String,
    val title: String,
    val typeLabel: String,
    val description: String,
    val requiredGlobalLevel: Long,
    val unlockAccentKey: AccentKey? = null,
    val titleGranted: String? = null
)

val COSMETIC_REWARD_CATALOG = listOf(
    CosmeticReward(
        id = "rew_title_initiate",
        title = "Initiate",
        typeLabel = "Profile Title",
        description = "Starting rank bestowed upon every new SideQuest traveler.",
        requiredGlobalLevel = 1L,
        titleGranted = "Initiate"
    ),
    CosmeticReward(
        id = "rew_title_strider",
        title = "Chronicle Strider",
        typeLabel = "Profile Title",
        description = "Unlocked while maintaining Global Level 2 or higher.",
        requiredGlobalLevel = 2L,
        titleGranted = "Chronicle Strider"
    ),
    CosmeticReward(
        id = "rew_accent_gold",
        title = "Gilded Crest Bearer",
        typeLabel = "Matte Gold Crest Title",
        description = "Display the gilded crest title while maintaining Global Level 2+.",
        requiredGlobalLevel = 2L,
        titleGranted = "Gilded Crest"
    ),
    CosmeticReward(
        id = "rew_accent_cyan",
        title = "Obsidian Seal",
        typeLabel = "Matte Gold Crest Title",
        description = "Wear the Obsidian Seal distinction while maintaining Level 3+.",
        requiredGlobalLevel = 3L,
        titleGranted = "Obsidian Seal"
    ),
    CosmeticReward(
        id = "rew_title_warden",
        title = "Iron Warden",
        typeLabel = "Profile Title",
        description = "Conditional title awarded while holding Global Level 4+.",
        requiredGlobalLevel = 4L,
        titleGranted = "Iron Warden"
    ),
    CosmeticReward(
        id = "rew_accent_crimson",
        title = "Aurelian Vanguard",
        typeLabel = "Matte Gold Crest Title",
        description = "Hold the Aurelian Vanguard rank while at Global Level 5+.",
        requiredGlobalLevel = 5L,
        titleGranted = "Aurelian Vanguard"
    ),
    CosmeticReward(
        id = "rew_title_grandmaster",
        title = "Grandmaster",
        typeLabel = "Profile Title",
        description = "Prestigious title reserved for travelers at Global Level 7+.",
        requiredGlobalLevel = 7L,
        titleGranted = "Grandmaster"
    )
)

sealed interface SideQuestEvent {
    data class XpEarned(val amount: Long, val taskTitle: String) : SideQuestEvent
    data class XpDeducted(val amount: Long, val reason: String) : SideQuestEvent
    data class LevelUp(val scopeLabel: String, val newLevel: Long) : SideQuestEvent
    data class LevelDown(val scopeLabel: String, val newLevel: Long) : SideQuestEvent
    data class AchievementUnlocked(val title: String, val rewardTitle: String?) : SideQuestEvent
    data class InfoMessage(val message: String) : SideQuestEvent
    data class ErrorMessage(val message: String) : SideQuestEvent
}
