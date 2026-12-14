package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.SoftNeumorphicCard
import com.example.ui.components.SoftNeumorphicInset
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.TabularAmountSmall

private data class GuideTopicItem(
    val id: String,
    val title: String,
    val summary: String,
    val steps: List<String>
)

private val beginnerGuideTopics = listOf(
    GuideTopicItem(
        id = "guide_dasbor",
        title = "1. Mengenal Ringkasan Dasbor",
        summary = "Pahami perbedaan Total Saldo Dompet, Pemasukan, Pengeluaran, dan Selisih.",
        steps = listOf(
            "Total Saldo Dompet adalah jumlah saldo aktif seluruh dompet Anda saat ini (termasuk saldo awal + transaksi yang sudah dialokasikan).",
            "Pemasukan, Pengeluaran, dan Selisih mengikuti rentang waktu dan filter yang Anda pilih di bagian atas Dasbor.",
            "Jika ada catatan lama yang belum memilih dompet, kartu pengingat akan muncul agar Anda bisa menautkannya ke dompet yang sesuai."
        )
    ),
    GuideTopicItem(
        id = "guide_transaksi",
        title = "2. Mencatat Pemasukan & Pengeluaran",
        summary = "Catat arus kas harian dengan cepat tanpa mengubah catatan lama secara otomatis.",
        steps = listOf(
            "Gunakan tombol Tambah Pemasukan atau Tambah Pengeluaran di Dasbor maupun tab Transaksi.",
            "Pilih dompet sumber, kategori yang paling sesuai, tanggal, dan catatan singkat.",
            "Jika ada transaksi lama berlabel Belum dikategorikan, ketuk tombol Pilih Kategori langsung di daftar transaksi untuk merapikannya tanpa mengubah nominal atau dompet."
        )
    ),
    GuideTopicItem(
        id = "guide_dompet_kategori",
        title = "3. Memilih Dompet & Kebutuhan Pokok vs Nonpokok",
        summary = "Bedakan sumber uang (dompet) dan prioritas pengeluaran (Pokok vs Nonpokok).",
        steps = listOf(
            "Dompet bawaan meliputi Tunai, Rekening Keluarga, dan Dompet Digital; Anda juga bisa membuat dompet khusus.",
            "Pada halaman Kelola Kategori, pengeluaran dapat ditandai sebagai Kebutuhan Pokok (wajib rutin), Nonpokok (tambahan/keinginan), atau Belum Ditandai.",
            "Kategori Kebutuhan Pokok bawaan dilindungi agar tidak terhapus tidak sengaja; kategori kustom lama tetap dibiarkan Belum Ditandai sampai Anda mengaturnya."
        )
    ),
    GuideTopicItem(
        id = "guide_anggaran",
        title = "4. Mengatur Anggaran Bulanan & Sisa Anggaran",
        summary = "Tentukan batas pengeluaran tiap kategori untuk memantau sisa dana.",
        steps = listOf(
            "Buka tab Anggaran lalu tentukan batas rupiah per kategori pengeluaran.",
            "Dasbor menampilkan total Anggaran Terpakai dan Sisa Anggaran bulan berjalan.",
            "Saat pemakaian mencapai 80% atau 100%, peringatan netral akan muncul di Perhatian Utama."
        )
    ),
    GuideTopicItem(
        id = "guide_grafik_notifikasi",
        title = "5. Memahami Grafik & Pengingat Netral",
        summary = "Baca ringkasan tren dan kelola notifikasi perangkat di Profil.",
        steps = listOf(
            "Bagian Grafik Tren & Anggaran di Dasbor ditutup secara bawaan agar tampilan tetap ringkas; ketuk Tampilkan Grafik kapan pun diperlukan.",
            "Pengingat nonpokok hanya membandingkan pola pengeluaran periode berjalan dengan periode sebelumnya memakai bahasa netral berbasis data.",
            "Buka Profil -> Pengaturan Notifikasi untuk memilih frekuensi ringkasan (Mati, Harian, atau Mingguan), batas pengeluaran periode, serta memeriksa status izin Android."
        )
    ),
    GuideTopicItem(
        id = "guide_transfer_utang_tujuan",
        title = "6. Transfer Dompet, Utang/Piutang & Tujuan Dana",
        summary = "Pencatatan khusus agar perpindahan uang tidak terhitung ganda.",
        steps = listOf(
            "Transfer antar dompet memindahkan saldo dari dompet sumber ke dompet tujuan tanpa dihitung sebagai pemasukan atau pengeluaran.",
            "Pencatatan pinjaman, piutang, dan cicilan pokok dipisahkan dari pengeluaran konsumsi rutin.",
            "Alokasi Tujuan Dana bersifat virtual di dalam dompet, sedangkan pemindahan uang nyata dapat ditautkan melalui transfer."
        )
    ),
    GuideTopicItem(
        id = "guide_sinkronisasi",
        title = "7. Memeriksa Status Sinkronisasi & Mode Demo",
        summary = "Ketahui kapan data tersimpan lokal saja, menunggu internet, atau tersinkron.",
        steps = listOf(
            "Lencana S di header atau Pusat Sinkronisasi menunjukkan status Tersinkron, Menunggu Koneksi, Gagal, atau Konflik.",
            "Mode Demo memakai data contoh terpisah sehingga aman dicoba tanpa menyentuh catatan pribadi Anda.",
            "Mode Offline Lokal menyimpan semua catatan aman di database perangkat (Room/SQLite)."
        )
    ),
    GuideTopicItem(
        id = "guide_backup_restore",
        title = "8. Cadangan JSON & Memulihkan Data",
        summary = "Lindungi riwayat keuangan sebelum mengganti perangkat atau menginstal ulang.",
        steps = listOf(
            "Buka menu Profil -> Cadangan, Pemulihan & Ekspor lalu pilih Ekspor JSON untuk menyimpan salinan lengkap.",
            "Saat memulihkan dengan Pulihkan JSON, Anda dapat memeriksa jumlah data terlebih dahulu dan memilih menggabungkan atau menimpa.",
            "Menyimpan salinan JSON secara berkala sangat disarankan terutama jika Anda memakai Mode Offline Lokal."
        )
    )
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PanduanScreen(
    onBack: () -> Unit,
    onReopenOnboarding: () -> Unit,
    onOpenBackup: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val finColors = LocalFinanceColors.current
    var expandedIds by remember { mutableStateOf(setOf(beginnerGuideTopics.first().id)) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Panduan Pengguna",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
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
                    .testTag("panduan_screen_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    SoftNeumorphicCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Panduan Singkat Teman Budgetin",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Text(
                                text = "Dirancang agar pemula dapat langsung memahami alur saldo dompet, pemisahan kebutuhan pokok vs nonpokok, anggaran, filter transaksi, hingga cadangan data.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = onReopenOnboarding,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("btn_panduan_reopen_onboarding")
                                ) {
                                    Icon(Icons.Outlined.PlayCircleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text("Tampilkan Mulai Cepat", modifier = Modifier.padding(start = 6.dp))
                                }
                                OutlinedButton(
                                    onClick = onOpenBackup,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("btn_panduan_open_backup")
                                ) {
                                    Icon(Icons.Outlined.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text("Cadangan & Pemulihan", modifier = Modifier.padding(start = 6.dp))
                                }
                            }
                        }
                    }
                }

                // Contoh ilustrasi terpisah — bukan data asli pengguna
                item {
                    SoftNeumorphicCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("panduan_sample_illustration_card")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Ilustrasi Pembagian Anggaran",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Contoh — bukan data asli Anda",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = finColors.warning,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(finColors.warningContainer)
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                text = "Misalkan pemasukan bulanan Rp 5.000.000 dapat dipantau ke dalam tiga kelompok berikut:",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            SoftNeumorphicInset(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 12.dp,
                                contentPadding = PaddingValues(10.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Kebutuhan Pokok (60%)", style = MaterialTheme.typography.labelMedium, color = finColors.income)
                                        Text("Rp 3.000.000", style = TabularAmountSmall)
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Nonpokok (20%)", style = MaterialTheme.typography.labelMedium, color = finColors.info)
                                        Text("Rp 1.000.000", style = TabularAmountSmall)
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Tujuan Dana / Tabungan (20%)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                        Text("Rp 1.000.000", style = TabularAmountSmall)
                                    }
                                }
                            }
                            Text(
                                text = "Ilustrasi di atas hanya contoh visual dan tidak disimpan ke database maupun mengubah saldo Anda.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                itemsIndexed(beginnerGuideTopics, key = { _, item -> item.id }) { _, topic ->
                    val expanded = topic.id in expandedIds
                    SoftNeumorphicCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(topic.id),
                        onClick = {
                            expandedIds = if (expanded) expandedIds - topic.id else expandedIds + topic.id
                        }
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = topic.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = topic.summary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                    contentDescription = if (expanded) "Tutup topik" else "Buka topik",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            AnimatedVisibility(visible = expanded) {
                                SoftNeumorphicInset(
                                    modifier = Modifier.fillMaxWidth(),
                                    cornerRadius = 12.dp,
                                    contentPadding = PaddingValues(12.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        topic.steps.forEachIndexed { idx, step ->
                                            Text(
                                                text = "• $step",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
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
}
