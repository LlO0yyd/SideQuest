package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.QuestPriority
import com.example.data.model.SideQuestEvent
import com.example.ui.theme.LocalAnimationsEnabled
import com.example.ui.theme.LocalSideQuestColors
import com.example.ui.theme.MatteGold
import com.example.ui.theme.SideQuestLevelUpTextStyle
import com.example.ui.theme.SideQuestRadius
import com.example.ui.theme.contrastContentColorFor
import kotlinx.coroutines.launch

/**
 * Dedicated sidebar toggle icon (NOT the conventional 3-line hamburger icon, per PRD Section 4.1).
 */
@Composable
fun SidebarToggleIcon(
    tint: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier.size(22.dp)
) {
    Canvas(modifier = modifier) {
        val strokeWidth = size.minDimension * 0.085f
        val r = CornerRadius(size.minDimension * 0.14f, size.minDimension * 0.14f)
        drawRoundRect(
            color = tint,
            topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f),
            size = Size(size.width - strokeWidth, size.height - strokeWidth),
            cornerRadius = r,
            style = Stroke(width = strokeWidth)
        )
        val dividerX = size.width * 0.36f
        drawLine(
            color = tint,
            start = Offset(dividerX, strokeWidth),
            end = Offset(dividerX, size.height - strokeWidth),
            strokeWidth = strokeWidth
        )
        drawLine(
            color = tint,
            start = Offset(size.width * 0.2f, size.height * 0.36f),
            end = Offset(size.width * 0.2f, size.height * 0.64f),
            strokeWidth = strokeWidth * 1.1f
        )
    }
}

@Composable
fun SideQuestTopBar(
    title: String,
    subtitle: String? = null,
    showSidebarButton: Boolean,
    onOpenSidebar: () -> Unit,
    globalLevel: Long? = null,
    trailingAction: @Composable (() -> Unit)? = null
) {
    val ext = LocalSideQuestColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(ext.glassSurface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showSidebarButton) {
                IconButton(
                    onClick = onOpenSidebar,
                    modifier = Modifier.testTag("sidebar_toggle_button")
                ) {
                    SidebarToggleIcon(tint = MaterialTheme.colorScheme.onBackground)
                }
            } else {
                Spacer(Modifier.width(12.dp))
            }
            Column(modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (globalLevel != null) {
                Surface(
                    shape = RoundedCornerShape(SideQuestRadius.badge),
                    color = ext.goldContainer,
                    border = BorderStroke(1.dp, ext.gold.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WorkspacePremium,
                            contentDescription = "Global Level",
                            tint = ext.goldBright,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "LVL $globalLevel",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = ext.goldBright,
                            maxLines = 1
                        )
                    }
                }
            }
            if (trailingAction != null) {
                Spacer(Modifier.width(4.dp))
                trailingAction()
            } else {
                Spacer(Modifier.width(8.dp))
            }
        }
        HorizontalDivider(
            color = ext.glassBorderBottom,
            thickness = 1.dp
        )
    }
}

@Composable
fun XpProgressBar(
    fraction: Float,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp,
    fillColor: Color = MaterialTheme.colorScheme.primary,
    progressDescription: String = "Experience progress",
    valueDescription: String? = null
) {
    val animationsOn = LocalAnimationsEnabled.current
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.75f)
    val clamped = fraction.coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = clamped,
        animationSpec = tween(
            durationMillis = if (animationsOn) 850 else 0,
            easing = FastOutSlowInEasing
        ),
        label = "xp_bar_fill"
    )
    val percent = (clamped * 100).toInt()
    val announcedValue = valueDescription ?: "$percent percent"
    val barShape = RoundedCornerShape(SideQuestRadius.badge)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(barShape)
            .background(trackColor)
            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), barShape)
            .semantics(mergeDescendants = true) {
                contentDescription = progressDescription
                stateDescription = announcedValue
                progressBarRangeInfo = ProgressBarRangeInfo(clamped, 0f..1f)
            }
    ) {
        if (animatedFraction > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedFraction)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(SideQuestRadius.xs))
                    .background(fillColor)
            )
        }
    }
}

