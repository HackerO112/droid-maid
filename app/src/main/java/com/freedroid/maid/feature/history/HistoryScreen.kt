package com.freedroid.maid.feature.history

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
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
import com.freedroid.maid.core.database.CleaningRecordEntity
import com.freedroid.maid.core.storage.StorageUtils
import com.freedroid.maid.core.theme.DesignTokens
import com.freedroid.maid.core.theme.PrismaTheme
import com.freedroid.maid.ui.components.CosmicBackground
import com.freedroid.maid.ui.components.CosmicScene
import com.freedroid.maid.ui.components.SleekCard
import com.freedroid.maid.ui.components.SleekEmptyState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel,
    onNavigateBack: () -> Unit
) {
    val records by viewModel.records.collectAsState()
    val totalFreed by viewModel.totalFreed.collectAsState()
    val exportedPath by viewModel.exportedFilePath.collectAsState()
    var showClearConfirmDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current

    CosmicBackground(scene = CosmicScene.DEFAULT) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            "Cleaning History",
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
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PrismaTheme.colors.textPrimary)
                        }
                    },
                    actions = {
                        if (records.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    val totalStr = StorageUtils.formatBytes(totalFreed ?: 0L)
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "Droid Maid Maintenance Report:\nReclaimed $totalStr across ${records.size} operations."
                                        )
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share Cleaning Report"))
                                },
                                modifier = Modifier.size(DesignTokens.TouchTarget.minSize)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = "Share Report", tint = PrismaTheme.colors.prismTeal)
                            }
                            IconButton(
                                onClick = { viewModel.exportHistory() },
                                modifier = Modifier.size(DesignTokens.TouchTarget.minSize)
                            ) {
                                Icon(Icons.Default.FileDownload, contentDescription = "Export History", tint = PrismaTheme.colors.prismTeal)
                            }
                            IconButton(
                                onClick = { showClearConfirmDialog = true },
                                modifier = Modifier.size(DesignTokens.TouchTarget.minSize)
                            ) {
                                Icon(Icons.Default.DeleteSweep, contentDescription = "Clear History", tint = PrismaTheme.colors.prismCoral)
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                )
            },
            containerColor = Color.Transparent
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                ) {
                    SleekCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(DesignTokens.Spacing.s16)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s16)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = "Lifetime Space Reclaimed",
                                        fontSize = DesignTokens.Type.label,
                                        fontWeight = FontWeight.Medium,
                                        color = PrismaTheme.colors.textSecondary
                                    )
                                    Text(
                                        text = StorageUtils.formatBytes(totalFreed ?: 0L),
                                        fontSize = DesignTokens.Type.hero,
                                        fontWeight = FontWeight.Medium,
                                        color = PrismaTheme.colors.prismMint
                                    )
                                    Text(
                                        text = "${records.size} operations logged",
                                        fontSize = DesignTokens.Type.label,
                                        color = PrismaTheme.colors.textSecondary
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(DesignTokens.Radius.cardShape)
                                        .background(PrismaTheme.colors.surfaceSubtle)
                                        .border(1.dp, PrismaTheme.colors.borderHair, DesignTokens.Radius.cardShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CleaningServices,
                                        contentDescription = null,
                                        tint = PrismaTheme.colors.prismMint,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            if (records.isNotEmpty()) {
                                LastSevenDaysBars(records)
                            }
                        }
                    }

                    if (records.isEmpty()) {
                        SleekEmptyState(
                            icon = Icons.Default.History,
                            message = "No cleaning operations logged yet.",
                            ctaLabel = "Back to Home",
                            onCtaClick = onNavigateBack,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = DesignTokens.Spacing.s16),
                            verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s12),
                            contentPadding = PaddingValues(bottom = DesignTokens.Spacing.s24)
                        ) {
                            items(records, key = { it.id }) { record ->
                                HistoryRecordCard(record, onDelete = { viewModel.deleteRecord(record.id) })
                            }
                        }
                    }
                }
            }
        }
    }

    if (showClearConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showClearConfirmDialog = false },
            shape = DesignTokens.Radius.cardShape,
            containerColor = PrismaTheme.colors.surfaceCard,
            title = { Text("Clear All History", fontSize = DesignTokens.Type.title, fontWeight = FontWeight.Medium, color = PrismaTheme.colors.textPrimary) },
            text = { Text("Remove logged audit entries? Disk files remain untouched.", fontSize = DesignTokens.Type.body, color = PrismaTheme.colors.textSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        showClearConfirmDialog = false
                        viewModel.clearHistory()
                    },
                    shape = DesignTokens.Radius.buttonShape,
                    colors = ButtonDefaults.buttonColors(containerColor = PrismaTheme.colors.prismCoral, contentColor = PrismaTheme.colors.ctaInk),
                    modifier = Modifier.heightIn(min = DesignTokens.TouchTarget.minSize)
                ) {
                    Text("Clear Logs", fontSize = DesignTokens.Type.body, fontWeight = FontWeight.Medium)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showClearConfirmDialog = false },
                    shape = DesignTokens.Radius.buttonShape,
                    modifier = Modifier.heightIn(min = DesignTokens.TouchTarget.minSize)
                ) {
                    Text("Cancel", color = PrismaTheme.colors.textSecondary, fontSize = DesignTokens.Type.body)
                }
            }
        )
    }

    exportedPath?.let { path ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissExportDialog() },
            shape = DesignTokens.Radius.cardShape,
            containerColor = PrismaTheme.colors.surfaceCard,
            title = { Text("History Exported", fontSize = DesignTokens.Type.title, fontWeight = FontWeight.Medium, color = PrismaTheme.colors.textPrimary) },
            text = { Text("History saved to:\n\n$path", fontSize = DesignTokens.Type.body, color = PrismaTheme.colors.textSecondary) },
            confirmButton = {
                TextButton(onClick = { viewModel.dismissExportDialog() }) {
                    Text("OK", color = PrismaTheme.colors.prismTeal, fontSize = DesignTokens.Type.body)
                }
            }
        )
    }
}

