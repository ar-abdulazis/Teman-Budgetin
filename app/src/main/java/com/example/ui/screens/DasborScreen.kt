package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Summarize
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.calculation.DateUtils
import com.example.data.SampleFinanceData
import com.example.model.RecurringDueProposal
import com.example.model.RuleAnalysisInsight
import com.example.model.TimeFilter
import com.example.model.Transaction
import com.example.model.TransactionType
import com.example.ui.components.BudgetComparisonBarChartCard
import com.example.ui.components.CloudFeedbackBanner
import com.example.ui.components.CompactDemoModeBadgeButton
import com.example.ui.components.CompactSyncBadgeButton
import com.example.ui.components.ConciseActionSummaryCard
import com.example.ui.components.DashboardLoadingSkeleton
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FintechTotalBalanceCard
import com.example.ui.components.ProfileAvatarView
import com.example.ui.components.QuickAddTransactionButtons
import com.example.ui.components.RecurringApprovalBannerCard
import com.example.ui.components.SelectableTrendChartCard
import com.example.ui.components.SoftNeumorphicCard
import com.example.ui.components.SoftNeumorphicInset
import com.example.ui.components.SourceTransactionsBottomSheet
import com.example.ui.components.WalletCardsCarouselSection
import com.example.viewmodel.MainUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DasborScreen(
    uiState: MainUiState,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onRefresh: () -> Unit,
    onToggleDemoMode: (Boolean) -> Unit,
    onSelectFilter: (TimeFilter) -> Unit,
    onApplyCustomRange: (Long, Long) -> Unit,
    onAddTransactionClick: (TransactionType) -> Unit,
    onApproveRecurring: (RecurringDueProposal) -> Unit,
    onSkipRecurring: (RecurringDueProposal) -> Unit,
    onSeeAllBudgets: () -> Unit,
    onSeeAllGoals: () -> Unit,
    onOpenDebts: () -> Unit,
    onOpenShopping: () -> Unit,
    onOpenAnalysis: () -> Unit,
    onOpenReports: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
    onOpenSyncConflicts: () -> Unit = {},
    onOpenSyncCenter: () -> Unit = {},
    onRetrySync: () -> Unit = {},
    onOpenTransaction: (Transaction) -> Unit,
    onDismissCloudMessages: () -> Unit = {},
    onOpenWallets: (walletId: String?, openUnallocated: Boolean) -> Unit = { _, _ -> },
    onOpenModeAndSync: () -> Unit = onOpenSyncCenter,
    onOpenTransactions: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showCustomRangeDialog by remember { mutableStateOf(false) }
    var selectedInsightForSources by remember { mutableStateOf<RuleAnalysisInsight?>(null) }
    val txMap = remember(uiState.transactions) { uiState.transactions.associateBy { it.id } }
    val categoryMap = remember(uiState.categories) {
        (uiState.categories + SampleFinanceData.systemTransferCategories).associateBy { it.id }
    }
    val totalActiveWalletBalance = remember(uiState.walletBalances) {
        uiState.walletBalances.filter { !it.wallet.isArchived }.sumOf { it.currentBalanceRupiah }
    }
    val activeWalletCount = remember(uiState.wallets) {
        uiState.wallets.count { !it.isArchived }
    }

    selectedInsightForSources?.let { insight ->
        SourceTransactionsBottomSheet(
            insightTitle = insight.title,
            periodLabel = insight.periodLabel,
            sourceTransactions = insight.sourceTransactionIds.mapNotNull { txMap[it] },
            categories = uiState.categories,
            accounts = uiState.accounts,
            onDismiss = { selectedInsightForSources = null },
            onOpenTransaction = { tx ->
                selectedInsightForSources = null
                onOpenTransaction(tx)
            }
        )
    }

    if (showCustomRangeDialog) {
        val pickerState = rememberDateRangePickerState(
            initialSelectedStartDateMillis = DateUtils.epochDayToUtcMillis(uiState.customRange.startEpochDay),
            initialSelectedEndDateMillis = DateUtils.epochDayToUtcMillis(uiState.customRange.endEpochDay)
        )
        DatePickerDialog(
            onDismissRequest = { showCustomRangeDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val startMillis = pickerState.selectedStartDateMillis
                        val endMillis = pickerState.selectedEndDateMillis ?: startMillis
                        if (startMillis != null && endMillis != null) {
                            onApplyCustomRange(
                                DateUtils.millisToEpochDay(startMillis),
                                DateUtils.millisToEpochDay(endMillis)
                            )
                        }
                        showCustomRangeDialog = false
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("confirm_custom_date_range")
                ) {
                    Text("Terapkan", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showCustomRangeDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Batal")
                }
            }
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val pickerHeight = minOf(420.dp, maxHeight * 0.74f).coerceAtLeast(260.dp)
                DateRangePicker(
                    state = pickerState,
                    showModeToggle = true,
                    title = {
                        Text(
                            text = "Pilih Rentang Tanggal Khusus",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp)
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(pickerHeight)
                )
            }
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .testTag("dasbor_screen_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Compact Modern Fintech Header with Single-Letter 'D' & 'S' Status Badges
            item {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .align(Alignment.CenterVertically)
                            .padding(end = 8.dp)
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CompactDemoModeBadgeButton(
                            isDemoMode = uiState.isDemoMode,
                            isOfflineMode = uiState.isOfflineMode,
                            onClick = onOpenModeAndSync
                        )
                        CompactSyncBadgeButton(
                            status = uiState.userProfile.syncStatus,
                            pendingCount = uiState.userProfile.pendingSyncCount,
                            failedCount = uiState.userProfile.failedCount,
                            conflictCount = uiState.userProfile.conflictCount,
                            isOfflineMode = uiState.isOfflineMode,
                            isDeviceOnline = uiState.isDeviceOnline,
                            onClick = {
                                if (uiState.syncConflicts.isNotEmpty()) onOpenSyncConflicts()
                                else onOpenModeAndSync()
                            }
                        )
                        IconButton(
                            onClick = onRefresh,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("btn_refresh_dashboard")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = "Muat ulang tampilan dasbor",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        IconButton(
                            onClick = onToggleTheme,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("btn_toggle_theme")
                        ) {
                            Icon(
                                imageVector = if (isDarkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                contentDescription = stringResource(R.string.cd_theme_toggle),
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        ProfileAvatarView(
                            displayName = uiState.userProfile.displayName,
                            photoUri = uiState.userProfile.photoUri,
                            size = 36.dp,
                            onClick = onOpenProfile,
                            contentDescriptionLabel = "Profil",
                            modifier = Modifier.testTag("btn_dasbor_profil")
                        )
                    }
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
                TimeFilterBar(
                    selectedFilter = uiState.selectedFilter,
                    onSelectFilter = { filter ->
                        if (filter == TimeFilter.CUSTOM) {
                            showCustomRangeDialog = true
                        } else {
                            onSelectFilter(filter)
                        }
                    }
                )
            }

            if (uiState.isLoading) {
                item {
                    DashboardLoadingSkeleton()
                }
            } else {
                val summary = uiState.dashboardSummary

                // 1. Overall Wallet Balance + Period Cash Flow Summary
                item {
                    FintechTotalBalanceCard(
                        totalActiveWalletBalance = totalActiveWalletBalance,
                        activeWalletCount = activeWalletCount,
                        unallocatedSummary = uiState.unallocatedSummary,
                        totalIncome = summary.totalIncome,
                        totalExpense = summary.totalExpense,
                        netCashFlow = summary.netCashFlow,
                        periodLabel = summary.periodLabel,
                        onOpenWallets = { onOpenWallets(null, false) },
                        onReviewUnallocated = { onOpenWallets(null, true) }
                    )
                }

                item {
                    QuickAddTransactionButtons(
                        onAddIncome = { onAddTransactionClick(TransactionType.INCOME) },
                        onAddExpense = { onAddTransactionClick(TransactionType.EXPENSE) }
                    )
                }

                // 2. Swipeable Horizontal Wallet Cards
                item {
                    WalletCardsCarouselSection(
                        walletBalances = uiState.walletBalances,
                        onWalletClick = { walletId -> onOpenWallets(walletId, false) },
                        onManageWallets = { onOpenWallets(null, false) }
                    )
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

                val isCompletelyEmpty = uiState.transactions.isEmpty() &&
                    uiState.budgets.isEmpty() &&
                    uiState.goalSummaries.isEmpty() &&
                    uiState.debtSummaries.isEmpty() &&
                    uiState.shoppingItems.isEmpty()

                if (isCompletelyEmpty) {
                    item {
                        EmptyStateCard(
                            title = if (uiState.isDemoMode) {
                                "Data Demo Kosong"
                            } else {
                                "Belum Ada Catatan Transaksi"
                            },
                            description = if (uiState.isDemoMode) {
                                "Tidak ada transaksi contoh saat ini."
                            } else {
                                "Catatan Anda masih bersih. Tambahkan transaksi pertama atau jelajahi contoh melalui menu Lainnya -> Mode & Sinkronisasi."
                            },
                            actionLabel = "Tambah Transaksi Pertama",
                            onActionClick = { onAddTransactionClick(TransactionType.EXPENSE) },
                            secondaryActionLabel = if (uiState.isDemoMode) null else "Buka Mode Demo",
                            onSecondaryActionClick = if (uiState.isDemoMode) null else {
                                { onToggleDemoMode(true) }
                            },
                            testTag = "dasbor_empty_all"
                        )
                    }
                } else {
                    // 3. Selectable Trend Chart (Pemasukan / Pengeluaran / Saldo)
                    item {
                        SelectableTrendChartCard(
                            trendPoints = summary.trendPoints,
                            totalIncome = summary.totalIncome,
                            totalExpense = summary.totalExpense,
                            currentWalletBalance = totalActiveWalletBalance,
                            unallocatedCount = uiState.unallocatedSummary.count,
                            periodLabel = summary.periodLabel
                        )
                    }

                    // 4. Grouped Budget vs Actual Bar Chart
                    item {
                        BudgetComparisonBarChartCard(
                            budgetSummaries = summary.budgetSummaries,
                            totalBudgetLimit = summary.totalBudgetLimit,
                            totalBudgetSpent = summary.totalBudgetSpent,
                            onSeeAllBudgets = onSeeAllBudgets
                        )
                    }

                    // 5. Concise Action Summary (Debts, Near-Limit Budgets, Goals, Shopping & Recent Transactions)
                    item {
                        ConciseActionSummaryCard(
                            debtSummaries = summary.debtSummaries,
                            totalRemainingDebt = summary.totalRemainingDebt,
                            goalSummaries = summary.goalSummaries,
                            shoppingCount = uiState.shoppingItems.size,
                            pendingConvertShoppingCount = summary.pendingConvertShoppingCount,
                            recentTransactions = summary.filteredTransactions,
                            categoryMap = categoryMap,
                            onOpenDebts = onOpenDebts,
                            onOpenGoals = onSeeAllGoals,
                            onOpenShopping = onOpenShopping,
                            onOpenTransactions = onOpenTransactions,
                            onOpenTransaction = onOpenTransaction,
                            nearLimitBudgets = summary.budgetSummaries.filter { it.usageRatio >= 0.8f },
                            onSeeAllBudgets = onSeeAllBudgets
                        )
                    }
                }

                // 6. Shortcut to Detailed Reports, Category Donut Chart & Exports
                item {
                    SoftNeumorphicCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btn_dasbor_open_laporan"),
                        cornerRadius = 16.dp,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                        onClick = onOpenReports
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
                                Icon(
                                    imageVector = Icons.Outlined.Summarize,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column {
                                    Text(
                                        text = "Laporan, Kategori & Ekspor",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Grafik kategori, CSV, PDF, Excel (.xlsx) & Google Sheets",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                contentDescription = "Buka laporan keuangan",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun TimeFilterBar(
    selectedFilter: TimeFilter,
    onSelectFilter: (TimeFilter) -> Unit
) {
    SoftNeumorphicInset(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 16.dp,
        contentPadding = PaddingValues(6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TimeFilter.entries.forEach { filter ->
                val isSelected = selectedFilter == filter
                Row(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
                        )
                        .border(
                            width = 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { onSelectFilter(filter) }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag("filter_chip_${filter.name.lowercase()}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (filter == TimeFilter.CUSTOM) {
                        Icon(
                            imageVector = Icons.Outlined.DateRange,
                            contentDescription = null,
                            tint = if (isSelected) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = filter.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
