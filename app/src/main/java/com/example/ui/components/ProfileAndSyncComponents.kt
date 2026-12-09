package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SyncProblem
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.LocalDataMergeSummary
import com.example.model.SyncConflictAction
import com.example.model.SyncConflictItem
import com.example.model.SyncEntityStatusItem
import com.example.model.SyncStateStatus
import com.example.model.UserProfileState
import com.example.ui.theme.LocalFinanceColors
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object AvatarStorageHelper {
    fun persistAvatarFromPicker(context: Context, uri: Uri): String? {
        return runCatching {
            val dir = File(context.filesDir, "avatars").apply { mkdirs() }
            val outFile = File(dir, "profile_avatar_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                val decoded = BitmapFactory.decodeStream(input) ?: return null
                FileOutputStream(outFile).use { fos ->
                    decoded.compress(Bitmap.CompressFormat.JPEG, 86, fos)
                }
            }
            if (outFile.exists() && outFile.length() > 0L) outFile.absolutePath else null
        }.getOrNull()
    }

    fun loadImageBitmap(context: Context, photoPathOrUri: String?): ImageBitmap? {
        if (photoPathOrUri.isNullOrBlank()) return null
        return runCatching {
            if (photoPathOrUri.startsWith("/")) {
                val file = File(photoPathOrUri)
                if (file.exists()) {
                    BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
                } else null
            } else if (photoPathOrUri.startsWith("content://") || photoPathOrUri.startsWith("file://")) {
                context.contentResolver.openInputStream(Uri.parse(photoPathOrUri))?.use { stream ->
                    BitmapFactory.decodeStream(stream)?.asImageBitmap()
                }
            } else {
                null
            }
        }.getOrNull()
    }
}

@Composable
fun ProfileAvatarView(
    displayName: String,
    photoUri: String?,
    size: Dp = 40.dp,
    onClick: (() -> Unit)? = null,
    contentDescriptionLabel: String = "Profil",
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val bitmap = remember(photoUri) {
        AvatarStorageHelper.loadImageBitmap(context, photoUri)
    }
    val initials = remember(displayName) {
        val parts = displayName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        when {
            parts.size >= 2 -> "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
            parts.size == 1 -> parts[0].take(2).uppercase()
            else -> "TB"
        }
    }

    val clickableModifier = if (onClick != null) {
        Modifier
            .size(maxOf(size, 48.dp))
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = contentDescriptionLabel }
    } else {
        Modifier
            .size(size)
            .semantics { contentDescription = contentDescriptionLabel }
    }

    Box(
        modifier = modifier.then(clickableModifier),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer)
                .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = contentDescriptionLabel,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = initials,
                    style = if (size >= 56.dp) MaterialTheme.typography.titleLarge else MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun CompactDemoModeBadgeButton(
    isDemoMode: Boolean,
    isOfflineMode: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val finColors = LocalFinanceColors.current
    val bgColor = when {
        isDemoMode -> finColors.warningContainer
        isOfflineMode -> MaterialTheme.colorScheme.surfaceVariant
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val fgColor = when {
        isDemoMode -> finColors.warning
        isOfflineMode -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.primary
    }
    val borderColor = if (isDemoMode) fgColor.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline
    val desc = when {
        isDemoMode -> "Mode Demo aktif. Ketuk untuk detail mode dan sinkronisasi."
        isOfflineMode -> "Mode Offline perangkat aktif. Ketuk untuk detail mode dan sinkronisasi."
        else -> "Mode Data Akun aktif. Ketuk untuk detail mode dan sinkronisasi."
    }

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = desc }
            .testTag("compact_demo_badge"),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(bgColor)
                .border(1.dp, borderColor, RoundedCornerShape(10.dp))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = if (isDemoMode) Icons.Outlined.Science else Icons.Outlined.PhoneAndroid,
                contentDescription = null,
                tint = fgColor,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "D",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = fgColor
            )
        }
    }
}

