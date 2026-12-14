package com.example.ui.screens

import android.Manifest
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.CurrencyExchange
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.RestorePage
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Summarize
import androidx.compose.material.icons.outlined.SyncProblem
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.calculation.DateUtils
import com.example.calculation.RupiahFormatter
import com.example.data.local.AppPreferences
import com.example.data.remote.AccountActionResult
import com.example.data.remote.EmailAndAccountAuthHelper
import com.example.data.remote.EmailLinkResult
import com.example.data.remote.linkGoogleToCurrentUser
import com.example.data.remote.reauthenticateWithGoogle
import com.example.model.AuthMethodType
import com.example.model.BackupPayloadSummary
import com.example.model.BackupRestoreMode
import com.example.model.CurrencyOption
import com.example.model.NotificationDigestFrequency
import com.example.model.SpendingNotificationAlert
import com.example.model.SyncConflictAction
import com.example.model.SyncConflictItem
import com.example.model.SyncStateStatus
import com.example.model.ThemePreference
import com.example.model.Transaction
import com.example.notifications.SpendingNotificationManager
import com.example.ui.components.AvatarStorageHelper
import com.example.ui.components.CloudFeedbackBanner
import com.example.ui.components.LocalMergePromptDialog
import com.example.ui.components.ProfileAvatarView
import com.example.ui.components.ScreenLoadingIndicator
import com.example.ui.components.SoftNeumorphicCard
import com.example.ui.components.SoftNeumorphicInset
import com.example.ui.components.SourceTransactionsBottomSheet
import com.example.ui.components.SyncConflictResolutionDialog
import com.example.ui.components.SyncStatusPill
import com.example.ui.theme.LocalFinanceColors
import com.example.viewmodel.MainUiState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfilScreen(
    uiState: MainUiState,
    pendingEmailLinkToConsume: String? = null,
    onConsumePendingEmailLink: () -> Unit = {},
    onBack: () -> Unit,
    onUpdateProfile: (displayName: String, photoUri: String?, currency: CurrencyOption) -> Unit,
    onSelectCurrency: (CurrencyOption) -> Unit,
    onSelectThemePreference: (ThemePreference) -> Unit,
    onUpdateNotifications: (enabled: Boolean, dueDebt: Boolean, recurring: Boolean) -> Unit,
    onManualSyncNow: () -> Unit,
    onMergeLocalToCloud: () -> Unit,
    onKeepLocalOnly: () -> Unit,
    onResolveConflict: (SyncConflictItem, SyncConflictAction) -> Unit,
    onBuildBackupJson: () -> String,
    onInspectBackup: (String) -> Result<BackupPayloadSummary>,
    onRestoreBackup: (String, BackupRestoreMode) -> Unit,
    onOpenReports: () -> Unit,
    onSignOutOrSwitchToAuth: () -> Unit,
    onDeleteAccountAndData: suspend (deleteCloudData: Boolean, deleteLocalData: Boolean) -> Result<Unit>,
    onFinishAccountDeletion: () -> Unit,
    onOpenSyncCenter: () -> Unit = {},
    onRetrySync: () -> Unit = {},
    onDismissCloudMessages: () -> Unit = {},
    onUpdateExtendedNotifications: (
        enabled: Boolean,
        dueDebt: Boolean,
        recurring: Boolean,
        digest: NotificationDigestFrequency,
        thresholdRupiah: Long,
        budgetAlert: Boolean,
        nonEssentialAlert: Boolean
    ) -> Unit = { enabled, dueDebt, recurring, _, _, _, _ ->
        onUpdateNotifications(enabled, dueDebt, recurring)
    },
    onOpenTransaction: (Transaction) -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val finColors = LocalFinanceColors.current
    val appPreferences = remember(context) { AppPreferences(context.applicationContext) }
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val profile = uiState.userProfile
    val firebaseUser = remember(uiState.currentUserId, uiState.userProfile) {
        if (uiState.isOfflineMode) null else runCatching { Firebase.auth.currentUser }.getOrNull()
    }
    val hasPasswordProvider = remember(firebaseUser) {
        EmailAndAccountAuthHelper.hasPasswordProvider(firebaseUser)
    }

    var osNotificationGranted by remember {
        mutableStateOf(SpendingNotificationManager.hasNotificationPermission(context))
    }
    var thresholdInput by remember(profile.spendingAlertThresholdRupiah) {
        mutableStateOf(
            if (profile.spendingAlertThresholdRupiah > 0L) profile.spendingAlertThresholdRupiah.toString() else ""
        )
    }
    var selectedAlertForSources by remember { mutableStateOf<SpendingNotificationAlert?>(null) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                osNotificationGranted = SpendingNotificationManager.hasNotificationPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        osNotificationGranted = SpendingNotificationManager.hasNotificationPermission(context)
    }

    val txMap = remember(uiState.transactions) { uiState.transactions.associateBy { it.id } }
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

    var localBannerMessage by remember { mutableStateOf<String?>(null) }
    var localBannerError by remember { mutableStateOf<String?>(null) }
    var isActionBusy by remember { mutableStateOf(false) }

    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showMergeDialog by remember { mutableStateOf(false) }
    var activeConflict by remember { mutableStateOf<SyncConflictItem?>(null) }
    var showLinkEmailDialog by remember { mutableStateOf(false) }
    var linkEmailAddress by remember { mutableStateOf(profile.email.orEmpty()) }
    var linkEmailPastedUrl by remember { mutableStateOf("") }
    var collisionWarningMessage by remember { mutableStateOf<String?>(null) }

    var showBackupRestoreDialog by remember { mutableStateOf(false) }
    var pendingBackupPreview by remember { mutableStateOf<BackupPayloadSummary?>(null) }

    var showPasswordDialog by remember { mutableStateOf(false) }
    var showSignOutDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var deleteNeedsReauth by remember { mutableStateOf(false) }

    LaunchedEffect(pendingEmailLinkToConsume) {
        if (!pendingEmailLinkToConsume.isNullOrBlank() && !uiState.isOfflineMode) {
            linkEmailPastedUrl = pendingEmailLinkToConsume
            if (linkEmailAddress.isBlank()) {
                linkEmailAddress = appPreferences.getPendingEmailForLink() ?: profile.email.orEmpty()
            }
            showLinkEmailDialog = true
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val persistedPath = withContext(Dispatchers.IO) {
                    AvatarStorageHelper.persistAvatarFromPicker(context, uri)
                }
                if (persistedPath != null) {
                    onUpdateProfile(profile.displayName, persistedPath, profile.currency)
                    localBannerMessage = "Foto profil diperbarui."
                    localBannerError = null
                } else {
                    localBannerError = "Gagal membaca berkas gambar yang dipilih."
                }
            }
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val json = withContext(Dispatchers.Default) { onBuildBackupJson() }
                val written = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        } ?: error("Tidak dapat membuka lokasi tujuan penyimpanan.")
                    }
                }
                written.onSuccess {
                    localBannerMessage = "Cadangan JSON (tanpa kredensial) berhasil disimpan."
                    localBannerError = null
                }.onFailure { err ->
                    localBannerError = err.localizedMessage ?: "Gagal mengekspor cadangan JSON."
                }
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val rawResult = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                            it.readText()
                        } ?: error("Berkas cadangan kosong atau tidak dapat dibaca.")
                    }
                }
                rawResult.onSuccess { raw ->
                    onInspectBackup(raw)
                        .onSuccess { summary ->
                            pendingBackupPreview = summary
                            showBackupRestoreDialog = true
                            localBannerError = null
                        }
                        .onFailure { err ->
                            localBannerError = err.localizedMessage ?: "Format berkas cadangan tidak dikenali."
                        }
                }.onFailure { err ->
                    localBannerError = err.localizedMessage ?: "Gagal membuka berkas cadangan."
                }
            }
        }
    }

    // --- Dialogs ---
    if (showEditProfileDialog) {
        var nameInput by remember { mutableStateOf(profile.displayName) }
        var currencyInput by remember { mutableStateOf(profile.currency) }
        var validationErr by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            title = { Text("Edit Profil") },
            text = {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .imePadding(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = {
                            nameInput = it
                            validationErr = null
                        },
                        label = { Text("Nama Tampilan") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_profil_display_name")
                    )
                    Text("Mata Uang Utama", style = MaterialTheme.typography.labelMedium)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        CurrencyOption.entries.forEach { opt ->
                            val selected = currencyInput == opt
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) MaterialTheme.colorScheme.primaryContainer else finColors.sunkenSurface)
                                    .clickable { currencyInput = opt }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(opt.label, style = MaterialTheme.typography.bodySmall)
                                if (selected) {
                                    Icon(Icons.Outlined.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                    validationErr?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = finColors.expense)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (nameInput.trim().isBlank()) {
                            validationErr = "Nama tampilan tidak boleh kosong."
                        } else {
                            onUpdateProfile(nameInput.trim(), profile.photoUri, currencyInput)
                            showEditProfileDialog = false
                        }
                    },
                    modifier = Modifier.testTag("btn_save_profil_edit")
                ) {
                    Text("Simpan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfileDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }

    if (showMergeDialog && uiState.pendingLocalMergeSummary != null) {
        LocalMergePromptDialog(
            summary = uiState.pendingLocalMergeSummary,
            onMergeToCloud = {
                showMergeDialog = false
                onMergeLocalToCloud()
            },
            onKeepLocalOnly = {
                showMergeDialog = false
                onKeepLocalOnly()
            }
        )
    }

    activeConflict?.let { conflict ->
        val conflictIndex = uiState.syncConflicts.indexOfFirst {
            it.entityType == conflict.entityType && it.entityId == conflict.entityId
        }.let { if (it >= 0) it + 1 else 1 }
        SyncConflictResolutionDialog(
            conflict = conflict,
            totalConflicts = uiState.syncConflicts.size.coerceAtLeast(1),
            conflictIndex = conflictIndex,
            onResolve = { action ->
                onResolveConflict(conflict, action)
                activeConflict = uiState.syncConflicts.firstOrNull {
                    !(it.entityType == conflict.entityType && it.entityId == conflict.entityId)
                }
            },
            onDismiss = { activeConflict = null }
        )
    }

    collisionWarningMessage?.let { msg ->
        AlertDialog(
            onDismissRequest = { collisionWarningMessage = null },
            title = { Text("Penghubungan Akun Dihentikan") },
            text = { Text(msg) },
            confirmButton = {
                Button(onClick = { collisionWarningMessage = null }) {
                    Text("Mengerti")
                }
            }
        )
    }

    if (showLinkEmailDialog) {
        var linkBusy by remember { mutableStateOf(false) }
        var linkInfo by remember { mutableStateOf<String?>(null) }
        var linkErr by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = {
                showLinkEmailDialog = false
                onConsumePendingEmailLink()
            },
            title = { Text("Hubungkan Tautan Email") },
            text = {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .imePadding(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Tautan masuk akan dikirim ke email di bawah untuk dihubungkan ke akun saat ini. Pastikan email sesuai agar tidak membuat akun duplikat.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = linkEmailAddress,
                        onValueChange = { linkEmailAddress = it },
                        label = { Text("Alamat Email") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                linkBusy = true
                                linkErr = null
                                linkInfo = null
                                when (val res = EmailAndAccountAuthHelper.sendSignInEmailLink(context, linkEmailAddress, appPreferences)) {
                                    is EmailLinkResult.Sent -> linkInfo = "Tautan dikirim ke ${res.targetEmail}. Buka tautan atau tempel di bawah."
                                    is EmailLinkResult.Error -> linkErr = res.message
                                    else -> Unit
                                }
                                linkBusy = false
                            }
                        },
                        enabled = !linkBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text("Kirim Tautan ke Email")
                    }
                    OutlinedTextField(
                        value = linkEmailPastedUrl,
                        onValueChange = { linkEmailPastedUrl = it },
                        label = { Text("Tempel Tautan Verifikasi Email") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    linkInfo?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = finColors.income)
                    }
                    linkErr?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = finColors.expense)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            linkBusy = true
                            linkErr = null
                            when (val res = EmailAndAccountAuthHelper.completeEmailLinkSignInOrLink(
                                rawEmail = linkEmailAddress,
                                emailLink = linkEmailPastedUrl,
                                appPreferences = appPreferences
                            )) {
                                is EmailLinkResult.Linked -> {
                                    localBannerMessage = "Tautan email ${res.email} berhasil dihubungkan ke akun."
                                    showLinkEmailDialog = false
                                    onConsumePendingEmailLink()
                                }
                                is EmailLinkResult.CollisionRequiresManualLinking -> {
                                    showLinkEmailDialog = false
                                    onConsumePendingEmailLink()
                                    collisionWarningMessage = res.message
                                }
                                is EmailLinkResult.Error -> linkErr = res.message
                                else -> Unit
                            }
                            linkBusy = false
                        }
                    },
                    enabled = !linkBusy && linkEmailPastedUrl.isNotBlank()
                ) {
                    Text("Verifikasi & Hubungkan")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showLinkEmailDialog = false
                        onConsumePendingEmailLink()
                    }
                ) {
                    Text("Tutup")
                }
            }
        )
    }

    if (showBackupRestoreDialog && pendingBackupPreview != null) {
        val preview = pendingBackupPreview!!
        AlertDialog(
            onDismissRequest = { showBackupRestoreDialog = false },
            title = { Text("Pulihkan Data Cadangan") },
            text = {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .imePadding(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Berkas cadangan (${preview.displayName}, mata uang ${preview.currencyCode}) memuat:",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    SoftNeumorphicInset(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 12.dp,
                        contentPadding = PaddingValues(10.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("• ${preview.transactionCount} transaksi", style = MaterialTheme.typography.bodySmall)
                            Text("• ${preview.budgetCount} anggaran & ${preview.categoryCount} kategori", style = MaterialTheme.typography.bodySmall)
                            Text("• ${preview.debtCount} utang/piutang (${preview.debtPaymentCount} pembayaran)", style = MaterialTheme.typography.bodySmall)
                            Text("• ${preview.goalCount} target dana & ${preview.shoppingCount} daftar belanja", style = MaterialTheme.typography.bodySmall)
                            Text("• ${preview.assetCount} aset keluarga", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Text(
                        text = "Mode Gabungkan melewati transaksi duplikat secara otomatis. Mode Ganti Semua menyimpan cadangan keamanan JSON otomatis terlebih dahulu sebelum menimpa.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showBackupRestoreDialog = false
                        onRestoreBackup(preview.rawJson, BackupRestoreMode.MERGE)
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("btn_restore_merge")
                ) {
                    Text("Gabungkan Data")
                }
            },
            dismissButton = {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TextButton(
                        onClick = {
                            showBackupRestoreDialog = false
                            onRestoreBackup(preview.rawJson, BackupRestoreMode.REPLACE)
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("btn_restore_replace")
                    ) {
                        Text("Ganti Semua", color = finColors.expense)
                    }
                    TextButton(
                        onClick = { showBackupRestoreDialog = false },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Batal")
                    }
                }
            }
        )
    }

    if (showPasswordDialog && firebaseUser != null) {
        var newPass by remember { mutableStateOf("") }
        var confirmPass by remember { mutableStateOf("") }
        var passErr by remember { mutableStateOf<String?>(null) }
        var passInfo by remember { mutableStateOf<String?>(null) }
        var passBusy by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showPasswordDialog = false },
            title = { Text("Keamanan Password") },
            text = {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .imePadding(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!hasPasswordProvider) {
                        Text(
                            text = "Akun Anda masuk menggunakan penyedia tanpa password lokal (Google / Tautan Email). Kata sandi dikelola oleh penyedia akun tersebut dan tidak pernah disimpan di Teman Budgetin.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else {
                        OutlinedTextField(
                            value = newPass,
                            onValueChange = {
                                newPass = it
                                passErr = null
                            },
                            label = { Text("Password Baru (min. 8 huruf & angka)") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = confirmPass,
                            onValueChange = {
                                confirmPass = it
                                passErr = null
                            },
                            label = { Text("Konfirmasi Password Baru") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        TextButton(
                            onClick = {
                                scope.launch {
                                    passBusy = true
                                    when (val r = EmailAndAccountAuthHelper.sendPasswordResetEmail(firebaseUser)) {
                                        is AccountActionResult.Success -> passInfo = r.message
                                        is AccountActionResult.Error -> passErr = r.message
                                        else -> Unit
                                    }
                                    passBusy = false
                                }
                            },
                            enabled = !passBusy,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Kirim Tautan Reset ke Email Terverifikasi")
                        }
                    }
                    passInfo?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = finColors.income) }
                    passErr?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = finColors.expense) }
                }
            },
            confirmButton = {
                if (hasPasswordProvider) {
                    Button(
                        onClick = {
                            if (newPass != confirmPass) {
                                passErr = "Konfirmasi password tidak cocok."
                                return@Button
                            }
                            scope.launch {
                                passBusy = true
                                when (val r = EmailAndAccountAuthHelper.updatePassword(firebaseUser, newPass)) {
                                    is AccountActionResult.Success -> {
                                        localBannerMessage = r.message
                                        showPasswordDialog = false
                                    }
                                    is AccountActionResult.RequiresReauthentication -> passErr = r.message
                                    is AccountActionResult.Error -> passErr = r.message
                                    else -> Unit
                                }
                                passBusy = false
                            }
                        },
                        enabled = !passBusy
                    ) {
                        Text("Simpan Password")
                    }
                } else {
                    Button(onClick = { showPasswordDialog = false }) {
                        Text("Tutup")
                    }
                }
            },
            dismissButton = {
                if (hasPasswordProvider) {
                    TextButton(onClick = { showPasswordDialog = false }) {
                        Text("Batal")
                    }
                }
            }
        )
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            title = { Text("Keluar dari Akun?") },
            text = {
                Text(
                    "Anda akan keluar dari ${profile.email ?: profile.displayName}. Data cloud Anda tetap aman di UID akun Anda."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSignOutDialog = false
                        onSignOutOrSwitchToAuth()
                    },
                    modifier = Modifier.testTag("confirm_profil_sign_out")
                ) {
                    Text("Keluar", color = finColors.expense, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutDialog = false }) { Text("Batal") }
            }
        )
    }

    if (showDeleteAccountDialog) {
        var deleteLocalChecked by remember { mutableStateOf(true) }
        var deleteCloudChecked by remember { mutableStateOf(!uiState.isOfflineMode) }
        var deleteErr by remember { mutableStateOf<String?>(null) }
        var deleteBusy by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { if (!deleteBusy) showDeleteAccountDialog = false },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = finColors.expense)
                    Text("Hapus Akun & Data")
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .imePadding(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Tindakan ini bersifat permanen dan tidak dapat dibatalkan. Pilih data yang akan dihapus:",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { deleteLocalChecked = !deleteLocalChecked },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = deleteLocalChecked, onCheckedChange = { deleteLocalChecked = it })
                        Text(
                            text = "Hapus data keuangan lokal di perangkat ini",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (!uiState.isOfflineMode) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable { deleteCloudChecked = !deleteCloudChecked },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(checked = deleteCloudChecked, onCheckedChange = { deleteCloudChecked = it })
                            Text(
                                text = "Hapus seluruh data di Cloud Firestore & hapus akun autentikasi",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        Text(
                            text = "Anda menggunakan Profil Offline Lokal. Tidak ada akun cloud yang terhubung.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (deleteNeedsReauth && !uiState.isOfflineMode) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    deleteBusy = true
                                    deleteErr = null
                                    when (val reauth = reauthenticateWithGoogle(context, credentialManager)) {
                                        is AccountActionResult.Success -> {
                                            deleteNeedsReauth = false
                                            deleteErr = null
                                            localBannerMessage = "Verifikasi ulang berhasil. Ketuk Hapus Permanen lagi untuk melanjutkan."
                                        }
                                        is AccountActionResult.Error -> deleteErr = reauth.message
                                        else -> Unit
                                    }
                                    deleteBusy = false
                                }
                            },
                            enabled = !deleteBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Text("Verifikasi Ulang dengan Google")
                        }
                    }

                    deleteErr?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = finColors.expense)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (!deleteLocalChecked && !deleteCloudChecked) {
                            deleteErr = "Pilih minimal satu jenis penghapusan."
                            return@Button
                        }
                        scope.launch {
                            deleteBusy = true
                            deleteErr = null
                            val dataRes = onDeleteAccountAndData(deleteCloudChecked, deleteLocalChecked)
                            if (dataRes.isFailure) {
                                deleteErr = dataRes.exceptionOrNull()?.localizedMessage ?: "Gagal menghapus data."
                                deleteBusy = false
                                return@launch
                            }
                            if (deleteCloudChecked && !uiState.isOfflineMode && firebaseUser != null) {
                                when (val authRes = EmailAndAccountAuthHelper.deleteAuthAccount(firebaseUser)) {
                                    is AccountActionResult.Success -> {
                                        showDeleteAccountDialog = false
                                        onFinishAccountDeletion()
                                    }
                                    is AccountActionResult.RequiresReauthentication -> {
                                        deleteNeedsReauth = true
                                        deleteErr = authRes.message
                                    }
                                    is AccountActionResult.Error -> {
                                        deleteErr = authRes.message
                                    }
                                    else -> Unit
                                }
                            } else {
                                showDeleteAccountDialog = false
                                onFinishAccountDeletion()
                            }
                            deleteBusy = false
                        }
                    },
                    enabled = !deleteBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = finColors.expense,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.testTag("confirm_delete_account_data")
                ) {
                    Text(if (deleteBusy) "Menghapus..." else "Hapus Permanen")
                }
            },
            dismissButton = {
                TextButton(onClick = { if (!deleteBusy) showDeleteAccountDialog = false }) {
                    Text("Batal")
                }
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
                .imePadding()
                .testTag("profil_screen_list"),
            contentPadding = PaddingValues(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header + Back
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
                            .testTag("btn_profil_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Kembali"
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        FlowRow(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Profil & Keamanan Akun",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            SyncStatusPill(
                                status = profile.syncStatus,
                                pendingCount = profile.pendingSyncCount,
                                failedCount = profile.failedCount,
                                conflictCount = profile.conflictCount,
                                onClick = onOpenSyncCenter
                            )
                        }
                        Text(
                            text = "Identitas akun, sinkronisasi, cadangan data & preferensi",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                ScreenLoadingIndicator(
                    isLoading = uiState.isLoading,
                    label = "Memuat profil & status sinkronisasi..."
                )
            }

            if (localBannerMessage != null || localBannerError != null ||
                uiState.cloudStatusMessage != null || uiState.cloudErrorMessage != null
            ) {
                item {
                    CloudFeedbackBanner(
                        errorMessage = localBannerError ?: uiState.cloudErrorMessage,
                        statusMessage = localBannerMessage ?: uiState.cloudStatusMessage,
                        onDismiss = {
                            localBannerError = null
                            localBannerMessage = null
                            onDismissCloudMessages()
                        },
                        onRetry = if (!uiState.isOfflineMode && (localBannerError != null || uiState.cloudErrorMessage != null)) {
                            onRetrySync
                        } else null
                    )
                }
            }

            // 1. Identity Card (Avatar, Name, Username, Email Verification, Edit)
            item {
                SoftNeumorphicCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            ProfileAvatarView(
                                displayName = profile.displayName,
                                photoUri = profile.photoUri,
                                size = 64.dp,
                                contentDescriptionLabel = "Foto Profil"
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = profile.displayName,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                profile.username?.takeIf { it.isNotBlank() }?.let { uname ->
                                    Text(
                                        text = "@$uname",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    text = profile.email ?: if (profile.isOfflineProfile) "Mode Offline Lokal (tanpa akun cloud)" else "Email tidak tersedia",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (!profile.isOfflineProfile && !profile.email.isNullOrBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (profile.isEmailVerified) Icons.Outlined.VerifiedUser else Icons.Outlined.Info,
                                            contentDescription = null,
                                            tint = if (profile.isEmailVerified) finColors.income else finColors.warning,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = if (profile.isEmailVerified) "Email terverifikasi" else "Email belum terverifikasi",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (profile.isEmailVerified) finColors.income else finColors.warning
                                        )
                                    }
                                }
                            }
                            IconButton(
                                onClick = { showEditProfileDialog = true },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("btn_profil_edit")
                            ) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Edit Profil")
                            }
                        }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("btn_profil_pick_photo")
                            ) {
                                Icon(Icons.Outlined.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text("Pilih Foto", modifier = Modifier.padding(start = 6.dp), style = MaterialTheme.typography.labelMedium)
                            }
                            if (!profile.photoUri.isNullOrBlank()) {
                                TextButton(
                                    onClick = {
                                        onUpdateProfile(profile.displayName, null, profile.currency)
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Hapus Foto", color = finColors.expense)
                                }
                            }
                            if (!profile.isOfflineProfile && !profile.isEmailVerified && firebaseUser != null) {
                                TextButton(
                                    onClick = {
                                        scope.launch {
                                            isActionBusy = true
                                            when (val res = EmailAndAccountAuthHelper.sendEmailVerification(firebaseUser)) {
                                                is AccountActionResult.Success -> localBannerMessage = res.message
                                                is AccountActionResult.Error -> localBannerError = res.message
                                                else -> Unit
                                            }
                                            isActionBusy = false
                                        }
                                    },
                                    enabled = !isActionBusy,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Verifikasi Email")
                                }
                            }
                        }
                    }
                }
            }

            // 2. Sync Status, Merge & Conflicts Card
            item {
                SoftNeumorphicCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (uiState.isOfflineMode) Icons.Outlined.CloudOff else Icons.Outlined.CloudSync,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text("Status Sinkronisasi", style = MaterialTheme.typography.titleMedium)
                            }
                            SyncStatusPill(
                                status = profile.syncStatus,
                                pendingCount = profile.pendingSyncCount,
                                failedCount = profile.failedCount,
                                conflictCount = profile.conflictCount,
                                onClick = onOpenSyncCenter
                            )
                        }

                        Text(
                            text = when {
                                uiState.isOfflineMode ->
                                    "Anda memakai Profil Offline Lokal. Semua catatan disimpan di Room/SQLite perangkat ini tanpa mengirim data ke server."
                                profile.conflictCount > 0 ->
                                    "Ditemukan ${profile.conflictCount} perbedaan versi antara data lokal dan cloud. Selesaikan pilihan tanpa menimpa data diam-diam."
                                profile.failedCount > 0 ->
                                    "Ada ${profile.failedCount} catatan gagal disinkronkan. Buka Detail Status Sinkronisasi untuk melihat alasan dan mencoba ulang."
                                profile.pendingSyncCount > 0 ->
                                    "Ada ${profile.pendingSyncCount} perubahan menunggu sinkronisasi ke Cloud Firestore."
                                !uiState.isDeviceOnline ->
                                    "Perangkat sedang offline. Catatan disimpan di perangkat dan menunggu koneksi internet untuk sinkronisasi."
                                profile.syncStatus == SyncStateStatus.UNCERTAIN ->
                                    "Ketersediaan server belum dapat dipastikan. Lakukan sinkronisasi manual untuk memverifikasi status terbaru."
                                else ->
                                    "Data perangkat dan akun cloud selaras." + (profile.lastSyncedAtMillis?.let {
                                        val timeStr = SimpleDateFormat("dd MMM HH:mm", Locale.forLanguageTag("id-ID")).format(Date(it))
                                        " Terakhir sinkron: $timeStr."
                                    } ?: "")
                            },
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
                                    text = "Tersinkron: ${profile.syncedCount} • Menunggu: ${profile.pendingSyncCount} • Gagal: ${profile.failedCount} • Perlu penyesuaian: ${profile.conflictCount} • Lokal saja: ${profile.deviceOnlyCount}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                profile.lastSafetyBackupLabel?.let { label ->
                                    Text(
                                        text = "Cadangan keamanan lokal otomatis: $label",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = finColors.income
                                    )
                                }
                            }
                        }

                        if (uiState.pendingLocalMergeSummary != null) {
                            Button(
                                onClick = { showMergeDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("btn_open_local_merge_prompt")
                            ) {
                                Text("Gabungkan ${uiState.pendingLocalMergeSummary.totalCount} Catatan Profil Lokal")
                            }
                        }

                        if (uiState.syncConflicts.isNotEmpty()) {
                            Button(
                                onClick = { activeConflict = uiState.syncConflicts.first() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = finColors.expense,
                                    contentColor = MaterialTheme.colorScheme.onError
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("btn_resolve_conflicts")
                            ) {
                                Icon(Icons.Outlined.SyncProblem, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text("Selesaikan Konflik (${uiState.syncConflicts.size})", modifier = Modifier.padding(start = 8.dp))
                            }
                        }

                        OutlinedButton(
                            onClick = onOpenSyncCenter,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("btn_open_sync_center_profil")
                        ) {
                            Text("Lihat Detail Status Sinkronisasi")
                        }

                        if (!uiState.isOfflineMode) {
                            OutlinedButton(
                                onClick = onManualSyncNow,
                                enabled = !uiState.isSyncingNow && uiState.isDeviceOnline,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("btn_manual_sync")
                            ) {
                                if (uiState.isSyncingNow) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Outlined.CloudDone, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                                Text(
                                    text = when {
                                        uiState.isSyncingNow -> "Menyinkronkan..."
                                        !uiState.isDeviceOnline -> "Menunggu Koneksi Internet"
                                        else -> "Sinkronkan Sekarang"
                                    },
                                    modifier = Modifier.padding(start = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 3. Linked Login Methods Card
            item {
                SoftNeumorphicCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.Link, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Metode Login Terhubung", style = MaterialTheme.typography.titleMedium)
                        }

                        profile.linkedMethods.forEach { method ->
                            SoftNeumorphicInset(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 12.dp,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(method.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Icon(Icons.Outlined.CheckCircle, contentDescription = "Aktif", tint = finColors.income, modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        if (uiState.isOfflineMode) {
                            Button(
                                onClick = onSignOutOrSwitchToAuth,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("btn_offline_go_to_login")
                            ) {
                                Text("Masuk atau Daftar Akun Cloud")
                            }
                        } else {
                            if (AuthMethodType.GOOGLE !in profile.linkedMethods) {
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            isActionBusy = true
                                            when (val res = linkGoogleToCurrentUser(context, credentialManager)) {
                                                is AccountActionResult.Success -> localBannerMessage = res.message
                                                is AccountActionResult.Collision -> collisionWarningMessage = res.message
                                                is AccountActionResult.Error -> localBannerError = res.message
                                                else -> Unit
                                            }
                                            isActionBusy = false
                                        }
                                    },
                                    enabled = !isActionBusy,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                ) {
                                    Text("Hubungkan Akun Google")
                                }
                            }
                            if (AuthMethodType.EMAIL_LINK !in profile.linkedMethods) {
                                OutlinedButton(
                                    onClick = { showLinkEmailDialog = true },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Outlined.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text("Hubungkan Tautan Email", modifier = Modifier.padding(start = 6.dp))
                                }
                            }
                        }
                    }
                }
            }

            // 4. Currency, Theme & Notification Settings Card
            item {
                SoftNeumorphicCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.CurrencyExchange, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Mata Uang & Tampilan", style = MaterialTheme.typography.titleMedium)
                        }

                        Text("Mata Uang Tampilan", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CurrencyOption.entries.forEach { opt ->
                                val selected = profile.currency == opt
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primary else finColors.sunkenSurface,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clickable { onSelectCurrency(opt) }
                                        .testTag("currency_chip_${opt.code.lowercase()}")
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${opt.code}\n${opt.symbol}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Text("Tema Tampilan", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ThemePreference.entries.forEach { pref ->
                                val selected = uiState.themePreference == pref
                                val shortLabel = when (pref) {
                                    ThemePreference.SYSTEM -> "Perangkat"
                                    ThemePreference.LIGHT -> "Terang"
                                    ThemePreference.DARK -> "Gelap"
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primary else finColors.sunkenSurface,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clickable { onSelectThemePreference(pref) }
                                        .testTag("profil_theme_${pref.name.lowercase()}")
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = shortLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Outlined.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Text("Pengaturan Notifikasi & Pengingat", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            val (statusLabel, statusBg, statusFg) = when {
                                !osNotificationGranted -> Triple("Notifikasi perangkat tidak aktif", finColors.warningContainer, finColors.warning)
                                !profile.notificationsEnabled -> Triple("Nonaktif di Aplikasi", finColors.sunkenSurface, MaterialTheme.colorScheme.onSurfaceVariant)
                                else -> Triple("Aktif di Perangkat", finColors.incomeContainer, finColors.income)
                            }
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = statusFg,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(statusBg)
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                                    .testTag("profil_notification_status_badge")
                            )
                        }

                        SoftNeumorphicInset(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 12.dp,
                            contentPadding = PaddingValues(10.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = if (osNotificationGranted) {
                                        "Ringkasan pengingat dikirim sesuai jadwal yang Anda pilih untuk batas anggaran (>=80%), perubahan pengeluaran nonpokok, dan jadwal cicilan—tanpa mengganggu setiap transaksi."
                                    } else {
                                        "Izin notifikasi Android belum aktif. Aktifkan izin notifikasi perangkat agar pengingat anggaran, pola nonpokok, dan jatuh tempo dapat dikirim."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (osNotificationGranted) MaterialTheme.colorScheme.onSurfaceVariant else finColors.warning
                                )
                                if (!osNotificationGranted) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (SpendingNotificationManager.isAndroid13OrAbove()) {
                                            Button(
                                                onClick = {
                                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("btn_request_notification_permission")
                                            ) {
                                                Text("Aktifkan Izin Notifikasi")
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                runCatching {
                                                    context.startActivity(
                                                        SpendingNotificationManager.buildNotificationSettingsIntent(context)
                                                    )
                                                }
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("btn_open_notification_settings")
                                        ) {
                                            Text("Buka Pengaturan Android")
                                        }
                                    }
                                }
                            }
                        }

                        NotificationToggleRow(
                            title = "Aktifkan Pengingat Keuangan",
                            subtitle = "Ringkasan batas anggaran, pola nonpokok, dan jadwal rutin",
                            checked = profile.notificationsEnabled,
                            onCheckedChange = {
                                onUpdateExtendedNotifications(
                                    it,
                                    profile.dueDebtReminderEnabled,
                                    profile.recurringReminderEnabled,
                                    profile.notificationDigestFrequency,
                                    profile.spendingAlertThresholdRupiah,
                                    profile.budgetAlertEnabled,
                                    profile.nonEssentialSurgeAlertEnabled
                                )
                            }
                        )

                        Text(
                            text = "Frekuensi Ringkasan Notifikasi",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            NotificationDigestFrequency.entries.forEach { freq ->
                                val selected = profile.notificationDigestFrequency == freq
                                val label = when (freq) {
                                    NotificationDigestFrequency.OFF -> "Mati"
                                    NotificationDigestFrequency.DAILY -> "Harian"
                                    NotificationDigestFrequency.WEEKLY -> "Mingguan"
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primary else finColors.sunkenSurface,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clickable(enabled = profile.notificationsEnabled) {
                                            onUpdateExtendedNotifications(
                                                profile.notificationsEnabled,
                                                profile.dueDebtReminderEnabled,
                                                profile.recurringReminderEnabled,
                                                freq,
                                                profile.spendingAlertThresholdRupiah,
                                                profile.budgetAlertEnabled,
                                                profile.nonEssentialSurgeAlertEnabled
                                            )
                                        }
                                        .testTag("profil_digest_${freq.name.lowercase()}")
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .imePadding(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = thresholdInput,
                                onValueChange = { raw ->
                                    thresholdInput = raw.filter { ch -> ch.isDigit() }.take(12)
                                },
                                label = { Text("Batas Pengeluaran Periode (Rp)") },
                                placeholder = { Text("Opsional, misal 3000000") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("input_spending_threshold")
                            )
                            OutlinedButton(
                                onClick = {
                                    val parsed = thresholdInput.toLongOrNull() ?: 0L
                                    onUpdateExtendedNotifications(
                                        profile.notificationsEnabled,
                                        profile.dueDebtReminderEnabled,
                                        profile.recurringReminderEnabled,
                                        profile.notificationDigestFrequency,
                                        parsed,
                                        profile.budgetAlertEnabled,
                                        profile.nonEssentialSurgeAlertEnabled
                                    )
                                    localBannerMessage = if (parsed > 0L) {
                                        "Batas pengingat pengeluaran disimpan: ${RupiahFormatter.format(parsed)}."
                                    } else {
                                        "Batas pengingat pengeluaran dinonaktifkan."
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("btn_save_spending_threshold")
                            ) {
                                Text("Simpan")
                            }
                        }

                        NotificationToggleRow(
                            title = "Peringatan Anggaran (>=80% & >=100%)",
                            subtitle = "Beri tahu saat anggaran kategori mendekati atau melewati batas",
                            checked = profile.budgetAlertEnabled,
                            enabled = profile.notificationsEnabled,
                            onCheckedChange = {
                                onUpdateExtendedNotifications(
                                    profile.notificationsEnabled,
                                    profile.dueDebtReminderEnabled,
                                    profile.recurringReminderEnabled,
                                    profile.notificationDigestFrequency,
                                    profile.spendingAlertThresholdRupiah,
                                    it,
                                    profile.nonEssentialSurgeAlertEnabled
                                )
                            }
                        )
                        NotificationToggleRow(
                            title = "Ringkasan Pola Nonpokok",
                            subtitle = "Pemberitahuan netral saat kategori nonpokok meningkat dari periode lalu",
                            checked = profile.nonEssentialSurgeAlertEnabled,
                            enabled = profile.notificationsEnabled,
                            onCheckedChange = {
                                onUpdateExtendedNotifications(
                                    profile.notificationsEnabled,
                                    profile.dueDebtReminderEnabled,
                                    profile.recurringReminderEnabled,
                                    profile.notificationDigestFrequency,
                                    profile.spendingAlertThresholdRupiah,
                                    profile.budgetAlertEnabled,
                                    it
                                )
                            }
                        )
                        NotificationToggleRow(
                            title = "Pengingat Utang Jatuh Tempo",
                            subtitle = "Tampilkan peringatan untuk cicilan mendekati tempo",
                            checked = profile.dueDebtReminderEnabled,
                            enabled = profile.notificationsEnabled,
                            onCheckedChange = {
                                onUpdateExtendedNotifications(
                                    profile.notificationsEnabled,
                                    it,
                                    profile.recurringReminderEnabled,
                                    profile.notificationDigestFrequency,
                                    profile.spendingAlertThresholdRupiah,
                                    profile.budgetAlertEnabled,
                                    profile.nonEssentialSurgeAlertEnabled
                                )
                            }
                        )
                        NotificationToggleRow(
                            title = "Pengingat Transaksi Berulang",
                            subtitle = "Minta persetujuan sebelum mencatat transaksi rutin",
                            checked = profile.recurringReminderEnabled,
                            enabled = profile.notificationsEnabled,
                            onCheckedChange = {
                                onUpdateExtendedNotifications(
                                    profile.notificationsEnabled,
                                    profile.dueDebtReminderEnabled,
                                    it,
                                    profile.notificationDigestFrequency,
                                    profile.spendingAlertThresholdRupiah,
                                    profile.budgetAlertEnabled,
                                    profile.nonEssentialSurgeAlertEnabled
                                )
                            }
                        )

                        if (uiState.spendingAlerts.isNotEmpty()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                            Text(
                                text = "Ringkasan Pengingat Aktif (${uiState.spendingAlerts.size})",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            uiState.spendingAlerts.take(3).forEach { alert ->
                                SoftNeumorphicInset(
                                    modifier = Modifier.fillMaxWidth(),
                                    cornerRadius = 12.dp,
                                    contentPadding = PaddingValues(10.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = "${alert.topicLabel}: ${alert.title}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = alert.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (alert.sourceTransactionIds.isNotEmpty()) {
                                            TextButton(
                                                onClick = { selectedAlertForSources = alert },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Text("Lihat Transaksi Sumber (${alert.sourceTransactionIds.size})")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. Backup, Restore & Export Card
            item {
                SoftNeumorphicCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.Backup, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Cadangan, Pemulihan & Ekspor", style = MaterialTheme.typography.titleMedium)
                        }

                        SoftNeumorphicInset(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 12.dp,
                            contentPadding = PaddingValues(10.dp)
                        ) {
                            Text(
                                text = if (uiState.isOfflineMode) {
                                    "Backup Cloud Otomatis: Tidak aktif di Mode Offline. Gunakan Ekspor Cadangan JSON untuk menyimpan salinan lokal secara manual."
                                } else {
                                    "Backup Cloud Otomatis: Aktif pada Cloud Firestore milik UID Anda (${uiState.currentUserId.take(10)}...). Anda tetap dapat mengekspor cadangan JSON terpisah kapan saja."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            val exportBackupAction = {
                                val stamp = DateUtils.formatShortDate(DateUtils.todayEpochDay()).replace(" ", "_")
                                exportBackupLauncher.launch("teman_budgetin_backup_$stamp.json")
                            }
                            val importBackupAction = {
                                importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            }
                            if (maxWidth < 330.dp) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = exportBackupAction,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("btn_backup_export_json")
                                    ) {
                                        Icon(Icons.Outlined.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Text("Ekspor JSON", modifier = Modifier.padding(start = 6.dp), style = MaterialTheme.typography.labelMedium)
                                    }
                                    OutlinedButton(
                                        onClick = importBackupAction,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("btn_backup_import_json")
                                    ) {
                                        Icon(Icons.Outlined.RestorePage, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Text("Pulihkan JSON", modifier = Modifier.padding(start = 6.dp), style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = exportBackupAction,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("btn_backup_export_json")
                                    ) {
                                        Icon(Icons.Outlined.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Text("Ekspor JSON", modifier = Modifier.padding(start = 6.dp), style = MaterialTheme.typography.labelMedium)
                                    }
                                    OutlinedButton(
                                        onClick = importBackupAction,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("btn_backup_import_json")
                                    ) {
                                        Icon(Icons.Outlined.RestorePage, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Text("Pulihkan JSON", modifier = Modifier.padding(start = 6.dp), style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }

                        SoftNeumorphicCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("btn_profil_open_reports"),
                            cornerRadius = 12.dp,
                            contentPadding = PaddingValues(12.dp),
                            containerColor = finColors.sunkenSurface,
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
                                    Icon(Icons.Outlined.Summarize, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Column {
                                        Text("Ekspor Laporan (CSV, PDF, Excel, Sheets)", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = "Buka halaman Laporan Keuangan lengkap",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null)
                            }
                        }
                    }
                }
            }

            // 6. Security, Password Reset, Sign Out & Delete Account Card
            item {
                SoftNeumorphicCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Keamanan & Pengelolaan Akun", style = MaterialTheme.typography.titleMedium)
                        }

                        if (!uiState.isOfflineMode) {
                            OutlinedButton(
                                onClick = { showPasswordDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("btn_profil_password_security")
                            ) {
                                Icon(Icons.Outlined.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text(
                                    text = if (hasPasswordProvider) "Ubah / Reset Password Akun" else "Info Keamanan Login Tanpa Password",
                                    modifier = Modifier.padding(start = 8.dp)
                                )
                            }

                            OutlinedButton(
                                onClick = { showSignOutDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("btn_profil_sign_out")
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text("Keluar dari Akun", modifier = Modifier.padding(start = 8.dp))
                            }
                        }

                        Button(
                            onClick = {
                                deleteNeedsReauth = false
                                showDeleteAccountDialog = true
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = finColors.expense.copy(alpha = 0.14f),
                                contentColor = finColors.expense
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("btn_profil_delete_account")
                        ) {
                            Icon(Icons.Outlined.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(
                                text = if (uiState.isOfflineMode) "Hapus Profil Offline & Data Lokal" else "Hapus Akun & Data",
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(14.dp)) }
        }
    }
}

@Composable
private fun NotificationToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange
        )
    }
}
