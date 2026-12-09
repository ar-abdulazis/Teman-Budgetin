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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.WarningAmber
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.calculation.DateUtils
import com.example.model.AnalysisLabel
import com.example.model.RuleAnalysisInsight
import com.example.model.TimeFilter
import com.example.model.Transaction
import com.example.ui.components.AnalysisLabelBadge
import com.example.ui.components.CloudFeedbackBanner
import com.example.ui.components.DataModeBanner
import com.example.ui.components.DataSourceModePill
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.RuleAnalysisInsightCard
import com.example.ui.components.ScreenLoadingIndicator
import com.example.ui.components.SoftNeumorphicCard
import com.example.ui.components.SoftNeumorphicInset
import com.example.ui.components.SourceTransactionsBottomSheet
import com.example.ui.theme.LocalFinanceColors
import com.example.viewmodel.MainUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AnalisisScreen(
    uiState: MainUiState,
    onBack: () -> Unit,
    onToggleDemoMode: (Boolean) -> Unit,
    onSelectFilter: (TimeFilter) -> Unit,
    onApplyCustomRange: (Long, Long) -> Unit,
    onOpenTransaction: (Transaction) -> Unit,
    onDismissCloudMessages: () -> Unit = {},
    onRetrySync: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val finColors = LocalFinanceColors.current
    val report = uiState.ruleAnalysisReport
    var selectedInsightForSources by remember { mutableStateOf<RuleAnalysisInsight?>(null) }
    var showCustomRangeDialog by remember { mutableStateOf(false) }

    val txMap = remember(uiState.transactions) { uiState.transactions.associateBy { it.id } }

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
                        val s = pickerState.selectedStartDateMillis
                        val e = pickerState.selectedEndDateMillis ?: s
                        if (s != null && e != null) {
                            onApplyCustomRange(DateUtils.millisToEpochDay(s), DateUtils.millisToEpochDay(e))
                        }
                        showCustomRangeDialog = false
                    }
                ) {
                    Text("Terapkan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomRangeDialog = false }) { Text("Batal") }
            }
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val pickerHeight = minOf(380.dp, maxHeight * 0.72f).coerceAtLeast(260.dp)
                DateRangePicker(
                    state = pickerState,
                    title = {
                        Text(
                            text = "Pilih Rentang Tanggal Analisis",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(start = 24.dp, top = 16.dp)
                        )
                    },
                    modifier = Modifier.height(pickerHeight)
                )
            }
        }
    }

    selectedInsightForSources?.let { insight ->
        val sourceTxs = insight.sourceTransactionIds.mapNotNull { txMap[it] }
        SourceTransactionsBottomSheet(
            insightTitle = insight.title,
            periodLabel = insight.periodLabel,
            sourceTransactions = sourceTxs,
            categories = uiState.categories,
            accounts = uiState.accounts,
            onDismiss = { selectedInsightForSources = null },
            onOpenTransaction = { tx ->
                selectedInsightForSources = null
                onOpenTransaction(tx)
            }
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .testTag("analisis_screen_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("btn_back_analisis")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Kembali"
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        FlowRow(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Analisis Aturan",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            DataSourceModePill(
                                isDemoMode = uiState.isDemoMode,
                                isOfflineMode = uiState.isOfflineMode,
                                isDeviceOnline = uiState.isDeviceOnline
                            )
                        }
                        Text(
                            text = "Dihitung langsung dari catatan transaksi yang tersimpan",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                DataModeBanner(
                    isDemoMode = uiState.isDemoMode,
                    onToggleDemoMode = onToggleDemoMode,
                    isOfflineMode = uiState.isOfflineMode,
                    isDeviceOnline = uiState.isDeviceOnline
                )
            }

            if (uiState.isLoading) {
                item {
                    ScreenLoadingIndicator(
                        isLoading = true,
                        label = "Menghitung analisis aturan..."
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

            // Pemilih Rentang Waktu
            item {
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
                            val isSelected = uiState.selectedFilter == filter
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
                                    .clickable {
                                        if (filter == TimeFilter.CUSTOM) {
                                            showCustomRangeDialog = true
                                        } else {
                                            onSelectFilter(filter)
                                        }
                                    }
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                                    .testTag("analisis_filter_${filter.name.lowercase()}"),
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

            // Keterangan Label & Batasan Analisis
            item {
                SoftNeumorphicCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                tint = finColors.info,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Arti Label & Batas Analisis",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AnalysisLabelBadge(label = AnalysisLabel.RECORDED)
                            AnalysisLabelBadge(label = AnalysisLabel.ESTIMATE)
                            AnalysisLabelBadge(label = AnalysisLabel.SUGGESTION)
                        }

                        Text(
                            text = "• Tercatat: fakta angka dari transaksi yang tersimpan.\n" +
                                "• Estimasi: hitungan perkiraan bersyarat dari pola berjalan, bukan kepastian.\n" +
                                "• Saran: bahan evaluasi netral; prioritas keluarga dan keputusan keuangan tetap di tangan Anda.\n" +
                                "• Aplikasi tidak menjamin kondisi pasti stabil, kenaikan penghasilan, nominal penghematan, atau memberi rekomendasi investasi.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        SoftNeumorphicInset(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 12.dp,
                            contentPadding = PaddingValues(10.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Periode aktif: ${report.periodLabel}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Periode pembanding: ${report.comparisonPeriodLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = if (report.isPeriodComparable) {
                                        "Status periode: Sebanding untuk perbandingan dasar."
                                    } else {
                                        "Status periode: Belum sepenuhnya sebanding."
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (report.isPeriodComparable) finColors.income else finColors.warning
                                )
                            }
                        }

                        if (!report.periodLimitationSummary.isNullOrBlank()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(finColors.warningContainer.copy(alpha = 0.7f))
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.WarningAmber,
                                    contentDescription = null,
                                    tint = finColors.warning,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = report.periodLimitationSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            if (report.insights.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "Belum Ada Analisis untuk Periode Ini",
                        description = "Tambahkan transaksi pada periode ${report.periodLabel} atau ubah filter waktu untuk melihat ringkasan analisis aturan.",
                        testTag = "analisis_empty_state"
                    )
                }
            } else {
                items(report.insights, key = { it.id }) { insight ->
                    RuleAnalysisInsightCard(
                        insight = insight,
                        onOpenSourceTransactions = { selectedInsightForSources = it }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}
