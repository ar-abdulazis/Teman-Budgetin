package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FamilyRestroom
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.PersonRemove
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.calculation.DateUtils
import com.example.calculation.RupiahFormatter
import com.example.model.FamilyGroup
import com.example.model.FamilyInvitation
import com.example.model.FamilyInvitationStatus
import com.example.model.FamilyMemberSummary
import com.example.model.SharedFamilyRecord
import com.example.model.Transaction
import com.example.model.TransactionType
import com.example.ui.components.CloudFeedbackBanner
import com.example.ui.components.DataSourceModePill
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ScreenLoadingIndicator
import com.example.ui.components.SoftNeumorphicCard
import com.example.ui.components.SoftNeumorphicInset
import com.example.ui.components.SyncStatusPill
import com.example.ui.theme.LocalFinanceColors
import com.example.viewmodel.MainUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KeluargaScreen(
    uiState: MainUiState,
    onBack: () -> Unit,
    onSelectFamily: (String) -> Unit,
    onCreateFamily: (String) -> Unit,
    onInviteMember: (FamilyGroup, String) -> Unit,
    onAcceptInvitation: (FamilyInvitation) -> Unit,
    onDeclineInvitation: (String) -> Unit,
    onRevokeMember: (FamilyGroup, String) -> Unit,
    onRevokeInvitation: (String) -> Unit,
    onLeaveFamily: (FamilyGroup) -> Unit,
    onShareTransaction: (FamilyGroup, Transaction) -> Unit,
    onDeleteSharedRecord: (String, String) -> Unit,
    onDismissMessages: () -> Unit,
    onSwitchToAuthScreen: () -> Unit = {},
    onRetrySync: () -> Unit = {},
    onOpenSyncCenter: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val finColors = LocalFinanceColors.current

    var showCreateDialog by remember { mutableStateOf(false) }
    var newFamilyName by remember { mutableStateOf("") }

    var showInviteDialog by remember { mutableStateOf(false) }
    var inviteEmail by remember { mutableStateOf("") }

    var showSharePickerDialog by remember { mutableStateOf(false) }
    var pendingRevokeMember by remember { mutableStateOf<FamilyMemberSummary?>(null) }
    var pendingLeaveFamily by remember { mutableStateOf<FamilyGroup?>(null) }
    var pendingDeleteRecord by remember { mutableStateOf<SharedFamilyRecord?>(null) }

    val activeFamily = uiState.families.firstOrNull { it.id == uiState.selectedFamilyId }
        ?: uiState.families.firstOrNull()
    val pendingIncoming = uiState.incomingInvitations.filter { it.status == FamilyInvitationStatus.PENDING }
    val categoryMap = remember(uiState.categories) { uiState.categories.associateBy { it.id } }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Buat Ruang Keluarga Baru") },
            text = {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .imePadding(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Hanya Anda yang akan tergabung awalnya. Data utang, aset, dan transaksi pribadi Anda tetap privat.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = newFamilyName,
                        onValueChange = { newFamilyName = it },
                        label = { Text("Nama Ruang Keluarga") },
                        placeholder = { Text("Misal: Keluarga Besar") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_family_name")
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newFamilyName.isNotBlank()) {
                            onCreateFamily(newFamilyName.trim())
                            newFamilyName = ""
                            showCreateDialog = false
                        }
                    },
                    enabled = newFamilyName.isNotBlank(),
                    modifier = Modifier.testTag("confirm_create_family")
                ) {
                    Text("Buat Ruang")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Batal") }
            }
        )
    }

    if (showInviteDialog && activeFamily != null) {
        AlertDialog(
            onDismissRequest = { showInviteDialog = false },
            title = { Text("Undang Anggota Keluarga") },
            text = {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .imePadding(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Anggota yang diundang harus masuk dengan akun Google email tersebut dan menerima undangan sebelum akses diberikan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = inviteEmail,
                        onValueChange = { inviteEmail = it },
                        label = { Text("Email Google Anggota") },
                        placeholder = { Text("nama@gmail.com") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_invite_email")
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (inviteEmail.contains("@")) {
                            onInviteMember(activeFamily, inviteEmail.trim())
                            inviteEmail = ""
                            showInviteDialog = false
                        }
                    },
                    enabled = inviteEmail.contains("@"),
                    modifier = Modifier.testTag("confirm_send_invite")
                ) {
                    Text("Kirim Undangan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showInviteDialog = false }) { Text("Batal") }
            }
        )
    }

    if (showSharePickerDialog && activeFamily != null) {
        val shareableTransactions = remember(uiState.transactions) {
            uiState.transactions.filter { !it.isDemoData }.sortedByDescending { it.dateEpochDay }.take(25)
        }
        AlertDialog(
            onDismissRequest = { showSharePickerDialog = false },
            title = { Text("Pilih Transaksi untuk Dibagikan") },
            text = {
                if (shareableTransactions.isEmpty()) {
                    Text(
                        text = "Belum ada transaksi pribadi tersimpan di akun Anda untuk dibagikan (data Mode Demo tidak dapat dibagikan).",
                        style = MaterialTheme.typography.bodySmall
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.height(280.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(shareableTransactions, key = { it.id }) { tx ->
                            val catName = categoryMap[tx.categoryId]?.name ?: "Kategori"
                            SoftNeumorphicInset(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable {
                                        onShareTransaction(activeFamily, tx)
                                        showSharePickerDialog = false
                                    },
                                cornerRadius = 12.dp,
                                contentPadding = PaddingValues(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(catName, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = "${DateUtils.formatShortDate(tx.dateEpochDay)}${if (tx.note.isNotBlank()) " • ${tx.note}" else ""}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = RupiahFormatter.format(tx.amountRupiah),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (tx.type == TransactionType.INCOME) finColors.income else finColors.expense,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSharePickerDialog = false }) { Text("Tutup") }
            }
        )
    }

    if (pendingRevokeMember != null && activeFamily != null) {
        val member = pendingRevokeMember!!
        AlertDialog(
            onDismissRequest = { pendingRevokeMember = null },
            title = { Text("Cabut Akses Anggota?") },
            text = {
                Text("${member.displayName} akan langsung kehilangan akses ke ruang keluarga \"${activeFamily.name}\" dan catatan yang dibagikan.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRevokeMember(activeFamily, member.uid)
                        pendingRevokeMember = null
                    },
                    modifier = Modifier.testTag("confirm_revoke_member")
                ) {
                    Text("Cabut Akses", color = finColors.expense, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRevokeMember = null }) { Text("Batal") }
            }
        )
    }

    if (pendingLeaveFamily != null) {
        val fam = pendingLeaveFamily!!
        AlertDialog(
            onDismissRequest = { pendingLeaveFamily = null },
            title = { Text("Keluar dari Ruang Keluarga?") },
            text = {
                Text("Anda tidak lagi dapat melihat catatan bersama di \"${fam.name}\" kecuali diundang kembali.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onLeaveFamily(fam)
                        pendingLeaveFamily = null
                    }
                ) {
                    Text("Keluar", color = finColors.expense, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingLeaveFamily = null }) { Text("Batal") }
            }
        )
    }

    if (pendingDeleteRecord != null) {
        val rec = pendingDeleteRecord!!
        AlertDialog(
            onDismissRequest = { pendingDeleteRecord = null },
            title = { Text("Hapus dari Ruang Keluarga?") },
            text = {
                Text("Catatan \"${rec.categoryName}\" (${RupiahFormatter.format(rec.amountRupiah)}) akan dihapus dari ruang bersama. Catatan pribadi asli Anda tidak ikut terhapus.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteSharedRecord(rec.familyId, rec.id)
                        pendingDeleteRecord = null
                    }
                ) {
                    Text("Hapus", color = finColors.expense, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteRecord = null }) { Text("Batal") }
            }
        )
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .testTag("keluarga_screen_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("btn_back_keluarga")
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Kembali")
                        }
                        Column {
                            FlowRow(
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Ruang Keluarga",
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
                                text = "Berbagi selektif antar akun yang telah menerima undangan",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (!uiState.isOfflineMode) {
                        Button(
                            onClick = { showCreateDialog = true },
                            enabled = uiState.isDeviceOnline,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("btn_create_family")
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("Buat", modifier = Modifier.padding(start = 4.dp))
                        }
                    }
                }
            }

            // Privacy separation banner
            item {
                SoftNeumorphicInset(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 14.dp,
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = finColors.info,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Data pribadi & data keluarga dipisahkan. Utang, aset, anggaran pribadi, dan transaksi Anda TIDAK PERNAH dibagikan secara otomatis. Hanya catatan yang Anda pilih secara eksplisit yang masuk ke ruang keluarga.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            item {
                ScreenLoadingIndicator(
                    isLoading = uiState.isLoading,
                    label = "Memuat data ruang keluarga..."
                )
            }

            if (!uiState.isOfflineMode && !uiState.isDeviceOnline) {
                item {
                    SoftNeumorphicInset(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 12.dp,
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Text(
                            text = "Perangkat sedang offline. Tindakan undangan, cabut akses, dan berbagi ke ruang keluarga memerlukan koneksi internet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = finColors.warning
                        )
                    }
                }
            }

            if (uiState.cloudErrorMessage != null || uiState.cloudStatusMessage != null) {
                item {
                    CloudFeedbackBanner(
                        errorMessage = uiState.cloudErrorMessage,
                        statusMessage = uiState.cloudStatusMessage,
                        onDismiss = onDismissMessages,
                        onRetry = if (!uiState.isOfflineMode) onRetrySync else null
                    )
                }
            }

            // Incoming Invitations requiring acceptance before access
            if (pendingIncoming.isNotEmpty()) {
                item {
                    SoftNeumorphicCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Outlined.MailOutline, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = "Undangan Keluarga Masuk (${pendingIncoming.size})",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }

                            pendingIncoming.forEach { inv ->
                                SoftNeumorphicInset(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("incoming_invite_${inv.id}"),
                                    cornerRadius = 12.dp,
                                    contentPadding = PaddingValues(12.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = inv.familyName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Diundang oleh ${inv.inviterName} • Akses baru aktif setelah Anda menyetujui.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = { onDeclineInvitation(inv.id) },
                                                enabled = uiState.isDeviceOnline,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("btn_decline_invite_${inv.id}")
                                            ) {
                                                Icon(Icons.Outlined.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Text("Tolak", modifier = Modifier.padding(start = 4.dp))
                                            }
                                            Button(
                                                onClick = { onAcceptInvitation(inv) },
                                                enabled = uiState.isDeviceOnline,
                                                modifier = Modifier
                                                    .weight(1.3f)
                                                    .height(48.dp)
                                                    .testTag("btn_accept_invite_${inv.id}")
                                            ) {
                                                Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Text("Terima Undangan", modifier = Modifier.padding(start = 4.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (uiState.isOfflineMode) {
                item {
                    EmptyStateCard(
                        title = "Ruang Keluarga Memerlukan Akun Cloud",
                        description = "Anda sedang menggunakan Profil Offline Lokal. Masuk dengan akun Google untuk membuat ruang keluarga, mengirim undangan, atau menerima undangan dari anggota lain.",
                        actionLabel = "Masuk / Daftar Akun",
                        onActionClick = onSwitchToAuthScreen,
                        testTag = "keluarga_offline_state"
                    )
                }
            } else if (uiState.families.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "Belum Ada Ruang Keluarga",
                        description = if (uiState.isDeviceOnline) {
                            "Buat ruang keluarga baru untuk mengundang anggota keluarga melalui email Google, atau tunggu undangan dari anggota lain."
                        } else {
                            "Perangkat sedang offline. Sambungkan internet untuk membuat ruang keluarga baru atau memeriksa undangan."
                        },
                        actionLabel = if (uiState.isDeviceOnline) "Buat Ruang Keluarga" else null,
                        onActionClick = if (uiState.isDeviceOnline) { { showCreateDialog = true } } else null,
                        testTag = "keluarga_empty_state"
                    )
                }
            } else {
                if (uiState.families.size > 1) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            uiState.families.forEach { fam ->
                                val selected = fam.id == activeFamily?.id
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) MaterialTheme.colorScheme.primary else finColors.sunkenSurface)
                                        .border(
                                            1.dp,
                                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable { onSelectFamily(fam.id) }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = fam.name,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                activeFamily?.let { fam ->
                    val isOwner = fam.ownerId == uiState.currentUserId
                    val pendingSentForFamily = uiState.sentInvitations.filter {
                        it.familyId == fam.id && it.status == FamilyInvitationStatus.PENDING
                    }

                    item {
                        SoftNeumorphicCard(modifier = Modifier.fillMaxWidth()) {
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
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Outlined.FamilyRestroom, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        }
                                        Column {
                                            Text(fam.name, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                text = "${fam.members.size} anggota aktif • ${if (isOwner) "Anda Pemilik" else "Anggota"}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    if (isOwner) {
                                        OutlinedButton(
                                            onClick = { showInviteDialog = true },
                                            enabled = uiState.isDeviceOnline,
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("btn_open_invite_dialog")
                                        ) {
                                            Icon(Icons.Outlined.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Text("Undang", modifier = Modifier.padding(start = 6.dp))
                                        }
                                    } else {
                                        OutlinedButton(
                                            onClick = { pendingLeaveFamily = fam },
                                            enabled = uiState.isDeviceOnline,
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Icon(Icons.AutoMirrored.Outlined.ExitToApp, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Text("Keluar", modifier = Modifier.padding(start = 6.dp))
                                        }
                                    }
                                }

                                // Member list with revocation control
                                fam.members.forEach { member ->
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
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = member.displayName + if (member.uid == uiState.currentUserId) " (Anda)" else "",
                                                    style = MaterialTheme.typography.titleSmall
                                                )
                                                Text(
                                                    text = if (member.uid == fam.ownerId) "Pemilik ruang keluarga" else "Anggota (diundang & diterima)",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            if (isOwner && member.uid != fam.ownerId) {
                                                IconButton(
                                                    onClick = { pendingRevokeMember = member },
                                                    modifier = Modifier
                                                        .size(48.dp)
                                                        .testTag("btn_revoke_member_${member.uid}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.PersonRemove,
                                                        contentDescription = "Cabut akses ${member.displayName}",
                                                        tint = finColors.expense
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                if (pendingSentForFamily.isNotEmpty()) {
                                    Text(
                                        text = "Undangan Menunggu Konfirmasi",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    pendingSentForFamily.forEach { sent ->
                                        SoftNeumorphicInset(
                                            modifier = Modifier.fillMaxWidth(),
                                            cornerRadius = 12.dp,
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(sent.inviteeEmail, style = MaterialTheme.typography.bodyMedium)
                                                    Text(
                                                        text = sent.status.label,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = finColors.warning
                                                    )
                                                }
                                                TextButton(
                                                    onClick = { onRevokeInvitation(sent.id) },
                                                    modifier = Modifier
                                                        .heightIn(min = 48.dp)
                                                        .testTag("btn_revoke_invite_${sent.id}")
                                                ) {
                                                    Text("Cabut", color = finColors.expense)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Shared family records section
                    item {
                        SoftNeumorphicCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Catatan Bersama (${uiState.sharedFamilyRecords.size})",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = "Hanya transaksi yang dipilih secara manual",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Button(
                                        onClick = { showSharePickerDialog = true },
                                        enabled = uiState.isDeviceOnline,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("btn_share_transaction_picker")
                                    ) {
                                        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Text("Bagikan", modifier = Modifier.padding(start = 6.dp))
                                    }
                                }

                                if (uiState.sharedFamilyRecords.isEmpty()) {
                                    Text(
                                        text = "Belum ada catatan yang dibagikan di ruang keluarga ini.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    uiState.sharedFamilyRecords.forEach { rec ->
                                        val isIncome = rec.type == TransactionType.INCOME
                                        val canDelete = rec.ownerId == uiState.currentUserId || fam.ownerId == uiState.currentUserId
                                        SoftNeumorphicInset(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("shared_record_${rec.id}"),
                                            cornerRadius = 12.dp,
                                            contentPadding = PaddingValues(12.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(rec.categoryName, style = MaterialTheme.typography.titleSmall)
                                                    if (rec.note.isNotBlank()) {
                                                        Text(
                                                            text = rec.note,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                    Text(
                                                        text = "Dibagikan oleh ${rec.ownerName} • ${DateUtils.formatShortDate(rec.dateEpochDay)}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        text = RupiahFormatter.format(
                                                            if (isIncome) rec.amountRupiah else -rec.amountRupiah,
                                                            includeSign = true
                                                        ),
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isIncome) finColors.income else finColors.expense
                                                    )
                                                    if (canDelete) {
                                                        IconButton(
                                                            onClick = { pendingDeleteRecord = rec },
                                                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Outlined.DeleteOutline,
                                                                contentDescription = "Hapus dari catatan bersama",
                                                                modifier = Modifier.size(18.dp)
                                                            )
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
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}
