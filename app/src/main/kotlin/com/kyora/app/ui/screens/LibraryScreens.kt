package com.kyora.app.ui.screens

import com.kyora.app.ui.components.lebarkan
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kyora.app.KyoraApplication
import com.kyora.app.data.Anime
import com.kyora.app.data.HistoryEntry
import com.kyora.app.ui.components.kyoraAmbientGlow
import com.kyora.app.ui.components.AnimeListRow
import com.kyora.app.ui.components.KyoraTopBar
import com.kyora.app.ui.components.PillTab
import com.kyora.app.ui.components.SectionHeader
import com.kyora.app.ui.components.StateMessage
import com.kyora.app.ui.components.kyoraBackdropBrush
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraRose

/**
 * Tab **Koleksi** — Bookmark dan Riwayat disatukan.
 *
 * Sebelumnya keduanya layar terpisah tanpa navbar bawah. Sekarang menjadi satu halaman di dalam
 * pager tab utama, jadi navbar tetap tampil dan pengguna bisa menggeser dari/ke tab lain.
 */
@Composable
fun LibraryScreen(
    tab: Int,
    reloadKey: Int,
    onTab: (Int) -> Unit,
    onOpenAnime: (Anime) -> Unit,
    onOpenAnimeSlug: (String) -> Unit,
    onOpenEpisode: (String) -> Unit,
) {
    val repo = KyoraApplication.repo
    var favourites by remember { mutableStateOf(repo.favourites()) }
    var history by remember { mutableStateOf(repo.historyByAnime()) }
    var reload by remember { mutableStateOf(0) }
    // Tindakan menghapus tidak lagi langsung jalan saat ikonnya tersentuh; ada konfirmasi dulu.
    var konfirmasiHapus by remember { mutableStateOf(false) }

    // Segarkan ketika halaman ini tampil lagi (mis. setelah menandai favorit di detail).
    //
    // Sekaligus menarik dari database lebih dulu, supaya yang tampil adalah isi akun — bukan
    // hanya sisa simpanan lokal di perangkat ini.
    LaunchedEffect(tab, reload, reloadKey) {
        repo.pullFromCloud()
        favourites = repo.favourites()
        history = repo.historyByAnime()
    }

    Column(
        Modifier
            .fillMaxSize()
            .kyoraAmbientGlow()
            .padding(horizontal = 16.dp)
    ) {
        // Ringkas: tanpa garis aksen dan tanpa keterangan "N bookmark" — judul saja.
        com.kyora.app.ui.components.KyoraPageTitle(
            title = "Koleksi",
            ringkas = true,
        ) {
            // Aksi bersih-bersih pindah ke kanan atas dalam bentuk ikon — dulu berupa pil kecil
            // di dasar daftar sehingga harus digulir dulu untuk ditemukan.
            val adaIsi = if (tab == 0) favourites.isNotEmpty() else history.isNotEmpty()
            if (adaIsi) {
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(KyoraRose.copy(alpha = 0.12f))
                        .border(1.dp, KyoraRose.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                        .clickable { konfirmasiHapus = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        KyoraIcons.DeleteSweep,
                        contentDescription = if (tab == 0) "Hapus semua bookmark" else "Bersihkan riwayat",
                        tint = KyoraRose,
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
        }

        // Tab bersih tanpa garis/border biru: hanya latar lembut untuk yang terpilih.
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(com.kyora.app.ui.theme.KyoraCard)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            KoleksiTab(
                label = "Bookmark",
                selected = tab == 0,
                onClick = { onTab(0) },
                modifier = Modifier.weight(1f),
                icon = KyoraIcons.FavoriteBorder,
            )
            KoleksiTab(
                label = "Riwayat",
                selected = tab == 1,
                onClick = { onTab(1) },
                modifier = Modifier.weight(1f),
                icon = KyoraIcons.History,
            )
        }
        Spacer(Modifier.height(16.dp))

        if (tab == 0) {
            if (favourites.isEmpty()) {
                StateMessage(
                    title = "Belum ada bookmark",
                    subtitle = "Tandai anime dengan ikon hati di halaman detail.",
                    icon = KyoraIcons.FavoriteBorder,
                )
            } else {
                LazyColumn(
                    Modifier.fillMaxSize().lebarkan(16.dp),
                    contentPadding = PaddingValues(bottom = 128.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Kartu poster gaya Home: tiga per baris.
                    items(favourites.chunked(3), key = { baris -> baris.joinToString("|") { it.slug } }) { baris ->
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            baris.forEach { anime ->
                                com.kyora.app.ui.components.AnimeCard(
                                    anime = anime,
                                    onClick = { onOpenAnime(anime) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            repeat(3 - baris.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        } else {
            if (history.isEmpty()) {
                StateMessage(
                    title = "Belum ada riwayat",
                    subtitle = "Anime yang kamu tonton akan muncul di sini.",
                    icon = KyoraIcons.History,
                )
            } else {
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 128.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    items(history, key = { it.episodeSlug }) { entry ->
                        // Menekan kartu riwayat mana pun langsung melanjutkan ke episode itu di
                        // layar Tonton — bukan ke halaman detail anime.
                        HistoryRow(
                            entry = entry,
                            onResume = { onOpenEpisode(entry.episodeSlug) },
                        )
                    }

                }
            }
        }

        // Konfirmasi sebelum benar-benar dibersihkan — supaya salah sentuh tidak menghapus apa pun.
        if (konfirmasiHapus) {
            com.kyora.app.ui.components.KyoraAlertDialog(
                onDismissRequest = { konfirmasiHapus = false },
                containerColor = com.kyora.app.ui.theme.KacaDialog,
                shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
                title = {
                    Text(
                        if (tab == 0) "Hapus semua bookmark?" else "Bersihkan seluruh riwayat?",
                        color = KyoraForeground,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                    )
                },
                text = {
                    Text(
                        if (tab == 0) {
                            "${favourites.size} bookmark akan dihapus dari akunmu. Tindakan ini tidak bisa dibatalkan."
                        } else {
                            "${history.size} riwayat tontonan akan dihapus dari akunmu. Tindakan ini tidak bisa dibatalkan."
                        },
                        color = KyoraMutedForeground,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                    )
                },
                bahaya = true,
                confirmButton = {
                    TextButton(
                        onClick = {
                            konfirmasiHapus = false
                            if (tab == 0) {
                                favourites.forEach { repo.toggleFavourite(it) }
                                favourites = emptyList()
                            } else {
                                repo.clearHistory()
                                history = emptyList()
                            }
                            reload++
                        },
                    ) {
                        Text("Hapus", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { konfirmasiHapus = false }) {
                        Text("Batal", color = KyoraMutedForeground)
                    }
                },
            )
        }
    }
}

/** Tab Koleksi tanpa garis: latar gradien lembut saat terpilih, transparan saat tidak. */
@Composable
private fun KoleksiTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
) {
    Row(
        modifier
            .clip(RoundedCornerShape(13.dp))
            .then(
                if (selected) Modifier.background(com.kyora.app.ui.theme.KyoraPrimaryBrush)
                else Modifier
            )
            .clickable { onClick() }
            .padding(vertical = 11.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon?.let {
            Icon(
                it,
                contentDescription = null,
                tint = if (selected) Color.White else KyoraMutedForeground,
                modifier = Modifier.size(15.dp),
            )
            Spacer(Modifier.width(7.dp))
        }
        Text(
            label,
            color = if (selected) Color.White else KyoraMutedForeground,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
        )
    }
}

@Composable
private fun HistoryRow(
    entry: HistoryEntry,
    onResume: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            // Kartu transparan: mengikuti latar, bukan blok warna dengan gradasi.
            .background(com.kyora.app.ui.theme.KacaBrush)
            .border(1.dp, com.kyora.app.ui.theme.KacaGarisBrush, RoundedCornerShape(18.dp))
            .clickable { onResume() }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(width = 76.dp, height = 106.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(KyoraBorder)
        ) {
            entry.poster?.let {
                AsyncImage(
                    model = it,
                    contentDescription = entry.animeTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f)) {
            Text(
                entry.animeTitle,
                color = KyoraForeground,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 19.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                entry.episodeTitle,
                color = KyoraMutedForeground,
                fontSize = 12.sp,
            )
            Spacer(Modifier.height(10.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(KyoraBorder)
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(entry.progress)
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(com.kyora.app.ui.theme.KyoraPrimaryBrush)
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "${(entry.progress * 100).toInt()}% ditonton",
                color = KyoraMutedForeground,
                fontSize = 11.sp,
            )
        }
        Spacer(Modifier.width(8.dp))
        Box(
            Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(KyoraPrimary.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                KyoraIcons.PlayArrow,
                contentDescription = "Lanjutkan",
                tint = KyoraPrimary,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

/**
 * Pil aksi kecil (ikon + label) yang dipakai di dalam tab Koleksi untuk aksi massal seperti
 * "Hapus semua bookmark" dan "Bersihkan riwayat".
 *
 * `danger = true` membuatnya tampil netral-abu, bukan biru aksen — supaya aksi yang menghapus
 * tidak terlihat seperti aksi biasa.
 */
@Composable
private fun ActionPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    danger: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (danger) KyoraCard else KyoraPrimary.copy(alpha = 0.14f))
            .border(
                1.dp,
                if (danger) com.kyora.app.ui.theme.KacaGaris else KyoraPrimary.copy(alpha = 0.35f),
                RoundedCornerShape(12.dp),
            )
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (danger) KyoraMutedForeground else KyoraPrimary,
            modifier = Modifier.size(15.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            label,
            color = if (danger) KyoraForeground else KyoraPrimary,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}
