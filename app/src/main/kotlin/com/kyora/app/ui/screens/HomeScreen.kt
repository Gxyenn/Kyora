package com.kyora.app.ui.screens

import androidx.compose.foundation.background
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
import com.kyora.app.data.Genre
import com.kyora.app.ui.components.AllGenresChip
import com.kyora.app.ui.components.AnimeGridStatic
import com.kyora.app.ui.components.ErrorState
import com.kyora.app.ui.components.GenreChips
import com.kyora.app.ui.components.SectionHeader
import com.kyora.app.ui.components.SkeletonGrid
import com.kyora.app.ui.components.formatScore
import com.kyora.app.ui.components.kyoraBackdropBrush
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.GlassSurfaceSoft
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraGold
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

private class SectionState {
    var items by mutableStateOf<List<Anime>>(emptyList())
    var loading by mutableStateOf(true)
    var error by mutableStateOf<String?>(null)
}

/** Beranda Kyora: hero populer #1, chip genre, lalu tiga seksi katalog. */
@Composable
fun HomeScreen(
    onOpenAnime: (Anime) -> Unit,
    onSeeAll: (String) -> Unit,
    onOpenGenre: (Genre) -> Unit,
    onSearch: () -> Unit,
    onFavourites: () -> Unit,
    onHistory: () -> Unit,
    onSettings: () -> Unit,
) {
    val repo = KyoraApplication.repo

    val popular = remember { SectionState() }
    val recent = remember { SectionState() }
    val recommended = remember { SectionState() }
    var genres by remember { mutableStateOf<List<Genre>>(emptyList()) }
    var showGenres by remember { mutableStateOf(false) }

    suspend fun loadSection(state: SectionState, action: String) {
        state.loading = true
        state.error = null
        runCatching { repo.api.list(action) }
            .onSuccess { state.items = it.items }
            .onFailure { state.error = it.message }
        state.loading = false
    }

    var reloadToken by remember { mutableStateOf(0) }

    LaunchedEffect(reloadToken) {
        coroutineScope {
            val p = async { loadSection(popular, "popular") }
            val r = async { loadSection(recent, "recent-updates") }
            val rc = async { loadSection(recommended, "recommended") }
            val g = async { runCatching { repo.api.genres() }.getOrDefault(emptyList()) }
            p.await(); r.await(); rc.await()
            genres = g.await()
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(kyoraBackdropBrush())
    ) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 0.dp, bottom = 108.dp),
        ) {
            item {
                HomeHeader(
                    onSearch = onSearch,
                    onFavourites = onFavourites,
                    onHistory = onHistory,
                    onSettings = onSettings,
                )
            }

            val hero = popular.items.firstOrNull()
            if (hero != null) {
                item { HeroBanner(hero) { onOpenAnime(hero) } }
            }

            item {
                Spacer(Modifier.height(20.dp))
                SectionHeader(
                    title = "Genre",
                    onSeeAll = if (genres.isNotEmpty()) ({ showGenres = true }) else null,
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { AllGenresChip { showGenres = true } }
                    items(genres.take(18), key = { it.slug }) { g ->
                        com.kyora.app.ui.components.GenreChip(
                            label = g.name,
                            onClick = { onOpenGenre(g) },
                        )
                    }
                }
                Spacer(Modifier.height(26.dp))
            }

            sectionBlock(
                state = recent,
                title = "Update Terbaru",
                icon = KyoraIcons.NewReleases,
                onSeeAll = { onSeeAll("recent-updates") },
                onRetry = { reloadToken++ },
                onOpenAnime = onOpenAnime,
            )
            sectionBlock(
                state = popular,
                title = "Populer",
                icon = KyoraIcons.Whatshot,
                onSeeAll = { onSeeAll("popular") },
                onRetry = { reloadToken++ },
                onOpenAnime = onOpenAnime,
            )
            sectionBlock(
                state = recommended,
                title = "Rekomendasi",
                icon = KyoraIcons.Star,
                onSeeAll = { onSeeAll("recommended") },
                onRetry = { reloadToken++ },
                onOpenAnime = onOpenAnime,
            )
        }
    }

    if (showGenres && genres.isNotEmpty()) {
        com.kyora.app.ui.components.GenreBottomSheet(
            genres = genres,
            onGenre = { showGenres = false; onOpenGenre(it) },
            onDismiss = { showGenres = false },
        )
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.sectionBlock(
    state: SectionState,
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onSeeAll: () -> Unit,
    onRetry: () -> Unit,
    onOpenAnime: (Anime) -> Unit,
) {
    item {
        SectionHeader(title = title, icon = icon, onSeeAll = onSeeAll)
        when {
            state.loading -> SkeletonGrid(count = 6)
            state.error != null -> ErrorState(state.error!!, onRetry)
            state.items.isEmpty() -> Text(
                "Belum ada data",
                color = KyoraMutedForeground,
                fontSize = 12.sp,
                modifier = Modifier.padding(vertical = 18.dp),
            )
            else -> AnimeGridStatic(state.items, onOpen = onOpenAnime)
        }
        Spacer(Modifier.height(22.dp))
    }
}

/** Header beranda: logo Kyora, tagline, dan aksi cepat. */
@Composable
fun HomeHeader(
    onSearch: () -> Unit,
    onFavourites: () -> Unit,
    onHistory: () -> Unit,
    onSettings: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 12.dp, bottom = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(KyoraPrimary, com.kyora.app.ui.theme.KyoraAccent)
                        )
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "K",
                    color = Color.White,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Black,
                )
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    "Kyora",
                    color = KyoraForeground,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-0.4).sp,
                )
                Text(
                    "Nonton anime favoritmu",
                    color = KyoraMutedForeground,
                    fontSize = 10.5.sp,
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            HeaderIcon(KyoraIcons.Search, "Cari", onSearch)
            HeaderIcon(KyoraIcons.Favorite, "Favorit", onFavourites)
            HeaderIcon(KyoraIcons.History, "Riwayat", onHistory)
            HeaderIcon(KyoraIcons.Settings, "Setelan", onSettings)
        }
    }
}

