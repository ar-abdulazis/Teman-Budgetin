package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.calculation.DateUtils
import com.example.calculation.RupiahFormatter
import com.example.export.ExcelExporter
import com.example.export.FileShareHelper
import com.example.export.GoogleSheetsExporter
import com.example.export.ReportExporter
import com.example.export.SheetsAuthorizationStep
import com.example.model.TimeFilter
import com.example.model.TransactionType
import com.example.ui.components.CloudFeedbackBanner
import com.example.ui.components.DataModeBanner
import com.example.ui.components.DataSourceModePill
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ExpenseDonutChartCard
import com.example.ui.components.ScreenLoadingIndicator
import com.example.ui.components.SoftNeumorphicCard
import com.example.ui.components.SoftNeumorphicInset
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.TabularAmountMedium
import com.example.viewmodel.MainUiState
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LaporanScreen(
    uiState: MainUiState,
    onBack: () -> Unit,
    onToggleDemoMode: (Boolean) -> Unit,
    onSelectFilter: (TimeFilter) -> Unit,
    onApplyCustomRange: (Long, Long) -> Unit,
    onGoogleSheetsAuthorized: (String) -> Unit,
    onDisconnectGoogleSheets: () -> Unit,
    onExportToGoogleSheets: () -> Unit,
    onSetGoogleSheetsBusy: (Boolean) -> Unit,
    onReportFeedback: (String?, Boolean) -> Unit,
    onDismissMessages: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val finColors = LocalFinanceColors.current
    val report = uiState.financialReport

    var showCustomRangeDialog by remember { mutableStateOf(false) }
    var showSheetsConsentDialog by remember { mutableStateOf(false) }

    // SAF Document Launchers (Zero Storage Permissions Required)
    val saveCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            FileShareHelper.writeToDocumentUri(context, uri) { os ->
                os.write(ReportExporter.generateCsvBytes(report))
                os.flush()
            }.onSuccess {
                onReportFeedback("Laporan CSV berhasil disimpan.", false)
            }.onFailure { err ->
                onReportFeedback(err.localizedMessage ?: "Gagal menyimpan berkas CSV.", true)
            }
        }
    }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            FileShareHelper.writeToDocumentUri(context, uri) { os ->
                ReportExporter.writePdfToStream(report, os)
            }.onSuccess {
                onReportFeedback("Laporan PDF berhasil disimpan.", false)
            }.onFailure { err ->
                onReportFeedback(err.localizedMessage ?: "Gagal menyimpan berkas PDF.", true)
            }
        }
    }

    val saveExcelLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    ) { uri ->
        if (uri != null) {
            FileShareHelper.writeToDocumentUri(context, uri) { os ->
                ExcelExporter.writeXlsxToStream(report, os)
            }.onSuccess {
                onReportFeedback("Laporan Excel (.xlsx) berhasil disimpan.", false)
            }.onFailure { err ->
                onReportFeedback(err.localizedMessage ?: "Gagal menyimpan berkas Excel (.xlsx).", true)
            }
        }
    }

    // Explicit Google Sheets OAuth consent resolution launcher
    val sheetsConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        onSetGoogleSheetsBusy(false)
        GoogleSheetsExporter.extractTokenFromConsentResult(context, result.resultCode, result.data)
            .onSuccess { token ->
                onGoogleSheetsAuthorized(token)
            }
            .onFailure { err ->
                onReportFeedback(err.localizedMessage ?: "Izin Google Sheets belum disetujui.", true)
            }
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
                    modifier = Modifier.testTag("confirm_report_custom_range")
                ) { Text("Terapkan") }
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
                            text = "Pilih Rentang Tanggal Laporan",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(start = 24.dp, top = 16.dp)
                        )
                    },
                    modifier = Modifier.height(pickerHeight)
                )
            }
        }
    }

    if (showSheetsConsentDialog) {
        AlertDialog(
            onDismissRequest = { showSheetsConsentDialog = false },
            title = { Text("Hubungkan ke Google Sheets?") },
            text = {
                Text(
                    "Integrasi Google Sheets memerlukan izin eksplisit Anda untuk membuat dan mengisi spreadsheet laporan keuangan di Google Drive/Sheets akun Google Anda. Anda dapat memutuskan koneksi ini kapan saja."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSheetsConsentDialog = false
                        val activity = context.findReportActivity()
                        if (activity == null) {
                            onReportFeedback("Tidak dapat membuka dialog izin pada konteks ini.", true)
                            return@TextButton
                        }
                        onSetGoogleSheetsBusy(true)
                        scope.launch {
                            when (val step = GoogleSheetsExporter.requestAuthorization(activity)) {
                                is SheetsAuthorizationStep.Authorized -> {
                                    onGoogleSheetsAuthorized(step.accessToken)
                                }
                                is SheetsAuthorizationStep.NeedsUserConsent -> {
                                    sheetsConsentLauncher.launch(
                                        IntentSenderRequest.Builder(step.intentSender).build()
                                    )
                                }
                                is SheetsAuthorizationStep.Failed -> {
                                    onSetGoogleSheetsBusy(false)
                                    onReportFeedback(step.message, true)
                                }
                            }
                        }
                    },
                    modifier = Modifier.testTag("confirm_connect_sheets")
                ) {
                    Text("Setujui & Hubungkan", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSheetsConsentDialog = false }) { Text("Batal") }
            }
        )
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .testTag("laporan_screen_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("btn_back_laporan")
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Kembali")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        FlowRow(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Laporan & Ekspor",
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
                            text = "Laporan mingguan, bulanan, tahunan, dan rentang khusus",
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

            item {
                ScreenLoadingIndicator(
                    isLoading = uiState.isLoading,
                    label = "Menyiapkan laporan keuangan..."
                )
            }

            if (uiState.reportErrorMessage != null || uiState.reportMessage != null) {
                item {
                    CloudFeedbackBanner(
                        errorMessage = uiState.reportErrorMessage,
                        statusMessage = uiState.reportMessage,
                        onDismiss = onDismissMessages,
                        modifier = Modifier.testTag("report_feedback_banner")
                    )
                }
            }

            // Period Selector (Mingguan, Bulanan, Tahunan, Rentang Khusus)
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
                            val selected = uiState.selectedFilter == filter
                            Row(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent)
                                    .clickable {
                                        if (filter == TimeFilter.CUSTOM) {
                                            showCustomRangeDialog = true
                                        } else {
                                            onSelectFilter(filter)
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .testTag("report_filter_${filter.name.lowercase()}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (filter == TimeFilter.CUSTOM) {
                                    Icon(
                                        imageVector = Icons.Outlined.DateRange,
                                        contentDescription = null,
                                        tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                Text(
                                    text = filter.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Report Summary Card
            item {
                SoftNeumorphicCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("report_summary_card")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Ringkasan ${report.filter.label}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${report.periodLabel} • ${report.transactionCount} transaksi • ${report.sourceLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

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
                                    Text("Pemasukan", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        text = RupiahFormatter.format(report.totalIncome),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = finColors.income
                                    )
                                }
                            }
                            SoftNeumorphicInset(
                                modifier = Modifier.weight(1f),
                                cornerRadius = 12.dp,
                                contentPadding = PaddingValues(10.dp)
                            ) {
                                Column {
                                    Text("Pengeluaran", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        text = RupiahFormatter.format(report.totalExpense),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = finColors.expense
                                    )
                                }
                            }
                        }

                        SoftNeumorphicInset(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 12.dp,
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Arus Kas Bersih Periode Ini", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = RupiahFormatter.format(report.netCashFlow, includeSign = true),
                                    style = TabularAmountMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (report.netCashFlow >= 0L) finColors.income else finColors.expense
                                )
                            }
                        }

                        if (report.expenseBreakdowns.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Rincian Pengeluaran Terbesar",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                report.expenseBreakdowns.take(4).forEach { slice ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${slice.categoryName} (${String.format(Locale.US, "%.1f%%", slice.percentage)})",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = RupiahFormatter.format(slice.amountRupiah),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Category Expense Breakdown Donut Chart (moved here for cleaner Dashboard)
            item {
                ExpenseDonutChartCard(
                    slices = report.expenseBreakdowns,
                    totalExpense = report.totalExpense,
                    periodLabel = report.periodLabel,
                    isDemoMode = uiState.isDemoMode,
                    isOfflineMode = uiState.isOfflineMode,
                    isDeviceOnline = uiState.isDeviceOnline
                )
            }

            // SECTION 1: Baseline CSV & PDF Export (Always available for ALL users regardless of email/phone auth)
            item {
                SoftNeumorphicCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("card_export_baseline_csv_pdf")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Ekspor Dasar (CSV & PDF)",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Tersedia untuk seluruh pengguna Teman Budgetin dengan periode laporan aktif.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    saveCsvLauncher.launch(ReportExporter.suggestedFileName(report, "csv"))
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("btn_export_csv")
                            ) {
                                Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Simpan CSV",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(start = 6.dp)
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    FileShareHelper.shareExportedFile(
                                        context = context,
                                        fileName = ReportExporter.suggestedFileName(report, "csv"),
                                        mimeType = "text/csv",
                                        chooserTitle = "Bagikan Laporan CSV"
                                    ) { os ->
                                        os.write(ReportExporter.generateCsvBytes(report))
                                        os.flush()
                                    }.onFailure { err ->
                                        onReportFeedback(err.localizedMessage ?: "Gagal membagikan CSV.", true)
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("btn_share_csv")
                            ) {
                                Icon(Icons.Outlined.Share, contentDescription = "Bagikan CSV", modifier = Modifier.size(18.dp))
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    savePdfLauncher.launch(ReportExporter.suggestedFileName(report, "pdf"))
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.secondary,
                                    contentColor = MaterialTheme.colorScheme.onSecondary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("btn_export_pdf")
                            ) {
                                Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Simpan PDF",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(start = 6.dp)
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    FileShareHelper.shareExportedFile(
                                        context = context,
                                        fileName = ReportExporter.suggestedFileName(report, "pdf"),
                                        mimeType = "application/pdf",
                                        chooserTitle = "Bagikan Laporan PDF"
                                    ) { os ->
                                        ReportExporter.writePdfToStream(report, os)
                                    }.onFailure { err ->
                                        onReportFeedback(err.localizedMessage ?: "Gagal membagikan PDF.", true)
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("btn_share_pdf")
                            ) {
                                Icon(Icons.Outlined.Share, contentDescription = "Bagikan PDF", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            // SECTION 2: Dedicated Excel (.xlsx) Feature (Separated from CSV/PDF and Google Sheets)
            item {
                SoftNeumorphicCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("card_export_excel")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(finColors.incomeContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.TableChart, contentDescription = null, tint = finColors.income)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Ekspor Excel (.xlsx)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Fitur terpisah dengan dua sheet: Ringkasan & Transaksi",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    saveExcelLauncher.launch(ReportExporter.suggestedFileName(report, "xlsx"))
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("btn_export_excel")
                            ) {
                                Icon(Icons.Outlined.GridOn, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Simpan Excel (.xlsx)",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(start = 6.dp)
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    FileShareHelper.shareExportedFile(
                                        context = context,
                                        fileName = ReportExporter.suggestedFileName(report, "xlsx"),
                                        mimeType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                        chooserTitle = "Bagikan Laporan Excel"
                                    ) { os ->
                                        ExcelExporter.writeXlsxToStream(report, os)
                                    }.onFailure { err ->
                                        onReportFeedback(err.localizedMessage ?: "Gagal membagikan Excel.", true)
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("btn_share_excel")
                            ) {
                                Icon(Icons.Outlined.Share, contentDescription = "Bagikan Excel", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            // SECTION 3: Dedicated Google Sheets Integration (Requires explicit account connect & consent)
            item {
                SoftNeumorphicCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("card_export_google_sheets")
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
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (uiState.isGoogleSheetsConnected) finColors.incomeContainer
                                            else finColors.infoContainer
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (uiState.isGoogleSheetsConnected) Icons.Outlined.CloudQueue else Icons.Outlined.CloudOff,
                                        contentDescription = null,
                                        tint = if (uiState.isGoogleSheetsConnected) finColors.income else finColors.info
                                    )
                                }
                                Column {
                                    Text(
                                        text = "Integrasi Google Sheets",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (uiState.isGoogleSheetsConnected) {
                                            "Terhubung (${uiState.currentUserEmail ?: uiState.currentUserDisplayName})"
                                        } else {
                                            "Belum terhubung • Butuh persetujuan izin akun Google"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (uiState.isGoogleSheetsConnected) finColors.income else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        if (!uiState.isDeviceOnline) {
                            SoftNeumorphicInset(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("report_sheets_offline_notice"),
                                cornerRadius = 12.dp,
                                contentPadding = PaddingValues(12.dp)
                            ) {
                                Text(
                                    text = "Perangkat sedang offline. Ekspor PDF, CSV, dan Excel tetap tersedia langsung di perangkat, sedangkan Google Sheets memerlukan koneksi internet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = finColors.warning
                                )
                            }
                        }

                        if (!uiState.isGoogleSheetsConnected) {
                            SoftNeumorphicInset(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 12.dp,
                                contentPadding = PaddingValues(12.dp)
                            ) {
                                Text(
                                    text = "Google Sheets tidak dihubungkan otomatis. Klik tombol di bawah untuk menyambungkan akun Google dan menyetujui izin Google Sheets terlebih dahulu.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Button(
                                onClick = { showSheetsConsentDialog = true },
                                enabled = !uiState.isGoogleSheetsBusy && uiState.isDeviceOnline,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("btn_connect_google_sheets")
                            ) {
                                if (uiState.isGoogleSheetsBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp
                                    )
                                    Text("Memproses izin...", modifier = Modifier.padding(start = 8.dp))
                                } else {
                                    Icon(Icons.Outlined.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = if (uiState.isDeviceOnline) "Hubungkan & Izinkan Google Sheets" else "Menunggu Koneksi Internet",
                                        modifier = Modifier.padding(start = 8.dp)
                                    )
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onExportToGoogleSheets,
                                    enabled = !uiState.isGoogleSheetsBusy && uiState.isDeviceOnline,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("btn_export_google_sheets")
                                ) {
                                    if (uiState.isGoogleSheetsBusy) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            strokeWidth = 2.dp
                                        )
                                        Text("Mengunggah...", modifier = Modifier.padding(start = 8.dp))
                                    } else {
                                        Icon(Icons.Outlined.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Text(
                                            text = if (uiState.isDeviceOnline) "Ekspor ke Sheets" else "Perlu Internet",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(start = 6.dp)
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = onDisconnectGoogleSheets,
                                    enabled = !uiState.isGoogleSheetsBusy,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("btn_disconnect_google_sheets")
                                ) {
                                    Icon(Icons.Outlined.LinkOff, contentDescription = "Putuskan Google Sheets", modifier = Modifier.size(18.dp))
                                }
                            }

                            uiState.lastExportedSheet?.let { sheet ->
                                SoftNeumorphicInset(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("last_exported_sheet_card"),
                                    cornerRadius = 12.dp,
                                    contentPadding = PaddingValues(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Spreadsheet Terbaru", style = MaterialTheme.typography.labelSmall, color = finColors.income)
                                            Text(sheet.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                        }
                                        TextButton(
                                            onClick = {
                                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(sheet.spreadsheetUrl))
                                                context.startActivity(intent)
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text("Buka")
                                            Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp).padding(start = 4.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Transaction Preview inside the selected period
            if (report.rows.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "Belum Ada Transaksi pada Periode Ini",
                        description = "Pilih periode lain atau tambahkan transaksi terlebih dahulu. Anda tetap dapat mengekspor laporan kosong sebagai bukti periode.",
                        testTag = "laporan_empty_state"
                    )
                }
            } else {
                item {
                    SoftNeumorphicCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Pratinjau Transaksi (${report.rows.size})",
                                style = MaterialTheme.typography.titleMedium
                            )
                            report.rows.take(15).forEach { row ->
                                val isIncome = row.type == TransactionType.INCOME
                                SoftNeumorphicInset(
                                    modifier = Modifier.fillMaxWidth(),
                                    cornerRadius = 10.dp,
                                    contentPadding = PaddingValues(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(row.categoryName, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                text = "${row.dateLabel} • ${row.accountName}${if (row.note.isNotBlank()) " • ${row.note}" else ""}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = RupiahFormatter.format(
                                                if (isIncome) row.amountRupiah else -row.amountRupiah,
                                                includeSign = true
                                            ),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isIncome) finColors.income else finColors.expense
                                        )
                                    }
                                }
                            }
                            if (report.rows.size > 15) {
                                Text(
                                    text = "+ ${report.rows.size - 15} transaksi lainnya akan disertakan penuh di berkas CSV, PDF, Excel, dan Google Sheets.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

private tailrec fun Context.findReportActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findReportActivity()
    else -> null
}
