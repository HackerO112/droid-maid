package com.freedroid.maid.feature.settings

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.freedroid.maid.BuildConfig
import com.freedroid.maid.core.theme.DesignTokens
import com.freedroid.maid.core.theme.PrismaTheme
import com.freedroid.maid.ui.components.CosmicBackground
import com.freedroid.maid.ui.components.CosmicScene
import com.freedroid.maid.ui.components.IsometricCubeLogo
import com.freedroid.maid.ui.components.PrismaJewelWell
import com.freedroid.maid.ui.components.SleekCard
import com.freedroid.maid.ui.components.SleekPrimaryButton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var showThemeDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showAboutSheet by remember { mutableStateOf(false) }

    CosmicBackground(scene = CosmicScene.SETTINGS) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = "Settings",
                            fontSize = DesignTokens.Type.title,
                            fontWeight = FontWeight.Medium,
                            color = PrismaTheme.colors.textPrimary
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onNavigateBack,
                            modifier = Modifier.size(DesignTokens.TouchTarget.minSize)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = PrismaTheme.colors.textPrimary
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                )
            },
            containerColor = Color.Transparent
        ) { paddingValues ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = DesignTokens.Spacing.s16),
                verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s12),
                contentPadding = PaddingValues(
                    top = DesignTokens.Spacing.s12,
                    bottom = DesignTokens.Spacing.s32
                )
            ) {
                item {
                    Text(
                        text = "PREFERENCES",
                        fontSize = DesignTokens.Type.label,
                        color = PrismaTheme.colors.textMuted,
                        fontWeight = FontWeight.Medium
                    )
                }

                item {
                    SettingsClickableCard(
                        title = "App Theme",
                        subtitle = when (uiState.themeMode) {
                            AppThemeMode.DARK -> "Monolith Dark (OLED)"
                            AppThemeMode.LIGHT -> "Atelier Light"
                            AppThemeMode.SYSTEM -> "Follow System Theme"
                        },
                        icon = Icons.Default.DarkMode,
                        onClick = { showThemeDialog = true }
                    )
                }

                item {
                    SleekCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(DesignTokens.Radius.cardShape)
                                        .background(PrismaTheme.colors.surfaceSubtle)
                                        .border(1.dp, PrismaTheme.colors.borderHair, DesignTokens.Radius.cardShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Notifications,
                                        contentDescription = null,
                                        tint = PrismaTheme.colors.prismMint,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(DesignTokens.Spacing.s12))
                                Column {
                                    Text(
                                        text = "Scan Notifications",
                                        fontSize = DesignTokens.Type.body,
                                        fontWeight = FontWeight.Medium,
                                        color = PrismaTheme.colors.textPrimary
                                    )
                                    Text(
                                        text = "Alert when scheduled scans detect junk",
                                        fontSize = DesignTokens.Type.label,
                                        fontWeight = FontWeight.Medium,
                                        color = PrismaTheme.colors.textSecondary
                                    )
                                }
                            }

                            Switch(
                                checked = uiState.scheduledNotificationsEnabled,
                                onCheckedChange = { enabled ->
                                    viewModel.setScheduledNotifications(enabled)
                                    Toast.makeText(
                                        context,
                                        if (enabled) "Scan notifications enabled" else "Scan notifications paused",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = PrismaTheme.colors.ctaInk,
                                    checkedTrackColor = PrismaTheme.colors.textPrimary,
                                    uncheckedThumbColor = PrismaTheme.colors.textMuted,
                                    uncheckedTrackColor = PrismaTheme.colors.surfaceSubtle,
                                    uncheckedBorderColor = PrismaTheme.colors.borderMid
                                )
                            )
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(DesignTokens.Spacing.s8))
                    Text(
                        text = "SECURITY & INFORMATION",
                        fontSize = DesignTokens.Type.label,
                        color = PrismaTheme.colors.textMuted,
                        fontWeight = FontWeight.Medium
                    )
                }

                item {
                    SettingsClickableCard(
                        title = "Privacy & Security Guarantee",
                        subtitle = "100% offline • zero telemetry • open source",
                        icon = Icons.Default.Security,
                        onClick = { showPrivacyDialog = true }
                    )
                }

                item {
                    SettingsClickableCard(
                        title = "About Droid Maid",
                        subtitle = "v${BuildConfig.VERSION_NAME} • FreeDroid Studio",
                        icon = Icons.Default.Info,
                        onClick = { showAboutSheet = true }
                    )
                }
            }
        }
    }

    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            shape = DesignTokens.Radius.cardShape,
            containerColor = PrismaTheme.colors.surfaceCard,
            title = {
                Text(
                    "Choose Theme",
                    fontWeight = FontWeight.Medium,
                    fontSize = DesignTokens.Type.title,
                    color = PrismaTheme.colors.textPrimary
                )
            },
            text = {
                Column {
                    AppThemeMode.entries.forEach { mode ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = DesignTokens.TouchTarget.minSize)
                                .clip(DesignTokens.Radius.cardShape)
                                .clickable {
                                    viewModel.setThemeMode(mode)
                                    showThemeDialog = false
                                }
                                .padding(horizontal = DesignTokens.Spacing.s8),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = uiState.themeMode == mode,
                                onClick = {
                                    viewModel.setThemeMode(mode)
                                    showThemeDialog = false
                                },
                                colors = RadioButtonDefaults.colors(selectedColor = PrismaTheme.colors.prismTeal)
                            )
                            Spacer(modifier = Modifier.width(DesignTokens.Spacing.s8))
                            Text(
                                text = when (mode) {
                                    AppThemeMode.DARK -> "Monolith Dark (Default)"
                                    AppThemeMode.LIGHT -> "Atelier Light"
                                    AppThemeMode.SYSTEM -> "System Default"
                                },
                                fontSize = DesignTokens.Type.body,
                                color = PrismaTheme.colors.textPrimary
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemeDialog = false }) {
                    Text("Close", color = PrismaTheme.colors.prismTeal, fontSize = DesignTokens.Type.body)
                }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            shape = DesignTokens.Radius.cardShape,
            containerColor = PrismaTheme.colors.surfaceCard,
            title = {
                Text(
                    "Privacy by Design",
                    fontWeight = FontWeight.Medium,
                    fontSize = DesignTokens.Type.title,
                    color = PrismaTheme.colors.textPrimary
                )
            },
            text = {
                Text(
                    text = "Droid Maid includes zero advertising SDKs, cloud telemetry, or tracking.\n\n• All scans execute strictly on-device.\n• File paths never leave your phone.\n• Destructive deletions always require explicit confirmation.",
                    fontSize = DesignTokens.Type.body,
                    color = PrismaTheme.colors.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) {
                    Text("Understood", color = PrismaTheme.colors.prismTeal, fontSize = DesignTokens.Type.body)
                }
            }
        )
    }

    if (showAboutSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showAboutSheet = false },
            sheetState = sheetState,
            shape = DesignTokens.Radius.bottomSheetShape,
            containerColor = PrismaTheme.colors.surfaceCard,
            contentColor = PrismaTheme.colors.textPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = DesignTokens.Spacing.s24, vertical = DesignTokens.Spacing.s16),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s12)
            ) {
                IsometricCubeLogo(size = 64.dp)
                Text(
                    text = "DroidMaid v${BuildConfig.VERSION_NAME}",
                    fontSize = DesignTokens.Type.title,
                    fontWeight = FontWeight.Medium,
                    color = PrismaTheme.colors.textPrimary
                )
                Text(
                    text = "FreeDroid Studio • Built for Android 16 (API 36) & Unisoc T603 3GB RAM efficiency.",
                    fontSize = DesignTokens.Type.body,
                    color = PrismaTheme.colors.textSecondary
                )
                SleekPrimaryButton(
                    text = "Close",
                    onClick = { showAboutSheet = false }
                )
                Spacer(modifier = Modifier.height(DesignTokens.Spacing.s16))
            }
        }
    }
}

@Composable
fun SettingsClickableCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    SleekCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(DesignTokens.Radius.cardShape)
                        .background(PrismaTheme.colors.surfaceSubtle)
                        .border(1.dp, PrismaTheme.colors.borderHair, DesignTokens.Radius.cardShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = PrismaTheme.colors.prismTeal,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(DesignTokens.Spacing.s12))
                Column {
                    Text(
                        text = title,
                        fontSize = DesignTokens.Type.body,
                        fontWeight = FontWeight.Medium,
                        color = PrismaTheme.colors.textPrimary
                    )
                    Text(
                        text = subtitle,
                        fontSize = DesignTokens.Type.label,
                        fontWeight = FontWeight.Medium,
                        color = PrismaTheme.colors.textSecondary
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = PrismaTheme.colors.textSecondary
            )
        }
    }
}
