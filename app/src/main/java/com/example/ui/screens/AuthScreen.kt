package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.data.auth.attemptAutoSignIn
import com.example.data.auth.onGoogleSignInClicked
import com.example.ui.components.SideQuestAmbientBackdrop
import com.example.ui.components.SideQuestBrandSeal
import com.example.ui.components.SideQuestGlassCard
import com.example.ui.components.SideQuestInlineErrorBanner
import com.example.ui.components.sideQuestPressScale
import com.example.ui.theme.LocalSideQuestColors
import com.example.ui.theme.SideQuestRadius
import com.example.ui.theme.SideQuestSpacing

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val ext = LocalSideQuestColors.current

    var isLoading by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    SideQuestAmbientBackdrop(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .imePadding()
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 480.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = SideQuestSpacing.xxl, vertical = SideQuestSpacing.xl),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Spacer(Modifier.height(SideQuestSpacing.lg))

                // Floating glass emblem frame catching the subtle ambient glow
                SideQuestGlassCard(
                    shape = RoundedCornerShape(SideQuestRadius.hero),
                    elevated = true,
                    accentBorder = ext.gold,
                    modifier = Modifier.size(68.dp)
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        SideQuestBrandSeal(
                            modifier = Modifier.size(42.dp),
                            strokeColor = ext.goldBright,
                            innerAccentColor = ext.gold
                        )
                    }
                }

                Spacer(Modifier.height(SideQuestSpacing.xl))

                Text(
                    text = "REAL-LIFE RPG PRODUCTIVITY",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.8.sp
                    ),
                    color = ext.gold,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(SideQuestSpacing.xs))
                Text(
                    text = "SIDEQUEST",
                    style = MaterialTheme.typography.displayLarge,
                    color = ext.goldBright,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(SideQuestSpacing.xs))
                Text(
                    text = "Your life. Your quests. Your progression.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(SideQuestSpacing.section))

                // Floating frosted-glass value-proposition card
                SideQuestGlassCard(
                    shape = RoundedCornerShape(SideQuestRadius.panel),
                    elevated = true,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AuthFeatureRow(
                        icon = Icons.Outlined.AutoAwesome,
                        iconContainer = ext.goldContainer,
                        iconTint = ext.goldBright,
                        iconBorder = ext.gold.copy(alpha = 0.42f),
                        title = "XP & Exponential Levels",
                        desc = "Fixed XP tiers (+5 to +150) advance you globally and per category."
                    )
                    HorizontalDivider(color = ext.glassBorderBottom)
                    AuthFeatureRow(
                        icon = Icons.Outlined.CloudDone,
                        iconContainer = ext.functionalBlueContainer,
                        iconTint = ext.functionalBlueBright,
                        iconBorder = ext.functionalBlueBright.copy(alpha = 0.42f),
                        title = "Cloud Synced & Offline Ready",
                        desc = "Quests, recurring schedules, and XP ledger stay isolated to your account."
                    )
                    HorizontalDivider(color = ext.glassBorderBottom)
                    AuthFeatureRow(
                        icon = Icons.Outlined.Shield,
                        iconContainer = ext.successContainer,
                        iconTint = ext.success,
                        iconBorder = ext.success.copy(alpha = 0.42f),
                        title = "Midnight Settlement Discipline",
                        desc = "Fair daily evaluation with idempotent transactions—no duplicate XP."
                    )
                }

                Spacer(Modifier.height(SideQuestSpacing.section))

                if (errorText != null) {
                    SideQuestInlineErrorBanner(
                        message = errorText!!,
                        modifier = Modifier.padding(bottom = SideQuestSpacing.md)
                    )
                }

                val ctaInteraction = remember { MutableInteractionSource() }
                Button(
                    onClick = {
                        errorText = null
                        isLoading = true
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                isLoading = false
                                onAuthSuccess()
                            },
                            onAuthError = { msg ->
                                isLoading = false
                                errorText = msg
                            },
                            scope = scope,
                            onAuthCancelled = {
                                isLoading = false
                            }
                        )
                    },
                    enabled = !isLoading,
                    interactionSource = ctaInteraction,
                    shape = RoundedCornerShape(SideQuestRadius.control),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .sideQuestPressScale(ctaInteraction)
                        .testTag("google_sign_in_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.size(10.dp))
                        Text(
                            text = "Signing in…",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    } else {
                        Text(
                            text = "Continue with Google",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }

                Spacer(Modifier.height(SideQuestSpacing.md))
                Text(
                    text = "Protected by Google Identity & private Cloud Firestore isolation.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(SideQuestSpacing.lg))
            }
        }
    }
}

@Composable
private fun AuthFeatureRow(
    icon: ImageVector,
    iconContainer: Color,
    iconTint: Color,
    iconBorder: Color,
    title: String,
    desc: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SideQuestSpacing.lg, vertical = SideQuestSpacing.md + 2.dp),
        horizontalArrangement = Arrangement.spacedBy(SideQuestSpacing.md),
        verticalAlignment = Alignment.Top
    ) {
        Surface(
            shape = RoundedCornerShape(SideQuestRadius.badge),
            color = iconContainer,
            border = BorderStroke(1.dp, iconBorder),
            modifier = Modifier.size(34.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = title, tint = iconTint, modifier = Modifier.size(18.dp))
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