@Composable
fun PriorityBadge(priority: QuestPriority, showXp: Boolean = true) {
    val priorityColor = LocalSideQuestColors.current.priorityColor(priority)
    Surface(
        shape = RoundedCornerShape(SideQuestRadius.badge),
        color = priorityColor.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, priorityColor.copy(alpha = 0.42f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(priorityColor)
            )
            Text(
                text = if (showXp) "${priority.displayName} · +${priority.xpReward} XP" else priority.displayName,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = priorityColor
            )
        }
    }
}

fun categoryIconFor(key: String): ImageVector = when (key.lowercase()) {
    "fitness" -> Icons.Outlined.FitnessCenter
    "academic" -> Icons.Outlined.School
    "work" -> Icons.Outlined.WorkOutline
    "personal" -> Icons.Outlined.AutoAwesome
    "health" -> Icons.Outlined.HealthAndSafety
    "finance" -> Icons.Outlined.AccountBalanceWallet
    "creative" -> Icons.Outlined.Brush
    "social" -> Icons.Outlined.Group
    else -> Icons.Outlined.Star
}

val CATEGORY_ICON_KEYS = listOf(
    "fitness" to "Fitness",
    "academic" to "Academic",
    "work" to "Work",
    "personal" to "Growth",
    "health" to "Health",
    "finance" to "Finance",
    "creative" to "Creative",
    "social" to "Social",
    "star" to "Quest"
)

val CATEGORY_COLOR_SWATCHES = listOf(
    "#C9A45C",
    "#6B8FB8",
    "#4EBA7D",
    "#4BA3A8",
    "#D98356",
    "#8E7CC3",
    "#D66B6B",
    "#B86B8C"
)

fun parseHexColor(hex: String, fallback: Color = MatteGold): Color {
    return try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (_: Exception) {
        fallback
    }
}

