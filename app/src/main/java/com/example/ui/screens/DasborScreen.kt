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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Summarize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.example.calculation.FinanceCalculator
import com.example.calculation.RupiahFormatter
import com.example.data.SampleFinanceData
import com.example.model.EssentialFilter
import com.example.model.RecurringDueProposal
import com.example.model.RuleAnalysisInsight
import com.example.model.SpendingNotificationAlert
import com.example.model.TimeFilter
import com.example.model.Transaction
import com.example.model.TransactionType
import com.example.ui.components.BeginnerOnboardingCard
import com.example.ui.components.BudgetComparisonBarChartCard
import com.example.ui.components.BudgetUsageOverviewCard
import com.example.ui.components.CloudFeedbackBanner
import com.example.ui.components.CompactDemoModeBadgeButton
import com.example.ui.components.CompactSyncBadgeButton
import com.example.ui.components.ConciseActionSummaryCard
import com.example.ui.components.DashboardLoadingSkeleton
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.EssentialBreakdownCard
import com.example.ui.components.FintechTotalBalanceCard
import com.example.ui.components.ProfileAvatarView
import com.example.ui.components.QuickAddTransactionButtons
import com.example.ui.components.RecurringApprovalBannerCard
import com.example.ui.components.SelectableTrendChartCard
import com.example.ui.components.SoftNeumorphicCard
import com.example.ui.components.SoftNeumorphicInset
import com.example.ui.components.SourceTransactionsBottomSheet
import com.example.ui.components.TopPriorityAlertCard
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
    onOpenGuide: () -> Unit = {},
    onDismissOnboarding: () -> Unit = {},
    onSelectWalletFilter: (String?) -> Unit = {},
    onToggleCategoryFilter: (String) -> Unit = {},
    onSelectTypeFilter: (TransactionType?) -> Unit = {},
    onSelectEssentialFilter: (EssentialFilter) -> Unit = {},
    onClearDashboardFilters: () -> Unit = {},
    onReviewEssentialTransactions: (EssentialFilter) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showCustomRangeDialog by remember { mutableStateOf(false) }
    var showWalletFilterDialog by remember { mutableStateOf(false) }
    var showCategoryFilterDialog by remember { mutableStateOf(false) }
    var showChartsExpanded by rememberSaveable { mutableStateOf(false) }
    var selectedInsightForSources by remember { mutableStateOf<RuleAnalysisInsight?>(null) }
    var selectedAlertForSources by remember { mutableStateOf<SpendingNotificationAlert?>(null) }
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

    selectedAlertForSources?.let { alert ->
        SourceTransactionsBottomSheet(
            insightTitle = alert.title,
            periodLabel = alert.periodLabel,
            sourceTransactions = alert.sourceTransactionIds.mapNotNull { txMap[it] },
            categories = uiState.categories,
            accounts = uiState.accounts,
            onDismiss = { selectedAlertForSources = null },
            onOpenTransaction = { tx ->
                selectedAlertForSources = null
                onOpenTransaction(tx)
            }
        )
    }

    if (showWalletFilterDialog) {
        val activeWallets = uiState.wallets.filter { !it.isArchived }
        AlertDialog(
            onDismissRequest = { showWalletFilterDialog = false },
            title = { Text("Filter Dompet") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val allSelected = uiState.dashboardWalletIdFilter == null
                    SoftNeumorphicInset(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelectWalletFilter(null)
                                showWalletFilterDialog = false
                            }
                            .testTag("dasbor_wallet_filter_all"),
                        cornerRadius = 12.dp,
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Text(
                            text = if (allSelected) "✓ Semua Dompet" else "Semua Dompet",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (allSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    activeWallets.forEach { wallet ->
                        val isSel = uiState.dashboardWalletIdFilter == wallet.id
                        SoftNeumorphicInset(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectWalletFilter(wallet.id)
                                    showWalletFilterDialog = false
                                }
                                .testTag("dasbor_wallet_filter_${wallet.id}"),
                            cornerRadius = 12.dp,
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Text(
                                text = if (isSel) "✓ ${wallet.name} (${wallet.walletType.label})" else "${wallet.name} (${wallet.walletType.label})",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showWalletFilterDialog = false }) { Text("Tutup") }
            }
        )
    }

    if (showCategoryFilterDialog) {
        val selectableCats = remember(uiState.categories) {
            uiState.categories.filter { !it.isArchived }.sortedBy { it.name }
        }
        AlertDialog(
            onDismissRequest = { showCategoryFilterDialog = false },
            title = { Text("Filter Kategori (Multi-pilih)") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val uncatChecked = FinanceCalculator.UNCATEGORIZED_CATEGORY_FILTER_ID in uiState.dashboardCategoryIdsFilter
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { onToggleCategoryFilter(FinanceCalculator.UNCATEGORIZED_CATEGORY_FILTER_ID) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = uncatChecked,
                            onCheckedChange = { onToggleCategoryFilter(FinanceCalculator.UNCATEGORIZED_CATEGORY_FILTER_ID) }
                        )
                        Text("Belum dikategorikan", style = MaterialTheme.typography.bodyMedium)
                    }
                    selectableCats.forEach { cat ->
                        val checked = cat.id in uiState.dashboardCategoryIdsFilter
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable { onToggleCategoryFilter(cat.id) },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { onToggleCategoryFilter(cat.id) }
                            )
                            Text(
                                text = "${cat.name} (${cat.type.label})",
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCategoryFilterDialog = false }) {
                    Text("Selesai", fontWeight = FontWeight.Bold)
                }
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
                            onClick = onOpenGuide,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("btn_dasbor_panduan")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                                contentDescription = "Panduan Pengguna",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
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

            item {
                val activeWalletName = uiState.wallets.firstOrNull { it.id == uiState.dashboardWalletIdFilter }?.name
                DashboardExtraFilterBar(
                    activeWalletName = activeWalletName,
                    selectedCategoryCount = uiState.dashboardCategoryIdsFilter.size,
                    selectedType = uiState.dashboardTypeFilter,
                    selectedEssential = uiState.dashboardEssentialFilter,
                    activeFilterCount = uiState.dashboardSummary.activeFilterCount,
                    onOpenWalletPicker = { showWalletFilterDialog = true },
                    onOpenCategoryPicker = { showCategoryFilterDialog = true },
                    onCycleType = {
                        val next = when (uiState.dashboardTypeFilter) {
                            null -> TransactionType.EXPENSE
                            TransactionType.EXPENSE -> TransactionType.INCOME
                            TransactionType.INCOME -> null
                        }
                        onSelectTypeFilter(next)
                    },
                    onCycleEssential = {
                        val next = when (uiState.dashboardEssentialFilter) {
                            EssentialFilter.ALL -> EssentialFilter.ESSENTIAL
                            EssentialFilter.ESSENTIAL -> EssentialFilter.NON_ESSENTIAL
                            EssentialFilter.NON_ESSENTIAL -> EssentialFilter.UNSPECIFIED
                            EssentialFilter.UNSPECIFIED -> EssentialFilter.ALL
                        }
                        onSelectEssentialFilter(next)
                    },
                    onClearFilters = onClearDashboardFilters
                )
            }

            if (!uiState.onboardingDismissed && !uiState.isLoading) {
                item {
                    BeginnerOnboardingCard(
                        onOpenGuide = onOpenGuide,
                        onDismiss = onDismissOnboarding
                    )
                }
            }

            if (uiState.isLoading) {
                item {
                    DashboardLoadingSkeleton()
                }
            } else {
                val summary = uiState.dashboardSummary

                // 1. Ringkasan Periode Terpilih: Saldo, Pemasukan, Pengeluaran, Selisih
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

                // 2. Saldo per Dompet & Tautan ke Rincian Dompet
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
                    // 3. Ringkasan Kebutuhan Pokok vs Nonpokok
                    item {
                        EssentialBreakdownCard(
                            breakdown = summary.essentialBreakdown,
                            periodLabel = summary.periodLabel,
                            activeFilter = uiState.dashboardEssentialFilter,
                            onSelectFilter = onSelectEssentialFilter,
                            onReviewAttention = { onReviewEssentialTransactions(EssentialFilter.UNSPECIFIED) }
                        )
                    }

                    // 4. Anggaran Terpakai & Sisa Anggaran
                    item {
                        BudgetUsageOverviewCard(
                            budgetSummaries = summary.budgetSummaries,
                            totalBudgetLimit = summary.totalBudgetLimit,
                            totalBudgetSpent = summary.totalBudgetSpent,
                            onSeeAllBudgets = onSeeAllBudgets
                        )
                    }

                    // 5. Satu Peringatan / Saran Terpenting
                    uiState.topPriorityAlert?.let { topAlert ->
                        item {
                            TopPriorityAlertCard(
                                alert = topAlert,
                                onInspectSources = if (topAlert.sourceTransactionIds.isNotEmpty()) {
                                    { selectedAlertForSources = topAlert }
                                } else null,
                                onOpenSettings = onOpenProfile
                            )
                        }
                    }

                    // 6. Grafik Tambahan yang Dapat Dibuka/Tutup (Default Tertutup)
                    item {
                        SoftNeumorphicCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dashboard_collapsible_charts_card")
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(
                                            text = "Grafik Tren & Anggaran",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (summary.totalBudgetLimit > 0L) {
                                                "Masuk ${RupiahFormatter.formatCompact(summary.totalIncome)}, Keluar ${RupiahFormatter.formatCompact(summary.totalExpense)}, Anggaran terpakai ${RupiahFormatter.formatCompact(summary.totalBudgetSpent)}"
                                            } else {
                                                "Masuk ${RupiahFormatter.formatCompact(summary.totalIncome)}, Keluar ${RupiahFormatter.formatCompact(summary.totalExpense)} (${summary.periodLabel})"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { showChartsExpanded = !showChartsExpanded },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("btn_toggle_dashboard_charts")
                                    ) {
                                        Text(if (showChartsExpanded) "Tutup Grafik" else "Tampilkan Grafik")
                                        Icon(
                                            imageVector = if (showChartsExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp).padding(start = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (showChartsExpanded) {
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
                        item {
                            BudgetComparisonBarChartCard(
                                budgetSummaries = summary.budgetSummaries,
                                totalBudgetLimit = summary.totalBudgetLimit,
                                totalBudgetSpent = summary.totalBudgetSpent,
                                onSeeAllBudgets = onSeeAllBudgets
                            )
                        }
                    }

                    // 7. Transaksi Terbaru (max 5) & Ringkasan Utang/Tujuan/Belanja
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
                            nearLimitBudgets = emptyList(),
                            onSeeAllBudgets = onSeeAllBudgets
                        )
                    }
                }

                // Shortcut ke Laporan, Kategori & Ekspor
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

@Composable
private fun DashboardExtraFilterBar(
    activeWalletName: String?,
    selectedCategoryCount: Int,
    selectedType: TransactionType?,
    selectedEssential: EssentialFilter,
    activeFilterCount: Int,
    onOpenWalletPicker: () -> Unit,
    onOpenCategoryPicker: () -> Unit,
    onCycleType: () -> Unit,
    onCycleEssential: () -> Unit,
    onClearFilters: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Outlined.FilterList,
            contentDescription = "Filter Dasbor",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )

        DashboardFilterPill(
            label = activeWalletName ?: "Semua Dompet",
            isSelected = activeWalletName != null,
            testTag = "dasbor_filter_wallet_chip",
            onClick = onOpenWalletPicker
        )

        DashboardFilterPill(
            label = if (selectedCategoryCount > 0) "Kategori ($selectedCategoryCount)" else "Semua Kategori",
            isSelected = selectedCategoryCount > 0,
            testTag = "dasbor_filter_category_chip",
            onClick = onOpenCategoryPicker
        )

        DashboardFilterPill(
            label = selectedType?.label ?: "Semua Jenis",
            isSelected = selectedType != null,
            testTag = "dasbor_filter_type_chip",
            onClick = onCycleType
        )

        DashboardFilterPill(
            label = if (selectedEssential == EssentialFilter.ALL) "Pokok & Nonpokok" else selectedEssential.label,
            isSelected = selectedEssential != EssentialFilter.ALL,
            testTag = "dasbor_filter_essential_chip",
            onClick = onCycleEssential
        )

        if (activeFilterCount > 0) {
            DashboardFilterPill(
                label = "Hapus Filter ($activeFilterCount)",
                isSelected = true,
                testTag = "btn_clear_dashboard_filters",
                onClick = onClearFilters
            )
        }
    }
}

@Composable
private fun DashboardFilterPill(
    label: String,
    isSelected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (isSelected) MaterialTheme.colorScheme.secondaryContainer
                else MaterialTheme.colorScheme.surface
            )
            .border(
                width = 1.dp,
                color = if (isSelected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