@Composable
fun CompactSyncBadgeButton(
    status: SyncStateStatus,
    pendingCount: Int = 0,
    failedCount: Int = 0,
    conflictCount: Int = 0,
    isOfflineMode: Boolean = false,
    isDeviceOnline: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val finColors = LocalFinanceColors.current
    val effectiveStatus = when {
        conflictCount > 0 -> SyncStateStatus.CONFLICT
        failedCount > 0 && status != SyncStateStatus.DEMO -> SyncStateStatus.FAILED
        pendingCount > 0 && status != SyncStateStatus.DEMO -> SyncStateStatus.PENDING_SYNC
        else -> status
    }

    val (bgColor, fgColor, icon) = when {
        isOfflineMode -> Triple(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            Icons.Outlined.CloudOff
        )
        effectiveStatus == SyncStateStatus.CONFLICT || effectiveStatus == SyncStateStatus.FAILED -> Triple(
            finColors.expenseContainer,
            finColors.expense,
            Icons.Outlined.SyncProblem
        )
        effectiveStatus == SyncStateStatus.PENDING_SYNC || !isDeviceOnline -> Triple(
            finColors.warningContainer,
            finColors.warning,
            Icons.Outlined.CloudSync
        )
        effectiveStatus == SyncStateStatus.DEMO -> Triple(
            finColors.warningContainer,
            finColors.warning,
            Icons.Outlined.CloudSync
        )
        effectiveStatus == SyncStateStatus.SYNCED -> Triple(
            finColors.incomeContainer,
            finColors.income,
            Icons.Outlined.CloudDone
        )
        else -> Triple(
            finColors.infoContainer,
            finColors.info,
            Icons.Outlined.CloudSync
        )
    }
    val desc = "Status sinkronisasi: ${effectiveStatus.label}. Ketuk untuk membuka pusat mode dan sinkronisasi."

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = desc }
            .testTag("compact_sync_badge"),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(bgColor)
                .border(1.dp, fgColor.copy(alpha = 0.38f), RoundedCornerShape(10.dp))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fgColor,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "S",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = fgColor
            )
        }
    }
}

