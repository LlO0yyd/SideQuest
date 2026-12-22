package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.engine.DateHelper
import com.example.data.model.AccentKey
import com.example.data.model.DashboardSection
import com.example.data.model.ThemeMode
import com.example.data.model.UserProfile
import com.example.ui.components.HoldToDeleteButton
import com.example.ui.components.SideQuestAlertDialog
import com.example.ui.components.SideQuestFieldError
import com.example.ui.components.SideQuestFormValidation
import com.example.ui.components.SideQuestTopBar
import com.example.ui.components.SubmittingButtonContent
import com.example.ui.components.sideQuestChipShape
import com.example.ui.components.sideQuestFilterChipBorder
import com.example.ui.components.sideQuestFilterChipColors
import com.example.ui.components.sideQuestPressScale
import com.example.ui.components.sideQuestTextFieldColors
import com.example.ui.theme.LocalSideQuestColors
import com.example.ui.theme.SideQuestRadius
import com.example.ui.theme.SideQuestSpacing
import com.example.ui.theme.accentPaletteFor
import com.example.util.NotificationHelper

@Composable
fun SettingsScreen(
    profile: UserProfile,
    userEmail: String,
    showSidebarButton: Boolean,
    onOpenSidebar: () -> Unit,
    onUpdateProfile: (Map<String, Any>, String?) -> Unit,
    onTestSound: (Float) -> Unit,
    onReplayTutorial: () -> Unit,
    onGenerateExportJson: () -> String?,
    onImportBackup: (String, Boolean) -> Unit,
    onRequestDeletion: () -> Unit,
    onCancelDeletion: () -> Unit,
    onSignOut: () -> Unit,
    isBusy: Boolean = false
) {
    val context = LocalContext.current
    val ext = LocalSideQuestColors.current

    var volumeSlider by remember(profile.soundVolume) { mutableFloatStateOf(profile.soundVolume.toFloat()) }
    var showImportDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showChangelogDialog by remember { mutableStateOf(false) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onUpdateProfile(
            mapOf("notificationsEnabled" to granted),
            if (granted) "Notifications enabled." else "Notification permission denied."
        )
        if (granted) {
            NotificationHelper.scheduleDailySummary(
                context, true, profile.morningSummaryHour.toInt(), profile.morningSummaryMinute.toInt(), profile.weeklySummaryEnabled
            )
        }
    }

    val orderedSections = remember(profile.dashboardOrder) {
        DashboardSection.fromOrder(profile.dashboardOrder)
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            SideQuestTopBar(
                title = "Settings",
                subtitle = "Preferences, data & security",
                showSidebarButton = showSidebarButton,
                onOpenSidebar = onOpenSidebar,
                globalLevel = profile.globalLevel
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().widthIn(max = 760.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Account & Security
                item {
                    SettingsSectionCard(title = "Account & Security") {
                        Text(
                            text = "Signed in with Google: ${userEmail.ifBlank { "Google Account" }}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "Active session authenticated on this device. Email/password auth, 2FA, and automated deletion emails require additional Firebase Console configuration.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = onSignOut,
                                shape = RoundedCornerShape(SideQuestRadius.control),
                                modifier = Modifier.weight(1f).testTag("sign_out_button")
                            ) {
                                Icon(Icons.Outlined.Logout, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Sign Out")
                            }
                            if (profile.deletionRequestedAtMillis > 0L) {
                                Button(
                                    onClick = onCancelDeletion,
                                    shape = RoundedCornerShape(SideQuestRadius.control),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Cancel Deletion")
                                }
                            } else {
                                OutlinedButton(
                                    onClick = { showDeleteDialog = true },
                                    shape = RoundedCornerShape(SideQuestRadius.control),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Delete Account", color = ext.danger)
                                }
                            }
                        }
                    }
                }

                // 2. Notifications
                item {
                    SettingsSectionCard(title = "Notifications") {
                        ToggleRow(
                            title = "Enable Notifications",
                            subtitle = "Local summaries & priority reminders",
                            checked = profile.notificationsEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !NotificationHelper.hasNotificationPermission(context)) {
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onUpdateProfile(mapOf("notificationsEnabled" to enabled), null)
                                    NotificationHelper.scheduleDailySummary(
                                        context, enabled && profile.morningSummaryEnabled,
                                        profile.morningSummaryHour.toInt(), profile.morningSummaryMinute.toInt(),
                                        profile.weeklySummaryEnabled
                                    )
                                }
                            }
                        )
                        ToggleRow(
                            title = "Task Reminders",
                            subtitle = "Low/Med stop 7 PM; High+ escalate 9 PM (30m), 10 PM (15m), 11 PM (5m)",
                            checked = profile.taskRemindersEnabled,
                            onCheckedChange = { onUpdateProfile(mapOf("taskRemindersEnabled" to it), null) }
                        )
                        ToggleRow(
                            title = "Daily Morning Summary",
                            subtitle = "Yesterday's XP & task recap at ${DateHelper.formatTime(profile.morningSummaryHour.toInt(), profile.morningSummaryMinute.toInt())}",
                            checked = profile.morningSummaryEnabled,
                            onCheckedChange = {
                                onUpdateProfile(mapOf("morningSummaryEnabled" to it), null)
                                NotificationHelper.scheduleDailySummary(
                                    context, profile.notificationsEnabled && it,
                                    profile.morningSummaryHour.toInt(), profile.morningSummaryMinute.toInt(),
                                    profile.weeklySummaryEnabled
                                )
                            }
                        )
                        ToggleRow(
                            title = "Weekly Summary (Sundays)",
                            subtitle = "Sun–Sat completion rate & progression",
                            checked = profile.weeklySummaryEnabled,
                            onCheckedChange = { onUpdateProfile(mapOf("weeklySummaryEnabled" to it), null) }
                        )
                        Text("Summary Time", style = MaterialTheme.typography.labelLarge)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(6, 7, 8, 9, 10, 12).forEach { h ->
                                val selected = profile.morningSummaryHour.toInt() == h
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        onUpdateProfile(mapOf("morningSummaryHour" to h.toLong(), "morningSummaryMinute" to 0L), "Summary time updated.")
                                        NotificationHelper.scheduleDailySummary(
                                            context, profile.notificationsEnabled && profile.morningSummaryEnabled,
                                            h, 0, profile.weeklySummaryEnabled
                                        )
                                    },
                                    shape = sideQuestChipShape(),
                                    colors = sideQuestFilterChipColors(),
                                    border = sideQuestFilterChipBorder(enabled = true, selected = selected),
                                    label = { Text(DateHelper.formatTime(h, 0)) }
                                )
                            }
                        }
                        if (profile.notificationsEnabled) {
                            OutlinedButton(
                                onClick = {
                                    NotificationHelper.showSummaryPreview(
                                        context,
                                        "SideQuest Morning Briefing",
                                        "Notifications are active. Daily summaries will arrive at ${DateHelper.formatTime(profile.morningSummaryHour.toInt(), profile.morningSummaryMinute.toInt())}."
                                    )
                                },
                                shape = RoundedCornerShape(SideQuestRadius.control),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Outlined.NotificationsActive, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Send Test Notification")
                            }
                        }
                    }
                }

                // 3. Appearance & Dashboard Order
                item {
                    val currentAccent = AccentKey.fromRaw(profile.accentKey)
                    SettingsSectionCard(title = "Appearance") {
                        Text("Theme Mode", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemeMode.entries.forEach { mode ->
                                val selected = ThemeMode.fromRaw(profile.themeMode) == mode
                                FilterChip(
                                    selected = selected,
                                    onClick = { onUpdateProfile(mapOf("themeMode" to mode.name), null) },
                                    shape = sideQuestChipShape(),
                                    colors = sideQuestFilterChipColors(),
                                    border = sideQuestFilterChipBorder(enabled = true, selected = selected),
                                    label = { Text(mode.displayName) }
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Accent Colour", style = MaterialTheme.typography.labelLarge)
                            Text(
                                text = currentAccent.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                color = ext.goldBright
                            )
                        }
                        Text(
                            text = "Applies across XP progression, active controls, buttons, and ambient glass highlights.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .selectableGroup(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AccentKey.entries.chunked(2).forEach { rowKeys ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rowKeys.forEach { key ->
                                        val selected = currentAccent == key
                                        val palette = accentPaletteFor(key.name, ext.isDark)
                                        val tileInteraction = remember { MutableInteractionSource() }
                                        Surface(
                                            shape = RoundedCornerShape(SideQuestRadius.control),
                                            color = if (selected) palette.container
                                            else MaterialTheme.colorScheme.surfaceContainerLow,
                                            border = BorderStroke(
                                                width = if (selected) 1.5.dp else 1.dp,
                                                color = if (selected) palette.primary
                                                else MaterialTheme.colorScheme.outlineVariant
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .sideQuestPressScale(tileInteraction)
                                                .clip(RoundedCornerShape(SideQuestRadius.control))
                                                .selectable(
                                                    selected = selected,
                                                    role = Role.RadioButton,
                                                    interactionSource = tileInteraction,
                                                    indication = LocalIndication.current,
                                                    onClick = {
                                                        if (!selected) {
                                                            onUpdateProfile(
                                                                mapOf("accentKey" to key.name),
                                                                "Accent colour updated to ${key.displayName}."
                                                            )
                                                        }
                                                    }
                                                )
                                                .testTag("accent_option_${key.name.lowercase()}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(18.dp)
                                                        .clip(RoundedCornerShape(SideQuestRadius.badge))
                                                        .background(palette.primary)
                                                        .border(
                                                            width = 1.dp,
                                                            color = if (selected) palette.bright else MaterialTheme.colorScheme.outline,
                                                            shape = RoundedCornerShape(SideQuestRadius.badge)
                                                        )
                                                )
                                                Text(
                                                    text = key.displayName,
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                                    ),
                                                    color = if (selected) palette.onContainer
                                                    else MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                if (selected) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = null,
                                                        tint = palette.bright,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (rowKeys.size == 1) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text("Dashboard Section Arrangement", style = MaterialTheme.typography.labelLarge)
                        orderedSections.forEachIndexed { idx, section ->
                            Surface(
                                shape = RoundedCornerShape(SideQuestRadius.badge),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("${idx + 1}. ${section.label}", style = MaterialTheme.typography.bodySmall)
                                    Row {
                                        IconButton(
                                            enabled = idx > 0,
                                            onClick = {
                                                val mutable = orderedSections.toMutableList()
                                                val tmp = mutable[idx - 1]
                                                mutable[idx - 1] = mutable[idx]
                                                mutable[idx] = tmp
                                                onUpdateProfile(mapOf("dashboardOrder" to mutable.map { it.name }), null)
                                            }
                                        ) {
                                            Icon(Icons.Outlined.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(
                                            enabled = idx < orderedSections.lastIndex,
                                            onClick = {
                                                val mutable = orderedSections.toMutableList()
                                                val tmp = mutable[idx + 1]
                                                mutable[idx + 1] = mutable[idx]
                                                mutable[idx] = tmp
                                                onUpdateProfile(mapOf("dashboardOrder" to mutable.map { it.name }), null)
                                            }
                                        ) {
                                            Icon(Icons.Outlined.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Sound Effects
                item {
                    SettingsSectionCard(title = "Sound Effects") {
                        ToggleRow(
                            title = "Meaningful Event Chimes",
                            subtitle = "Silent navigation; chimes play only on XP, level & achievement events",
                            checked = profile.soundEnabled,
                            onCheckedChange = { onUpdateProfile(mapOf("soundEnabled" to it), null) }
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Outlined.VolumeUp, contentDescription = "Volume", modifier = Modifier.size(20.dp))
                            Slider(
                                value = volumeSlider,
                                onValueChange = { volumeSlider = it },
                                onValueChangeFinished = {
                                    onUpdateProfile(mapOf("soundVolume" to volumeSlider.toDouble()), null)
                                },
                                valueRange = 0f..1f,
                                enabled = profile.soundEnabled,
                                modifier = Modifier
                                    .weight(1f)
                                    .semantics {
                                        stateDescription = "Sound volume ${(volumeSlider * 100).toInt()} percent"
                                    }
                            )
                            Text(
                                "${(volumeSlider * 100).toInt()}%",
                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = { onTestSound(volumeSlider) },
                            enabled = profile.soundEnabled,
                            shape = RoundedCornerShape(SideQuestRadius.control),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Outlined.PlayArrow, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Preview Achievement Chime")
                        }
                    }
                }

                // 5. Animations & Tutorial
                item {
                    SettingsSectionCard(title = "Animations & Tutorial") {
                        ToggleRow(
                            title = "Animations On / Off",
                            subtitle = "Respects Android reduced-motion settings automatically",
                            checked = profile.animationsEnabled,
                            onCheckedChange = { onUpdateProfile(mapOf("animationsEnabled" to it), null) }
                        )
                        OutlinedButton(
                            onClick = onReplayTutorial,
                            shape = RoundedCornerShape(SideQuestRadius.control),
                            modifier = Modifier.fillMaxWidth().testTag("replay_tutorial_button")
                        ) {
                            Icon(Icons.Outlined.School, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Replay Interactive Tutorial (Isolated)")
                        }
                    }
                }

                // 6. Data Management (Export & Import)
                item {
                    SettingsSectionCard(title = "Data Management") {
                        Text(
                            "Export your complete account JSON (versioned schema v1) or import a previous backup. An automatic recovery snapshot is captured before any import.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            val exportInteraction = remember { MutableInteractionSource() }
                            Button(
                                onClick = {
                                    val json = onGenerateExportJson() ?: return@Button
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "application/json"
                                        putExtra(Intent.EXTRA_TITLE, "sidequest_backup.json")
                                        putExtra(Intent.EXTRA_TEXT, json)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Export SideQuest Data"))
                                },
                                interactionSource = exportInteraction,
                                shape = RoundedCornerShape(SideQuestRadius.control),
                                modifier = Modifier
                                    .weight(1f)
                                    .sideQuestPressScale(exportInteraction)
                            ) {
                                Icon(Icons.Outlined.FileUpload, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Export")
                            }
                            OutlinedButton(
                                onClick = { showImportDialog = true },
                                shape = RoundedCornerShape(SideQuestRadius.control),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.FileDownload, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Import")
                            }
                        }
                    }
                }

                // 7. Application Information
                item {
                    SettingsSectionCard(title = "Application Information") {
                        InfoLine("Version", "1.0.0 (Build 1)")
                        InfoLine("Release Date", "December 2026")
                        InfoLine("Effective Timezone", profile.effectiveTimeZone.ifBlank { DateHelper.currentTimeZoneId() })
                        InfoLine("Update Cadence", "Checked every 3 days (user-approved install)")
                        TextButton(onClick = { showChangelogDialog = true }) {
                            Text("View Changelog")
                        }
                    }
                }

                item { Spacer(Modifier.height(40.dp)) }
            }
        }
    }

    if (showImportDialog) {
        val jsonFocus = remember { FocusRequester() }
        var pastedJson by remember { mutableStateOf("") }
        var replaceExisting by remember { mutableStateOf(false) }
        var showValidation by remember { mutableStateOf(false) }
        var submitted by remember { mutableStateOf(false) }
        val jsonError = if (showValidation) SideQuestFormValidation.validateBackupJson(pastedJson) else null

        SideQuestAlertDialog(
            onDismissRequest = { if (!submitted && !isBusy) showImportDialog = false },
            title = { Text("Import Backup", style = MaterialTheme.typography.headlineMedium) },
            text = {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .imePadding(),
                    verticalArrangement = Arrangement.spacedBy(SideQuestSpacing.md)
                ) {
                    Text(
                        "Paste your SideQuest JSON backup (schema v1+) below. A recovery snapshot is saved automatically before importing.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = pastedJson,
                        onValueChange = { pastedJson = it },
                        label = { Text("Backup JSON *") },
                        placeholder = { Text("{\"schemaVersion\": 1, \"categories\": [], ...}") },
                        isError = jsonError != null,
                        supportingText = {
                            if (jsonError != null) {
                                SideQuestFieldError(jsonError)
                            } else {
                                Text("Export a backup first to generate valid JSON.", style = MaterialTheme.typography.bodySmall)
                            }
                        },
                        minLines = 4,
                        maxLines = 8,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                        colors = sideQuestTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(jsonFocus)
                            .semantics { if (jsonError != null) error(jsonError) }
                    )
                    Text("Import Mode", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !replaceExisting,
                            onClick = { replaceExisting = false },
                            shape = sideQuestChipShape(),
                            colors = sideQuestFilterChipColors(),
                            border = sideQuestFilterChipBorder(enabled = true, selected = !replaceExisting),
                            label = { Text("Merge") }
                        )
                        FilterChip(
                            selected = replaceExisting,
                            onClick = { replaceExisting = true },
                            shape = sideQuestChipShape(),
                            colors = sideQuestFilterChipColors(),
                            border = sideQuestFilterChipBorder(enabled = true, selected = replaceExisting),
                            label = { Text("Replace All") }
                        )
                    }
                    if (replaceExisting) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(SideQuestSpacing.xs)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.WarningAmber,
                                contentDescription = "Warning",
                                tint = ext.danger,
                                modifier = Modifier.size(16.dp).padding(top = 1.dp)
                            )
                            Text(
                                "Replace All deletes existing categories, quests, history, and unlocked achievements before restoring.",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.danger
                            )
                        }
                    } else {
                        Text(
                            "Merge adds imported records alongside your current data.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showValidation = true
                        val err = SideQuestFormValidation.validateBackupJson(pastedJson)
                        if (err != null) {
                            jsonFocus.requestFocus()
                            return@Button
                        }
                        if (submitted || isBusy) return@Button
                        submitted = true
                        showImportDialog = false
                        onImportBackup(pastedJson, replaceExisting)
                    },
                    enabled = !submitted && !isBusy,
                    shape = RoundedCornerShape(SideQuestRadius.control)
                ) {
                    SubmittingButtonContent(
                        isSubmitting = submitted || isBusy,
                        label = "Restore Backup",
                        loadingLabel = "Restoring…"
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }, enabled = !submitted && !isBusy) { Text("Cancel") }
            }
        )
    }

    if (showDeleteDialog) {
        var acknowledged by remember { mutableStateOf(false) }
        SideQuestAlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Request Account Deletion", style = MaterialTheme.typography.headlineMedium) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(SideQuestSpacing.md)
                ) {
                    Text(
                        "Initiating deletion places your account into a 3-day recovery window where access is restricted. " +
                            "You may cancel within 3 days before permanent deletion.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { acknowledged = !acknowledged }
                            .semantics {
                                stateDescription = if (acknowledged) "Acknowledged, deletion button enabled"
                                else "Required to enable account deletion"
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = acknowledged, onCheckedChange = { acknowledged = it })
                        Text("I understand this restricts access immediately.", style = MaterialTheme.typography.bodySmall)
                    }
                    HoldToDeleteButton(
                        label = "Initiate Account Deletion",
                        enabled = acknowledged,
                        onConfirmed = {
                            showDeleteDialog = false
                            onRequestDeletion()
                        }
                    )
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showChangelogDialog) {
        SideQuestAlertDialog(
            onDismissRequest = { showChangelogDialog = false },
            title = { Text("SideQuest v1.0.0 Changelog", style = MaterialTheme.typography.headlineMedium) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("• Minimalist glassmorphism identity with Matte Gold progression & Cinzel/Inter typography", style = MaterialTheme.typography.bodySmall)
                    Text("• Google Sign-In & isolated Cloud Firestore persistence", style = MaterialTheme.typography.bodySmall)
                    Text("• Mandatory onboarding & sandboxed interactive tutorial", style = MaterialTheme.typography.bodySmall)
                    Text("• One-time & recurring quests with atomic XP & midnight settlement", style = MaterialTheme.typography.bodySmall)
                    Text("• Categories with independent XP, archiving & cascade deletion", style = MaterialTheme.typography.bodySmall)
                    Text("• Overall Performance charts (1D/1W/1M/1Y) & category drill-down", style = MaterialTheme.typography.bodySmall)
                    Text("• Achievements, titles & level-conditional cosmetic rewards", style = MaterialTheme.typography.bodySmall)
                    Text("• Hold-to-delete safeguards, sound chimes & animation toggle", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = { showChangelogDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(title: String, content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(SideQuestRadius.panel),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
            content()
        }
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
    }
}
