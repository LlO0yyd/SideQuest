package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.engine.DateHelper
import com.example.data.engine.ProgressionEngine
import com.example.data.model.Category
import com.example.data.model.DashboardSection
import com.example.data.model.OccurrenceStatus
import com.example.data.model.QuestPriority
import com.example.data.model.TaskOccurrence
import com.example.data.model.UserProfile
import com.example.data.model.XpTransaction
import com.example.ui.components.CategoryBadge
import com.example.ui.components.ConfirmQuestActionDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PriorityBadge
import com.example.ui.components.SideQuestGlassCard
import com.example.ui.components.SideQuestHexCrest
import com.example.ui.components.SideQuestTopBar
import com.example.ui.components.XpProgressBar
import com.example.ui.components.rememberAnimatedMetricInt
import com.example.ui.components.sideQuestPressScale
import com.example.ui.theme.LocalAnimationsEnabled
import com.example.ui.theme.LocalSideQuestColors
import com.example.ui.theme.SideQuestMetricTextStyle
import com.example.ui.theme.SideQuestRadius
import com.example.ui.theme.SideQuestSpacing
import androidx.compose.ui.graphics.graphicsLayer

/**
 * PRD Section 5 Dashboard:
 * - Current date, Global level, Global XP progression
 * - Today's assigned, completed, remaining, XP earned, XP deducted, Net XP
 * - Incomplete tasks prominent, sorted by priority
 * - Completed tasks collapsible
 */
