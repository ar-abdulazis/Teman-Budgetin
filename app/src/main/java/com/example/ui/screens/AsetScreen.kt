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
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.calculation.DateUtils
import com.example.calculation.RupiahFormatter
import com.example.model.AssetItem
import com.example.model.DateRange
import com.example.model.InvestmentAccount
import com.example.model.InvestmentAccountSummary
import com.example.model.InvestmentTransactionKind
import com.example.ui.components.CloudFeedbackBanner
import com.example.ui.components.CustomDateRangePickerDialog
import com.example.ui.components.DataModeBanner
import com.example.ui.components.DataSourceModePill
import com.example.ui.components.DateFilterChipsRow
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ListDateFilter
import com.example.ui.components.ScreenLoadingIndicator
import com.example.ui.components.SearchInputField
import com.example.ui.components.SoftNeumorphicCard
import com.example.ui.components.SoftNeumorphicInset
import com.example.ui.components.matchesDateFilter
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.TabularAmountLarge
import com.example.ui.theme.TabularAmountSmall
import com.example.viewmodel.MainUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AsetScreen(
    uiState: MainUiState,
    onBack: () -> Unit,
    onToggleDemoMode: (Boolean) -> Unit,
    onSaveAsset: (
        existingId: String?,
        name: String,
        categoryLabel: String,
        ownerName: String,
        purchaseDateEpochDay: Long?,
        purchasePriceRupiah: Long,
        currentEstimatedValueRupiah: Long,
        note: String
    ) -> Boolean,
    onDeleteAsset: (String) -> Unit,
    onSaveInvestmentAccount: (
        existingId: String?,
        name: String,
        providerName: String,
        instrumentType: String,
        note: String
    ) -> Boolean = { _, _, _, _, _ -> false },
    onDeleteInvestmentAccount: (String) -> Unit = {},
    onRecordInvestmentTransaction: (
        investmentAccountId: String,
        walletId: String,
        kind: InvestmentTransactionKind,
        amountRupiah: Long,
        feeRupiah: Long,
        dateEpochDay: Long,
        note: String
    ) -> Boolean = { _, _, _, _, _, _, _ -> false },
    onDeleteInvestmentTransaction: (String) -> Unit = {},
    onRecordInvestmentValuation: (
        investmentAccountId: String,
        valuationRupiah: Long,
        dateEpochDay: Long,
        sourceNote: String
    ) -> Boolean = { _, _, _, _ -> false },
    onDismissCloudMessages: () -> Unit = {},
    onRetrySync: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val finColors = LocalFinanceColors.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Aset Fisik, 1 = Investasi
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryFilter by remember { mutableStateOf<String?>(null) }
    var dateFilter by remember { mutableStateOf(ListDateFilter.ALL) }
    var customRange by remember {
        mutableStateOf(DateRange(uiState.referenceDay - 365L, uiState.referenceDay))
    }
    var showDateRangeDialog by remember { mutableStateOf(false) }

    var showAssetDialog by remember { mutableStateOf(false) }
    var editingAsset by remember { mutableStateOf<AssetItem?>(null) }
    var nameInput by remember { mutableStateOf("") }
    var categoryInput by remember { mutableStateOf("") }
    var ownerInput by remember { mutableStateOf("") }
    var purchasePriceInput by remember { mutableStateOf("") }
    var currentValueInput by remember { mutableStateOf("") }
    var noteInput by remember { mutableStateOf("") }
    var hasPurchaseDate by remember { mutableStateOf(true) }
    var purchaseEpochDay by remember { mutableLongStateOf(uiState.referenceDay) }
    var showPurchaseDatePicker by remember { mutableStateOf(false) }
    var formError by remember { mutableStateOf<String?>(null) }

    var pendingDeleteAsset by remember { mutableStateOf<AssetItem?>(null) }

    // Investment states
    val activeWalletItems = remember(uiState.walletBalances) {
        uiState.walletBalances.filter { !it.wallet.isArchived }
    }
    var showInvAccountDialog by remember { mutableStateOf(false) }
    var editingInvAccount by remember { mutableStateOf<InvestmentAccount?>(null) }
    var invNameInput by remember { mutableStateOf("") }
    var invProviderInput by remember { mutableStateOf("") }
    var invInstrumentInput by remember { mutableStateOf("Reksadana") }
    var invNoteInput by remember { mutableStateOf("") }
    var invAccountError by remember { mutableStateOf<String?>(null) }

    var cashflowTargetInv by remember { mutableStateOf<InvestmentAccountSummary?>(null) }
    var cashflowKind by remember { mutableStateOf(InvestmentTransactionKind.DEPOSIT) }
    var cashflowWalletId by remember(activeWalletItems) {
        mutableStateOf(activeWalletItems.firstOrNull()?.wallet?.id ?: "")
    }
    var cashflowAmountInput by remember { mutableStateOf("") }
    var cashflowFeeInput by remember { mutableStateOf("") }
    var cashflowDateEpochDay by remember { mutableLongStateOf(uiState.referenceDay) }
    var cashflowNoteInput by remember { mutableStateOf("") }
    var showCashflowDatePicker by remember { mutableStateOf(false) }
    var cashflowError by remember { mutableStateOf<String?>(null) }

    androidx.compose.runtime.LaunchedEffect(uiState.selectedAlternativeWalletEvent) {
        val altId = uiState.selectedAlternativeWalletEvent?.second
        if (!altId.isNullOrBlank() && activeWalletItems.any { it.wallet.id == altId } && cashflowTargetInv != null) {
            cashflowWalletId = altId
        }
    }

    var valuationTargetInv by remember { mutableStateOf<InvestmentAccountSummary?>(null) }
    var valuationAmountInput by remember { mutableStateOf("") }
    var valuationDateEpochDay by remember { mutableLongStateOf(uiState.referenceDay) }
    var valuationSourceNoteInput by remember { mutableStateOf("") }
    var showValuationDatePicker by remember { mutableStateOf(false) }
    var valuationError by remember { mutableStateOf<String?>(null) }

    var pendingDeleteInv by remember { mutableStateOf<InvestmentAccount?>(null) }

    val availableCategories = remember(uiState.assets) {
        uiState.assets.map { it.categoryLabel }.distinct().sorted()
    }

    val filteredAssets = remember(
        uiState.assets,
        searchQuery,
        selectedCategoryFilter,
        dateFilter,
        customRange,
        uiState.referenceDay
    ) {
        val q = searchQuery.trim().lowercase()
        uiState.assets.filter { asset ->
            val matchesSearch = q.isEmpty() ||
                asset.name.lowercase().contains(q) ||
                asset.ownerName.lowercase().contains(q) ||
                asset.categoryLabel.lowercase().contains(q) ||
                asset.note.lowercase().contains(q)
            val matchesCat = selectedCategoryFilter == null || asset.categoryLabel == selectedCategoryFilter
            val matchesDate = matchesDateFilter(asset.purchaseDateEpochDay, dateFilter, customRange, uiState.referenceDay)
            matchesSearch && matchesCat && matchesDate
        }
    }

    fun openAdd() {
        editingAsset = null
        nameInput = ""
        categoryInput = "Elektronik / Rumah"
        ownerInput = "Keluarga"
        purchasePriceInput = ""
        currentValueInput = ""
        noteInput = ""
        hasPurchaseDate = true
        purchaseEpochDay = uiState.referenceDay
        formError = null
        showAssetDialog = true
    }

    fun openEdit(asset: AssetItem) {
        editingAsset = asset
        nameInput = asset.name
        categoryInput = asset.categoryLabel
        ownerInput = asset.ownerName
        purchasePriceInput = asset.purchasePriceRupiah.toString()
        currentValueInput = asset.currentEstimatedValueRupiah.toString()
        noteInput = asset.note
        hasPurchaseDate = asset.purchaseDateEpochDay != null
        purchaseEpochDay = asset.purchaseDateEpochDay ?: uiState.referenceDay
        formError = null
        showAssetDialog = true
    }

    fun openAddInvestment() {
        editingInvAccount = null
        invNameInput = ""
        invProviderInput = ""
        invInstrumentInput = "Reksadana"
        invNoteInput = ""
        invAccountError = null
        showInvAccountDialog = true
    }

    fun openEditInvestment(account: InvestmentAccount) {
        editingInvAccount = account
        invNameInput = account.name
        invProviderInput = account.providerName
        invInstrumentInput = account.instrumentType
        invNoteInput = account.note
        invAccountError = null
        showInvAccountDialog = true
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

    if (showPurchaseDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateUtils.epochDayToUtcMillis(purchaseEpochDay)
        )
        DatePickerDialog(
            onDismissRequest = { showPurchaseDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let {
                        purchaseEpochDay = DateUtils.millisToEpochDay(it)
                    }
                    showPurchaseDatePicker = false
                }) { Text("Pilih") }
            },
            dismissButton = {
                TextButton(onClick = { showPurchaseDatePicker = false }) { Text("Batal") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showAssetDialog) {
        AlertDialog(
            onDismissRequest = { showAssetDialog = false },
            title = { Text(if (editingAsset == null) "Tambah Catatan Aset" else "Edit Catatan Aset") },
            text = {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .imePadding(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it; formError = null },
                        label = { Text("Nama Aset") },
                        placeholder = { Text("Contoh: Motor Harian / Emas") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("input_asset_name")
                    )
                    OutlinedTextField(
                        value = categoryInput,
                        onValueChange = { categoryInput = it },
                        label = { Text("Kategori Aset") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = ownerInput,
                        onValueChange = { ownerInput = it },
                        label = { Text("Pemilik / Penanggung Jawab") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = purchasePriceInput,
                        onValueChange = { purchasePriceInput = it.filter { c -> c.isDigit() }.take(12); formError = null },
                        prefix = { Text("Rp ") },
                        label = { Text("Harga Beli / Perolehan") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("input_asset_purchase")
                    )
                    OutlinedTextField(
                        value = currentValueInput,
                        onValueChange = { currentValueInput = it.filter { c -> c.isDigit() }.take(12); formError = null },
                        prefix = { Text("Rp ") },
                        label = { Text("Estimasi Nilai Saat Ini") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("input_asset_value")
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Catat tanggal perolehan", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = hasPurchaseDate, onCheckedChange = { hasPurchaseDate = it })
                    }
                    if (hasPurchaseDate) {
                        OutlinedButton(
                            onClick = { showPurchaseDatePicker = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Outlined.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(
                                text = "Tanggal: ${DateUtils.formatShortDate(purchaseEpochDay)}",
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }
                    }
                    OutlinedTextField(
                        value = noteInput,
                        onValueChange = { noteInput = it },
                        label = { Text("Catatan (Opsional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (formError != null) {
                        Text(formError!!, style = MaterialTheme.typography.bodySmall, color = finColors.expense)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val purchase = purchasePriceInput.toLongOrNull() ?: 0L
                        val currentVal = currentValueInput.toLongOrNull() ?: purchase
                        if (nameInput.isBlank()) {
                            formError = "Nama aset wajib diisi."
                        } else if (purchase <= 0L && currentVal <= 0L) {
                            formError = "Masukkan nilai perolehan atau estimasi nilai aset."
                        } else {
                            onSaveAsset(
                                editingAsset?.id,
                                nameInput,
                                categoryInput,
                                ownerInput,
                                if (hasPurchaseDate) purchaseEpochDay else null,
                                purchase,
                                currentVal,
                                noteInput
                            )
                            showAssetDialog = false
                        }
                    },
                    modifier = Modifier.testTag("btn_save_asset")
                ) { Text("Simpan", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showAssetDialog = false }) { Text("Batal") }
            }
        )
    }

    if (pendingDeleteAsset != null) {
        val target = pendingDeleteAsset!!
        AlertDialog(
            onDismissRequest = { pendingDeleteAsset = null },
            title = { Text("Hapus Catatan Aset?") },
            text = { Text("Aset \"${target.name}\" akan dihapus dari daftar aset Anda.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteAsset(target.id)
                        pendingDeleteAsset = null
                    },
                    modifier = Modifier.testTag("confirm_delete_asset")
                ) { Text("Hapus", color = finColors.expense, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteAsset = null }) { Text("Batal") }
            }
        )
    }

    if (showCashflowDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = DateUtils.epochDayToUtcMillis(cashflowDateEpochDay))
        DatePickerDialog(
            onDismissRequest = { showCashflowDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { cashflowDateEpochDay = DateUtils.millisToEpochDay(it) }
                    showCashflowDatePicker = false
                }) { Text("Pilih") }
            },
            dismissButton = { TextButton(onClick = { showCashflowDatePicker = false }) { Text("Batal") } }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showValuationDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = DateUtils.epochDayToUtcMillis(valuationDateEpochDay))
        DatePickerDialog(
            onDismissRequest = { showValuationDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { valuationDateEpochDay = DateUtils.millisToEpochDay(it) }
                    showValuationDatePicker = false
                }) { Text("Pilih") }
            },
            dismissButton = { TextButton(onClick = { showValuationDatePicker = false }) { Text("Batal") } }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showInvAccountDialog) {
        AlertDialog(
            onDismissRequest = { showInvAccountDialog = false },
            title = { Text(if (editingInvAccount == null) "Tambah Rekening Investasi" else "Edit Rekening Investasi") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()).imePadding(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = invNameInput,
                        onValueChange = { invNameInput = it; invAccountError = null },
                        label = { Text("Nama Rekening / Portofolio") },
                        placeholder = { Text("Contoh: Reksadana Pasar Uang Pendidikan") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("input_inv_account_name")
                    )
                    OutlinedTextField(
                        value = invProviderInput,
                        onValueChange = { invProviderInput = it },
                        label = { Text("Penyedia / Sekuritas / Bank (Opsional)") },
                        placeholder = { Text("Contoh: Bibit / Pegadaian / Bank Syariah") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Jenis Instrumen:", style = MaterialTheme.typography.labelSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Reksadana", "Emas", "SBN/Obligasi", "Deposito", "Saham", "Lainnya").forEach { inst ->
                            val selected = invInstrumentInput == inst
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 44.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) MaterialTheme.colorScheme.primary else finColors.sunkenSurface)
                                    .clickable { invInstrumentInput = inst }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = inst,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = invInstrumentInput,
                        onValueChange = { invInstrumentInput = it },
                        label = { Text("Atau tulis jenis instrumen") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = invNoteInput,
                        onValueChange = { invNoteInput = it },
                        label = { Text("Catatan (Opsional)") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (invAccountError != null) {
                        Text(invAccountError!!, style = MaterialTheme.typography.bodySmall, color = finColors.expense)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (invNameInput.isBlank()) {
                            invAccountError = "Nama rekening investasi wajib diisi."
                        } else {
                            onSaveInvestmentAccount(
                                editingInvAccount?.id,
                                invNameInput,
                                invProviderInput,
                                invInstrumentInput,
                                invNoteInput
                            )
                            showInvAccountDialog = false
                        }
                    },
                    modifier = Modifier.testTag("btn_save_inv_account")
                ) { Text("Simpan", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showInvAccountDialog = false }) { Text("Batal") }
            }
        )
    }

    if (cashflowTargetInv != null) {
        val target = cashflowTargetInv!!
        AlertDialog(
            onDismissRequest = { cashflowTargetInv = null },
            title = { Text("Setor / Tarik: ${target.account.name}") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()).imePadding(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        InvestmentTransactionKind.entries.forEach { k ->
                            val selected = cashflowKind == k
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) MaterialTheme.colorScheme.primary else finColors.sunkenSurface)
                                    .clickable { cashflowKind = k; cashflowError = null }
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
                    SoftNeumorphicInset(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = if (cashflowKind == InvestmentTransactionKind.DEPOSIT) {
                                "Setoran memindahkan saldo dari dompet ke rekening investasi dan tidak dihitung sebagai pengeluaran konsumsi."
                            } else {
                                "Penarikan menambah saldo dompet dari rekening investasi dan tidak dihitung sebagai pemasukan baru."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedTextField(
                        value = cashflowAmountInput,
                        onValueChange = { cashflowAmountInput = it.filter { c -> c.isDigit() }.take(12); cashflowError = null },
                        prefix = { Text("Rp ") },
                        label = { Text("Nominal Pokok ${cashflowKind.label}") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("input_inv_cashflow_amount")
                    )
                    if (cashflowKind == InvestmentTransactionKind.DEPOSIT) {
                        OutlinedTextField(
                            value = cashflowFeeInput,
                            onValueChange = { cashflowFeeInput = it.filter { c -> c.isDigit() }.take(12) },
                            prefix = { Text("Rp ") },
                            label = { Text("Biaya Admin (Opsional)") },
                            supportingText = { Text("Biaya admin dicatat terpisah dari pokok modal.") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("input_inv_cashflow_fee")
                        )
                    }
                    Text(
                        text = if (cashflowKind == InvestmentTransactionKind.DEPOSIT) "Dari Dompet:" else "Masuk ke Dompet:",
                        style = MaterialTheme.typography.labelSmall
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        activeWalletItems.forEach { wItem ->
                            val selected = cashflowWalletId == wItem.wallet.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) MaterialTheme.colorScheme.primary else finColors.sunkenSurface)
                                    .clickable { cashflowWalletId = wItem.wallet.id }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = wItem.wallet.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = RupiahFormatter.formatCompact(wItem.spendableBalanceRupiah),
                                    style = TabularAmountSmall,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = { showCashflowDatePicker = true },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Outlined.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("Tanggal: ${DateUtils.formatShortDate(cashflowDateEpochDay)}", modifier = Modifier.padding(start = 8.dp))
                    }
                    OutlinedTextField(
                        value = cashflowNoteInput,
                        onValueChange = { cashflowNoteInput = it },
                        label = { Text("Catatan (Opsional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (cashflowError != null) {
                        Text(cashflowError!!, style = MaterialTheme.typography.bodySmall, color = finColors.expense)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val amt = cashflowAmountInput.toLongOrNull() ?: 0L
                        if (amt <= 0L) {
                            cashflowError = "Nominal harus lebih dari Rp0."
                        } else if (cashflowWalletId.isBlank()) {
                            cashflowError = "Pilih dompet terlebih dahulu."
                        } else {
                            val ok = onRecordInvestmentTransaction(
                                target.account.id,
                                cashflowWalletId,
                                cashflowKind,
                                amt,
                                cashflowFeeInput.toLongOrNull() ?: 0L,
                                cashflowDateEpochDay,
                                cashflowNoteInput
                            )
                            if (ok) {
                                cashflowTargetInv = null
                            }
                        }
                    },
                    modifier = Modifier.testTag("btn_confirm_inv_cashflow")
                ) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { cashflowTargetInv = null }) { Text("Batal") } }
        )
    }

    if (valuationTargetInv != null) {
        val target = valuationTargetInv!!
        AlertDialog(
            onDismissRequest = { valuationTargetInv = null },
            title = { Text("Valuasi Manual: ${target.account.name}") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()).imePadding(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SoftNeumorphicInset(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Pembaruan valuasi ini hanya mencatat nilai portofolio sesuai laporan penyedia Anda dan tidak mengubah saldo dompet atau arus kas.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedTextField(
                        value = valuationAmountInput,
                        onValueChange = { valuationAmountInput = it.filter { c -> c.isDigit() }.take(12); valuationError = null },
                        prefix = { Text("Rp ") },
                        label = { Text("Nilai Portofolio Saat Ini") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("input_inv_valuation_amount")
                    )
                    OutlinedButton(
                        onClick = { showValuationDatePicker = true },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Outlined.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("Tanggal cek: ${DateUtils.formatShortDate(valuationDateEpochDay)}", modifier = Modifier.padding(start = 8.dp))
                    }
                    OutlinedTextField(
                        value = valuationSourceNoteInput,
                        onValueChange = { valuationSourceNoteInput = it },
                        label = { Text("Sumber Catatan Nilai (Opsional)") },
                        placeholder = { Text("Contoh: Cek aplikasi Bibit per tanggal cek") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (valuationError != null) {
                        Text(valuationError!!, style = MaterialTheme.typography.bodySmall, color = finColors.expense)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val valAmt = valuationAmountInput.toLongOrNull()
                        if (valAmt == null || valAmt < 0L) {
                            valuationError = "Masukkan angka valuasi yang valid."
                        } else {
                            onRecordInvestmentValuation(
                                target.account.id,
                                valAmt,
                                valuationDateEpochDay,
                                valuationSourceNoteInput
                            )
                            valuationTargetInv = null
                        }
                    },
                    modifier = Modifier.testTag("btn_confirm_inv_valuation")
                ) { Text("Simpan Valuasi") }
            },
            dismissButton = { TextButton(onClick = { valuationTargetInv = null }) { Text("Batal") } }
        )
    }

    if (pendingDeleteInv != null) {
        val target = pendingDeleteInv!!
        AlertDialog(
            onDismissRequest = { pendingDeleteInv = null },
            title = { Text("Hapus Rekening Investasi?") },
            text = { Text("Rekening \"${target.name}\" beserta riwayat setoran & valuasinya akan dihapus.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteInvestmentAccount(target.id)
                        pendingDeleteInv = null
                    }
                ) { Text("Hapus", color = finColors.expense, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { pendingDeleteInv = null }) { Text("Batal") } }
        )
    }

    val totalCurrentValue = filteredAssets.sumOf { it.currentEstimatedValueRupiah }
    val totalPurchasePrice = filteredAssets.sumOf { it.purchasePriceRupiah }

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
                        Text("Aset & Investasi", style = MaterialTheme.typography.titleLarge)
                        DataSourceModePill(
                            isDemoMode = uiState.isDemoMode,
                            isOfflineMode = uiState.isOfflineMode,
                            isDeviceOnline = uiState.isDeviceOnline,
                            isLocalOnlySection = true
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                },
                actions = {
                    IconButton(
                        onClick = { if (selectedTab == 0) openAdd() else openAddInvestment() },
                        modifier = Modifier.size(48.dp).testTag("btn_add_asset")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = if (selectedTab == 0) "Tambah aset" else "Tambah rekening investasi")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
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
                    .testTag("aset_screen_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    DataModeBanner(
                        isDemoMode = uiState.isDemoMode,
                        onToggleDemoMode = onToggleDemoMode,
                        isOfflineMode = uiState.isOfflineMode,
                        isDeviceOnline = uiState.isDeviceOnline,
                        isLocalOnlySection = true
                    )
                }

                item {
                    ScreenLoadingIndicator(
                        isLoading = uiState.isLoading,
                        label = "Memuat catatan aset..."
                    )
                }

                if (uiState.cloudErrorMessage != null || uiState.cloudStatusMessage != null) {
                    item {
                        CloudFeedbackBanner(
                            errorMessage = uiState.cloudErrorMessage,
                            statusMessage = uiState.cloudStatusMessage,
                            onDismiss = onDismissCloudMessages,
                            onRetry = if (!uiState.isOfflineMode) onRetrySync else null
                        )
                    }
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
                            listOf("Aset Fisik (${uiState.assets.size})", "Investasi (${uiState.investmentSummaries.size})").forEachIndexed { idx, label ->
                                val selected = selectedTab == idx
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent)
                                        .clickable { selectedTab = idx }
                                        .testTag("aset_tab_$idx"),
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
                        }
                    }
                }

                if (selectedTab == 1) {
                    item {
                        SoftNeumorphicInset(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Outlined.Info, contentDescription = null, tint = finColors.info, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Pencatatan investasi manual: tidak mengambil harga pasar real-time, tidak memberi saran beli/jual, dan tidak menjanjikan imbal hasil.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    val totalPrincipal = uiState.investmentSummaries.sumOf { it.netPrincipalRupiah }
                    val valuedItems = uiState.investmentSummaries.mapNotNull { it.currentValuationRupiah }
                    item {
                        SoftNeumorphicCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Ringkasan Investasi Manual", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = RupiahFormatter.format(totalPrincipal),
                                    style = TabularAmountLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (valuedItems.isNotEmpty()) {
                                        "Total valuasi tercatat (${valuedItems.size} rekening): ${RupiahFormatter.format(valuedItems.sum())}"
                                    } else {
                                        "Modal pokok bersih (belum ada valuasi manual tercatat)"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = { openAddInvestment() },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp)
                                        .height(48.dp)
                                        .testTag("btn_add_investment_account")
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Text("Tambah Rekening Investasi", modifier = Modifier.padding(start = 6.dp))
                                }
                            }
                        }
                    }

                    if (uiState.investmentSummaries.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "Belum Ada Rekening Investasi",
                                description = "Catat rekening reksadana, emas, SBN, atau instrumen lain secara manual serta lacak setor/tarik dari dompet dan valuasi terpisah.",
                                actionLabel = "Tambah Rekening Investasi",
                                onActionClick = { openAddInvestment() },
                                testTag = "investasi_empty_state"
                            )
                        }
                    } else {
                        items(uiState.investmentSummaries, key = { it.account.id }) { summary ->
                            SoftNeumorphicCard(modifier = Modifier.fillMaxWidth().testTag("inv_card_${summary.account.id}")) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                            Box(
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Outlined.ShowChart, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                            }
                                            Column {
                                                Text(summary.account.name, style = MaterialTheme.typography.titleMedium)
                                                Text(
                                                    text = buildString {
                                                        append(summary.account.instrumentType)
                                                        if (summary.account.providerName.isNotBlank()) {
                                                            append(" • ${summary.account.providerName}")
                                                        }
                                                    },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Row {
                                            IconButton(
                                                onClick = { openEditInvestment(summary.account) },
                                                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                            ) {
                                                Icon(Icons.Outlined.Edit, contentDescription = "Edit rekening investasi", modifier = Modifier.size(18.dp))
                                            }
                                            IconButton(
                                                onClick = { pendingDeleteInv = summary.account },
                                                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                            ) {
                                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Hapus rekening investasi", modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }

                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column {
                                            Text("Modal Pokok Bersih", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(RupiahFormatter.format(summary.netPrincipalRupiah), style = TabularAmountSmall, fontWeight = FontWeight.Bold)
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text("Valuasi Manual Terakhir", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(
                                                text = summary.currentValuationRupiah?.let { RupiahFormatter.format(it) } ?: "Belum diisi",
                                                style = TabularAmountSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (summary.currentValuationRupiah != null) finColors.info else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    SoftNeumorphicInset(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(10.dp)) {
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                text = "Total setor ${RupiahFormatter.format(summary.totalDepositedRupiah)} • Total tarik ${RupiahFormatter.format(summary.totalWithdrawnRupiah)}" +
                                                    if (summary.totalFeesRupiah > 0L) " • Biaya ${RupiahFormatter.format(summary.totalFeesRupiah)}" else "",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (summary.unrealizedGainLossRupiah != null && summary.lastValuationDateEpochDay != null) {
                                                Text(
                                                    text = "Selisih valuasi (${DateUtils.formatShortDate(summary.lastValuationDateEpochDay)}): ${RupiahFormatter.format(summary.unrealizedGainLossRupiah, includeSign = true)}" +
                                                        if (summary.lastValuationSourceNote.isNotBlank()) " • ${summary.lastValuationSourceNote}" else "",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (summary.unrealizedGainLossRupiah >= 0L) finColors.income else finColors.expense
                                                )
                                            }
                                            if (summary.transactions.isNotEmpty()) {
                                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                                                Text("Riwayat Setor / Tarik (${summary.transactions.size}):", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                                summary.transactions.take(3).forEach { itx ->
                                                    val wName = uiState.wallets.firstOrNull { it.id == itx.walletId }?.name ?: "Dompet"
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = "${DateUtils.formatShortDate(itx.dateEpochDay)} • ${itx.kind.label} ($wName): ${RupiahFormatter.format(itx.amountRupiah)}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        IconButton(
                                                            onClick = { onDeleteInvestmentTransaction(itx.id) },
                                                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                                        ) {
                                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Hapus transaksi investasi", modifier = Modifier.size(16.dp))
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                cashflowTargetInv = summary
                                                cashflowKind = InvestmentTransactionKind.DEPOSIT
                                                cashflowAmountInput = ""
                                                cashflowFeeInput = ""
                                                cashflowDateEpochDay = uiState.referenceDay
                                                cashflowNoteInput = ""
                                                cashflowError = null
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("btn_inv_cashflow_${summary.account.id}")
                                        ) {
                                            Icon(Icons.AutoMirrored.Outlined.CompareArrows, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Text("Setor / Tarik", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(start = 4.dp))
                                        }
                                        Button(
                                            onClick = {
                                                valuationTargetInv = summary
                                                valuationAmountInput = (summary.currentValuationRupiah ?: summary.netPrincipalRupiah).coerceAtLeast(0L).toString()
                                                valuationDateEpochDay = uiState.referenceDay
                                                valuationSourceNoteInput = ""
                                                valuationError = null
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("btn_inv_valuation_${summary.account.id}")
                                        ) {
                                            Icon(Icons.Outlined.ShowChart, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Text("Valuasi", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(start = 4.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                item {
                    SearchInputField(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = "Cari nama aset, pemilik, atau catatan...",
                        testTag = "input_search_asset"
                    )
                }

                if (availableCategories.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            (listOf<String?>(null) + availableCategories).forEach { catLabel ->
                                val selected = selectedCategoryFilter == catLabel
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) MaterialTheme.colorScheme.secondaryContainer else finColors.sunkenSurface)
                                        .clickable { selectedCategoryFilter = catLabel }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = catLabel ?: "Semua Kategori",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface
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
                        availableFilters = listOf(ListDateFilter.ALL, ListDateFilter.MONTH, ListDateFilter.YEAR, ListDateFilter.CUSTOM),
                        onSelectFilter = { dateFilter = it },
                        onOpenCustomRange = { showDateRangeDialog = true },
                        testTagPrefix = "asset_date_filter"
                    )
                }

                if (filteredAssets.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = if (uiState.assets.isEmpty()) "Belum Ada Catatan Aset" else "Tidak Ada Aset Cocok",
                            description = if (uiState.assets.isEmpty()) {
                                "Catat aset pribadi atau keluarga secara lokal (tetap privat, tidak otomatis dibagikan ke siapa pun)."
                            } else {
                                "Tidak ada aset yang sesuai dengan kata kunci, kategori, atau rentang tanggal."
                            },
                            actionLabel = "Tambah Aset",
                            onActionClick = { openAdd() },
                            secondaryActionLabel = if (uiState.isDemoMode || uiState.assets.isNotEmpty()) null else "Aktifkan Mode Demo",
                            onSecondaryActionClick = if (uiState.isDemoMode || uiState.assets.isNotEmpty()) null else {
                                { onToggleDemoMode(true) }
                            },
                            testTag = "aset_empty_state"
                        )
                    }
                } else {
                    item {
                        SoftNeumorphicCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Total Estimasi Nilai (${filteredAssets.size} aset)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = RupiahFormatter.format(totalCurrentValue),
                                    style = TabularAmountLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = finColors.income
                                )
                                Text(
                                    text = "Total nilai perolehan: ${RupiahFormatter.format(totalPurchasePrice)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    items(filteredAssets, key = { it.id }) { asset ->
                        val delta = asset.currentEstimatedValueRupiah - asset.purchasePriceRupiah
                        SoftNeumorphicCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("asset_card_${asset.id}")
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(MaterialTheme.colorScheme.primaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Outlined.Inventory2, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        }
                                        Column {
                                            Text(asset.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                            Text(
                                                text = "${asset.categoryLabel} • ${asset.ownerName}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Row {
                                        IconButton(
                                            onClick = { openEdit(asset) },
                                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                        ) {
                                            Icon(Icons.Outlined.Edit, contentDescription = "Edit aset", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(
                                            onClick = { pendingDeleteAsset = asset },
                                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                        ) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Hapus aset", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text("Estimasi Nilai Saat Ini", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            text = RupiahFormatter.format(asset.currentEstimatedValueRupiah),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = finColors.income
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("Harga Beli", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            text = RupiahFormatter.format(asset.purchasePriceRupiah),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }

                                SoftNeumorphicInset(
                                    modifier = Modifier.fillMaxWidth(),
                                    cornerRadius = 10.dp,
                                    contentPadding = PaddingValues(10.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        val dateText = asset.purchaseDateEpochDay?.let {
                                            "Perolehan ${DateUtils.formatShortDate(it)}"
                                        } ?: "Tanggal perolehan tidak dicatat"
                                        Text(
                                            text = "$dateText • Selisih nilai: ${RupiahFormatter.format(delta, includeSign = true)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (delta >= 0L) finColors.income else finColors.expense,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        if (asset.note.isNotBlank()) {
                                            Text(
                                                text = asset.note,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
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
}
