package com.example.ui.components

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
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
import com.example.ui.theme.LocalSideQuestColors
import kotlin.math.max

/**
 * Responsive Compose Canvas smooth curve + area chart showing net XP trend over time.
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

            // Horizontal guide lines
            for (i in 0..3) {
                val y = padY + usableH * (i / 3f)
                drawLine(
                    color = gridColor.copy(alpha = 0.65f),
                    start = Offset(padX, y),
                    end = Offset(w - padX, y),
                    strokeWidth = gridStroke
                )
            }

            // Zero baseline if negative values exist
            val zeroY = (padY + usableH * ((maxV - 0f) / span)).coerceIn(padY, h - padY)
            if (minV < 0f) {
                drawLine(
                    color = negColor.copy(alpha = 0.55f),
                    start = Offset(padX, zeroY),
                    end = Offset(w - padX, zeroY),
                    strokeWidth = 1.5.dp.toPx()
                )
            }

            val stepX = if (buckets.size > 1) usableW / (buckets.size - 1) else 0f
            val points = values.mapIndexed { idx, v ->
                val x = if (buckets.size > 1) padX + idx * stepX else w / 2f
                val y = padY + usableH * ((maxV - v) / span)
                Offset(x, y)
            }

            if (points.size > 1) {
                val curvePath = Path().apply {
                    moveTo(points.first().x, points.first().y)
                    for (i in 1 until points.size) {
                        val prev = points[i - 1]
                        val curr = points[i]
                        val midX = (prev.x + curr.x) / 2f
                        cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                    }
                }
                val areaPath = Path().apply {
                    moveTo(points.first().x, zeroY)
                    lineTo(points.first().x, points.first().y)
                    for (i in 1 until points.size) {
                        val prev = points[i - 1]
                        val curr = points[i]
                        val midX = (prev.x + curr.x) / 2f
                        cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                    }
                    lineTo(points.last().x, zeroY)
                    close()
                }
                drawPath(
                    path = areaPath,
                    brush = Brush.verticalGradient(
                        listOf(lineColor.copy(alpha = 0.30f), lineColor.copy(alpha = 0.02f))
                    )
                )
                drawPath(
                    path = curvePath,
                    color = lineColor,
                    style = Stroke(
                        width = 2.5.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }

            val outerRadius = 4.5.dp.toPx()
            val innerRadius = 2.dp.toPx()
            val haloRadius = 8.dp.toPx()
            points.forEachIndexed { idx, pt ->
                val c = if (values[idx] < 0f) negColor else lineColor
                if (buckets.size <= 12 || idx == points.lastIndex) {
                    if (idx == points.lastIndex) {
                        drawCircle(color = c.copy(alpha = 0.22f), radius = haloRadius, center = pt)
                    }
                    drawCircle(color = c, radius = outerRadius, center = pt)
                    drawCircle(color = dotCoreColor, radius = innerRadius, center = pt)
                }
            }
        }

        // Aligned axis labels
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
 * Dual-bar chart comparing Completed vs Incomplete tasks per bucket.
 */
@Composable
fun CompletionBarChart(
    buckets: List<ChartBucket>,
    modifier: Modifier = Modifier
) {
    val doneColor = MaterialTheme.colorScheme.primary
    val missColor = LocalSideQuestColors.current.danger.copy(alpha = 0.85f)
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.5f)
    val baselineColor = MaterialTheme.colorScheme.outlineVariant

    Column(modifier = modifier.fillMaxWidth()) {
        val maxVal = max(1, buckets.maxOfOrNull { max(it.completed, it.incomplete) } ?: 1)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendDot(doneColor, "Completed")
            LegendDot(missColor, "Incomplete / Missed")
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
            val radius = CornerRadius(4.dp.toPx(), 4.dp.toPx())

            drawLine(
                color = baselineColor,
                start = Offset(0f, size.height),
                end = Offset(size.width, size.height),
                strokeWidth = 1.dp.toPx()
            )

            buckets.forEachIndexed { idx, b ->
                val centerX = slotW * idx + slotW / 2f
                val doneH = (b.completed.toFloat() / maxVal.toFloat()) * maxH
                val incH = (b.incomplete.toFloat() / maxVal.toFloat()) * maxH
                val minStub = 3.dp.toPx()

                // Subtle slot guides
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
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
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
                            .size(7.dp)
                            .clip(CircleShape)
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
                        .height(10.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                ) {
                    if (count > 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction)
                                .height(10.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(priorityColor.copy(alpha = 0.78f), priorityColor)
                                    )
                                )
                        )
                    }
                }
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (count > 0) priorityColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(26.dp).clearAndSetSemantics {}
                )
            }
        }
    }
}
