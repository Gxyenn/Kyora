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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kyora.app.KyoraApplication
import com.kyora.app.data.Anime
import com.kyora.app.ui.Pager
import com.kyora.app.ui.components.EpisodeBadge
import com.kyora.app.ui.components.ErrorState
import com.kyora.app.ui.components.PagedAnimeList
import com.kyora.app.ui.components.PillTab
import com.kyora.app.ui.components.SkeletonGrid
import com.kyora.app.ui.components.kyoraBackdropBrush
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraAccent
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraGold
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import kotlinx.coroutines.launch

/** Satu kategori di layar Browse. `action` adalah nama endpoint katalog. */
private data class BrowseCategory(val action: String, val label: String)

private val CATEGORIES = listOf(
    BrowseCategory("popular", "Populer"),
    BrowseCategory("ongoing", "Ongoing"),
    BrowseCategory("completed", "Selesai"),
    BrowseCategory("recent-updates", "Terbaru"),
    BrowseCategory("recommended", "Rekomendasi"),
    BrowseCategory("hype", "Hype"),
    BrowseCategory("anime-list", "Semua"),
)

/**
 * Layar Browse.
 *
 * Alih-alih grid yang datar, halaman ini punya tiga lapis yang membuatnya terasa hidup:
 *  1. tab kategori berbentuk pil bergradien (terpilih menyala, lainnya kartu berbingkai);
 *  2. **kartu unggulan** besar dari judul teratas kategori — poster penuh dengan info di atasnya;
 *  3. sisanya sebagai daftar bernomor, seragam dengan Jadwal dan Cari.
 */
@Composable
fun BrowseScreen(
    onOpen: (Anime) -> Unit,
) {
    val repo = KyoraApplication.repo
    val scope = rememberCoroutineScope()
    var selected by rememberSaveable { mutableStateOf(CATEGORIES.first().action) }

    val selectedIndex = CATEGORIES.indexOfFirst { it.action == selected }.coerceAtLeast(0)

    val pager = remember(selected) {
        Pager<Anime> { page -> repo.api.list(selected, page) }
    }

    LaunchedEffect(selected) { pager.refresh() }

    Column(
        Modifier
            .fillMaxSize()
            .background(kyoraBackdropBrush())
    ) {
        BrowseHeader(
            selectedIndex = selectedIndex,
            selectedAction = selected,
            onSelect = { selected = it },
        )

        when {
            pager.loading -> Box(Modifier.padding(horizontal = 20.dp)) {
                SkeletonGrid(count = 8)
            }

            pager.error != null -> ErrorState(
                message = pager.error!!,
                onRetry = { scope.launch { pager.refresh() } },
            )

            else -> PagedAnimeList(
                pager = pager,
                onOpen = onOpen,
                modifier = Modifier.padding(horizontal = 20.dp),
                numbered = true,
                skipFirst = true,
                header = {
                    pager.items.firstOrNull()?.let { featured ->
                        Column {
                            FeaturedBrowseCard(featured) { onOpen(featured) }
                            Spacer(Modifier.height(16.dp))
                        }
                    }
                },
                onEndReached = { pager.loadMore() },
            )
        }
    }
}

@Composable
private fun BrowseHeader(
    selectedIndex: Int,
    selectedAction: String,
    onSelect: (String) -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 14.dp, bottom = 8.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Column {
                Text(
                    "Browse",
                    color = KyoraForeground,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.6).sp,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "Pilih kategori, lalu tonton",
                    color = KyoraMutedForeground,
                    fontSize = 11.sp,
                )
            }
            Spacer(Modifier.weight(1f))
            Text(
                "%02d / %02d".format(selectedIndex + 1, CATEGORIES.size),
                color = KyoraMutedForeground,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
            )
        }

        Spacer(Modifier.height(13.dp))
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            contentPadding = PaddingValues(horizontal = 20.dp),
        ) {
            items(CATEGORIES, key = { it.action }) { category ->
                PillTab(
                    label = category.label,
                    selected = category.action == selectedAction,
                    onClick = { onSelect(category.action) },
                )
            }
        }
        Spacer(Modifier.height(14.dp))
    }
}

/** Kartu unggulan: poster besar dengan info dan tombol tonton di bagian bawah. */
@Composable
private fun FeaturedBrowseCard(anime: Anime, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(216.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable { onClick() }
            .background(KyoraCard)
    ) {
        anime.poster?.let {
            AsyncImage(
                model = it,
                contentDescription = anime.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.15f),
                        0.45f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.88f),
                    )
                )
        )

        Box(
            Modifier
                .align(Alignment.TopStart)
                .padding(14.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.Black.copy(alpha = 0.42f))
                .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(50))
                .padding(horizontal = 11.dp, vertical = 5.dp)
        ) {
            Text(
                "★ PILIHAN",
                color = Color.White,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
            )
        }

        Column(
            Modifier
                .align(Alignment.BottomStart)
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                anime.type?.let { MiniGlassChip(it) }
                anime.quality?.let { MiniGlassChip(it) }
                anime.episode?.let { EpisodeBadge(it) }
            }
            Spacer(Modifier.height(9.dp))
            Text(
                anime.title,
                color = Color.White,
                fontSize = 21.sp,
                fontWeight = FontWeight.ExtraBold,
                lineHeight = 25.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(11.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                anime.score?.let { s ->
                    Icon(
                        KyoraIcons.Star,
                        contentDescription = null,
                        tint = KyoraGold,
                        modifier = Modifier.size(13.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        com.kyora.app.ui.components.formatScore(s),
                        color = Color.White,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(Modifier.weight(1f))
                Row(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(listOf(KyoraPrimary, KyoraAccent))
                        )
                        .padding(horizontal = 13.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        KyoraIcons.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        "Tonton",
                        color = Color.White,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

/** Chip kaca kecil untuk tipe/kualitas di atas poster. */
@Composable
private fun MiniGlassChip(label: String) {
    Box(
        Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color.Black.copy(alpha = 0.42f))
            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(6.dp))
            .padding(horizontal = 7.dp, vertical = 2.5.dp)
    ) {
        Text(
            label,
            color = Color.White.copy(alpha = 0.92f),
            fontSize = 9.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}
