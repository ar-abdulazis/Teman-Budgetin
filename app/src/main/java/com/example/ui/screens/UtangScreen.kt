package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.calculation.DateUtils
import com.example.calculation.FinanceCalculator
import com.example.calculation.RupiahFormatter
import com.example.calculation.TransactionValidator
import com.example.model.DateRange
import com.example.model.DebtKind
import com.example.model.DebtPriority
import com.example.model.DebtSortOrder
import com.example.model.DebtSummaryItem
import com.example.ui.components.CloudFeedbackBanner
import com.example.ui.components.CustomDateRangePickerDialog
import com.example.ui.components.DataModeBanner
import com.example.ui.components.DataSourceModePill
import com.example.ui.components.DateFilterChipsRow
import com.example.ui.components.DebtPaymentRecommendationCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ListDateFilter
import com.example.ui.components.ScreenLoadingIndicator
import com.example.ui.components.SearchInputField
import com.example.ui.components.SoftNeumorphicCard
import com.example.ui.components.SoftNeumorphicInset
import com.example.ui.components.SyncStatusPill
import com.example.ui.components.matchesDateFilter
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.TabularAmountLarge
import com.example.viewmodel.MainUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun UtangScreen(
    uiState: MainUiState,
    onBack: () -> Unit,
    onToggleDemoMode: (Boolean) -> Unit,
    onSaveDebt: (
        existingId: String?,
        kind: DebtKind,
        partyName: String,
        initialPrincipalRupiah: Long,
        dueDateEpochDay: Long?,
        scheduleLabel: String,
        note: String,
        priority: DebtPriority,
        monthlyInterestPercent: Double?,
        latePenaltyRupiah: Long?,
        minimumPaymentRupiah: Long?,
        sourceWalletId: String?,
        deductFromWalletOnCreate: Boolean
    ) -> Boolean,
    onRecordPayment: (
        debtId: String,
        amountRupiah: Long,
        paidDateEpochDay: Long,
        note: String,
        alsoRecordTransaction: Boolean,
        accountId: String,
        interestOrFeeRupiah: Long
    ) -> Boolean,
    onDeleteDebt: (debtId: String) -> Unit,
    onDismissCloudMessages: () -> Unit = {},
    onRetrySync: () -> Unit = {},
    onOpenSyncCenter: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val finColors = LocalFinanceColors.current
    val allDebts = uiState.debtSummaries

    var searchQuery by remember { mutableStateOf("") }
    var kindFilter by remember { mutableStateOf<DebtKind?>(null) }
    var priorityFilter by remember { mutableStateOf<DebtPriority?>(null) }
    var dateFilter by remember { mutableStateOf(ListDateFilter.ALL) }
    var customRange by remember {
        mutableStateOf(DateRange(uiState.referenceDay - 30L, uiState.referenceDay + 90L))
    }
    var showRangeDialog by remember { mutableStateOf(false) }
    var sortOrder by remember { mutableStateOf(DebtSortOrder.DEFAULT) }

    val displayedDebts = remember(
        allDebts,
        searchQuery,
        kindFilter,
        priorityFilter,
        dateFilter,
        customRange,
        sortOrder,
        uiState.referenceDay
    ) {
        val q = searchQuery.trim().lowercase()
        val filtered = allDebts.filter { item ->
            val matchesSearch = q.isEmpty() ||
                item.debt.partyName.lowercase().contains(q) ||
                item.debt.scheduleLabel.lowercase().contains(q) ||
                item.debt.note.lowercase().contains(q)
            val matchesKind = kindFilter == null || item.debt.kind == kindFilter
            val matchesPriority = priorityFilter == null || item.debt.priority == priorityFilter
            val matchesDate = matchesDateFilter(item.debt.dueDateEpochDay, dateFilter, customRange, uiState.referenceDay)
            matchesSearch && matchesKind && matchesPriority && matchesDate
        }
        FinanceCalculator.sortDebtSummaries(filtered, sortOrder)
    }

    val selectableWallets = remember(uiState.wallets, uiState.accounts) {
        uiState.wallets.filter { !it.isArchived }.map { it.toAccount() }.ifEmpty { uiState.accounts }
    }

    var showDebtDialog by remember { mutableStateOf(false) }
    var editingDebt by remember { mutableStateOf<DebtSummaryItem?>(null) }
    var kindInput by remember { mutableStateOf(DebtKind.DEBT) }
    var partyInput by remember { mutableStateOf("") }
    var principalInput by remember { mutableStateOf("") }
    var scheduleInput by remember { mutableStateOf("") }
    var noteInput by remember { mutableStateOf("") }
    var priorityInput by remember { mutableStateOf(DebtPriority.MEDIUM) }
    var interestInput by remember { mutableStateOf("") }
    var penaltyInput by remember { mutableStateOf("") }
    var minPaymentInput by remember { mutableStateOf("") }
    var hasDueDate by remember { mutableStateOf(true) }
    var dueDateEpochDay by remember { mutableLongStateOf(uiState.referenceDay + 30L) }
    var showDueDatePicker by remember { mutableStateOf(false) }
    var deductWalletOnCreate by remember { mutableStateOf(false) }
    var sourceWalletId by remember(selectableWallets) {
        mutableStateOf(selectableWallets.firstOrNull()?.id ?: "")
    }
    var debtFormError by remember { mutableStateOf<String?>(null) }

    var paymentTargetDebt by remember { mutableStateOf<DebtSummaryItem?>(null) }
    var payAmountInput by remember { mutableStateOf("") }
    var payInterestInput by remember { mutableStateOf("") }
    var payNoteInput by remember { mutableStateOf("") }
    var payDateEpochDay by remember { mutableLongStateOf(uiState.referenceDay) }
    var showPayDatePicker by remember { mutableStateOf(false) }
    var alsoRecordTx by remember { mutableStateOf(true) }
    var selectedAccountId by remember(selectableWallets) {
        mutableStateOf(selectableWallets.firstOrNull()?.id ?: "")
    }
    var payError by remember { mutableStateOf<String?>(null) }

    androidx.compose.runtime.LaunchedEffect(uiState.selectedAlternativeWalletEvent) {
        val altId = uiState.selectedAlternativeWalletEvent?.second
        if (!altId.isNullOrBlank() && selectableWallets.any { it.id == altId }) {
            if (showDebtDialog) sourceWalletId = altId
            if (paymentTargetDebt != null) selectedAccountId = altId
        }
    }

    var pendingDeleteDebt by remember { mutableStateOf<DebtSummaryItem?>(null) }

    fun openAddDebt() {
        editingDebt = null
        kindInput = DebtKind.DEBT
        partyInput = ""
        principalInput = ""
        scheduleInput = "Cicilan bulanan"
        noteInput = ""
        priorityInput = DebtPriority.MEDIUM
        interestInput = ""
        penaltyInput = ""
        minPaymentInput = ""
        hasDueDate = true
        dueDateEpochDay = uiState.referenceDay + 30L
        deductWalletOnCreate = false
        sourceWalletId = selectableWallets.firstOrNull()?.id ?: ""
        debtFormError = null
        showDebtDialog = true
    }

    fun openEditDebt(item: DebtSummaryItem) {
        editingDebt = item
        kindInput = item.debt.kind
        partyInput = item.debt.partyName
        principalInput = item.debt.initialPrincipalRupiah.toString()
        scheduleInput = item.debt.scheduleLabel
        noteInput = item.debt.note
        priorityInput = item.debt.priority
        interestInput = item.debt.monthlyInterestPercent?.toString() ?: ""
        penaltyInput = item.debt.latePenaltyRupiah?.toString() ?: ""
        minPaymentInput = item.debt.minimumPaymentRupiah?.toString() ?: ""
        hasDueDate = item.debt.dueDateEpochDay != null
        dueDateEpochDay = item.debt.dueDateEpochDay ?: (uiState.referenceDay + 30L)
        deductWalletOnCreate = false
        sourceWalletId = item.debt.sourceWalletId ?: selectableWallets.firstOrNull()?.id ?: ""
        debtFormError = null
        showDebtDialog = true
    }

    if (showRangeDialog) {
        CustomDateRangePickerDialog(
            initialRange = customRange,
            onDismiss = { showRangeDialog = false },
            onConfirm = { picked ->
                customRange = picked
                dateFilter = ListDateFilter.CUSTOM
            }
        )
    }

    if (showDueDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateUtils.epochDayToUtcMillis(dueDateEpochDay)
        )
        DatePickerDialog(
            onDismissRequest = { showDueDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let {
                        dueDateEpochDay = DateUtils.millisToEpochDay(it)
                    }
                    showDueDatePicker = false
                }) { Text("Pilih") }
            },
            dismissButton = {
                TextButton(onClick = { showDueDatePicker = false }) { Text("Batal") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showPayDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateUtils.epochDayToUtcMillis(payDateEpochDay)
        )
        DatePickerDialog(
            onDismissRequest = { showPayDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let {
                        payDateEpochDay = DateUtils.millisToEpochDay(it)
                    }
                    showPayDatePicker = false
                }) { Text("Pilih") }
            },
            dismissButton = {
                TextButton(onClick = { showPayDatePicker = false }) { Text("Batal") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showDebtDialog) {
        AlertDialog(
            onDismissRequest = { showDebtDialog = false },
            title = { Text(if (editingDebt == null) "Catat Utang / Piutang" else "Edit Utang / Piutang") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .imePadding(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DebtKind.entries.forEach { k ->
                            val selected = kindInput == k
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) MaterialTheme.colorScheme.primary else finColors.sunkenSurface)
                                    .clickable { kindInput = k }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = k.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = partyInput,
                        onValueChange = { partyInput = it; debtFormError = null },
                        label = { Text("Nama Pihak / Pemberi Pinjaman") },
                        placeholder = { Text("Contoh: Koperasi / Keluarga") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("input_debt_party")
                    )
                    OutlinedTextField(
                        value = principalInput,
                        onValueChange = { principalInput = it.filter { c -> c.isDigit() }.take(12); debtFormError = null },
                        prefix = { Text("Rp ") },
                        label = { Text("Pokok Awal") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("input_debt_principal")
                    )
                    Text("Prioritas Pilihan Anda:", style = MaterialTheme.typography.labelSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DebtPriority.entries.forEach { p ->
                            val selected = priorityInput == p
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) MaterialTheme.colorScheme.primary else finColors.sunkenSurface)
                                    .clickable { priorityInput = p }
                                    .padding(vertical = 8.dp)
                                    .testTag("debt_priority_opt_${p.name.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = p.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = scheduleInput,
                        onValueChange = { scheduleInput = it },
                        label = { Text("Jadwal Pembayaran") },
                        placeholder = { Text("Contoh: Setiap tgl 10") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Tanggal jatuh tempo", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = hasDueDate, onCheckedChange = { hasDueDate = it })
                    }
                    if (hasDueDate) {
                        OutlinedButton(onClick = { showDueDatePicker = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                            Icon(Icons.Outlined.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Jatuh tempo: ${DateUtils.formatShortDate(dueDateEpochDay)}", modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                    OutlinedTextField(
                        value = minPaymentInput,
                        onValueChange = { minPaymentInput = it.filter { c -> c.isDigit() }.take(12) },
                        prefix = { Text("Rp ") },
                        label = { Text("Pembayaran Minimum (Opsional)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = interestInput,
                        onValueChange = { interestInput = it.filter { c -> c.isDigit() || c == '.' }.take(6) },
                        suffix = { Text("% / bln") },
                        label = { Text("Bunga per Bulan (Opsional)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = penaltyInput,
                        onValueChange = { penaltyInput = it.filter { c -> c.isDigit() }.take(12) },
                        prefix = { Text("Rp ") },
                        label = { Text("Denda Keterlambatan (Opsional)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = noteInput,
                        onValueChange = { noteInput = it },
                        label = { Text("Catatan (Opsional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (editingDebt == null && kindInput == DebtKind.RECEABLE) {
                        SoftNeumorphicInset(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Pokok pinjaman yang diberikan (piutang) tidak dihitung sebagai pengeluaran konsumsi.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clickable { deductWalletOnCreate = !deductWalletOnCreate }
                                        .testTag("checkbox_receivable_deduct_wallet")
                                ) {
                                    Checkbox(
                                        checked = deductWalletOnCreate,
                                        onCheckedChange = { deductWalletOnCreate = it }
                                    )
                                    Text(
                                        text = "Potong langsung dari saldo dompet sumber",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                if (deductWalletOnCreate) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("Pilih dompet sumber:", style = MaterialTheme.typography.labelSmall)
                                        selectableWallets.forEach { acc ->
                                            val selected = acc.id == sourceWalletId
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (selected) MaterialTheme.colorScheme.primary else finColors.sunkenSurface)
                                                    .clickable { sourceWalletId = acc.id }
                                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                                contentAlignment = Alignment.CenterStart
                                            ) {
                                                Text(
                                                    text = acc.name,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (debtFormError != null) {
                        Text(debtFormError!!, style = MaterialTheme.typography.bodySmall, color = finColors.expense)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val amtErr = TransactionValidator.validateAmount(principalInput)
                        if (partyInput.isBlank()) {
                            debtFormError = "Nama pihak wajib diisi."
                        } else if (amtErr != null) {
                            debtFormError = amtErr
                        } else if (editingDebt == null && kindInput == DebtKind.RECEABLE && deductWalletOnCreate && sourceWalletId.isBlank()) {
                            debtFormError = "Pilih dompet sumber terlebih dahulu."
                        } else {
                            val ok = onSaveDebt(
                                editingDebt?.debt?.id,
                                kindInput,
                                partyInput,
                                principalInput.toLong(),
                                if (hasDueDate) dueDateEpochDay else null,
                                scheduleInput,
                                noteInput,
                                priorityInput,
                                interestInput.toDoubleOrNull(),
                                penaltyInput.toLongOrNull(),
                                minPaymentInput.toLongOrNull(),
                                if (deductWalletOnCreate) sourceWalletId else null,
                                deductWalletOnCreate
                            )
                            if (ok) {
                                showDebtDialog = false
                            }
                        }
                    },
                    modifier = Modifier.testTag("btn_save_debt")
                ) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { showDebtDialog = false }) { Text("Batal") }
            }
        )
    }

    if (paymentTargetDebt != null) {
        val target = paymentTargetDebt!!
        val isReceivable = target.debt.kind == DebtKind.RECEABLE
        AlertDialog(
            onDismissRequest = { paymentTargetDebt = null },
            title = {
                Text(if (isReceivable) "Terima Pengembalian: ${target.debt.partyName}" else "Catat Pembayaran: ${target.debt.partyName}")
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .imePadding(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Sisa pokok saat ini: ${RupiahFormatter.format(target.remainingPrincipalRupiah)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = payAmountInput,
                        onValueChange = { payAmountInput = it.filter { c -> c.isDigit() }.take(12); payError = null },
                        prefix = { Text("Rp ") },
                        label = { Text("Nominal Pokok Pembayaran") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        isError = payError != null,
                        supportingText = {
                            if (payError != null) Text(payError!!)
                            else {
                                val amt = payAmountInput.toLongOrNull() ?: 0L
                                if (amt > 0L) Text("Terbaca: ${RupiahFormatter.format(amt)}")
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("input_debt_payment_amount")
                    )
                    OutlinedTextField(
                        value = payInterestInput,
                        onValueChange = { payInterestInput = it.filter { c -> c.isDigit() }.take(12) },
                        prefix = { Text("Rp ") },
                        label = { Text(if (isReceivable) "Bunga / Biaya Tambahan (Opsional)" else "Bunga / Denda Tambahan (Opsional)") },
                        supportingText = {
                            Text(
                                if (isReceivable) {
                                    "Dicatat terpisah sebagai imbalan/bunga piutang, bukan pokok."
                                } else {
                                    "Dicatat terpisah agar tidak memotong pokok utang."
                                }
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("input_debt_payment_interest")
                    )
                    OutlinedButton(
                        onClick = { showPayDatePicker = true },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Outlined.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("Tanggal: ${DateUtils.formatShortDate(payDateEpochDay)}", modifier = Modifier.padding(start = 8.dp))
                    }
                    OutlinedTextField(
                        value = payNoteInput,
                        onValueChange = { payNoteInput = it },
                        label = { Text("Catatan Pembayaran (Opsional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { alsoRecordTx = !alsoRecordTx }
                    ) {
                        Checkbox(checked = alsoRecordTx, onCheckedChange = { alsoRecordTx = it })
                        Text(
                            text = if (isReceivable) {
                                "Catat penerimaan ke dompet tujuan (pengembalian pokok piutang tidak dihitung sebagai pemasukan baru)"
                            } else {
                                "Catat pengeluaran di dompet sumber (cicilan pokok utang tidak dihitung pengeluaran konsumsi)"
                            },
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    if (alsoRecordTx) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(if (isReceivable) "Dompet penerima:" else "Dompet pembayar:", style = MaterialTheme.typography.labelSmall)
                            selectableWallets.forEach { acc ->
                                val selected = acc.id == selectedAccountId
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (selected) MaterialTheme.colorScheme.primary else finColors.sunkenSurface)
                                        .clickable { selectedAccountId = acc.id }
                                        .padding(horizontal = 10.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Text(
                                        text = acc.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val err = TransactionValidator.validateAmount(payAmountInput)
                        val dateErr = TransactionValidator.validateDate(payDateEpochDay, uiState.referenceDay)
                        if (err != null) payError = err
                        else if (dateErr != null) payError = dateErr
                        else {
                            val ok = onRecordPayment(
                                target.debt.id,
                                payAmountInput.toLong(),
                                payDateEpochDay,
                                payNoteInput,
                                alsoRecordTx,
                                selectedAccountId,
                                payInterestInput.toLongOrNull() ?: 0L
                            )
                            if (ok) {
                                paymentTargetDebt = null
                            }
                        }
                    },
                    modifier = Modifier.testTag("btn_confirm_debt_payment")
                ) { Text("Simpan Pembayaran") }
            },
            dismissButton = {
                TextButton(onClick = { paymentTargetDebt = null }) { Text("Batal") }
            }
        )
    }

    if (pendingDeleteDebt != null) {
        val target = pendingDeleteDebt!!
        AlertDialog(
            onDismissRequest = { pendingDeleteDebt = null },
            title = { Text("Hapus Catatan Utang?") },
            text = { Text("Catatan \"${target.debt.partyName}\" beserta seluruh riwayat pembayarannya akan dihapus.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteDebt(target.debt.id)
                        pendingDeleteDebt = null
                    },
                    modifier = Modifier.testTag("confirm_delete_debt")
                ) { Text("Hapus", color = finColors.expense, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteDebt = null }) { Text("Batal") }
            }
        )
    }

    val totalPrincipal = displayedDebts.filter { it.debt.kind == DebtKind.DEBT }.sumOf { it.debt.initialPrincipalRupiah }
    val totalPaid = displayedDebts.filter { it.debt.kind == DebtKind.DEBT }.sumOf { it.paidRupiah }
    val totalRemaining = displayedDebts.filter { it.debt.kind == DebtKind.DEBT }.sumOf { it.remainingPrincipalRupiah }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    FlowRow(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Utang & Piutang",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                        DataSourceModePill(
                            isDemoMode = uiState.isDemoMode,
                            isOfflineMode = uiState.isOfflineMode,
                            isDeviceOnline = uiState.isDeviceOnline,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                        SyncStatusPill(
                            status = uiState.userProfile.syncStatus,
                            pendingCount = uiState.userProfile.pendingSyncCount,
                            failedCount = uiState.userProfile.failedCount,
                            conflictCount = uiState.userProfile.conflictCount,
                            onClick = onOpenSyncCenter,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                },
                actions = {
                    IconButton(onClick = { openAddDebt() }, modifier = Modifier.size(48.dp).testTag("btn_add_debt")) {
                        Icon(Icons.Outlined.Add, contentDescription = "Tambah utang")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().widthIn(max = 760.dp).testTag("utang_screen_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    DataModeBanner(
                        isDemoMode = uiState.isDemoMode,
                        isOfflineMode = uiState.isOfflineMode,
                        isDeviceOnline = uiState.isDeviceOnline,
                        onToggleDemoMode = onToggleDemoMode
                    )
                }

                if (uiState.isLoading) {
                    item {
                        ScreenLoadingIndicator(
                            isLoading = true,
                            label = "Memuat catatan utang & piutang..."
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

                item {
                    SearchInputField(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = "Cari pihak, jadwal, atau catatan...",
                        testTag = "input_search_debt"
                    )
                }

                // Kind & Priority Filter Row
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf<Pair<DebtKind?, String>>(
                                null to "Semua",
                                DebtKind.DEBT to "Utang",
                                DebtKind.RECEABLE to "Piutang"
                            ).forEach { (k, label) ->
                                val selected = kindFilter == k
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) MaterialTheme.colorScheme.primary else finColors.sunkenSurface)
                                        .clickable { kindFilter = k }
                                        .testTag("debt_kind_filter_${k?.name?.lowercase() ?: "all"}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            (listOf<DebtPriority?>(null) + DebtPriority.entries).forEach { p ->
                                val selected = priorityFilter == p
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) MaterialTheme.colorScheme.secondaryContainer else finColors.sunkenSurface)
                                        .clickable { priorityFilter = p }
                                        .padding(horizontal = 12.dp)
                                        .testTag("debt_priority_filter_${p?.name?.lowercase() ?: "all"}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = p?.label ?: "Semua Prioritas",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                // Date Range Filter & Sort Order
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        DateFilterChipsRow(
                            selectedFilter = dateFilter,
                            customRange = customRange,
                            availableFilters = listOf(ListDateFilter.ALL, ListDateFilter.WEEK, ListDateFilter.MONTH, ListDateFilter.YEAR, ListDateFilter.CUSTOM),
                            onSelectFilter = { dateFilter = it },
                            onOpenCustomRange = { showRangeDialog = true },
                            testTagPrefix = "debt_date_filter"
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Outlined.SwapVert, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            DebtSortOrder.entries.forEach { order ->
                                val selected = sortOrder == order
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) MaterialTheme.colorScheme.primary else finColors.sunkenSurface)
                                        .clickable { sortOrder = order }
                                        .padding(horizontal = 12.dp)
                                        .testTag("debt_sort_${order.name.lowercase()}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = order.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                // Separate Payment Order Recommendation Section
                if (allDebts.any { it.debt.kind == DebtKind.DEBT && !it.isPaidOff }) {
                    item {
                        DebtPaymentRecommendationCard(report = uiState.debtRecommendationReport)
                    }
                }

                if (displayedDebts.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = if (allDebts.isEmpty()) "Belum Ada Catatan Utang" else "Tidak Ada Catatan Cocok",
                            description = if (allDebts.isEmpty()) {
                                "Catatan utang/cicilan lokal Anda masih kosong. Tambahkan catatan utang atau aktifkan Mode Demo untuk melihat contoh."
                            } else {
                                "Tidak ada catatan utang/piutang yang sesuai dengan pencarian, prioritas, atau rentang jatuh tempo."
                            },
                            actionLabel = "Catat Utang / Piutang",
                            onActionClick = { openAddDebt() },
                            secondaryActionLabel = if (uiState.isDemoMode || allDebts.isNotEmpty()) null else "Aktifkan Mode Demo",
                            onSecondaryActionClick = if (uiState.isDemoMode || allDebts.isNotEmpty()) null else {
                                { onToggleDemoMode(true) }
                            },
                            testTag = "utang_empty_state"
                        )
                    }
                } else {
                    item {
                        SoftNeumorphicCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Total Sisa Pokok Utang (${displayedDebts.size} catatan)", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = RupiahFormatter.format(totalRemaining),
                                    style = TabularAmountLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (totalRemaining > 0L) finColors.expense else finColors.income
                                )
                                Text(
                                    text = "Pokok awal ${RupiahFormatter.format(totalPrincipal)} • Sudah dibayar ${RupiahFormatter.format(totalPaid)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    items(displayedDebts, key = { it.debt.id }) { item ->
                        val ratio = if (item.debt.initialPrincipalRupiah > 0L) {
                            (item.paidRupiah.toFloat() / item.debt.initialPrincipalRupiah.toFloat()).coerceIn(0f, 1f)
                        } else 0f
                        val statusColor = when {
                            item.isPaidOff -> finColors.income
                            item.isOverdue -> finColors.expense
                            else -> finColors.warning
                        }
                        val statusBg = when {
                            item.isPaidOff -> finColors.incomeContainer
                            item.isOverdue -> finColors.expenseContainer
                            else -> finColors.warningContainer
                        }
                        val statusText = when {
                            item.isPaidOff -> "Lunas"
                            item.isOverdue -> "Lewat Jatuh Tempo"
                            else -> "Aktif"
                        }
                        val priColor = when (item.debt.priority) {
                            DebtPriority.HIGH -> finColors.expense
                            DebtPriority.MEDIUM -> finColors.warning
                            DebtPriority.LOW -> finColors.info
                        }
                        val priBg = when (item.debt.priority) {
                            DebtPriority.HIGH -> finColors.expenseContainer
                            DebtPriority.MEDIUM -> finColors.warningContainer
                            DebtPriority.LOW -> finColors.infoContainer
                        }

                        SoftNeumorphicCard(modifier = Modifier.fillMaxWidth().testTag("debt_card_${item.debt.id}")) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        FlowRow(
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = item.debt.kind.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = finColors.info,
                                                modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(finColors.infoContainer).padding(horizontal = 6.dp, vertical = 3.dp)
                                            )
                                            Row(
                                                modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(priBg).padding(horizontal = 6.dp, vertical = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(Icons.Outlined.Flag, contentDescription = null, tint = priColor, modifier = Modifier.size(11.dp))
                                                Text(
                                                    text = item.debt.priority.label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = priColor
                                                )
                                            }
                                            Row(
                                                modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(statusBg).padding(horizontal = 6.dp, vertical = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                val stIcon = when {
                                                    item.isPaidOff -> Icons.Outlined.CheckCircle
                                                    item.isOverdue -> Icons.Outlined.ErrorOutline
                                                    else -> Icons.Outlined.Schedule
                                                }
                                                Icon(stIcon, contentDescription = null, tint = statusColor, modifier = Modifier.size(11.dp))
                                                Text(
                                                    text = statusText,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = statusColor
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(item.debt.partyName, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                    }

                                    Row {
                                        IconButton(onClick = { openEditDebt(item) }, modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)) {
                                            Icon(Icons.Outlined.Edit, contentDescription = "Edit utang", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { pendingDeleteDebt = item }, modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Hapus utang", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }

                                LinearProgressIndicator(
                                    progress = { ratio },
                                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
                                    color = if (item.isPaidOff) finColors.income else MaterialTheme.colorScheme.primary,
                                    trackColor = finColors.sunkenSurface,
                                    strokeCap = StrokeCap.Round
                                )

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column {
                                        Text("Sisa Pokok", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(RupiahFormatter.format(item.remainingPrincipalRupiah), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = if (item.isPaidOff) finColors.income else finColors.expense)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("Pokok Awal", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(RupiahFormatter.format(item.debt.initialPrincipalRupiah), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    }
                                }

                                SoftNeumorphicInset(modifier = Modifier.fillMaxWidth(), cornerRadius = 12.dp, contentPadding = PaddingValues(10.dp)) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(Icons.Outlined.Schedule, contentDescription = null, tint = finColors.info, modifier = Modifier.size(15.dp))
                                            Text(
                                                text = buildString {
                                                    append(item.debt.scheduleLabel)
                                                    item.debt.dueDateEpochDay?.let { append(" • Jatuh tempo ${DateUtils.formatShortDate(it)}") }
                                                },
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                        val extraDetails = buildList {
                                            item.debt.minimumPaymentRupiah?.takeIf { it > 0L }?.let { add("Min. ${RupiahFormatter.format(it)}") }
                                            item.debt.monthlyInterestPercent?.takeIf { it > 0.0 }?.let { add("Bunga $it%/bln") }
                                            item.debt.latePenaltyRupiah?.takeIf { it > 0L }?.let { add("Denda ${RupiahFormatter.format(it)}") }
                                            item.totalInterestOrFeePaidRupiah.takeIf { it > 0L }?.let { add("Bunga/biaya tercatat ${RupiahFormatter.format(it)}") }
                                        }
                                        if (extraDetails.isNotEmpty()) {
                                            Text(extraDetails.joinToString(" • "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        if (item.payments.isNotEmpty()) {
                                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                                            Text("Riwayat Pembayaran (${item.paymentCount}):", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                            item.payments.take(3).forEach { pay ->
                                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                    Text(DateUtils.formatShortDate(pay.paidDateEpochDay), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                    val interestLabel = if (pay.interestOrFeeRupiah > 0L) " (+${RupiahFormatter.formatCompact(pay.interestOrFeeRupiah)} biaya)" else ""
                                                    Text(
                                                        text = RupiahFormatter.format(pay.amountRupiah) + interestLabel,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = finColors.income
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                if (!item.isPaidOff) {
                                    Button(
                                        onClick = {
                                            paymentTargetDebt = item
                                            payAmountInput = ""
                                            payInterestInput = ""
                                            payNoteInput = ""
                                            payDateEpochDay = uiState.referenceDay
                                            payError = null
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("btn_pay_debt_${item.debt.id}")
                                    ) {
                                        Icon(Icons.Outlined.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Text(
                                            text = if (item.debt.kind == DebtKind.RECEABLE) "Catat Pengembalian" else "Catat Pembayaran",
                                            modifier = Modifier.padding(start = 6.dp)
                                        )
                                    }
                                } else {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = finColors.income, modifier = Modifier.size(18.dp))
                                        Text("Utang sudah lunas", style = MaterialTheme.typography.labelMedium, color = finColors.income, fontWeight = FontWeight.Bold)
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
}
