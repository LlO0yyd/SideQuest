package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AchievementGroup
import com.example.data.model.AchievementProgress
import com.example.data.model.COSMETIC_REWARD_CATALOG
import com.example.data.model.UserProfile
import com.example.ui.components.SideQuestSegmentedControl
import com.example.ui.components.SideQuestTopBar
import com.example.ui.components.XpProgressBar
import com.example.ui.theme.LocalSideQuestColors
import com.example.ui.theme.SideQuestSpacing

@Composable
fun AchievementsScreen(
    profile: UserProfile,
    achievementProgress: List<AchievementProgress>,
    showSidebarButton: Boolean,
    onOpenSidebar: () -> Unit,
    onEquipTitle: (String) -> Unit,
    onApplyAccent: (String) -> Unit
) {
    val ext = LocalSideQuestColors.current
    var showRewardsTab by remember { mutableStateOf(false) }

    val unlockedCount = achievementProgress.count { it.unlocked }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SideQuestTopBar(
                title = "Achievements",
                subtitle = "$unlockedCount of ${achievementProgress.size} unlocked",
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
            Column(modifier = Modifier.fillMaxSize().widthIn(max = 780.dp)) {
                SideQuestSegmentedControl(
                    items = listOf(false, true),
                    selectedItem = showRewardsTab,
                    labelProvider = { isRewards ->
                        if (!isRewards) "Achievements ($unlockedCount/${achievementProgress.size})" else "Cosmetic Rewards"
                    },
                    onItemSelected = { showRewardsTab = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = SideQuestSpacing.lg, vertical = SideQuestSpacing.md - 2.dp)
                )

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (!showRewardsTab) {
                        AchievementGroup.entries.forEach { group ->
                            val itemsInGroup = achievementProgress.filter { it.definition.group == group }
                            if (itemsInGroup.isNotEmpty()) {
                                item(key = "grp_${group.name}") {
                                    Text(
                                        text = group.label,
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = ext.goldBright,
                                        modifier = Modifier.padding(top = 6.dp)
                                    )
                                }
                                itemsInGroup.forEach { prog ->
                                    item(key = prog.definition.id) {
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = if (prog.unlocked) ext.goldContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(
                                                1.dp,
                                                if (prog.unlocked) ext.gold.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(14.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(44.dp)
                                                            .clip(CircleShape)
                                                            .background(
                                                                if (prog.unlocked) ext.gold.copy(alpha = 0.22f)
                                                                else MaterialTheme.colorScheme.surfaceContainerHigh
                                                            ),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = if (prog.unlocked) Icons.Rounded.WorkspacePremium else Icons.Rounded.Lock,
                                                            contentDescription = prog.definition.title,
                                                            tint = if (prog.unlocked) ext.goldBright else MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.size(22.dp)
                                                        )
                                                    }
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = prog.definition.title,
                                                            style = MaterialTheme.typography.headlineMedium,
                                                            color = if (prog.unlocked) ext.goldBright else MaterialTheme.colorScheme.onSurface
                                                        )
                                                        Text(
                                                            text = prog.definition.description,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                    if (prog.unlocked) {
                                                        Icon(
                                                            Icons.Rounded.CheckCircle,
                                                            contentDescription = "Unlocked",
                                                            tint = ext.success
                                                        )
                                                    }
                                                }
                                                XpProgressBar(
                                                    fraction = prog.progressFraction,
                                                    height = 7.dp,
                                                    startColor = if (prog.unlocked) ext.gold else MaterialTheme.colorScheme.primary,
                                                    endColor = ext.goldBright,
                                                    progressDescription = "${prog.definition.title} achievement progress",
                                                    valueDescription = "${prog.currentValue} of ${prog.definition.targetValue}"
                                                )
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        "${prog.definition.requirementLabel} (${prog.currentValue}/${prog.definition.targetValue})",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                                                        maxLines = 2
                                                    )
                                                    val rewardTitle = prog.definition.rewardTitle
                                                    if (rewardTitle != null && prog.unlocked) {
                                                        Button(
                                                            onClick = { onEquipTitle(rewardTitle) },
                                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                                        ) {
                                                            Text(
                                                                if (profile.selectedTitle == rewardTitle) "Equipped" else "Equip",
                                                                style = MaterialTheme.typography.labelSmall
                                                            )
                                                        }
                                                    } else if (rewardTitle != null) {
                                                        Text(
                                                            "Title: $rewardTitle",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = ext.gold,
                                                            maxLines = 1
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "Level rewards are cosmetic only and require maintaining the listed Global Level. If XP penalties cause level regression, rewards lock until regained.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                        COSMETIC_REWARD_CATALOG.forEach { reward ->
                            val eligible = profile.globalLevel >= reward.requiredGlobalLevel
                            item(key = reward.id) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (eligible) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(
                                        1.dp,
                                        if (eligible) ext.gold.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (eligible) Icons.Rounded.AutoAwesome else Icons.Rounded.Lock,
                                            contentDescription = reward.title,
                                            tint = if (eligible) ext.goldBright else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(26.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(reward.title, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                "${reward.typeLabel} · Requires Global Level ${reward.requiredGlobalLevel}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (eligible) ext.gold else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                reward.description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (eligible) {
                                            val titleToGrant = reward.titleGranted
                                            val accentToGrant = reward.unlockAccentKey
                                            if (titleToGrant != null) {
                                                Button(onClick = { onEquipTitle(titleToGrant) }) {
                                                    Text(if (profile.selectedTitle == titleToGrant) "Active" else "Equip")
                                                }
                                            } else if (accentToGrant != null) {
                                                Button(onClick = { onApplyAccent(accentToGrant.name) }) {
                                                    Text(if (profile.accentKey == accentToGrant.name) "Active" else "Apply")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item { Spacer(Modifier.height(40.dp)) }
                }
            }
        }
    }
}
