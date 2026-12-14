package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.SyncProblem
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.calculation.RupiahFormatter
import com.example.model.InsufficientFundsDetails
import com.example.model.WalletBalanceBlockReason
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.TabularAmountSmall

@Composable
fun InsufficientFundsDialog(
    details: InsufficientFundsDetails,
    onDismiss: () -> Unit,
    onSelectAlternativeWallet: (String) -> Unit,
    onTransferFunds: (String) -> Unit,
    onEditAmount: () -> Unit,
    onOpenSyncCenter: () -> Unit
) {
    val finColors = LocalFinanceColors.current
    var showAlternativePicker by remember(details) { mutableStateOf(false) }

    val isConflict = details.blockReason == WalletBalanceBlockReason.SYNC_CONFLICT_UNVERIFIED
    val isLegacyNegative = details.blockReason == WalletBalanceBlockReason.LEGACY_NEGATIVE_BALANCE

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("dialog_insufficient_funds"),
        icon = {
            Icon(
                imageVector = if (isConflict) Icons.Outlined.SyncProblem else Icons.Outlined.WarningAmber,
                contentDescription = null,
                tint = finColors.warning,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Text(
                text = when (details.blockReason) {
                    WalletBalanceBlockReason.SYNC_CONFLICT_UNVERIFIED -> "Konflik Sinkronisasi Dompet"
                    WalletBalanceBlockReason.LEGACY_NEGATIVE_BALANCE -> "Saldo Dompet Perlu Ditinjau"
                    WalletBalanceBlockReason.INSUFFICIENT_FUNDS -> "Saldo Dompet Tidak Cukup"
                },
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = details.actionTitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )

                SoftNeumorphicInset(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Dompet sumber",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = details.walletName,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Saldo tersedia saat ini",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = RupiahFormatter.format(details.availableBalanceRupiah),
                                style = TabularAmountSmall,
                                color = if (details.availableBalanceRupiah >= 0L) MaterialTheme.colorScheme.onSurface else finColors.expense,
                                modifier = Modifier.testTag("insufficient_funds_available")
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (details.feeAmountRupiah > 0L) "Total dibutuhkan (+ biaya)" else "Nominal dibutuhkan",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = RupiahFormatter.format(details.totalRequiredRupiah),
                                style = TabularAmountSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.testTag("insufficient_funds_required")
                            )
                        }
                        if (details.feeAmountRupiah > 0L) {
                            Text(
                                text = "Rincian: ${RupiahFormatter.format(details.principalAmountRupiah)} + biaya ${RupiahFormatter.format(details.feeAmountRupiah)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Kekurangan dana",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = finColors.expense
                            )
                            Text(
                                text = RupiahFormatter.format(details.shortfallRupiah),
                                style = TabularAmountSmall,
                                color = finColors.expense,
                                modifier = Modifier.testTag("insufficient_funds_shortfall")
                            )
                        }
                    }
                }

                if (isConflict) {
                    Text(
                        text = details.conflictMessage ?: "Terdapat konflik sinkronisasi yang memengaruhi saldo dompet ini. Selesaikan konflik terlebih dahulu agar saldo terverifikasi.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                } else if (isLegacyNegative) {
                    Text(
                        text = "Dompet ini memiliki saldo negatif tercatat sebelumnya sehingga ditandai Perlu ditinjau. Transaksi lama tetap utuh, namun transaksi keluar baru diblokir hingga saldo mencukupi atau direkonsiliasi.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                } else {
                    Text(
                        text = "Transaksi tidak disimpan dan saldo dompet tidak diubah. Anda dapat memilih opsi di bawah ini:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (!isConflict) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (details.alternativeWallets.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { showAlternativePicker = !showAlternativePicker },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("btn_insufficient_choose_other_wallet")
                            ) {
                                Icon(Icons.Outlined.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Pilih dompet lain (${details.alternativeWallets.size})",
                                    modifier = Modifier.padding(start = 8.dp)
                                )
                            }

                            AnimatedVisibility(visible = showAlternativePicker) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    details.alternativeWallets.forEach { alt ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(finColors.sunkenSurface)
                                                .border(
                                                    width = 1.dp,
                                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                                                    shape = RoundedCornerShape(10.dp)
                                                )
                                                .clickable { onSelectAlternativeWallet(alt.wallet.id) }
                                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                                .testTag("alternative_wallet_option_${alt.wallet.id}"),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = alt.wallet.name,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = RupiahFormatter.format(alt.spendableBalanceRupiah),
                                                style = TabularAmountSmall,
                                                color = finColors.income
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (details.canTransferFunds) {
                            OutlinedButton(
                                onClick = { onTransferFunds(details.walletId) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("btn_insufficient_transfer_funds")
                            ) {
                                Icon(Icons.Outlined.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text("Pindahkan dana", modifier = Modifier.padding(start = 8.dp))
                            }
                        }

                        OutlinedButton(
                            onClick = onEditAmount,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("btn_insufficient_edit_amount")
                        ) {
                            Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("Ubah nominal", modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                } else {
                    Button(
                        onClick = onOpenSyncCenter,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("btn_insufficient_open_sync")
                    ) {
                        Text("Periksa Sinkronisasi")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("btn_insufficient_cancel")
            ) {
                Text(if (isConflict) "Tutup" else "Batal")
            }
        }
    )
}
