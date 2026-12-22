package com.example.ui.components

import android.os.Build
import android.view.WindowManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import com.example.ui.theme.LocalAnimationsEnabled
import com.example.ui.theme.LocalSideQuestColors
import com.example.ui.theme.SideQuestRadius

/**
 * Root atmospheric backdrop rendering the matte #0B0D11 (or light #F4F5F7) canvas
 * with stationary, hardware-cached ambient light pools so floating glass surfaces
 * separate cleanly like suspended HUD menus without overdraw or distracting particles.
 */
@Composable
fun SideQuestAmbientBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val bgColor = MaterialTheme.colorScheme.background
    val ext = LocalSideQuestColors.current
    val blueGlow = ext.ambientBlueGlow
    val goldGlow = ext.ambientGoldGlow

    Box(
        modifier = modifier
            .background(bgColor)
            .drawWithCache {
                val topRightCenter = Offset(size.width * 0.84f, size.height * 0.14f)
                val topRightRadius = size.maxDimension * 0.56f
                val lowerLeftCenter = Offset(size.width * 0.16f, size.height * 0.72f)
                val lowerLeftRadius = size.maxDimension * 0.52f
                val blueBrush = Brush.radialGradient(
                    colors = listOf(blueGlow, Color.Transparent),
                    center = topRightCenter,
                    radius = topRightRadius
                )
                val goldBrush = Brush.radialGradient(
                    colors = listOf(goldGlow, Color.Transparent),
                    center = lowerLeftCenter,
                    radius = lowerLeftRadius
                )
                onDrawBehind {
                    drawRect(brush = blueBrush)
                    drawRect(brush = goldBrush)
                }
            },
        content = content
    )
}

/**
 * Reusable vertical specular hairline border for translucent glass surfaces.
 */
@Composable
fun glassBorderStroke(
    accentTint: Color? = null,
    width: Dp = 1.dp
): BorderStroke {
    val ext = LocalSideQuestColors.current
    val top = accentTint?.copy(alpha = if (ext.isDark) 0.55f else 0.45f) ?: ext.glassBorderTop
    val bottom = accentTint?.copy(alpha = if (ext.isDark) 0.18f else 0.22f) ?: ext.glassBorderBottom
    return BorderStroke(
        width = width,
        brush = Brush.verticalGradient(listOf(top, bottom))
    )
}

/**
 * Floating translucent glass card for Dashboard HUDs, KPIs, Charts, Auth value panels,
 * and floating menu containers. Supports subtle press-scale feedback when clickable.
 */
@Composable
fun SideQuestGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(SideQuestRadius.card),
    elevated: Boolean = false,
    accentBorder: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val ext = LocalSideQuestColors.current
    val animationsOn = LocalAnimationsEnabled.current
    val container = if (elevated) ext.glassElevated else ext.glassSurface
    val border = glassBorderStroke(accentTint = accentBorder)
    val shadow = if (elevated) 10.dp else 4.dp

    if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        val pressed by interactionSource.collectIsPressedAsState()
        val scale by animateFloatAsState(
            targetValue = if (pressed && animationsOn) 0.985f else 1f,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            label = "glass_card_press"
        )
        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            shape = shape,
            color = container,
            border = border,
            shadowElevation = shadow,
            tonalElevation = 0.dp,
            modifier = modifier.graphicsLayer {
                if (animationsOn) {
                    scaleX = scale
                    scaleY = scale
                }
            }
        ) {
            androidx.compose.foundation.layout.Column(content = content)
        }
    } else {
        Surface(
            shape = shape,
            color = container,
            border = border,
            shadowElevation = shadow,
            tonalElevation = 0.dp,
            modifier = modifier
        ) {
            androidx.compose.foundation.layout.Column(content = content)
        }
    }
}

/**
 * Enables native Android 12+ hardware backdrop blur behind floating dialog windows,
 * falling back cleanly on API 24-30. Must be called inside Dialog/AlertDialog content.
 */
@Composable
fun ApplyDialogWindowGlassBlur(blurRadiusPx: Int = 28) {
    val view = LocalView.current
    SideEffect {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val window = (view.parent as? DialogWindowProvider)?.window ?: return@SideEffect
            window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
            window.attributes = window.attributes.apply {
                blurBehindRadius = blurRadiusPx
            }
        }
    }
}

/**
 * Tactile press-scale modifier that uses an existing [MutableInteractionSource]
 * so it never intercepts clicks, ripples, or TalkBack semantics.
 */
fun Modifier.sideQuestPressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.98f
): Modifier = composed {
    val animationsOn = LocalAnimationsEnabled.current
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && animationsOn) pressedScale else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "press_scale"
    )
    if (!animationsOn) this
    else graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Smooth animated integer readout for XP totals and KPI counters, snapping immediately
 * when animations or system reduced-motion are disabled.
 */
@Composable
fun rememberAnimatedMetricInt(target: Int, label: String = "metric_int"): Int {
    val animationsOn = LocalAnimationsEnabled.current
    if (!animationsOn) return target
    val animated by animateIntAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = label
    )
    return animated
}

/**
 * One-shot restrained matte-gold highlight sweep used for Level-Up and Achievement
 * milestone overlays. Never loops continuously and turns off under reduced-motion.
 */
fun Modifier.oneShotGoldShimmer(
    triggerKey: Any?,
    shimmerColor: Color
): Modifier = composed {
    val animationsOn = LocalAnimationsEnabled.current
    if (!animationsOn || triggerKey == null) return@composed this

    val progress = remember(triggerKey) { Animatable(-0.4f) }
    LaunchedEffect(triggerKey) {
        progress.snapTo(-0.4f)
        progress.animateTo(
            targetValue = 1.4f,
            animationSpec = tween(durationMillis = 720, easing = FastOutSlowInEasing)
        )
    }

    drawBehind {
        val xCenter = size.width * progress.value
        val bandHalf = size.width * 0.28f
        if (xCenter + bandHalf >= 0f && xCenter - bandHalf <= size.width) {
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        shimmerColor.copy(alpha = 0.18f),
                        Color.Transparent
                    ),
                    start = Offset(xCenter - bandHalf, 0f),
                    end = Offset(xCenter + bandHalf, size.height)
                )
            )
        }
    }
}
