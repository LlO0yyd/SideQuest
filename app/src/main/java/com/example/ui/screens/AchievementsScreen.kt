package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AchievementGroup
import com.example.data.model.AchievementProgress
import com.example.data.model.COSMETIC_REWARD_CATALOG
import com.example.data.model.UserProfile
import com.example.ui.components.SideQuestGlassCard
import com.example.ui.components.SideQuestSegmentedControl
import com.example.ui.components.SideQuestTopBar
import com.example.ui.components.SideQuestTrophyDiamond
import com.example.ui.components.XpProgressBar
import com.example.ui.theme.LocalSideQuestColors
import com.example.ui.theme.SideQuestRadius
import com.example.ui.theme.SideQuestSpacing

@Composable
fun AchievementsScreen(
    profile: UserProfile,
    achievementProgress: List<AchievementProgress>,
    showSidebarButton: Boolean,
    onOpenSidebar: () -> Unit,
    onEquipTitle: (String) -> Unit,
    @Suppress("UNUSED_PARAMETER") onApplyAccent: (String) -> Unit
) {
    val ext = LocalSideQuestColors.current
    var showRewardsTab by remember { mutableStateOf(false) }

    val unlockedCount = achievementProgress.count { it.unlocked }

    Scaffold(
        containerColor = Color.Transparent,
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
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!showRewardsTab) {
                        AchievementGroup.entries.forEach { group ->
                            val itemsInGroup = achievementProgress.filter { it.definition.group == group }
                            if (itemsInGroup.isNotEmpty()) {
                                item(key = "grp_${group.name}") {
                                    Text(
                                        text = group.label.uppercase(),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 1.1.sp
                                        ),
                                        color = ext.goldBright,
                                        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                                    )
                                }
                                itemsInGroup.forEach { prog ->
                                    item(key = prog.definition.id) {
                                        val cardContent: @Composable () -> Unit = {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(IntrinsicSize.Min)
                                            ) {
                                                if (prog.unlocked) {
                                                    Box(
                                                        modifier = Modifier
                                                            .width(3.dp)
                                                            .fillMaxHeight()
                                                            .background(ext.gold)
                                                    )
                                                }
                                                Column(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .padding(14.dp),
                                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                    ) {
                                                        Surface(
                                                            shape = RoundedCornerShape(SideQuestRadius.control),
                                                            color = if (prog.unlocked) ext.goldContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                                                            border = BorderStroke(
                                                                1.dp,
                                                                if (prog.unlocked) ext.gold.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
                                                            ),
                                                            modifier = Modifier.size(40.dp)
                                                        ) {
                                                            Box(contentAlignment = Alignment.Center) {
                                                                SideQuestTrophyDiamond(
                                                                    unlocked = prog.unlocked,
                                                                    modifier = Modifier.size(20.dp),
                                                                    tint = if (prog.unlocked) ext.goldBright else MaterialTheme.colorScheme.onSurfaceVariant
                                                                )
                                                            }
                                                        }
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                text = prog.definition.title,
                                                                style = MaterialTheme.typography.titleMedium,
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
                                                                tint = ext.success,
                                                                modifier = Modifier.size(20.dp)
                                                            )
                                                        }
                                                    }
                                                    XpProgressBar(
                                                        fraction = prog.progressFraction,
                                                        height = 6.dp,
                                                        fillColor = if (prog.unlocked) ext.gold else MaterialTheme.colorScheme.primary,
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
                                                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                                                            maxLines = 2
                                                        )
                                                        val rewardTitle = prog.definition.rewardTitle
                                                        if (rewardTitle != null && prog.unlocked) {
                                                            val equipped = profile.selectedTitle == rewardTitle
                                                            if (equipped) {
                                                                OutlinedButton(
                                                                    onClick = { onEquipTitle(rewardTitle) },
                                                                    shape = RoundedCornerShape(SideQuestRadius.badge),
                                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                                                ) {
                                                                    Text("Equipped", style = MaterialTheme.typography.labelSmall)
                                                                }
                                                            } else {
                                                                Button(
                                                                    onClick = { onEquipTitle(rewardTitle) },
                                                                    shape = RoundedCornerShape(SideQuestRadius.badge),
                                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                                                ) {
                                                                    Text("Equip", style = MaterialTheme.typography.labelSmall)
                                                                }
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
                                        if (prog.unlocked) {
                                            SideQuestGlassCard(
                                                shape = RoundedCornerShape(SideQuestRadius.card),
                                                accentBorder = ext.gold,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                cardContent()
                                            }
                                        } else {
                                            Surface(
                                                shape = RoundedCornerShape(SideQuestRadius.card),
                                                color = MaterialTheme.colorScheme.surface,
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                cardContent()
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        item {
                            SideQuestGlassCard(
                                shape = RoundedCornerShape(SideQuestRadius.card),
                                accentBorder = ext.gold,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "Level rewards are cosmetic only and require maintaining the listed Global Level. If XP penalties cause level regression, rewards lock until regained.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                        COSMETIC_REWARD_CATALOG.forEach { reward ->
                            val eligible = profile.globalLevel >= reward.requiredGlobalLevel
                            item(key = reward.id) {
                                val rewardContent: @Composable () -> Unit = {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(SideQuestRadius.control),
                                            color = if (eligible) ext.goldContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                            border = BorderStroke(
                                                1.dp,
                                                if (eligible) ext.gold.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant
                                            ),
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                SideQuestTrophyDiamond(
                                                    unlocked = eligible,
                                                    modifier = Modifier.size(20.dp),
                                                    tint = if (eligible) ext.goldBright else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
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
                                            if (titleToGrant != null) {
                                                val isActive = profile.selectedTitle == titleToGrant
                                                if (isActive) {
                                                    OutlinedButton(
                                                        onClick = { onEquipTitle(titleToGrant) },
                                                        shape = RoundedCornerShape(SideQuestRadius.badge)
                                                    ) {
                                                        Text("Active")
                                                    }
                                                } else {
                                                    Button(
                                                        onClick = { onEquipTitle(titleToGrant) },
                                                        shape = RoundedCornerShape(SideQuestRadius.badge)
                                                    ) {
                                                        Text("Equip")
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                if (eligible) {
                                    SideQuestGlassCard(
                                        shape = RoundedCornerShape(SideQuestRadius.card),
                                        accentBorder = ext.gold,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        rewardContent()
                                    }
                                } else {
                                    Surface(
                                        shape = RoundedCornerShape(SideQuestRadius.card),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        rewardContent()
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
