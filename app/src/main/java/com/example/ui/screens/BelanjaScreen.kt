package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.calculation.DateUtils
import com.example.calculation.RupiahFormatter
import com.example.calculation.TransactionValidator
import com.example.model.DateRange
import com.example.model.ShoppingItem
import com.example.model.ShoppingPeriod
import com.example.model.TransactionType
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
import com.example.ui.components.SyncStatusPill
import com.example.ui.components.matchesDateFilter
import com.example.ui.theme.LocalFinanceColors
import com.example.viewmodel.MainUiState

private enum class ShoppingStatusFilter(val label: String) {
    ALL("Semua"),
    PENDING("Belum Dibeli"),
    PURCHASED("Sudah Dibeli")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BelanjaScreen(
    uiState: MainUiState,
    onBack: () -> Unit,
    onToggleDemoMode: (Boolean) -> Unit,
    onSelectPeriod: (ShoppingPeriod) -> Unit,
    onSaveShoppingItem: (
        existingId: String?,
        name: String,
        quantityLabel: String,
        estimatedPriceRupiah: Long,
        categoryId: String,
        period: ShoppingPeriod
    ) -> Unit,
    onTogglePurchased: (itemId: String) -> Unit,
    onDeleteShoppingItem: (itemId: String) -> Unit,
    onConvertToExpense: (items: List<ShoppingItem>, accountId: String, dateEpochDay: Long) -> Boolean,
    onDismissCloudMessages: () -> Unit = {},
    onRetrySync: () -> Unit = {},
    onOpenSyncCenter: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val finColors = LocalFinanceColors.current
    val selectedPeriod = uiState.selectedShoppingPeriod
    val categoryMap = remember(uiState.categories) { uiState.categories.associateBy { it.id } }
    val expenseCategories = remember(uiState.categories) {
        uiState.categories.filter { it.type == TransactionType.EXPENSE && !it.isArchived }
    }

    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf(ShoppingStatusFilter.ALL) }
    var dateFilter by remember { mutableStateOf(ListDateFilter.ALL) }
    var customRange by remember {
        mutableStateOf(DateRange(uiState.referenceDay - 30L, uiState.referenceDay))
    }
    var showRangeDialog by remember { mutableStateOf(false) }

    val periodItems = remember(
        uiState.shoppingItems,
        selectedPeriod,
        searchQuery,
        statusFilter,
        dateFilter,
        customRange,
        uiState.referenceDay,
        categoryMap
    ) {
        val q = searchQuery.trim().lowercase()
        uiState.shoppingItems.filter { item ->
            val matchesPeriod = item.period == selectedPeriod
            val catName = categoryMap[item.categoryId]?.name?.lowercase() ?: ""
            val matchesSearch = q.isEmpty() ||
                item.name.lowercase().contains(q) ||
                item.quantityLabel.lowercase().contains(q) ||
                catName.contains(q)
            val matchesStatus = when (statusFilter) {
                ShoppingStatusFilter.ALL -> true
                ShoppingStatusFilter.PENDING -> !item.isPurchased
                ShoppingStatusFilter.PURCHASED -> item.isPurchased
            }
            val matchesDate = matchesDateFilter(
                epochDay = item.createdAtEpochDay.takeIf { it > 0L },
                filter = dateFilter,
                customRange = customRange,
                referenceDay = uiState.referenceDay
            )
            matchesPeriod && matchesSearch && matchesStatus && matchesDate
        }
    }
    val totalEstimated = periodItems.sumOf { it.estimatedPriceRupiah }
    val purchasedReadyToConvert = periodItems.filter { it.isPurchased && it.convertedTransactionId == null }
    val purchasedEstimatedTotal = periodItems.filter { it.isPurchased }.sumOf { it.estimatedPriceRupiah }

