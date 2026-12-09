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
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.calculation.DateUtils
import com.example.calculation.RupiahFormatter
import com.example.calculation.TransactionValidator
import com.example.model.BudgetSummaryItem
import com.example.model.TransactionType
import com.example.ui.components.CategoryIconBadge
import com.example.ui.components.CloudFeedbackBanner
import com.example.ui.components.DataModeBanner
import com.example.ui.components.DataSourceModePill
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ScreenLoadingIndicator
import com.example.ui.components.SoftNeumorphicCard
import com.example.ui.components.SoftNeumorphicInset
import com.example.ui.components.SyncStatusPill
import com.example.ui.theme.LocalFinanceColors
import com.example.viewmodel.MainUiState
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnggaranScreen(
    uiState: MainUiState,
    onToggleDemoMode: (Boolean) -> Unit,
    onUpsertBudget: (categoryId: String, limitRupiah: Long) -> Unit,
    onDeleteBudget: (budgetId: String) -> Unit,
    onDismissCloudMessages: () -> Unit = {},
    onRetrySync: () -> Unit = {},
    onOpenSyncCenter: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val finColors = LocalFinanceColors.current
    val summary = uiState.dashboardSummary
    val budgets = summary.budgetSummaries
    val categoryMap = remember(uiState.categories) { uiState.categories.associateBy { it.id } }
    val expenseCategories = remember(uiState.categories) {
        uiState.categories.filter {
            it.type == TransactionType.EXPENSE &&
                !it.isArchived &&
                it.id != "cat_debt_payment" &&
                it.id != "cat_goal_transfer"
        }
    }

    var showBudgetDialog by remember { mutableStateOf(false) }
    var dialogCatId by remember { mutableStateOf(expenseCategories.firstOrNull()?.id ?: "") }
    var dialogLimitText by remember { mutableStateOf("") }
    var dialogLimitError by remember { mutableStateOf<String?>(null) }
    var pendingDeleteBudget by remember { mutableStateOf<BudgetSummaryItem?>(null) }

    if (showBudgetDialog) {
        AlertDialog(
            onDismissRequest = { showBudgetDialog = false },
            title = { Text("Atur Anggaran Kategori") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .imePadding(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Pilih kategori pengeluaran dan rencana batas bulanan (Rupiah):",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        expenseCategories.forEach { cat ->
                            val selected = dialogCatId == cat.id
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primary
                                        else finColors.sunkenSurface
                                    )
                                    .clickable { dialogCatId = cat.id }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = cat.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = dialogLimitText,
                        onValueChange = { input ->
                            dialogLimitText = input.filter { it.isDigit() }.take(12)
                            dialogLimitError = null
                        },
                        prefix = { Text("Rp ") },
                        label = { Text("Rencana Anggaran Bulanan") },
                        placeholder = { Text("Contoh: 1500000") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        isError = dialogLimitError != null,
                        supportingText = {
                            if (dialogLimitError != null) {
                                Text(dialogLimitError!!)
                            } else {
                                val amt = dialogLimitText.toLongOrNull() ?: 0L
                                if (amt > 0L) Text("Terbaca: ${RupiahFormatter.format(amt)}")
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_budget_limit")
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val err = TransactionValidator.validateAmount(dialogLimitText)
                        if (err != null) {
                            dialogLimitError = err
                        } else if (dialogCatId.isNotEmpty()) {
                            onUpsertBudget(dialogCatId, dialogLimitText.toLong())
                            showBudgetDialog = false
                        }
                    },
                    modifier = Modifier.testTag("btn_save_budget")
                ) {
                    Text("Simpan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBudgetDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }

    if (pendingDeleteBudget != null) {
        val target = pendingDeleteBudget!!
        AlertDialog(
            onDismissRequest = { pendingDeleteBudget = null },
            title = { Text("Hapus Anggaran?") },
            text = {
                Text("Batas anggaran untuk kategori ${target.categoryName} (${RupiahFormatter.format(target.budget.limitRupiah)}) akan dihapus.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteBudget(target.budget.id)
                        pendingDeleteBudget = null
                    },
                    modifier = Modifier.testTag("confirm_delete_budget")
                ) {
                    Text("Hapus", color = finColors.expense, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteBudget = null }) {
                    Text("Batal")
                }
            }
        )
    }

    val overallRatio = if (summary.totalBudgetLimit > 0L) {
        (summary.totalBudgetSpent.toFloat() / summary.totalBudgetLimit.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .testTag("anggaran_screen_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        FlowRow(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Anggaran",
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
                            text = "Perbandingan rencana vs aktual • ${DateUtils.formatMonthYear(uiState.referenceDay)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Button(
                        onClick = {
                            dialogLimitText = ""
                            dialogLimitError = null
                            showBudgetDialog = true
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("btn_add_budget")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Atur",
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(start = 4.dp)
                        )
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
                        label = "Memuat rencana anggaran..."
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

            if (budgets.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "Belum Ada Anggaran Kategori",
                        description = if (uiState.isDemoMode) {
                            "Tambahkan anggaran baru untuk membandingkan rencana dengan pengeluaran aktual."
                        } else {
                            "Belum ada rencana anggaran kategori tersimpan. Atur anggaran lokal atau lihat contoh di Mode Demo."
                        },
                        actionLabel = "Atur Anggaran Kategori",
                        onActionClick = {
                            dialogLimitText = ""
                            dialogLimitError = null
                            showBudgetDialog = true
                        },
                        secondaryActionLabel = if (uiState.isDemoMode) null else "Aktifkan Mode Demo",
                        onSecondaryActionClick = if (uiState.isDemoMode) null else {
                            { onToggleDemoMode(true) }
                        },
                        testTag = "anggaran_empty_state"
                    )
                }
            } else {
                // Overall summary card: Rencana vs Aktual
                item {
                    val remainingAll = summary.totalBudgetLimit - summary.totalBudgetSpent
                    SoftNeumorphicCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "Rencana vs Aktual Bulan Ini",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SoftNeumorphicInset(
                                    modifier = Modifier.weight(1f),
                                    cornerRadius = 12.dp,
                                    contentPadding = PaddingValues(10.dp)
                                ) {
                                    Column {
                                        Text(
                                            text = "Total Rencana",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = RupiahFormatter.format(summary.totalBudgetLimit),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                SoftNeumorphicInset(
                                    modifier = Modifier.weight(1f),
                                    cornerRadius = 12.dp,
                                    contentPadding = PaddingValues(10.dp)
                                ) {
                                    Column {
                                        Text(
                                            text = "Total Aktual",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = RupiahFormatter.format(summary.totalBudgetSpent),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (remainingAll < 0L) finColors.expense else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }

                            LinearProgressIndicator(
                                progress = { overallRatio },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = if (remainingAll < 0L) finColors.expense else MaterialTheme.colorScheme.primary,
                                trackColor = finColors.sunkenSurface,
                                strokeCap = StrokeCap.Round
                            )
                            Text(
                                text = if (remainingAll >= 0L) {
                                    "Selisih aman (Sisa rencana): ${RupiahFormatter.format(remainingAll)}"
                                } else {
                                    "Selisih melebihi rencana: -${RupiahFormatter.format(-remainingAll)}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = if (remainingAll >= 0L) finColors.income else finColors.expense
                            )
                        }
                    }
                }

                // Visual Plan vs Actual Comparison Card
                item {
                    val maxPlanOrActual = budgets.maxOf { maxOf(it.budget.limitRupiah, it.spentRupiah) }.coerceAtLeast(1L)
                    SoftNeumorphicCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("budget_plan_vs_actual_card")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Grafik Perbandingan Rencana vs Aktual",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Periode: ${DateUtils.formatMonthYear(uiState.referenceDay)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Flag,
                                        contentDescription = null,
                                        tint = finColors.info,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text("Rencana (Batas)", style = MaterialTheme.typography.labelSmall)
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.ReceiptLong,
                                        contentDescription = null,
                                        tint = finColors.expense,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text("Aktual (Terpakai)", style = MaterialTheme.typography.labelSmall)
                                }
                            }

                            budgets.forEach { item ->
                                val planFraction = (item.budget.limitRupiah.toFloat() / maxPlanOrActual.toFloat()).coerceIn(0f, 1f)
                                val actualFraction = (item.spentRupiah.toFloat() / maxPlanOrActual.toFloat()).coerceIn(0f, 1f)
                                SoftNeumorphicInset(
                                    modifier = Modifier.fillMaxWidth(),
                                    cornerRadius = 12.dp,
                                    contentPadding = PaddingValues(10.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = item.categoryName,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = if (item.remainingRupiah >= 0L) {
                                                    "Sisa ${RupiahFormatter.formatCompact(item.remainingRupiah)}"
                                                } else {
                                                    "Lewat ${RupiahFormatter.formatCompact(-item.remainingRupiah)}"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (item.remainingRupiah >= 0L) finColors.income else finColors.expense,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        // Rencana bar
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = "Rencana",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.widthIn(min = 52.dp)
                                            )
                                            LinearProgressIndicator(
                                                progress = { planFraction },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(7.dp)
                                                    .clip(RoundedCornerShape(50)),
                                                color = finColors.info,
                                                trackColor = MaterialTheme.colorScheme.surface,
                                                strokeCap = StrokeCap.Round
                                            )
                                            Text(
                                                text = RupiahFormatter.formatCompact(item.budget.limitRupiah),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        // Aktual bar
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = "Aktual",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.widthIn(min = 52.dp)
                                            )
                                            LinearProgressIndicator(
                                                progress = { actualFraction },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(7.dp)
                                                    .clip(RoundedCornerShape(50)),
                                                color = if (item.usageRatio > 1f) finColors.expense else finColors.income,
                                                trackColor = MaterialTheme.colorScheme.surface,
                                                strokeCap = StrokeCap.Round
                                            )
                                            Text(
                                                text = RupiahFormatter.formatCompact(item.spentRupiah),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Detailed cards per category
                items(budgets, key = { it.budget.id }) { item ->
                    val cat = categoryMap[item.budget.categoryId]
                    val (statusLabel, statusColor, statusBg, statusIcon) = when {
                        item.usageRatio >= 1f -> Quad(
                            "Melebihi Batas",
                            finColors.expense,
                            finColors.expenseContainer,
                            Icons.Outlined.ErrorOutline
                        )
                        item.usageRatio >= 0.8f -> Quad(
                            "Hampir Habis",
                            finColors.warning,
                            finColors.warningContainer,
                            Icons.Outlined.WarningAmber
                        )
                        else -> Quad(
                            "Dalam Batas Aman",
                            finColors.income,
                            finColors.incomeContainer,
                            Icons.Outlined.CheckCircle
                        )
                    }

                    SoftNeumorphicCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("budget_card_${item.budget.id}"),
                        onClick = {
                            dialogCatId = item.budget.categoryId
                            dialogLimitText = item.budget.limitRupiah.toString()
                            dialogLimitError = null
                            showBudgetDialog = true
                        }
                    ) {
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
                                    CategoryIconBadge(
                                        iconKey = cat?.iconKey ?: "shopping_cart",
                                        accentColor = Color(item.colorHex)
                                    )
                                    Column {
                                        Text(
                                            text = item.categoryName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Rencana: ${RupiahFormatter.format(item.budget.limitRupiah)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(statusBg)
                                            .padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = statusIcon,
                                            contentDescription = statusLabel,
                                            tint = statusColor,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = statusLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = statusColor,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    IconButton(
                                        onClick = { pendingDeleteBudget = item },
                                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "Hapus anggaran",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            LinearProgressIndicator(
                                progress = { item.usageRatio.coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(9.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = Color(item.colorHex),
                                trackColor = finColors.sunkenSurface,
                                strokeCap = StrokeCap.Round
                            )

                            SoftNeumorphicInset(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 12.dp,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Aktual ${RupiahFormatter.format(item.spentRupiah)} (${String.format(Locale.US, "%.0f%%", item.usageRatio * 100f)})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (item.remainingRupiah >= 0L) {
                                            "Sisa ${RupiahFormatter.format(item.remainingRupiah)}"
                                        } else {
                                            "Selisih -${RupiahFormatter.format(-item.remainingRupiah)}"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = statusColor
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

private data class Quad<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)