@Composable
private fun LastSevenDaysBars(records: List<CleaningRecordEntity>) {
    val bars = remember(records) {
        val dayFormat = SimpleDateFormat("EEE", Locale.getDefault())
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, -6)
        }
        (0..6).map { index ->
            val start = cal.timeInMillis
            val label = dayFormat.format(Date(start))
            cal.add(Calendar.DAY_OF_YEAR, 1)
            val end = cal.timeInMillis
            val bytes = records
                .filter { it.isSuccess && it.timestamp >= start && it.timestamp < end }
                .sumOf { it.bytesFreed }
            Triple(label, bytes, index == 6)
        }
    }
    val maxBytes = bars.maxOfOrNull { it.second } ?: 0L
    val weekTotal = bars.sumOf { it.second }
    Column(verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s8)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Last 7 days",
                fontSize = DesignTokens.Type.label,
                fontWeight = FontWeight.Medium,
                color = PrismaTheme.colors.textSecondary
            )
            Text(
                text = StorageUtils.formatBytes(weekTotal),
                fontSize = DesignTokens.Type.label,
                fontWeight = FontWeight.Medium,
                color = PrismaTheme.colors.prismTeal
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp),
            horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s8),
            verticalAlignment = Alignment.Bottom
        ) {
            bars.forEach { (label, bytes, isToday) ->
                val fraction = if (maxBytes > 0L) (bytes.toFloat() / maxBytes.toFloat()).coerceIn(0f, 1f) else 0f
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height((48.dp * fraction).coerceAtLeast(if (bytes > 0L) 4.dp else 2.dp))
                            .clip(DesignTokens.Radius.chipShape)
                            .background(
                                when {
                                    bytes <= 0L -> PrismaTheme.colors.surfaceHover
                                    isToday -> PrismaTheme.colors.prismTeal
                                    else -> PrismaTheme.colors.prismMint
                                }
                            )
                    )
                    Spacer(modifier = Modifier.height(DesignTokens.Spacing.s4))
                    Text(
                        text = label,
                        fontSize = DesignTokens.Type.label,
                        color = if (isToday) PrismaTheme.colors.textPrimary else PrismaTheme.colors.textMuted
                    )
                }
            }
        }
    }
}

@Composable
fun HistoryRecordCard(record: CleaningRecordEntity, onDelete: (() -> Unit)? = null) {
    val dateFormat = remember { SimpleDateFormat("MMM dd, yyyy • HH:mm", Locale.getDefault()) }
    SleekCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = record.operationType,
                        fontSize = DesignTokens.Type.body,
                        fontWeight = FontWeight.Medium,
                        color = PrismaTheme.colors.textPrimary
                    )
                    Spacer(modifier = Modifier.width(DesignTokens.Spacing.s8))
                    Box(
                        modifier = Modifier
                            .clip(DesignTokens.Radius.chipShape)
                            .background(PrismaTheme.colors.surfaceSubtle)
                            .border(
                                1.dp,
                                if (record.isSuccess) PrismaTheme.colors.prismMint else PrismaTheme.colors.prismCoral,
                                DesignTokens.Radius.chipShape
                            )
                            .padding(horizontal = DesignTokens.Spacing.s8, vertical = DesignTokens.Spacing.s4)
                    ) {
                        Text(
                            text = if (record.isSuccess) "Success" else "Partial",
                            color = if (record.isSuccess) PrismaTheme.colors.prismMint else PrismaTheme.colors.prismCoral,
                            fontSize = DesignTokens.Type.label,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                Spacer(modifier = Modifier.height(DesignTokens.Spacing.s4))
                Text(
                    text = "${record.fileCount} items • ${record.details}",
                    fontSize = DesignTokens.Type.label,
                    color = PrismaTheme.colors.textSecondary
                )
                Text(
                    text = dateFormat.format(Date(record.timestamp)),
                    fontSize = DesignTokens.Type.label,
                    color = PrismaTheme.colors.textSecondary
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "+${StorageUtils.formatBytes(record.bytesFreed)}",
                    fontSize = DesignTokens.Type.title,
                    fontWeight = FontWeight.Medium,
                    color = PrismaTheme.colors.prismMint
                )
                if (onDelete != null) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(DesignTokens.TouchTarget.minSize)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete log entry",
                            tint = PrismaTheme.colors.textMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
