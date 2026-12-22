package com.example.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.data.engine.DateHelper
import com.example.ui.theme.LocalSideQuestColors
import com.example.ui.theme.SideQuestRadius
import com.example.ui.theme.SideQuestSpacing
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Pure UI validation helpers aligned strictly with existing repository rules.
 */
object SideQuestFormValidation {
    private val isoDateRegex = Regex("^\\d{4}-\\d{2}-\\d{2}$")
    private val usernameRegex = Regex("^[A-Za-z0-9_.-]+$")
    private val time24Regex = Regex("^([01]\\d|2[0-3]):([0-5]\\d)$")

    fun isValidIsoDate(dateKey: String): Boolean {
        if (!isoDateRegex.matches(dateKey)) return false
        return try {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                isLenient = false
                timeZone = TimeZone.getTimeZone("UTC")
            }
            fmt.parse(dateKey) != null
        } catch (_: Exception) {
            false
        }
    }

    fun isValidUsername(handle: String): Boolean =
        handle.isNotBlank() && handle.length <= 30 && usernameRegex.matches(handle)

    fun parseTime24(raw: String): Pair<Int, Int>? {
        val match = time24Regex.matchEntire(raw.trim()) ?: return null
        val hour = match.groupValues[1].toIntOrNull() ?: return null
        val minute = match.groupValues[2].toIntOrNull() ?: return null
        return hour to minute
    }

    fun formatTime24(hour: Int, minute: Int): String =
        String.format(Locale.US, "%02d:%02d", hour.coerceIn(0, 23), minute.coerceIn(0, 59))

    fun isoDateToUtcMillis(dateKey: String): Long? {
        if (!isValidIsoDate(dateKey)) return null
        return try {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                isLenient = false
                timeZone = TimeZone.getTimeZone("UTC")
            }
            fmt.parse(dateKey)?.time
        } catch (_: Exception) {
            null
        }
    }

    fun utcMillisToIsoDate(millis: Long): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = millis
        }
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return fmt.format(cal.time)
    }

    fun validateBackupJson(jsonText: String): String? {
        val trimmed = jsonText.trim()
        if (trimmed.isEmpty()) return "Paste your exported SideQuest JSON backup before restoring."
        if (!trimmed.startsWith("{")) return "Backup must be a JSON object starting with \"{\"."
        return try {
            val root = JSONObject(trimmed)
            val schema = root.optInt("schemaVersion", 0)
            if (schema < 1) {
                "Unsupported backup format: missing or invalid \"schemaVersion\" (expected 1 or higher)."
            } else {
                null
            }
        } catch (_: Exception) {
            "Invalid JSON syntax. Check for missing braces, quotes, or commas."
        }
    }
}

/**
 * Inline validation error line with icon + text (never color alone) and polite liveRegion
 * so TalkBack announces errors when they appear.
 */
@Composable
fun SideQuestFieldError(
    message: String,
    modifier: Modifier = Modifier
) {
    val ext = LocalSideQuestColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SideQuestSpacing.xs)
    ) {
        Icon(
            imageVector = Icons.Outlined.ErrorOutline,
            contentDescription = "Validation error",
            tint = ext.danger,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = ext.danger
        )
    }
}

/**
 * Prominent inline banner for form-level errors or auth failures with assertive TalkBack announcement.
 */
