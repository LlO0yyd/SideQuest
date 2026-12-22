package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.engine.ProgressionEngine
import com.example.data.model.Category
import com.example.ui.components.CATEGORY_COLOR_SWATCHES
import com.example.ui.components.CATEGORY_ICON_KEYS
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HoldToDeleteButton
import com.example.ui.components.SideQuestAlertDialog
import com.example.ui.components.SideQuestFieldError
import com.example.ui.components.SideQuestTopBar
import com.example.ui.components.SubmittingButtonContent
import com.example.ui.components.XpProgressBar
import com.example.ui.components.categoryIconFor
import com.example.ui.components.parseHexColor
import com.example.ui.components.sideQuestChipShape
import com.example.ui.components.sideQuestFilterChipBorder
import com.example.ui.components.sideQuestFilterChipColors
import com.example.ui.components.sideQuestPressScale
import com.example.ui.components.sideQuestTextFieldColors
import com.example.ui.theme.contrastContentColorFor
import com.example.ui.theme.LocalSideQuestColors
import com.example.ui.theme.SideQuestRadius
import com.example.ui.theme.SideQuestSpacing

@Composable
fun CategoriesScreen(
    categories: List<Category>,
    globalLevel: Long,
    showSidebarButton: Boolean,
    onOpenSidebar: () -> Unit,
    onCreateCategory: (String, String, String, String) -> Unit,
    onUpdateCategory: (String, String, String, String, String) -> Unit,
    onSetArchived: (String, Boolean) -> Unit,
    onDeleteCategory: (String) -> Unit
) {
    val ext = LocalSideQuestColors.current
    val activeCats = remember(categories) { categories.filter { !it.archived } }
    val archivedCats = remember(categories) { categories.filter { it.archived } }

    var showArchived by remember { mutableStateOf(false) }
    var showCreate by remember { mutableStateOf(false) }
    var editCat by remember { mutableStateOf<Category?>(null) }
    var deleteCat by remember { mutableStateOf<Category?>(null) }

    val displayed = if (showArchived) archivedCats else activeCats

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            SideQuestTopBar(
                title = "Categories",
                subtitle = "${activeCats.size} active · ${archivedCats.size} archived",
                showSidebarButton = showSidebarButton,
                onOpenSidebar = onOpenSidebar,
                globalLevel = globalLevel
            )
        },
        floatingActionButton = {
            val fabInteraction = remember { MutableInteractionSource() }
            FloatingActionButton(
                onClick = { showCreate = true },
                interactionSource = fabInteraction,
                shape = RoundedCornerShape(SideQuestRadius.control),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .sideQuestPressScale(fabInteraction)
                    .testTag("create_category_fab")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Create category")
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(modifier = Modifier.fillMaxSize().widthIn(max = 780.dp)) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !showArchived,
                        onClick = { showArchived = false },
                        shape = sideQuestChipShape(),
                        colors = sideQuestFilterChipColors(),
                        border = sideQuestFilterChipBorder(enabled = true, selected = !showArchived),
                        label = { Text("Active (${activeCats.size})") }
                    )
                    FilterChip(
                        selected = showArchived,
                        onClick = { showArchived = true },
                        shape = sideQuestChipShape(),
                        colors = sideQuestFilterChipColors(),
                        border = sideQuestFilterChipBorder(enabled = true, selected = showArchived),
                        label = { Text("Archived (${archivedCats.size})") }
                    )
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (displayed.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Outlined.Category,
                                title = if (showArchived) "No Archived Categories" else "No Categories Yet",
                                subtitle = if (showArchived)
                                    "Archived categories preserve their XP, level, and history and can be restored anytime."
                                else "Create categories like Fitness, Academic, Work, or Recovery.",
                                actionLabel = if (showArchived) null else "Create Category",
                                onAction = if (showArchived) null else ({ showCreate = true })
                            )
                        }
                    } else {
                        items(displayed, key = { it.id }) { cat ->
                            val prog = ProgressionEngine.xpProgressWithinLevel(cat.categoryXp)
                            val catColor = parseHexColor(cat.colorHex, MaterialTheme.colorScheme.primary)
                            Surface(
                                shape = RoundedCornerShape(SideQuestRadius.card),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(SideQuestRadius.control))
                                                .background(catColor.copy(alpha = 0.14f))
                                                .border(
                                                    1.dp,
                                                    catColor.copy(alpha = 0.45f),
                                                    RoundedCornerShape(SideQuestRadius.control)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = categoryIconFor(cat.iconKey),
                                                contentDescription = cat.name,
                                                tint = catColor,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = cat.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (cat.description.isNotBlank()) {
                                                Text(
                                                    text = cat.description,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(SideQuestRadius.badge),
                                            color = catColor.copy(alpha = 0.14f),
                                            border = BorderStroke(1.dp, catColor.copy(alpha = 0.40f))
                                        ) {
                                            Text(
                                                text = "LVL ${prog.level}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = catColor,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }

                                    XpProgressBar(
                                        fraction = prog.fraction,
                                        height = 6.dp,
                                        fillColor = MaterialTheme.colorScheme.primary,
                                        progressDescription = "${cat.name} Level ${prog.level} progress",
                                        valueDescription = "${prog.xpIntoLevel} of ${prog.xpRequiredForNext} XP toward Level ${prog.level + 1}"
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            "${prog.totalXp} Total XP",
                                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            "${prog.xpIntoLevel} / ${prog.xpRequiredForNext} to Lv ${prog.level + 1}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                            color = ext.goldBright
                                        )
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(onClick = { editCat = cat }) {
                                                Icon(Icons.Outlined.Edit, contentDescription = "Edit category", modifier = Modifier.size(19.dp))
                                            }
                                            IconButton(onClick = { onSetArchived(cat.id, !cat.archived) }) {
                                                Icon(
                                                    if (cat.archived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                                                    contentDescription = if (cat.archived) "Restore category" else "Archive category",
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            }
                                        }
                                        TextButton(onClick = { deleteCat = cat }) {
                                            Text("Delete", color = ext.danger)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item { Spacer(Modifier.height(72.dp)) }
                }
            }
        }
    }

    if (showCreate || editCat != null) {
        val editing = editCat
        CategoryEditorDialog(
            initialName = editing?.name ?: "",
            initialDescription = editing?.description ?: "",
            initialColorHex = editing?.colorHex ?: CATEGORY_COLOR_SWATCHES.first(),
            initialIconKey = editing?.iconKey ?: "star",
            existingNames = categories.filter { it.id != editing?.id }.map { it.name.trim().lowercase() },
            isEditing = editing != null,
            onSave = { name, desc, hex, iconKey ->
                if (editing == null) onCreateCategory(name, desc, hex, iconKey)
                else onUpdateCategory(editing.id, name, desc, hex, iconKey)
                showCreate = false
                editCat = null
            },
            onDismiss = {
                showCreate = false
                editCat = null
            }
        )
    }

    deleteCat?.let { cat ->
        SideQuestAlertDialog(
            onDismissRequest = { deleteCat = null },
            title = { Text("Delete \"${cat.name}\"?", style = MaterialTheme.typography.headlineMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Deleting this category is irreversible. It removes associated active tasks, historical records, " +
                            "and this category's XP & level. Your Global XP balance and already unlocked achievements will be preserved.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    HoldToDeleteButton(
                        label = "Delete Category",
                        onConfirmed = {
                            deleteCat = null
                            onDeleteCategory(cat.id)
                        }
                    )
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { deleteCat = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun CategoryEditorDialog(
    initialName: String,
    initialDescription: String,
    initialColorHex: String,
    initialIconKey: String,
    existingNames: List<String>,
    isEditing: Boolean,
    onSave: (String, String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    val nameFocusRequester = remember { FocusRequester() }
    var name by remember { mutableStateOf(initialName) }
    var description by remember { mutableStateOf(initialDescription) }
    var colorHex by remember { mutableStateOf(initialColorHex) }
    var iconKey by remember { mutableStateOf(initialIconKey) }
    var showValidation by remember { mutableStateOf(false) }
    var submitted by remember { mutableStateOf(false) }

    val nameError = if (showValidation && name.trim().isEmpty()) {
        "Enter a category name (1–40 characters)."
    } else null
    val isDuplicateName = name.trim().isNotEmpty() && name.trim().lowercase() in existingNames

    SideQuestAlertDialog(
        onDismissRequest = { if (!submitted) onDismiss() },
        title = {
            Text(
                if (isEditing) "Edit Category" else "New Quest Category",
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
                Text(
                    text = "Fields marked with * are required.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(40) },
                    label = { Text("Category Name *") },
                    placeholder = { Text("e.g., Fitness, Study, Focus") },
                    isError = nameError != null,
                    supportingText = {
                        when {
                            nameError != null -> SideQuestFieldError(nameError)
                            isDuplicateName -> Text(
                                "Another category already uses this name.",
                                style = MaterialTheme.typography.bodySmall,
                                color = LocalSideQuestColors.current.goldBright
                            )
                            else -> Text("${name.length}/40 characters", style = MaterialTheme.typography.bodySmall)
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                    ),
                    colors = sideQuestTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(nameFocusRequester)
                        .semantics { if (nameError != null) error(nameError) }
                        .testTag("category_name_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(200) },
                    label = { Text("Description (Optional)") },
                    placeholder = { Text("What types of quests belong here?") },
                    supportingText = { Text("${description.length}/200 characters", style = MaterialTheme.typography.bodySmall) },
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
                Text("Color", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    CATEGORY_COLOR_SWATCHES.forEach { hex ->
                        val c = parseHexColor(hex)
                        val selected = colorHex.equals(hex, ignoreCase = true)
                        val colorName = categorySwatchName(hex)
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(SideQuestRadius.control))
                                .semantics {
                                    contentDescription = if (selected) "$colorName color, selected" else "$colorName color"
                                }
                                .selectable(
                                    selected = selected,
                                    role = Role.RadioButton,
                                    onClick = { colorHex = hex }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(SideQuestRadius.badge))
                                    .background(c)
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                        shape = RoundedCornerShape(SideQuestRadius.badge)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = contrastContentColorFor(c),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                Text("Icon", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CATEGORY_ICON_KEYS.forEach { (key, label) ->
                        val iconSelected = iconKey == key
                        FilterChip(
                            selected = iconSelected,
                            onClick = { iconKey = key },
                            shape = sideQuestChipShape(),
                            colors = sideQuestFilterChipColors(),
                            border = sideQuestFilterChipBorder(enabled = true, selected = iconSelected),
                            leadingIcon = {
                                Icon(categoryIconFor(key), contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            trailingIcon = if (iconSelected) {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Selected",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            label = { Text(label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    showValidation = true
                    if (name.trim().isEmpty()) {
                        nameFocusRequester.requestFocus()
                        return@Button
                    }
                    if (submitted) return@Button
                    submitted = true
                    onSave(name, description, colorHex, iconKey)
                },
                enabled = !submitted,
                shape = RoundedCornerShape(SideQuestRadius.control),
                modifier = Modifier.testTag("save_category_button")
            ) {
                SubmittingButtonContent(
                    isSubmitting = submitted,
                    label = if (isEditing) "Save" else "Create",
                    loadingLabel = "Saving…"
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !submitted) { Text("Cancel") }
        }
    )
}

private fun categorySwatchName(hex: String): String = when (hex.uppercase()) {
    "#C9A45C" -> "Matte Gold"
    "#6B8FB8" -> "Steel Blue"
    "#4EBA7D" -> "Sage Green"
    "#4BA3A8" -> "Muted Teal"
    "#D98356" -> "Copper Ember"
    "#8E7CC3" -> "Dusk Violet"
    "#D66B6B" -> "Muted Crimson"
    "#B86B8C" -> "Dusty Rose"
    "#168BFF" -> "Cobalt Blue"
    "#E9A928" -> "Quest Gold"
    "#E65C4F" -> "Crimson Ember"
    "#00C2D1" -> "Arcane Cyan"
    "#2ECC71" -> "Emerald Green"
    "#9B72FF" -> "Mystic Violet"
    "#FF7A45" -> "Sunset Orange"
    "#E84393" -> "Rose Magenta"
    else -> hex
}
