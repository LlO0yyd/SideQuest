package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.auth.signOutUser
import com.example.data.model.AccentKey
import com.example.data.model.SideQuestEvent
import com.example.data.model.ThemeMode
import com.example.data.repository.SideQuestRepository
import com.example.ui.components.EventCelebrationOverlay
import com.example.ui.components.SideQuestAmbientBackdrop
import com.example.ui.components.SideQuestBrandSeal
import com.example.ui.components.SideQuestGlassCard
import com.example.ui.components.glassBorderStroke
import com.example.ui.screens.AchievementsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PerformanceScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.theme.LocalAnimationsEnabled
import com.example.ui.theme.LocalSideQuestColors
import com.example.ui.theme.SideQuestRadius
import com.example.ui.theme.SideQuestTheme
import com.example.ui.theme.SideQuestWordmarkCompactStyle
import com.example.ui.viewmodel.SideQuestUiState
import com.example.ui.viewmodel.SideQuestViewModel
import com.example.widget.WidgetSnapshotStore
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * PRD Section 4.2 Exact 7 Sidebar Destinations
 */
enum class SideQuestDestination(val label: String, val icon: ImageVector) {
    DASHBOARD("Dashboard", Icons.Outlined.Dashboard),
    TASKS("Tasks", Icons.Outlined.CheckBox),
    CATEGORIES("Categories", Icons.Outlined.Category),
    PERFORMANCE("Overall Performance", Icons.Outlined.BarChart),
    ACHIEVEMENTS("Achievements", Icons.Outlined.EmojiEvents),
    PROFILE("Profile", Icons.Outlined.Person),
    SETTINGS("Settings", Icons.Outlined.Settings)
}

@Composable
fun SideQuestApp(
    requestedDestination: Pair<SideQuestDestination, Long>? = null
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    val appContext = LocalContext.current.applicationContext

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    LaunchedEffect(user?.uid) {
        if (user == null) {
            WidgetSnapshotStore.clearSignedOut(appContext)
        }
    }

    if (user == null) {
        SideQuestTheme(themeMode = ThemeMode.DARK, accentKey = AccentKey.QUEST_GOLD) {
            AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
        }
    } else {
        key(user.uid) {
            val vm: SideQuestViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val dbId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(dbId)
                        SideQuestViewModel(
                            repository = SideQuestRepository(db),
                            currentUserId = user.uid,
                            initialDisplayName = user.displayName ?: "Adventurer"
                        )
                    }
                }
            )
            AuthenticatedSideQuestShell(
                viewModel = vm,
                userEmail = user.email ?: "",
                requestedDestination = requestedDestination
            )
        }
    }
}

