package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.engine.DateHelper
import com.example.data.engine.ProgressionEngine
import com.example.data.model.AccentKey
import com.example.data.model.DEFAULT_CATEGORIES
import com.example.data.model.QuestPriority
import com.example.data.model.ThemeMode
import com.example.data.model.UserProfile
import com.example.ui.components.CategoryBadge
import com.example.ui.components.PriorityBadge
import com.example.ui.components.SideQuestAmbientBackdrop
import com.example.ui.components.SideQuestFieldError
import com.example.ui.components.SideQuestFormValidation
import com.example.ui.components.SideQuestGlassCard
import com.example.ui.components.SideQuestHexCrest
import com.example.ui.components.XpProgressBar
import com.example.ui.components.sideQuestChipShape
import com.example.ui.components.sideQuestFilterChipBorder
import com.example.ui.components.sideQuestFilterChipColors
import com.example.ui.components.sideQuestPressScale
import com.example.ui.components.sideQuestTextFieldColors
import com.example.ui.theme.LocalAnimationsEnabled
import com.example.ui.theme.LocalSideQuestColors
import com.example.ui.theme.SideQuestRadius
import com.example.ui.theme.SideQuestSpacing

/**
 * PRD Section 16: Mandatory 7-step Onboarding OR isolated Sandbox Tutorial replay.
 * Tutorial actions strictly stay in local state and NEVER touch real XP, tasks, or analytics.
 */
