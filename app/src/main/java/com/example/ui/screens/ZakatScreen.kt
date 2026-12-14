package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.calculation.DateUtils
import com.example.calculation.RupiahFormatter
import com.example.model.TransactionType
import com.example.model.ZakatConfig
import com.example.ui.components.CloudFeedbackBanner
import com.example.ui.components.DataModeBanner
import com.example.ui.components.DataSourceModePill
import com.example.ui.components.SoftNeumorphicCard
import com.example.ui.components.SoftNeumorphicInset
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.TabularAmountLarge
import com.example.ui.theme.TabularAmountSmall
import com.example.viewmodel.MainUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ZakatScreen(
    uiState: MainUiState,
    onBack: () -> Unit,
    onToggleDemoMode: (Boolean) -> Unit,
    onUpdateZakatConfig: (ZakatConfig) -> Unit,
    onRecordZakatPayment: (amountRupiah: Long, walletId: String, dateEpochDay: Long, note: String) -> Boolean,
    onDismissCloudMessages: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val finColors = LocalFinanceColors.current
    val context = LocalContext.current
    val summary = uiState.zakatSummary
    val config = summary.config

    var nisabInput by remember(config.nisabAnnualRupiah) {
        mutableStateOf(if (config.nisabAnnualRupiah > 0L) config.nisabAnnualRupiah.toString() else "")
    }
    var refYearInput by remember(config.nisabReferenceYear) {
        mutableStateOf(config.nisabReferenceYear.toString())
    }
    var sourceLabelInput by remember(config.nisabSourceLabel) {
        mutableStateOf(config.nisabSourceLabel)
    }
    var isVerifiedInput by remember(config.isNisabVerified) {
        mutableStateOf(config.isNisabVerified)
    }
    var selectedCategoryIds by remember(config.salaryCategoryIds) {
        mutableStateOf(config.salaryCategoryIds.toSet())
    }
    var earmarkInput by remember(config.virtualEarmarkedRupiah) {
        mutableStateOf(if (config.virtualEarmarkedRupiah > 0L) config.virtualEarmarkedRupiah.toString() else "")
    }

    LaunchedEffect(config) {
        nisabInput = if (config.nisabAnnualRupiah > 0L) config.nisabAnnualRupiah.toString() else ""
        refYearInput = config.nisabReferenceYear.toString()
        sourceLabelInput = config.nisabSourceLabel
        isVerifiedInput = config.isNisabVerified
        selectedCategoryIds = config.salaryCategoryIds.toSet()
        earmarkInput = if (config.virtualEarmarkedRupiah > 0L) config.virtualEarmarkedRupiah.toString() else ""
    }

    val activeWalletItems = remember(uiState.walletBalances) {
        uiState.walletBalances.filter { !it.wallet.isArchived }
    }
    val incomeCategories = remember(uiState.categories) {
        uiState.categories.filter { !it.isArchived && it.type == TransactionType.INCOME }
    }

    var showPayDialog by remember { mutableStateOf(false) }
    var payAmountInput by remember { mutableStateOf("") }
    var payWalletId by remember(activeWalletItems) {
        mutableStateOf(activeWalletItems.firstOrNull()?.wallet?.id ?: "")
    }
    var payDateEpochDay by remember { mutableLongStateOf(uiState.referenceDay) }
    var payNoteInput by remember { mutableStateOf("") }
    var showPayDatePicker by remember { mutableStateOf(false) }
    var payError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(uiState.selectedAlternativeWalletEvent) {
        val altId = uiState.selectedAlternativeWalletEvent?.second
        if (!altId.isNullOrBlank() && activeWalletItems.any { it.wallet.id == altId } && showPayDialog) {
            payWalletId = altId
        }
    }

    if (showPayDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = DateUtils.epochDayToUtcMillis(payDateEpochDay))
        DatePickerDialog(
            onDismissRequest = { showPayDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { payDateEpochDay = DateUtils.millisToEpochDay(it) }
                    showPayDatePicker = false
                }) { Text("Pilih") }
            },
            dismissButton = { TextButton(onClick = { showPayDatePicker = false }) { Text("Batal") } }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showPayDialog) {
        AlertDialog(
            onDismissRequest = { showPayDialog = false },
            title = { Text("Catat Pembayaran Zakat Nyata") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()).imePadding(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SoftNeumorphicInset(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Pembayaran ini akan mengurangi saldo dompet sumber dan tercatat terpisah sebagai pembayaran zakat nyata.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedTextField(
                        value = payAmountInput,
                        onValueChange = { payAmountInput = it.filter { c -> c.isDigit() }.take(12); payError = null },
                        prefix = { Text("Rp ") },
                        label = { Text("Nominal Zakat Dibayarkan") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("input_zakat_pay_amount")
                    )
                    Text("Dari Dompet:", style = MaterialTheme.typography.labelSmall)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        activeWalletItems.forEach { wItem ->
                            val selected = payWalletId == wItem.wallet.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) MaterialTheme.colorScheme.primary else finColors.sunkenSurface)
                                    .clickable { payWalletId = wItem.wallet.id }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = wItem.wallet.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = RupiahFormatter.formatCompact(wItem.spendableBalanceRupiah),
                                    style = TabularAmountSmall,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = { showPayDatePicker = true },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Outlined.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("Tanggal: ${DateUtils.formatShortDate(payDateEpochDay)}", modifier = Modifier.padding(start = 8.dp))
                    }
                    OutlinedTextField(
                        value = payNoteInput,
                        onValueChange = { payNoteInput = it },
                        label = { Text("Catatan Lembaga / Penerima (Opsional)") },
                        placeholder = { Text("Contoh: BAZNAS / LAZ resmi") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (payError != null) {
                        Text(payError!!, style = MaterialTheme.typography.bodySmall, color = finColors.expense)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val amt = payAmountInput.toLongOrNull() ?: 0L
                        if (amt <= 0L) {
                            payError = "Nominal pembayaran zakat harus lebih dari Rp0."
                        } else if (payWalletId.isBlank()) {
                            payError = "Pilih dompet sumber terlebih dahulu."
                        } else {
                            val ok = onRecordZakatPayment(amt, payWalletId, payDateEpochDay, payNoteInput)
                            if (ok) {
                                showPayDialog = false
                            }
                        }
                    },
                    modifier = Modifier.testTag("btn_confirm_zakat_payment")
                ) { Text("Simpan Pembayaran") }
            },
            dismissButton = { TextButton(onClick = { showPayDialog = false }) { Text("Batal") } }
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
                        Text("Estimasi Zakat Penghasilan", style = MaterialTheme.typography.titleLarge)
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
                    .imePadding()
                    .testTag("zakat_screen_list"),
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
                    SoftNeumorphicCard(modifier = Modifier.fillMaxWidth()) {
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
                                Icon(Icons.Outlined.VolunteerActivism, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column {
                                    Text("Aktifkan Estimasi Zakat (Opsional)", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "Membantu estimasi 2,5% gaji standar secara transparan.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = config.isEnabled,
                                onCheckedChange = { enabled ->
                                    onUpdateZakatConfig(config.copy(isEnabled = enabled))
                                },
                                modifier = Modifier.testTag("switch_zakat_enabled")
                            )
                        }
                    }
                }

                if (summary.needsNisabVerificationWarning) {
                    item {
                        SoftNeumorphicCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("zakat_verification_warning"),
                            containerColor = finColors.warningContainer.copy(alpha = if (finColors.isDark) 0.4f else 0.7f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = finColors.warning)
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "Nilai Nisab Belum Diverifikasi / Tahun Acuan Lama",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Aplikasi tidak mengarang atau menetapkan nilai nisab resmi secara otomatis. Masukkan nominal nisab tahunan dari sumber resmi (misal SK BAZNAS terbaru), lalu centang konfirmasi verifikasi.",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                }

                // 1. Estimasi vs 2. Disisihkan Virtual vs 3. Dibayar Nyata
                item {
                    SoftNeumorphicCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Pemisahan Status Zakat Bulan Ini", style = MaterialTheme.typography.titleMedium)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column {
                                    Text("1. Estimasi (2,5%)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        text = RupiahFormatter.format(summary.estimatedMonthlyZakatRupiah),
                                        style = TabularAmountLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Penghasilan Gaji Bulan Ini", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(RupiahFormatter.format(summary.monthlySalaryIncomeRupiah), style = TabularAmountSmall)
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("2. Disisihkan Virtual", style = MaterialTheme.typography.bodySmall)
                                Text(RupiahFormatter.format(summary.virtualEarmarkedRupiah), style = TabularAmountSmall, color = finColors.info)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("3. Dibayar Nyata Bulan Ini", style = MaterialTheme.typography.bodySmall)
                                Text(RupiahFormatter.format(summary.actualPaidThisMonthRupiah), style = TabularAmountSmall, color = finColors.income)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Dibayar Nyata Tahun Ini", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(RupiahFormatter.format(summary.actualPaidThisYearRupiah), style = TabularAmountSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (summary.estimatedMonthlyZakatRupiah > 0L) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Sisa Estimasi Bulan Ini", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                    Text(RupiahFormatter.format(summary.remainingEstimatedToPayMonthlyRupiah), style = TabularAmountSmall, fontWeight = FontWeight.Bold)
                                }
                            }

                            SoftNeumorphicInset(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(10.dp)) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    val statusText = when {
                                        !config.isEnabled -> "Status: Fitur estimasi sedang nonaktif."
                                        !config.isNisabVerified || config.nisabAnnualRupiah <= 0L -> "Status: Menunggu verifikasi nilai nisab oleh pengguna."
                                        summary.meetsNisab -> "Status: Penghasilan disetahunkan (${RupiahFormatter.format(summary.annualizedSalaryIncomeRupiah)}) mencapai nisab tahunan (${RupiahFormatter.format(config.nisabAnnualRupiah)})."
                                        else -> "Status: Penghasilan disetahunkan (${RupiahFormatter.format(summary.annualizedSalaryIncomeRupiah)}) di bawah nisab tahunan (${RupiahFormatter.format(config.nisabAnnualRupiah)})."
                                    }
                                    Text(statusText, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                                    Text(summary.methodDescription, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }

                            Button(
                                onClick = {
                                    payAmountInput = summary.remainingEstimatedToPayMonthlyRupiah
                                        .takeIf { it > 0L }?.toString() ?: ""
                                    payDateEpochDay = uiState.referenceDay
                                    payNoteInput = ""
                                    payError = null
                                    showPayDialog = true
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("btn_record_zakat_payment")
                            ) {
                                Icon(Icons.Outlined.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text("Catat Pembayaran Zakat Nyata", modifier = Modifier.padding(start = 6.dp))
                            }
                        }
                    }
                }

                // Acuan Nisab, Sumber, Tahun, dan Dana Disisihkan Virtual
                item {
                    SoftNeumorphicCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Acuan Nisab & Kategori Gaji", style = MaterialTheme.typography.titleMedium)

                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(config.nisabSourceUrl))
                                        context.startActivity(intent)
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("btn_open_baznas_ref")
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text("Lihat Referensi Resmi BAZNAS", modifier = Modifier.padding(start = 6.dp))
                            }

                            OutlinedTextField(
                                value = nisabInput,
                                onValueChange = { nisabInput = it.filter { c -> c.isDigit() }.take(12) },
                                prefix = { Text("Rp ") },
                                label = { Text("Nisab Tahunan Acuan (Rp)") },
                                supportingText = {
                                    val monthlyNisab = (nisabInput.toLongOrNull() ?: 0L) / 12L
                                    Text(
                                        if (monthlyNisab > 0L) {
                                            "Setara ${RupiahFormatter.format(monthlyNisab)} / bulan"
                                        } else {
                                            "Isi sesuai ketetapan nisab resmi yang Anda rujuk"
                                        }
                                    )
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("input_zakat_nisab_annual")
                            )

                            OutlinedTextField(
                                value = refYearInput,
                                onValueChange = { refYearInput = it.filter { c -> c.isDigit() }.take(4) },
                                label = { Text("Tahun Acuan Nisab") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("input_zakat_reference_year")
                            )

                            OutlinedTextField(
                                value = sourceLabelInput,
                                onValueChange = { sourceLabelInput = it },
                                label = { Text("Sumber Acuan Nisab") },
                                placeholder = { Text("Contoh: SK BAZNAS RI No. ... Tahun 2026") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("input_zakat_source_label")
                            )

                            OutlinedTextField(
                                value = earmarkInput,
                                onValueChange = { earmarkInput = it.filter { c -> c.isDigit() }.take(12) },
                                prefix = { Text("Rp ") },
                                label = { Text("Dana Disisihkan Virtual (Opsional)") },
                                supportingText = { Text("Catatan penyisihan rencana zakat; tidak mengurangi saldo dompet.") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("input_zakat_virtual_earmark")
                            )

                            if (incomeCategories.isNotEmpty()) {
                                Text("Kategori Pemasukan yang Dihitung:", style = MaterialTheme.typography.labelMedium)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    incomeCategories.forEach { cat ->
                                        val selected = cat.id in selectedCategoryIds
                                        Box(
                                            modifier = Modifier
                                                .heightIn(min = 44.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (selected) MaterialTheme.colorScheme.primaryContainer else finColors.sunkenSurface)
                                                .clickable {
                                                    selectedCategoryIds = if (selected && selectedCategoryIds.size > 1) {
                                                        selectedCategoryIds - cat.id
                                                    } else {
                                                        selectedCategoryIds + cat.id
                                                    }
                                                }
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = cat.name,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable { isVerifiedInput = !isVerifiedInput }
                                    .testTag("checkbox_zakat_nisab_verified")
                            ) {
                                Checkbox(
                                    checked = isVerifiedInput,
                                    onCheckedChange = { isVerifiedInput = it }
                                )
                                Text(
                                    text = "Saya telah memeriksa & memverifikasi nilai nisab dan tahun acuan dari sumber resmi.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }

                            if (config.nisabUpdatedEpochDay != null && config.isNisabVerified) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = finColors.income, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "Terverifikasi pada ${DateUtils.formatShortDate(config.nisabUpdatedEpochDay)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = finColors.income
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    val parsedNisab = nisabInput.toLongOrNull() ?: 0L
                                    val parsedYear = refYearInput.toIntOrNull() ?: config.nisabReferenceYear
                                    val parsedEarmark = earmarkInput.toLongOrNull() ?: 0L
                                    onUpdateZakatConfig(
                                        config.copy(
                                            nisabAnnualRupiah = parsedNisab,
                                            nisabReferenceYear = parsedYear,
                                            nisabSourceLabel = sourceLabelInput.trim().ifBlank { config.nisabSourceLabel },
                                            isNisabVerified = isVerifiedInput && parsedNisab > 0L,
                                            nisabUpdatedEpochDay = if (isVerifiedInput && parsedNisab > 0L) uiState.referenceDay else config.nisabUpdatedEpochDay,
                                            salaryCategoryIds = selectedCategoryIds.toList().ifEmpty { listOf("cat_salary") },
                                            virtualEarmarkedRupiah = parsedEarmark
                                        )
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("btn_save_zakat_config")
                            ) {
                                Text("Simpan Pengaturan Zakat")
                            }
                        }
                    }
                }

                // Disclaimer Transparan
                item {
                    SoftNeumorphicInset(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.Info, contentDescription = null, tint = finColors.info, modifier = Modifier.size(18.dp))
                            Text(
                                text = summary.disclaimer,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        }
    }
}