    var showItemDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<ShoppingItem?>(null) }
    var nameInput by remember { mutableStateOf("") }
    var qtyInput by remember { mutableStateOf("") }
    var priceInput by remember { mutableStateOf("") }
    var catInputId by remember { mutableStateOf(expenseCategories.firstOrNull()?.id ?: "cat_groceries") }
    var periodInput by remember { mutableStateOf(selectedPeriod) }
    var itemError by remember { mutableStateOf<String?>(null) }

    val activeWalletItems = remember(uiState.walletBalances) {
        uiState.walletBalances.filter { !it.wallet.isArchived }
    }
    var itemsToConvert by remember { mutableStateOf<List<ShoppingItem>?>(null) }
    var convertAccountId by remember(activeWalletItems, uiState.accounts) {
        mutableStateOf(activeWalletItems.firstOrNull()?.wallet?.id ?: uiState.accounts.firstOrNull()?.id ?: "")
    }
    androidx.compose.runtime.LaunchedEffect(uiState.selectedAlternativeWalletEvent) {
        val altId = uiState.selectedAlternativeWalletEvent?.second
        if (!altId.isNullOrBlank() && itemsToConvert != null) {
            convertAccountId = altId
        }
    }
    var pendingDeleteItem by remember { mutableStateOf<ShoppingItem?>(null) }

    fun openAddItem() {
        editingItem = null
        nameInput = ""
        qtyInput = "1 unit"
        priceInput = ""
        catInputId = expenseCategories.firstOrNull()?.id ?: "cat_groceries"
        periodInput = selectedPeriod
        itemError = null
        showItemDialog = true
    }

    fun openEditItem(item: ShoppingItem) {
        editingItem = item
        nameInput = item.name
        qtyInput = item.quantityLabel
        priceInput = item.estimatedPriceRupiah.toString()
        catInputId = item.categoryId
        periodInput = item.period
        itemError = null
        showItemDialog = true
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

    if (showItemDialog) {
        AlertDialog(
            onDismissRequest = { showItemDialog = false },
            title = { Text(if (editingItem == null) "Tambah Daftar Belanja" else "Edit Barang Belanja") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .imePadding(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it; itemError = null },
                        label = { Text("Nama Barang") },
                        placeholder = { Text("Contoh: Beras 5 kg") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("input_shopping_name")
                    )
                    OutlinedTextField(
                        value = qtyInput,
                        onValueChange = { qtyInput = it },
                        label = { Text("Jumlah / Satuan") },
                        placeholder = { Text("Contoh: 2 kg / 1 paket") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = priceInput,
                        onValueChange = { priceInput = it.filter { c -> c.isDigit() }.take(12); itemError = null },
                        prefix = { Text("Rp ") },
                        label = { Text("Perkiraan Harga Total") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("input_shopping_price")
                    )
                    Text("Periode Daftar:", style = MaterialTheme.typography.labelSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ShoppingPeriod.entries.forEach { p ->
                            val selected = periodInput == p
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) MaterialTheme.colorScheme.primary else finColors.sunkenSurface)
                                    .clickable { periodInput = p }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(p.label, style = MaterialTheme.typography.labelSmall, color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                    Text("Kategori Pengeluaran:", style = MaterialTheme.typography.labelSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        expenseCategories.forEach { cat ->
                            val selected = catInputId == cat.id
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) MaterialTheme.colorScheme.primary else finColors.sunkenSurface)
                                    .clickable { catInputId = cat.id }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = cat.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    if (itemError != null) {
                        Text(itemError!!, style = MaterialTheme.typography.bodySmall, color = finColors.expense)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val amtErr = TransactionValidator.validateAmount(priceInput)
                        if (nameInput.isBlank()) {
                            itemError = "Nama barang wajib diisi."
                        } else if (amtErr != null) {
                            itemError = amtErr
                        } else {
                            onSaveShoppingItem(editingItem?.id, nameInput, qtyInput, priceInput.toLong(), catInputId, periodInput)
                            showItemDialog = false
                        }
                    },
                    modifier = Modifier.testTag("btn_save_shopping_item")
                ) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { showItemDialog = false }) { Text("Batal") }
            }
        )
    }

    if (itemsToConvert != null) {
        val targetList = itemsToConvert!!
        val totalConvert = targetList.sumOf { it.estimatedPriceRupiah }
        AlertDialog(
            onDismissRequest = { itemsToConvert = null },
            title = { Text("Catat sebagai Pengeluaran?") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .imePadding(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "${targetList.size} barang yang sudah dibeli (total ${RupiahFormatter.format(totalConvert)}) akan dicatat ke Transaksi Pengeluaran pada tanggal ${DateUtils.formatShortDate(uiState.referenceDay)}.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text("Pilih dompet pengeluaran:", style = MaterialTheme.typography.labelSmall)
                    val walletOptions = activeWalletItems.map { it.wallet.toAccount() }.ifEmpty { uiState.accounts }
                    walletOptions.forEach { acc ->
                        val selected = acc.id == convertAccountId
                        val bal = activeWalletItems.firstOrNull { it.wallet.id == acc.id }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) MaterialTheme.colorScheme.primary else finColors.sunkenSurface)
                                .clickable { convertAccountId = acc.id }
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = acc.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                            if (bal != null) {
                                Text(
                                    text = RupiahFormatter.formatCompact(bal.spendableBalanceRupiah),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val ok = onConvertToExpense(targetList, convertAccountId, uiState.referenceDay)
                        if (ok) {
                            itemsToConvert = null
                        }
                    },
                    modifier = Modifier.testTag("btn_confirm_convert_shopping")
                ) { Text("Catat Pengeluaran", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { itemsToConvert = null }) { Text("Batal") }
            }
        )
    }

    if (pendingDeleteItem != null) {
        val target = pendingDeleteItem!!
        AlertDialog(
            onDismissRequest = { pendingDeleteItem = null },
            title = { Text("Hapus Barang Belanja?") },
            text = { Text("Barang \"${target.name}\" akan dihapus dari daftar belanja.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteShoppingItem(target.id)
                        pendingDeleteItem = null
                    },
                    modifier = Modifier.testTag("confirm_delete_shopping")
                ) { Text("Hapus", color = finColors.expense, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteItem = null }) { Text("Batal") }
            }
        )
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
                            text = "Daftar Belanja",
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
                    IconButton(onClick = { openAddItem() }, modifier = Modifier.size(48.dp).testTag("btn_add_shopping")) {
                        Icon(Icons.Outlined.Add, contentDescription = "Tambah barang belanja")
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
                modifier = Modifier.fillMaxSize().widthIn(max = 760.dp).testTag("belanja_screen_list"),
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
                            label = "Memuat daftar belanja..."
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
                    SoftNeumorphicInset(modifier = Modifier.fillMaxWidth(), cornerRadius = 14.dp, contentPadding = PaddingValues(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ShoppingPeriod.entries.forEach { period ->
                                val selected = period == selectedPeriod
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                                        .clickable { onSelectPeriod(period) }
                                        .testTag("shopping_period_${period.name.lowercase()}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = period.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    SearchInputField(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = "Cari nama barang atau kategori...",
                        testTag = "input_search_shopping"
                    )
                }

                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ShoppingStatusFilter.entries.forEach { st ->
                            val selected = statusFilter == st
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) MaterialTheme.colorScheme.secondaryContainer else finColors.sunkenSurface)
                                    .clickable { statusFilter = st }
                                    .testTag("shopping_status_${st.name.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = st.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                item {
                    DateFilterChipsRow(
                        selectedFilter = dateFilter,
                        customRange = customRange,
                        availableFilters = listOf(ListDateFilter.ALL, ListDateFilter.TODAY, ListDateFilter.WEEK, ListDateFilter.MONTH, ListDateFilter.CUSTOM),
                        onSelectFilter = { dateFilter = it },
                        onOpenCustomRange = { showRangeDialog = true },
                        testTagPrefix = "shopping_date_filter"
                    )
                }

                if (periodItems.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "Daftar Belanja ${selectedPeriod.label} Kosong",
                            description = "Tambahkan barang belanja ${selectedPeriod.label.lowercase()} atau ubah kata kunci dan filter yang aktif.",
                            actionLabel = "Tambah Barang Belanja",
                            onActionClick = { openAddItem() },
                            secondaryActionLabel = if (uiState.isDemoMode) null else "Aktifkan Mode Demo",
                            onSecondaryActionClick = if (uiState.isDemoMode) null else {
                                { onToggleDemoMode(true) }
                            },
                            testTag = "belanja_empty_state"
                        )
                    }
                } else {
                    item {
                        SoftNeumorphicCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Ringkasan Belanja ${selectedPeriod.label}", style = MaterialTheme.typography.titleMedium)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column {
                                        Text("Total Estimasi", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(RupiahFormatter.format(totalEstimated), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("Sudah Dibeli", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(RupiahFormatter.format(purchasedEstimatedTotal), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = finColors.income)
                                    }
                                }

                                if (purchasedReadyToConvert.isNotEmpty()) {
                                    Button(
                                        onClick = { itemsToConvert = purchasedReadyToConvert },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("btn_convert_all_purchased")
                                    ) {
                                        Icon(Icons.AutoMirrored.Outlined.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Text("Catat ${purchasedReadyToConvert.size} Barang Terbeli ke Pengeluaran", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 6.dp))
                                    }
                                }
                            }
                        }
                    }

                    items(periodItems, key = { it.id }) { item ->
                        val cat = categoryMap[item.categoryId]
                        val isConverted = item.convertedTransactionId != null

                        SoftNeumorphicCard(
                            modifier = Modifier.fillMaxWidth().testTag("shopping_item_${item.id}"),
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Checkbox(
                                        checked = item.isPurchased,
                                        onCheckedChange = { onTogglePurchased(item.id) },
                                        modifier = Modifier.testTag("checkbox_shopping_${item.id}")
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${item.name} (${item.quantityLabel})",
                                            style = MaterialTheme.typography.titleSmall,
                                            textDecoration = if (item.isPurchased) TextDecoration.LineThrough else TextDecoration.None
                                        )
                                        val datePart = if (item.createdAtEpochDay > 0L) " • ${DateUtils.formatShortDate(item.createdAtEpochDay)}" else ""
                                        Text(
                                            text = "${cat?.name ?: "Belanja"} • ${RupiahFormatter.format(item.estimatedPriceRupiah)}$datePart",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { openEditItem(item) }, modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)) {
                                        Icon(Icons.Outlined.Edit, contentDescription = "Edit barang", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { pendingDeleteItem = item }, modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Hapus barang", modifier = Modifier.size(18.dp))
                                    }
                                }

                                if (isConverted) {
                                    Row(
                                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(finColors.incomeContainer).padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = finColors.income, modifier = Modifier.size(15.dp))
                                        Text("Sudah dicatat sebagai transaksi pengeluaran", style = MaterialTheme.typography.labelSmall, color = finColors.income, fontWeight = FontWeight.Bold)
                                    }
                                } else if (item.isPurchased) {
                                    OutlinedButton(
                                        onClick = { itemsToConvert = listOf(item) },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_convert_single_${item.id}")
                                    ) {
                                        Icon(Icons.AutoMirrored.Outlined.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Text("Catat sebagai Pengeluaran", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(start = 6.dp))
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