@Composable
fun OnboardingScreen(
    profile: UserProfile,
    isBusy: Boolean,
    isTutorialReplayOnly: Boolean,
    onCompleteOnboarding: (
        username: String,
        displayName: String,
        bio: String,
        photoUrl: String,
        themeMode: ThemeMode,
        accentKey: AccentKey,
        soundEnabled: Boolean,
        animationsEnabled: Boolean,
        morningHour: Int,
        morningMinute: Int,
        selectedCategoryIds: Set<String>
    ) -> Unit,
    onFinishTutorialReplay: () -> Unit
) {
    val ext = LocalSideQuestColors.current
    val totalSteps = if (isTutorialReplayOnly) 1 else 7
    var step by remember { mutableIntStateOf(0) }

    var tosAccepted by remember { mutableStateOf(false) }
    var displayName by remember(profile.displayName) { mutableStateOf(profile.displayName.ifBlank { "Adventurer" }) }
    var username by remember(profile.username) { mutableStateOf(profile.username.ifBlank { "traveler" }) }
    var bio by remember(profile.bio) { mutableStateOf(profile.bio) }
    var themeMode by remember { mutableStateOf(ThemeMode.fromRaw(profile.themeMode)) }
    var soundEnabled by remember { mutableStateOf(profile.soundEnabled) }
    var animationsEnabled by remember { mutableStateOf(profile.animationsEnabled) }
    var morningHour by remember { mutableIntStateOf(profile.morningSummaryHour.toInt()) }
    var selectedCategories by remember {
        mutableStateOf(DEFAULT_CATEGORIES.map { it.id }.toSet())
    }

    // Isolated sandbox tutorial state (NEVER persisted to Firestore)
    var sandboxTitle by remember { mutableStateOf("Complete a 20-minute run") }
    var sandboxCreated by remember { mutableStateOf(false) }
    var sandboxCompleted by remember { mutableStateOf(false) }
    var sandboxXp by remember { mutableLongStateOf(0L) }

    val focusManager = LocalFocusManager.current
    val displayNameFocus = remember { FocusRequester() }
    val usernameFocus = remember { FocusRequester() }
    var showStepValidation by remember(step) { mutableStateOf(false) }

    val trimmedDisplayName = displayName.trim()
    val trimmedUsername = username.trim()
    val displayNameError = if (showStepValidation && step == 1 && trimmedDisplayName.isEmpty()) {
        "Enter a display name (1–50 characters)."
    } else null
    val usernameError = if (showStepValidation && step == 1 && !SideQuestFormValidation.isValidUsername(trimmedUsername)) {
        if (trimmedUsername.isEmpty()) "Enter a username handle."
        else "Use letters, numbers, underscores, dots, or hyphens only (no spaces)."
    } else null

    val stepHasError = when {
        isTutorialReplayOnly -> !sandboxCompleted
        step == 0 -> !tosAccepted
        step == 1 -> trimmedDisplayName.isEmpty() || !SideQuestFormValidation.isValidUsername(trimmedUsername)
        step == 3 -> selectedCategories.isEmpty()
        step == 6 -> !sandboxCompleted
        else -> false
    }

    val animationsOn = LocalAnimationsEnabled.current

    SideQuestAmbientBackdrop(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = SideQuestSpacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 580.dp)
            ) {
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isTutorialReplayOnly) "Sandbox Tutorial" else "SideQuest Setup",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = if (isTutorialReplayOnly) "Practice Mode" else "Step ${step + 1} of $totalSteps",
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = ext.functionalBlueBright
                    )
                }
                Spacer(Modifier.height(10.dp))
                if (isTutorialReplayOnly) {
                    LinearProgressIndicator(
                        progress = { if (sandboxCompleted) 1f else 0.5f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(SideQuestRadius.xs)),
                        color = ext.functionalBlueBright,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        repeat(totalSteps) { i ->
                            val targetBarColor = when {
                                i < step -> ext.gold
                                i == step -> ext.functionalBlueBright
                                else -> MaterialTheme.colorScheme.surfaceContainerHighest
                            }
                            val barColor by animateColorAsState(
                                targetValue = targetBarColor,
                                animationSpec = tween(durationMillis = if (animationsOn) 200 else 0),
                                label = "onb_step_$i"
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(SideQuestRadius.xs))
                                    .background(barColor)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(22.dp))

                val stepRenderKey = if (isTutorialReplayOnly) -1 else step
                val stepContent: @Composable (Int) -> Unit = { currentStep ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (currentStep == -1 || currentStep == 6) {
                            TutorialSandboxStep(
                                sandboxTitle = sandboxTitle,
                                onTitleChange = { sandboxTitle = it },
                                created = sandboxCreated,
                                completed = sandboxCompleted,
                                sandboxXp = sandboxXp,
                                onCreateSample = { sandboxCreated = true },
                                onCompleteSample = {
                                    sandboxCompleted = true
                                    sandboxXp = QuestPriority.HIGH.xpReward
                                }
                            )
                            if (showStepValidation && !sandboxCompleted) {
                                SideQuestFieldError(
                                    if (!sandboxCreated) "Create the sample quest above, then complete it to continue."
                                    else "Confirm completion of the sample quest above to continue."
                                )
                            }
                        } else when (currentStep) {
                            0 -> {
                                SideQuestGlassCard(
                                    shape = RoundedCornerShape(SideQuestRadius.card),
                                    accentBorder = ext.gold,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Icon(Icons.Rounded.VerifiedUser, null, tint = ext.goldBright)
                                        Column {
                                            Text("Google Account Verified", style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                "Your personal quest log is isolated and synced across devices.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                                Text("Terms & Privacy Policy", style = MaterialTheme.typography.headlineMedium)
                                SideQuestGlassCard(
                                    shape = RoundedCornerShape(SideQuestRadius.card),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "By continuing, you agree to SideQuest Terms of Service (v1.0) and Privacy Policy. " +
                                            "Your task definitions, XP transactions, and settings are stored strictly under your private " +
                                            "account ID. You may export or request deletion of your account data at any time in Settings.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(SideQuestRadius.control))
                                .clickable { tosAccepted = !tosAccepted }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = tosAccepted,
                                onCheckedChange = { tosAccepted = it },
                                modifier = Modifier.testTag("onboarding_tos_checkbox")
                            )
                            Text(
                                "I accept the Terms of Service & Privacy Policy (v1.0)",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        if (showStepValidation && !tosAccepted) {
                            SideQuestFieldError("Accept the Terms & Privacy Policy to continue.")
                        }
                    }

                    1 -> {
                        Text("Traveler Identity", style = MaterialTheme.typography.headlineMedium)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            SideQuestGlassCard(
                                shape = RoundedCornerShape(SideQuestRadius.control),
                                accentBorder = ext.gold,
                                modifier = Modifier.size(64.dp)
                            ) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    SideQuestHexCrest(
                                        modifier = Modifier.size(40.dp),
                                        strokeColor = ext.gold,
                                        coreColor = ext.goldBright
                                    )
                                }
                            }
                            Column {
                                Text("Geometric Traveler Crest", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "You can upload a custom photo anytime from Profile.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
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
                                .testTag("onboarding_display_name")
                        )
                        OutlinedTextField(
                            value = username,
                            onValueChange = { username = it.take(30) },
                            label = { Text("Username Handle *") },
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
                            label = { Text("Short Bio (Optional)") },
                            placeholder = { Text("What are you leveling up this season?") },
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

                    2 -> {
                        Text("Appearance & Preferences", style = MaterialTheme.typography.headlineMedium)
                        Text("Theme Mode", style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemeMode.entries.forEach { mode ->
                                val selected = themeMode == mode
                                FilterChip(
                                    selected = selected,
                                    onClick = { themeMode = mode },
                                    label = { Text(mode.displayName) },
                                    shape = sideQuestChipShape(),
                                    colors = sideQuestFilterChipColors(),
                                    border = sideQuestFilterChipBorder(enabled = true, selected = selected)
                                )
                            }
                        }
                        SideQuestGlassCard(
                            shape = RoundedCornerShape(SideQuestRadius.card),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                PrefToggleRow("Sound Effects", "Chimes for XP, levels & achievements", soundEnabled) { soundEnabled = it }
                                HorizontalDivider(color = ext.glassBorderBottom)
                                PrefToggleRow("Animations", "Smooth transitions & reward reveals", animationsEnabled) { animationsEnabled = it }
                            }
                        }
                        Text(
                            "Morning Summary Time: ${DateHelper.formatTime(morningHour, 0)}",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(6, 7, 8, 9, 10).forEach { h ->
                                val selected = morningHour == h
                                FilterChip(
                                    selected = selected,
                                    onClick = { morningHour = h },
                                    label = { Text("${h}AM") },
                                    shape = sideQuestChipShape(),
                                    colors = sideQuestFilterChipColors(),
                                    border = sideQuestFilterChipBorder(enabled = true, selected = selected)
                                )
                            }
                        }
                    }

                    3 -> {
                        Text("Review Quest Categories", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "Fitness, academics, work, and recovery live together as ordinary categories. Pick the realms you want to track:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        DEFAULT_CATEGORIES.forEach { tpl ->
                            val isSelected = tpl.id in selectedCategories
                            SideQuestGlassCard(
                                shape = RoundedCornerShape(SideQuestRadius.card),
                                elevated = isSelected,
                                accentBorder = if (isSelected) ext.functionalBlueBright else null,
                                onClick = {
                                    selectedCategories = if (isSelected && selectedCategories.size > 1) {
                                        selectedCategories - tpl.id
                                    } else {
                                        selectedCategories + tpl.id
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .semantics {
                                        stateDescription = if (isSelected) "Selected" else "Not selected"
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = tpl.name,
                                        tint = if (isSelected) ext.functionalBlueBright else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        CategoryBadge(tpl.name, tpl.colorHex, tpl.iconKey)
                                        Spacer(Modifier.height(4.dp))
                                        Text(tpl.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                        if (showStepValidation && selectedCategories.isEmpty()) {
                            SideQuestFieldError("Select at least one category to continue.")
                        }
                    }

                    4 -> {
                        Text("Priority & Fixed XP System", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "Every quest has one of five fixed priority tiers. Completing awards XP to both Global and Category levels; incomplete quests at midnight receive the matching penalty.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        SideQuestGlassCard(
                            shape = RoundedCornerShape(SideQuestRadius.card),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                QuestPriority.entries.forEachIndexed { idx, prio ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        PriorityBadge(prio, showXp = false)
                                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                            Text("+${prio.xpReward} XP", style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"), color = ext.success)
                                            Text("${prio.xpPenalty} XP", style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"), color = ext.danger)
                                        }
                                    }
                                    if (idx < QuestPriority.entries.lastIndex) {
                                        HorizontalDivider(color = ext.glassBorderBottom)
                                    }
                                }
                            }
                        }
                    }

                    5 -> {
                        Text("Level Progression Curve", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "Levels follow an exponential curve so every milestone feels earned: Threshold(L) = 100 × (L − 1)².",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        SideQuestGlassCard(
                            shape = RoundedCornerShape(SideQuestRadius.card),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                val levels = listOf(1L, 2L, 3L, 4L, 5L, 7L, 10L)
                                levels.forEachIndexed { idx, lvl ->
                                    val needed = ProgressionEngine.thresholdForLevel(lvl)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Level $lvl", style = MaterialTheme.typography.titleSmall, color = ext.goldBright)
                                        Text("$needed total XP", style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (idx < levels.lastIndex) {
                                        HorizontalDivider(color = ext.glassBorderBottom)
                                    }
                                }
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(SideQuestRadius.card),
                            color = ext.dangerContainer.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, ext.danger.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Penalties can trigger level regression (minimum Level 1, minimum 0 XP). Conditional cosmetic rewards remain active only while you hold the required level.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    if (animationsOn) {
                        AnimatedContent(
                            targetState = stepRenderKey,
                            transitionSpec = {
                                val forward = targetState >= initialState
                                val offsetFraction = if (forward) 18 else -18
                                (fadeIn(tween(180)) + slideInHorizontally(tween(200)) { it / offsetFraction }) togetherWith
                                    fadeOut(tween(130))
                            },
                            label = "onboarding_step_transition"
                        ) { targetKey ->
                            stepContent(targetKey)
                        }
                    } else {
                        stepContent(stepRenderKey)
                    }
                }

                // Bottom Navigation Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (!isTutorialReplayOnly && step > 0) {
                        OutlinedButton(
                            onClick = { step-- },
                            shape = RoundedCornerShape(SideQuestRadius.control),
                            modifier = Modifier.weight(1f).height(50.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Back")
                        }
                    } else if (isTutorialReplayOnly) {
                        OutlinedButton(
                            onClick = onFinishTutorialReplay,
                            shape = RoundedCornerShape(SideQuestRadius.control),
                            modifier = Modifier.weight(1f).height(50.dp)
                        ) {
                            Text("Exit Tutorial")
                        }
                    }

                    val nextInteraction = remember { MutableInteractionSource() }
                    Button(
                        onClick = {
                            if (stepHasError) {
                                showStepValidation = true
                                if (!isTutorialReplayOnly && step == 1) {
                                    when {
                                        trimmedDisplayName.isEmpty() -> displayNameFocus.requestFocus()
                                        !SideQuestFormValidation.isValidUsername(trimmedUsername) -> usernameFocus.requestFocus()
                                    }
                                }
                                return@Button
                            }
                            if (isTutorialReplayOnly) {
                                onFinishTutorialReplay()
                            } else if (step < totalSteps - 1) {
                                showStepValidation = false
                                step++
                            } else {
                                onCompleteOnboarding(
                                    trimmedUsername, trimmedDisplayName, bio.trim(), "crest_default",
                                    themeMode, AccentKey.QUEST_GOLD, soundEnabled, animationsEnabled,
                                    morningHour, 0, selectedCategories
                                )
                            }
                        },
                        enabled = !isBusy,
                        interactionSource = nextInteraction,
                        shape = RoundedCornerShape(SideQuestRadius.control),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(50.dp)
                            .sideQuestPressScale(nextInteraction)
                            .testTag("onboarding_next_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                            Spacer(Modifier.size(8.dp))
                            Text("Saving…")
                        } else {
                            Text(
                                when {
                                    isTutorialReplayOnly -> "Finish Practice"
                                    step == totalSteps - 1 -> "Enter SideQuest"
                                    else -> "Continue"
                                }
                            )
                            Spacer(Modifier.size(6.dp))
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PrefToggleRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun TutorialSandboxStep(
    sandboxTitle: String,
    onTitleChange: (String) -> Unit,
    created: Boolean,
    completed: Boolean,
    sandboxXp: Long,
    onCreateSample: () -> Unit,
    onCompleteSample: () -> Unit
) {
    val ext = LocalSideQuestColors.current
    Text("Interactive Tutorial (Isolated)", style = MaterialTheme.typography.headlineMedium)
    Text(
        "Practice creating and completing a quest below. Nothing here modifies your real XP, task history, or analytics.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    // Simulated XP Glass Card
    SideQuestGlassCard(
        shape = RoundedCornerShape(SideQuestRadius.card),
        accentBorder = ext.gold,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("SANDBOX LEVEL 1", style = MaterialTheme.typography.labelMedium, color = ext.goldBright)
                Text("$sandboxXp / 100 XP", style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"), color = ext.goldBright)
            }
            XpProgressBar(
                fraction = sandboxXp / 100f,
                progressDescription = "Sandbox tutorial Level 1 progress",
                valueDescription = "$sandboxXp of 100 XP"
            )
        }
    }

    if (!created) {
        val sampleFocus = remember { FocusRequester() }
        var showSampleError by remember { mutableStateOf(false) }
        val sampleError = if (showSampleError && sandboxTitle.trim().isEmpty()) {
            "Enter a sample quest title to try creating one."
        } else null
        OutlinedTextField(
            value = sandboxTitle,
            onValueChange = { onTitleChange(it.take(80)) },
            label = { Text("Sample Quest Title *") },
            placeholder = { Text("e.g., Complete a 20-minute run") },
            isError = sampleError != null,
            supportingText = {
                if (sampleError != null) SideQuestFieldError(sampleError)
                else Text("${sandboxTitle.length}/80 characters (practice only)", style = MaterialTheme.typography.bodySmall)
            },
            singleLine = true,
            shape = RoundedCornerShape(SideQuestRadius.input),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done
            ),
            colors = sideQuestTextFieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(sampleFocus)
                .semantics { if (sampleError != null) error(sampleError) }
        )
        PriorityBadge(QuestPriority.HIGH)
        Button(
            onClick = {
                if (sandboxTitle.trim().isEmpty()) {
                    showSampleError = true
                    sampleFocus.requestFocus()
                    return@Button
                }
                onCreateSample()
            },
            shape = RoundedCornerShape(SideQuestRadius.control),
            modifier = Modifier.fillMaxWidth().testTag("tutorial_create_sample_button")
        ) {
            Text("1. Create Sample Quest")
        }
    } else {
        Surface(
            shape = RoundedCornerShape(SideQuestRadius.card),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, if (completed) ext.success else ext.gold),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(sandboxTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    PriorityBadge(QuestPriority.HIGH)
                }
                if (!completed) {
                    Button(
                        onClick = onCompleteSample,
                        shape = RoundedCornerShape(SideQuestRadius.control),
                        modifier = Modifier.fillMaxWidth().testTag("tutorial_complete_sample_button")
                    ) {
                        Text("2. Confirm Completion (+40 XP)")
                    }
                } else {
                    Text(
                        "Quest Completed! +40 sandbox XP awarded. Use the top-left sidebar icon inside the app to navigate all 7 sections.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.success
                    )
                }
            }
        }
    }
}
