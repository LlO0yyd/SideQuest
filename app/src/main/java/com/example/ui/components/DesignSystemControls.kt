package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalAnimationsEnabled
import com.example.ui.theme.LocalSideQuestColors
import com.example.ui.theme.SideQuestRadius
import com.example.ui.theme.SideQuestSpacing

/**
 * Shared accessible segmented tab control on a translucent glass track,
 * using restrained Electric Blue for active functional selection, Role.Tab semantics,
 * and 48.dp touch targets.
 */
@Composable
fun <T> SideQuestSegmentedControl(
    items: List<T>,
    selectedItem: T,
    labelProvider: (T) -> String,
    onItemSelected: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalSideQuestColors.current
    val animationsOn = LocalAnimationsEnabled.current

    Surface(
        shape = RoundedCornerShape(SideQuestRadius.control),
        color = ext.glassSurface,
        border = glassBorderStroke(),
        shadowElevation = 2.dp,
        tonalElevation = 0.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(SideQuestSpacing.xs)
                .selectableGroup()
        ) {
            items.forEach { item ->
                val selected = item == selectedItem
                val targetBg = if (selected) ext.functionalBlue else Color.Transparent
                val targetFg = if (selected) ext.onFunctionalBlue else MaterialTheme.colorScheme.onSurfaceVariant
                val bgColor by animateColorAsState(
                    targetValue = targetBg,
                    animationSpec = tween(durationMillis = if (animationsOn) 180 else 0),
                    label = "seg_bg"
                )
                val fgColor by animateColorAsState(
                    targetValue = targetFg,
                    animationSpec = tween(durationMillis = if (animationsOn) 180 else 0),
                    label = "seg_fg"
                )

                Surface(
                    shape = RoundedCornerShape(SideQuestRadius.pill),
                    color = bgColor,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .selectable(
                            selected = selected,
                            role = Role.Tab,
                            onClick = { onItemSelected(item) }
                        )
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = SideQuestSpacing.sm),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = labelProvider(item),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = fgColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/** Refined 8.dp geometric chip shape matching floating glass controls. */
fun sideQuestChipShape(): Shape = RoundedCornerShape(SideQuestRadius.pill)

/** Restrained Electric Blue functional FilterChip colors for both Dark and Light modes. */
@Composable
fun sideQuestFilterChipColors(): SelectableChipColors {
    val ext = LocalSideQuestColors.current
    return FilterChipDefaults.filterChipColors(
        containerColor = ext.glassSurface,
        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        selectedContainerColor = ext.functionalBlueContainer,
        selectedLabelColor = ext.onFunctionalBlueContainer,
        selectedLeadingIconColor = ext.onFunctionalBlueContainer,
        selectedTrailingIconColor = ext.onFunctionalBlueContainer
    )
}

@Composable
fun sideQuestFilterChipBorder(enabled: Boolean, selected: Boolean): BorderStroke {
    val ext = LocalSideQuestColors.current
    return BorderStroke(
        width = 1.dp,
        color = when {
            !enabled -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            selected -> ext.functionalBlueBright.copy(alpha = 0.72f)
            else -> MaterialTheme.colorScheme.outlineVariant
        }
    )
}

/**
 * Standardized solid opaque text field colors with restrained Electric Blue focus indicator
 * so form entry remains razor-sharp and WCAG AA compliant inside frosted glass dialogs.
 */
@Composable
fun sideQuestTextFieldColors(): TextFieldColors {
    val ext = LocalSideQuestColors.current
    return OutlinedTextFieldDefaults.colors(
        focusedContainerColor = ext.inputSurface,
        unfocusedContainerColor = ext.inputSurface,
        disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        focusedBorderColor = ext.functionalBlueBright,
        unfocusedBorderColor = ext.border,
        errorBorderColor = ext.danger,
        focusedTextColor = MaterialTheme.colorScheme.onSurface,
        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
        focusedLabelColor = ext.functionalBlueBright,
        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
        unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
        cursorColor = ext.functionalBlueBright
    )
}

/**
 * Frosted glass modal dialog with 14dp panel corners, vertical specular hairline border,
 * and native Android 12+ backdrop window blur where supported.
 */
@Composable
fun SideQuestAlertDialog(
    onDismissRequest: () -> Unit,
    title: @Composable () -> Unit,
    text: @Composable () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: @Composable (() -> Unit)? = null
) {
    val ext = LocalSideQuestColors.current
    val shape = RoundedCornerShape(SideQuestRadius.hero)
    val borderBrush = Brush.verticalGradient(listOf(ext.glassBorderTop, ext.glassBorderBottom))

    AlertDialog(
        onDismissRequest = onDismissRequest,
        shape = shape,
        containerColor = ext.glassElevated,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        tonalElevation = 0.dp,
        modifier = Modifier.border(1.dp, borderBrush, shape),
        title = {
            ApplyDialogWindowGlassBlur(blurRadiusPx = 28)
            title()
        },
        text = text,
        confirmButton = confirmButton,
        dismissButton = dismissButton
    )
}