@Composable
private fun AuthenticatedSideQuestShell(
    viewModel: SideQuestViewModel,
    userEmail: String,
    requestedDestination: Pair<SideQuestDestination, Long>?
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val replayingTutorial by viewModel.replayingTutorial.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val scope = rememberCoroutineScope()

    var activeEvent by remember { mutableStateOf<SideQuestEvent?>(null) }
    var destination by remember { mutableStateOf(requestedDestination?.first ?: SideQuestDestination.DASHBOARD) }
    val drawerState = rememberDrawerState(DrawerValue.Closed)

    LaunchedEffect(requestedDestination) {
        if (requestedDestination != null) {
            destination = requestedDestination.first
            scope.launch {
                if (drawerState.isOpen) drawerState.close()
            }
        }
    }

    LaunchedEffect(uiState) {
        val ready = uiState as? SideQuestUiState.Ready ?: return@LaunchedEffect
        WidgetSnapshotStore.saveFromAppState(
            context = context,
            uid = viewModel.currentUserId,
            profile = ready.profile,
            occurrences = ready.occurrences,
            todayKey = ready.todayKey,
            settledForToday = true
        )
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshDayAndSettle()
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { ev ->
            activeEvent = ev
            delay(3200)
            if (activeEvent == ev) activeEvent = null
        }
    }

    val themeMode = (uiState as? SideQuestUiState.Ready)?.profile?.let { ThemeMode.fromRaw(it.themeMode) } ?: ThemeMode.DARK
    val accentKey = (uiState as? SideQuestUiState.Ready)?.profile?.let { AccentKey.fromRaw(it.accentKey) } ?: AccentKey.QUEST_GOLD
    val animationsOn = (uiState as? SideQuestUiState.Ready)?.profile?.animationsEnabled ?: true

    SideQuestTheme(
        themeMode = themeMode,
        accentKey = accentKey,
        animationsEnabled = animationsOn
    ) {
        val ext = LocalSideQuestColors.current
        val effectiveAnimations = LocalAnimationsEnabled.current
        SideQuestAmbientBackdrop(modifier = Modifier.fillMaxSize()) {
            when (val state = uiState) {
                SideQuestUiState.Loading -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "Loading your quest chronicle…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                is SideQuestUiState.Error -> {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(28.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Unable to sync SideQuest", style = MaterialTheme.typography.headlineMedium)
                        Spacer(Modifier.height(8.dp))
                        Text(state.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(16.dp))
                        OutlinedButton(
                            onClick = { signOutUser(credentialManager, scope) },
                            shape = RoundedCornerShape(SideQuestRadius.control)
                        ) {
                            Text("Sign Out")
                        }
                    }
                }

                is SideQuestUiState.Ready -> {
                    if (state.profile.deletionRequestedAtMillis > 0L) {
                        DeletionRecoveryGate(
                            requestedAtMillis = state.profile.deletionRequestedAtMillis,
                            onCancelDeletion = { viewModel.cancelAccountDeletion() },
                            onSignOut = { signOutUser(credentialManager, scope) }
                        )
                    } else if (!state.profile.onboardingCompleted || replayingTutorial) {
                        BackHandler(enabled = replayingTutorial) {
                            viewModel.setReplayingTutorial(false)
                        }
                        OnboardingScreen(
                            profile = state.profile,
                            isBusy = isBusy,
                            isTutorialReplayOnly = replayingTutorial && state.profile.onboardingCompleted,
                            onCompleteOnboarding = { u, d, b, p, tm, ak, snd, anim, hr, mn, catIds ->
                                viewModel.completeOnboarding(u, d, b, p, tm, ak, snd, anim, hr, mn, catIds)
                            },
                            onFinishTutorialReplay = { viewModel.setReplayingTutorial(false) }
                        )
                    } else {
                        BackHandler(enabled = destination != SideQuestDestination.DASHBOARD && !drawerState.isOpen) {
                            destination = SideQuestDestination.DASHBOARD
                        }
                        BackHandler(enabled = drawerState.isOpen) {
                            scope.launch { drawerState.close() }
                        }

                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val isExpanded = maxWidth >= 840.dp
                            val drawerContent: @Composable () -> Unit = {
                                SideQuestDrawerBody(
                                    displayName = state.profile.displayName,
                                    selectedTitle = state.profile.selectedTitle,
                                    globalLevel = state.profile.globalLevel,
                                    currentDestination = destination,
                                    onSelect = { dest ->
                                        destination = dest
                                        if (!isExpanded) {
                                            scope.launch { drawerState.close() }
                                        }
                                    }
                                )
                            }

                            val mainBody: @Composable () -> Unit = {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    val renderDestination: @Composable (SideQuestDestination) -> Unit = { targetDest ->
                                        when (targetDest) {
                                            SideQuestDestination.DASHBOARD -> DashboardScreen(
                                                profile = state.profile,
                                                categories = state.categories,
                                                occurrences = state.occurrences,
                                                transactions = state.transactions,
                                                todayKey = state.todayKey,
                                                showSidebarButton = !isExpanded,
                                                onOpenSidebar = { scope.launch { drawerState.open() } },
                                                onCompleteConfirmed = { viewModel.completeOccurrence(it) },
                                                onOpenTasks = { destination = SideQuestDestination.TASKS }
                                            )

                                            SideQuestDestination.TASKS -> TasksScreen(
                                                categories = state.categories,
                                                tasks = state.tasks,
                                                occurrences = state.occurrences,
                                                todayKey = state.todayKey,
                                                globalLevel = state.profile.globalLevel,
                                                showSidebarButton = !isExpanded,
                                                onOpenSidebar = { scope.launch { drawerState.open() } },
                                                onCreateTask = viewModel::createTask,
                                                onUpdateOccurrence = viewModel::updateOccurrence,
                                                onCompleteOccurrence = viewModel::completeOccurrence,
                                                onRescheduleOccurrence = viewModel::rescheduleOccurrence,
                                                onDeleteOccurrenceOnly = viewModel::deleteOccurrenceOnly,
                                                onDeleteRecurringSeries = viewModel::deleteRecurringSeries,
                                                onUpdateRecurringSchedule = viewModel::updateRecurringSchedule,
                                                isBusy = isBusy
                                            )

                                            SideQuestDestination.CATEGORIES -> CategoriesScreen(
                                                categories = state.categories,
                                                globalLevel = state.profile.globalLevel,
                                                showSidebarButton = !isExpanded,
                                                onOpenSidebar = { scope.launch { drawerState.open() } },
                                                onCreateCategory = viewModel::createCategory,
                                                onUpdateCategory = viewModel::updateCategory,
                                                onSetArchived = viewModel::setCategoryArchived,
                                                onDeleteCategory = viewModel::deleteCategory
                                            )

                                            SideQuestDestination.PERFORMANCE -> PerformanceScreen(
                                                profile = state.profile,
                                                categories = state.categories,
                                                occurrences = state.occurrences,
                                                transactions = state.transactions,
                                                todayKey = state.todayKey,
                                                showSidebarButton = !isExpanded,
                                                onOpenSidebar = { scope.launch { drawerState.open() } }
                                            )

                                            SideQuestDestination.ACHIEVEMENTS -> AchievementsScreen(
                                                profile = state.profile,
                                                achievementProgress = state.achievementProgress,
                                                showSidebarButton = !isExpanded,
                                                onOpenSidebar = { scope.launch { drawerState.open() } },
                                                onEquipTitle = { title ->
                                                    viewModel.updateProfile(mapOf("selectedTitle" to title), "Title equipped: $title")
                                                },
                                                onApplyAccent = { accent ->
                                                    viewModel.updateProfile(mapOf("accentKey" to accent), "Accent applied.")
                                                }
                                            )

                                            SideQuestDestination.PROFILE -> ProfileScreen(
                                                profile = state.profile,
                                                categories = state.categories,
                                                occurrences = state.occurrences,
                                                achievements = state.achievementProgress,
                                                showSidebarButton = !isExpanded,
                                                onOpenSidebar = { scope.launch { drawerState.open() } },
                                                onUpdateProfile = { map, msg -> viewModel.updateProfile(map, msg) }
                                            )

                                            SideQuestDestination.SETTINGS -> SettingsScreen(
                                                profile = state.profile,
                                                userEmail = userEmail,
                                                showSidebarButton = !isExpanded,
                                                onOpenSidebar = { scope.launch { drawerState.open() } },
                                                onUpdateProfile = { map, msg -> viewModel.updateProfile(map, msg) },
                                                onTestSound = viewModel::testSound,
                                                onReplayTutorial = { viewModel.setReplayingTutorial(true) },
                                                onGenerateExportJson = viewModel::generateExportJson,
                                                onImportBackup = viewModel::importBackup,
                                                onRequestDeletion = viewModel::requestAccountDeletion,
                                                onCancelDeletion = viewModel::cancelAccountDeletion,
                                                onSignOut = { signOutUser(credentialManager, scope) },
                                                isBusy = isBusy
                                            )
                                        }
                                    }

                                    if (effectiveAnimations) {
                                        AnimatedContent(
                                            targetState = destination,
                                            transitionSpec = {
                                                (fadeIn(tween(180)) + slideInVertically(tween(200)) { it / 28 }) togetherWith
                                                    fadeOut(tween(130))
                                            },
                                            label = "destination_transition"
                                        ) { targetDest ->
                                            renderDestination(targetDest)
                                        }
                                    } else {
                                        renderDestination(destination)
                                    }
                                }
                            }

                            if (isExpanded) {
                                PermanentNavigationDrawer(
                                    drawerContent = {
                                        PermanentDrawerSheet(
                                            drawerContainerColor = ext.glassElevated,
                                            drawerTonalElevation = 0.dp,
                                            modifier = Modifier
                                                .width(270.dp)
                                                .border(
                                                    BorderStroke(1.dp, ext.glassBorderBottom)
                                                )
                                        ) {
                                            drawerContent()
                                        }
                                    },
                                    content = mainBody
                                )
                            } else {
                                val modalDrawerShape = RoundedCornerShape(
                                    topEnd = SideQuestRadius.panel,
                                    bottomEnd = SideQuestRadius.panel
                                )
                                ModalNavigationDrawer(
                                    drawerState = drawerState,
                                    scrimColor = Color.Black.copy(alpha = 0.58f),
                                    drawerContent = {
                                        ModalDrawerSheet(
                                            drawerContainerColor = ext.glassElevated,
                                            drawerTonalElevation = 0.dp,
                                            drawerShape = modalDrawerShape,
                                            modifier = Modifier
                                                .width(284.dp)
                                                .border(glassBorderStroke(), modalDrawerShape)
                                        ) {
                                            drawerContent()
                                        }
                                    },
                                    content = mainBody
                                )
                            }
                        }
                    }
                }
            }

            EventCelebrationOverlay(
                event = activeEvent,
                onDismiss = { activeEvent = null },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.statusBars)
            )
        }
    }
}