@Composable
fun SyncStatusPill(
    status: SyncStateStatus,
    pendingCount: Int = 0,
    failedCount: Int = 0,
    conflictCount: Int = 0,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val finColors = LocalFinanceColors.current
    val effectiveStatus = when {
        conflictCount > 0 -> SyncStateStatus.CONFLICT
        failedCount > 0 && status != SyncStateStatus.DEMO -> SyncStateStatus.FAILED
        pendingCount > 0 && status != SyncStateStatus.DEMO -> SyncStateStatus.PENDING_SYNC
        else -> status
    }

    val (bgColor, fgColor, icon) = when (effectiveStatus) {
        SyncStateStatus.CONFLICT -> Triple(
            finColors.expense.copy(alpha = 0.14f),
            finColors.expense,
            Icons.Outlined.SyncProblem
        )
        SyncStateStatus.FAILED -> Triple(
            finColors.expense.copy(alpha = 0.14f),
            finColors.expense,
            Icons.Outlined.ErrorOutline
        )
        SyncStateStatus.DEMO -> Triple(
            finColors.warning.copy(alpha = 0.16f),
            finColors.warning,
            Icons.Outlined.Science
        )
        SyncStateStatus.PENDING_SYNC -> Triple(
            finColors.warning.copy(alpha = 0.16f),
            finColors.warning,
            Icons.Outlined.CloudSync
        )
        SyncStateStatus.DEVICE_ONLY -> Triple(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            Icons.Outlined.PhoneAndroid
        )
        SyncStateStatus.UNCERTAIN -> Triple(
            finColors.infoContainer,
            finColors.info,
            Icons.AutoMirrored.Outlined.HelpOutline
        )
        SyncStateStatus.SYNCED -> Triple(
            finColors.income.copy(alpha = 0.15f),
            finColors.income,
            Icons.Outlined.CloudDone
        )
    }

    val labelText = when {
        effectiveStatus == SyncStateStatus.CONFLICT && conflictCount > 0 -> "Perlu penyesuaian ($conflictCount)"
        effectiveStatus == SyncStateStatus.FAILED && failedCount > 0 -> "Gagal disinkronkan ($failedCount)"
        effectiveStatus == SyncStateStatus.PENDING_SYNC && pendingCount > 0 -> "Menunggu sinkronisasi ($pendingCount)"
        else -> effectiveStatus.label
    }

    Box(
        modifier = modifier
            .then(
                if (onClick != null) {
                    Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(role = Role.Button, onClick = onClick)
                        .semantics { contentDescription = "Status sinkronisasi: $labelText. Ketuk untuk lihat detail." }
                } else {
                    Modifier.semantics { contentDescription = "Status sinkronisasi: $labelText" }
                }
            )
            .testTag("sync_status_pill"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = bgColor
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = labelText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = fgColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SyncStatusCenterSheet(
    profile: UserProfileState,
    isOfflineMode: Boolean,
    isDeviceOnline: Boolean,
    isDemoMode: Boolean,
    isSyncingNow: Boolean,
    items: List<SyncEntityStatusItem>,
    conflicts: List<SyncConflictItem>,
    onRetryItem: (String) -> Unit,
    onRetryAll: () -> Unit,
    onOpenConflict: (SyncConflictItem) -> Unit,
    onOpenAuth: () -> Unit,
    onDismiss: () -> Unit
) {
    val finColors = LocalFinanceColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedFilter by remember { mutableStateOf<SyncStateStatus?>(null) }

    val filteredItems = remember(items, selectedFilter) {
        if (selectedFilter == null) items else items.filter { it.status == selectedFilter }
    }
    val timeFormatter = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.forLanguageTag("id-ID")) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.testTag("sync_status_center_sheet")
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "Detail Status Sinkronisasi",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = when {
                                isDemoMode -> "Mode Demo tidak disinkronkan ke cloud."
                                isOfflineMode -> "Profil Offline Lokal • Semua data hanya di perangkat ini."
                                !isDeviceOnline -> "Perangkat offline • Perubahan menunggu koneksi internet."
                                profile.syncStatus == SyncStateStatus.UNCERTAIN ->
                                    "Status sinkronisasi belum dapat dipastikan. Lakukan sinkronisasi manual saat terhubung."
                                profile.lastSyncedAtMillis != null ->
                                    "Terakhir tersinkron: ${timeFormatter.format(Date(profile.lastSyncedAtMillis))}"
                                else -> "Belum ada sinkronisasi cloud tercatat."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    SyncStatusPill(
                        status = profile.syncStatus,
                        pendingCount = profile.pendingSyncCount,
                        failedCount = profile.failedCount,
                        conflictCount = profile.conflictCount
                    )
                }
            }

            // Summary counts (using icon + text labels)
            item {
                val uncertainCount = remember(items) { items.count { it.status == SyncStateStatus.UNCERTAIN } }
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SyncFilterChip(
                        label = "Semua (${items.size})",
                        selected = selectedFilter == null,
                        onClick = { selectedFilter = null },
                        testTag = "sync_filter_all"
                    )
                    if (profile.conflictCount > 0) {
                        SyncFilterChip(
                            label = "Perlu penyesuaian (${profile.conflictCount})",
                            selected = selectedFilter == SyncStateStatus.CONFLICT,
                            onClick = { selectedFilter = SyncStateStatus.CONFLICT },
                            testTag = "sync_filter_conflict"
                        )
                    }
                    if (profile.failedCount > 0) {
                        SyncFilterChip(
                            label = "Gagal (${profile.failedCount})",
                            selected = selectedFilter == SyncStateStatus.FAILED,
                            onClick = { selectedFilter = SyncStateStatus.FAILED },
                            testTag = "sync_filter_failed"
                        )
                    }
                    if (profile.pendingSyncCount > 0) {
                        SyncFilterChip(
                            label = "Menunggu (${profile.pendingSyncCount})",
                            selected = selectedFilter == SyncStateStatus.PENDING_SYNC,
                            onClick = { selectedFilter = SyncStateStatus.PENDING_SYNC },
                            testTag = "sync_filter_pending"
                        )
                    }
                    if (uncertainCount > 0) {
                        SyncFilterChip(
                            label = "Belum pasti ($uncertainCount)",
                            selected = selectedFilter == SyncStateStatus.UNCERTAIN,
                            onClick = { selectedFilter = SyncStateStatus.UNCERTAIN },
                            testTag = "sync_filter_uncertain"
                        )
                    }
                    if (profile.deviceOnlyCount > 0) {
                        SyncFilterChip(
                            label = "Di perangkat (${profile.deviceOnlyCount})",
                            selected = selectedFilter == SyncStateStatus.DEVICE_ONLY,
                            onClick = { selectedFilter = SyncStateStatus.DEVICE_ONLY },
                            testTag = "sync_filter_device"
                        )
                    }
                    if (profile.syncedCount > 0) {
                        SyncFilterChip(
                            label = "Tersinkron (${profile.syncedCount})",
                            selected = selectedFilter == SyncStateStatus.SYNCED,
                            onClick = { selectedFilter = SyncStateStatus.SYNCED },
                            testTag = "sync_filter_synced"
                        )
                    }
                }
            }

            if (profile.lastSafetyBackupLabel != null) {
                item {
                    SoftNeumorphicInset(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 12.dp,
                        contentPadding = PaddingValues(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.Shield, contentDescription = null, tint = finColors.income, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Cadangan keamanan lokal otomatis terakhir: ${profile.lastSafetyBackupLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            if (!isDemoMode) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isOfflineMode) {
                            Button(
                                onClick = {
                                    onDismiss()
                                    onOpenAuth()
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("btn_sync_sheet_auth")
                            ) {
                                Text("Masuk / Hubungkan Akun Cloud")
                            }
                        } else {
                            Button(
                                onClick = onRetryAll,
                                enabled = !isSyncingNow && isDeviceOnline,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("btn_sync_sheet_retry_all")
                            ) {
                                if (isSyncingNow) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                } else {
                                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                                Text(
                                    text = when {
                                        isSyncingNow -> "Menyinkronkan..."
                                        !isDeviceOnline -> "Menunggu Koneksi Internet"
                                        profile.failedCount > 0 -> "Coba Lagi Semua"
                                        else -> "Sinkronkan Sekarang"
                                    },
                                    modifier = Modifier.padding(start = 6.dp)
                                )
                            }
                        }
                        if (conflicts.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { onOpenConflict(conflicts.first()) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("btn_sync_sheet_open_conflict")
                            ) {
                                Text("Tinjau (${conflicts.size})")
                            }
                        }
                    }
                }
            }

            item {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            }

            if (filteredItems.isEmpty()) {
                item {
                    SoftNeumorphicInset(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 12.dp,
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Text(
                            text = if (isDemoMode) {
                                "Anda sedang melihat Mode Demo. Data contoh tidak diunggah ke cloud."
                            } else {
                                "Tidak ada catatan pada filter status ini."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(filteredItems, key = { it.entityKey }) { item ->
                        SoftNeumorphicInset(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sync_item_${item.entityKey}"),
                            cornerRadius = 12.dp,
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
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
                                    val matchingConflict = conflicts.firstOrNull {
                                        it.entityType == item.entityType && it.entityId == item.entityId
                                    }
                                    if (matchingConflict != null) {
                                        Button(
                                            onClick = { onOpenConflict(matchingConflict) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = finColors.expense,
                                                contentColor = MaterialTheme.colorScheme.onError
                                            ),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("btn_sync_item_conflict_${item.entityId}")
                                        ) {
                                            Text("Tinjau Perbedaan & Pilih Versi")
                                        }
                                    }
                                } else if (item.canRetry) {
                                    OutlinedButton(
                                        onClick = { onRetryItem(item.entityKey) },
                                        enabled = !isSyncingNow && isDeviceOnline,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("btn_sync_item_retry_${item.entityId}")
                                    ) {
                                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = if (isDeviceOnline) "Coba Sinkronkan Ulang" else "Menunggu Internet",
                                            modifier = Modifier.padding(start = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
            }
        }
    }
}

@Composable
private fun SyncFilterChip(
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

@Composable
fun LocalMergePromptDialog(
    summary: LocalDataMergeSummary,
    onMergeToCloud: () -> Unit,
    onKeepLocalOnly: () -> Unit
) {
    AlertDialog(
        onDismissRequest = {},
        title = { Text("Data Offline Ditemukan") },
        text = {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Terdapat ${summary.totalCount} catatan keuangan di Profil Lokal perangkat ini " +
                        "(${summary.transactionCount} transaksi, ${summary.budgetCount} anggaran, " +
                        "${summary.debtCount} utang/piutang, ${summary.goalCount} target dana, ${summary.shoppingCount} belanja).",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "Pilih cara mengelola data lokal ini setelah masuk ke akun cloud. Duplikat identik dilewati otomatis dan perbedaan data akan meminta pilihan Anda.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onMergeToCloud,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("btn_merge_local_to_cloud")
            ) {
                Text("Gabungkan ke Akun")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onKeepLocalOnly,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("btn_keep_local_only")
            ) {
                Text("Tetap Lokal")
            }
        }
    )
}

@Composable
fun SyncConflictResolutionDialog(
    conflict: SyncConflictItem,
    totalConflicts: Int = 1,
    conflictIndex: Int = 1,
    onResolve: (SyncConflictAction) -> Unit,
    onDismiss: () -> Unit
) {
    val finColors = LocalFinanceColors.current
    var pendingOverwriteAction by remember(conflict) { mutableStateOf<SyncConflictAction?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Perlu Penyesuaian Data")
                Text(
                    text = "${conflict.entityTypeLabel} • Item $conflictIndex dari $totalConflicts",
                    style = MaterialTheme.typography.labelSmall,
                    color = finColors.warning
                )
            }
        },
        text = {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val showSideBySide = maxWidth >= 460.dp
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .imePadding(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = conflict.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Terdapat perbedaan antara catatan di perangkat dan catatan online. Aplikasi tidak akan menimpa data secara diam-diam.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (showSideBySide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ConflictVersionBox(
                                title = "Versi Perangkat",
                                summary = conflict.localSummary,
                                accentColor = finColors.warning,
                                modifier = Modifier.weight(1f)
                            )
                            ConflictVersionBox(
                                title = "Versi Online",
                                summary = conflict.cloudSummary,
                                accentColor = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        ConflictVersionBox(
                            title = "Versi Perangkat",
                            summary = conflict.localSummary,
                            accentColor = finColors.warning,
                            modifier = Modifier.fillMaxWidth()
                        )
                        ConflictVersionBox(
                            title = "Versi Online",
                            summary = conflict.cloudSummary,
                            accentColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    val confirmAction = pendingOverwriteAction
                    if (confirmAction != null) {
                        SoftNeumorphicInset(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("conflict_confirm_impact_box"),
                            cornerRadius = 12.dp,
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = finColors.expense, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = "Konfirmasi Dampak Penggantian",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = finColors.expense,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = if (confirmAction == SyncConflictAction.USE_LOCAL) {
                                        "Dampak: Versi Online akan diganti dengan Versi Perangkat. Sebelum menimpa, salinan cadangan JSON aman akan otomatis disimpan di penyimpanan internal perangkat."
                                    } else {
                                        "Dampak: Versi Perangkat akan diganti dengan Versi Online. Sebelum menimpa, salinan cadangan JSON aman akan otomatis disimpan di penyimpanan internal perangkat."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Button(
                                    onClick = { onResolve(confirmAction) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = finColors.expense,
                                        contentColor = MaterialTheme.colorScheme.onError
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("btn_conflict_confirm_overwrite")
                                ) {
                                    Text("Simpan Cadangan & Terapkan")
                                }
                                TextButton(
                                    onClick = { pendingOverwriteAction = null },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("btn_conflict_cancel_overwrite")
                                ) {
                                    Text("Kembali ke Pilihan")
                                }
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { pendingOverwriteAction = SyncConflictAction.USE_LOCAL },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("btn_conflict_use_local")
                            ) {
                                Text("Pertahankan Versi Perangkat")
                            }
                            OutlinedButton(
                                onClick = { pendingOverwriteAction = SyncConflictAction.USE_CLOUD },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("btn_conflict_use_cloud")
                            ) {
                                Text("Pertahankan Versi Online")
                            }
                            if (conflict.entityType != "BUDGET") {
                                OutlinedButton(
                                    onClick = { onResolve(SyncConflictAction.KEEP_BOTH) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("btn_conflict_keep_both")
                                ) {
                                    Text("Simpan Keduanya / Tinjau Manual")
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Nanti Saja")
            }
        }
    )
}

@Composable
private fun ConflictVersionBox(
    title: String,
    summary: String,
    accentColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    SoftNeumorphicInset(
        modifier = modifier,
        cornerRadius = 12.dp,
        contentPadding = PaddingValues(10.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = accentColor
            )
            Text(
                text = summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

