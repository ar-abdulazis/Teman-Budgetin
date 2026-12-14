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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.calculation.DateUtils
import com.example.calculation.RupiahFormatter
import com.example.data.SampleFinanceData
import com.example.model.Transaction
import com.example.model.TransactionType
import com.example.model.Wallet
import com.example.model.WalletBalanceItem
import com.example.model.WalletType
import com.example.ui.components.ArchiveStampBadge
import com.example.ui.components.CloudFeedbackBanner
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SoftNeumorphicCard
import com.example.ui.components.SoftNeumorphicInset
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.TabularAmountDisplay
import com.example.ui.theme.TabularAmountLarge
import com.example.ui.theme.TabularAmountSmall
import com.example.viewmodel.MainUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DompetScreen(
    uiState: MainUiState,
    onBack: () -> Unit,
    onSaveWallet: (
        existingId: String?,
        name: String,
        walletType: WalletType,
        initialBalanceRupiah: Long,
        initialBalanceDateEpochDay: Long,
        ownerName: String,
        note: String
    ) -> Boolean,
    onToggleArchiveWallet: (walletId: String, archive: Boolean) -> Unit,
    onRecordTransfer: (
        fromWalletId: String,
        toWalletId: String,
        amountRupiah: Long,
        dateEpochDay: Long,
        note: String,
        feeRupiah: Long,
        linkedGoalId: String?
    ) -> Boolean,
    onDeleteTransfer: (transferId: String) -> Unit,
    onRecordReconciliation: (
        walletId: String,
        actualBalanceRupiah: Long,
        reason: String,
        recordAdjustmentTx: Boolean,
        checkedDateEpochDay: Long
    ) -> Boolean = { _, _, _, _, _ -> false },
    onAllocateLegacyTransaction: (txId: String, targetWalletId: String) -> Unit,
    onAllocateLegacyTransactionsBatch: (txIds: List<String>, targetWalletId: String) -> Unit,
    onDismissMessages: () -> Unit,
    onSetDefaultWallet: (String?) -> Unit = {},
    initialSelectedWalletId: String? = null,
    initialOpenUnallocated: Boolean = false,
    initialTransferToWalletId: String? = null,
    onConsumeTransferPrefill: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val finColors = LocalFinanceColors.current
    val activeWalletItems = remember(uiState.walletBalances) {
        uiState.walletBalances.filter { !it.wallet.isArchived }
    }
    val archivedWalletItems = remember(uiState.walletBalances) {
        uiState.walletBalances.filter { it.wallet.isArchived }
    }
    val activeWallets = remember(activeWalletItems) { activeWalletItems.map { it.wallet } }
    val totalActiveBalance = remember(activeWalletItems) {
        activeWalletItems.sumOf { it.currentBalanceRupiah }
    }
    val categoryMap = remember(uiState.categories) {
        (uiState.categories + SampleFinanceData.systemTransferCategories).associateBy { it.id }
    }

    var selectedWalletId by remember(initialSelectedWalletId) { mutableStateOf(initialSelectedWalletId) }
    var editingWallet by remember { mutableStateOf<Wallet?>(null) }
    var showCreateWalletDialog by remember { mutableStateOf(false) }
    var showTransferDialog by remember { mutableStateOf(false) }
    var reconcilingWalletItem by remember { mutableStateOf<WalletBalanceItem?>(null) }
    var showUnallocatedDialog by remember(initialOpenUnallocated) { mutableStateOf(initialOpenUnallocated) }
    var showArchivedSection by remember { mutableStateOf(false) }
    var transferPrefillToWalletId by remember { mutableStateOf<String?>(null) }

    val incomingTransferTarget = initialTransferToWalletId ?: uiState.pendingWalletTransferToId
    LaunchedEffect(incomingTransferTarget, activeWallets.size) {
        if (!incomingTransferTarget.isNullOrBlank() && activeWallets.size >= 2) {
            transferPrefillToWalletId = incomingTransferTarget
            showTransferDialog = true
            onConsumeTransferPrefill()
        }
    }

    val selectedWalletItem = remember(selectedWalletId, uiState.walletBalances) {
        selectedWalletId?.let { id -> uiState.walletBalances.firstOrNull { it.wallet.id == id } }
    }

    if (showCreateWalletDialog || editingWallet != null) {
        WalletEditorDialog(
            existingWallet = editingWallet,
            referenceDay = uiState.referenceDay,
            onDismiss = {
                showCreateWalletDialog = false
                editingWallet = null
            },
            onConfirm = { name, type, initialBal, initialDate, owner, note ->
                val ok = onSaveWallet(editingWallet?.id, name, type, initialBal, initialDate, owner, note)
                if (ok) {
                    showCreateWalletDialog = false
                    editingWallet = null
                }
            }
        )
    }

    if (showTransferDialog && activeWallets.size >= 2) {
        WalletTransferDialog(
            activeWalletItems = activeWalletItems,
            goalSummaries = uiState.goalSummaries,
            referenceDay = uiState.referenceDay,
            initialToWalletId = transferPrefillToWalletId,
            selectedAlternativeWalletEvent = uiState.selectedAlternativeWalletEvent,
            onDismiss = {
                showTransferDialog = false
                transferPrefillToWalletId = null
            },
            onConfirm = { fromId, toId, amount, date, note, fee, goalId ->
                val ok = onRecordTransfer(fromId, toId, amount, date, note, fee, goalId)
                if (ok) {
                    showTransferDialog = false
                    transferPrefillToWalletId = null
                }
                ok
            }
        )
    }

    if (reconcilingWalletItem != null) {
        val targetItem = reconcilingWalletItem!!
        WalletReconciliationDialog(
            item = targetItem,
            referenceDay = uiState.referenceDay,
            onDismiss = { reconcilingWalletItem = null },
            onConfirm = { actualBalance, reason, recordAdjTx, checkedDate ->
                val ok = onRecordReconciliation(
                    targetItem.wallet.id,
                    actualBalance,
                    reason,
                    recordAdjTx,
                    checkedDate
                )
                if (ok) {
                    reconcilingWalletItem = null
                }
            }
        )
    }

    if (showUnallocatedDialog) {
        LegacyAllocationDialog(
            unallocatedTransactions = uiState.unallocatedTransactions,
            activeWallets = activeWallets,
            categoryMap = categoryMap,
            onAllocateSingle = onAllocateLegacyTransaction,
            onAllocateBatch = onAllocateLegacyTransactionsBatch,
            onDismiss = { showUnallocatedDialog = false }
        )
    }

    if (selectedWalletItem != null) {
        val walletReconLogs = remember(selectedWalletItem.wallet.id, uiState.walletReconciliations) {
            uiState.walletReconciliations.filter { it.walletId == selectedWalletItem.wallet.id }
        }
        WalletDetailSheet(
            item = selectedWalletItem,
            reconciliationLogs = walletReconLogs,
            isDefaultWallet = uiState.defaultWalletId == selectedWalletItem.wallet.id,
            canArchive = !selectedWalletItem.wallet.isArchived && activeWallets.size > 1,
            onDismiss = { selectedWalletId = null },
            onEdit = {
                val target = selectedWalletItem.wallet
                selectedWalletId = null
                editingWallet = target
            },
            onReconcile = {
                reconcilingWalletItem = selectedWalletItem
            },
            onToggleDefault = {
                val id = selectedWalletItem.wallet.id
                onSetDefaultWallet(if (uiState.defaultWalletId == id) null else id)
            },
            onToggleArchive = {
                onToggleArchiveWallet(selectedWalletItem.wallet.id, !selectedWalletItem.wallet.isArchived)
            },
            onDeleteTransfer = onDeleteTransfer
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Dompet & Saldo",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("btn_dompet_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Kembali"
                        )
                    }
                },
                actions = {
                    if (activeWallets.size >= 2) {
                        TextButton(
                            onClick = { showTransferDialog = true },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("btn_top_wallet_transfer")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.SwapHoriz,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Transfer",
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(start = 4.dp)
                            )
                        }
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
                    .widthIn(max = 760.dp)
                    .testTag("dompet_screen_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    CloudFeedbackBanner(
                        errorMessage = uiState.cloudErrorMessage,
                        statusMessage = uiState.cloudStatusMessage,
                        onDismiss = onDismissMessages
                    )
                }

                item {
                    SoftNeumorphicCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Total Saldo Dompet Aktif",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                ArchiveStampBadge(
                                    label = "${activeWalletItems.size} dompet aktif",
                                    accentColor = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = RupiahFormatter.format(totalActiveBalance),
                                style = TabularAmountDisplay,
                                color = if (totalActiveBalance >= 0L) MaterialTheme.colorScheme.onSurface else finColors.expense,
                                modifier = Modifier.testTag("dompet_total_balance")
                            )
                            Text(
                                text = "Transfer antar dompet dicatat terpisah dan tidak mengubah total pemasukan, pengeluaran, atau laporan arus kas.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (uiState.unallocatedSummary.hasUnallocated) {
                    item {
                        SoftNeumorphicCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dompet_unallocated_card"),
                            containerColor = finColors.warningContainer.copy(alpha = if (finColors.isDark) 0.4f else 0.65f)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.WarningAmber,
                                        contentDescription = null,
                                        tint = finColors.warning,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "${uiState.unallocatedSummary.count} Transaksi Belum Dialokasikan",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    text = "Saldo dompet belum lengkap karena ${uiState.unallocatedSummary.count} transaksi lama (total ${RupiahFormatter.format(uiState.unallocatedSummary.totalAbsoluteNominalRupiah)}) belum dialokasikan. Transaksi lama tetap dihitung di laporan total dan tidak dipindahkan otomatis.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Button(
                                    onClick = { showUnallocatedDialog = true },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("btn_review_unallocated_from_wallet")
                                ) {
                                    Text(
                                        text = "Tinjau & Alokasikan ke Dompet",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { showCreateWalletDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("btn_add_wallet")
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Tambah Dompet",
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(start = 6.dp)
                            )
                        }
                        OutlinedButton(
                            onClick = { showTransferDialog = true },
                            enabled = activeWallets.size >= 2,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("btn_open_wallet_transfer")
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.CompareArrows, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Transfer Dompet",
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(start = 6.dp)
                            )
                        }
                    }
                }

                item {
                    Text(
                        text = "Dompet Aktif",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                if (activeWalletItems.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "Belum Ada Dompet Aktif",
                            description = "Tambahkan dompet baru atau aktifkan dompet dari daftar arsip.",
                            actionLabel = "Tambah Dompet",
                            onActionClick = { showCreateWalletDialog = true }
                        )
                    }
                } else {
                    items(activeWalletItems, key = { it.wallet.id }) { item ->
                        WalletSummaryCard(
                            item = item,
                            isDefault = uiState.defaultWalletId == item.wallet.id,
                            onClick = { selectedWalletId = item.wallet.id }
                        )
                    }
                }

                if (archivedWalletItems.isNotEmpty()) {
                    item {
                        SoftNeumorphicInset(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showArchivedSection = !showArchivedSection }
                                .testTag("btn_toggle_archived_wallets"),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Archive,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Dompet Diarsipkan (${archivedWalletItems.size})",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Icon(
                                    imageVector = if (showArchivedSection) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                    contentDescription = if (showArchivedSection) "Sembunyikan arsip" else "Tampilkan arsip"
                                )
                            }
                        }
                    }

                    if (showArchivedSection) {
                        items(archivedWalletItems, key = { it.wallet.id }) { item ->
                            WalletSummaryCard(
                                item = item,
                                onClick = { selectedWalletId = item.wallet.id }
                            )
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WalletSummaryCard(
    item: WalletBalanceItem,
    isDefault: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val finColors = LocalFinanceColors.current
    val wallet = item.wallet
    val icon = walletTypeIcon(wallet.walletType)
    val accent = when (wallet.walletType) {
        WalletType.CASH -> finColors.income
        WalletType.FAMILY_ACCOUNT -> MaterialTheme.colorScheme.secondary
        WalletType.DIGITAL_WALLET -> finColors.info
        WalletType.CUSTOM -> MaterialTheme.colorScheme.primary
    }

    SoftNeumorphicCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("wallet_card_${wallet.id}"),
        onClick = onClick,
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(accent.copy(alpha = 0.12f))
                            .border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = wallet.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = wallet.walletType.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(accent.copy(alpha = 0.1f))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                            if (wallet.ownerName.isNotBlank()) {
                                Text(
                                    text = wallet.ownerName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(finColors.sunkenSurface)
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                            if (isDefault && !wallet.isArchived) {
                                Text(
                                    text = "Default",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer)
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                        .testTag("wallet_default_badge_${wallet.id}")
                                )
                            }
                            if (wallet.isArchived) {
                                Text(
                                    text = "Diarsipkan",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = finColors.warning,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(finColors.warningContainer)
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                            if (item.needsBalanceReview) {
                                Text(
                                    text = "Perlu ditinjau",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = finColors.expense,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(finColors.warningContainer)
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                        .testTag("wallet_review_badge_${wallet.id}")
                                )
                            }
                        }
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = RupiahFormatter.format(item.currentBalanceRupiah),
                        style = TabularAmountLarge,
                        color = if (item.currentBalanceRupiah >= 0L) MaterialTheme.colorScheme.onSurface else finColors.expense
                    )
                    Text(
                        text = "${item.transactionCount} trx • ${item.transferCount} transfer",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (item.needsBalanceReview) {
                Text(
                    text = "Saldo negatif tercatat sebelumnya — transaksi keluar baru diblokir hingga saldo mencukupi atau direkonsiliasi.",
                    style = MaterialTheme.typography.labelSmall,
                    color = finColors.expense
                )
            }

            if (item.lockedForGoalsRupiah > 0L) {
                Text(
                    text = "Dikunci untuk tujuan: ${RupiahFormatter.format(item.lockedForGoalsRupiah)} • Bisa dibelanjakan: ${RupiahFormatter.format(item.spendableBalanceRupiah)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = finColors.info
                )
            } else if (item.earmarkedForGoalsRupiah > 0L) {
                Text(
                    text = "Dialokasikan virtual ke tujuan: ${RupiahFormatter.format(item.earmarkedForGoalsRupiah)} • Saldo bebas: ${RupiahFormatter.format(item.availableUnallocatedBalanceRupiah)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = finColors.info
                )
            }

            if (wallet.lastActualBalanceRupiah != null) {
                val diff = item.actualBalanceDiscrepancyRupiah ?: 0L
                val dateLabel = DateUtils.formatShortDate(wallet.lastReconciledEpochDay ?: 0L)
                Text(
                    text = "Cek aktual ($dateLabel): ${RupiahFormatter.format(wallet.lastActualBalanceRupiah)} • Selisih ${RupiahFormatter.format(diff, includeSign = true)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (diff == 0L) finColors.income else finColors.warning
                )
            } else if (item.needsReconciliationReminder) {
                Text(
                    text = "Belum pernah dicocokkan dengan saldo aktual (pencatatan manual)",
                    style = MaterialTheme.typography.labelSmall,
                    color = finColors.warning
                )
            }

            if (wallet.note.isNotBlank()) {
                Text(
                    text = wallet.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Saldo awal ${RupiahFormatter.format(wallet.initialBalanceRupiah)} per ${DateUtils.formatShortDate(wallet.initialBalanceDateEpochDay)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                )
                Text(
                    text = "Rincian >",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun WalletDetailSheet(
    item: WalletBalanceItem,
    reconciliationLogs: List<com.example.model.WalletReconciliationLog>,
    isDefaultWallet: Boolean,
    canArchive: Boolean,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onReconcile: () -> Unit,
    onToggleDefault: () -> Unit,
    onToggleArchive: () -> Unit,
    onDeleteTransfer: (String) -> Unit
) {
    val finColors = LocalFinanceColors.current
    val wallet = item.wallet
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = wallet.name,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ArchiveStampBadge(label = wallet.walletType.label)
                        if (isDefaultWallet && !wallet.isArchived) {
                            ArchiveStampBadge(label = "Default", accentColor = MaterialTheme.colorScheme.primary)
                        }
                        if (wallet.ownerName.isNotBlank()) {
                            ArchiveStampBadge(label = wallet.ownerName, accentColor = MaterialTheme.colorScheme.secondary)
                        }
                        if (wallet.isArchived) {
                            ArchiveStampBadge(label = "Diarsipkan", accentColor = finColors.warning)
                        }
                        if (item.needsBalanceReview) {
                            ArchiveStampBadge(label = "Perlu ditinjau", accentColor = finColors.expense)
                        }
                    }
                }
                Text(
                    text = RupiahFormatter.format(item.currentBalanceRupiah),
                    style = TabularAmountLarge,
                    color = if (item.currentBalanceRupiah >= 0L) MaterialTheme.colorScheme.onSurface else finColors.expense
                )
            }

            if (item.needsBalanceReview) {
                SoftNeumorphicInset(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Dompet ini bersaldo negatif sebelum aturan validasi diterapkan. Riwayat lama tetap utuh, namun transaksi keluar baru diblokir sampai saldo mencukupi atau Anda melakukan pencocokan saldo.",
                        style = MaterialTheme.typography.labelSmall,
                        color = finColors.expense
                    )
                }
            }

            if (wallet.note.isNotBlank()) {
                Text(
                    text = wallet.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            SoftNeumorphicInset(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    DetailMetricRow("Saldo awal (${DateUtils.formatShortDate(wallet.initialBalanceDateEpochDay)})", RupiahFormatter.format(wallet.initialBalanceRupiah))
                    DetailMetricRow("Pemasukan di dompet", "+ ${RupiahFormatter.format(item.totalIncomeRupiah)}", finColors.income)
                    DetailMetricRow("Pengeluaran di dompet", "- ${RupiahFormatter.format(item.totalExpenseRupiah)}", finColors.expense)
                    DetailMetricRow("Transfer masuk", "+ ${RupiahFormatter.format(item.totalTransferInRupiah)}", finColors.info)
                    DetailMetricRow("Transfer keluar", "- ${RupiahFormatter.format(item.totalTransferOutRupiah)}", MaterialTheme.colorScheme.onSurfaceVariant)
                    if (item.earmarkedForGoalsRupiah > 0L || item.lockedForGoalsRupiah > 0L) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        if (item.earmarkedForGoalsRupiah > 0L) {
                            DetailMetricRow("Dialokasikan virtual tujuan", RupiahFormatter.format(item.earmarkedForGoalsRupiah), finColors.info)
                        }
                        if (item.lockedForGoalsRupiah > 0L) {
                            DetailMetricRow("Dikunci untuk tujuan", RupiahFormatter.format(item.lockedForGoalsRupiah), finColors.warning)
                        }
                        DetailMetricRow("Saldo siap dibelanjakan", RupiahFormatter.format(item.spendableBalanceRupiah))
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                    if (wallet.lastActualBalanceRupiah != null) {
                        val diff = item.actualBalanceDiscrepancyRupiah ?: 0L
                        DetailMetricRow(
                            "Saldo aktual (${DateUtils.formatShortDate(wallet.lastReconciledEpochDay ?: 0L)})",
                            RupiahFormatter.format(wallet.lastActualBalanceRupiah)
                        )
                        DetailMetricRow(
                            "Selisih terhadap saldo tercatat",
                            RupiahFormatter.format(diff, includeSign = true),
                            if (diff == 0L) finColors.income else finColors.warning
                        )
                    } else {
                        Text(
                            text = "Pencocokan saldo aktual belum pernah dicatat. Pemeriksaan bersifat manual (tidak terhubung real-time ke bank/e-wallet).",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (item.preInitialTransactionCount > 0) {
                        Text(
                            text = "Catatan: ${item.preInitialTransactionCount} transaksi sebelum tanggal saldo awal tetap tampil di riwayat tanpa mengubah saldo.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Button(
                onClick = onReconcile,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("btn_reconcile_wallet_detail")
            ) {
                Icon(Icons.Outlined.FactCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("Cocokkan Saldo Aktual", modifier = Modifier.padding(start = 6.dp))
            }

            if (!wallet.isArchived) {
                OutlinedButton(
                    onClick = onToggleDefault,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("btn_toggle_default_wallet")
                ) {
                    Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(
                        text = if (isDefaultWallet) "Hapus Dompet Default" else "Jadikan Dompet Default",
                        modifier = Modifier.padding(start = 6.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onEdit,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("btn_edit_wallet_detail")
                ) {
                    Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("Ubah Dompet", modifier = Modifier.padding(start = 6.dp))
                }
                OutlinedButton(
                    onClick = onToggleArchive,
                    enabled = wallet.isArchived || canArchive,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("btn_archive_wallet_detail")
                ) {
                    Icon(
                        imageVector = if (wallet.isArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (wallet.isArchived) "Aktifkan" else "Arsipkan",
                        modifier = Modifier.padding(start = 6.dp)
                    )
                }
            }

            if (reconciliationLogs.isNotEmpty()) {
                Text(
                    text = "Riwayat Pencocokan Saldo (${reconciliationLogs.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                reconciliationLogs.take(3).forEach { log ->
                    SoftNeumorphicInset(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(10.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = DateUtils.formatShortDate(log.checkedDateEpochDay),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Selisih ${RupiahFormatter.format(log.discrepancyRupiah, includeSign = true)}",
                                    style = TabularAmountSmall,
                                    color = if (log.discrepancyRupiah == 0L) finColors.income else finColors.warning
                                )
                            }
                            Text(
                                text = "Tercatat ${RupiahFormatter.format(log.ledgerBalanceRupiah)} • Aktual ${RupiahFormatter.format(log.actualBalanceRupiah)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = log.reason,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Text(
                text = "Riwayat & Saldo Berjalan (${item.historyEntries.size})",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (item.historyEntries.isEmpty()) {
                SoftNeumorphicInset(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Belum ada transaksi atau transfer pada dompet ini.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(item.historyEntries, key = { it.id }) { entry ->
                        val deltaColor = when {
                            entry.isTransfer -> finColors.info
                            entry.deltaRupiah >= 0L -> finColors.income
                            else -> finColors.expense
                        }
                        SoftNeumorphicInset(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = entry.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${DateUtils.formatShortDate(entry.dateEpochDay)} • ${entry.subtitle}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = RupiahFormatter.format(entry.deltaRupiah, includeSign = true),
                                            style = TabularAmountSmall,
                                            color = deltaColor
                                        )
                                        Text(
                                            text = if (entry.balanceAfterRupiah != null) {
                                                "Saldo ${RupiahFormatter.format(entry.balanceAfterRupiah)}"
                                            } else {
                                                "Di luar saldo awal"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (entry.isTransfer && entry.sourceTransferId != null) {
                                        IconButton(
                                            onClick = { onDeleteTransfer(entry.sourceTransferId) },
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = "Hapus transfer",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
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
    }
}

@Composable
private fun DetailMetricRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = TabularAmountSmall,
            color = valueColor
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun WalletEditorDialog(
    existingWallet: Wallet?,
    referenceDay: Long,
    onDismiss: () -> Unit,
    onConfirm: (
        name: String,
        type: WalletType,
        initialBalanceRupiah: Long,
        initialBalanceDateEpochDay: Long,
        ownerName: String,
        note: String
    ) -> Unit
) {
    var name by remember(existingWallet) { mutableStateOf(existingWallet?.name ?: "") }
    var walletType by remember(existingWallet) {
        mutableStateOf(existingWallet?.walletType ?: WalletType.CUSTOM)
    }
    var initialBalanceText by remember(existingWallet) {
        mutableStateOf(existingWallet?.initialBalanceRupiah?.toString() ?: "0")
    }
    var initialDateEpochDay by remember(existingWallet) {
        mutableLongStateOf(existingWallet?.initialBalanceDateEpochDay ?: referenceDay)
    }
    var ownerName by remember(existingWallet) { mutableStateOf(existingWallet?.ownerName ?: "") }
    var note by remember(existingWallet) { mutableStateOf(existingWallet?.note ?: "") }
    var showDatePicker by remember { mutableStateOf(false) }

    if (showDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = initialDateEpochDay * 86_400_000L)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { initialDateEpochDay = it / 86_400_000L }
                    showDatePicker = false
                }) { Text("Pilih") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Batal") }
            }
        ) {
            DatePicker(state = state)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (existingWallet == null) "Tambah Dompet Baru" else "Ubah Dompet")
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Dompet") },
                    placeholder = { Text("Contoh: Tabungan Pendidikan / Kas Toko") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_wallet_name")
                )

                if (existingWallet == null || !existingWallet.isBuiltIn) {
                    Text("Jenis Dompet", style = MaterialTheme.typography.labelMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        WalletType.entries.forEach { t ->
                            val selected = walletType == t
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                                    .border(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable { walletType = t }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = t.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = initialBalanceText,
                    onValueChange = { raw -> initialBalanceText = raw.filter { it.isDigit() } },
                    label = { Text("Saldo Awal (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_wallet_initial_balance")
                )

                OutlinedButton(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Outlined.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(
                        text = "Tanggal saldo awal: ${DateUtils.formatShortDate(initialDateEpochDay)}",
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }

                OutlinedTextField(
                    value = ownerName,
                    onValueChange = { ownerName = it },
                    label = { Text("Pemilik / Anggota Keluarga (Opsional)") },
                    placeholder = { Text("Contoh: Ibu / Ayah / Bersama") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Catatan Penggunaan (Opsional)") },
                    placeholder = { Text("Contoh: Kebutuhan rumah tangga & sekolah") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsedBalance = initialBalanceText.toLongOrNull() ?: 0L
                    onConfirm(name, walletType, parsedBalance, initialDateEpochDay, ownerName, note)
                },
                enabled = name.trim().isNotBlank(),
                modifier = Modifier.testTag("btn_confirm_save_wallet")
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WalletTransferDialog(
    activeWalletItems: List<WalletBalanceItem>,
    goalSummaries: List<com.example.model.GoalSummaryItem>,
    referenceDay: Long,
    initialToWalletId: String? = null,
    selectedAlternativeWalletEvent: Pair<Long, String>? = null,
    onDismiss: () -> Unit,
    onConfirm: (
        fromWalletId: String,
        toWalletId: String,
        amountRupiah: Long,
        dateEpochDay: Long,
        note: String,
        feeRupiah: Long,
        linkedGoalId: String?
    ) -> Boolean
) {
    val finColors = LocalFinanceColors.current
    val activeWallets = remember(activeWalletItems) { activeWalletItems.map { it.wallet } }
    val resolvedToId = remember(initialToWalletId, activeWallets) {
        initialToWalletId?.takeIf { id -> activeWallets.any { it.id == id } }
            ?: activeWallets.getOrNull(1)?.id
            ?: ""
    }
    var fromId by remember(activeWallets, resolvedToId) {
        val preferredSource = activeWalletItems
            .firstOrNull { it.wallet.id != resolvedToId && it.spendableBalanceRupiah > 0L }?.wallet?.id
            ?: activeWallets.firstOrNull { it.id != resolvedToId }?.id
            ?: activeWallets.firstOrNull()?.id
            ?: ""
        mutableStateOf(preferredSource)
    }
    var toId by remember(activeWallets, resolvedToId) {
        val target = if (resolvedToId == fromId) {
            activeWallets.firstOrNull { it.id != fromId }?.id ?: ""
        } else {
            resolvedToId
        }
        mutableStateOf(target)
    }
    var amountText by remember { mutableStateOf("") }
    var feeText by remember { mutableStateOf("") }
    var selectedGoalId by remember { mutableStateOf<String?>(null) }
    var dateEpochDay by remember { mutableLongStateOf(referenceDay) }
    var note by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }

    LaunchedEffect(selectedAlternativeWalletEvent) {
        val altId = selectedAlternativeWalletEvent?.second
        if (!altId.isNullOrBlank() && activeWallets.any { it.id == altId }) {
            fromId = altId
            if (toId == altId) {
                toId = activeWallets.firstOrNull { it.id != altId }?.id ?: ""
            }
        }
    }

    if (showDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = dateEpochDay * 86_400_000L)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { dateEpochDay = it / 86_400_000L }
                    showDatePicker = false
                }) { Text("Pilih") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Batal") } }
        ) {
            DatePicker(state = state)
        }
    }

    val amount = amountText.toLongOrNull() ?: 0L
    val fee = feeText.toLongOrNull() ?: 0L
    val isValid = fromId.isNotBlank() && toId.isNotBlank() && fromId != toId && amount > 0L

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Transfer Antar Dompet") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SoftNeumorphicInset(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Pemindahan saldo antar dompet ini tidak dihitung sebagai pemasukan atau pengeluaran di laporan keuangan.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text("Dari Dompet:", style = MaterialTheme.typography.labelMedium)
                activeWalletItems.forEach { item ->
                    val selected = item.wallet.id == fromId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                            .clickable {
                                fromId = item.wallet.id
                                if (toId == item.wallet.id) {
                                    toId = activeWallets.firstOrNull { it.id != item.wallet.id }?.id ?: ""
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.wallet.name, style = MaterialTheme.typography.labelLarge)
                            if (item.needsBalanceReview) {
                                Text("Perlu ditinjau", style = MaterialTheme.typography.labelSmall, color = finColors.expense)
                            }
                        }
                        Text(
                            text = RupiahFormatter.format(item.spendableBalanceRupiah),
                            style = TabularAmountSmall,
                            color = if (item.needsBalanceReview) finColors.expense else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Text("Ke Dompet:", style = MaterialTheme.typography.labelMedium)
                activeWalletItems.filter { it.wallet.id != fromId }.forEach { item ->
                    val selected = item.wallet.id == toId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { toId = item.wallet.id }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(item.wallet.name, style = MaterialTheme.typography.labelLarge)
                        Text(RupiahFormatter.format(item.currentBalanceRupiah), style = TabularAmountSmall)
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { raw -> amountText = raw.filter { it.isDigit() } },
                    label = { Text("Nominal Transfer (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_transfer_amount")
                )

                OutlinedTextField(
                    value = feeText,
                    onValueChange = { raw -> feeText = raw.filter { it.isDigit() } },
                    label = { Text("Biaya Admin Transfer (Opsional, Rp)") },
                    supportingText = {
                        Text("Dicatat sebagai transaksi biaya admin terpisah agar tidak memotong ganda.")
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_transfer_fee")
                )

                if (goalSummaries.isNotEmpty()) {
                    Text("Tautkan ke Tujuan Dana (Opsional):", style = MaterialTheme.typography.labelMedium)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selectedGoalId == null) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                                .clickable { selectedGoalId = null }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Tanpa tautan tujuan", style = MaterialTheme.typography.labelMedium)
                        }
                        goalSummaries.forEach { g ->
                            val selected = selectedGoalId == g.goal.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable { selectedGoalId = g.goal.id }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(g.goal.title, style = MaterialTheme.typography.labelMedium)
                                Text(
                                    RupiahFormatter.formatCompact(g.collectedRupiah),
                                    style = TabularAmountSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Outlined.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("Tanggal: ${DateUtils.formatShortDate(dateEpochDay)}", modifier = Modifier.padding(start = 8.dp))
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Catatan (Opsional)") },
                    placeholder = { Text("Contoh: Tarik tunai atau isi ulang e-wallet") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(fromId, toId, amount, dateEpochDay, note, fee, selectedGoalId) },
                enabled = isValid,
                modifier = Modifier.testTag("btn_confirm_wallet_transfer")
            ) {
                Text("Catat Transfer")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WalletReconciliationDialog(
    item: WalletBalanceItem,
    referenceDay: Long,
    onDismiss: () -> Unit,
    onConfirm: (
        actualBalanceRupiah: Long,
        reason: String,
        recordAdjustmentTx: Boolean,
        checkedDateEpochDay: Long
    ) -> Unit
) {
    val finColors = LocalFinanceColors.current
    var actualBalanceText by remember(item) {
        mutableStateOf(item.currentBalanceRupiah.coerceAtLeast(0L).toString())
    }
    var reason by remember { mutableStateOf("") }
    var recordAdjustmentTx by remember { mutableStateOf(false) }
    var checkedDateEpochDay by remember { mutableLongStateOf(referenceDay) }
    var showDatePicker by remember { mutableStateOf(false) }

    if (showDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = DateUtils.epochDayToUtcMillis(checkedDateEpochDay))
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { checkedDateEpochDay = DateUtils.millisToEpochDay(it) }
                    showDatePicker = false
                }) { Text("Pilih") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Batal") } }
        ) {
            DatePicker(state = state)
        }
    }

    val actualBalance = actualBalanceText.toLongOrNull() ?: 0L
    val discrepancy = actualBalance - item.currentBalanceRupiah
    val hasValidActual = actualBalanceText.isNotBlank()
    val needsReason = discrepancy != 0L && reason.isBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Cocokkan Saldo: ${item.wallet.name}") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SoftNeumorphicInset(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Pencatatan manual — aplikasi tidak tersambung secara real-time dengan bank atau e-wallet. Transaksi lama tidak akan diubah.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Saldo tercatat saat ini: ${RupiahFormatter.format(item.currentBalanceRupiah)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                OutlinedTextField(
                    value = actualBalanceText,
                    onValueChange = { raw -> actualBalanceText = raw.filter { it.isDigit() } },
                    label = { Text("Saldo Aktual Menurut Rekening/Dompet (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_reconcile_actual_balance")
                )

                if (hasValidActual) {
                    SoftNeumorphicInset(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Selisih:", style = MaterialTheme.typography.labelMedium)
                            Text(
                                text = RupiahFormatter.format(discrepancy, includeSign = true),
                                style = TabularAmountSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (discrepancy == 0L) finColors.income else finColors.warning
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Outlined.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("Tanggal cek: ${DateUtils.formatShortDate(checkedDateEpochDay)}", modifier = Modifier.padding(start = 8.dp))
                }

                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = {
                        Text(if (discrepancy != 0L) "Alasan / Keterangan Selisih (Wajib)" else "Catatan Pengecekan (Opsional)")
                    },
                    placeholder = { Text("Contoh: Ada biaya admin bank / uang receh belum tercatat") },
                    isError = needsReason,
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_reconcile_reason")
                )

                if (discrepancy != 0L) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { recordAdjustmentTx = !recordAdjustmentTx }
                            .testTag("checkbox_reconcile_adjustment_tx")
                    ) {
                        Checkbox(
                            checked = recordAdjustmentTx,
                            onCheckedChange = { recordAdjustmentTx = it }
                        )
                        Text(
                            text = "Catat transaksi penyesuaian saldo baru (${RupiahFormatter.format(kotlin.math.abs(discrepancy))}) agar saldo tercatat sama dengan aktual. Transaksi lama tetap utuh.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(actualBalance, reason, recordAdjustmentTx, checkedDateEpochDay)
                },
                enabled = hasValidActual && !needsReason,
                modifier = Modifier.testTag("btn_confirm_wallet_reconcile")
            ) {
                Text("Simpan Pengecekan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LegacyAllocationDialog(
    unallocatedTransactions: List<Transaction>,
    activeWallets: List<Wallet>,
    categoryMap: Map<String, com.example.model.Category>,
    onAllocateSingle: (txId: String, targetWalletId: String) -> Unit,
    onAllocateBatch: (txIds: List<String>, targetWalletId: String) -> Unit,
    onDismiss: () -> Unit
) {
    val finColors = LocalFinanceColors.current
    var batchWalletId by remember(activeWallets) { mutableStateOf(activeWallets.firstOrNull()?.id ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Alokasikan Transaksi Lama") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SoftNeumorphicInset(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = finColors.info,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Hanya menetapkan dompet untuk transaksi sebelum pembaruan. Nominal, tanggal, kategori, dan catatan tetap sama.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                if (unallocatedTransactions.isEmpty()) {
                    Text(
                        text = "Semua transaksi sudah dialokasikan ke dompet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = finColors.income
                    )
                } else {
                    if (activeWallets.isNotEmpty() && unallocatedTransactions.size > 1) {
                        SoftNeumorphicInset(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Atau alokasikan semua (${unallocatedTransactions.size}) sekaligus ke:",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    activeWallets.forEach { w ->
                                        val selected = w.id == batchWalletId
                                        Box(
                                            modifier = Modifier
                                                .heightIn(min = 44.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface)
                                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
                                                .clickable { batchWalletId = w.id }
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = w.name,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                                Button(
                                    onClick = {
                                        if (batchWalletId.isNotBlank()) {
                                            onAllocateBatch(unallocatedTransactions.map { it.id }, batchWalletId)
                                        }
                                    },
                                    enabled = batchWalletId.isNotBlank(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("btn_allocate_all_legacy")
                                ) {
                                    Text("Alokasikan Semua ke Dompet Pilihan")
                                }
                            }
                        }
                    }

                    HorizontalDivider()

                    unallocatedTransactions.forEach { tx ->
                        val catName = categoryMap[tx.categoryId]?.name ?: "Transaksi"
                        val signAmount = RupiahFormatter.format(
                            if (tx.type == TransactionType.INCOME) tx.amountRupiah else -tx.amountRupiah,
                            includeSign = true
                        )
                        SoftNeumorphicInset(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(10.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                                        Text(
                                            text = tx.note.ifBlank { catName },
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${DateUtils.formatShortDate(tx.dateEpochDay)} • $catName",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = signAmount,
                                        style = TabularAmountSmall,
                                        color = if (tx.type == TransactionType.INCOME) finColors.income else finColors.expense
                                    )
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    activeWallets.forEach { w ->
                                        OutlinedButton(
                                            onClick = { onAllocateSingle(tx.id, w.id) },
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier
                                                .heightIn(min = 44.dp)
                                                .testTag("btn_alloc_${tx.id}_${w.id}")
                                        ) {
                                            Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Text(
                                                text = w.name,
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(start = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Selesai") }
        }
    )
}

fun walletTypeIcon(type: WalletType): ImageVector = when (type) {
    WalletType.CASH -> Icons.Outlined.Payments
    WalletType.FAMILY_ACCOUNT -> Icons.Outlined.AccountBalance
    WalletType.DIGITAL_WALLET -> Icons.Outlined.PhoneAndroid
    WalletType.CUSTOM -> Icons.Outlined.AccountBalanceWallet
}