@Composable
private fun HeaderIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(KyoraCard)
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = label, tint = KyoraForeground, modifier = Modifier.size(16.dp))
    }
}

/** Banner hero untuk anime populer #1. */
@Composable
private fun HeroBanner(anime: Anime, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(210.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(KyoraCard)
            .clickable { onClick() }
    ) {
        val poster = anime.poster
        if (!poster.isNullOrBlank()) {
            AsyncImage(
                model = poster,
                contentDescription = anime.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.88f),
                            Color.Black.copy(alpha = 0.55f),
                            Color.Transparent,
                        )
                    )
                )
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.75f))
                    )
                )
        )

        Column(
            Modifier
                .align(Alignment.BottomStart)
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(KyoraPrimary)
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(
                        "POPULER #1",
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                anime.score?.let { s ->
                    Spacer(Modifier.width(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            KyoraIcons.Star,
                            contentDescription = null,
                            tint = KyoraGold,
                            modifier = Modifier.size(11.dp),
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            formatScore(s),
                            color = KyoraGold,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
            Spacer(Modifier.height(7.dp))
            Text(
                anime.title,
                color = Color.White,
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 23.sp,
            )
            Spacer(Modifier.height(5.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                anime.type?.let {
                    Text(it, color = Color.White.copy(alpha = 0.75f), fontSize = 10.5.sp, fontWeight = FontWeight.Medium)
                }
                anime.quality?.let {
                    Text("  •  ", color = Color.White.copy(alpha = 0.5f), fontSize = 10.5.sp)
                    Text(it, color = Color.White.copy(alpha = 0.75f), fontSize = 10.5.sp, fontWeight = FontWeight.Medium)
                }
            }
            Spacer(Modifier.height(11.dp))
            Row(
                Modifier
                    .clip(RoundedCornerShape(11.dp))
                    .background(KyoraPrimary)
                    .padding(horizontal = 15.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    KyoraIcons.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    "Tonton Sekarang",
                    color = Color.White,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
