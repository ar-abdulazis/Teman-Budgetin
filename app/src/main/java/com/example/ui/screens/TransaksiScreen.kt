package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Undo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.calculation.DateUtils
import com.example.calculation.FinanceCalculator
import com.example.calculation.RupiahFormatter
import com.example.calculation.TransactionResetHelper
import com.example.data.SampleFinanceData
import com.example.model.CategoryClassification
import com.example.model.DateRange
import com.example.model.EssentialFilter
import com.example.model.FamilyGroup
import com.example.model.RecurringDueProposal
import com.example.model.ResetTransactionPreview
import com.example.model.Transaction
import com.example.model.TransactionNature
import com.example.model.TransactionResetScope
import com.example.model.TransactionType
import com.example.ui.components.CategoryIconBadge
import com.example.ui.components.CloudFeedbackBanner
import com.example.ui.components.CustomDateRangePickerDialog
import com.example.ui.components.DataSourceModePill
import com.example.ui.components.DateFilterChipsRow
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ListDateFilter
import com.example.ui.components.QuickAddTransactionButtons
import com.example.ui.components.RecurringApprovalBannerCard
import com.example.ui.components.ScreenLoadingIndicator
import com.example.ui.components.SearchInputField
import com.example.ui.components.SoftNeumorphicCard
import com.example.ui.components.SoftNeumorphicInset
import com.example.ui.components.SyncStatusPill
import com.example.ui.components.matchesDateFilter
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.TabularAmountSmall
import com.example.viewmodel.MainUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TransaksiScreen(
    uiState: MainUiState,
    onSearchQueryChange: (String) -> Unit,
    onTypeFilterChange: (TransactionType?) -> Unit,
    onAddTransactionClick: (TransactionType) -> Unit,
    onEditTransactionClick: (String) -> Unit,
    onDeleteTransaction: (String) -> Unit,
    onApproveRecurring: (RecurringDueProposal) -> Unit,
    onSkipRecurring: (RecurringDueProposal) -> Unit,
    onOpenAnalysis: () -> Unit,
    onOpenCategories: () -> Unit = {},
    onPreviewReset: (TransactionResetScope) -> ResetTransactionPreview = { scope ->
        TransactionResetHelper.buildPreview(uiState.transactions, scope, uiState.referenceDay)
    },
    onExecuteReset: (TransactionResetScope) -> Unit = {},
    onUndoReset: (String) -> Unit = {},
    onDismissUndoBanner: () -> Unit = {},
    onOpenSyncCenter: () -> Unit = {},
    onRetrySync: () -> Unit = {},
    onDismissCloudMessages: () -> Unit = {},
    onShareTransactionToFamily: ((FamilyGroup, Transaction) -> Unit)? = null,
    onWalletFilterChange: (String?) -> Unit = {},
    onCategoryFilterChange: (String?) -> Unit = {},
    onEssentialFilterChange: (EssentialFilter) -> Unit = {},
    onClearAllFilters: () -> Unit = {},
    onAssignTransactionCategory: (txId: String, categoryId: String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val finColors = LocalFinanceColors.current
    val categoryMap = remember(uiState.categories) {
        (uiState.categories + SampleFinanceData.systemTransferCategories).associateBy { it.id }
    }
    val accountMap = remember(uiState.accounts, uiState.wallets) {
        val fromAccounts = uiState.accounts.associateBy { it.id }
        val fromWallets = uiState.wallets.associate { it.id to it.toAccount() }
        fromAccounts + fromWallets
    }

    var dateFilter by remember { mutableStateOf(ListDateFilter.ALL) }
    var customRange by remember {
        mutableStateOf(DateRange(uiState.referenceDay - 30L, uiState.referenceDay))
    }
    var showDateRangeDialog by remember { mutableStateOf(false) }
    var showWalletPickerDialog by remember { mutableStateOf(false) }
    var showCategoryPickerDialog by remember { mutableStateOf(false) }
    var assigningCategoryForTx by remember { mutableStateOf<Transaction?>(null) }

    var pendingDeleteTx by remember { mutableStateOf<Transaction?>(null) }
    var pendingShareTx by remember { mutableStateOf<Transaction?>(null) }
    var showResetScopeDialog by remember { mutableStateOf(false) }
    var pendingResetPreview by remember { mutableStateOf<ResetTransactionPreview?>(null) }
    var showResetLogsDialog by remember { mutableStateOf(false) }

    val filteredList = remember(
        uiState.transactions,
        uiState.transactionSearchQuery,
        uiState.transactionTypeFilter,
        uiState.transactionWalletIdFilter,
        uiState.transactionCategoryIdFilter,
        uiState.transactionEssentialFilter,
        dateFilter,
        customRange,
        uiState.referenceDay,
        categoryMap,
        accountMap
    ) {
        val q = uiState.transactionSearchQuery.trim().lowercase()
        val walletFilter = uiState.transactionWalletIdFilter
        val catFilter = uiState.transactionCategoryIdFilter
        val essentialFilter = uiState.transactionEssentialFilter
        uiState.transactions
            .filter { tx ->
                val matchesType = uiState.transactionTypeFilter == null || tx.type == uiState.transactionTypeFilter
                val matchesWallet = walletFilter.isNullOrBlank() || tx.accountId == walletFilter
                val matchesCat = when {
                    catFilter.isNullOrBlank() -> true
                    catFilter == FinanceCalculator.UNCATEGORIZED_CATEGORY_FILTER_ID ->
                        FinanceCalculator.isUncategorizedTransaction(tx, categoryMap)
                    else -> tx.categoryId == catFilter
                }
                val catObj = categoryMap[tx.categoryId]
                val isStandardExpense = tx.type == TransactionType.EXPENSE &&
                    tx.effectiveNature(categoryMap) == TransactionNature.STANDARD
                val matchesEssential = when (essentialFilter) {
                    EssentialFilter.ALL -> true
                    EssentialFilter.ESSENTIAL ->
                        isStandardExpense && catObj?.classification == CategoryClassification.ESSENTIAL
                    EssentialFilter.NON_ESSENTIAL ->
                        isStandardExpense && catObj?.classification == CategoryClassification.NON_ESSENTIAL
                    EssentialFilter.UNSPECIFIED ->
                        isStandardExpense && (catObj == null || catObj.classification == CategoryClassification.UNSPECIFIED)
                }
                val catName = catObj?.name?.lowercase() ?: "belum dikategorikan"
                val accName = accountMap[tx.accountId]?.name?.lowercase() ?: ""
                val matchesQuery = q.isEmpty() ||
                    tx.note.lowercase().contains(q) ||
                    catName.contains(q) ||
                    accName.contains(q)
                val matchesDate = matchesDateFilter(tx.dateEpochDay, dateFilter, customRange, uiState.referenceDay)
                matchesType && matchesWallet && matchesCat && matchesEssential && matchesQuery && matchesDate
            }
            .sortedByDescending { it.dateEpochDay }
    }

    val activeFilterCount = remember(
        uiState.transactionSearchQuery,
        uiState.transactionTypeFilter,
        uiState.transactionWalletIdFilter,
        uiState.transactionCategoryIdFilter,
        uiState.transactionEssentialFilter,
        dateFilter
    ) {
        var c = 0
        if (uiState.transactionSearchQuery.isNotBlank()) c++
        if (uiState.transactionTypeFilter != null) c++
        if (!uiState.transactionWalletIdFilter.isNullOrBlank()) c++
        if (!uiState.transactionCategoryIdFilter.isNullOrBlank()) c++
        if (uiState.transactionEssentialFilter != EssentialFilter.ALL) c++
        if (dateFilter != ListDateFilter.ALL) c++
        c
    }

    val filteredIncomeTotal = remember(filteredList, categoryMap) {
        filteredList.filter { it.type == TransactionType.INCOME && it.effectiveNature(categoryMap) == TransactionNature.STANDARD }
            .sumOf { it.amountRupiah }
    }
    val filteredExpenseTotal = remember(filteredList, categoryMap) {
        filteredList.filter { it.type == TransactionType.EXPENSE && it.effectiveNature(categoryMap) == TransactionNature.STANDARD }
            .sumOf { it.amountRupiah }
    }

    if (showWalletPickerDialog) {
        val activeWallets = uiState.wallets.filter { !it.isArchived }
        AlertDialog(
            onDismissRequest = { showWalletPickerDialog = false },
            title = { Text("Filter Dompet") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SoftNeumorphicInset(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onWalletFilterChange(null)
                                showWalletPickerDialog = false
                            },
                        cornerRadius = 12.dp,
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Text(
                            text = if (uiState.transactionWalletIdFilter == null) "✓ Semua Dompet" else "Semua Dompet",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (uiState.transactionWalletIdFilter == null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    activeWallets.forEach { w ->
                        val selected = uiState.transactionWalletIdFilter == w.id
                        SoftNeumorphicInset(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onWalletFilterChange(w.id)
                                    showWalletPickerDialog = false
                                },
                            cornerRadius = 12.dp,
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Text(
                                text = if (selected) "✓ ${w.name} (${w.walletType.label})" else "${w.name} (${w.walletType.label})",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showWalletPickerDialog = false }) { Text("Tutup") }
            }
        )
    }

    if (showCategoryPickerDialog) {
        val cats = remember(uiState.categories) {
            uiState.categories.filter { !it.isArchived }.sortedBy { it.name }
        }
        AlertDialog(
            onDismissRequest = { showCategoryPickerDialog = false },
            title = { Text("Filter Kategori") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SoftNeumorphicInset(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onCategoryFilterChange(null)
                                showCategoryPickerDialog = false
                            },
                        cornerRadius = 12.dp,
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Text(
                            text = if (uiState.transactionCategoryIdFilter == null) "✓ Semua Kategori" else "Semua Kategori",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    SoftNeumorphicInset(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onCategoryFilterChange(FinanceCalculator.UNCATEGORIZED_CATEGORY_FILTER_ID)
                                showCategoryPickerDialog = false
                            }
                            .testTag("tx_cat_filter_uncategorized"),
                        cornerRadius = 12.dp,
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Text(
                            text = if (uiState.transactionCategoryIdFilter == FinanceCalculator.UNCATEGORIZED_CATEGORY_FILTER_ID) {
                                "✓ Belum dikategorikan"
                            } else {
                                "Belum dikategorikan"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = finColors.warning
                        )
                    }
                    cats.forEach { cat ->
                        val selected = uiState.transactionCategoryIdFilter == cat.id
                        SoftNeumorphicInset(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onCategoryFilterChange(cat.id)
                                    showCategoryPickerDialog = false
                                },
                            cornerRadius = 12.dp,
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Text(
                                text = if (selected) "✓ ${cat.name} (${cat.type.label})" else "${cat.name} (${cat.type.label})",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCategoryPickerDialog = false }) { Text("Tutup") }
            }
        )
    }

    assigningCategoryForTx?.let { targetTx ->
        val matchingCategories = remember(uiState.categories, targetTx.type) {
            uiState.categories
                .filter { !it.isArchived && it.type == targetTx.type }
                .sortedBy { it.name }
        }
        AlertDialog(
            onDismissRequest = { assigningCategoryForTx = null },
            title = { Text("Pilih Kategori Transaksi") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${targetTx.note.ifBlank { "Transaksi" }} • ${RupiahFormatter.format(targetTx.amountRupiah)} (nominal & dompet tidak berubah).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    matchingCategories.forEach { cat ->
                        SoftNeumorphicInset(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onAssignTransactionCategory(targetTx.id, cat.id)
                                    assigningCategoryForTx = null
                                }
                                .testTag("pick_assign_cat_${cat.id}"),
                            cornerRadius = 12.dp,
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(cat.name, style = MaterialTheme.typography.bodyMedium)
                                if (cat.type == TransactionType.EXPENSE) {
                                    Text(
                                        text = cat.classification.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { assigningCategoryForTx = null }) { Text("Batal") }
            }
        )
    }

    if (showDateRangeDialog) {
        CustomDateRangePickerDialog(
            initialRange = customRange,
            onDismiss = { showDateRangeDialog = false },
            onConfirm = { picked ->
                customRange = picked
                dateFilter = ListDateFilter.CUSTOM
            }
        )
    }

    if (showResetScopeDialog) {
        AlertDialog(
            onDismissRequest = { showResetScopeDialog = false },
            title = { Text("Pilih Periode Reset Transaksi") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .imePadding(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Hanya catatan transaksi pada periode terpilih yang akan dihapus. Profil, kategori, utang, aset, target dana, dan daftar belanja tidak akan terhapus.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TransactionResetScope.entries.forEach { scope ->
                        val preview = onPreviewReset(scope)
                        SoftNeumorphicInset(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showResetScopeDialog = false
                                    pendingResetPreview = preview
                                }
                                .testTag("reset_scope_${scope.name.lowercase()}"),
                            cornerRadius = 12.dp,
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(scope.label, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = "${preview.transactionCount} transaksi • ${RupiahFormatter.format(preview.totalNominalRupiah)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showResetScopeDialog = false }) {
                    Text("Tutup")
                }
            }
        )
    }

    if (pendingResetPreview != null) {
        val preview = pendingResetPreview!!
        AlertDialog(
            onDismissRequest = { pendingResetPreview = null },
            title = { Text("Konfirmasi Reset Transaksi") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .imePadding(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SoftNeumorphicInset(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 12.dp,
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Periode: ${preview.periodLabel}", style = MaterialTheme.typography.titleSmall)
                            Text("Jumlah dihapus: ${preview.transactionCount} transaksi", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            Text("Total nominal: ${RupiahFormatter.format(preview.totalNominalRupiah)}", style = MaterialTheme.typography.bodySmall, color = finColors.expense, fontWeight = FontWeight.Bold)
                        }
                    }
                    Text(
                        text = "Profil, kategori, catatan utang/piutang, aset, target dana, dan daftar belanja TIDAK akan terhapus. Anda juga dapat membatalkan reset dari banner atau Log Reset.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onExecuteReset(preview.scope)
                        pendingResetPreview = null
                    },
                    enabled = preview.transactionCount > 0,
                    modifier = Modifier.testTag("confirm_execute_reset")
                ) {
                    Text(
                        text = if (preview.transactionCount > 0) "Reset Sekarang" else "Tidak Ada Data",
                        color = if (preview.transactionCount > 0) finColors.expense else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingResetPreview = null }) {
                    Text("Batal")
                }
            }
        )
    }

    if (showResetLogsDialog) {
        val formatter = remember { SimpleDateFormat("dd MMM yyyy HH:mm", Locale("in", "ID")) }
        AlertDialog(
            onDismissRequest = { showResetLogsDialog = false },
            title = { Text("Riwayat Log Reset Transaksi") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .imePadding(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (uiState.resetLogs.isEmpty()) {
                        Text(
                            text = "Belum ada riwayat reset transaksi.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        uiState.resetLogs.forEach { log ->
                            SoftNeumorphicInset(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 12.dp,
                                contentPadding = PaddingValues(10.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "${log.scope.label} • ${log.periodLabel}",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "${log.deletedCount} transaksi • ${RupiahFormatter.format(log.totalAmountRupiah)}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        text = formatter.format(Date(log.createdAtMillis)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (log.wasUndone) {
                                        Text(
                                            text = "Sudah dibatalkan / dipulihkan",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = finColors.income,
                                            fontWeight = FontWeight.Bold
                                        )
                                    } else {
                                        OutlinedButton(
                                            onClick = { onUndoReset(log.id) },
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag("btn_undo_log_${log.id}")
                                        ) {
                                            Icon(Icons.Outlined.Undo, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Text("Batalkan Reset & Pulihkan", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(start = 4.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showResetLogsDialog = false }) {
                    Text("Tutup")
                }
            }
        )
    }

    if (pendingDeleteTx != null) {
        val target = pendingDeleteTx!!
        val catName = categoryMap[target.categoryId]?.name ?: "Transaksi"
        AlertDialog(
            onDismissRequest = { pendingDeleteTx = null },
            title = { Text("Hapus Transaksi?") },
            text = {
                Text(
                    "$catName sebesar ${RupiahFormatter.format(target.amountRupiah)} (${DateUtils.formatShortDate(target.dateEpochDay)}) akan dihapus permanen dari daftar."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteTransaction(target.id)
                        pendingDeleteTx = null
                    },
                    modifier = Modifier.testTag("confirm_delete_tx")
                ) {
                    Text("Hapus", color = finColors.expense, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteTx = null }) {
                    Text("Batal")
                }
            }
        )
    }

    if (pendingShareTx != null && onShareTransactionToFamily != null) {
        val target = pendingShareTx!!
        val catName = categoryMap[target.categoryId]?.name ?: "Transaksi"
        AlertDialog(
            onDismissRequest = { pendingShareTx = null },
            title = { Text("Bagikan ke Ruang Keluarga") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .imePadding(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "$catName (${RupiahFormatter.format(target.amountRupiah)}) akan disalin ke catatan bersama ruang keluarga pilihan Anda. Catatan pribadi lainnya tetap privat.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    uiState.families.forEach { family ->
                        SoftNeumorphicInset(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onShareTransactionToFamily(family, target)
                                    pendingShareTx = null
                                },
                            cornerRadius = 12.dp,
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Column {
                                Text(family.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${family.members.size} anggota aktif",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { pendingShareTx = null }) {
                    Text("Tutup")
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
                .testTag("transaksi_screen_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        FlowRow(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Transaksi",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.align(Alignment.CenterVertically)
                            )
                            DataSourceModePill(
                                isDemoMode = uiState.isDemoMode,
                                isOfflineMode = uiState.isOfflineMode,
                                isDeviceOnline = uiState.isDeviceOnline,
                                modifier = Modifier.align(Alignment.CenterVertically)
                            )
                        }
                        SyncStatusPill(
                            status = uiState.userProfile.syncStatus,
                            pendingCount = uiState.userProfile.pendingSyncCount,
                            failedCount = uiState.userProfile.failedCount,
                            conflictCount = uiState.userProfile.conflictCount,
                            onClick = onOpenSyncCenter
                        )
                        Text(
                            text = "${filteredList.size} catatan ditampilkan (ketuk untuk edit)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Button(
                        onClick = {
                            onAddTransactionClick(uiState.transactionTypeFilter ?: TransactionType.EXPENSE)
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("btn_transaksi_add")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("Tambah", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(start = 4.dp))
                    }
                }
            }

            item {
                QuickAddTransactionButtons(
                    onAddIncome = { onAddTransactionClick(TransactionType.INCOME) },
                    onAddExpense = { onAddTransactionClick(TransactionType.EXPENSE) },
                    incomeTestTag = "btn_transaksi_add_income",
                    expenseTestTag = "btn_transaksi_add_expense"
                )
            }

            if (uiState.isLoading) {
                item {
                    ScreenLoadingIndicator(
                        isLoading = true,
                        label = "Memuat catatan transaksi..."
                    )
                }
            }

            if (uiState.cloudErrorMessage != null || uiState.cloudStatusMessage != null) {
                item {
                    CloudFeedbackBanner(
                        errorMessage = uiState.cloudErrorMessage,
                        statusMessage = uiState.cloudStatusMessage,
                        onDismiss = onDismissCloudMessages,
                        onRetry = if (uiState.cloudErrorMessage != null && !uiState.isOfflineMode) onRetrySync else null
                    )
                }
            }

            if (!uiState.isDemoMode && !uiState.isOfflineMode && !uiState.isDeviceOnline) {
                item {
                    SoftNeumorphicInset(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("transaksi_offline_notice"),
                        cornerRadius = 12.dp,
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Text(
                            text = "Perangkat sedang offline. Catatan transaksi tetap disimpan di perangkat dan menunggu koneksi internet untuk sinkronisasi.",
                            style = MaterialTheme.typography.bodySmall,
                            color = finColors.warning
                        )
                    }
                }
            }

            uiState.lastUndoableResetLog?.let { undoLog ->
                item {
                    SoftNeumorphicCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("undo_reset_banner"),
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${undoLog.deletedCount} transaksi direset (${undoLog.periodLabel})",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Total ${RupiahFormatter.format(undoLog.totalAmountRupiah)} • Dapat dibatalkan",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(
                                    onClick = { onUndoReset(undoLog.id) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("btn_undo_reset")
                                ) {
                                    Text("Batalkan", fontWeight = FontWeight.Bold)
                                }
                                TextButton(
                                    onClick = onDismissUndoBanner,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Tutup")
                                }
                            }
                        }
                    }
                }
            }

            if (uiState.dueRecurringProposals.isNotEmpty()) {
                item {
                    RecurringApprovalBannerCard(
                        proposals = uiState.dueRecurringProposals,
                        onApprove = onApproveRecurring,
                        onSkip = onSkipRecurring
                    )
                }
            }

            item {
                SearchInputField(
                    query = uiState.transactionSearchQuery,
                    onQueryChange = onSearchQueryChange,
                    placeholder = "Cari kategori, catatan, atau akun...",
                    testTag = "input_search_transaction"
                )
            }

            item {
                SoftNeumorphicInset(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 14.dp,
                    contentPadding = PaddingValues(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val options: List<Pair<TransactionType?, String>> = listOf(
                            null to "Semua",
                            TransactionType.INCOME to "Pemasukan",
                            TransactionType.EXPENSE to "Pengeluaran"
                        )
                        options.forEach { (type, label) ->
                            val isSelected = uiState.transactionTypeFilter == type
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
                                    .clickable { onTypeFilterChange(type) }
                                    .testTag("tx_filter_${type?.name?.lowercase() ?: "all"}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            item {
                DateFilterChipsRow(
                    selectedFilter = dateFilter,
                    customRange = customRange,
                    onSelectFilter = { dateFilter = it },
                    onOpenCustomRange = { showDateRangeDialog = true },
                    testTagPrefix = "tx_date_filter"
                )
            }

            item {
                val activeWalletName = uiState.wallets.firstOrNull { it.id == uiState.transactionWalletIdFilter }?.name
                val activeCatName = when (uiState.transactionCategoryIdFilter) {
                    null -> null
                    FinanceCalculator.UNCATEGORIZED_CATEGORY_FILTER_ID -> "Belum dikategorikan"
                    else -> categoryMap[uiState.transactionCategoryIdFilter]?.name
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.FilterList, contentDescription = "Filter tambahan", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    TransaksiExtraFilterChip(
                        label = activeWalletName ?: "Semua Dompet",
                        selected = activeWalletName != null,
                        testTag = "tx_filter_wallet_chip",
                        onClick = { showWalletPickerDialog = true }
                    )
                    TransaksiExtraFilterChip(
                        label = activeCatName ?: "Semua Kategori",
                        selected = activeCatName != null,
                        testTag = "tx_filter_category_chip",
                        onClick = { showCategoryPickerDialog = true }
                    )
                    TransaksiExtraFilterChip(
                        label = if (uiState.transactionEssentialFilter == EssentialFilter.ALL) "Pokok & Nonpokok" else uiState.transactionEssentialFilter.label,
                        selected = uiState.transactionEssentialFilter != EssentialFilter.ALL,
                        testTag = "tx_filter_essential_chip",
                        onClick = {
                            val next = when (uiState.transactionEssentialFilter) {
                                EssentialFilter.ALL -> EssentialFilter.ESSENTIAL
                                EssentialFilter.ESSENTIAL -> EssentialFilter.NON_ESSENTIAL
                                EssentialFilter.NON_ESSENTIAL -> EssentialFilter.UNSPECIFIED
                                EssentialFilter.UNSPECIFIED -> EssentialFilter.ALL
                            }
                            onEssentialFilterChange(next)
                        }
                    )
                    if (activeFilterCount > 0) {
                        TransaksiExtraFilterChip(
                            label = "Hapus Filter ($activeFilterCount)",
                            selected = true,
                            testTag = "btn_clear_tx_filters",
                            onClick = {
                                dateFilter = ListDateFilter.ALL
                                onClearAllFilters()
                            }
                        )
                    }
                }
            }

            item {
                SoftNeumorphicInset(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tx_filtered_totals_strip"),
                    cornerRadius = 12.dp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Masuk (${filteredList.size})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(RupiahFormatter.formatCompact(filteredIncomeTotal), style = TabularAmountSmall, color = finColors.income)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Keluar", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(RupiahFormatter.formatCompact(filteredExpenseTotal), style = TabularAmountSmall, color = finColors.expense)
                        }
                        val netFiltered = filteredIncomeTotal - filteredExpenseTotal
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp), horizontalAlignment = Alignment.End) {
                            Text("Selisih", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = RupiahFormatter.formatCompact(netFiltered),
                                style = TabularAmountSmall,
                                color = if (netFiltered >= 0L) finColors.income else finColors.expense
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenCategories,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("btn_open_categories")
                    ) {
                        Icon(Icons.Outlined.Category, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Kategori",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }
                    OutlinedButton(
                        onClick = { showResetScopeDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = finColors.expense),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("btn_open_reset_tx")
                    ) {
                        Icon(Icons.Outlined.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Reset",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }
                    OutlinedButton(
                        onClick = { showResetLogsDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("btn_open_reset_logs")
                    ) {
                        Icon(Icons.Outlined.History, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Log (${uiState.resetLogs.size})",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }
                }
            }

            item {
                SoftNeumorphicCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_transaksi_open_analysis"),
                    cornerRadius = 14.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    onClick = onOpenAnalysis
                ) {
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
                            Icon(Icons.Outlined.Analytics, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text("Analisis Berbasis Aturan", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                Text(
                                    text = "${uiState.ruleAnalysisReport.insights.size} poin evaluasi untuk ${uiState.ruleAnalysisReport.periodLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = "Buka analisis")
                    }
                }
            }

            if (filteredList.isEmpty()) {
                item {
                    val emptyActionType = uiState.transactionTypeFilter ?: TransactionType.INCOME
                    EmptyStateCard(
                        title = "Belum Ada Transaksi Cocok",
                        description = if (uiState.transactions.isEmpty()) {
                            "Belum ada transaksi tersimpan. Tambahkan transaksi pertama Anda."
                        } else {
                            "Tidak ada transaksi yang cocok dengan pencarian, jenis, atau rentang tanggal."
                        },
                        actionLabel = when (uiState.transactionTypeFilter) {
                            TransactionType.INCOME -> "Tambah Pemasukan"
                            TransactionType.EXPENSE -> "Tambah Pengeluaran"
                            null -> "Tambah Transaksi"
                        },
                        onActionClick = { onAddTransactionClick(emptyActionType) },
                        testTag = "transaksi_empty_state"
                    )
                }
            } else {
                items(filteredList, key = { it.id }) { tx ->
                    val category = categoryMap[tx.categoryId]
                    val account = accountMap[tx.accountId]
                    val catColor = Color(category?.colorHex ?: 0xFF0F766EL)
                    val isIncome = tx.type == TransactionType.INCOME
                    val amountColor = if (isIncome) finColors.income else finColors.expense
                    val nature = tx.effectiveNature(categoryMap)
                    val isUncategorized = FinanceCalculator.isUncategorizedTransaction(tx, categoryMap) &&
                        !(tx.categoryId == "cat_debt_payment" && tx.type == TransactionType.INCOME)
                    val displayCatName = when {
                        tx.categoryId == "cat_debt_payment" && tx.type == TransactionType.INCOME -> "Pembayaran Piutang"
                        isUncategorized -> "Belum dikategorikan"
                        else -> category?.name ?: "Belum dikategorikan"
                    }

                    SoftNeumorphicCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tx_item_${tx.id}"),
                        contentPadding = PaddingValues(14.dp),
                        onClick = { onEditTransactionClick(tx.id) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CategoryIconBadge(iconKey = category?.iconKey ?: "receipt", accentColor = catColor)

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                FlowRow(
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = displayCatName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (isUncategorized) finColors.warning else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (isUncategorized) {
                                        Text(
                                            text = "Pilih Kategori",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(MaterialTheme.colorScheme.primaryContainer)
                                                .clickable { assigningCategoryForTx = tx }
                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                                .testTag("btn_assign_category_${tx.id}")
                                        )
                                    }
                                    if (tx.isDemoData) {
                                        Text(
                                            text = "Demo",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = finColors.warning,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(finColors.warningContainer)
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    if (nature != TransactionNature.STANDARD) {
                                        val isWarningNature = nature == TransactionNature.LOAN_RECEIPT ||
                                            nature == TransactionNature.RECEIVABLE_DISBURSEMENT ||
                                            nature == TransactionNature.RECONCILIATION_ADJUSTMENT
                                        val badgeBg = if (isWarningNature) finColors.warningContainer else finColors.infoContainer
                                        val badgeFg = if (isWarningNature) finColors.warning else finColors.info
                                        val badgeText = when (nature) {
                                            TransactionNature.LOAN_RECEIPT -> "Pinjaman"
                                            TransactionNature.DEBT_PAYMENT -> "Bayar Utang/Piutang"
                                            TransactionNature.RECEIVABLE_DISBURSEMENT -> "Beri Piutang"
                                            TransactionNature.RECEIVABLE_INTEREST -> "Bunga Piutang"
                                            TransactionNature.GOAL_TRANSFER -> "Transfer Target"
                                            TransactionNature.GOAL_SPEND -> "Pakai Tujuan"
                                            TransactionNature.INVESTMENT_DEPOSIT -> "Investasi"
                                            TransactionNature.ZAKAT_PAYMENT -> "Zakat"
                                            TransactionNature.RECONCILIATION_ADJUSTMENT -> "Rekonsiliasi"
                                            TransactionNature.STANDARD -> ""
                                        }
                                        Text(
                                            text = badgeText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = badgeFg,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(badgeBg)
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    if (tx.isRecurring && tx.recurrenceFrequency != null) {
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(finColors.infoContainer)
                                                .padding(horizontal = 5.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Icon(Icons.Outlined.Repeat, contentDescription = null, tint = finColors.info, modifier = Modifier.size(11.dp))
                                            Text(tx.recurrenceFrequency.label, style = MaterialTheme.typography.labelSmall, color = finColors.info)
                                        }
                                    }
                                }
                                if (tx.note.isNotBlank()) {
                                    Text(
                                        text = tx.note,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                val walletLabel = if (!tx.isWalletAllocated || tx.accountId.isBlank() || tx.accountId == "unallocated") {
                                    "Belum dialokasikan"
                                } else {
                                    account?.name ?: "Dompet"
                                }
                                Text(
                                    text = "${DateUtils.formatShortDate(tx.dateEpochDay)} • $walletLabel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (!tx.isWalletAllocated) finColors.warning else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isIncome) Icons.Outlined.ArrowDownward else Icons.Outlined.ArrowUpward,
                                        contentDescription = tx.type.label,
                                        tint = amountColor,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = RupiahFormatter.format(if (isIncome) tx.amountRupiah else -tx.amountRupiah, includeSign = true),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = amountColor
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    if (!tx.isDemoData && uiState.families.isNotEmpty() && onShareTransactionToFamily != null) {
                                        IconButton(
                                            onClick = { pendingShareTx = tx },
                                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("btn_share_tx_${tx.id}")
                                        ) {
                                            Icon(Icons.Outlined.Share, contentDescription = "Bagikan ke keluarga", tint = finColors.info, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    IconButton(
                                        onClick = { onEditTransactionClick(tx.id) },
                                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("btn_edit_tx_${tx.id}")
                                    ) {
                                        Icon(Icons.Outlined.Edit, contentDescription = "Edit transaksi", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = { pendingDeleteTx = tx },
                                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("btn_delete_tx_${tx.id}")
                                    ) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Hapus transaksi", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun TransaksiExtraFilterChip(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface)
            .border(
                width = 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

