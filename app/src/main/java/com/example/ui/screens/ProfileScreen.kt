package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.engine.ProgressionEngine
import com.example.data.model.AchievementProgress
import com.example.data.model.Category
import com.example.data.model.OccurrenceStatus
import com.example.data.model.TaskOccurrence
import com.example.data.model.UserProfile
import com.example.ui.components.CategoryBadge
import com.example.ui.components.SideQuestAlertDialog
import com.example.ui.components.SideQuestFieldError
import com.example.ui.components.SideQuestFormValidation
import com.example.ui.components.SideQuestGlassCard
import com.example.ui.components.SideQuestHexCrest
import com.example.ui.components.SideQuestTopBar
import com.example.ui.components.SubmittingButtonContent
import com.example.ui.components.XpProgressBar
import com.example.ui.components.rememberAnimatedMetricInt
import com.example.ui.components.sideQuestPressScale
import com.example.ui.components.sideQuestTextFieldColors
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LocalSideQuestColors
import com.example.ui.theme.SideQuestRadius
import com.example.ui.theme.SideQuestSpacing

@Composable
fun ProfileScreen(
    profile: UserProfile,
    categories: List<Category>,
    occurrences: List<TaskOccurrence>,
    achievements: List<AchievementProgress>,
    showSidebarButton: Boolean,
    onOpenSidebar: () -> Unit,
    onUpdateProfile: (Map<String, Any>, String) -> Unit
) {
    val ext = LocalSideQuestColors.current
    val globalProg = remember(profile.globalXp) { ProgressionEngine.xpProgressWithinLevel(profile.globalXp) }
    val totalCompleted = remember(occurrences) {
        occurrences.count { OccurrenceStatus.fromRaw(it.status) == OccurrenceStatus.COMPLETED }
    }
    val unlockedAchievements = remember(achievements) { achievements.filter { it.unlocked } }

    var showEditDialog by remember { mutableStateOf(false) }

    // Zero-permission Android Photo Picker (Google Play compliant)
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            onUpdateProfile(mapOf("photoUrl" to uri.toString().take(500)), "Profile picture updated.")
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            SideQuestTopBar(
                title = "Profile",
                subtitle = "@${profile.username.ifBlank { "traveler" }}",
                showSidebarButton = showSidebarButton,
                onOpenSidebar = onOpenSidebar,
                globalLevel = globalProg.level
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
                // Hero Profile Dossier Card
                item {
                    SideQuestGlassCard(
                        shape = RoundedCornerShape(SideQuestRadius.hero),
                        elevated = true,
                        accentBorder = ext.gold,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.BottomEnd,
                                modifier = Modifier
                                    .semantics { role = Role.Button }
                                    .clickable {
                                        photoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                            ) {
                                val avatarShape = RoundedCornerShape(SideQuestRadius.hero)
                                val hasCustomPhoto = profile.photoUrl.startsWith("content://") || profile.photoUrl.startsWith("http")
                                if (hasCustomPhoto) {
                                    AsyncImage(
                                        model = profile.photoUrl,
                                        contentDescription = "Profile picture",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(84.dp)
                                            .clip(avatarShape)
                                            .border(1.5.dp, ext.gold, avatarShape)
                                    )
                                } else {
                                    Surface(
                                        shape = avatarShape,
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(1.5.dp, ext.gold.copy(alpha = 0.7f)),
                                        modifier = Modifier.size(84.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            SideQuestHexCrest(
                                                modifier = Modifier.size(46.dp),
                                                strokeColor = ext.gold,
                                                coreColor = ext.goldBright,
                                                description = "SideQuest traveler crest"
                                            )
                                        }
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(SideQuestRadius.badge),
                                    color = MaterialTheme.colorScheme.primary,
                                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.surface),
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Outlined.CameraAlt,
                                            contentDescription = "Change avatar",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }

                            Text(
                                text = profile.displayName.ifBlank { "Adventurer" },
                                style = MaterialTheme.typography.displayMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                shape = RoundedCornerShape(SideQuestRadius.badge),
                                color = ext.goldContainer,
                                border = BorderStroke(1.dp, ext.gold.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = profile.selectedTitle.ifBlank { "Initiate" }.uppercase(),
                                    style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.8.sp),
                                    color = ext.goldBright,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            if (profile.bio.isNotBlank()) {
                                Text(
                                    text = profile.bio,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            val editBtnInteraction = remember { MutableInteractionSource() }
                            OutlinedButton(
                                onClick = { showEditDialog = true },
                                interactionSource = editBtnInteraction,
                                shape = RoundedCornerShape(SideQuestRadius.control),
                                modifier = Modifier.sideQuestPressScale(editBtnInteraction)
                            ) {
                                Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Edit Profile")
                            }
                        }
                    }
                }

                // Lifetime Stats 2x2 Grid
                item {
                    val animLevel = rememberAnimatedMetricInt(globalProg.level.toInt(), "prof_lvl")
                    val animXp = rememberAnimatedMetricInt(globalProg.totalXp.toInt(), "prof_xp")
                    val animCompleted = rememberAnimatedMetricInt(totalCompleted, "prof_comp")
                    val animAch = rememberAnimatedMetricInt(unlockedAchievements.size, "prof_ach")
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ProfileStatTile("Global Level", "$animLevel", ext.goldBright, Modifier.weight(1f))
                            ProfileStatTile("Total XP", "$animXp", MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ProfileStatTile("Quests Completed", "$animCompleted", ext.success, Modifier.weight(1f))
                            ProfileStatTile("Achievements", "$animAch", ext.gold, Modifier.weight(1f))
                        }
                    }
                }

                // Global Progression Bar
                item {
                    SideQuestGlassCard(
                        shape = RoundedCornerShape(SideQuestRadius.card),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Global Progression", style = MaterialTheme.typography.titleMedium)
                            XpProgressBar(
                                fraction = globalProg.fraction,
                                height = 8.dp,
                                fillColor = MaterialTheme.colorScheme.primary,
                                progressDescription = "Global Level ${globalProg.level} progress",
                                valueDescription = "${globalProg.xpIntoLevel} of ${globalProg.xpRequiredForNext} XP toward Level ${globalProg.level + 1}"
                            )
                            Text(
                                "${globalProg.xpIntoLevel} / ${globalProg.xpRequiredForNext} XP to Level ${globalProg.level + 1}",
                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Category Levels
                item {
                    Text(
                        "Category Levels",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                categories.forEach { cat ->
                    val cp = ProgressionEngine.xpProgressWithinLevel(cat.categoryXp)
                    item(key = "prof_cat_${cat.id}") {
                        Surface(
                            shape = RoundedCornerShape(SideQuestRadius.card),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CategoryBadge(cat.name, cat.colorHex, cat.iconKey)
                                    Text(
                                        "Level ${cp.level} · ${cp.totalXp} XP",
                                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                        color = ext.goldBright
                                    )
                                }
                                XpProgressBar(
                                    fraction = cp.fraction,
                                    height = 6.dp,
                                    fillColor = MaterialTheme.colorScheme.primary,
                                    progressDescription = "${cat.name} Level ${cp.level} progress",
                                    valueDescription = "${cp.xpIntoLevel} of ${cp.xpRequiredForNext} XP toward Level ${cp.level + 1}"
                                )
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(40.dp)) }
            }
        }
    }

    if (showEditDialog) {
        val focusManager = LocalFocusManager.current
        val displayNameFocus = remember { FocusRequester() }
        val usernameFocus = remember { FocusRequester() }
        var displayName by remember { mutableStateOf(profile.displayName) }
        var username by remember { mutableStateOf(profile.username) }
        var bio by remember { mutableStateOf(profile.bio) }
        var showValidation by remember { mutableStateOf(false) }
        var submitted by remember { mutableStateOf(false) }

        val displayNameError = if (showValidation && displayName.trim().isEmpty()) {
            "Enter a display name (1–50 characters)."
        } else null
        val trimmedUsername = username.trim()
        val usernameError = if (showValidation && !SideQuestFormValidation.isValidUsername(trimmedUsername)) {
            if (trimmedUsername.isEmpty()) "Enter a username handle."
            else "Use letters, numbers, underscores, dots, or hyphens only (no spaces)."
        } else null

        SideQuestAlertDialog(
            onDismissRequest = { if (!submitted) showEditDialog = false },
            title = { Text("Edit Profile", style = MaterialTheme.typography.headlineMedium) },
            text = {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .imePadding(),
                    verticalArrangement = Arrangement.spacedBy(SideQuestSpacing.md)
                ) {
                    Text(
                        text = "Fields marked with * are required.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it.take(50) },
                        label = { Text("Display Name *") },
                        placeholder = { Text("e.g., Adventurer") },
                        isError = displayNameError != null,
                        supportingText = {
                            if (displayNameError != null) SideQuestFieldError(displayNameError)
                            else Text("${displayName.length}/50 characters", style = MaterialTheme.typography.bodySmall)
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(SideQuestRadius.input),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                        colors = sideQuestTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(displayNameFocus)
                            .semantics { if (displayNameError != null) error(displayNameError) }
                    )
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it.take(30) },
                        label = { Text("Username *") },
                        placeholder = { Text("traveler") },
                        prefix = { Text("@") },
                        isError = usernameError != null,
                        supportingText = {
                            if (usernameError != null) SideQuestFieldError(usernameError)
                            else Text("Letters, numbers, _, ., or - (${username.length}/30)", style = MaterialTheme.typography.bodySmall)
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(SideQuestRadius.input),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Ascii,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                        colors = sideQuestTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(usernameFocus)
                            .semantics { if (usernameError != null) error(usernameError) }
                    )
                    OutlinedTextField(
                        value = bio,
                        onValueChange = { bio = it.take(240) },
                        label = { Text("Biography (Optional)") },
                        placeholder = { Text("Share your quest philosophy or goals") },
                        supportingText = { Text("${bio.length}/240 characters", style = MaterialTheme.typography.bodySmall) },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(SideQuestRadius.input),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                        colors = sideQuestTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showValidation = true
                        when {
                            displayName.trim().isEmpty() -> {
                                displayNameFocus.requestFocus()
                                return@Button
                            }
                            !SideQuestFormValidation.isValidUsername(trimmedUsername) -> {
                                usernameFocus.requestFocus()
                                return@Button
                            }
                        }
                        if (submitted) return@Button
                        submitted = true
                        showEditDialog = false
                        onUpdateProfile(
                            mapOf(
                                "displayName" to displayName.trim().ifBlank { "Adventurer" },
                                "username" to trimmedUsername.ifBlank { "traveler" },
                                "bio" to bio.trim()
                            ),
                            "Profile saved."
                        )
                    },
                    enabled = !submitted,
                    shape = RoundedCornerShape(SideQuestRadius.control)
                ) {
                    SubmittingButtonContent(
                        isSubmitting = submitted,
                        label = "Save",
                        loadingLabel = "Saving…"
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showEditDialog = false },
                    enabled = !submitted,
                    shape = RoundedCornerShape(SideQuestRadius.control)
                ) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ProfileStatTile(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    SideQuestGlassCard(
        shape = RoundedCornerShape(SideQuestRadius.card),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = color
            )
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
