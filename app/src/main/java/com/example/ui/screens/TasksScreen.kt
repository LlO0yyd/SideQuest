package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.engine.DateHelper
import com.example.data.model.Category
import com.example.data.model.OccurrenceStatus
import com.example.data.model.QuestPriority
import com.example.data.model.RecurrenceType
import com.example.data.model.TaskDefinition
import com.example.data.model.TaskOccurrence
import com.example.ui.components.CategoryBadge
import com.example.ui.components.ConfirmQuestActionDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HoldToDeleteButton
import com.example.ui.components.PriorityBadge
import com.example.ui.components.SideQuestAlertDialog
import com.example.ui.components.SideQuestDatePickerDialog
import com.example.ui.components.SideQuestDatePickerField
import com.example.ui.components.SideQuestFieldError
import com.example.ui.components.SideQuestFormValidation
import com.example.ui.components.SideQuestGlassCard
import com.example.ui.components.SideQuestSegmentedControl
import com.example.ui.components.SideQuestTimePickerField
import com.example.ui.components.SideQuestTopBar
import com.example.ui.components.SubmittingButtonContent
import com.example.ui.components.sideQuestChipShape
import com.example.ui.components.sideQuestFilterChipBorder
import com.example.ui.components.sideQuestFilterChipColors
import com.example.ui.components.sideQuestPressScale
import com.example.ui.components.sideQuestTextFieldColors
import com.example.ui.theme.LocalAnimationsEnabled
import com.example.ui.theme.LocalSideQuestColors
import com.example.ui.theme.SideQuestRadius
import com.example.ui.theme.SideQuestSpacing

private enum class TaskSortMode(val label: String) {
    PRIORITY("Priority"),
    CATEGORY("Category")
}

private enum class TaskDateFilter(val label: String) {
    ALL("All"),
    TODAY("Today"),
    HISTORY("History")
}

