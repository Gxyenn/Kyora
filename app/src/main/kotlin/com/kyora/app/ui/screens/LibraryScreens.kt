package com.kyora.app.ui.screens

import com.kyora.app.ui.components.lebarkan
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.material3.AlertDialog
import com.kyora.app.ui.components.Icon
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

    // Segarkan ketika halaman ini tampil lagi (mis. setelah menandai favorit di detail).
    //
    // Sekaligus menarik dari database lebih dulu, supaya yang tampil adalah isi akun — bukan
    // hanya sisa simpanan lokal di perangkat ini.
    LaunchedEffect(tab, reload, reloadKey) {
        repo.pullFromCloud()
        favourites = repo.favourites()
        history = repo.historyByAnime()
        // Bookmark lama belum punya sinopsis/genre/studio: dilengkapi di latar, lalu daftar disegarkan.
        if (repo.lengkapiBookmark()) favourites = repo.favourites()
    }

    val dimens = com.kyora.app.ui.theme.LocalKyoraDimens.current
    val padLayar = dimens.paddingLayar
    val ruangBawah = com.kyora.app.ui.theme.ruangBawahNavbar()
    Column(
        Modifier
            .fillMaxSize()
            .kyoraAmbientGlow()
            .padding(horizontal = padLayar)
    ) {
        // Ringkas: tanpa garis aksen dan tanpa keterangan "N bookmark" — judul saja.
        com.kyora.app.ui.components.KyoraPageTitle(title = "Koleksi", ringkas = true)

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
                icon = KyoraIcons.Bookmark,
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
                    subtitle = "Tandai anime dengan tombol Simpan di halaman detail.",
                    icon = KyoraIcons.BookmarkBorder,
                )
            } else {
                LazyColumn(
                    Modifier.fillMaxSize().lebarkan(padLayar),
                    contentPadding = PaddingValues(bottom = ruangBawah),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(favourites, key = { it.slug }) { anime ->
                        AnimeListRow(anime = anime, onClick = { onOpenAnime(anime) })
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
                    contentPadding = PaddingValues(bottom = ruangBawah),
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
    val dimens = com.kyora.app.ui.theme.LocalKyoraDimens.current
    Row(
        modifier
            .heightIn(min = dimens.tabTinggiMin)
            .clip(RoundedCornerShape(13.dp))
            .then(
                if (selected) Modifier.background(com.kyora.app.ui.theme.KyoraPrimaryBrush)
                else Modifier
            )
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 10.dp),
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
            fontSize = dimens.tabFontSp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun HistoryRow(
    entry: HistoryEntry,
    onResume: () -> Unit,
) {
    val shape = RoundedCornerShape(com.kyora.app.ui.components.LIST_CARD_RADIUS)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(KyoraCard)
            .clickable { onResume() }
            .height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Poster penuh sampai tepi kiri & ikut lengkung kartu. Lebar dan lengkungnya sama dengan
        // AnimeListRow (konstanta bersama), tingginya sedikit lebih rendah karena isinya lebih ringkas.
        Box(
            Modifier
                .width(com.kyora.app.ui.components.LIST_POSTER_W)
                .fillMaxHeight()
                .heightIn(min = 116.dp)
                .background(KyoraBorder.copy(alpha = 0.25f)),
        ) {
            val poster = entry.poster
            if (poster.isNullOrBlank()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        KyoraIcons.BrokenImage,
                        contentDescription = null,
                        tint = KyoraMutedForeground,
                        modifier = Modifier.size(18.dp),
                    )
                }
            } else {
                AsyncImage(
                    model = poster,
                    contentDescription = entry.animeTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f)),
                        ),
                    ),
            )
            Box(
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(5.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Black.copy(alpha = 0.62f))
                    .padding(horizontal = 5.dp, vertical = 2.dp),
            ) {
                Text(
                    "${(entry.progress * 100).toInt()}%",
                    color = Color.White,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(
            Modifier
                .weight(1f)
                .padding(vertical = 12.dp),
        ) {
            Text(
                com.kyora.app.data.judulTampil(entry.animeTitle),
                color = KyoraForeground,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 19.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                entry.episodeTitle,
                color = KyoraMutedForeground,
                fontSize = 12.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(10.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(KyoraBorder)
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(entry.progress)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(com.kyora.app.ui.theme.KyoraPrimaryBrush)
                )
            }
            Spacer(Modifier.height(5.dp))
            Text(
                "${(entry.progress * 100).toInt()}% ditonton",
                color = KyoraMutedForeground,
                fontSize = 11.sp,
            )
        }
        Spacer(Modifier.width(8.dp))
        Box(
            Modifier
                .padding(end = 12.dp)
                .size(40.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(KyoraPrimary.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                KyoraIcons.PlayArrow,
                contentDescription = "Lanjutkan",
                tint = KyoraPrimary,
                modifier = Modifier.size(20.dp),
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
