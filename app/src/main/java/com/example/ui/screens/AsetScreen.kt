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
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.getValue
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
    onDismissCloudMessages: () -> Unit = {},
    onRetrySync: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val finColors = LocalFinanceColors.current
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
                        Text("Aset Keluarga", style = MaterialTheme.typography.titleLarge)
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
                        onClick = { openAdd() },
                        modifier = Modifier.size(48.dp).testTag("btn_add_asset")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = "Tambah aset")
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

                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        }
    }
}