@Composable
fun DashboardScreen(
    profile: UserProfile,
    categories: List<Category>,
    occurrences: List<TaskOccurrence>,
    transactions: List<XpTransaction>,
    todayKey: String,
    showSidebarButton: Boolean,
    onOpenSidebar: () -> Unit,
    onCompleteConfirmed: (TaskOccurrence) -> Unit,
    onOpenTasks: () -> Unit
) {
    val ext = LocalSideQuestColors.current
    val categoryMap = remember(categories) { categories.associateBy { it.id } }

    val todayOccurrences = remember(occurrences, todayKey) {
        occurrences.filter {
            it.scheduledDate == todayKey &&
                OccurrenceStatus.fromRaw(it.status) != OccurrenceStatus.DELETED
        }
    }
    val incompleteToday = remember(todayOccurrences) {
        todayOccurrences
            .filter { OccurrenceStatus.fromRaw(it.status) == OccurrenceStatus.PENDING }
            .sortedByDescending { QuestPriority.fromRaw(it.priority).sortRank }
    }
    val completedToday = remember(todayOccurrences) {
        todayOccurrences
            .filter { OccurrenceStatus.fromRaw(it.status) == OccurrenceStatus.COMPLETED }
            .sortedByDescending { it.completedAtMillis }
    }

    val todayTx = remember(transactions, todayKey) {
        transactions.filter { it.dateKey == todayKey }
    }
    val xpEarnedToday = remember(todayTx) { todayTx.filter { it.deltaXp > 0 }.sumOf { it.deltaXp } }
    val xpDeductedToday = remember(todayTx) { todayTx.filter { it.deltaXp < 0 }.sumOf { it.deltaXp } }
    val netXpToday = xpEarnedToday + xpDeductedToday

    val levelProgress = remember(profile.globalXp) {
        ProgressionEngine.xpProgressWithinLevel(profile.globalXp)
    }

    val completionFraction = remember(todayOccurrences.size, completedToday.size) {
        if (todayOccurrences.isEmpty()) 0f
        else completedToday.size.toFloat() / todayOccurrences.size.toFloat()
    }

    val sectionOrder = remember(profile.dashboardOrder) {
        DashboardSection.fromOrder(profile.dashboardOrder)
    }

    var completedExpanded by remember { mutableStateOf(false) }
    var pendingConfirm by remember { mutableStateOf<TaskOccurrence?>(null) }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            SideQuestTopBar(
                title = "Dashboard",
                subtitle = DateHelper.formatDisplayDate(todayKey),
                showSidebarButton = showSidebarButton,
                onOpenSidebar = onOpenSidebar,
                globalLevel = levelProgress.level
            )
        },
        floatingActionButton = {
            val fabInteraction = remember { MutableInteractionSource() }
            FloatingActionButton(
                onClick = onOpenTasks,
                interactionSource = fabInteraction,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(SideQuestRadius.control),
                modifier = Modifier
                    .sideQuestPressScale(fabInteraction)
                    .testTag("dashboard_add_quest_fab")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Manage or add quests")
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                sectionOrder.forEach { section ->
                    when (section) {
                        DashboardSection.PROGRESSION -> item(key = "progression") {
                            val animatedTotalXp = rememberAnimatedMetricInt(
                                target = levelProgress.totalXp.toInt(),
                                label = "dash_total_xp"
                            )
                            val animatedIntoLevel = rememberAnimatedMetricInt(
                                target = levelProgress.xpIntoLevel.toInt(),
                                label = "dash_xp_into_level"
                            )
                            SideQuestGlassCard(
                                shape = RoundedCornerShape(SideQuestRadius.hero),
                                elevated = true,
                                accentBorder = ext.gold,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(SideQuestSpacing.lg),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(SideQuestRadius.badge),
                                                color = ext.goldContainer,
                                                border = BorderStroke(0.5.dp, ext.gold.copy(alpha = 0.45f))
                                            ) {
                                                Text(
                                                    text = profile.selectedTitle.ifBlank { "Initiate" }.uppercase(),
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        letterSpacing = 0.8.sp
                                                    ),
                                                    color = ext.goldBright,
                                                    maxLines = 1,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                            Text(
                                                text = "Level ${levelProgress.level}",
                                                style = MaterialTheme.typography.displayMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "$animatedTotalXp Total XP accumulated",
                                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(SideQuestRadius.control),
                                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                                            border = BorderStroke(1.dp, ext.gold.copy(alpha = 0.55f)),
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                SideQuestHexCrest(
                                                    modifier = Modifier.size(30.dp),
                                                    strokeColor = ext.gold,
                                                    coreColor = ext.goldBright,
                                                    description = "SideQuest Crest"
                                                )
                                            }
                                        }
                                    }

                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        XpProgressBar(
                                            fraction = levelProgress.fraction,
                                            height = 8.dp,
                                            fillColor = MaterialTheme.colorScheme.primary,
                                            progressDescription = "Global Level ${levelProgress.level} progress",
                                            valueDescription = "${levelProgress.xpIntoLevel} of ${levelProgress.xpRequiredForNext} XP toward Level ${levelProgress.level + 1}, ${(levelProgress.fraction * 100).toInt()} percent"
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "${(levelProgress.fraction * 100).toInt()}% to Level ${levelProgress.level + 1}",
                                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = "$animatedIntoLevel / ${levelProgress.xpRequiredForNext} XP",
                                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                                color = ext.goldBright
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        DashboardSection.SUMMARY -> item(key = "summary") {
                            val animatedNetXp = rememberAnimatedMetricInt(
                                target = netXpToday.toInt(),
                                label = "dash_net_xp"
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Max),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Left Glass Panel: Daily Quest Ring (Electric Blue functional progress)
                                SideQuestGlassCard(
                                    shape = RoundedCornerShape(SideQuestRadius.card),
                                    modifier = Modifier
                                        .weight(1.08f)
                                        .fillMaxHeight()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = "TODAY'S QUESTS",
                                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            DailyCompletionRing(
                                                fraction = completionFraction,
                                                label = "${(completionFraction * 100).toInt()}%",
                                                completedCount = completedToday.size,
                                                totalCount = todayOccurrences.size,
                                                ringColor = ext.functionalBlueBright,
                                                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                                            )
                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                CompactStatLine("Assigned", todayOccurrences.size.toString(), MaterialTheme.colorScheme.onSurface)
                                                CompactStatLine("Done", completedToday.size.toString(), ext.success)
                                                CompactStatLine("Left", incompleteToday.size.toString(), ext.functionalBlueBright)
                                            }
                                        }
                                    }
                                }

                                // Right Glass Panel: Today's XP Ledger (Matte Gold RPG balance)
                                SideQuestGlassCard(
                                    shape = RoundedCornerShape(SideQuestRadius.card),
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = "TODAY'S NET XP",
                                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = if (animatedNetXp >= 0) "+$animatedNetXp" else "$animatedNetXp",
                                                style = SideQuestMetricTextStyle,
                                                color = if (netXpToday >= 0) ext.goldBright else ext.danger,
                                                maxLines = 1
                                            )
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            CompactStatLine("Earned", "+$xpEarnedToday", ext.success)
                                            CompactStatLine("Deducted", "$xpDeductedToday", ext.danger)
                                        }
                                    }
                                }
                            }
                        }

                        DashboardSection.INCOMPLETE -> item(key = "incomplete") {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "Active Quests",
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(SideQuestRadius.badge),
                                            color = ext.functionalBlueContainer,
                                            border = BorderStroke(0.5.dp, ext.functionalBlueBright.copy(alpha = 0.45f))
                                        ) {
                                            Text(
                                                text = incompleteToday.size.toString(),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                color = ext.onFunctionalBlueContainer,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "By priority",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                if (incompleteToday.isEmpty()) {
                                    EmptyStateCard(
                                        icon = Icons.Rounded.TaskAlt,
                                        title = if (completedToday.isNotEmpty()) "All Today's Quests Cleared!" else "No Quests Scheduled Today",
                                        subtitle = if (completedToday.isNotEmpty())
                                            "Outstanding discipline. Rest well or forge a bonus quest."
                                        else "Tap below to create your first quest for today.",
                                        actionLabel = "Open Tasks",
                                        onAction = onOpenTasks
                                    )
                                } else {
                                    incompleteToday.forEach { occ ->
                                        val cat = categoryMap[occ.categoryId]
                                        DashboardQuestCard(
                                            occurrence = occ,
                                            categoryName = cat?.name ?: "General",
                                            categoryColorHex = cat?.colorHex ?: "#C9A45C",
                                            categoryIconKey = cat?.iconKey ?: "star",
                                            onTapComplete = { pendingConfirm = occ }
                                        )
                                    }
                                }
                            }
                        }

                        DashboardSection.COMPLETED -> item(key = "completed") {
                            val animationsOn = LocalAnimationsEnabled.current
                            val chevronRotation by animateFloatAsState(
                                targetValue = if (completedExpanded) 180f else 0f,
                                animationSpec = tween(durationMillis = if (animationsOn) 200 else 0),
                                label = "completed_chevron"
                            )
                            SideQuestGlassCard(
                                shape = RoundedCornerShape(SideQuestRadius.card),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { completedExpanded = !completedExpanded }
                                            .padding(horizontal = 16.dp, vertical = 14.dp)
                                            .testTag("completed_section_toggle"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                Icons.Outlined.CheckCircle,
                                                contentDescription = null,
                                                tint = if (completedToday.isNotEmpty()) ext.success else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = "Completed Today (${completedToday.size})",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Rounded.ExpandMore,
                                            contentDescription = if (completedExpanded) "Collapse completed" else "Expand completed",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.graphicsLayer { rotationZ = chevronRotation }
                                        )
                                    }
                                    val renderCompletedList: @Composable () -> Unit = {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            HorizontalDivider(
                                                color = ext.glassBorderBottom,
                                                modifier = Modifier.padding(bottom = 4.dp)
                                            )
                                            if (completedToday.isEmpty()) {
                                                Text(
                                                    "No quests completed yet today.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(4.dp)
                                                )
                                            } else {
                                                completedToday.forEach { occ ->
                                                    val cat = categoryMap[occ.categoryId]
                                                    CompletedQuestRow(
                                                        occurrence = occ,
                                                        categoryName = cat?.name ?: "General",
                                                        categoryColorHex = cat?.colorHex ?: "#C9A45C",
                                                        categoryIconKey = cat?.iconKey ?: "star"
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (animationsOn) {
                                        AnimatedVisibility(visible = completedExpanded) {
                                            renderCompletedList()
                                        }
                                    } else if (completedExpanded) {
                                        renderCompletedList()
                                    }
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(76.dp)) }
            }
        }
    }

    pendingConfirm?.let { occ ->
        val prio = QuestPriority.fromRaw(occ.priority)
        ConfirmQuestActionDialog(
            title = "Confirm Completion",
            message = "Mark \"${occ.title}\" as completed and claim +${prio.xpReward} XP to both Global and category balances?",
            confirmLabel = "Claim +${prio.xpReward} XP",
            confirmContainerColor = ext.gold,
            confirmContentColor = ext.onGold,
            onConfirm = {
                pendingConfirm = null
                onCompleteConfirmed(occ)
            },
            onDismiss = { pendingConfirm = null }
        )
    }
}