@Composable
fun SideQuestInlineErrorBanner(
    message: String,
    modifier: Modifier = Modifier
) {
    val ext = LocalSideQuestColors.current
    Surface(
        shape = RoundedCornerShape(SideQuestRadius.input),
        color = ext.dangerContainer,
        border = androidx.compose.foundation.BorderStroke(1.dp, ext.danger.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Assertive }
    ) {
        Row(
            modifier = Modifier.padding(SideQuestSpacing.md),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(SideQuestSpacing.sm)
        ) {
            Icon(
                imageVector = Icons.Outlined.ErrorOutline,
                contentDescription = "Error",
                tint = ext.danger,
                modifier = Modifier.size(18.dp).padding(top = 1.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
        }
    }
}

/**
 * Read-only outlined field that opens a Material 3 DatePickerDialog.
 * Stores and returns ISO date keys ("YYYY-MM-DD") identical to existing models.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SideQuestDatePickerField(
    value: String,
    label: String,
    placeholder: String,
    supportingText: String? = null,
    errorMessage: String? = null,
    required: Boolean = false,
    allowClear: Boolean = false,
    enabled: Boolean = true,
    fallbackDateKey: String = DateHelper.todayKey(),
    testTag: String? = null,
    onDateSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showPicker by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    LaunchedEffect(interactionSource, enabled) {
        if (enabled) {
            interactionSource.interactions.collect { interaction ->
                if (interaction is PressInteraction.Release) {
                    showPicker = true
                }
            }
        }
    }
    val displayText = if (SideQuestFormValidation.isValidIsoDate(value)) {
        "${DateHelper.formatShortDate(value)} ($value)"
    } else {
        ""
    }
    val accessibleLabel = buildString {
        append(label)
        if (required) append(", required")
        if (displayText.isNotBlank()) append(", selected $displayText") else append(", not set")
    }

    Column(modifier = modifier) {
        OutlinedTextField(
            value = displayText,
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            singleLine = true,
            interactionSource = interactionSource,
            label = { Text(if (required && !label.contains("*")) "$label *" else label) },
            placeholder = { Text(placeholder) },
            isError = errorMessage != null,
            colors = sideQuestTextFieldColors(),
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.CalendarToday,
                    contentDescription = null,
                    tint = if (errorMessage != null) LocalSideQuestColors.current.danger
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            },
            trailingIcon = {
                if (allowClear && value.isNotBlank() && enabled) {
                    IconButton(onClick = { onDateSelected("") }) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Clear $label",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            },
            supportingText = if (errorMessage != null) {
                { SideQuestFieldError(errorMessage) }
            } else if (!supportingText.isNullOrBlank()) {
                { Text(supportingText, style = MaterialTheme.typography.bodySmall) }
            } else null,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
                .semantics {
                    role = Role.Button
                    contentDescription = accessibleLabel
                    if (errorMessage != null) error(errorMessage)
                    if (enabled) {
                        onClick(label = "Choose $label") {
                            showPicker = true
                            true
                        }
                    }
                }
        )
    }

    if (showPicker) {
        val ext = LocalSideQuestColors.current
        val initialMillis = SideQuestFormValidation.isoDateToUtcMillis(value)
            ?: SideQuestFormValidation.isoDateToUtcMillis(fallbackDateKey)
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            shape = RoundedCornerShape(SideQuestRadius.hero),
            colors = DatePickerDefaults.colors(containerColor = ext.glassElevated),
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            onDateSelected(SideQuestFormValidation.utcMillisToIsoDate(millis))
                        }
                        showPicker = false
                    },
                    enabled = pickerState.selectedDateMillis != null
                ) {
                    Text("Select")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            ApplyDialogWindowGlassBlur(blurRadiusPx = 28)
            DatePicker(state = pickerState)
        }
    }
}

/**
 * Standalone Material 3 DatePickerDialog helper for multi-date pickers (e.g., Custom Dates).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SideQuestDatePickerDialog(
    initialDateKey: String = DateHelper.todayKey(),
    confirmLabel: String = "Add Date",
    onDateSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val ext = LocalSideQuestColors.current
    val initialMillis = SideQuestFormValidation.isoDateToUtcMillis(initialDateKey)
    val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(SideQuestRadius.hero),
        colors = DatePickerDefaults.colors(containerColor = ext.glassElevated),
        confirmButton = {
            TextButton(
                onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        onDateSelected(SideQuestFormValidation.utcMillisToIsoDate(millis))
                    }
                    onDismiss()
                },
                enabled = pickerState.selectedDateMillis != null
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    ) {
        ApplyDialogWindowGlassBlur(blurRadiusPx = 28)
        DatePicker(state = pickerState)
    }
}

/**
 * Read-only outlined field that opens a Material 3 TimePicker inside SideQuestAlertDialog.
 * Stores and returns "HH:mm" strings identical to existing task deadline format.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SideQuestTimePickerField(
    value: String,
    label: String,
    placeholder: String,
    supportingText: String? = null,
    errorMessage: String? = null,
    allowClear: Boolean = true,
    enabled: Boolean = true,
    onTimeSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showPicker by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    LaunchedEffect(interactionSource, enabled) {
        if (enabled) {
            interactionSource.interactions.collect { interaction ->
                if (interaction is PressInteraction.Release) {
                    showPicker = true
                }
            }
        }
    }
    val parsed = SideQuestFormValidation.parseTime24(value)
    val displayText = parsed?.let { (h, m) -> DateHelper.formatTime(h, m) } ?: ""
    val accessibleLabel = if (displayText.isNotBlank()) {
        "$label, selected $displayText"
    } else {
        "$label, not set"
    }

    OutlinedTextField(
        value = displayText,
        onValueChange = {},
        readOnly = true,
        enabled = enabled,
        singleLine = true,
        interactionSource = interactionSource,
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        isError = errorMessage != null,
        colors = sideQuestTextFieldColors(),
        leadingIcon = {
            Icon(
                imageVector = Icons.Outlined.Schedule,
                contentDescription = null,
                tint = if (errorMessage != null) LocalSideQuestColors.current.danger
                else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        },
        trailingIcon = {
            if (allowClear && value.isNotBlank() && enabled) {
                IconButton(onClick = { onTimeSelected("") }) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Clear $label",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        },
        supportingText = if (errorMessage != null) {
            { SideQuestFieldError(errorMessage) }
        } else if (!supportingText.isNullOrBlank()) {
            { Text(supportingText, style = MaterialTheme.typography.bodySmall) }
        } else null,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .semantics {
                role = Role.Button
                contentDescription = accessibleLabel
                if (errorMessage != null) error(errorMessage)
                if (enabled) {
                    onClick(label = "Choose $label") {
                        showPicker = true
                        true
                    }
                }
            }
    )

    if (showPicker) {
        val timeState = rememberTimePickerState(
            initialHour = parsed?.first ?: 18,
            initialMinute = parsed?.second ?: 0,
            is24Hour = false
        )
        SideQuestAlertDialog(
            onDismissRequest = { showPicker = false },
            title = { Text("Select $label", style = MaterialTheme.typography.headlineMedium) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    TimePicker(state = timeState)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onTimeSelected(SideQuestFormValidation.formatTime24(timeState.hour, timeState.minute))
                        showPicker = false
                    }
                ) {
                    Text("Set Time")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

/**
 * Consistent button content showing a compact spinner while processing.
 */
@Composable
fun SubmittingButtonContent(
    isSubmitting: Boolean,
    label: String,
    loadingLabel: String
) {
    if (isSubmitting) {
        CircularProgressIndicator(
            modifier = Modifier.size(16.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.onPrimary
        )
        Spacer(Modifier.size(SideQuestSpacing.sm))
        Text(loadingLabel)
    } else {
        Text(label)
    }
}
