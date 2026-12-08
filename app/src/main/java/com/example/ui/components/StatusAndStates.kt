package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.calculation.DateUtils
import com.example.calculation.RupiahFormatter
import com.example.model.RecurringDueProposal
import com.example.ui.theme.LocalFinanceColors

@Composable
fun CategoryVectorIcon(
    iconKey: String,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp
) {
    val vector: ImageVector = when (iconKey) {
        "shopping_cart" -> Icons.Filled.ShoppingCart
        "bolt" -> Icons.Filled.Bolt
        "directions_car" -> Icons.Filled.DirectionsCar
        "school" -> Icons.Filled.School
        "medical_services" -> Icons.Filled.MedicalServices
        "restaurant" -> Icons.Filled.Restaurant
        "payments" -> Icons.Filled.Payments
        "storefront" -> Icons.Filled.Storefront
        "card_giftcard" -> Icons.Filled.CardGiftcard
        "volunteer_activism" -> Icons.Filled.VolunteerActivism
        "account_balance" -> Icons.Filled.AccountBalance
        "credit_card" -> Icons.Filled.CreditCard
        "savings" -> Icons.Filled.Savings
        "home" -> Icons.Filled.Home
        "pets" -> Icons.Filled.Pets
        "work" -> Icons.Filled.Work
        "local_cafe" -> Icons.Filled.LocalCafe
        else -> Icons.AutoMirrored.Filled.ReceiptLong
    }
    Icon(
        imageVector = vector,
        contentDescription = null,
        tint = tint,
        modifier = modifier.size(size)
    )
}

