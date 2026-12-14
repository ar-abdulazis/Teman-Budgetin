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
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.Category
import com.example.model.CategoryClassification
import com.example.model.CategoryIncomeRole
import com.example.model.TransactionType
import com.example.ui.components.CategoryIconBadge
import com.example.ui.components.CategoryVectorIcon
import com.example.ui.components.CloudFeedbackBanner
import com.example.ui.components.DataSourceModePill
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ScreenLoadingIndicator
import com.example.ui.components.SearchInputField
import com.example.ui.components.SoftNeumorphicCard
import com.example.ui.components.SoftNeumorphicInset
import com.example.ui.theme.LocalFinanceColors
import com.example.viewmodel.MainUiState

private val categoryColorOptions = listOf(
    0xFF0D9488L,
    0xFF15803DL,
    0xFF0284C7L,
    0xFF2563EBL,
    0xFF7C3AEDL,
    0xFFD97706L,
    0xFFEA580CL,
    0xFFDC2626L
)

private val categoryIconOptions = listOf(
    "shopping_cart",
    "restaurant",
    "local_cafe",
    "bolt",
    "home",
    "directions_car",
    "school",
    "medical_services",
    "payments",
    "work",
    "storefront",
    "card_giftcard",
    "volunteer_activism",
    "account_balance",
    "savings",
    "credit_card",
    "pets",
    "receipt"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun KategoriScreen(
    uiState: MainUiState,
    onBack: () -> Unit,
    onSaveCategory: (
        existingId: String?,
        name: String,
        type: TransactionType,
        colorHex: Long,
        iconKey: String,
        incomeRole: CategoryIncomeRole,
        classification: CategoryClassification
    ) -> Boolean,
    onToggleArchive: (String) -> Unit,
    onDeleteCategory: (String) -> Boolean = { false },
    onDismissCloudMessages: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val finColors = LocalFinanceColors.current
    var selectedTab by remember { mutableStateOf(TransactionType.EXPENSE) }
    var searchQuery by remember { mutableStateOf("") }
    var showArchivedOnly by remember { mutableStateOf(false) }

    var showDialog by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<Category?>(null) }
    var nameInput by remember { mutableStateOf("") }
    var typeInput by remember { mutableStateOf(TransactionType.EXPENSE) }
    var colorInput by remember { mutableLongStateOf(categoryColorOptions.first()) }
    var iconInput by remember { mutableStateOf(categoryIconOptions.first()) }
    var incomeRoleInput by remember { mutableStateOf(CategoryIncomeRole.REGULAR_INCOME) }
    var classificationInput by remember { mutableStateOf(CategoryClassification.UNSPECIFIED) }
    var formError by remember { mutableStateOf<String?>(null) }
    var pendingDeleteCategory by remember { mutableStateOf<Category?>(null) }
    var protectedInfoCategory by remember { mutableStateOf<Category?>(null) }

    fun openAddDialog() {
        editingCategory = null
        nameInput = ""
        typeInput = selectedTab
        colorInput = categoryColorOptions.first()
        iconInput = if (selectedTab == TransactionType.INCOME) "payments" else "shopping_cart"
        incomeRoleInput = CategoryIncomeRole.REGULAR_INCOME
        classificationInput = CategoryClassification.UNSPECIFIED
        formError = null
        showDialog = true
    }

    fun openEditDialog(cat: Category) {
        editingCategory = cat
        nameInput = cat.name
        typeInput = cat.type
        colorInput = cat.colorHex
        iconInput = cat.iconKey
        incomeRoleInput = cat.incomeRole
        classificationInput = cat.classification
        formError = null
        showDialog = true
    }

    val filteredCategories = remember(uiState.categories, selectedTab, searchQuery, showArchivedOnly) {
        val q = searchQuery.trim().lowercase()
        uiState.categories.filter { cat ->
            val matchesType = cat.type == selectedTab
            val matchesArchive = if (showArchivedOnly) cat.isArchived else !cat.isArchived
            val matchesQuery = q.isEmpty() || cat.name.lowercase().contains(q)
            matchesType && matchesArchive && matchesQuery
        }
    }
    val archivedCountInTab = remember(uiState.categories, selectedTab) {
        uiState.categories.count { it.type == selectedTab && it.isArchived }
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(if (editingCategory == null) "Tambah Kategori" else "Edit Kategori") },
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
                        label = { Text("Nama Kategori") },
                        placeholder = { Text("Contoh: Investasi Pendidikan / Donasi") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_category_name")
                    )

                    if (editingCategory == null) {
                        Text("Jenis Kategori:", style = MaterialTheme.typography.labelSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TransactionType.entries.forEach { t ->
                                val selected = typeInput == t
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) MaterialTheme.colorScheme.primary else finColors.sunkenSurface)
                                        .clickable { typeInput = t }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = t.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    } else {
                        Text(
                            text = "Jenis: ${editingCategory!!.type.label}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (typeInput == TransactionType.INCOME && editingCategory?.id != "cat_loan_receipt") {
                        Text("Peran Pemasukan:", style = MaterialTheme.typography.labelSmall)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            CategoryIncomeRole.entries.forEach { role ->
                                val selected = incomeRoleInput == role
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) MaterialTheme.colorScheme.primaryContainer else finColors.sunkenSurface)
                                        .border(
                                            1.dp,
                                            if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable { incomeRoleInput = role }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = role.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (selected) {
                                        Icon(Icons.Outlined.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }

                    if (typeInput == TransactionType.EXPENSE) {
                        val isProtected = editingCategory?.isDeletionProtected == true
                        Text("Kelompok Pengeluaran:", style = MaterialTheme.typography.labelSmall)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            CategoryClassification.entries.forEach { cls ->
                                val selected = classificationInput == cls
                                val canPick = !isProtected || cls == CategoryClassification.ESSENTIAL
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) MaterialTheme.colorScheme.primaryContainer else finColors.sunkenSurface)
                                        .border(
                                            1.dp,
                                            if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable(enabled = canPick) { classificationInput = cls }
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                        .testTag("cat_classification_${cls.name.lowercase()}"),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = cls.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                        val desc = when (cls) {
                                            CategoryClassification.ESSENTIAL -> "Wajib/rutin (makan pokok, sewa, tagihan, sekolah)"
                                            CategoryClassification.NON_ESSENTIAL -> "Tambahan/keinginan (jajan, hiburan, belanja nonwajib)"
                                            CategoryClassification.UNSPECIFIED -> "Belum ditandai (tidak mengubah kategori lama secara otomatis)"
                                        }
                                        Text(
                                            text = desc,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (selected) {
                                        Icon(Icons.Outlined.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                        if (isProtected) {
                            Text(
                                text = "Kategori kebutuhan pokok bawaan dilindungi dan tetap ditandai sebagai Kebutuhan Pokok.",
                                style = MaterialTheme.typography.labelSmall,
                                color = finColors.income
                            )
                        }
                    }

                    Text("Warna Kategori:", style = MaterialTheme.typography.labelSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        categoryColorOptions.forEach { hex ->
                            val selected = colorInput == hex
                            Box(
                                modifier = Modifier
                                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    .clip(CircleShape)
                                    .clickable { colorInput = hex },
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color(hex))
                                        .border(
                                            width = if (selected) 3.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.onSurface else Color.White.copy(alpha = 0.5f),
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(Icons.Outlined.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }

                    Text("Ikon:", style = MaterialTheme.typography.labelSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        categoryIconOptions.forEach { key ->
                            val selected = iconInput == key
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) Color(colorInput).copy(alpha = 0.2f) else finColors.sunkenSurface)
                                    .border(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) Color(colorInput) else Color.Transparent,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable { iconInput = key },
                                contentAlignment = Alignment.Center
                            ) {
                                CategoryVectorIcon(iconKey = key, tint = Color(colorInput), size = 20.dp)
                            }
                        }
                    }

                    if (formError != null) {
                        Text(formError!!, style = MaterialTheme.typography.bodySmall, color = finColors.expense)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (nameInput.isBlank()) {
                            formError = "Nama kategori tidak boleh kosong."
                        } else {
                            onSaveCategory(
                                editingCategory?.id,
                                nameInput,
                                typeInput,
                                colorInput,
                                iconInput,
                                incomeRoleInput,
                                classificationInput
                            )
                            showDialog = false
                        }
                    },
                    modifier = Modifier.testTag("btn_save_category")
                ) {
                    Text("Simpan", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) { Text("Batal") }
            }
        )
    }

    pendingDeleteCategory?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteCategory = null },
            title = { Text("Hapus Kategori?") },
            text = {
                Text("Kategori \"${target.name}\" akan dihapus dari daftar. Transaksi lama yang pernah memakai kategori ini TIDAK akan dihapus dan tetap muncul sebagai Belum dikategorikan.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteCategory(target.id)
                        pendingDeleteCategory = null
                    },
                    modifier = Modifier.testTag("confirm_delete_category")
                ) {
                    Text("Hapus", color = finColors.expense, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteCategory = null }) { Text("Batal") }
            }
        )
    }

    protectedInfoCategory?.let { cat ->
        AlertDialog(
            onDismissRequest = { protectedInfoCategory = null },
            title = { Text("Kategori Kebutuhan Pokok Dilindungi") },
            text = {
                Text("\"${cat.name}\" adalah kategori kebutuhan pokok bawaan sehingga tidak dapat dihapus. Anda tetap dapat mengedit nama/ikonnya atau mengarsipkannya bila tidak dipakai sementara.")
            },
            confirmButton = {
                TextButton(onClick = { protectedInfoCategory = null }) { Text("Mengerti") }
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
                        Text("Kelola Kategori", style = MaterialTheme.typography.titleLarge)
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
                        onClick = { openAddDialog() },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("btn_add_category")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = "Tambah kategori")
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
                    .testTag("kategori_screen_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    SoftNeumorphicInset(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 14.dp,
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(Icons.Outlined.Info, contentDescription = null, tint = finColors.info, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Daftar kategori tersimpan lokal di perangkat (Room/SQLite) dan dapat ditambah, diubah, atau diarsipkan tanpa menghapus transaksi lama. Pemasukan \"Penerimaan pinjaman\" dipisahkan dari pendapatan biasa dan dapat ditautkan ke catatan utang.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                item {
                    ScreenLoadingIndicator(
                        isLoading = uiState.isLoading,
                        label = "Memuat daftar kategori..."
                    )
                }

                if (uiState.cloudErrorMessage != null || uiState.cloudStatusMessage != null) {
                    item {
                        CloudFeedbackBanner(
                            errorMessage = uiState.cloudErrorMessage,
                            statusMessage = uiState.cloudStatusMessage,
                            onDismiss = onDismissCloudMessages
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
                            listOf(TransactionType.EXPENSE, TransactionType.INCOME).forEach { tab ->
                                val selected = selectedTab == tab
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                                        .clickable { selectedTab = tab }
                                        .testTag("cat_tab_${tab.name.lowercase()}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelLarge,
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
                        placeholder = "Cari nama kategori...",
                        testTag = "input_search_category"
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            false to "Aktif",
                            true to "Diarsipkan ($archivedCountInTab)"
                        ).forEach { (archivedFlag, label) ->
                            val selected = showArchivedOnly == archivedFlag
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) MaterialTheme.colorScheme.secondaryContainer else finColors.sunkenSurface)
                                    .clickable { showArchivedOnly = archivedFlag }
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                                    .testTag("cat_archive_filter_${archivedFlag}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                if (filteredCategories.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = if (showArchivedOnly) "Tidak Ada Kategori Diarsipkan" else "Tidak Ada Kategori Cocok",
                            description = if (showArchivedOnly) {
                                "Kategori ${selectedTab.label.lowercase()} yang Anda arsipkan akan muncul di sini dan dapat diaktifkan kembali kapan saja."
                            } else {
                                "Tambahkan kategori baru atau ubah kata kunci pencarian."
                            },
                            actionLabel = if (!showArchivedOnly) "Tambah Kategori" else null,
                            onActionClick = if (!showArchivedOnly) { { openAddDialog() } } else null,
                            testTag = "kategori_empty_state"
                        )
                    }
                } else {
                    items(filteredCategories, key = { it.id }) { cat ->
                        val accent = Color(cat.colorHex)
                        SoftNeumorphicCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("category_card_${cat.id}"),
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CategoryIconBadge(iconKey = cat.iconKey, accentColor = accent)
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = cat.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = if (cat.isBuiltIn) "Bawaan" else "Kustom",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(finColors.sunkenSurface)
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                        if (cat.type == TransactionType.EXPENSE) {
                                            val (clsBg, clsFg) = when (cat.classification) {
                                                CategoryClassification.ESSENTIAL -> finColors.incomeContainer to finColors.income
                                                CategoryClassification.NON_ESSENTIAL -> finColors.infoContainer to finColors.info
                                                CategoryClassification.UNSPECIFIED -> finColors.warningContainer to finColors.warning
                                            }
                                            Text(
                                                text = cat.classification.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = clsFg,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(clsBg)
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        if (cat.isDeletionProtected) {
                                            Text(
                                                text = "Dilindungi",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(MaterialTheme.colorScheme.primaryContainer)
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        if (cat.type == TransactionType.INCOME && cat.incomeRole == CategoryIncomeRole.LOAN_RECEIPT) {
                                            Text(
                                                text = "Non-Pendapatan • Pinjaman",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = finColors.warning,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(finColors.warningContainer)
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }

                                IconButton(
                                    onClick = { openEditDialog(cat) },
                                    modifier = Modifier
                                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                        .testTag("btn_edit_cat_${cat.id}")
                                ) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Edit kategori", modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = { onToggleArchive(cat.id) },
                                    modifier = Modifier
                                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                        .testTag("btn_archive_cat_${cat.id}")
                                ) {
                                    Icon(
                                        imageVector = if (cat.isArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                                        contentDescription = if (cat.isArchived) "Aktifkan kategori" else "Arsipkan kategori",
                                        tint = if (cat.isArchived) finColors.income else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                if (cat.isDeletionProtected) {
                                    IconButton(
                                        onClick = { protectedInfoCategory = cat },
                                        modifier = Modifier
                                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                            .testTag("btn_locked_cat_${cat.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Lock,
                                            contentDescription = "Kategori pokok dilindungi",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                } else {
                                    IconButton(
                                        onClick = { pendingDeleteCategory = cat },
                                        modifier = Modifier
                                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                            .testTag("btn_delete_cat_${cat.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "Hapus kategori",
                                            tint = finColors.expense,
                                            modifier = Modifier.size(18.dp)
                                        )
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
