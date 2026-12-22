package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.engine.ChartBucket
import com.example.data.model.QuestPriority
import com.example.ui.theme.LocalAnimationsEnabled
import com.example.ui.theme.LocalSideQuestColors
import com.example.ui.theme.SideQuestRadius
import kotlin.math.max

/**
 * Responsive Compose Canvas geometric polyline chart showing net XP trend over time
 * with sharp diamond nodes and zero glow/area gradients.
 */
@Composable
fun XpTrendChart(
    buckets: List<ChartBucket>,
    modifier: Modifier = Modifier,
    lineColor: Color = LocalSideQuestColors.current.gold
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val dotCoreColor = MaterialTheme.colorScheme.surface
    val negColor = LocalSideQuestColors.current.danger

    Column(modifier = modifier.fillMaxWidth()) {
        if (buckets.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "No XP activity in this period yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            return
        }
        val values = buckets.map { it.netXp.toFloat() }
        val totalNet = buckets.sumOf { it.netXp }
        val minBucket = buckets.minByOrNull { it.netXp }
        val maxBucket = buckets.maxByOrNull { it.netXp }
        val chartSummary = buildString {
            append("Net XP trend chart across ${buckets.size} periods. ")
            append("Total net ${if (totalNet >= 0) "plus $totalNet" else "$totalNet"} XP.")
            if (minBucket != null && maxBucket != null) {
                append(" Lowest: ${minBucket.label} with ${minBucket.netXp} XP. Highest: ${maxBucket.label} with ${maxBucket.netXp} XP.")
            }
        }
        val maxAbs = max(50f, values.maxOfOrNull { kotlin.math.abs(it) } ?: 50f)
        val minV = values.minOrNull()?.coerceAtMost(0f) ?: 0f
        val maxV = values.maxOrNull()?.coerceAtLeast(maxAbs * 0.65f) ?: maxAbs
        val span = (maxV - minV).coerceAtLeast(10f)

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(164.dp)
                .padding(vertical = 6.dp)
                .semantics { contentDescription = chartSummary }
        ) {
            val w = size.width
            val h = size.height
            val padX = 10.dp.toPx()
            val padY = 10.dp.toPx()
            val usableW = (w - padX * 2).coerceAtLeast(1f)
            val usableH = (h - padY * 2).coerceAtLeast(1f)
            val gridStroke = 1.dp.toPx()

            // Crisp horizontal guide lines
            for (i in 0..3) {
                val y = padY + usableH * (i / 3f)
                drawLine(
                    color = gridColor.copy(alpha = 0.72f),
                    start = Offset(padX, y),
                    end = Offset(w - padX, y),
                    strokeWidth = gridStroke
                )
            }

            // Zero baseline if negative values exist
            val zeroY = (padY + usableH * ((maxV - 0f) / span)).coerceIn(padY, h - padY)
            if (minV < 0f) {
                drawLine(
                    color = negColor.copy(alpha = 0.6f),
                    start = Offset(padX, zeroY),
                    end = Offset(w - padX, zeroY),
                    strokeWidth = 1.25.dp.toPx()
                )
            }

            val stepX = if (buckets.size > 1) usableW / (buckets.size - 1) else 0f
            val points = values.mapIndexed { idx, v ->
                val x = if (buckets.size > 1) padX + idx * stepX else w / 2f
                val y = padY + usableH * ((maxV - v) / span)
                Offset(x, y)
            }

            if (points.size > 1) {
                val linePath = Path().apply {
                    moveTo(points.first().x, points.first().y)
                    for (i in 1 until points.size) {
                        lineTo(points[i].x, points[i].y)
                    }
                }
                drawPath(
                    path = linePath,
                    color = lineColor,
                    style = Stroke(
                        width = 2.dp.toPx(),
                        cap = StrokeCap.Square,
                        join = StrokeJoin.Miter
                    )
                )
            }

            val nodeRadius = 4.5.dp.toPx()
            val innerNodeRadius = 2.dp.toPx()
            points.forEachIndexed { idx, pt ->
                val c = if (values[idx] < 0f) negColor else lineColor
                if (buckets.size <= 12 || idx == points.lastIndex) {
                    val diamond = Path().apply {
                        moveTo(pt.x, pt.y - nodeRadius)
                        lineTo(pt.x + nodeRadius, pt.y)
                        lineTo(pt.x, pt.y + nodeRadius)
                        lineTo(pt.x - nodeRadius, pt.y)
                        close()
                    }
                    drawPath(path = diamond, color = c)
                    val innerDiamond = Path().apply {
                        moveTo(pt.x, pt.y - innerNodeRadius)
                        lineTo(pt.x + innerNodeRadius, pt.y)
                        lineTo(pt.x, pt.y + innerNodeRadius)
                        lineTo(pt.x - innerNodeRadius, pt.y)
                        close()
                    }
                    drawPath(path = innerDiamond, color = dotCoreColor)
                }
            }
        }

        val labelStep = max(1, (buckets.size + 5) / 6)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            buckets.forEachIndexed { idx, b ->
                val showLabel = idx == 0 || idx == buckets.lastIndex || (idx % labelStep == 0 && idx < buckets.lastIndex - 1)
                if (showLabel) {
                    Text(
                        text = b.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Clip
                    )
                }
            }
        }
    }
}

/**
 * Dual-bar chart comparing Completed (matte gold) vs Incomplete (muted crimson) tasks per bucket.
 */
