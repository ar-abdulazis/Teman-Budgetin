package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.calculation.DateUtils
import com.example.calculation.RupiahFormatter
import com.example.calculation.TransactionValidator
import com.example.model.Account
import com.example.model.Category
import com.example.model.CategoryIncomeRole
import com.example.model.DebtItem
import com.example.model.DebtKind
import com.example.model.DebtPriority
import com.example.model.RecurrenceFrequency
import com.example.model.Transaction
import com.example.model.TransactionType
import com.example.model.Wallet
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import com.example.model.WalletBalanceItem
import com.example.ui.components.CategoryVectorIcon
import com.example.ui.components.DataSourceModePill
import com.example.ui.components.SoftNeumorphicCard
import com.example.ui.components.SoftNeumorphicInset
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.rememberPrefersReducedMotion

private enum class LoanLinkOption {
    CREATE_NEW,
    LINK_EXISTING,
    NO_LINK
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddTransactionScreen(
    initialType: TransactionType,
    existingTransaction: Transaction?,
    isDemoMode: Boolean,
    isOfflineMode: Boolean = false,
    isDeviceOnline: Boolean = true,
    categories: List<Category>,
    accounts: List<Account>,
    wallets: List<Wallet> = emptyList(),
    walletBalances: List<WalletBalanceItem> = emptyList(),
    defaultWalletId: String? = null,
    selectedAlternativeWalletEvent: Pair<Long, String>? = null,
    focusAmountInputNonce: Long = 0L,
    debts: List<DebtItem> = emptyList(),
    onOpenCategories: () -> Unit = {},
    onBack: () -> Unit,
    onSaveTransaction: (
        existingId: String?,
        type: TransactionType,
        amountRupiah: Long,
        categoryId: String,
        accountId: String,
        dateEpochDay: Long,
        note: String,
        isRecurring: Boolean,
        recurrenceFrequency: RecurrenceFrequency?,
        linkedDebtId: String?,
        createDebtFromLoan: Boolean,
        loanPartyName: String,
        loanDueDateEpochDay: Long?,
        loanPriority: DebtPriority,
        clientTransactionId: String?
    ) -> Boolean,
    onDeleteTransaction: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val finColors = LocalFinanceColors.current
    val prefersReducedMotion = rememberPrefersReducedMotion()
    val isEditMode = existingTransaction != null
    val todayEpochDay = remember { DateUtils.todayEpochDay() }
    val sessionClientTransactionId = remember(existingTransaction?.id) {
        existingTransaction?.id ?: "tx_${java.util.UUID.randomUUID().toString().take(8)}"
    }

    var selectedType by remember(existingTransaction?.id, initialType) {
        mutableStateOf(existingTransaction?.type ?: initialType)
    }
    val filteredCategories = remember(selectedType, categories, existingTransaction?.categoryId) {
        categories.filter { cat ->
            cat.type == selectedType && (!cat.isArchived || cat.id == existingTransaction?.categoryId)
        }
    }

    var hasUserTouchedCategory by remember(existingTransaction?.id) { mutableStateOf(false) }
    var selectedCategoryId by remember(existingTransaction?.id, initialType) {
        val initType = existingTransaction?.type ?: initialType
        val initialCats = categories.filter { cat ->
            cat.type == initType && (!cat.isArchived || cat.id == existingTransaction?.categoryId)
        }
        val initialCat = existingTransaction?.categoryId
            ?.takeIf { id -> initialCats.any { it.id == id } }
            ?: initialCats.firstOrNull()?.id
            ?: ""
        mutableStateOf(initialCat)
    }
    LaunchedEffect(filteredCategories) {
        if (!hasUserTouchedCategory && selectedCategoryId.isBlank() && filteredCategories.isNotEmpty()) {
            selectedCategoryId = filteredCategories.first().id
        }
    }
    val selectedCategory = remember(selectedCategoryId, categories) {
        categories.firstOrNull { it.id == selectedCategoryId }
    }
    val isLoanReceiptSelected = selectedType == TransactionType.INCOME &&
        (selectedCategoryId == "cat_loan_receipt" || selectedCategory?.incomeRole == CategoryIncomeRole.LOAN_RECEIPT)

    val selectableAccounts = remember(wallets, accounts, existingTransaction?.accountId) {
        if (wallets.isNotEmpty()) {
            wallets
                .filter { !it.isArchived || it.id == existingTransaction?.accountId }
                .map { w ->
                    if (w.isArchived) w.toAccount().copy(typeLabel = "${w.walletType.label} • Diarsipkan")
                    else w.toAccount()
                }
        } else {
            accounts
        }
    }

    var hasUserTouchedWallet by remember(existingTransaction?.id) { mutableStateOf(false) }
    var selectedAccountId by remember(existingTransaction?.id) {
        val initialAcc = when {
            existingTransaction != null &&
                existingTransaction.isWalletAllocated &&
                existingTransaction.accountId.isNotBlank() &&
                existingTransaction.accountId != "unallocated" &&
                selectableAccounts.any { it.id == existingTransaction.accountId } ->
                existingTransaction.accountId
            existingTransaction == null ->
                defaultWalletId?.takeIf { id -> selectableAccounts.any { it.id == id } } ?: ""
            else -> ""
        }
        mutableStateOf(initialAcc)
    }
    LaunchedEffect(defaultWalletId, selectableAccounts) {
        if (!isEditMode && !hasUserTouchedWallet && selectedAccountId.isBlank() && !defaultWalletId.isNullOrBlank()) {
            if (selectableAccounts.any { it.id == defaultWalletId }) {
                selectedAccountId = defaultWalletId
            }
        }
    }
    val amountFocusRequester = remember { FocusRequester() }
    var amountText by remember(existingTransaction?.id) {
        mutableStateOf(existingTransaction?.amountRupiah?.toString() ?: "")
    }
    var noteText by remember(existingTransaction?.id) {
        mutableStateOf(existingTransaction?.note ?: "")
    }
    var selectedEpochDay by remember(existingTransaction?.id) {
        mutableLongStateOf(existingTransaction?.dateEpochDay ?: todayEpochDay)
    }
    var isRecurring by remember(existingTransaction?.id) {
        mutableStateOf(existingTransaction?.isRecurring ?: false)
    }
    var recurrenceFrequency by remember(existingTransaction?.id) {
        mutableStateOf(existingTransaction?.recurrenceFrequency ?: RecurrenceFrequency.MONTHLY)
    }

    // Loan linking state (when Penerimaan pinjaman is chosen)
    val linkableDebts = remember(debts) { debts.filter { it.kind == DebtKind.DEBT } }
    var loanLinkOption by remember(existingTransaction?.id) {
        mutableStateOf(
            when {
                existingTransaction?.linkedDebtId != null -> LoanLinkOption.LINK_EXISTING
                existingTransaction != null -> LoanLinkOption.NO_LINK
                else -> LoanLinkOption.CREATE_NEW
            }
        )
    }
    var selectedLinkedDebtId by remember(existingTransaction?.id) {
        mutableStateOf(existingTransaction?.linkedDebtId ?: linkableDebts.firstOrNull()?.id)
    }
    var loanPartyInput by remember(existingTransaction?.id) { mutableStateOf("") }
    var hasLoanDueDate by remember(existingTransaction?.id) { mutableStateOf(true) }
    var loanDueEpochDay by remember(existingTransaction?.id) { mutableLongStateOf(todayEpochDay + 30L) }
    var showLoanDuePicker by remember { mutableStateOf(false) }
    var loanPriority by remember(existingTransaction?.id) { mutableStateOf(DebtPriority.MEDIUM) }

    var showDatePicker by remember { mutableStateOf(false) }
    var amountError by remember(existingTransaction?.id) { mutableStateOf<String?>(null) }
    var dateError by remember(existingTransaction?.id) { mutableStateOf<String?>(null) }
    var categoryError by remember(existingTransaction?.id) { mutableStateOf<String?>(null) }
    var walletError by remember(existingTransaction?.id) { mutableStateOf<String?>(null) }
    var isSubmitting by remember(existingTransaction?.id) { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(selectedAlternativeWalletEvent) {
        val altId = selectedAlternativeWalletEvent?.second
        if (!altId.isNullOrBlank() && selectableAccounts.any { it.id == altId }) {
            hasUserTouchedWallet = true
            selectedAccountId = altId
            walletError = null
        }
    }
    LaunchedEffect(focusAmountInputNonce) {
        if (focusAmountInputNonce > 0L) {
            runCatching { amountFocusRequester.requestFocus() }
        }
    }

    val parsedAmount = amountText.filter { it.isDigit() }.toLongOrNull() ?: 0L

    if (showDeleteConfirm && existingTransaction != null && onDeleteTransaction != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Hapus Transaksi?") },
            text = {
                Text(
                    "Transaksi sebesar ${RupiahFormatter.format(existingTransaction.amountRupiah)} pada ${DateUtils.formatShortDate(existingTransaction.dateEpochDay)} akan dihapus."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteTransaction(existingTransaction.id)
                    },
                    modifier = Modifier.testTag("confirm_delete_in_edit")
                ) {
                    Text("Hapus", color = finColors.expense, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Batal") }
            }
        )
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateUtils.epochDayToUtcMillis(selectedEpochDay)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val picked = DateUtils.millisToEpochDay(millis)
                            selectedEpochDay = picked
                            dateError = TransactionValidator.validateDate(picked, todayEpochDay)
                        }
                        showDatePicker = false
                    },
                    modifier = Modifier.testTag("confirm_tx_date")
                ) { Text("Pilih") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Batal") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showLoanDuePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateUtils.epochDayToUtcMillis(loanDueEpochDay)
        )
        DatePickerDialog(
            onDismissRequest = { showLoanDuePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        loanDueEpochDay = DateUtils.millisToEpochDay(millis)
                    }
                    showLoanDuePicker = false
                }) { Text("Pilih") }
            },
            dismissButton = {
                TextButton(onClick = { showLoanDuePicker = false }) { Text("Batal") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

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
                            text = if (isEditMode) "Edit Transaksi" else stringResource(R.string.add_transaction_title),
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                        DataSourceModePill(
                            isDemoMode = isDemoMode,
                            isOfflineMode = isOfflineMode,
                            isDeviceOnline = isDeviceOnline,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(48.dp).testTag("btn_back_add_tx")
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.cd_back))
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Jenis Transaksi
                SoftNeumorphicCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Jenis Transaksi", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                        SoftNeumorphicInset(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 14.dp,
                            contentPadding = PaddingValues(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TransactionType.entries.forEach { type ->
                                    val isSelected = selectedType == type
                                    val activeBg = if (type == TransactionType.INCOME) finColors.income else finColors.expense
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (isSelected) activeBg else Color.Transparent)
                                            .clickable {
                                                if (selectedType != type) {
                                                    selectedType = type
                                                    val stillMatches = categories.any {
                                                        it.id == selectedCategoryId &&
                                                            it.type == type &&
                                                            (!it.isArchived || it.id == existingTransaction?.categoryId)
                                                    }
                                                    if (!stillMatches) {
                                                        selectedCategoryId = categories
                                                            .firstOrNull { it.type == type && !it.isArchived }?.id ?: ""
                                                    }
                                                    categoryError = null
                                                }
                                            }
                                            .testTag("tx_type_${type.name.lowercase()}"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = if (type == TransactionType.INCOME) Icons.Outlined.ArrowDownward else Icons.Outlined.ArrowUpward,
                                            contentDescription = null,
                                            tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = type.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(start = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. Nominal Rupiah + Validasi
                SoftNeumorphicCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Nominal (Rupiah)", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                        OutlinedTextField(
                            value = amountText,
                            onValueChange = { input ->
                                val digits = input.filter { it.isDigit() }.take(12)
                                amountText = digits
                                amountError = if (digits.isNotEmpty()) TransactionValidator.validateAmount(digits) else null
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(amountFocusRequester)
                                .testTag("input_amount_rupiah"),
                            prefix = { Text("Rp ", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) },
                            placeholder = { Text("Contoh: 150000") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            isError = amountError != null,
                            supportingText = {
                                if (amountError != null) Text(amountError!!)
                                else if (parsedAmount > 0L) Text("Terbaca: ${RupiahFormatter.format(parsedAmount)}")
                                else Text("Masukkan angka Rupiah lebih dari 0")
                            },
                            shape = RoundedCornerShape(14.dp)
                        )
                    }
                }

                // 3. Kategori + shortcut Kelola Kategori
                SoftNeumorphicCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Kategori", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            TextButton(
                                onClick = onOpenCategories,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("btn_manage_categories_in_add_tx")
                            ) {
                                Text("Kelola Kategori", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            filteredCategories.forEach { category ->
                                val isSelected = category.id == selectedCategoryId
                                val catColor = Color(category.colorHex)
                                val displayLabel = if (category.isArchived) "${category.name} (Arsip)" else category.name
                                Row(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isSelected) catColor.copy(alpha = 0.18f) else finColors.sunkenSurface)
                                        .border(
                                            width = if (isSelected) 1.5.dp else 1.dp,
                                            color = if (isSelected) catColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable {
                                            hasUserTouchedCategory = true
                                            selectedCategoryId = category.id
                                            categoryError = null
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                        .testTag("category_chip_${category.id}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    CategoryVectorIcon(iconKey = category.iconKey, tint = catColor, size = 18.dp)
                                    Text(
                                        text = displayLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                        if (filteredCategories.isEmpty()) {
                            Text(
                                text = "Belum ada kategori aktif untuk ${selectedType.label.lowercase()}. Tambahkan kategori terlebih dahulu lewat Kelola Kategori.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (categoryError != null) {
                            Text(
                                text = categoryError!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = finColors.expense,
                                modifier = Modifier.testTag("tx_category_error")
                            )
                        }
                    }
                }

                // 3b. Loan Receipt Special Panel (distinguished from regular income + debt linking)
                AnimatedVisibility(
                    visible = isLoanReceiptSelected,
                    enter = if (prefersReducedMotion) EnterTransition.None else fadeIn() + expandVertically(),
                    exit = if (prefersReducedMotion) ExitTransition.None else fadeOut() + shrinkVertically()
                ) {
                    SoftNeumorphicCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("loan_receipt_linking_card")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Outlined.Info, contentDescription = null, tint = finColors.warning)
                                Text(
                                    text = "Penerimaan Pinjaman (Bukan Pendapatan Biasa)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = finColors.warning
                                )
                            }
                            Text(
                                text = "Dana ini menambah saldo akun Anda, namun dipisahkan dari penghasilan rutin pada grafik/analisis dan dapat ditautkan ke daftar utang.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val options = buildList {
                                    if (!isEditMode || existingTransaction?.linkedDebtId == null) {
                                        add(LoanLinkOption.CREATE_NEW to "Buat Utang Baru")
                                    }
                                    if (linkableDebts.isNotEmpty()) {
                                        add(LoanLinkOption.LINK_EXISTING to "Tautkan Utang")
                                    }
                                    add(LoanLinkOption.NO_LINK to "Tanpa Tautan")
                                }
                                options.forEach { (opt, label) ->
                                    val selected = loanLinkOption == opt
                                    Box(
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (selected) MaterialTheme.colorScheme.primary else finColors.sunkenSurface)
                                            .clickable { loanLinkOption = opt }
                                            .padding(vertical = 10.dp, horizontal = 12.dp)
                                            .testTag("loan_opt_${opt.name.lowercase()}"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }

                            if (loanLinkOption == LoanLinkOption.CREATE_NEW) {
                                OutlinedTextField(
                                    value = loanPartyInput,
                                    onValueChange = { loanPartyInput = it },
                                    label = { Text("Nama Pemberi Pinjaman") },
                                    placeholder = { Text("Contoh: Koperasi / Rekan") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("input_loan_party")
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Tanggal jatuh tempo utang", style = MaterialTheme.typography.bodySmall)
                                    Switch(checked = hasLoanDueDate, onCheckedChange = { hasLoanDueDate = it })
                                }
                                if (hasLoanDueDate) {
                                    OutlinedButton(
                                        onClick = { showLoanDuePicker = true },
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Outlined.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Text("Jatuh tempo: ${DateUtils.formatShortDate(loanDueEpochDay)}", modifier = Modifier.padding(start = 8.dp))
                                    }
                                }
                                Text("Prioritas Utang:", style = MaterialTheme.typography.labelSmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    DebtPriority.entries.forEach { p ->
                                        val selected = loanPriority == p
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (selected) MaterialTheme.colorScheme.secondaryContainer else finColors.sunkenSurface)
                                                .clickable { loanPriority = p }
                                                .padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = p.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            } else if (loanLinkOption == LoanLinkOption.LINK_EXISTING && linkableDebts.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Pilih catatan utang terkait:", style = MaterialTheme.typography.labelSmall)
                                    linkableDebts.forEach { debt ->
                                        val selected = selectedLinkedDebtId == debt.id
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (selected) MaterialTheme.colorScheme.primaryContainer else finColors.sunkenSurface)
                                                .clickable { selectedLinkedDebtId = debt.id }
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(debt.partyName, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                                Text("Pokok ${RupiahFormatter.format(debt.initialPrincipalRupiah)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            if (selected) Icon(Icons.Outlined.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Dompet / Sumber Dana
                SoftNeumorphicCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Dompet / Sumber Dana", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                        if (existingTransaction != null && !existingTransaction.isWalletAllocated) {
                            SoftNeumorphicInset(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "Transaksi lama ini belum dialokasikan ke dompet. Memilih dompet di bawah dan menyimpan akan menetapkan alokasinya tanpa mengubah nominal atau catatan.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = finColors.warning
                                )
                            }
                        } else if (!isEditMode && selectedAccountId.isNotBlank() && selectedAccountId == defaultWalletId && !hasUserTouchedWallet) {
                            Text(
                                text = "Dipilih otomatis dari dompet default. Ketuk dompet lain jika ingin mengganti tujuan.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else if (selectedAccountId.isBlank()) {
                            Text(
                                text = if (selectedType == TransactionType.INCOME) {
                                    "Pilih dompet tujuan tempat pemasukan ini disimpan (wajib dipilih)."
                                } else {
                                    "Pilih dompet sumber dana untuk transaksi ini (wajib dipilih)."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            selectableAccounts.forEach { account ->
                                val isSelected = account.id == selectedAccountId
                                val isDefaultChoice = !defaultWalletId.isNullOrBlank() && account.id == defaultWalletId
                                val balanceItem = walletBalances.firstOrNull { it.wallet.id == account.id }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else finColors.sunkenSurface)
                                        .border(
                                            width = if (isSelected) 1.5.dp else 1.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .clickable {
                                            hasUserTouchedWallet = true
                                            selectedAccountId = account.id
                                            walletError = null
                                        }
                                        .padding(horizontal = 14.dp, vertical = 12.dp)
                                        .testTag("account_option_${account.id}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.AccountBalanceWallet,
                                            contentDescription = null,
                                            tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Column {
                                            Text(account.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                            val subtitleText = buildString {
                                                append(if (isDefaultChoice) "${account.typeLabel} • Default" else account.typeLabel)
                                                if (balanceItem != null) {
                                                    append(" • Saldo: ${RupiahFormatter.format(balanceItem.spendableBalanceRupiah)}")
                                                    if (balanceItem.needsBalanceReview) {
                                                        append(" • Perlu ditinjau")
                                                    }
                                                }
                                            }
                                            Text(
                                                text = subtitleText,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (balanceItem?.needsBalanceReview == true) finColors.expense else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    if (isSelected) {
                                        Icon(Icons.Outlined.Check, contentDescription = "Dipilih", tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                        if (walletError != null) {
                            Text(
                                text = walletError!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = finColors.expense,
                                modifier = Modifier.testTag("tx_wallet_error")
                            )
                        }
                    }
                }

                // 5. Tanggal & Catatan
                SoftNeumorphicCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Tanggal & Catatan", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(finColors.sunkenSurface)
                                    .border(
                                        width = 1.dp,
                                        color = if (dateError != null) finColors.expense else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable { showDatePicker = true }
                                    .padding(horizontal = 14.dp)
                                    .testTag("btn_pick_tx_date"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(
                                        imageVector = Icons.Outlined.CalendarToday,
                                        contentDescription = null,
                                        tint = if (dateError != null) finColors.expense else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(DateUtils.formatShortDate(selectedEpochDay), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                }
                                Text("Ubah", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            }
                            if (dateError != null) {
                                Text(dateError!!, style = MaterialTheme.typography.bodySmall, color = finColors.expense, modifier = Modifier.padding(start = 4.dp).testTag("tx_date_error"))
                            } else {
                                Text(
                                    text = "Maksimal tanggal hari ini (${DateUtils.formatShortDate(todayEpochDay)})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 4.dp)
                                )
                            }
                        }

                        OutlinedTextField(
                            value = noteText,
                            onValueChange = { noteText = it },
                            modifier = Modifier.fillMaxWidth().testTag("input_note"),
                            label = { Text("Catatan (Opsional)") },
                            placeholder = { Text("Contoh: Belanja kebutuhan dapur") },
                            minLines = 2,
                            maxLines = 4,
                            shape = RoundedCornerShape(14.dp)
                        )
                    }
                }

                // 6. Transaksi Berulang
                SoftNeumorphicCard(modifier = Modifier.fillMaxWidth()) {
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
                                Icon(Icons.Outlined.Repeat, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column {
                                    Text("Transaksi Berulang (Opsional)", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = "Akan meminta persetujuan Anda saat jatuh tempo, tidak dicatat otomatis.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(checked = isRecurring, onCheckedChange = { isRecurring = it }, modifier = Modifier.testTag("switch_recurring_tx"))
                        }

                        AnimatedVisibility(
                            visible = isRecurring,
                            enter = if (prefersReducedMotion) EnterTransition.None else fadeIn() + expandVertically(),
                            exit = if (prefersReducedMotion) ExitTransition.None else fadeOut() + shrinkVertically()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    RecurrenceFrequency.entries.forEach { freq ->
                                        val selected = recurrenceFrequency == freq
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (selected) MaterialTheme.colorScheme.primaryContainer else finColors.sunkenSurface)
                                                .border(
                                                    width = if (selected) 1.5.dp else 1.dp,
                                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                                    shape = RoundedCornerShape(12.dp)
                                                )
                                                .clickable { recurrenceFrequency = freq }
                                                .testTag("freq_option_${freq.name.lowercase()}"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(freq.label, style = MaterialTheme.typography.labelMedium, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                                        }
                                    }
                                }
                                val nextDue = DateUtils.nextRecurrenceEpochDay(selectedEpochDay, recurrenceFrequency)
                                Text(
                                    text = "Pengingat persetujuan berikutnya: ${DateUtils.formatShortDate(nextDue)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = finColors.info
                                )
                            }
                        }
                    }
                }

                // Save Button
                Button(
                    onClick = {
                        if (isSubmitting) return@Button
                        val currentCategory = filteredCategories.firstOrNull { it.id == selectedCategoryId }
                        val validAccountIds = selectableAccounts.map { it.id }.toSet()
                        val validation = TransactionValidator.validateComplete(
                            rawDigits = amountText.filter { it.isDigit() },
                            dateEpochDay = selectedEpochDay,
                            selectedCategory = currentCategory,
                            expectedType = selectedType,
                            accountId = selectedAccountId,
                            validAccountIds = validAccountIds,
                            todayEpochDay = todayEpochDay
                        )
                        amountError = validation.amountError
                        dateError = validation.dateError
                        categoryError = validation.categoryError
                        walletError = validation.walletError

                        if (validation.isValid) {
                            isSubmitting = true
                            val saved = onSaveTransaction(
                                existingTransaction?.id,
                                selectedType,
                                parsedAmount,
                                selectedCategoryId,
                                selectedAccountId,
                                selectedEpochDay,
                                noteText,
                                isRecurring,
                                if (isRecurring) recurrenceFrequency else null,
                                if (isLoanReceiptSelected && loanLinkOption == LoanLinkOption.LINK_EXISTING) selectedLinkedDebtId else null,
                                isLoanReceiptSelected && loanLinkOption == LoanLinkOption.CREATE_NEW,
                                loanPartyInput,
                                if (hasLoanDueDate) loanDueEpochDay else null,
                                loanPriority,
                                sessionClientTransactionId
                            )
                            if (saved) {
                                onBack()
                            } else {
                                isSubmitting = false
                            }
                        }
                    },
                    enabled = !isSubmitting,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("btn_save_transaction")
                ) {
                    Text(
                        text = when {
                            isSubmitting -> "Menyimpan..."
                            isEditMode -> "Simpan Perubahan"
                            else -> "Simpan Transaksi"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (isEditMode && onDeleteTransaction != null) {
                    OutlinedButton(
                        onClick = { showDeleteConfirm = true },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = finColors.expense),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("btn_delete_in_edit")
                    ) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("Hapus Transaksi", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(start = 6.dp))
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
