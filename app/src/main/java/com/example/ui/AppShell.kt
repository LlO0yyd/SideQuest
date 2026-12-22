package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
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
import com.example.ui.screens.AchievementsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PerformanceScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.theme.EmblemBacking
import com.example.ui.theme.LocalSideQuestColors
import com.example.ui.theme.SideQuestRadius
import com.example.ui.theme.SideQuestTheme
import com.example.ui.viewmodel.SideQuestUiState
import com.example.ui.viewmodel.SideQuestViewModel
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
fun SideQuestApp() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        SideQuestTheme(themeMode = ThemeMode.DARK, accentKey = AccentKey.ELECTRIC_BLUE) {
            AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
        }
    } else {
        // Key composition AND ViewModel strictly by UID so account switch tears down state cleanly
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
                userEmail = user.email ?: ""
            )
        }
    }
}

@Composable
private fun AuthenticatedSideQuestShell(
    viewModel: SideQuestViewModel,
    userEmail: String
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val replayingTutorial by viewModel.replayingTutorial.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val scope = rememberCoroutineScope()

    var activeEvent by remember { mutableStateOf<SideQuestEvent?>(null) }
    var destination by remember { mutableStateOf(SideQuestDestination.DASHBOARD) }
    val drawerState = rememberDrawerState(DrawerValue.Closed)

    // Re-evaluate midnight settlement whenever app returns to foreground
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
    val accentKey = (uiState as? SideQuestUiState.Ready)?.profile?.let { AccentKey.fromRaw(it.accentKey) } ?: AccentKey.ELECTRIC_BLUE
    val animationsOn = (uiState as? SideQuestUiState.Ready)?.profile?.animationsEnabled ?: true

    SideQuestTheme(
        themeMode = themeMode,
        accentKey = accentKey,
        animationsEnabled = animationsOn
    ) {
        val ext = LocalSideQuestColors.current

        Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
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
                        OutlinedButton(onClick = { signOutUser(credentialManager, scope) }) {
                            Text("Sign Out")
                        }
                    }
                }

                is SideQuestUiState.Ready -> {
                    // 3-day deletion recovery lock screen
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
                        // Secondary screen back handling returns cleanly to Dashboard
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
                                    when (destination) {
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
                            }

                            if (isExpanded) {
                                PermanentNavigationDrawer(
                                    drawerContent = {
                                        PermanentDrawerSheet(
                                            drawerContainerColor = MaterialTheme.colorScheme.surface,
                                            modifier = Modifier.width(270.dp)
                                        ) {
                                            drawerContent()
                                        }
                                    },
                                    content = mainBody
                                )
                            } else {
                                ModalNavigationDrawer(
                                    drawerState = drawerState,
                                    drawerContent = {
                                        ModalDrawerSheet(
                                            drawerContainerColor = MaterialTheme.colorScheme.surface,
                                            modifier = Modifier.width(288.dp)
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

            // Floating celebration / XP / error overlay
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
        // Brand Header with restrained gold frame & emblem
        Surface(
            shape = RoundedCornerShape(SideQuestRadius.card),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, ext.gold.copy(alpha = 0.30f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(SideQuestRadius.input),
                    color = EmblemBacking,
                    border = BorderStroke(1.dp, ext.gold.copy(alpha = 0.45f)),
                    modifier = Modifier.size(46.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.sidequest_icon_fg),
                        contentDescription = "SideQuest Logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "SIDEQUEST",
                        style = MaterialTheme.typography.headlineLarge,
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
                        shape = RoundedCornerShape(6.dp),
                        color = ext.goldContainer.copy(alpha = 0.8f)
                    ) {
                        Text(
                            text = selectedTitle.ifBlank { "Initiate" },
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.goldBright,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Text(
            text = "NAVIGATION",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
        )

        SideQuestDestination.entries.forEach { dest ->
            val selected = currentDestination == dest
            NavigationDrawerItem(
                label = {
                    Text(
                        text = dest.label,
                        style = MaterialTheme.typography.titleSmall
                    )
                },
                icon = {
                    Icon(
                        imageVector = dest.icon,
                        contentDescription = dest.label,
                        modifier = Modifier.size(20.dp)
                    )
                },
                selected = selected,
                onClick = { onSelect(dest) },
                colors = NavigationDrawerItemDefaults.colors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurface
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("nav_${dest.name.lowercase()}")
            )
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
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, ext.danger.copy(alpha = 0.6f))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = ext.danger, modifier = Modifier.size(44.dp))
                Text("Account Deletion Pending", style = MaterialTheme.typography.headlineMedium, color = ext.danger)
                Text(
                    "Access is restricted during the 3-day recovery window (~${remainingHours}h remaining). You may cancel now to restore your quests and progression.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(onClick = onCancelDeletion, modifier = Modifier.fillMaxWidth()) {
                    Text("Cancel Deletion & Restore Account")
                }
                OutlinedButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth()) {
                    Text("Sign Out")
                }
            }
        }
    }
}