@Composable
fun CompletionBarChart(
    buckets: List<ChartBucket>,
    modifier: Modifier = Modifier
) {
    val ext = LocalSideQuestColors.current
    val animationsOn = LocalAnimationsEnabled.current
    val doneColor = ext.functionalBlueBright
    val missColor = ext.danger.copy(alpha = 0.85f)
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f)
    val baselineColor = MaterialTheme.colorScheme.outlineVariant

    val barProgress = remember(buckets) { Animatable(if (animationsOn) 0f else 1f) }
    LaunchedEffect(buckets, animationsOn) {
        if (!animationsOn) {
            barProgress.snapTo(1f)
        } else {
            barProgress.snapTo(0f)
            barProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing)
            )
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        val maxVal = max(1, buckets.maxOfOrNull { max(it.completed, it.incomplete) } ?: 1)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendMark(doneColor, "Completed")
            LegendMark(missColor, "Incomplete / Missed")
        }
        val totalCompleted = buckets.sumOf { it.completed }
        val totalIncomplete = buckets.sumOf { it.incomplete }
        val completionSummary = if (buckets.isEmpty()) {
            "Task completion bar chart with no activity recorded in this period."
        } else {
            val peakBucket = buckets.maxByOrNull { it.completed }
            buildString {
                append("Task completion bar chart across ${buckets.size} periods. ")
                append("$totalCompleted completed and $totalIncomplete incomplete or missed.")
                if (peakBucket != null && peakBucket.completed > 0) {
                    append(" Highest completion: ${peakBucket.label} with ${peakBucket.completed} completed.")
                }
            }
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .semantics { contentDescription = completionSummary }
        ) {
            if (buckets.isEmpty()) return@Canvas
            val slotW = size.width / buckets.size.toFloat()
            val barW = (slotW * 0.28f).coerceIn(4.dp.toPx(), 16.dp.toPx())
            val gap = 3.dp.toPx()
            val maxH = size.height - 8.dp.toPx()
            val radius = CornerRadius(2.dp.toPx(), 2.dp.toPx())

            drawLine(
                color = baselineColor,
                start = Offset(0f, size.height),
                end = Offset(size.width, size.height),
                strokeWidth = 1.dp.toPx()
            )

            val progress = barProgress.value
            buckets.forEachIndexed { idx, b ->
                val centerX = slotW * idx + slotW / 2f
                val doneH = (b.completed.toFloat() / maxVal.toFloat()) * maxH * progress
                val incH = (b.incomplete.toFloat() / maxVal.toFloat()) * maxH * progress
                val minStub = 3.dp.toPx()

                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(centerX - barW - gap / 2f, size.height - maxH),
                    size = Size(barW, maxH),
                    cornerRadius = radius
                )
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(centerX + gap / 2f, size.height - maxH),
                    size = Size(barW, maxH),
                    cornerRadius = radius
                )

                drawRoundRect(
                    color = if (b.completed > 0) doneColor else Color.Transparent,
                    topLeft = Offset(centerX - barW - gap / 2f, size.height - doneH.coerceAtLeast(minStub)),
                    size = Size(barW, doneH.coerceAtLeast(minStub)),
                    cornerRadius = radius
                )
                drawRoundRect(
                    color = if (b.incomplete > 0) missColor else Color.Transparent,
                    topLeft = Offset(centerX + gap / 2f, size.height - incH.coerceAtLeast(minStub)),
                    size = Size(barW, incH.coerceAtLeast(minStub)),
                    cornerRadius = radius
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        val labelStep = max(1, (buckets.size + 5) / 6)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            buckets.forEachIndexed { idx, b ->
                val showLabel = idx == 0 || idx == buckets.lastIndex || (idx % labelStep == 0 && idx < buckets.lastIndex - 1)
                if (showLabel) {
                    Text(
                        text = b.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendMark(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(color)
        )
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun PriorityDistributionBars(
    entries: List<Pair<QuestPriority, Int>>,
    modifier: Modifier = Modifier
) {
    val ext = LocalSideQuestColors.current
    val animationsOn = LocalAnimationsEnabled.current
    val maxCount = max(1, entries.maxOfOrNull { it.second } ?: 1)
    val totalCount = entries.sumOf { it.second }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = "Completed quests by priority breakdown, $totalCount total completed."
            },
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        entries.forEach { (priority, count) ->
            val priorityColor = ext.priorityColor(priority)
            val fraction = (count.toFloat() / maxCount.toFloat()).coerceIn(0f, 1f)
            val animatedFraction by animateFloatAsState(
                targetValue = fraction,
                animationSpec = tween(
                    durationMillis = if (animationsOn) 800 else 0,
                    easing = FastOutSlowInEasing
                ),
                label = "prio_bar_${priority.name}"
            )
            val trackShape = RoundedCornerShape(SideQuestRadius.badge)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {
                        contentDescription = "${priority.displayName} priority"
                        stateDescription = "$count completed"
                        progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f)
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.width(84.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(RoundedCornerShape(1.dp))
                            .background(priorityColor)
                    )
                    Text(
                        text = priority.displayName,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clearAndSetSemantics {}
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(8.dp)
                        .clip(trackShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                ) {
                    if (animatedFraction > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedFraction)
                                .height(8.dp)
                                .clip(RoundedCornerShape(SideQuestRadius.xs))
                                .background(priorityColor)
                        )
                    }
                }
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = if (count > 0) priorityColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(28.dp).clearAndSetSemantics {}
                )
            }
        }
    }
}
