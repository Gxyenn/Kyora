package com.kyora.app.ui.screens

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
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import com.kyora.app.ui.components.AnimeCard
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
    var history by remember { mutableStateOf(repo.history()) }
    var reload by remember { mutableStateOf(0) }

    // Segarkan ketika halaman ini tampil lagi (mis. setelah menandai favorit di detail).
    LaunchedEffect(tab, reload, reloadKey) {
        favourites = repo.favourites()
        history = repo.history()
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(kyoraBackdropBrush())
            .padding(horizontal = 16.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 14.dp, bottom = 12.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Column {
                Text(
                    "Koleksi",
                    color = KyoraForeground,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.4).sp,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    if (tab == 0) "${favourites.size} bookmark" else "${history.size} riwayat",
                    color = KyoraMutedForeground,
                    fontSize = 11.sp,
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            PillTab(label = "Bookmark", selected = tab == 0, onClick = { onTab(0) })
            PillTab(label = "Riwayat", selected = tab == 1, onClick = { onTab(1) })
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
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 128.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(favourites.chunked(3), key = { row -> row.joinToString("|") { it.slug } }) { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                            row.forEach { anime ->
                                AnimeCard(
                                    anime = anime,
                                    onClick = { onOpenAnime(anime) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                    item {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            ActionPill("Hapus semua bookmark", KyoraIcons.DeleteSweep, danger = true) {
                                favourites.forEach { repo.toggleFavourite(it) }
                                favourites = emptyList()
                                reload++
                            }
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
                        HistoryRow(
                            entry = entry,
                            onResume = { onOpenEpisode(entry.episodeSlug) },
                            onOpenAnime = { onOpenAnimeSlug(entry.animeSlug) },
                        )
                    }
                    item {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            ActionPill("Bersihkan riwayat", KyoraIcons.DeleteSweep, danger = true) {
                                repo.clearHistory()
                                history = emptyList()
                                reload++
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryRow(
    entry: HistoryEntry,
    onResume: () -> Unit,
    onOpenAnime: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(KyoraCard)
            .border(1.dp, KyoraBorder.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
            .clickable { onResume() }
            .padding(9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(width = 52.dp, height = 70.dp)
                .clip(RoundedCornerShape(10.dp))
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
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(
                entry.animeTitle,
                color = KyoraForeground,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clickable { onOpenAnime() },
            )
            Spacer(Modifier.height(3.dp))
            Text(
                entry.episodeTitle,
                color = KyoraMutedForeground,
                fontSize = 10.5.sp,
            )
            Spacer(Modifier.height(7.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(3.5.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(KyoraBorder)
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(entry.progress)
                        .height(3.5.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(KyoraPrimary)
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "${(entry.progress * 100).toInt()}% ditonton",
                color = KyoraMutedForeground,
                fontSize = 9.5.sp,
            )
        }
        Spacer(Modifier.width(8.dp))
        Box(
            Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(KyoraPrimary.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                KyoraIcons.PlayArrow,
                contentDescription = "Lanjutkan",
                tint = KyoraPrimary,
                modifier = Modifier.size(17.dp),
            )
        }
    }
}

/**
 * Setelan aplikasi.
 *
 * Sengaja tidak ada pilihan sumber data dan tidak ada isian kunci API: sumbernya dikunci di kode,
 * dan kunci API diisi manual oleh pemilik aplikasi di `ApiConfig.API_KEY`, bukan oleh pengguna.
 */
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val repo = KyoraApplication.repo
    var quality by remember { mutableStateOf(repo.preferQuality) }
    var autoplay by remember { mutableStateOf(repo.autoplayNext) }
    var gestures by remember { mutableStateOf(repo.gestures) }
    var cacheCleared by remember { mutableStateOf(false) }

    val qualities = listOf("360p", "480p", "720p", "1080p")

    Column(
        Modifier
            .fillMaxSize()
            .background(kyoraBackdropBrush())
            .padding(horizontal = 16.dp)
    ) {
        KyoraTopBar(title = "Setelan", onBack = onBack)
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item {
                SettingsGroup("Kualitas Default") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(qualities) { q ->
                            com.kyora.app.ui.components.GenreChip(
                                label = q,
                                selected = q == quality,
                                onClick = {
                                    quality = q
                                    repo.preferQuality = q
                                },
                            )
                        }
                    }
                }
            }

            item {
                SettingsGroup("Pemutaran") {
                    ToggleRow(
                        title = "Putar episode berikutnya otomatis",
                        subtitle = "Lanjut ke episode selanjutnya saat video habis",
                        checked = autoplay,
                        onChange = { autoplay = it; repo.autoplayNext = it },
                    )
                    Spacer(Modifier.height(12.dp))
                    ToggleRow(
                        title = "Gestur layar",
                        subtitle = "Geser untuk atur kecerahan & volume, ketuk dua kali untuk lompat 10 detik",
                        checked = gestures,
                        onChange = { gestures = it; repo.gestures = it },
                    )
                }
            }

            item {
                SettingsGroup("Penyimpanan") {
                    ActionPill(
                        label = if (cacheCleared) "Cache dibersihkan ✓" else "Bersihkan cache API",
                        icon = KyoraIcons.DeleteSweep,
                    ) {
                        repo.api.clearCache()
                        cacheCleared = true
                    }
                }
            }

            item {
                SettingsGroup("Tentang") {
                    InfoLine("Aplikasi", "Kyora untuk Android")
                    InfoLine("Dikembangkan oleh", "Gxyenn")
                    InfoLine("API", "VelyDocs — velydocs.ai.studio")
                    InfoLine("Versi", "1.0")
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Kyora adalah pemutar anime untuk Android yang dibangun di atas VelyDocs " +
                            "API. Seluruh video dialirkan langsung ke ExoPlayer dari server yang " +
                            "disediakan API, sehingga tidak ada konten yang di-host oleh aplikasi ini.",
                        color = KyoraMutedForeground,
                        fontSize = 10.5.sp,
                        lineHeight = 15.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsGroup(title: String, content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(KyoraCard)
            .border(1.dp, KyoraBorder.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
            .padding(15.dp)
    ) {
        SectionHeader(title = title)
        content()
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = KyoraForeground, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, color = KyoraMutedForeground, fontSize = 10.5.sp, lineHeight = 14.sp)
        }
        Spacer(Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = KyoraPrimary,
                uncheckedThumbColor = KyoraMutedForeground,
                uncheckedTrackColor = KyoraBorder,
            ),
        )
    }
}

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
                if (danger) KyoraBorder else KyoraPrimary.copy(alpha = 0.35f),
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

@Composable
private fun InfoLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Text(label, color = KyoraMutedForeground, fontSize = 11.sp, modifier = Modifier.width(110.dp))
        Text(value, color = KyoraForeground, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}
