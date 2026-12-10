package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.data.local.AppPreferences
import com.example.data.remote.EmailAndAccountAuthHelper
import com.example.data.remote.EmailLinkResult
import com.example.data.remote.UsernameAuthPolicy
import com.example.data.remote.onGoogleSignInClicked
import com.example.ui.components.SoftNeumorphicCard
import com.example.ui.components.SoftNeumorphicInset
import com.example.ui.theme.LocalFinanceColors
import kotlinx.coroutines.launch

private enum class AuthStep {
    LANDING,
    LOGIN_USERNAME,
    REGISTER_USERNAME,
    EMAIL_LINK
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuthScreen(
    isCheckingAutoSignIn: Boolean,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onAuthSuccess: () -> Unit,
    onUseOfflineMode: () -> Unit = {},
    incomingEmailLink: String? = null,
    onConsumeIncomingEmailLink: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val appPreferences = remember(context) { AppPreferences(context) }
    val finColors = LocalFinanceColors.current

    var step by remember { mutableStateOf(if (!incomingEmailLink.isNullOrBlank()) AuthStep.EMAIL_LINK else AuthStep.LANDING) }
    var isSigningIn by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }

    // Email link states
    var linkEmail by remember { mutableStateOf(appPreferences.getPendingEmailForLink().orEmpty()) }
    var manualLinkInput by remember { mutableStateOf(incomingEmailLink.orEmpty()) }
    var showPasteLinkField by remember { mutableStateOf(!incomingEmailLink.isNullOrBlank()) }
    var collisionDialogMessage by remember { mutableStateOf<String?>(null) }

    // Username Login / Register states (never persisted locally)
    var usernameInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var confirmPasswordInput by remember { mutableStateOf("") }
    var recoveryEmailInput by remember { mutableStateOf("") }
    var acceptedPolicies by remember { mutableStateOf(false) }
    var showPassword by remember { mutableStateOf(false) }
    var showPolicyDialog by remember { mutableStateOf(false) }
    var showNoRecoveryWarnDialog by remember { mutableStateOf(false) }
    var showUsernameBackendStatus by remember { mutableStateOf(false) }
    var showRecoveryInfoDialog by remember { mutableStateOf(false) }

    LaunchedEffect(incomingEmailLink) {
        if (!incomingEmailLink.isNullOrBlank()) {
            step = AuthStep.EMAIL_LINK
            manualLinkInput = incomingEmailLink
            showPasteLinkField = true
            val savedEmail = appPreferences.getPendingEmailForLink().orEmpty()
            if (savedEmail.isNotBlank()) {
                linkEmail = savedEmail
                isSigningIn = true
                when (val res = EmailAndAccountAuthHelper.completeEmailLinkSignInOrLink(savedEmail, incomingEmailLink, appPreferences)) {
                    is EmailLinkResult.SignedIn -> {
                        isSigningIn = false
                        onConsumeIncomingEmailLink()
                        onAuthSuccess()
                    }
                    is EmailLinkResult.Linked -> {
                        isSigningIn = false
                        onConsumeIncomingEmailLink()
                        onAuthSuccess()
                    }
                    is EmailLinkResult.CollisionRequiresManualLinking -> {
                        isSigningIn = false
                        collisionDialogMessage = res.message
                        onConsumeIncomingEmailLink()
                    }
                    is EmailLinkResult.Error -> {
                        isSigningIn = false
                        errorMessage = res.message
                        onConsumeIncomingEmailLink()
                    }
                    is EmailLinkResult.Sent -> Unit
                }
            } else {
                infoMessage = "Tautan masuk diterima. Masukkan alamat email tujuan tautan untuk menyelesaikan proses masuk."
            }
        }
    }

    if (step != AuthStep.LANDING) {
        BackHandler {
            errorMessage = null
            infoMessage = null
            showUsernameBackendStatus = false
            step = AuthStep.LANDING
        }
    }

    if (collisionDialogMessage != null) {
        AlertDialog(
            onDismissRequest = { collisionDialogMessage = null },
            title = { Text("Penghubungan Akun Diperlukan") },
            text = { Text(collisionDialogMessage!!) },
            confirmButton = {
                TextButton(onClick = { collisionDialogMessage = null }) {
                    Text("Mengerti")
                }
            }
        )
    }