@Composable
fun TasksScreen(
    categories: List<Category>,
    tasks: List<TaskDefinition>,
    occurrences: List<TaskOccurrence>,
    todayKey: String,
    globalLevel: Long,
    showSidebarButton: Boolean,
    onOpenSidebar: () -> Unit,
    onCreateTask: (
        title: String,
        description: String,
        notes: String,
        categoryId: String,
        priority: QuestPriority,
        assignedDate: String,
        deadlineTime: String,
        recurring: Boolean,
        recurrenceType: RecurrenceType,
        recurrenceDays: List<Long>,
        recurrenceIntervalDays: Long,
        recurrenceCustomDates: List<String>,
        recurrenceEndDate: String
    ) -> Unit,
    onUpdateOccurrence: (TaskOccurrence, String, String, String, QuestPriority) -> Unit,
    onCompleteOccurrence: (TaskOccurrence) -> Unit,
    onRescheduleOccurrence: (String, String) -> Unit,
    onDeleteOccurrenceOnly: (TaskOccurrence) -> Unit,
    onDeleteRecurringSeries: (String) -> Unit,
    onUpdateRecurringSchedule: (String, Boolean, String, RecurrenceType, List<Long>, Long, String) -> Unit,
    isBusy: Boolean = false
) {
    val ext = LocalSideQuestColors.current
    val animationsOn = LocalAnimationsEnabled.current
    val activeCategories = remember(categories) { categories.filter { !it.archived } }
    val categoryMap = remember(categories) { categories.associateBy { it.id } }
    val taskMap = remember(tasks) { tasks.associateBy { it.id } }

    var selectedCategoryId by remember { mutableStateOf<String?>(null) }
    var selectedPriority by remember { mutableStateOf<QuestPriority?>(null) }
    var selectedStatus by remember { mutableStateOf<OccurrenceStatus?>(null) }
    var dateFilter by remember { mutableStateOf(TaskDateFilter.ALL) }
    var sortMode by remember { mutableStateOf(TaskSortMode.PRIORITY) }
    var filtersExpanded by remember { mutableStateOf(false) }

    val activeFilterCount = (if (selectedCategoryId != null) 1 else 0) +
        (if (selectedPriority != null) 1 else 0) +
        (if (selectedStatus != null) 1 else 0) +
        (if (sortMode != TaskSortMode.PRIORITY) 1 else 0)

    var showCreateDialog by remember { mutableStateOf(false) }
    var detailOcc by remember { mutableStateOf<TaskOccurrence?>(null) }
    var editOcc by remember { mutableStateOf<TaskOccurrence?>(null) }
    var deleteOcc by remember { mutableStateOf<TaskOccurrence?>(null) }
    var completeOcc by remember { mutableStateOf<TaskOccurrence?>(null) }
    var scheduleTask by remember { mutableStateOf<TaskDefinition?>(null) }

    val filtered = remember(occurrences, selectedCategoryId, selectedPriority, selectedStatus, dateFilter, sortMode, todayKey, categoryMap) {
        occurrences
            .filter { OccurrenceStatus.fromRaw(it.status) != OccurrenceStatus.DELETED }
            .filter { selectedCategoryId == null || it.categoryId == selectedCategoryId }
            .filter { selectedPriority == null || QuestPriority.fromRaw(it.priority) == selectedPriority }
            .filter { selectedStatus == null || OccurrenceStatus.fromRaw(it.status) == selectedStatus }
            .filter {
                when (dateFilter) {
                    TaskDateFilter.ALL -> true
                    TaskDateFilter.TODAY -> it.scheduledDate == todayKey
                    TaskDateFilter.HISTORY -> it.scheduledDate < todayKey ||
                        OccurrenceStatus.fromRaw(it.status) != OccurrenceStatus.PENDING
                }
            }
            .let { list ->
                when (sortMode) {
                    TaskSortMode.PRIORITY -> list.sortedWith(
                        compareByDescending<TaskOccurrence> { it.scheduledDate == todayKey }
                            .thenBy { OccurrenceStatus.fromRaw(it.status).ordinal }
                            .thenByDescending { QuestPriority.fromRaw(it.priority).sortRank }
                    )
                    TaskSortMode.CATEGORY -> list.sortedBy { (categoryMap[it.categoryId]?.name ?: "zzz").lowercase() }
                }
            }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            SideQuestTopBar(
                title = "Tasks",
                subtitle = "${filtered.size} quest record${if (filtered.size == 1) "" else "s"}",
                showSidebarButton = showSidebarButton,
                onOpenSidebar = onOpenSidebar,
                globalLevel = globalLevel
            )
        },
        floatingActionButton = {
            val fabInteraction = remember { MutableInteractionSource() }
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                interactionSource = fabInteraction,
                shape = RoundedCornerShape(SideQuestRadius.control),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .sideQuestPressScale(fabInteraction)
                    .testTag("create_task_fab")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Create quest")
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 800.dp)
            ) {
                // Compact Filter Bar: Date segmented pills + collapsible Filter drawer
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SideQuestSegmentedControl(
                            items = TaskDateFilter.entries,
                            selectedItem = dateFilter,
                            labelProvider = { it.label },
                            onItemSelected = { dateFilter = it },
                            modifier = Modifier.weight(1f)
                        )
                        val filterInteraction = remember { MutableInteractionSource() }
                        val filterActive = filtersExpanded || activeFilterCount > 0
                        Surface(
                            onClick = { filtersExpanded = !filtersExpanded },
                            interactionSource = filterInteraction,
                            shape = RoundedCornerShape(SideQuestRadius.control),
                            color = if (filterActive) ext.functionalBlueContainer else ext.glassSurface,
                            border = BorderStroke(
                                1.dp,
                                if (filterActive) ext.functionalBlueBright.copy(alpha = 0.65f) else ext.glassBorderTop
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .sideQuestPressScale(filterInteraction)
                                .semantics {
                                    role = Role.Button
                                    stateDescription = if (filtersExpanded) "Expanded" else "Collapsed"
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.Tune,
                                    contentDescription = "Toggle filters",
                                    tint = if (filterActive) ext.onFunctionalBlueContainer
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (activeFilterCount > 0) "Filters ($activeFilterCount)" else "Filters",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (filterActive) ext.onFunctionalBlueContainer
                                    else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = filtersExpanded,
                        enter = if (animationsOn) expandVertically() + fadeIn() else EnterTransition.None,
                        exit = if (animationsOn) shrinkVertically() + fadeOut() else ExitTransition.None
                    ) {
                        SideQuestGlassCard(
                            shape = RoundedCornerShape(SideQuestRadius.card),
                            elevated = true,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Sort & Filters", style = MaterialTheme.typography.labelLarge)
                                    if (activeFilterCount > 0) {
                                        TextButton(
                                            onClick = {
                                                selectedCategoryId = null
                                                selectedPriority = null
                                                selectedStatus = null
                                                sortMode = TaskSortMode.PRIORITY
                                            }
                                        ) { Text("Reset") }
                                    }
                                }
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    TaskSortMode.entries.forEach { sm ->
                                        val selected = sortMode == sm
                                        FilterChip(
                                            selected = selected,
                                            onClick = { sortMode = sm },
                                            shape = sideQuestChipShape(),
                                            colors = sideQuestFilterChipColors(),
                                            border = sideQuestFilterChipBorder(enabled = true, selected = selected),
                                            label = { Text("Sort: ${sm.label}") }
                                        )
                                    }
                                    listOf(OccurrenceStatus.PENDING, OccurrenceStatus.COMPLETED, OccurrenceStatus.MISSED).forEach { st ->
                                        val selected = selectedStatus == st
                                        FilterChip(
                                            selected = selected,
                                            onClick = { selectedStatus = if (selected) null else st },
                                            shape = sideQuestChipShape(),
                                            colors = sideQuestFilterChipColors(),
                                            border = sideQuestFilterChipBorder(enabled = true, selected = selected),
                                            label = { Text(st.name.lowercase().replaceFirstChar { it.uppercase() }) }
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    QuestPriority.entries.forEach { p ->
                                        val selected = selectedPriority == p
                                        FilterChip(
                                            selected = selected,
                                            onClick = { selectedPriority = if (selected) null else p },
                                            shape = sideQuestChipShape(),
                                            colors = sideQuestFilterChipColors(),
                                            border = sideQuestFilterChipBorder(enabled = true, selected = selected),
                                            label = { Text(p.displayName) }
                                        )
                                    }
                                }
                                if (categories.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        val allSelected = selectedCategoryId == null
                                        FilterChip(
                                            selected = allSelected,
                                            onClick = { selectedCategoryId = null },
                                            shape = sideQuestChipShape(),
                                            colors = sideQuestFilterChipColors(),
                                            border = sideQuestFilterChipBorder(enabled = true, selected = allSelected),
                                            label = { Text("All Categories") }
                                        )
                                        categories.forEach { cat ->
                                            val selected = selectedCategoryId == cat.id
                                            FilterChip(
                                                selected = selected,
                                                onClick = { selectedCategoryId = if (selected) null else cat.id },
                                                shape = sideQuestChipShape(),
                                                colors = sideQuestFilterChipColors(),
                                                border = sideQuestFilterChipBorder(enabled = true, selected = selected),
                                                label = { Text(cat.name) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (filtered.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Outlined.Assignment,
                                title = "No Matching Quests",
                                subtitle = "Adjust your filters or forge a new one-time or recurring quest.",
                                actionLabel = "Create Quest",
                                onAction = { showCreateDialog = true }
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { occ ->
                            val cat = categoryMap[occ.categoryId]
                            val parentTask = taskMap[occ.taskId]
                            TaskOccurrenceCard(
                                occurrence = occ,
                                categoryName = cat?.name ?: "General",
                                categoryColorHex = cat?.colorHex ?: "#C9A45C",
                                categoryIconKey = cat?.iconKey ?: "star",
                                paused = parentTask?.recurrencePaused == true,
                                onView = { detailOcc = occ },
                                onEdit = { editOcc = occ },
                                onComplete = { completeOcc = occ },
                                onSchedule = if (occ.recurring && parentTask != null) {
                                    { scheduleTask = parentTask }
                                } else null,
                                onDelete = { deleteOcc = occ }
                            )
                        }
                    }
                    item { Spacer(Modifier.height(72.dp)) }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateTaskDialog(
            categories = activeCategories.ifEmpty { categories },
            todayKey = todayKey,
            isBusy = isBusy,
            onDismiss = { showCreateDialog = false },
            onCreate = { title, desc, notes, catId, prio, date, deadline, rec, recType, recDays, interval, customDates, endDate ->
                showCreateDialog = false
                onCreateTask(title, desc, notes, catId, prio, date, deadline, rec, recType, recDays, interval, customDates, endDate)
            }
        )
    }

    detailOcc?.let { occ ->
        TaskDetailsDialog(
            occurrence = occ,
            category = categoryMap[occ.categoryId],
            parentTask = taskMap[occ.taskId],
            onDismiss = { detailOcc = null }
        )
    }

    editOcc?.let { occ ->
        EditOccurrenceDialog(
            occurrence = occ,
            todayKey = todayKey,
            onSave = { title, desc, notes, prio ->
                editOcc = null
                onUpdateOccurrence(occ, title, desc, notes, prio)
            },
            onReschedule = { newDate ->
                editOcc = null
                onRescheduleOccurrence(occ.id, newDate)
            },
            onDismiss = { editOcc = null }
        )
    }

    completeOcc?.let { occ ->
        val prio = QuestPriority.fromRaw(occ.priority)
        ConfirmQuestActionDialog(
            title = "Confirm Completion",
            message = "Complete \"${occ.title}\" and award +${prio.xpReward} XP?",
            confirmLabel = "Claim +${prio.xpReward} XP",
            confirmContainerColor = ext.gold,
            confirmContentColor = ext.onGold,
            onConfirm = {
                completeOcc = null
                onCompleteOccurrence(occ)
            },
            onDismiss = { completeOcc = null }
        )
    }

    deleteOcc?.let { occ ->
        SideQuestAlertDialog(
            onDismissRequest = { deleteOcc = null },
            title = { Text("Delete Quest", style = MaterialTheme.typography.headlineMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = if (occ.recurring)
                            "\"${occ.title}\" is a recurring quest. Hold to delete just this occurrence or the entire recurring series."
                        else
                            "Deleting \"${occ.title}\" removes it from active quests. Hold for 2 seconds to confirm.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    HoldToDeleteButton(
                        label = if (occ.recurring) "Delete This Occurrence" else "Delete Quest",
                        onConfirmed = {
                            deleteOcc = null
                            onDeleteOccurrenceOnly(occ)
                        }
                    )
                    if (occ.recurring) {
                        HoldToDeleteButton(
                            label = "Delete Entire Series",
                            onConfirmed = {
                                deleteOcc = null
                                onDeleteRecurringSeries(occ.taskId)
                            },
                            testTag = "hold_to_delete_series_button"
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { deleteOcc = null }) { Text("Cancel") }
            }
        )
    }

    scheduleTask?.let { task ->
        RecurringScheduleDialog(
            task = task,
            todayKey = todayKey,
            onSave = { paused, restartDate, recType, days, interval, endDate ->
                scheduleTask = null
                onUpdateRecurringSchedule(task.id, paused, restartDate, recType, days, interval, endDate)
            },
            onDismiss = { scheduleTask = null }
        )
    }
}

@Composable
private fun TaskOccurrenceCard(
    occurrence: TaskOccurrence,
    categoryName: String,
    categoryColorHex: String,
    categoryIconKey: String,
    paused: Boolean,
    onView: () -> Unit,
    onEdit: () -> Unit,
    onComplete: () -> Unit,
    onSchedule: (() -> Unit)?,
    onDelete: () -> Unit
) {
    val ext = LocalSideQuestColors.current
    val prio = QuestPriority.fromRaw(occurrence.priority)
    val status = OccurrenceStatus.fromRaw(occurrence.status)
    val prioColor = ext.priorityColor(prio)
    val (statusContainerColor, statusContentColor) = when (status) {
        OccurrenceStatus.PENDING -> ext.functionalBlueContainer to ext.onFunctionalBlueContainer
        OccurrenceStatus.COMPLETED -> ext.successContainer to ext.success
        OccurrenceStatus.MISSED -> ext.dangerContainer to ext.danger
        OccurrenceStatus.DELETED -> MaterialTheme.colorScheme.surfaceContainerHighest to MaterialTheme.colorScheme.onSurfaceVariant
    }

    val cardInteraction = remember { MutableInteractionSource() }
    Surface(
        onClick = onView,
        interactionSource = cardInteraction,
        shape = RoundedCornerShape(SideQuestRadius.card),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .sideQuestPressScale(cardInteraction)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .fillMaxHeight()
                    .background(prioColor)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = occurrence.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = DateHelper.formatShortDate(occurrence.scheduledDate) +
                                if (occurrence.recurring) " · Recurring${if (paused) " (Paused)" else ""}" else " · One-time",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(SideQuestRadius.badge),
                        color = statusContainerColor
                    ) {
                        Text(
                            text = status.name,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = statusContentColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PriorityBadge(prio)
                    CategoryBadge(categoryName, categoryColorHex, categoryIconKey)
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row {
                        IconButton(onClick = onView) {
                            Icon(Icons.Outlined.Visibility, contentDescription = "View details", modifier = Modifier.size(19.dp))
                        }
                        if (status == OccurrenceStatus.PENDING || status == OccurrenceStatus.COMPLETED) {
                            IconButton(onClick = onEdit) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Edit quest", modifier = Modifier.size(19.dp))
                            }
                        }
                        if (onSchedule != null) {
                            IconButton(onClick = onSchedule) {
                                Icon(
                                    if (paused) Icons.Outlined.PlayCircle else Icons.Outlined.PauseCircle,
                                    contentDescription = "Recurring schedule",
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (status == OccurrenceStatus.PENDING) {
                            TextButton(onClick = onComplete) {
                                Icon(Icons.Outlined.CheckCircle, null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("Complete")
                            }
                        }
                        TextButton(onClick = onDelete) {
                            Text("Delete", color = ext.danger)
                        }
                    }
                }
            }
        }
    }
}

private fun recurrenceHelperText(type: RecurrenceType): String = when (type) {
    RecurrenceType.NONE -> "Runs once on the assigned date."
    RecurrenceType.DAILY -> "Creates a new occurrence every day."
    RecurrenceType.WEEKDAYS -> "Repeats on your selected days of the week."
    RecurrenceType.WEEKLY -> "Repeats once a week on the same weekday."
    RecurrenceType.CUSTOM_INTERVAL -> "Repeats every N days starting from the assigned date."
    RecurrenceType.CUSTOM_DATES -> "Pick up to 31 specific dates from the calendar."
}

@Composable
private fun CreateTaskDialog(
    categories: List<Category>,
    todayKey: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onCreate: (
        title: String,
        description: String,
        notes: String,
        categoryId: String,
        priority: QuestPriority,
        assignedDate: String,
        deadlineTime: String,
        recurring: Boolean,
        recurrenceType: RecurrenceType,
        recurrenceDays: List<Long>,
        recurrenceIntervalDays: Long,
        recurrenceCustomDates: List<String>,
        recurrenceEndDate: String
    ) -> Unit
) {
    val ext = LocalSideQuestColors.current
    val focusManager = LocalFocusManager.current
    val titleFocusRequester = remember { FocusRequester() }
    val intervalFocusRequester = remember { FocusRequester() }

    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var categoryId by remember { mutableStateOf(categories.firstOrNull()?.id ?: "") }
    var priority by remember { mutableStateOf(QuestPriority.MEDIUM) }
    var assignedDate by remember { mutableStateOf(todayKey) }
    var deadlineTime by remember { mutableStateOf("") }
    var recurring by remember { mutableStateOf(false) }
    var recType by remember { mutableStateOf(RecurrenceType.DAILY) }
    var recDays by remember { mutableStateOf(setOf(1L, 3L, 5L)) }
    var intervalText by remember { mutableStateOf("2") }
    var customDates by remember { mutableStateOf<List<String>>(emptyList()) }
    var showAddCustomDatePicker by remember { mutableStateOf(false) }
    var endDate by remember { mutableStateOf("") }
    var showValidation by remember { mutableStateOf(false) }
    var submitted by remember { mutableStateOf(false) }

    val titleError = when {
        !showValidation -> null
        title.trim().isEmpty() -> "Enter a quest title (1–120 characters)."
        else -> null
    }
    val categoryError = if (showValidation && categoryId.isBlank()) {
        "Select a category for this quest."
    } else null
    val assignedDateError = if (showValidation && !SideQuestFormValidation.isValidIsoDate(assignedDate)) {
        "Choose a valid assigned date."
    } else null
    val parsedInterval = intervalText.toLongOrNull()
    val intervalError = if (showValidation && recurring && recType == RecurrenceType.CUSTOM_INTERVAL) {
        if (parsedInterval == null || parsedInterval !in 1L..365L) {
            "Enter a number of days between 1 and 365."
        } else null
    } else null
    val customDatesError = if (showValidation && recurring && recType == RecurrenceType.CUSTOM_DATES && customDates.isEmpty()) {
        "Add at least one date for this custom schedule."
    } else null
    val endDateError = if (recurring && endDate.isNotBlank()) {
        when {
            !SideQuestFormValidation.isValidIsoDate(endDate) -> "Choose a valid end date."
            SideQuestFormValidation.isValidIsoDate(assignedDate) && endDate < assignedDate ->
                "End date must be on or after the assigned date."
            else -> null
        }
    } else null

    val hasBlockingErrors = title.trim().isEmpty() ||
        categoryId.isBlank() ||
        !SideQuestFormValidation.isValidIsoDate(assignedDate) ||
        (recurring && recType == RecurrenceType.CUSTOM_INTERVAL && (parsedInterval == null || parsedInterval !in 1L..365L)) ||
        (recurring && recType == RecurrenceType.CUSTOM_DATES && customDates.isEmpty()) ||
        (recurring && endDate.isNotBlank() && (!SideQuestFormValidation.isValidIsoDate(endDate) || endDate < assignedDate))

    SideQuestAlertDialog(
        onDismissRequest = { if (!submitted && !isBusy) onDismiss() },
        title = { Text("Forge New Quest", style = MaterialTheme.typography.headlineMedium) },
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
                    value = title,
                    onValueChange = { title = it.take(120) },
                    label = { Text("Quest Title *") },
                    placeholder = { Text("e.g., Complete 30-minute run") },
                    isError = titleError != null,
                    supportingText = {
                        if (titleError != null) {
                            SideQuestFieldError(titleError)
                        } else {
                            Text("${title.length}/120 characters", style = MaterialTheme.typography.bodySmall)
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                    ),
                    colors = sideQuestTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(titleFocusRequester)
                        .semantics { if (titleError != null) error(titleError) }
                        .testTag("task_title_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(500) },
                    label = { Text("Description (Optional)") },
                    placeholder = { Text("Describe the objective or success criteria") },
                    supportingText = { Text("${description.length}/500 characters", style = MaterialTheme.typography.bodySmall) },
                    maxLines = 3,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                    ),
                    colors = sideQuestTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(500) },
                    label = { Text("Notes (Optional)") },
                    placeholder = { Text("Reminders, links, or extra context") },
                    supportingText = { Text("${notes.length}/500 characters", style = MaterialTheme.typography.bodySmall) },
                    maxLines = 2,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { focusManager.clearFocus() }
                    ),
                    colors = sideQuestTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Category *", style = MaterialTheme.typography.labelLarge)
                if (categories.isEmpty()) {
                    SideQuestFieldError("No categories available. Create one on the Categories page first.")
                } else {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        categories.forEach { cat ->
                            val selected = categoryId == cat.id
                            FilterChip(
                                selected = selected,
                                onClick = { categoryId = cat.id },
                                shape = sideQuestChipShape(),
                                colors = sideQuestFilterChipColors(),
                                border = sideQuestFilterChipBorder(enabled = true, selected = selected),
                                label = { Text(cat.name) }
                            )
                        }
                    }
                    if (categoryError != null) SideQuestFieldError(categoryError)
                }

                Text("Priority * (Fixed XP)", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QuestPriority.entries.forEach { p ->
                        val selected = priority == p
                        FilterChip(
                            selected = selected,
                            onClick = { priority = p },
                            shape = sideQuestChipShape(),
                            colors = sideQuestFilterChipColors(),
                            border = sideQuestFilterChipBorder(enabled = true, selected = selected),
                            label = { Text("${p.displayName} (+${p.xpReward})") }
                        )
                    }
                }
                Text(
                    text = "Completing awards +${priority.xpReward} XP. Missing at midnight applies ${priority.xpPenalty} XP.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                SideQuestDatePickerField(
                    value = assignedDate,
                    label = "Assigned Date",
                    placeholder = "Select start date",
                    supportingText = "First date this quest appears on your log.",
                    errorMessage = assignedDateError,
                    required = true,
                    fallbackDateKey = todayKey,
                    testTag = "task_assigned_date_field",
                    onDateSelected = { assignedDate = it }
                )

                SideQuestTimePickerField(
                    value = deadlineTime,
                    label = "Deadline Time (Optional)",
                    placeholder = "No deadline set",
                    supportingText = "Optional target completion time.",
                    allowClear = true,
                    onTimeSelected = { deadlineTime = it }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.EventRepeat, contentDescription = null, modifier = Modifier.size(18.dp))
                        Column {
                            Text("Recurring Quest", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Automatically schedule future occurrences.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(checked = recurring, onCheckedChange = { recurring = it })
                }

                if (recurring) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            RecurrenceType.DAILY,
                            RecurrenceType.WEEKDAYS,
                            RecurrenceType.WEEKLY,
                            RecurrenceType.CUSTOM_INTERVAL,
                            RecurrenceType.CUSTOM_DATES
                        ).forEach { rt ->
                            val selected = recType == rt
                            FilterChip(
                                selected = selected,
                                onClick = { recType = rt },
                                shape = sideQuestChipShape(),
                                colors = sideQuestFilterChipColors(),
                                border = sideQuestFilterChipBorder(enabled = true, selected = selected),
                                label = { Text(rt.displayName) }
                            )
                        }
                    }
                    Text(
                        text = recurrenceHelperText(recType),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (recType == RecurrenceType.WEEKDAYS) {
                        val dayLabels = listOf(
                            Triple(1L, "M", "Monday"),
                            Triple(2L, "T", "Tuesday"),
                            Triple(3L, "W", "Wednesday"),
                            Triple(4L, "T", "Thursday"),
                            Triple(5L, "F", "Friday"),
                            Triple(6L, "S", "Saturday"),
                            Triple(7L, "S", "Sunday")
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            dayLabels.forEach { (d, lbl, fullName) ->
                                val selected = d in recDays
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        recDays = if (d in recDays && recDays.size > 1) recDays - d else recDays + d
                                    },
                                    shape = sideQuestChipShape(),
                                    colors = sideQuestFilterChipColors(),
                                    border = sideQuestFilterChipBorder(enabled = true, selected = selected),
                                    label = { Text(lbl) },
                                    modifier = Modifier.semantics {
                                        contentDescription = "$fullName, ${if (selected) "selected" else "not selected"}"
                                    }
                                )
                            }
                        }
                    }
                    if (recType == RecurrenceType.CUSTOM_INTERVAL) {
                        OutlinedTextField(
                            value = intervalText,
                            onValueChange = { intervalText = it.filter(Char::isDigit).take(3) },
                            label = { Text("Repeat every N days *") },
                            placeholder = { Text("e.g., 2") },
                            isError = intervalError != null,
                            supportingText = {
                                if (intervalError != null) {
                                    SideQuestFieldError(intervalError)
                                } else {
                                    Text("Enter a number from 1 to 365.", style = MaterialTheme.typography.bodySmall)
                                }
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                            colors = sideQuestTextFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(intervalFocusRequester)
                                .semantics { if (intervalError != null) error(intervalError) }
                        )
                    }
                    if (recType == RecurrenceType.CUSTOM_DATES) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = { showAddCustomDatePicker = true },
                                enabled = customDates.size < 31,
                                shape = RoundedCornerShape(SideQuestRadius.control),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Add Date (${customDates.size}/31)")
                            }
                            if (customDates.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    customDates.sorted().forEach { dateKey ->
                                        InputChip(
                                            selected = true,
                                            onClick = { customDates = customDates - dateKey },
                                            shape = sideQuestChipShape(),
                                            colors = InputChipDefaults.inputChipColors(
                                                selectedContainerColor = ext.functionalBlueContainer,
                                                selectedLabelColor = ext.onFunctionalBlueContainer,
                                                selectedTrailingIconColor = ext.onFunctionalBlueContainer
                                            ),
                                            border = sideQuestFilterChipBorder(enabled = true, selected = true),
                                            label = { Text(DateHelper.formatShortDate(dateKey)) },
                                            trailingIcon = {
                                                Icon(
                                                    imageVector = Icons.Outlined.Close,
                                                    contentDescription = "Remove ${DateHelper.formatShortDate(dateKey)}",
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        )
                                    }
                                }
                            }
                            if (customDatesError != null) SideQuestFieldError(customDatesError)
                        }
                    }

                    SideQuestDatePickerField(
                        value = endDate,
                        label = "End Date (Optional)",
                        placeholder = "Repeats indefinitely",
                        supportingText = "Leave blank to keep repeating until paused or deleted.",
                        errorMessage = endDateError,
                        allowClear = true,
                        fallbackDateKey = assignedDate.ifBlank { todayKey },
                        onDateSelected = { endDate = it }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    showValidation = true
                    if (hasBlockingErrors) {
                        when {
                            title.trim().isEmpty() -> titleFocusRequester.requestFocus()
                            recurring && recType == RecurrenceType.CUSTOM_INTERVAL && (parsedInterval == null || parsedInterval !in 1L..365L) ->
                                intervalFocusRequester.requestFocus()
                        }
                        return@Button
                    }
                    if (submitted || isBusy) return@Button
                    submitted = true
                    onCreate(
                        title, description, notes, categoryId, priority, assignedDate, deadlineTime,
                        recurring, if (recurring) recType else RecurrenceType.NONE,
                        recDays.sorted(), parsedInterval ?: 1L, customDates.sorted(), endDate
                    )
                },
                enabled = !submitted && !isBusy,
                shape = RoundedCornerShape(SideQuestRadius.control),
                modifier = Modifier.testTag("save_task_button")
            ) {
                SubmittingButtonContent(
                    isSubmitting = submitted || isBusy,
                    label = "Create Quest",
                    loadingLabel = "Creating…"
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !submitted && !isBusy) { Text("Cancel") }
        }
    )

    if (showAddCustomDatePicker) {
        SideQuestDatePickerDialog(
            initialDateKey = assignedDate.ifBlank { todayKey },
            confirmLabel = "Add Date",
            onDateSelected = { picked ->
                if (picked !in customDates && customDates.size < 31) {
                    customDates = (customDates + picked).sorted()
                }
            },
            onDismiss = { showAddCustomDatePicker = false }
        )
    }
}

@Composable
private fun EditOccurrenceDialog(
    occurrence: TaskOccurrence,
    todayKey: String,
    onSave: (String, String, String, QuestPriority) -> Unit,
    onReschedule: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val isCompleted = OccurrenceStatus.fromRaw(occurrence.status) == OccurrenceStatus.COMPLETED
    val focusManager = LocalFocusManager.current
    val titleFocusRequester = remember { FocusRequester() }

    var title by remember { mutableStateOf(occurrence.title) }
    var description by remember { mutableStateOf(occurrence.description) }
    var notes by remember { mutableStateOf(occurrence.notes) }
    var priority by remember { mutableStateOf(QuestPriority.fromRaw(occurrence.priority)) }
    var rescheduleDate by remember { mutableStateOf(DateHelper.addDays(todayKey, 1)) }
    var showValidation by remember { mutableStateOf(false) }
    var submitted by remember { mutableStateOf(false) }

    val titleError = if (showValidation && !isCompleted && title.trim().isEmpty()) {
        "Quest title cannot be empty."
    } else null
    val rescheduleValid = SideQuestFormValidation.isValidIsoDate(rescheduleDate)

    SideQuestAlertDialog(
        onDismissRequest = { if (!submitted) onDismiss() },
        title = {
            Text(
                if (isCompleted) "Adjust Priority & XP" else "Edit Quest",
                style = MaterialTheme.typography.headlineMedium
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(SideQuestSpacing.md)
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(SideQuestSpacing.sm)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = if (isCompleted) LocalSideQuestColors.current.goldBright else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp).padding(top = 1.dp)
                    )
                    Text(
                        text = if (isCompleted) {
                            "Title, description, notes, category, and date are locked after completion. " +
                                "Changing priority reverses the original XP reward and applies the updated reward automatically."
                        } else {
                            "Category, assigned date, and deadline are locked after creation."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isCompleted) LocalSideQuestColors.current.goldBright else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(120) },
                    label = { Text(if (isCompleted) "Title (Locked)" else "Title *") },
                    isError = titleError != null,
                    supportingText = {
                        if (titleError != null) {
                            SideQuestFieldError(titleError)
                        } else if (!isCompleted) {
                            Text("${title.length}/120 characters", style = MaterialTheme.typography.bodySmall)
                        }
                    },
                    enabled = !isCompleted,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                    colors = sideQuestTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(titleFocusRequester)
                        .semantics { if (titleError != null) error(titleError) }
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(500) },
                    label = { Text(if (isCompleted) "Description (Locked)" else "Description (Optional)") },
                    supportingText = if (!isCompleted) {
                        { Text("${description.length}/500 characters", style = MaterialTheme.typography.bodySmall) }
                    } else null,
                    enabled = !isCompleted,
                    maxLines = 3,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                    colors = sideQuestTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(500) },
                    label = { Text(if (isCompleted) "Notes (Locked)" else "Notes (Optional)") },
                    supportingText = if (!isCompleted) {
                        { Text("${notes.length}/500 characters", style = MaterialTheme.typography.bodySmall) }
                    } else null,
                    enabled = !isCompleted,
                    maxLines = 2,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    colors = sideQuestTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Priority * (Fixed XP)", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QuestPriority.entries.forEach { p ->
                        val selected = priority == p
                        FilterChip(
                            selected = selected,
                            onClick = { priority = p },
                            shape = sideQuestChipShape(),
                            colors = sideQuestFilterChipColors(),
                            border = sideQuestFilterChipBorder(enabled = true, selected = selected),
                            label = { Text("${p.displayName} (+${p.xpReward})") }
                        )
                    }
                }
                if (!isCompleted && occurrence.recurring) {
                    Spacer(Modifier.height(4.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    Text("Reschedule This Occurrence Only", style = MaterialTheme.typography.labelLarge)
                    SideQuestDatePickerField(
                        value = rescheduleDate,
                        label = "New Date",
                        placeholder = "Select new date",
                        supportingText = "Moves only this occurrence; the series continues normally.",
                        errorMessage = if (!rescheduleValid) "Choose a valid target date." else null,
                        fallbackDateKey = todayKey,
                        onDateSelected = { rescheduleDate = it }
                    )
                    OutlinedButton(
                        onClick = {
                            if (submitted || !rescheduleValid) return@OutlinedButton
                            submitted = true
                            onReschedule(rescheduleDate)
                        },
                        enabled = rescheduleValid && !submitted,
                        shape = RoundedCornerShape(SideQuestRadius.control),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Move Only This Occurrence")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    showValidation = true
                    if (!isCompleted && title.trim().isEmpty()) {
                        titleFocusRequester.requestFocus()
                        return@Button
                    }
                    if (submitted) return@Button
                    submitted = true
                    onSave(title, description, notes, priority)
                },
                enabled = !submitted,
                shape = RoundedCornerShape(SideQuestRadius.control)
            ) {
                SubmittingButtonContent(
                    isSubmitting = submitted,
                    label = "Save Changes",
                    loadingLabel = "Saving…"
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !submitted) { Text("Cancel") }
        }
    )
}

@Composable
private fun TaskDetailsDialog(
    occurrence: TaskOccurrence,
    category: Category?,
    parentTask: TaskDefinition?,
    onDismiss: () -> Unit
) {
    val prio = QuestPriority.fromRaw(occurrence.priority)
    SideQuestAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(occurrence.title, style = MaterialTheme.typography.headlineMedium) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PriorityBadge(prio)
                CategoryBadge(category?.name ?: "General", category?.colorHex ?: "#C9A45C", category?.iconKey ?: "star")
                DetailLine("Status", occurrence.status)
                DetailLine("Scheduled Date", DateHelper.formatShortDate(occurrence.scheduledDate))
                if (occurrence.originalDate != occurrence.scheduledDate) {
                    DetailLine("Original Date", DateHelper.formatShortDate(occurrence.originalDate))
                }
                if (occurrence.deadlineTime.isNotBlank()) {
                    val formattedDeadline = SideQuestFormValidation.parseTime24(occurrence.deadlineTime)
                        ?.let { (h, m) -> DateHelper.formatTime(h, m) } ?: occurrence.deadlineTime
                    DetailLine("Deadline", formattedDeadline)
                }
                DetailLine("XP Value", "+${prio.xpReward} / ${prio.xpPenalty}")
                DetailLine("Awarded XP", if (occurrence.awardedXp >= 0) "+${occurrence.awardedXp}" else "${occurrence.awardedXp}")
                DetailLine(
                    "Recurrence",
                    if (occurrence.recurring) RecurrenceType.fromRaw(parentTask?.recurrenceType).displayName else "One-time"
                )
                if (occurrence.description.isNotBlank()) DetailLine("Description", occurrence.description)
                if (occurrence.notes.isNotBlank()) DetailLine("Notes", occurrence.notes)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun DetailLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun RecurringScheduleDialog(
    task: TaskDefinition,
    todayKey: String,
    onSave: (Boolean, String, RecurrenceType, List<Long>, Long, String) -> Unit,
    onDismiss: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    val intervalFocusRequester = remember { FocusRequester() }

    var paused by remember { mutableStateOf(task.recurrencePaused) }
    var restartDate by remember { mutableStateOf(task.recurrenceRestartDate.ifBlank { todayKey }) }
    var recType by remember { mutableStateOf(RecurrenceType.fromRaw(task.recurrenceType)) }
    var intervalText by remember { mutableStateOf(task.recurrenceIntervalDays.toString()) }
    var endDate by remember { mutableStateOf(task.recurrenceEndDate) }
    var showValidation by remember { mutableStateOf(false) }
    var submitted by remember { mutableStateOf(false) }

    val parsedInterval = intervalText.toLongOrNull()
    val intervalError = if (showValidation && recType == RecurrenceType.CUSTOM_INTERVAL) {
        if (parsedInterval == null || parsedInterval !in 1L..365L) {
            "Enter a number of days between 1 and 365."
        } else null
    } else null
    val restartDateError = if (showValidation && !paused && !SideQuestFormValidation.isValidIsoDate(restartDate)) {
        "Choose a valid restart date."
    } else null
    val endDateError = if (endDate.isNotBlank()) {
        when {
            !SideQuestFormValidation.isValidIsoDate(endDate) -> "Choose a valid end date."
            !paused && SideQuestFormValidation.isValidIsoDate(restartDate) && endDate < restartDate ->
                "End date must be on or after the restart date."
            else -> null
        }
    } else null

    val hasBlockingError = (!paused && !SideQuestFormValidation.isValidIsoDate(restartDate)) ||
        (recType == RecurrenceType.CUSTOM_INTERVAL && (parsedInterval == null || parsedInterval !in 1L..365L)) ||
        (endDate.isNotBlank() && (!SideQuestFormValidation.isValidIsoDate(endDate) || (!paused && endDate < restartDate)))

    SideQuestAlertDialog(
        onDismissRequest = { if (!submitted) onDismiss() },
        title = { Text("Recurring Schedule", style = MaterialTheme.typography.headlineMedium) },
        text = {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(SideQuestSpacing.md)
            ) {
                Text(task.title, style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text("Pause Schedule", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            if (paused) "Paused schedules stop generating new future occurrences."
                            else "Active schedules generate upcoming occurrences automatically.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = paused, onCheckedChange = { paused = it })
                }
                if (!paused) {
                    SideQuestDatePickerField(
                        value = restartDate,
                        label = "Restart Date",
                        placeholder = "Select restart date",
                        supportingText = "Next date to resume generating occurrences.",
                        errorMessage = restartDateError,
                        required = true,
                        fallbackDateKey = todayKey,
                        onDateSelected = { restartDate = it }
                    )
                }
                Text("Frequency", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(RecurrenceType.DAILY, RecurrenceType.WEEKDAYS, RecurrenceType.WEEKLY, RecurrenceType.CUSTOM_INTERVAL).forEach { rt ->
                        val selected = recType == rt
                        FilterChip(
                            selected = selected,
                            onClick = { recType = rt },
                            shape = sideQuestChipShape(),
                            colors = sideQuestFilterChipColors(),
                            border = sideQuestFilterChipBorder(enabled = true, selected = selected),
                            label = { Text(rt.displayName) }
                        )
                    }
                }
                Text(
                    text = recurrenceHelperText(recType),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (recType == RecurrenceType.CUSTOM_INTERVAL) {
                    OutlinedTextField(
                        value = intervalText,
                        onValueChange = { intervalText = it.filter(Char::isDigit).take(3) },
                        label = { Text("Every N days *") },
                        placeholder = { Text("e.g., 2") },
                        isError = intervalError != null,
                        supportingText = {
                            if (intervalError != null) {
                                SideQuestFieldError(intervalError)
                            } else {
                                Text("Enter a number from 1 to 365.", style = MaterialTheme.typography.bodySmall)
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                        colors = sideQuestTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(intervalFocusRequester)
                            .semantics { if (intervalError != null) error(intervalError) }
                    )
                }
                SideQuestDatePickerField(
                    value = endDate,
                    label = "End Date (Optional)",
                    placeholder = "Repeats indefinitely",
                    supportingText = "Leave blank to keep repeating until paused or deleted.",
                    errorMessage = endDateError,
                    allowClear = true,
                    fallbackDateKey = restartDate.ifBlank { todayKey },
                    onDateSelected = { endDate = it }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    showValidation = true
                    if (hasBlockingError) {
                        if (recType == RecurrenceType.CUSTOM_INTERVAL && (parsedInterval == null || parsedInterval !in 1L..365L)) {
                            intervalFocusRequester.requestFocus()
                        }
                        return@Button
                    }
                    if (submitted) return@Button
                    submitted = true
                    onSave(paused, restartDate, recType, task.recurrenceDays, parsedInterval ?: 1L, endDate)
                },
                enabled = !submitted,
                shape = RoundedCornerShape(SideQuestRadius.control)
            ) {
                SubmittingButtonContent(
                    isSubmitting = submitted,
                    label = "Save Schedule",
                    loadingLabel = "Saving…"
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !submitted) { Text("Cancel") }
        }
    )
}

