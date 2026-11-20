package com.freedroid.maid.feature.tools

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Rule
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedroid.maid.core.database.CustomRuleEntity
import com.freedroid.maid.core.database.ExclusionEntity
import com.freedroid.maid.core.storage.SafManager
import com.freedroid.maid.core.theme.CoralError
import com.freedroid.maid.core.theme.CyanAccent
import com.freedroid.maid.core.theme.GreenSuccess
import com.freedroid.maid.core.theme.Slate400
import com.freedroid.maid.core.theme.Slate700
import com.freedroid.maid.core.theme.Slate800
import com.freedroid.maid.core.theme.Slate850
import com.freedroid.maid.core.theme.TealAccent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdvancedToolsScreen(
    viewModel: AdvancedToolsViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val exclusions by viewModel.exclusions.collectAsState()
    val customRules by viewModel.customRules.collectAsState()
    val context = LocalContext.current

    var showAddExclusionDialog by remember { mutableStateOf(false) }
    var showAddRuleDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Advanced Tools", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.refreshStatus() }) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh",
                            tint = TealAccent
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp)
        ) {
            // Shizuku Integration Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Slate850)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF3A86FF).copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Shield,
                                        contentDescription = null,
                                        tint = Color(0xFF3A86FF),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Shizuku Integration",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (uiState.isShizukuRunning) "Service running (v${uiState.shizukuVersion})" else "Service not detected",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (uiState.isShizukuRunning) GreenSuccess else Slate400
                                    )
                                }
                            }

                            if (uiState.isShizukuRunning && !uiState.hasShizukuPermission) {
                                Button(
                                    onClick = { viewModel.requestShizukuPermission() },
                                    colors = ButtonDefaults.buttonColors(containerColor = TealAccent),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Authorize", color = MaterialTheme.colorScheme.background, fontSize = 12.sp)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = "Shizuku enables optional privileged actions such as reading package sizes without root. It is 100% optional; standard cleaning functions fully without it.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate400
                        )
                    }
                }
            }

            // Permissions Matrix
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Slate850)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "System Authorization Matrix",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        PermissionStatusRow(
                            label = "All Files Access (Storage Manager)",
                            isGranted = uiState.hasAllFilesAccess,
                            onGrant = { context.startActivity(SafManager.getAllFilesAccessIntent(context)) }
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        PermissionStatusRow(
                            label = "Usage Stats (App Data & Cache)",
                            isGranted = uiState.hasUsageStatsAccess,
                            onGrant = { context.startActivity(SafManager.getUsageStatsIntent()) }
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        PermissionStatusRow(
                            label = "Shizuku Privileged Binder",
                            isGranted = uiState.hasShizukuPermission,
                            onGrant = { viewModel.requestShizukuPermission() }
                        )
                    }
                }
            }

            // Scheduled Background Scans
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Slate850)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Schedule,
                                    contentDescription = null,
                                    tint = CyanAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Scheduled Scans",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Weekly background check via WorkManager. Alerts when junk exceeds 10 MB.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate400
                            )
                        }

                        Switch(
                            checked = uiState.isScheduledScanEnabled,
                            onCheckedChange = { viewModel.toggleScheduledScan(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.background,
                                checkedTrackColor = TealAccent
                            )
                        )
                    }
                }
            }

            // Custom Folder Exclusions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Folder Exclusions (${exclusions.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = { showAddExclusionDialog = true }) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Exclusion", color = TealAccent)
                    }
                }
            }

            if (exclusions.isEmpty()) {
                item {
                    Text(
                        text = "No exclusion paths configured. Folders added here will never be scanned or touched.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate400
                    )
                }
            } else {
                items(exclusions, key = { it.id }) { exclusion ->
                    ExclusionRow(
                        exclusion = exclusion,
                        onDelete = { viewModel.removeExclusion(exclusion.id) }
                    )
                }
            }

            // Custom Junk Rules
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Custom Cleaning Rules (${customRules.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = { showAddRuleDialog = true }) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Rule", color = TealAccent)
                    }
                }
            }

            if (customRules.isEmpty()) {
                item {
                    Text(
                        text = "No custom rules. Add custom folder / extension scan criteria for specific cleaning tasks.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate400
                    )
                }
            } else {
                items(customRules, key = { it.id }) { rule ->
                    CustomRuleRow(
                        rule = rule,
                        onDelete = { viewModel.removeCustomRule(rule.id) }
                    )
                }
            }

            // Hardware & Environment
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Slate850)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Devices,
                                contentDescription = null,
                                tint = TealAccent,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Target Device Architecture",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Model: ${Build.MANUFACTURER} ${Build.MODEL}\nTarget: Xiaomi Redmi A3x (Unisoc T603)\nAndroid Version: 16 (API 36)\nDisplay: 720 × 1650 compact layout\nRAM: 3 GB Low-Memory Optimizations Enabled\nConcurrency: Bounded IO Dispatcher with streaming SHA-256",
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate400
                        )
                    }
                }
            }
        }
    }

    // Add Exclusion Dialog
    if (showAddExclusionDialog) {
        var pathText by remember { mutableStateOf("") }
        var descText by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddExclusionDialog = false },
            title = { Text("Add Folder Exclusion", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pathText,
                        onValueChange = { pathText = it },
                        label = { Text("Directory Path or Pattern") },
                        placeholder = { Text("/storage/emulated/0/MyFolder") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = descText,
                        onValueChange = { descText = it },
                        label = { Text("Description / Reason") },
                        placeholder = { Text("Contains important backups") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (pathText.isNotBlank()) {
                            viewModel.addExclusion(pathText.trim(), false, descText.trim())
                            showAddExclusionDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TealAccent)
                ) {
                    Text("Add", color = MaterialTheme.colorScheme.background)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showAddExclusionDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Add Custom Rule Dialog
    if (showAddRuleDialog) {
        var ruleName by remember { mutableStateOf("") }
        var folderPath by remember { mutableStateOf("/storage/emulated/0/Download") }
        var extension by remember { mutableStateOf("tmp") }
        var minAge by remember { mutableStateOf("7") }

        AlertDialog(
            onDismissRequest = { showAddRuleDialog = false },
            title = { Text("Add Custom Scanning Rule", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = ruleName,
                        onValueChange = { ruleName = it },
                        label = { Text("Rule Name") },
                        placeholder = { Text("Old Download Temp Files") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = folderPath,
                        onValueChange = { folderPath = it },
                        label = { Text("Target Directory") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = extension,
                        onValueChange = { extension = it },
                        label = { Text("File Extension") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = minAge,
                        onValueChange = { minAge = it },
                        label = { Text("Minimum Age (Days)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (ruleName.isNotBlank() && folderPath.isNotBlank()) {
                            val age = minAge.toIntOrNull() ?: 0
                            viewModel.addCustomRule(ruleName.trim(), folderPath.trim(), extension.trim(), age, true)
                            showAddRuleDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TealAccent)
                ) {
                    Text("Save Rule", color = MaterialTheme.colorScheme.background)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showAddRuleDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun PermissionStatusRow(
    label: String,
    isGranted: Boolean,
    onGrant: () -> Unit
) {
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
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(
                        if (isGranted) GreenSuccess.copy(alpha = 0.2f)
                        else CoralError.copy(alpha = 0.2f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isGranted) Icons.Default.Check else Icons.Default.Close,
                    contentDescription = null,
                    tint = if (isGranted) GreenSuccess else CoralError,
                    modifier = Modifier.size(14.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        if (!isGranted) {
            TextButton(onClick = onGrant) {
                Text("Grant", color = CyanAccent, fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun ExclusionRow(
    exclusion: ExclusionEntity,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Slate850)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = exclusion.pathOrPattern,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                if (exclusion.description.isNotBlank()) {
                    Text(
                        text = exclusion.description,
                        style = MaterialTheme.typography.labelSmall,
                        color = Slate400
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Remove",
                    tint = CoralError,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun CustomRuleRow(
    rule: CustomRuleEntity,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Slate850)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = rule.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${rule.targetDirectory} · *${if (rule.fileExtension.isBlank()) ".*" else ".${rule.fileExtension}"} · >${rule.minAgeDays}d",
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate400
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Remove",
                    tint = CoralError,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
