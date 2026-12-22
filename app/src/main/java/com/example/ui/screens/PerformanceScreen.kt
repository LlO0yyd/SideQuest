package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.engine.DateHelper
import com.example.data.engine.ProgressionEngine
import com.example.data.model.Category
import com.example.data.model.ReportingPeriod
import com.example.data.model.TaskOccurrence
import com.example.data.model.UserProfile
import com.example.data.model.XpTransaction
import com.example.ui.components.CategoryBadge
import com.example.ui.components.CompletionBarChart
import com.example.ui.components.PriorityDistributionBars
import com.example.ui.components.SideQuestSegmentedControl
import com.example.ui.components.SideQuestTopBar
import com.example.ui.components.XpProgressBar
import com.example.ui.components.XpTrendChart
import com.example.ui.components.parseHexColor
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LocalSideQuestColors
import com.example.ui.theme.SideQuestRadius
import com.example.ui.theme.SideQuestSpacing

/**
 * PRD Section 10 Overall Performance & Category Drill-down.
 * Default period: 1 Week (Sunday through Saturday).
 */
@Composable
fun PerformanceScreen(
    profile: UserProfile,
    categories: List<Category>,
    occurrences: List<TaskOccurrence>,
    transactions: List<XpTransaction>,
    todayKey: String,
    showSidebarButton: Boolean,
    onOpenSidebar: () -> Unit
) {
    val ext = LocalSideQuestColors.current
    var period by remember { mutableStateOf(ReportingPeriod.WEEK) }
    var drillCategory by remember { mutableStateOf<Category?>(null) }

    BackHandler(enabled = drillCategory != null) {
        drillCategory = null
    }

    val snapshot = remember(period, todayKey, occurrences, transactions, categories, drillCategory) {
        ProgressionEngine.buildPerformanceSnapshot(
            period = period,
            todayKey = todayKey,
            occurrences = occurrences,
            transactions = transactions,
            categories = categories,
            filterCategoryId = drillCategory?.id
        )
    }

    val chartColor = drillCategory?.let { parseHexColor(it.colorHex, ext.gold) } ?: ext.gold

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SideQuestTopBar(
                title = drillCategory?.name ?: "Overall Performance",
                subtitle = "${DateHelper.formatShortDate(snapshot.rangeStart)} – ${DateHelper.formatShortDate(snapshot.rangeEnd)}",
                showSidebarButton = showSidebarButton && drillCategory == null,
                onOpenSidebar = onOpenSidebar,
                globalLevel = profile.globalLevel,
                trailingAction = if (drillCategory != null) {
                    {
                        IconButton(onClick = { drillCategory = null }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to overall performance")
                        }
                    }
                } else null
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().widthIn(max = 800.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    SideQuestSegmentedControl(
                        items = ReportingPeriod.entries,
                        selectedItem = period,
                        labelProvider = { it.label },
                        onItemSelected = { period = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // KPI Grid
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatCard("XP Earned", "+${snapshot.xpEarned}", ext.success, Modifier.weight(1f))
                            StatCard("XP Deducted", "${snapshot.xpDeducted}", ext.danger, Modifier.weight(1f))
                            StatCard(
                                "Net XP",
                                if (snapshot.netXp >= 0) "+${snapshot.netXp}" else "${snapshot.netXp}",
                                if (snapshot.netXp >= 0) ext.goldBright else ext.danger,
                                Modifier.weight(1f)
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatCard("Completed", snapshot.completedCount.toString(), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                            StatCard("Incomplete", snapshot.incompleteCount.toString(), MaterialTheme.colorScheme.onSurfaceVariant, Modifier.weight(1f))
                            StatCard(
                                "Rate",
                                "${(snapshot.completionRate * 100).toInt()}%",
                                ext.goldBright,
                                Modifier.weight(1f)
                            )
                        }
                    }
                }

                // XP Trend Chart
                item {
                    ChartCard(title = if (drillCategory != null) "${drillCategory!!.name} XP Trend" else "Net XP Over Time") {
                        XpTrendChart(buckets = snapshot.series, lineColor = chartColor)
                    }
                }

                // Completion Trend Chart
                item {
                    ChartCard(title = "Task Completion Trends") {
                        CompletionBarChart(buckets = snapshot.series)
                    }
                }

                // Priority Breakdown
                item {
                    ChartCard(title = "Completed by Priority") {
                        PriorityDistributionBars(entries = snapshot.byPriority)
                    }
                }

                // Category Level Progress & Drill-down (only on top-level view)
                if (drillCategory == null && snapshot.categoryBreakdown.isNotEmpty()) {
                    item {
                        Text(
                            "Category Performance (Tap to Drill Down)",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    snapshot.categoryBreakdown.forEach { stat ->
                        item(key = "cat_stat_${stat.category.id}") {
                            val prog = ProgressionEngine.xpProgressWithinLevel(stat.category.categoryXp)
                            val cColor = parseHexColor(stat.category.colorHex, MaterialTheme.colorScheme.primary)
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { drillCategory = stat.category }
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CategoryBadge(stat.category.name, stat.category.colorHex, stat.category.iconKey)
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                "Lvl ${prog.level} · ${(stat.completionRate * 100).toInt()}%",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Icon(
                                                Icons.Rounded.ChevronRight,
                                                contentDescription = "Open category analytics",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    XpProgressBar(
                                        fraction = prog.fraction,
                                        height = 7.dp,
                                        startColor = cColor,
                                        endColor = ext.gold,
                                        progressDescription = "${stat.category.name} Level ${prog.level} progress",
                                        valueDescription = "${prog.xpIntoLevel} of ${prog.xpRequiredForNext} XP toward Level ${prog.level + 1}"
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            "${stat.completed} done · ${stat.incomplete} incomplete",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            "Period Net: ${if (stat.netXp >= 0) "+${stat.netXp}" else "${stat.netXp}"} XP",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (stat.netXp >= 0) ext.goldBright else ext.danger
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else if (drillCategory != null) {
                    val catProg = ProgressionEngine.xpProgressWithinLevel(drillCategory!!.categoryXp)
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, chartColor.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Category Progression", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Level ${catProg.level} · ${catProg.totalXp} Total XP",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = chartColor
                                )
                                XpProgressBar(
                                    fraction = catProg.fraction,
                                    startColor = chartColor,
                                    endColor = ext.gold,
                                    progressDescription = "${drillCategory!!.name} Level ${catProg.level} progress",
                                    valueDescription = "${catProg.xpIntoLevel} of ${catProg.xpRequiredForNext} XP toward Level ${catProg.level + 1}"
                                )
                                Text(
                                    "${catProg.xpIntoLevel} / ${catProg.xpRequiredForNext} XP toward Level ${catProg.level + 1}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(40.dp)) }
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(SideQuestRadius.card - 2.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(SideQuestSpacing.md), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = color,
                maxLines = 1
            )
            Text(
                label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ChartCard(title: String, content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            content()
        }
    }
}