    if (showPolicyDialog) {
        AlertDialog(
            onDismissRequest = { showPolicyDialog = false },
            title = { Text("Kebijakan Privasi & Ketentuan") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("• Data keuangan pribadi diisolasi per UID pengguna atau Profil Lokal di perangkat.", style = MaterialTheme.typography.bodySmall)
                    Text("• Kata sandi tidak pernah disimpan di Room/SQLite, Firestore, SharedPreferences, atau log.", style = MaterialTheme.typography.bodySmall)
                    Text("• Login username memerlukan backend token kustom aman yang menerapkan pembatasan percobaan login (rate-limit).", style = MaterialTheme.typography.bodySmall)
                    Text("• Anda dapat menggunakan Mode Offline sepenuhnya atau mengekspor cadangan kapan saja.", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = { showPolicyDialog = false }) {
                    Text("Tutup")
                }
            }
        )
    }

    if (showRecoveryInfoDialog) {
        AlertDialog(
            onDismissRequest = { showRecoveryInfoDialog = false },
            title = { Text("Pemulihan Akun Username") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Tautan pemulihan akun username hanya dikirim ke alamat email terverifikasi yang ditautkan saat pendaftaran, melalui backend autentikasi kustom.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "Untuk melindungi privasi akun, sistem tidak menampilkan apakah suatu username atau email terdaftar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showRecoveryInfoDialog = false }) {
                    Text("Mengerti")
                }
            }
        )
    }

    if (showNoRecoveryWarnDialog) {
        AlertDialog(
            onDismissRequest = { showNoRecoveryWarnDialog = false },
            title = { Text("Pemulihan Akun Tidak Tersedia") },
            text = {
                Text(
                    "Anda belum mengisi email pemulihan yang dapat diverifikasi. Jika lupa password di kemudian hari, pemulihan akun username mungkin tidak tersedia. Lanjutkan pemeriksaan pendaftaran?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showNoRecoveryWarnDialog = false
                        showUsernameBackendStatus = true
                        infoMessage = "Menunggu konfigurasi server autentikasi Custom Token untuk menyelesaikan pendaftaran."
                    }
                ) {
                    Text("Lanjutkan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNoRecoveryWarnDialog = false }) {
                    Text("Isi Email Dulu")
                }
            }
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (step == AuthStep.LANDING) Arrangement.End else Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (step != AuthStep.LANDING) {
                        IconButton(
                            onClick = {
                                errorMessage = null
                                infoMessage = null
                                showUsernameBackendStatus = false
                                step = AuthStep.LANDING
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("btn_auth_back")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Kembali ke layar awal autentikasi"
                            )
                        }
                    }
                    IconButton(
                        onClick = onToggleTheme,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("auth_toggle_theme")
                    ) {
                        Icon(
                            imageVector = if (isDarkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                            contentDescription = "Ubah tema terang atau gelap"
                        )
                    }
                }

                if (errorMessage != null) {
                    SoftNeumorphicInset(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_error_banner"),
                        cornerRadius = 14.dp,
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Text(
                            text = errorMessage!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = finColors.expense
                        )
                    }
                }

                if (infoMessage != null) {
                    SoftNeumorphicInset(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_info_banner"),
                        cornerRadius = 14.dp,
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Text(
                            text = infoMessage!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                when (step) {
                    AuthStep.LANDING -> {
                        Spacer(modifier = Modifier.height(2.dp))
                        Box(
                            modifier = Modifier
                                .size(74.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AccountBalanceWallet,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Teman Budgetin",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Catat pemasukan, pengeluaran, anggaran, utang, dan tujuan keluarga secara aman.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }

                        SoftNeumorphicCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = {
                                        errorMessage = null
                                        infoMessage = null
                                        isSigningIn = true
                                        onGoogleSignInClicked(
                                            context = context,
                                            credentialManager = credentialManager,
                                            onAuthSuccess = {
                                                appPreferences.setOfflineSessionActive(false)
                                                isSigningIn = false
                                                onAuthSuccess()
                                            },
                                            onAuthError = { msg ->
                                                isSigningIn = false
                                                errorMessage = msg
                                            },
                                            scope = scope,
                                            onAuthCancelled = { isSigningIn = false }
                                        )
                                    },
                                    enabled = !isSigningIn && !isCheckingAutoSignIn,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                        .testTag("btn_google_sign_in")
                                ) {
                                    if (isSigningIn || isCheckingAutoSignIn) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            strokeWidth = 2.dp
                                        )
                                        Text(
                                            text = if (isCheckingAutoSignIn) "Memeriksa sesi..." else "Memproses Google...",
                                            modifier = Modifier.padding(start = 10.dp)
                                        )
                                    } else {
                                        Icon(Icons.AutoMirrored.Outlined.Login, contentDescription = null, modifier = Modifier.size(20.dp))
                                        Text(
                                            text = "Lanjutkan dengan Google",
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(start = 8.dp)
                                        )
                                    }
                                }

                                OutlinedButton(
                                    onClick = {
                                        errorMessage = null
                                        infoMessage = null
                                        step = AuthStep.EMAIL_LINK
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 50.dp)
                                        .testTag("btn_auth_open_email_link")
                                ) {
                                    Icon(Icons.Outlined.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Text("Masuk lewat tautan email", modifier = Modifier.padding(start = 8.dp))
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            errorMessage = null
                                            infoMessage = null
                                            showUsernameBackendStatus = false
                                            step = AuthStep.LOGIN_USERNAME
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 50.dp)
                                            .testTag("btn_auth_open_login")
                                    ) {
                                        Icon(Icons.Outlined.Person, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Text("Masuk", modifier = Modifier.padding(start = 6.dp))
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            errorMessage = null
                                            infoMessage = null
                                            showUsernameBackendStatus = false
                                            step = AuthStep.REGISTER_USERNAME
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 50.dp)
                                            .testTag("btn_auth_open_register")
                                    ) {
                                        Icon(Icons.Outlined.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Text("Daftar", modifier = Modifier.padding(start = 6.dp))
                                    }
                                }

                                Button(
                                    onClick = onUseOfflineMode,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 50.dp)
                                        .testTag("btn_auth_offline_mode")
                                ) {
                                    Icon(Icons.Outlined.CloudOff, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = "Gunakan aplikasi offline tanpa akun",
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(start = 8.dp)
                                    )
                                }
                            }
                        }

                        SoftNeumorphicInset(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 14.dp,
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(Icons.Outlined.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Data offline disimpan lokal di perangkat (Profil Lokal) dan dapat digabungkan kapan saja saat Anda masuk ke akun cloud. Kata sandi tidak pernah disimpan di perangkat.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    AuthStep.LOGIN_USERNAME -> {
                        val normalized = UsernameAuthPolicy.normalizeUsername(usernameInput)
                        Text("Masuk dengan Username", style = MaterialTheme.typography.headlineSmall)
                        SoftNeumorphicCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                ServerPendingNoticeCard()

                                OutlinedTextField(
                                    value = usernameInput,
                                    onValueChange = { usernameInput = it },
                                    label = { Text("Username") },
                                    placeholder = { Text("contoh: budi.santoso") },
                                    singleLine = true,
                                    supportingText = {
                                        Text("Dinormalisasi huruf kecil: @${normalized.ifBlank { "-" }}")
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("input_login_username")
                                )

                                OutlinedTextField(
                                    value = passwordInput,
                                    onValueChange = { passwordInput = it },
                                    label = { Text("Password") },
                                    singleLine = true,
                                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                    trailingIcon = {
                                        IconButton(
                                            onClick = { showPassword = !showPassword },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                                contentDescription = "Tampilkan atau sembunyikan password"
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("input_login_password")
                                )

                                Button(
                                    onClick = {
                                        errorMessage = null
                                        val userErr = UsernameAuthPolicy.validateUsername(usernameInput)
                                        if (userErr != null) {
                                            errorMessage = userErr
                                            return@Button
                                        }
                                        if (passwordInput.isBlank()) {
                                            errorMessage = "Masukkan password Anda."
                                            return@Button
                                        }
                                        showUsernameBackendStatus = true
                                        infoMessage = "Status: Menunggu konfigurasi server autentikasi Custom Token."
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 50.dp)
                                        .testTag("btn_submit_username_login")
                                ) {
                                    Text("Masuk dengan Username")
                                }

                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    TextButton(
                                        onClick = { showRecoveryInfoDialog = true },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("Lupa password?")
                                    }
                                    TextButton(
                                        onClick = {
                                            errorMessage = null
                                            infoMessage = null
                                            step = AuthStep.REGISTER_USERNAME
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("Belum punya akun? Daftar")
                                    }
                                }
                            }
                        }

                        if (showUsernameBackendStatus) {
                            UsernameBackendRequirementDetailCard()
                        }
                    }

                    AuthStep.REGISTER_USERNAME -> {
                        val normalized = UsernameAuthPolicy.normalizeUsername(usernameInput)
                        Text("Daftar Username Baru", style = MaterialTheme.typography.headlineSmall)
                        SoftNeumorphicCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                ServerPendingNoticeCard()

                                OutlinedTextField(
                                    value = usernameInput,
                                    onValueChange = { usernameInput = it },
                                    label = { Text("Username unik") },
                                    placeholder = { Text("huruf kecil, angka, . atau _") },
                                    singleLine = true,
                                    supportingText = {
                                        Text("ID ternormalisasi: @${normalized.ifBlank { "-" }} (tidak membedakan huruf besar/kecil)")
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("input_reg_username")
                                )

                                OutlinedTextField(
                                    value = passwordInput,
                                    onValueChange = { passwordInput = it },
                                    label = { Text("Password (min. 8 karakter, huruf & angka)") },
                                    singleLine = true,
                                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                    trailingIcon = {
                                        IconButton(
                                            onClick = { showPassword = !showPassword },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                                contentDescription = "Tampilkan atau sembunyikan password"
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("input_reg_password")
                                )

                                OutlinedTextField(
                                    value = confirmPasswordInput,
                                    onValueChange = { confirmPasswordInput = it },
                                    label = { Text("Konfirmasi Password") },
                                    singleLine = true,
                                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("input_reg_confirm_password")
                                )

                                OutlinedTextField(
                                    value = recoveryEmailInput,
                                    onValueChange = { recoveryEmailInput = it },
                                    label = { Text("Email pemulihan") },
                                    placeholder = { Text("nama@email.com") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("input_reg_recovery_email")
                                )

                                if (recoveryEmailInput.isBlank()) {
                                    SoftNeumorphicInset(
                                        modifier = Modifier.fillMaxWidth(),
                                        cornerRadius = 12.dp,
                                        contentPadding = PaddingValues(10.dp)
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = finColors.warning, modifier = Modifier.size(18.dp))
                                            Text(
                                                text = "Tanpa email pemulihan yang terverifikasi, pemulihan akun mungkin tidak tersedia bila Anda lupa password.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = finColors.warning
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = acceptedPolicies,
                                        onCheckedChange = { acceptedPolicies = it },
                                        modifier = Modifier.testTag("chk_reg_policy")
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Saya menyetujui Kebijakan Privasi & Ketentuan Penggunaan",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        TextButton(
                                            onClick = { showPolicyDialog = true },
                                            contentPadding = PaddingValues(horizontal = 4.dp),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text("Baca Kebijakan & Ketentuan", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }

                                Button(
                                    onClick = {
                                        errorMessage = null
                                        val uErr = UsernameAuthPolicy.validateUsername(usernameInput)
                                        val pErr = UsernameAuthPolicy.validatePassword(passwordInput)
                                        val eErr = UsernameAuthPolicy.validateRecoveryEmail(recoveryEmailInput)
                                        when {
                                            uErr != null -> errorMessage = uErr
                                            pErr != null -> errorMessage = pErr
                                            passwordInput != confirmPasswordInput ->
                                                errorMessage = "Konfirmasi password tidak cocok."
                                            eErr != null -> errorMessage = eErr
                                            !acceptedPolicies ->
                                                errorMessage = "Setujui kebijakan privasi dan ketentuan penggunaan terlebih dahulu."
                                            recoveryEmailInput.isBlank() -> showNoRecoveryWarnDialog = true
                                            else -> {
                                                showUsernameBackendStatus = true
                                                infoMessage = "Validasi formulir lengkap. Status: Menunggu konfigurasi server autentikasi Custom Token."
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("btn_submit_username_register")
                                ) {
                                    Text("Daftar Akun Username")
                                }
                            }
                        }

                        if (showUsernameBackendStatus) {
                            UsernameBackendRequirementDetailCard()
                        }
                    }

                    AuthStep.EMAIL_LINK -> {
                        Text("Masuk Lewat Tautan Email", style = MaterialTheme.typography.headlineSmall)
                        SoftNeumorphicCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = "Masuk tanpa kata sandi dengan tautan sekali pakai yang dikirim ke email Anda.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                OutlinedTextField(
                                    value = linkEmail,
                                    onValueChange = { linkEmail = it },
                                    label = { Text("Alamat Email") },
                                    placeholder = { Text("nama@email.com") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("input_email_link_address")
                                )

                                Button(
                                    onClick = {
                                        errorMessage = null
                                        infoMessage = null
                                        isSigningIn = true
                                        scope.launch {
                                            when (val res = EmailAndAccountAuthHelper.sendSignInEmailLink(context, linkEmail, appPreferences)) {
                                                is EmailLinkResult.Sent -> {
                                                    isSigningIn = false
                                                    infoMessage = "Tautan masuk dikirim ke ${res.targetEmail}. Buka tautan tersebut dari email di perangkat ini untuk masuk."
                                                    showPasteLinkField = true
                                                }
                                                is EmailLinkResult.Error -> {
                                                    isSigningIn = false
                                                    errorMessage = res.message
                                                }
                                                else -> isSigningIn = false
                                            }
                                        }
                                    },
                                    enabled = !isSigningIn,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("btn_send_email_link")
                                ) {
                                    Text(if (isSigningIn) "Mengirim tautan..." else "Kirim Tautan Masuk ke Email")
                                }

                                TextButton(
                                    onClick = { showPasteLinkField = !showPasteLinkField },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("btn_toggle_paste_email_link")
                                ) {
                                    Text(if (showPasteLinkField) "Sembunyikan kolom tempel tautan" else "Sudah punya tautan? Tempel di sini")
                                }

                                if (showPasteLinkField) {
                                    OutlinedTextField(
                                        value = manualLinkInput,
                                        onValueChange = { manualLinkInput = it },
                                        label = { Text("Tautan Masuk dari Email") },
                                        placeholder = { Text("https://...") },
                                        maxLines = 3,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("input_manual_email_link")
                                    )

                                    OutlinedButton(
                                        onClick = {
                                            errorMessage = null
                                            infoMessage = null
                                            isSigningIn = true
                                            scope.launch {
                                                when (val res = EmailAndAccountAuthHelper.completeEmailLinkSignInOrLink(linkEmail, manualLinkInput, appPreferences)) {
                                                    is EmailLinkResult.SignedIn -> {
                                                        isSigningIn = false
                                                        onAuthSuccess()
                                                    }
                                                    is EmailLinkResult.Linked -> {
                                                        isSigningIn = false
                                                        onAuthSuccess()
                                                    }
                                                    is EmailLinkResult.CollisionRequiresManualLinking -> {
                                                        isSigningIn = false
                                                        collisionDialogMessage = res.message
                                                    }
                                                    is EmailLinkResult.Error -> {
                                                        isSigningIn = false
                                                        errorMessage = res.message
                                                    }
                                                    is EmailLinkResult.Sent -> isSigningIn = false
                                                }
                                            }
                                        },
                                        enabled = !isSigningIn && manualLinkInput.isNotBlank(),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("btn_verify_email_link")
                                    ) {
                                        Text("Verifikasi & Masuk Sekarang")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ServerPendingNoticeCard() {
    val finColors = LocalFinanceColors.current
    SoftNeumorphicInset(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("username_server_pending_banner"),
        cornerRadius = 12.dp,
        contentPadding = PaddingValues(10.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(Icons.Outlined.Info, contentDescription = null, tint = finColors.warning, modifier = Modifier.size(18.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Status: Menunggu konfigurasi server",
                    style = MaterialTheme.typography.labelLarge,
                    color = finColors.warning
                )
                Text(
                    text = "Login username memerlukan backend Firebase Custom Token. Untuk langsung masuk dan sinkronisasi cloud, gunakan Lanjutkan dengan Google atau Masuk lewat tautan email.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun UsernameBackendRequirementDetailCard() {
    SoftNeumorphicCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Kebutuhan Backend Autentikasi Username",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = UsernameAuthPolicy.BACKEND_REQUIREMENTS_SUMMARY,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