@Composable
fun CategoryBadge(name: String, colorHex: String, iconKey: String) {
    val accentDot = parseHexColor(colorHex, MaterialTheme.colorScheme.primary)
    Surface(
        shape = RoundedCornerShape(SideQuestRadius.badge),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = categoryIconFor(iconKey),
                contentDescription = name,
                tint = accentDot,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = name,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * PRD Section 15: Two-second hold-to-delete destructive action button with visible progress bar,
 * automatic cancel on early release, keyboard/ScreenReader confirmation fallback, and haptic feedback.
 */
@Composable
fun HoldToDeleteButton(
    label: String,
    onConfirmed: () -> Unit,
    modifier: Modifier = Modifier,
    holdDurationMillis: Int = 2000,
    enabled: Boolean = true,
    testTag: String = "hold_to_delete_button"
) {
    val ext = LocalSideQuestColors.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val progress = remember { Animatable(0f) }
    var isHolding by remember { mutableStateOf(false) }
    var showAccessibleConfirm by remember { mutableStateOf(false) }
    val percent = (progress.value.coerceIn(0f, 1f) * 100).toInt()
    val buttonShape = RoundedCornerShape(SideQuestRadius.control)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(buttonShape)
                .background(if (enabled) ext.dangerContainer else MaterialTheme.colorScheme.surfaceContainerHigh)
                .border(
                    width = 1.dp,
                    color = if (enabled) ext.danger.copy(alpha = if (isHolding) 0.95f else 0.55f)
                    else MaterialTheme.colorScheme.outline,
                    shape = buttonShape
                )
                .focusable(enabled = enabled)
                .onKeyEvent { keyEvent ->
                    if (
                        enabled &&
                        keyEvent.type == KeyEventType.KeyUp &&
                        (keyEvent.key == Key.Enter || keyEvent.key == Key.Spacebar)
                    ) {
                        showAccessibleConfirm = true
                        true
                    } else {
                        false
                    }
                }
                .semantics(mergeDescendants = true) {
                    role = Role.Button
                    contentDescription = "$label. Destructive action. Hold for 2 seconds, or activate to open confirmation dialog."
                    stateDescription = when {
                        !enabled -> "Disabled"
                        isHolding -> "Holding to confirm, $percent percent"
                        else -> "Ready"
                    }
                    progressBarRangeInfo = ProgressBarRangeInfo(progress.value.coerceIn(0f, 1f), 0f..1f)
                    if (!enabled) {
                        disabled()
                    } else {
                        onClick(label = "Open confirmation dialog for $label") {
                            showAccessibleConfirm = true
                            true
                        }
                    }
                }
                .testTag(testTag)
                .pointerInput(enabled, holdDurationMillis) {
                    if (!enabled) return@pointerInput
                    detectTapGestures(
                        onPress = {
                            isHolding = true
                            val animJob = scope.launch {
                                progress.snapTo(0f)
                                progress.animateTo(
                                    targetValue = 1f,
                                    animationSpec = tween(durationMillis = holdDurationMillis, easing = LinearEasing)
                                )
                                if (progress.value >= 0.99f) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onConfirmed()
                                }
                            }
                            tryAwaitRelease()
                            isHolding = false
                            if (animJob.isActive) {
                                animJob.cancel()
                                scope.launch {
                                    progress.animateTo(0f, tween(180))
                                }
                            }
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            if (progress.value > 0f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .fillMaxWidth(progress.value.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .background(ext.dangerFill)
                )
            }
            val useFilledForeground = progress.value > 0.55f
            val contentTint = if (useFilledForeground) ext.onDangerFill else ext.danger
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteForever,
                    contentDescription = null,
                    tint = contentTint,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (isHolding) "Hold to confirm… $percent%" else "$label (Hold 2s)",
                    style = MaterialTheme.typography.labelLarge,
                    color = contentTint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        TextButton(
            onClick = { showAccessibleConfirm = true },
            enabled = enabled,
            shape = RoundedCornerShape(SideQuestRadius.badge),
            modifier = Modifier.testTag("${testTag}_accessible_alt")
        ) {
            Text(
                text = "Confirm without holding",
                style = MaterialTheme.typography.labelMedium,
                color = if (enabled) ext.danger else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (showAccessibleConfirm) {
        ConfirmQuestActionDialog(
            title = "Confirm Action",
            message = "Are you sure you want to proceed with \"$label\"? This destructive action cannot be undone.",
            confirmLabel = label,
            confirmContainerColor = ext.dangerFill,
            confirmContentColor = ext.onDangerFill,
            onConfirm = {
                showAccessibleConfirm = false
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onConfirmed()
            },
            onDismiss = { showAccessibleConfirm = false }
        )
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val ext = LocalSideQuestColors.current
    SideQuestGlassCard(
        shape = RoundedCornerShape(SideQuestRadius.card),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(SideQuestRadius.control),
                color = ext.functionalBlueContainer,
                border = BorderStroke(1.dp, ext.functionalBlueBright.copy(alpha = 0.45f)),
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = ext.functionalBlueBright,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(4.dp))
                val ctaInteraction = remember { MutableInteractionSource() }
                Button(
                    onClick = onAction,
                    interactionSource = ctaInteraction,
                    shape = RoundedCornerShape(SideQuestRadius.control),
                    modifier = Modifier.sideQuestPressScale(ctaInteraction)
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
fun EventCelebrationOverlay(
    event: SideQuestEvent?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalSideQuestColors.current
    val animationsOn = LocalAnimationsEnabled.current
    val visible = event != null

    if (!animationsOn) {
        if (event != null) {
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                EventBannerContent(event = event, ext = ext, onDismiss = onDismiss)
            }
        }
        return
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)) + slideInVertically(spring(dampingRatio = 0.75f)) { -it / 2 } + scaleIn(initialScale = 0.94f),
        exit = fadeOut(tween(180)) + slideOutVertically { -it / 2 },
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        event?.let { EventBannerContent(event = it, ext = ext, onDismiss = onDismiss) }
    }
}

@Composable
private fun EventBannerContent(
    event: SideQuestEvent,
    ext: com.example.ui.theme.SideQuestExtendedColors,
    onDismiss: () -> Unit
) {
    val isMilestone = event is SideQuestEvent.LevelUp || event is SideQuestEvent.AchievementUnlocked
    val (bg, border, icon, title, subtitle) = when (event) {
        is SideQuestEvent.XpEarned -> BannerData(
            ext.glassElevated, ext.goldBright, Icons.Rounded.TrendingUp,
            "+${event.amount} XP", event.taskTitle
        )
        is SideQuestEvent.XpDeducted -> BannerData(
            ext.dangerContainer, ext.danger, Icons.Rounded.TrendingDown,
            "${event.amount} XP", event.reason
        )
        is SideQuestEvent.LevelUp -> BannerData(
            ext.glassElevated, ext.goldBright, Icons.Rounded.WorkspacePremium,
            "${event.scopeLabel} Level ${event.newLevel}!", "New milestone reached"
        )
        is SideQuestEvent.LevelDown -> BannerData(
            ext.dangerContainer, ext.danger, Icons.Rounded.TrendingDown,
            "${event.scopeLabel} Level ${event.newLevel}", "Level adjusted after XP loss"
        )
        is SideQuestEvent.AchievementUnlocked -> BannerData(
            ext.glassElevated, ext.goldBright, Icons.Rounded.AutoAwesome,
            "Achievement: ${event.title}",
            event.rewardTitle?.let { "Title unlocked: $it" } ?: "View on Achievements page"
        )
        is SideQuestEvent.InfoMessage -> BannerData(
            ext.glassElevated, ext.functionalBlueBright,
            Icons.Rounded.AutoAwesome, "SideQuest", event.message
        )
        is SideQuestEvent.ErrorMessage -> BannerData(
            ext.dangerContainer, ext.danger, Icons.Rounded.ErrorOutline,
            "Action Failed", event.message
        )
    }

    val liveMode = if (event is SideQuestEvent.ErrorMessage) LiveRegionMode.Assertive else LiveRegionMode.Polite
    val bannerShape = RoundedCornerShape(SideQuestRadius.panel)

    Surface(
        shape = bannerShape,
        color = bg,
        border = glassBorderStroke(accentTint = border),
        shadowElevation = 10.dp,
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(bannerShape)
            .then(
                if (isMilestone) Modifier.oneShotGoldShimmer(event, ext.goldBright)
                else Modifier
            )
            .semantics { liveRegion = liveMode }
            .clickable(onClick = onDismiss)
            .testTag("event_celebration_banner")
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(SideQuestRadius.badge),
                color = border.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, border.copy(alpha = 0.45f)),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = title, tint = border, modifier = Modifier.size(19.dp))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = when (event) {
                        is SideQuestEvent.LevelUp -> SideQuestLevelUpTextStyle
                        is SideQuestEvent.AchievementUnlocked -> MaterialTheme.typography.headlineMedium
                        else -> MaterialTheme.typography.titleMedium
                    },
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("dismiss_event_banner_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Dismiss notification",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

private data class BannerData(
    val bg: Color,
    val border: Color,
    val icon: ImageVector,
    val title: String,
    val subtitle: String
)

@Composable
fun ConfirmQuestActionDialog(
    title: String,
    message: String,
    confirmLabel: String,
    confirmContainerColor: Color = MaterialTheme.colorScheme.primary,
    confirmContentColor: Color = contrastContentColorFor(confirmContainerColor),
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val confirmInteraction = remember { MutableInteractionSource() }
    SideQuestAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = title, style = MaterialTheme.typography.headlineMedium)
        },
        text = {
            Text(text = message, style = MaterialTheme.typography.bodyMedium)
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                interactionSource = confirmInteraction,
                shape = RoundedCornerShape(SideQuestRadius.control),
                colors = ButtonDefaults.buttonColors(
                    containerColor = confirmContainerColor,
                    contentColor = confirmContentColor
                ),
                modifier = Modifier
                    .sideQuestPressScale(confirmInteraction)
                    .testTag("confirm_dialog_button")
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(SideQuestRadius.control)
            ) {
                Text("Cancel")
            }
        }
    )
}
