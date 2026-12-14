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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.FamilyRestroom
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Summarize
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.calculation.RupiahFormatter
import com.example.model.FamilyInvitationStatus
import com.example.model.ThemePreference
import com.example.ui.components.CompactDemoModeBadgeButton
import com.example.ui.components.CompactSyncBadgeButton
import com.example.ui.components.DataModeBanner
import com.example.ui.components.DataSourceModePill
import com.example.ui.components.ProfileAvatarView
import com.example.ui.components.SoftNeumorphicCard
import com.example.ui.components.SoftNeumorphicInset
import com.example.ui.components.SyncStatusPill
import com.example.ui.theme.LocalFinanceColors
import com.example.viewmodel.MainUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LainnyaScreen(
    uiState: MainUiState,
    onOpenDebts: () -> Unit,
    onOpenShopping: () -> Unit,
    onOpenAnalysis: () -> Unit,
    onOpenReports: () -> Unit = {},
    onOpenFamily: () -> Unit = {},
    onOpenCategories: () -> Unit = {},
    onOpenAssets: () -> Unit = {},
    onOpenZakat: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
    onOpenSyncCenter: () -> Unit = {},
    onOpenWallets: () -> Unit = {},
    onOpenModeAndSync: () -> Unit = onOpenSyncCenter,
    onOpenGuide: () -> Unit = {},
    onSwitchToAuthScreen: () -> Unit = {},
    onSignOut: () -> Unit = {},
    onSelectThemePreference: (ThemePreference) -> Unit,
    onToggleDemoMode: (Boolean) -> Unit,
    onResetDemoData: () -> Unit,
    onClearLocalData: () -> Unit,
    modifier: Modifier = Modifier
) {
    val finColors = LocalFinanceColors.current
    var showConfirmClearLocal by remember { mutableStateOf(false) }
    var showConfirmSignOut by remember { mutableStateOf(false) }
    val pendingInviteCount = uiState.incomingInvitations.count { it.status == FamilyInvitationStatus.PENDING }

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
                    modifier = Modifier.testTag("confirm_clear_local_data")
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

    if (showConfirmSignOut) {
        AlertDialog(
            onDismissRequest = { showConfirmSignOut = false },
            title = { Text("Keluar dari Akun Google?") },
            text = {
                Text("Anda akan keluar dari ${uiState.currentUserEmail ?: uiState.currentUserDisplayName}. Data Anda tetap tersimpan aman di Cloud Firestore sesuai UID Anda.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConfirmSignOut = false
                        onSignOut()
                    },
                    modifier = Modifier.testTag("confirm_sign_out")
                ) {
                    Text("Keluar", color = finColors.expense, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmSignOut = false }) {
                    Text("Batal")
                }
            }
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .testTag("lainnya_screen_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FlowRow(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Lainnya",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        DataSourceModePill(
                            isDemoMode = uiState.isDemoMode,
                            isOfflineMode = uiState.isOfflineMode,
                            isDeviceOnline = uiState.isDeviceOnline
                        )
                    }
                    Text(
                        text = "Utang & cicilan, daftar belanja, mode penyimpanan, dan tema",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                DataModeBanner(
                    isDemoMode = uiState.isDemoMode,
                    onToggleDemoMode = onToggleDemoMode,
                    isOfflineMode = uiState.isOfflineMode,
                    isDeviceOnline = uiState.isDeviceOnline
                )
            }

            // Profil & Akun Aktif
            item {
                SoftNeumorphicCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("menu_open_profil"),
                    onClick = onOpenProfile
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ProfileAvatarView(
                                displayName = uiState.userProfile.displayName,
                                photoUri = uiState.userProfile.photoUri,
                                size = 44.dp,
                                contentDescriptionLabel = "Profil"
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = uiState.userProfile.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = when {
                                        uiState.isOfflineMode -> "Profil Offline Lokal • Ketuk untuk kelola profil & cadangan"
                                        uiState.currentUserEmail != null -> "${uiState.currentUserEmail} • Ketuk untuk buka Profil"
                                        else -> "UID: ${uiState.currentUserId.take(10)} • Ketuk untuk buka Profil"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                SyncStatusPill(
                                    status = uiState.userProfile.syncStatus,
                                    pendingCount = uiState.userProfile.pendingSyncCount,
                                    failedCount = uiState.userProfile.failedCount,
                                    conflictCount = uiState.userProfile.conflictCount,
                                    onClick = onOpenModeAndSync
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onOpenProfile,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("btn_lainnya_buka_profil")
                            ) {
                                Icon(Icons.Outlined.AccountCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text("Buka Profil", modifier = Modifier.padding(start = 6.dp))
                            }
                            if (uiState.isOfflineMode) {
                                Button(
                                    onClick = onSwitchToAuthScreen,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("btn_lainnya_masuk_cloud")
                                ) {
                                    Text("Masuk / Daftar")
                                }
                            } else {
                                OutlinedButton(
                                    onClick = { showConfirmSignOut = true },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("btn_sign_out")
                                ) {
                                    Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text("Keluar", modifier = Modifier.padding(start = 6.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Menu Fitur Tambahan: Utang & Daftar Belanja
            item {
                SoftNeumorphicCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Fitur Keuangan Keluarga",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        SoftNeumorphicCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("menu_open_panduan"),
                            cornerRadius = 14.dp,
                            contentPadding = PaddingValues(14.dp),
                            containerColor = finColors.sunkenSurface,
                            onClick = onOpenGuide
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.AutoMirrored.Outlined.HelpOutline, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Column {
                                        Text("Panduan Pengguna (Pemula)", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = "Cara pakai dasbor, pokok vs nonpokok, filter, notifikasi & cadangan",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null)
                            }
                        }

                        SoftNeumorphicCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("menu_open_dompet"),
                            cornerRadius = 14.dp,
                            contentPadding = PaddingValues(14.dp),
                            containerColor = finColors.sunkenSurface,
                            onClick = onOpenWallets
                        ) {
                            val activeWallets = uiState.walletBalances.filter { !it.wallet.isArchived }
                            val totalWalletBal = activeWallets.sumOf { it.currentBalanceRupiah }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Outlined.AccountBalanceWallet, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Column {
                                        Text("Dompet, Saldo & Transfer", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = if (uiState.unallocatedSummary.hasUnallocated) {
                                                "${activeWallets.size} dompet (${RupiahFormatter.format(totalWalletBal)}) • ${uiState.unallocatedSummary.count} transaksi lama belum dialokasikan"
                                            } else {
                                                "${activeWallets.size} dompet aktif • Total ${RupiahFormatter.format(totalWalletBal)}"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (uiState.unallocatedSummary.hasUnallocated) finColors.warning else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null)
                            }
                        }

                        SoftNeumorphicCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("menu_open_mode_sync"),
                            cornerRadius = 14.dp,
                            contentPadding = PaddingValues(14.dp),
                            containerColor = finColors.sunkenSurface,
                            onClick = onOpenModeAndSync
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Science,
                                        contentDescription = null,
                                        tint = if (uiState.isDemoMode) finColors.warning else finColors.info
                                    )
                                    Column {
                                        Text("Mode & Sinkronisasi", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = when {
                                                uiState.isDemoMode -> "Mode Demo aktif • Data contoh terpisah"
                                                uiState.isOfflineMode -> "Mode Offline Lokal • Tersimpan di perangkat"
                                                else -> "${uiState.userProfile.syncStatus.label} • ${uiState.syncStatusItems.size} catatan terpantau"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null)
                            }
                        }

                        SoftNeumorphicCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("menu_open_utang"),
                            cornerRadius = 14.dp,
                            contentPadding = PaddingValues(14.dp),
                            containerColor = finColors.sunkenSurface,
                            onClick = onOpenDebts
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Outlined.CreditCard, contentDescription = null, tint = finColors.expense)
                                    Column {
                                        Text("Tracking Utang & Cicilan", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = if (uiState.debtSummaries.isEmpty()) {
                                                "Belum ada catatan utang"
                                            } else {
                                                "${uiState.debtSummaries.count { !it.isPaidOff }} aktif • Sisa pokok ${RupiahFormatter.format(uiState.dashboardSummary.totalRemainingDebt)}"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null)
                            }
                        }

                        SoftNeumorphicCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("menu_open_belanja"),
                            cornerRadius = 14.dp,
                            contentPadding = PaddingValues(14.dp),
                            containerColor = finColors.sunkenSurface,
                            onClick = onOpenShopping
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Outlined.ShoppingBag, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Column {
                                        Text("Daftar Belanja (Harian/Mingguan/Bulanan)", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = if (uiState.shoppingItems.isEmpty()) {
                                                "Daftar belanja masih kosong"
                                            } else {
                                                "${uiState.shoppingItems.size} barang • ${uiState.dashboardSummary.pendingConvertShoppingCount} siap dicatat ke pengeluaran"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null)
                            }
                        }

                        SoftNeumorphicCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("menu_open_analisis"),
                            cornerRadius = 14.dp,
                            contentPadding = PaddingValues(14.dp),
                            containerColor = finColors.sunkenSurface,
                            onClick = onOpenAnalysis
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Outlined.Analytics, contentDescription = null, tint = finColors.info)
                                    Column {
                                        Text("Analisis Berbasis Aturan", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = "Pola pengeluaran, estimasi akhir periode & transaksi sumber",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null)
                            }
                        }

                        SoftNeumorphicCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("menu_open_laporan"),
                            cornerRadius = 14.dp,
                            contentPadding = PaddingValues(14.dp),
                            containerColor = finColors.sunkenSurface,
                            onClick = onOpenReports
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Outlined.Summarize, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Column {
                                        Text("Laporan Keuangan & Ekspor", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = "Laporan mingguan, bulanan, tahunan, rentang khusus • CSV, PDF, Excel, Sheets",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null)
                            }
                        }

                        SoftNeumorphicCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("menu_open_keluarga"),
                            cornerRadius = 14.dp,
                            contentPadding = PaddingValues(14.dp),
                            containerColor = finColors.sunkenSurface,
                            onClick = onOpenFamily
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Outlined.FamilyRestroom, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Column {
                                        Text("Ruang Keluarga & Berbagi Selektif", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = when {
                                                pendingInviteCount > 0 -> "$pendingInviteCount undangan menunggu persetujuan Anda"
                                                uiState.families.isEmpty() -> "Undang keluarga via email atau terima undangan"
                                                else -> "${uiState.families.size} ruang keluarga • Utang & aset tetap privat"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (pendingInviteCount > 0) finColors.warning else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null)
                            }
                        }

                        SoftNeumorphicCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("menu_open_kategori"),
                            cornerRadius = 14.dp,
                            contentPadding = PaddingValues(14.dp),
                            containerColor = finColors.sunkenSurface,
                            onClick = onOpenCategories
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Outlined.Category, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Column {
                                        Text("Kelola Kategori Pemasukan & Pengeluaran", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = "${uiState.categories.count { !it.isArchived }} aktif • ${uiState.categories.count { it.isArchived }} diarsipkan",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null)
                            }
                        }

                        SoftNeumorphicCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("menu_open_aset"),
                            cornerRadius = 14.dp,
                            contentPadding = PaddingValues(14.dp),
                            containerColor = finColors.sunkenSurface,
                            onClick = onOpenAssets
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Outlined.Inventory2, contentDescription = null, tint = finColors.income)
                                    Column {
                                        Text("Aset & Investasi Keluarga", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = if (uiState.assets.isEmpty() && uiState.investmentAccounts.isEmpty()) {
                                                "Belum ada aset/investasi tercatat • Tetap privat"
                                            } else {
                                                "${uiState.assets.size} aset • ${uiState.investmentAccounts.size} rekening investasi"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null)
                            }
                        }

                        SoftNeumorphicCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("menu_open_zakat"),
                            cornerRadius = 14.dp,
                            contentPadding = PaddingValues(14.dp),
                            containerColor = finColors.sunkenSurface,
                            onClick = onOpenZakat
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Outlined.VolunteerActivism, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Column {
                                        Text("Estimasi Zakat Penghasilan", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = if (!uiState.zakatConfig.isEnabled) {
                                                "Opsional & transparan • Nisab diverifikasi manual"
                                            } else {
                                                "Estimasi ${RupiahFormatter.format(uiState.zakatSummary.estimatedMonthlyZakatRupiah)} • Dibayar ${RupiahFormatter.format(uiState.zakatSummary.actualPaidThisMonthRupiah)}"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null)
                            }
                        }
                    }
                }
            }

            // Sakelar Mode Demo vs Penyimpanan Lokal
            item {
                SoftNeumorphicCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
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
                                            uiState.isDemoMode -> "Sedang memakai data contoh. Matikan untuk memakai data Anda."
                                            uiState.isOfflineMode -> "Sedang memakai penyimpanan lokal Room/SQLite (Mode Offline)."
                                            else -> "Sedang memakai Cloud Firestore milik UID Anda & cache lokal."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = uiState.isDemoMode,
                                onCheckedChange = onToggleDemoMode,
                                modifier = Modifier.testTag("switch_demo_mode")
                            )
                        }

                        if (uiState.isDemoMode) {
                            Button(
                                onClick = onResetDemoData,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("btn_reset_demo_data")
                            ) {
                                Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text("Muat Ulang Data Contoh Demo", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(start = 8.dp))
                            }
                        } else {
                            OutlinedButton(
                                onClick = { showConfirmClearLocal = true },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = finColors.expense),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("btn_clear_local_data")
                            ) {
                                Icon(Icons.Outlined.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text(
                                    text = if (uiState.isOfflineMode) "Hapus Semua Catatan Lokal" else "Hapus Semua Catatan Cloud",
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.padding(start = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Tema Tampilan
            item {
                SoftNeumorphicCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Tema Tampilan", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemePreference.entries.forEach { pref ->
                                val isSelected = uiState.themePreference == pref
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else finColors.sunkenSurface)
                                        .border(
                                            width = if (isSelected) 1.5.dp else 1.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable { onSelectThemePreference(pref) }
                                        .padding(horizontal = 14.dp, vertical = 12.dp)
                                        .testTag("theme_pref_${pref.name.lowercase()}"),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = pref.label,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (isSelected) {
                                        Icon(Icons.Outlined.Check, contentDescription = "Dipilih", tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Dompet & Saldo Ringkas
            item {
                SoftNeumorphicCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.AccountBalanceWallet, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column {
                                    Text(
                                        text = if (uiState.isDemoMode) "Dompet Contoh (Mode Demo)" else "Dompet & Pencatatan Lokal",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Pencatatan manual — tidak terhubung ke rekening bank",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            TextButton(
                                onClick = onOpenWallets,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Kelola")
                            }
                        }

                        val activeWalletItems = uiState.walletBalances.filter { !it.wallet.isArchived }
                        if (activeWalletItems.isNotEmpty()) {
                            activeWalletItems.forEach { item ->
                                SoftNeumorphicInset(
                                    modifier = Modifier.fillMaxWidth(),
                                    cornerRadius = 12.dp,
                                    contentPadding = PaddingValues(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(item.wallet.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                            Text(
                                                text = if (item.wallet.ownerName.isNotBlank()) "${item.wallet.walletType.label} • ${item.wallet.ownerName}" else item.wallet.walletType.label,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = RupiahFormatter.format(item.currentBalanceRupiah),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (item.currentBalanceRupiah >= 0L) finColors.income else finColors.expense
                                        )
                                    }
                                }
                            }
                        } else {
                            uiState.accountBalances.forEach { item ->
                                SoftNeumorphicInset(
                                    modifier = Modifier.fillMaxWidth(),
                                    cornerRadius = 12.dp,
                                    contentPadding = PaddingValues(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(item.account.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                            Text(item.account.typeLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text(
                                            text = RupiahFormatter.format(item.currentBalanceRupiah),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (item.currentBalanceRupiah >= 0L) finColors.income else finColors.expense
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Tentang
            item {
                SoftNeumorphicCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Outlined.Info, contentDescription = null, tint = finColors.info, modifier = Modifier.size(20.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Tentang Teman Budgetin", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                text = "Aplikasi pengelola keuangan pribadi dan keluarga berbahasa Indonesia dengan autentikasi Google dan Cloud Firestore. Data pribadi diisolasi per UID, data keluarga dibagikan hanya atas persetujuan undangan, data contoh terpisah di Mode Demo, dan tidak ada integrasi bank otomatis.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}