@Composable
private fun DailyCompletionRing(
    fraction: Float,
    label: String,
    completedCount: Int,
    totalCount: Int,
    ringColor: Color,
    trackColor: Color
) {
    val animationsOn = LocalAnimationsEnabled.current
    val clamped = fraction.coerceIn(0f, 1f)
    val animatedClamped by animateFloatAsState(
        targetValue = clamped,
        animationSpec = tween(durationMillis = if (animationsOn) 850 else 0, easing = FastOutSlowInEasing),
        label = "daily_ring_arc"
    )
    Box(
        modifier = Modifier
            .size(58.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = "Daily quest completion"
                stateDescription = "$completedCount of $totalCount quests completed, $label"
                progressBarRangeInfo = ProgressBarRangeInfo(clamped, 0f..1f)
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 4.5.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            if (animatedClamped > 0f) {
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = 360f * animatedClamped,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.clearAndSetSemantics {}
        )
    }
}

@Composable
private fun CompactStatLine(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = valueColor,
            maxLines = 1
        )
    }
}

@Composable
private fun DashboardQuestCard(
    occurrence: TaskOccurrence,
    categoryName: String,
    categoryColorHex: String,
    categoryIconKey: String,
    onTapComplete: () -> Unit
) {
    val prio = QuestPriority.fromRaw(occurrence.priority)
    val ext = LocalSideQuestColors.current
    val prioColor = ext.priorityColor(prio)
    val cardInteraction = remember { MutableInteractionSource() }
    Surface(
        onClick = onTapComplete,
        interactionSource = cardInteraction,
        shape = RoundedCornerShape(SideQuestRadius.card),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .sideQuestPressScale(cardInteraction)
            .testTag("dashboard_quest_${occurrence.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .fillMaxHeight()
                    .background(prioColor)
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier.size(48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(SideQuestRadius.badge))
                            .border(1.5.dp, prioColor, RoundedCornerShape(SideQuestRadius.badge))
                            .background(prioColor.copy(alpha = 0.08f))
                            .semantics { contentDescription = "Complete quest" }
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = occurrence.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        Surface(
                            shape = RoundedCornerShape(SideQuestRadius.badge),
                            color = ext.goldContainer,
                            border = BorderStroke(0.5.dp, ext.gold.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "+${prio.xpReward}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = ext.goldBright,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                    if (occurrence.description.isNotBlank()) {
                        Text(
                            text = occurrence.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PriorityBadge(prio, showXp = false)
                        CategoryBadge(categoryName, categoryColorHex, categoryIconKey)
                        if (occurrence.deadlineTime.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Schedule,
                                    contentDescription = "Deadline",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    occurrence.deadlineTime,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompletedQuestRow(
    occurrence: TaskOccurrence,
    categoryName: String,
    categoryColorHex: String,
    categoryIconKey: String
) {
    val ext = LocalSideQuestColors.current
    Surface(
        shape = RoundedCornerShape(SideQuestRadius.badge),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                Icons.Outlined.CheckCircle,
                contentDescription = "Completed",
                tint = ext.success,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = occurrence.title,
                    style = MaterialTheme.typography.bodyMedium.copy(textDecoration = TextDecoration.LineThrough),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                CategoryBadge(categoryName, categoryColorHex, categoryIconKey)
            }
            Text(
                text = "+${occurrence.awardedXp} XP",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = ext.goldBright
            )
        }
    }
}