@Composable
private fun SideQuestDrawerBody(
    displayName: String,
    selectedTitle: String,
    globalLevel: Long,
    currentDestination: SideQuestDestination,
    onSelect: (SideQuestDestination) -> Unit
) {
    val ext = LocalSideQuestColors.current
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Minimal Brand Header with geometric vector emblem & Cinzel SIDEQUEST wordmark
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(SideQuestRadius.control),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, ext.gold.copy(alpha = 0.55f)),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    SideQuestBrandSeal(
                        modifier = Modifier.size(28.dp),
                        strokeColor = ext.goldBright,
                        innerAccentColor = ext.gold,
                        description = "SideQuest Logo"
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "SIDEQUEST",
                    style = SideQuestWordmarkCompactStyle,
                    color = ext.goldBright,
                    maxLines = 1
                )
                Text(
                    text = "$displayName · Lv $globalLevel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Surface(
                    shape = RoundedCornerShape(SideQuestRadius.badge),
                    color = ext.goldContainer,
                    border = BorderStroke(0.5.dp, ext.gold.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = selectedTitle.ifBlank { "Initiate" }.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.6.sp
                        ),
                        color = ext.goldBright,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }

        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant,
            modifier = Modifier.padding(vertical = 8.dp)
        )

        Text(
            text = "NAVIGATION",
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )

        SideQuestDestination.entries.forEach { dest ->
            val isSelected = currentDestination == dest
            Surface(
                onClick = { onSelect(dest) },
                shape = RoundedCornerShape(SideQuestRadius.pill),
                color = if (isSelected) ext.functionalBlueContainer.copy(alpha = 0.88f) else Color.Transparent,
                border = if (isSelected) BorderStroke(1.dp, ext.functionalBlueBright.copy(alpha = 0.45f)) else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics {
                        role = Role.Tab
                        selected = isSelected
                    }
                    .testTag("nav_${dest.name.lowercase()}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .padding(end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(22.dp)
                            .background(if (isSelected) ext.functionalBlueBright else Color.Transparent)
                    )
                    Spacer(Modifier.width(10.dp))
                    Icon(
                        imageVector = dest.icon,
                        contentDescription = dest.label,
                        tint = if (isSelected) ext.onFunctionalBlueContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = dest.label,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (isSelected) ext.onFunctionalBlueContainer else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun DeletionRecoveryGate(
    requestedAtMillis: Long,
    onCancelDeletion: () -> Unit,
    onSignOut: () -> Unit
) {
    val ext = LocalSideQuestColors.current
    val threeDaysMs = 3L * 24L * 60L * 60L * 1000L
    val remainingHours = ((requestedAtMillis + threeDaysMs - System.currentTimeMillis()) / (60L * 60L * 1000L)).coerceAtLeast(0L)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        SideQuestGlassCard(
            shape = RoundedCornerShape(SideQuestRadius.panel),
            elevated = true,
            accentBorder = ext.danger
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = ext.danger, modifier = Modifier.size(40.dp))
                Text("Account Deletion Pending", style = MaterialTheme.typography.headlineMedium, color = ext.danger)
                Text(
                    "Access is restricted during the 3-day recovery window (~${remainingHours}h remaining). You may cancel now to restore your quests and progression.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onCancelDeletion,
                    shape = RoundedCornerShape(SideQuestRadius.control),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Cancel Deletion & Restore Account")
                }
                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(SideQuestRadius.control),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Sign Out")
                }
            }
        }
    }
}
