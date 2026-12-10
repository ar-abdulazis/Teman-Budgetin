package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SyncProblem
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.SyncConflictItem
import com.example.model.SyncStateStatus
import com.example.ui.components.CloudFeedbackBanner
import com.example.ui.components.DataSourceModePill
import com.example.ui.components.SoftNeumorphicCard
import com.example.ui.components.SoftNeumorphicInset
import com.example.ui.components.SyncStatusPill
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.TabularAmountMedium
import com.example.viewmodel.MainUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ModeSinkronisasiScreen(
    uiState: MainUiState,
    onBack: () -> Unit,
    onToggleDemoMode: (Boolean) -> Unit,
    onResetDemoData: () -> Unit,
    onSyncNow: () -> Unit,
    onRetryItem: (String) -> Unit,
    onOpenConflict: (SyncConflictItem) -> Unit,
    onSwitchToAuthScreen: () -> Unit,
    onClearLocalData: () -> Unit,
    onDismissMessages: () -> Unit,
    modifier: Modifier = Modifier
) {
    val finColors = LocalFinanceColors.current
    val profile = uiState.userProfile
    var selectedFilter by remember { mutableStateOf<SyncStateStatus?>(null) }
    var showConfirmClearLocal by remember { mutableStateOf(false) }

    val timeFormatter = remember {
        SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.forLanguageTag("id-ID"))
    }
    val filteredItems = remember(uiState.syncStatusItems, selectedFilter) {
        if (selectedFilter == null) uiState.syncStatusItems
        else uiState.syncStatusItems.filter { it.status == selectedFilter }
    }
    val uncertainCount = remember(uiState.syncStatusItems) {
        uiState.syncStatusItems.count { it.status == SyncStateStatus.UNCERTAIN }
    }
    val isVerifiedSynced = !uiState.isDemoMode &&
        !uiState.isOfflineMode &&
        profile.syncStatus == SyncStateStatus.SYNCED &&
        profile.pendingSyncCount == 0 &&
        profile.failedCount == 0 &&
        profile.conflictCount == 0

    if (showConfirmClearLocal) {
        AlertDialog(
            onDismissRequest = { showConfirmClearLocal = false },
            title = {
                Text(if (uiState.isOfflineMode) "Hapus Semua Catatan Lokal?" else "Hapus Semua Catatan Cloud?")
            },
            text = {
                Text(
                    if (uiState.isOfflineMode) {
                        "Seluruh transaksi, anggaran, utang, target dana, dan daftar belanja di Profil Offline Lokal perangkat ini akan dihapus. Data Mode Demo tidak terpengaruh."
                    } else {
                        "Seluruh transaksi, anggaran, utang, target dana, dan daftar belanja pribadi di akun Anda akan dihapus dari Cloud Firestore & cache lokal. Data Mode Demo tidak terpengaruh."
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearLocalData()
                        showConfirmClearLocal = false
                    },
                    modifier = Modifier.testTag("mode_sync_confirm_clear_data")
                ) {
                    Text("Hapus Permanen", color = finColors.expense, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmClearLocal = false }) {
                    Text("Batal")
                }
            }
        )
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("mode_sinkronisasi_screen"),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Mode & Sinkronisasi",
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (uiState.isDemoMode) "Mode Demo aktif" else if (uiState.isOfflineMode) "Mode Offline Lokal" else "Akun Cloud",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("btn_mode_sync_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Kembali"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (uiState.cloudStatusMessage != null || uiState.cloudErrorMessage != null) {
                    item {
                        CloudFeedbackBanner(
                            errorMessage = uiState.cloudErrorMessage,
                            statusMessage = uiState.cloudStatusMessage,
                            onDismiss = onDismissMessages,
                            onRetry = if (!uiState.isDemoMode && !uiState.isOfflineMode && uiState.isDeviceOnline) {
                                onSyncNow
                            } else {
                                null
                            }
                        )
                    }
                }

                // 1. Mode Aplikasi Card
                item {
                    SoftNeumorphicCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mode_sync_demo_card")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Science,
                                        contentDescription = null,
                                        tint = if (uiState.isDemoMode) finColors.warning else MaterialTheme.colorScheme.primary
                                    )
                                    Column {
                                        Text(
                                            text = "Mode Demo (Data Contoh)",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = when {
                                                uiState.isDemoMode -> "Sedang memakai data contoh terpisah. Tidak mengubah catatan asli atau cloud Anda."
                                                uiState.isOfflineMode -> "Sedang memakai penyimpanan lokal Room/SQLite pada perangkat ini."
                                                else -> "Sedang memakai catatan akun Anda di ${uiState.currentUserEmail ?: uiState.currentUserDisplayName}."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Switch(
                                    checked = uiState.isDemoMode,
                                    onCheckedChange = onToggleDemoMode,
                                    modifier = Modifier.testTag("mode_sync_switch_demo")
                                )
                            }

                            DataSourceModePill(
                                isDemoMode = uiState.isDemoMode,
                                isOfflineMode = uiState.isOfflineMode,
                                isDeviceOnline = uiState.isDeviceOnline
                            )

                            SoftNeumorphicInset(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 12.dp,
                                contentPadding = PaddingValues(12.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "Arti Setiap Mode",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "• Mode Demo (D): Menampilkan data contoh untuk simulasi tanpa mengubah catatan asli atau mengunggah ke cloud.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "• Mode Offline Lokal: Catatan disimpan hanya di database SQLite/Room perangkat ini.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "• Mode Cloud Akun (S): Catatan disimpan di perangkat dan disinkronkan ke Cloud Firestore milik UID Anda.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            if (uiState.isDemoMode) {
                                Button(
                                    onClick = onResetDemoData,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("mode_sync_reset_demo")
                                ) {
                                    Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = "Muat Ulang Data Contoh Demo",
                                        modifier = Modifier.padding(start = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Ringkasan Sinkronisasi Card
                item {
                    val statusIcon = when {
                        uiState.isOfflineMode -> Icons.Outlined.CloudOff
                        profile.conflictCount > 0 || profile.failedCount > 0 -> Icons.Outlined.SyncProblem
                        isVerifiedSynced -> Icons.Outlined.CloudDone
                        else -> Icons.Outlined.CloudSync
                    }
                    val statusTint = when {
                        uiState.isOfflineMode -> MaterialTheme.colorScheme.onSurfaceVariant
                        profile.conflictCount > 0 || profile.failedCount > 0 -> finColors.expense
                        isVerifiedSynced -> finColors.income
                        else -> finColors.warning
                    }

                    SoftNeumorphicCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mode_sync_status_summary_card")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f, fill = false).padding(end = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = statusIcon,
                                        contentDescription = null,
                                        tint = statusTint,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "Status Sinkronisasi",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = when {
                                                uiState.isDemoMode -> "Mode Demo tidak disinkronkan ke Cloud."
                                                uiState.isOfflineMode -> "Profil Offline Lokal • Data tersimpan hanya di perangkat ini."
                                                !uiState.isDeviceOnline -> "Perangkat sedang offline • Perubahan antre sinkronisasi."
                                                profile.syncStatus == SyncStateStatus.UNCERTAIN ->
                                                    "Status sinkronisasi belum dapat dipastikan. Ketuk Sinkronkan Sekarang untuk verifikasi."
                                                isVerifiedSynced && profile.lastSyncedAtMillis != null ->
                                                    "Terverifikasi tersinkron: ${timeFormatter.format(Date(profile.lastSyncedAtMillis))}"
                                                profile.lastSyncedAtMillis != null ->
                                                    "Sinkronisasi terakhir: ${timeFormatter.format(Date(profile.lastSyncedAtMillis))}"
                                                else -> "Belum ada verifikasi sinkronisasi cloud."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                SyncStatusPill(
                                    status = profile.syncStatus,
                                    pendingCount = profile.pendingSyncCount,
                                    failedCount = profile.failedCount,
                                    conflictCount = profile.conflictCount
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SyncMetricTile(
                                    label = "Tersinkron",
                                    count = profile.syncedCount,
                                    color = finColors.income,
                                    modifier = Modifier.weight(1f)
                                )
                                SyncMetricTile(
                                    label = "Menunggu",
                                    count = profile.pendingSyncCount,
                                    color = finColors.warning,
                                    modifier = Modifier.weight(1f)
                                )
                                SyncMetricTile(
                                    label = "Gagal",
                                    count = profile.failedCount + profile.conflictCount,
                                    color = finColors.expense,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            if (profile.lastSafetyBackupLabel != null) {
                                SoftNeumorphicInset(
                                    modifier = Modifier.fillMaxWidth(),
                                    cornerRadius = 12.dp,
                                    contentPadding = PaddingValues(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Shield,
                                            contentDescription = null,
                                            tint = finColors.income,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Cadangan keamanan internal terakhir: ${profile.lastSafetyBackupLabel}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }

                            if (!uiState.isDemoMode) {
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (uiState.isOfflineMode) {
                                        Button(
                                            onClick = onSwitchToAuthScreen,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .widthIn(min = 180.dp)
                                                .heightIn(min = 48.dp)
                                                .testTag("mode_sync_btn_auth")
                                        ) {
                                            Text("Masuk / Hubungkan Akun Cloud")
                                        }
                                    } else {
                                        Button(
                                            onClick = onSyncNow,
                                            enabled = !uiState.isSyncingNow && uiState.isDeviceOnline,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .widthIn(min = 180.dp)
                                                .heightIn(min = 48.dp)
                                                .testTag("mode_sync_btn_sync_now")
                                        ) {
                                            if (uiState.isSyncingNow) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(16.dp),
                                                    strokeWidth = 2.dp,
                                                    color = MaterialTheme.colorScheme.onPrimary
                                                )
                                            } else {
                                                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                            }
                                            Text(
                                                text = when {
                                                    uiState.isSyncingNow -> "Menyinkronkan..."
                                                    !uiState.isDeviceOnline -> "Menunggu Koneksi Internet"
                                                    profile.failedCount > 0 -> "Coba Lagi Semua"
                                                    else -> "Sinkronkan Sekarang"
                                                },
                                                modifier = Modifier.padding(start = 6.dp)
                                            )
                                        }
                                    }

                                    if (uiState.syncConflicts.isNotEmpty()) {
                                        OutlinedButton(
                                            onClick = { onOpenConflict(uiState.syncConflicts.first()) },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("mode_sync_btn_conflicts")
                                        ) {
                                            Text("Tinjau Konflik (${uiState.syncConflicts.size})")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Filter Status Item Sinkronisasi
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Rincian Status Item (${uiState.syncStatusItems.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ModeSyncFilterChip(
                                label = "Semua (${uiState.syncStatusItems.size})",
                                selected = selectedFilter == null,
                                onClick = { selectedFilter = null },
                                testTag = "mode_sync_filter_all"
                            )
                            if (profile.conflictCount > 0) {
                                ModeSyncFilterChip(
                                    label = "Konflik (${profile.conflictCount})",
                                    selected = selectedFilter == SyncStateStatus.CONFLICT,
                                    onClick = { selectedFilter = SyncStateStatus.CONFLICT },
                                    testTag = "mode_sync_filter_conflict"
                                )
                            }
                            if (profile.failedCount > 0) {
                                ModeSyncFilterChip(
                                    label = "Gagal (${profile.failedCount})",
                                    selected = selectedFilter == SyncStateStatus.FAILED,
                                    onClick = { selectedFilter = SyncStateStatus.FAILED },
                                    testTag = "mode_sync_filter_failed"
                                )
                            }
                            if (profile.pendingSyncCount > 0) {
                                ModeSyncFilterChip(
                                    label = "Menunggu (${profile.pendingSyncCount})",
                                    selected = selectedFilter == SyncStateStatus.PENDING_SYNC,
                                    onClick = { selectedFilter = SyncStateStatus.PENDING_SYNC },
                                    testTag = "mode_sync_filter_pending"
                                )
                            }
                            if (uncertainCount > 0) {
                                ModeSyncFilterChip(
                                    label = "Belum Pasti ($uncertainCount)",
                                    selected = selectedFilter == SyncStateStatus.UNCERTAIN,
                                    onClick = { selectedFilter = SyncStateStatus.UNCERTAIN },
                                    testTag = "mode_sync_filter_uncertain"
                                )
                            }
                            if (profile.deviceOnlyCount > 0) {
                                ModeSyncFilterChip(
                                    label = "Di Perangkat (${profile.deviceOnlyCount})",
                                    selected = selectedFilter == SyncStateStatus.DEVICE_ONLY,
                                    onClick = { selectedFilter = SyncStateStatus.DEVICE_ONLY },
                                    testTag = "mode_sync_filter_device"
                                )
                            }
                            if (profile.syncedCount > 0) {
                                ModeSyncFilterChip(
                                    label = "Tersinkron (${profile.syncedCount})",
                                    selected = selectedFilter == SyncStateStatus.SYNCED,
                                    onClick = { selectedFilter = SyncStateStatus.SYNCED },
                                    testTag = "mode_sync_filter_synced"
                                )
                            }
                        }
                    }
                }

                if (filteredItems.isEmpty()) {
                    item {
                        SoftNeumorphicInset(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 14.dp,
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            Text(
                                text = if (uiState.isDemoMode) {
                                    "Mode Demo aktif. Item contoh tidak disinkronkan ke cloud."
                                } else {
                                    "Tidak ada catatan pada filter status sinkronisasi ini."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(filteredItems, key = { it.entityKey }) { item ->
                        SoftNeumorphicCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("mode_sync_item_${item.entityKey}"),
                            cornerRadius = 14.dp,
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f, fill = false)
                                            .padding(end = 8.dp)
                                    ) {
                                        Text(
                                            text = "${item.entityTypeLabel} • ${item.title}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (item.subtitle.isNotBlank()) {
                                            Text(
                                                text = item.subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    SyncStatusPill(status = item.status)
                                }

                                if (item.failureReason != null) {
                                    Text(
                                        text = item.failureReason,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (item.status == SyncStateStatus.FAILED || item.status == SyncStateStatus.CONFLICT) {
                                            finColors.expense
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }

                                if (item.status == SyncStateStatus.CONFLICT) {
                                    val conflict = uiState.syncConflicts.firstOrNull {
                                        it.entityType == item.entityType && it.entityId == item.entityId
                                    }
                                    if (conflict != null) {
                                        Button(
                                            onClick = { onOpenConflict(conflict) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = finColors.expense,
                                                contentColor = MaterialTheme.colorScheme.onError
                                            ),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                        ) {
                                            Text("Tinjau Perbedaan & Pilih Versi")
                                        }
                                    }
                                } else if (item.canRetry) {
                                    OutlinedButton(
                                        onClick = { onRetryItem(item.entityKey) },
                                        enabled = !uiState.isSyncingNow && uiState.isDeviceOnline,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = if (uiState.isDeviceOnline) "Coba Sinkronkan Ulang" else "Menunggu Internet",
                                            modifier = Modifier.padding(start = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Penghapusan Catatan Real (terpisah & butuh konfirmasi)
                if (!uiState.isDemoMode) {
                    item {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    }
                    item {
                        SoftNeumorphicCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "Pengelolaan Data Penyimpanan",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Tindakan ini hanya menghapus data catatan keuangan pada profil aktif setelah konfirmasi. Mode Demo tidak terpengaruh.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedButton(
                                    onClick = { showConfirmClearLocal = true },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = finColors.expense),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("mode_sync_btn_clear_data")
                                ) {
                                    Icon(Icons.Outlined.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = if (uiState.isOfflineMode) "Hapus Semua Catatan Lokal" else "Hapus Semua Catatan Cloud",
                                        modifier = Modifier.padding(start = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun SyncMetricTile(
    label: String,
    count: Int,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    SoftNeumorphicInset(
        modifier = modifier,
        cornerRadius = 12.dp,
        contentPadding = PaddingValues(10.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = count.toString(),
                style = TabularAmountMedium,
                color = color
            )
        }
    }
}

@Composable
private fun ModeSyncFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val finColors = LocalFinanceColors.current
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) MaterialTheme.colorScheme.primary else finColors.sunkenSurface)
            .border(
                width = 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
        )
    }
}
