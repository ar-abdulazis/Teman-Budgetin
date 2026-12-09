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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.calculation.DateUtils
import com.example.calculation.RupiahFormatter
import com.example.calculation.TransactionValidator
import com.example.model.DateRange
import com.example.model.GoalSummaryItem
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
import com.example.ui.theme.TabularAmountLarge
import com.example.viewmodel.MainUiState
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TujuanScreen(
    uiState: MainUiState,
    onToggleDemoMode: (Boolean) -> Unit,
    onSaveGoal: (
        existingId: String?,
        title: String,
        categoryLabel: String,
        targetRupiah: Long,
        initialCollectedRupiah: Long,
        targetDateEpochDay: Long?
    ) -> Unit,
    onAddContribution: (goalId: String, amountRupiah: Long, note: String, sourceAccountId: String?) -> Unit,
    onDeleteGoal: (goalId: String) -> Unit,
    onDismissCloudMessages: () -> Unit = {},
    onRetrySync: () -> Unit = {},
    onOpenSyncCenter: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val finColors = LocalFinanceColors.current
    var searchQuery by remember { mutableStateOf("") }
    var dateFilter by remember { mutableStateOf(ListDateFilter.ALL) }
    var customRange by remember {
        mutableStateOf(DateRange(uiState.referenceDay, uiState.referenceDay + 365L))
    }
    var showRangeDialog by remember { mutableStateOf(false) }

    val filteredGoals = remember(
        uiState.goalSummaries,
        searchQuery,
        dateFilter,
        customRange,
        uiState.referenceDay
    ) {
        val q = searchQuery.trim().lowercase()
        uiState.goalSummaries.filter { item ->
            val matchesQuery = q.isEmpty() ||
                item.goal.title.lowercase().contains(q) ||
                item.goal.categoryLabel.lowercase().contains(q)
            val matchesDate = matchesDateFilter(item.goal.targetDateEpochDay, dateFilter, customRange, uiState.referenceDay)
            matchesQuery && matchesDate
        }
    }

    var showGoalDialog by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<GoalSummaryItem?>(null) }
    var titleInput by remember { mutableStateOf("") }
    var categoryInput by remember { mutableStateOf("") }
    var targetInput by remember { mutableStateOf("") }
    var initialCollectedInput by remember { mutableStateOf("") }
    var hasOptionalDate by remember { mutableStateOf(false) }
    var selectedDateEpochDay by remember { mutableLongStateOf(uiState.referenceDay + 180L) }
    var showDatePicker by remember { mutableStateOf(false) }
    var formError by remember { mutableStateOf<String?>(null) }

    var contribTargetGoal by remember { mutableStateOf<GoalSummaryItem?>(null) }
    var contribAmountInput by remember { mutableStateOf("") }
    var contribNoteInput by remember { mutableStateOf("") }
    var contribSourceAccountId by remember(uiState.accounts) {
        mutableStateOf<String?>(uiState.accounts.firstOrNull()?.id)
    }
    var contribError by remember { mutableStateOf<String?>(null) }

    var pendingDeleteGoal by remember { mutableStateOf<GoalSummaryItem?>(null) }

    fun openAddGoal() {
        editingGoal = null
        titleInput = ""
        categoryInput = "Tabungan Keluarga"
        targetInput = ""
        initialCollectedInput = ""
        hasOptionalDate = false
        selectedDateEpochDay = uiState.referenceDay + 180L
        formError = null
        showGoalDialog = true
    }

    fun openEditGoal(item: GoalSummaryItem) {
        editingGoal = item
        titleInput = item.goal.title
        categoryInput = item.goal.categoryLabel
        targetInput = item.goal.targetRupiah.toString()
        initialCollectedInput = ""
        hasOptionalDate = item.goal.targetDateEpochDay != null
        selectedDateEpochDay = item.goal.targetDateEpochDay ?: (uiState.referenceDay + 180L)
        formError = null
        showGoalDialog = true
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

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateUtils.epochDayToUtcMillis(selectedDateEpochDay)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let {
                        selectedDateEpochDay = DateUtils.millisToEpochDay(it)
                    }
                    showDatePicker = false
                }) { Text("Pilih") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Batal") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showGoalDialog) {
        AlertDialog(
            onDismissRequest = { showGoalDialog = false },
            title = { Text(if (editingGoal == null) "Buat Target Dana" else "Edit Target Dana") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .imePadding(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it; formError = null },
                        label = { Text("Nama Target") },
                        placeholder = { Text("Contoh: Dana Darurat") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("input_goal_title")
                    )
                    OutlinedTextField(
                        value = categoryInput,
                        onValueChange = { categoryInput = it },
                        label = { Text("Kategori") },
                        placeholder = { Text("Pendidikan / Ibadah / Darurat") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = targetInput,
                        onValueChange = { targetInput = it.filter { c -> c.isDigit() }.take(12); formError = null },
                        prefix = { Text("Rp ") },
                        label = { Text("Nominal Sasaran") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("input_goal_target")
                    )
                    if (editingGoal == null) {
                        OutlinedTextField(
                            value = initialCollectedInput,
                            onValueChange = { initialCollectedInput = it.filter { c -> c.isDigit() }.take(12) },
                            prefix = { Text("Rp ") },
                            label = { Text("Saldo Terkumpul Awal (Opsional)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("input_goal_initial_collected")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Gunakan tanggal target (opsional)", style = MaterialTheme.typography.bodySmall)
                        Switch(
                            checked = hasOptionalDate,
                            onCheckedChange = { hasOptionalDate = it },
                            modifier = Modifier.testTag("switch_goal_date")
                        )
                    }
                    if (hasOptionalDate) {
                        OutlinedButton(onClick = { showDatePicker = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                            Icon(Icons.Outlined.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Tanggal: ${DateUtils.formatShortDate(selectedDateEpochDay)}", modifier = Modifier.padding(start = 8.dp))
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
                        val amtErr = TransactionValidator.validateAmount(targetInput)
                        if (titleInput.isBlank()) {
                            formError = "Nama target wajib diisi."
                        } else if (amtErr != null) {
                            formError = amtErr
                        } else {
                            onSaveGoal(
                                editingGoal?.goal?.id,
                                titleInput,
                                categoryInput,
                                targetInput.toLong(),
                                initialCollectedInput.toLongOrNull() ?: 0L,
                                if (hasOptionalDate) selectedDateEpochDay else null
                            )
                            showGoalDialog = false
                        }
                    },
                    modifier = Modifier.testTag("btn_save_goal")
                ) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { showGoalDialog = false }) { Text("Batal") }
            }
        )
    }

    if (contribTargetGoal != null) {
        val target = contribTargetGoal!!
        AlertDialog(
            onDismissRequest = { contribTargetGoal = null },
            title = { Text("Tambah Setoran: ${target.goal.title}") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .imePadding(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = contribAmountInput,
                        onValueChange = { contribAmountInput = it.filter { c -> c.isDigit() }.take(12); contribError = null },
                        prefix = { Text("Rp ") },
                        label = { Text("Nominal Setoran") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        isError = contribError != null,
                        supportingText = {
                            if (contribError != null) Text(contribError!!)
                            else {
                                val amt = contribAmountInput.toLongOrNull() ?: 0L
                                if (amt > 0L) Text("Terbaca: ${RupiahFormatter.format(amt)}")
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("input_goal_contrib_amount")
                    )
                    OutlinedTextField(
                        value = contribNoteInput,
                        onValueChange = { contribNoteInput = it },
                        label = { Text("Catatan (Opsional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Sumber Dana Transfer (Opsional):", style = MaterialTheme.typography.labelSmall)
                    Text(
                        text = "Transfer mengurangi saldo akun asal dan menambah saldo target, tanpa mengurangi pemasukan historis.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (contribSourceAccountId == null) MaterialTheme.colorScheme.primary else finColors.sunkenSurface)
                                .clickable { contribSourceAccountId = null }
                                .padding(horizontal = 10.dp, vertical = 10.dp)
                                .testTag("goal_contrib_acc_none"),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = "Catat saldo target saja (tanpa potong saldo akun)",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (contribSourceAccountId == null) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        uiState.accounts.forEach { acc ->
                            val selected = contribSourceAccountId == acc.id
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) MaterialTheme.colorScheme.primary else finColors.sunkenSurface)
                                    .clickable { contribSourceAccountId = acc.id }
                                    .padding(horizontal = 10.dp, vertical = 10.dp)
                                    .testTag("goal_contrib_acc_${acc.id}"),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Text(
                                    text = "Transfer dari ${acc.name}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val err = TransactionValidator.validateAmount(contribAmountInput)
                        if (err != null) {
                            contribError = err
                        } else {
                            onAddContribution(
                                target.goal.id,
                                contribAmountInput.toLong(),
                                contribNoteInput,
                                contribSourceAccountId
                            )
                            contribTargetGoal = null
                        }
                    },
                    modifier = Modifier.testTag("btn_confirm_goal_contrib")
                ) { Text("Simpan Setoran") }
            },
            dismissButton = {
                TextButton(onClick = { contribTargetGoal = null }) { Text("Batal") }
            }
        )
    }

    if (pendingDeleteGoal != null) {
        val target = pendingDeleteGoal!!
        AlertDialog(
            onDismissRequest = { pendingDeleteGoal = null },
            title = { Text("Hapus Target Dana?") },
            text = { Text("Target \"${target.goal.title}\" beserta riwayat setorannya akan dihapus.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteGoal(target.goal.id)
                        pendingDeleteGoal = null
                    },
                    modifier = Modifier.testTag("confirm_delete_goal")
                ) { Text("Hapus", color = finColors.expense, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteGoal = null }) { Text("Batal") }
            }
        )
    }

    val totalTarget = filteredGoals.sumOf { it.goal.targetRupiah }
    val totalCollected = filteredGoals.sumOf { it.collectedRupiah }
    val overallRatio = if (totalTarget > 0L) (totalCollected.toFloat() / totalTarget.toFloat()).coerceIn(0f, 1f) else 0f

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .testTag("tujuan_screen_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                        FlowRow(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Tujuan Dana",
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
                            SyncStatusPill(
                                status = uiState.userProfile.syncStatus,
                                pendingCount = uiState.userProfile.pendingSyncCount,
                                failedCount = uiState.userProfile.failedCount,
                                conflictCount = uiState.userProfile.conflictCount,
                                onClick = onOpenSyncCenter,
                                modifier = Modifier.align(Alignment.CenterVertically)
                            )
                        }
                        Text(
                            text = "Nominal sasaran, transfer saldo terkumpul, dan tanggal opsional",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Button(
                        onClick = { openAddGoal() },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.height(48.dp).testTag("btn_add_goal")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("Tambah", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(start = 4.dp))
                    }
                }
            }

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
                        label = "Memuat target dana..."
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
                    placeholder = "Cari nama atau kategori target dana...",
                    testTag = "input_search_goal"
                )
            }

            item {
                DateFilterChipsRow(
                    selectedFilter = dateFilter,
                    customRange = customRange,
                    availableFilters = listOf(ListDateFilter.ALL, ListDateFilter.MONTH, ListDateFilter.YEAR, ListDateFilter.CUSTOM),
                    onSelectFilter = { dateFilter = it },
                    onOpenCustomRange = { showRangeDialog = true },
                    testTagPrefix = "goal_date_filter"
                )
            }

            if (filteredGoals.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = if (uiState.goalSummaries.isEmpty()) "Belum Ada Target Dana" else "Tidak Ada Target Dana Cocok",
                        description = if (uiState.goalSummaries.isEmpty()) {
                            "Catat target dana keluarga Anda (dana darurat, pendidikan, atau ibadah) atau lihat contoh di Mode Demo."
                        } else {
                            "Tidak ada target dana yang sesuai dengan kata kunci atau filter tanggal target."
                        },
                        actionLabel = "Buat Target Dana",
                        onActionClick = { openAddGoal() },
                        secondaryActionLabel = if (uiState.isDemoMode || uiState.goalSummaries.isNotEmpty()) null else "Aktifkan Mode Demo",
                        onSecondaryActionClick = if (uiState.isDemoMode || uiState.goalSummaries.isNotEmpty()) null else {
                            { onToggleDemoMode(true) }
                        },
                        testTag = "tujuan_empty_state"
                    )
                }
            } else {
                item {
                    SoftNeumorphicCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Total Saldo Terkumpul (${filteredGoals.size} target)", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(RupiahFormatter.format(totalCollected), style = TabularAmountLarge, color = finColors.income)
                            LinearProgressIndicator(
                                progress = { overallRatio },
                                modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(50)),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = finColors.sunkenSurface,
                                strokeCap = StrokeCap.Round
                            )
                            Text(
                                text = "${String.format(Locale.US, "%.1f%%", overallRatio * 100f)} dari total sasaran ${RupiahFormatter.format(totalTarget)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                items(filteredGoals, key = { it.goal.id }) { item ->
                    SoftNeumorphicCard(modifier = Modifier.fillMaxWidth().testTag("goal_card_${item.goal.id}")) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                                    Box(
                                        modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Outlined.Flag, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    }
                                    Column {
                                        Text(item.goal.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                        Text("${item.goal.categoryLabel} • ${item.contributionCount} setoran", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(String.format(Locale.US, "%.0f%%", item.progressRatio * 100f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    IconButton(onClick = { openEditGoal(item) }, modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)) {
                                        Icon(Icons.Outlined.Edit, contentDescription = "Edit target", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { pendingDeleteGoal = item }, modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Hapus target", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }

                            LinearProgressIndicator(
                                progress = { item.progressRatio },
                                modifier = Modifier.fillMaxWidth().height(9.dp).clip(RoundedCornerShape(50)),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = finColors.sunkenSurface,
                                strokeCap = StrokeCap.Round
                            )

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column {
                                    Text("Saldo Terkumpul", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(RupiahFormatter.format(item.collectedRupiah), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = finColors.income)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Sasaran (Sisa ${RupiahFormatter.formatCompact(item.remainingRupiah)})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(RupiahFormatter.format(item.goal.targetRupiah), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                }
                            }

                            SoftNeumorphicInset(modifier = Modifier.fillMaxWidth(), cornerRadius = 12.dp, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Outlined.Schedule, contentDescription = null, tint = finColors.info, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = if (item.monthlyEstimateRupiah != null) "Estimasi: ${RupiahFormatter.format(item.monthlyEstimateRupiah)}/bln" else "Tanpa batas tanggal target",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    if (item.goal.targetDateEpochDay != null) {
                                        Text("Target ${DateUtils.formatShortDate(item.goal.targetDateEpochDay)}", style = MaterialTheme.typography.labelSmall, color = finColors.info, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    contribTargetGoal = item
                                    contribAmountInput = ""
                                    contribNoteInput = ""
                                    contribError = null
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("btn_add_contrib_${item.goal.id}")
                            ) {
                                Icon(Icons.Outlined.Savings, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text("Tambah Setoran", modifier = Modifier.padding(start = 6.dp))
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}