@Composable
fun DataSourceModePill(
    isDemoMode: Boolean,
    isOfflineMode: Boolean = false,
    isDeviceOnline: Boolean = true,
    isLocalOnlySection: Boolean = false,
    modifier: Modifier = Modifier
) {
    val finColors = LocalFinanceColors.current
    val (bgColor, fgColor, icon, label) = when {
        isDemoMode -> Quadruple(
            finColors.warningContainer,
            finColors.warning,
            Icons.Filled.Science,
            "Mode Demo • Data Contoh"
        )
        isLocalOnlySection -> Quadruple(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            Icons.Filled.PhoneAndroid,
            "Data Lokal Perangkat"
        )
        isOfflineMode -> Quadruple(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            Icons.Filled.PhoneAndroid,
            "Mode Offline (Perangkat)"
        )
        !isDeviceOnline -> Quadruple(
            finColors.warningContainer,
            finColors.warning,
            Icons.Filled.CloudOff,
            "Offline Sementara"
        )
        else -> Quadruple(
            finColors.incomeContainer,
            finColors.income,
            Icons.Filled.CloudDone,
            "Akun Cloud"
        )
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .border(1.dp, fgColor.copy(alpha = 0.4f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 5.dp)
            .testTag("data_source_mode_pill"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = fgColor,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fgColor,
            fontWeight = FontWeight.Bold
        )
    }
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
fun DataModeBanner(
    isDemoMode: Boolean,
    onToggleDemoMode: (Boolean) -> Unit,
    isOfflineMode: Boolean = false,
    isDeviceOnline: Boolean = true,
    isLocalOnlySection: Boolean = false,
    modifier: Modifier = Modifier
) {
    val finColors = LocalFinanceColors.current
    val accentColor = when {
        isDemoMode -> finColors.warning
        isOfflineMode || isLocalOnlySection -> MaterialTheme.colorScheme.onSurfaceVariant
        !isDeviceOnline -> finColors.warning
        else -> finColors.info
    }
    val bgColor = when {
        isDemoMode || !isDeviceOnline -> finColors.warningContainer
        isOfflineMode || isLocalOnlySection -> MaterialTheme.colorScheme.surfaceVariant
        else -> finColors.infoContainer
    }
    val leadingIcon = when {
        isDemoMode -> Icons.Filled.Science
        isLocalOnlySection || isOfflineMode -> Icons.Filled.PhoneAndroid
        !isDeviceOnline -> Icons.Filled.CloudOff
        else -> Icons.Filled.Info
    }
    val message = when {
        isDemoMode ->
            "Mode Demo aktif • Menampilkan data contoh sementara. Tidak mengubah catatan asli Anda."
        isLocalOnlySection ->
            "Data di halaman ini hanya tersimpan di perangkat ini (Room/SQLite) dan tidak dibagikan otomatis."
        isOfflineMode ->
            "Mode Offline aktif • Semua catatan disimpan di perangkat ini tanpa dikirim ke cloud. Tidak terhubung ke bank."
        !isDeviceOnline ->
            "Perangkat sedang offline • Perubahan disimpan di perangkat dan menunggu koneksi internet untuk sinkron."
        else ->
            "Mode Akun Cloud • Data pribadi milik UID Anda tersinkron dengan Cloud Firestore. Tidak terhubung ke bank."
    }

    SoftNeumorphicInset(
        modifier = modifier
            .fillMaxWidth()
            .testTag("data_mode_banner"),
        cornerRadius = 14.dp,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(bgColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            TextButton(
                onClick = { onToggleDemoMode(!isDemoMode) },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("btn_switch_demo_mode")
            ) {
                Text(
                    text = if (isDemoMode) {
                        if (isOfflineMode) "Data Lokal" else "Data Akun"
                    } else {
                        "Mode Demo"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun CloudFeedbackBanner(
    errorMessage: String?,
    statusMessage: String?,
    onDismiss: () -> Unit,
    onRetry: (() -> Unit)? = null,
    retryLabel: String = "Coba Lagi",
    modifier: Modifier = Modifier
) {
    val text = errorMessage ?: statusMessage ?: return
    val isError = errorMessage != null
    val finColors = LocalFinanceColors.current
    val fg = if (isError) finColors.expense else finColors.income
    val icon = if (isError) Icons.Filled.ErrorOutline else Icons.Filled.CheckCircle

    SoftNeumorphicInset(
        modifier = modifier
            .fillMaxWidth()
            .testTag("cloud_feedback_banner"),
        cornerRadius = 14.dp,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f).padding(end = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = if (isError) "Peringatan" else "Berhasil",
                    tint = fg,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodySmall,
                    color = fg
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isError && onRetry != null) {
                    TextButton(
                        onClick = onRetry,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("btn_feedback_retry")
                    ) {
                        Text(retryLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Tutup", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
fun ScreenLoadingIndicator(
    isLoading: Boolean,
    label: String = "Memuat catatan...",
    modifier: Modifier = Modifier
) {
    if (!isLoading) return
    SoftNeumorphicInset(
        modifier = modifier
            .fillMaxWidth()
            .testTag("screen_loading_indicator"),
        cornerRadius = 12.dp,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun RecurringApprovalBannerCard(
    proposals: List<RecurringDueProposal>,
    onApprove: (RecurringDueProposal) -> Unit,
    onSkip: (RecurringDueProposal) -> Unit,
    modifier: Modifier = Modifier
) {
    if (proposals.isEmpty()) return
    val finColors = LocalFinanceColors.current
    val first = proposals.first()
    val freqLabel = first.templateTransaction.recurrenceFrequency?.label ?: "Berulang"

    SoftNeumorphicCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("recurring_approval_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(finColors.infoContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Repeat,
                        contentDescription = null,
                        tint = finColors.info,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Persetujuan Transaksi Berulang (${proposals.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Tidak dicatat otomatis tanpa persetujuan Anda",
                        style = MaterialTheme.typography.labelSmall,
                        color = finColors.info
                    )
                }
            }

            SoftNeumorphicInset(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 12.dp,
                contentPadding = PaddingValues(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "${first.categoryName} • ${RupiahFormatter.format(first.templateTransaction.amountRupiah)}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Jadwal $freqLabel • Jatuh tempo ${DateUtils.formatShortDate(first.dueEpochDay)} • ${first.accountName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (first.templateTransaction.note.isNotBlank()) {
                        Text(
                            text = first.templateTransaction.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { onSkip(first) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("btn_skip_recurring")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Lewati",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
                Button(
                    onClick = { onApprove(first) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1.3f)
                        .height(48.dp)
                        .testTag("btn_approve_recurring")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Setujui & Catat",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    title: String,
    description: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    secondaryActionLabel: String? = null,
    onSecondaryActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    testTag: String = "empty_state_card"
) {
    SoftNeumorphicCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag),
        contentPadding = PaddingValues(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.AccountBalanceWallet,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onActionClick != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onActionClick,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("${testTag}_action")
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
            if (secondaryActionLabel != null && onSecondaryActionClick != null) {
                OutlinedButton(
                    onClick = onSecondaryActionClick,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("${testTag}_secondary_action")
                ) {
                    Text(
                        text = secondaryActionLabel,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
fun DashboardLoadingSkeleton(
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "skeleton_pulse")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.75f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 800),
            repeatMode = RepeatMode.Reverse
        ),
        label = "skeleton_alpha"
    )
    val shimmerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = alpha)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("dashboard_loading_skeleton"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SoftNeumorphicCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .width(160.dp)
                        .height(16.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(shimmerColor)
                )
                Box(
                    modifier = Modifier
                        .width(220.dp)
                        .height(30.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(shimmerColor)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(shimmerColor)
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(shimmerColor)
                    )
                }
            }
        }

        SoftNeumorphicCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(
                    modifier = Modifier
                        .width(200.dp)
                        .height(18.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(shimmerColor)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(120.dp)
                            .clip(CircleShape)
                            .background(shimmerColor)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        repeat(3) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(16.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(shimmerColor)
                            )
                        }
                    }
                }
            }
        }

        SoftNeumorphicCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .width(190.dp)
                        .height(18.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(shimmerColor)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(shimmerColor)
                )
            }
        }
    }
}
