package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalSideQuestColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Minimal architectural diamond-compass brand seal rendered with crisp vector lines.
 */
@Composable
fun SideQuestBrandSeal(
    modifier: Modifier = Modifier.size(44.dp),
    strokeColor: Color = LocalSideQuestColors.current.goldBright,
    innerAccentColor: Color = LocalSideQuestColors.current.gold,
    description: String? = "SideQuest geometric emblem"
) {
    val semanticsMod = if (description != null) {
        modifier.semantics { contentDescription = description }
    } else {
        modifier
    }
    Canvas(modifier = semanticsMod) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val rOuter = size.minDimension * 0.44f
        val rInner = size.minDimension * 0.23f
        val strokeMain = Stroke(
            width = (size.minDimension * 0.045f).coerceAtLeast(1.5.dp.toPx()),
            cap = StrokeCap.Square,
            join = StrokeJoin.Miter
        )
        val strokeFine = Stroke(
            width = (size.minDimension * 0.028f).coerceAtLeast(1.dp.toPx()),
            cap = StrokeCap.Square,
            join = StrokeJoin.Miter
        )

        val outerDiamond = Path().apply {
            moveTo(cx, cy - rOuter)
            lineTo(cx + rOuter, cy)
            lineTo(cx, cy + rOuter)
            lineTo(cx - rOuter, cy)
            close()
        }
        drawPath(path = outerDiamond, color = strokeColor, style = strokeMain)

        // Subtle inscribed square frame rotated 0 deg
        val halfSq = rOuter * 0.56f
        val squarePath = Path().apply {
            moveTo(cx - halfSq, cy - halfSq)
            lineTo(cx + halfSq, cy - halfSq)
            lineTo(cx + halfSq, cy + halfSq)
            lineTo(cx - halfSq, cy + halfSq)
            close()
        }
        drawPath(path = squarePath, color = innerAccentColor.copy(alpha = 0.55f), style = strokeFine)

        // Inner faceted core diamond
        val innerDiamond = Path().apply {
            moveTo(cx, cy - rInner)
            lineTo(cx + rInner, cy)
            lineTo(cx, cy + rInner)
            lineTo(cx - rInner, cy)
            close()
        }
        drawPath(path = innerDiamond, color = strokeColor, style = strokeFine)

        // Cardinal ticks
        drawLine(
            color = innerAccentColor.copy(alpha = 0.7f),
            start = Offset(cx, cy - rOuter * 1.08f),
            end = Offset(cx, cy - rOuter * 0.72f),
            strokeWidth = strokeFine.width
        )
        drawLine(
            color = innerAccentColor.copy(alpha = 0.7f),
            start = Offset(cx, cy + rOuter * 0.72f),
            end = Offset(cx, cy + rOuter * 1.08f),
            strokeWidth = strokeFine.width
        )
    }
}

/**
 * Minimal geometric hexagonal crest for traveler identity, level cards, and default avatar fallback.
 */
@Composable
fun SideQuestHexCrest(
    modifier: Modifier = Modifier.size(38.dp),
    strokeColor: Color = LocalSideQuestColors.current.gold,
    coreColor: Color = LocalSideQuestColors.current.goldBright,
    description: String? = "SideQuest traveler crest"
) {
    val semanticsMod = if (description != null) {
        modifier.semantics { contentDescription = description }
    } else {
        modifier
    }
    Canvas(modifier = semanticsMod) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val radius = size.minDimension * 0.42f
        val strokeW = (size.minDimension * 0.045f).coerceAtLeast(1.4.dp.toPx())

        val hex = Path().apply {
            for (i in 0..5) {
                val angle = (-90.0 + i * 60.0) * PI / 180.0
                val x = cx + (radius * cos(angle)).toFloat()
                val y = cy + (radius * sin(angle)).toFloat()
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
        drawPath(
            path = hex,
            color = strokeColor,
            style = Stroke(width = strokeW, join = StrokeJoin.Miter)
        )

        // Internal chevron mark symbolizing upward progression
        val chevW = radius * 0.46f
        val chevH = radius * 0.34f
        val chevron = Path().apply {
            moveTo(cx - chevW, cy + chevH * 0.45f)
            lineTo(cx, cy - chevH * 0.65f)
            lineTo(cx + chevW, cy + chevH * 0.45f)
        }
        drawPath(
            path = chevron,
            color = coreColor,
            style = Stroke(width = strokeW, cap = StrokeCap.Square, join = StrokeJoin.Miter)
        )

        val baseDash = Path().apply {
            moveTo(cx - chevW * 0.55f, cy + chevH * 0.9f)
            lineTo(cx + chevW * 0.55f, cy + chevH * 0.9f)
        }
        drawPath(
            path = baseDash,
            color = strokeColor.copy(alpha = 0.7f),
            style = Stroke(width = strokeW * 0.85f, cap = StrokeCap.Square)
        )
    }
}

/**
 * Geometric diamond achievement emblem replacing circular/heavy trophy icons.
 */
@Composable
fun SideQuestTrophyDiamond(
    unlocked: Boolean,
    modifier: Modifier = Modifier.size(22.dp),
    tint: Color = if (unlocked) LocalSideQuestColors.current.goldBright else MaterialTheme.colorScheme.onSurfaceVariant
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension * 0.42f
        val strokeW = (size.minDimension * 0.085f).coerceAtLeast(1.4.dp.toPx())

        val outer = Path().apply {
            moveTo(cx, cy - r)
            lineTo(cx + r, cy)
            lineTo(cx, cy + r)
            lineTo(cx - r, cy)
            close()
        }
        drawPath(
            path = outer,
            color = tint,
            style = Stroke(width = strokeW, join = StrokeJoin.Miter)
        )

        if (unlocked) {
            val innerR = r * 0.42f
            val inner = Path().apply {
                moveTo(cx, cy - innerR)
                lineTo(cx + innerR, cy)
                lineTo(cx, cy + innerR)
                lineTo(cx - innerR, cy)
                close()
            }
            drawPath(path = inner, color = tint)
        } else {
            drawLine(
                color = tint.copy(alpha = 0.65f),
                start = Offset(cx - r * 0.35f, cy),
                end = Offset(cx + r * 0.35f, cy),
                strokeWidth = strokeW * 0.85f,
                cap = StrokeCap.Square
            )
        }
    }
}
