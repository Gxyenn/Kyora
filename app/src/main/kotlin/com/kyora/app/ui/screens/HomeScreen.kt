package com.kyora.app.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.kyora.app.ui.components.GenreChip
import com.kyora.app.ui.components.SectionHeader
import com.kyora.app.ui.components.SkeletonGrid
import com.kyora.app.ui.components.formatScore
import com.kyora.app.ui.components.kyoraBackdropBrush
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.GlassBorder
import com.kyora.app.ui.theme.GlassSurface
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraGold
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraPrimaryForeground
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay

private class SectionState {
    var items by mutableStateOf<List<Anime>>(emptyList())
    var loading by mutableStateOf(true)
    var error by mutableStateOf<String?>(null)
}

/** Berapa kartu populer yang ikut bergiliran di hero beranda. */
private const val HERO_SLIDES = 3

/** Lama tiap kartu hero tampil sebelum berganti, dalam milidetik. */
private const val HERO_INTERVAL_MS = 5200L

/** Beranda Kyora: pencarian, hero populer bergiliran, chip genre, lalu tiga seksi katalog. */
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

    var reloadToken by remember { mutableIntStateOf(0) }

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
                    onFavourites = onFavourites,
                    onHistory = onHistory,
                    onSettings = onSettings,
                )
            }

            // Kolom pencarian tampil sebagai elemen nyata di beranda — bukan sekadar ikon —
            // dan diletakkan tepat di atas blok populer.
            item {
                KyoraSearchBar(onClick = onSearch)
                Spacer(Modifier.height(16.dp))
            }

            val heroSlides = popular.items.take(HERO_SLIDES)
            if (heroSlides.isNotEmpty()) {
                item { PopularHeroCarousel(heroSlides, onOpenAnime) }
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
                        GenreChip(label = g.name, onClick = { onOpenGenre(g) })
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
    icon: ImageVector,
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

/**
 * Kolom pencarian beranda.
 *
 * Bergaya sama dengan navbar melayang — pill kaca dengan border tipis — supaya terasa seperti
 * bagian dari sistem navigasi, bukan ikon kecil yang mudah terlewat.
 */
@Composable
fun KyoraSearchBar(onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(GlassSurface)
            .border(1.dp, GlassBorder, RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .padding(horizontal = 15.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = KyoraIcons.Search,
            contentDescription = null,
            tint = KyoraMutedForeground,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(11.dp))
        Text(
            text = "Cari anime, genre, atau judul…",
            color = KyoraMutedForeground,
            fontSize = 12.5.sp,
            modifier = Modifier.weight(1f),
        )
        Box(
            Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(KyoraPrimary.copy(alpha = 0.16f))
                .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Text(
                "Cari",
                color = KyoraPrimary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

/** Header beranda: logo Kyora dan aksi cepat. Pencarian punya bar-nya sendiri di bawah. */
@Composable
private fun HomeHeader(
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
                    color = KyoraPrimaryForeground,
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
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            HeaderIcon(KyoraIcons.Favorite, "Favorit", onFavourites)
            HeaderIcon(KyoraIcons.History, "Riwayat", onHistory)
            HeaderIcon(KyoraIcons.Settings, "Setelan", onSettings)
        }
    }
}

@Composable
private fun HeaderIcon(icon: ImageVector, label: String, onClick: () -> Unit) {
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

/**
 * Hero populer yang bergiliran sendiri.
 *
 * Menampilkan tiga anime populer teratas dan berpindah otomatis tiap beberapa detik, dengan
 * crossfade halus. Titik indikator di bawah bisa diketuk untuk pindah langsung.
 */
@Composable
private fun PopularHeroCarousel(slides: List<Anime>, onOpenAnime: (Anime) -> Unit) {
    var index by remember { mutableIntStateOf(0) }

    LaunchedEffect(slides.size) {
        if (slides.size <= 1) return@LaunchedEffect
        while (true) {
            delay(HERO_INTERVAL_MS)
            index = (index + 1) % slides.size
        }
    }

    val safeIndex = index.coerceIn(0, slides.lastIndex)

    Column(Modifier.fillMaxWidth()) {
        Crossfade(
            targetState = safeIndex,
            animationSpec = tween(700),
            label = "heroCrossfade",
        ) { current ->
            val anime = slides.getOrNull(current) ?: slides.first()
            HeroCard(anime = anime, rank = current + 1) { onOpenAnime(anime) }
        }

        if (slides.size > 1) {
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                slides.indices.forEach { i ->
                    val active = i == safeIndex
                    Box(
                        Modifier
                            .padding(horizontal = 3.dp)
                            .size(width = if (active) 20.dp else 7.dp, height = 7.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                if (active) KyoraPrimary else KyoraMutedForeground.copy(alpha = 0.35f)
                            )
                            .clickable { index = i }
                    )
                }
            }
        }
    }
}

/** Satu kartu di dalam hero: poster, badge peringkat, judul, dan tombol tonton. */
@Composable
private fun HeroCard(anime: Anime, rank: Int, onClick: () -> Unit) {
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
                        "POPULER #$rank",
                        color = KyoraPrimaryForeground,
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
                    tint = KyoraPrimaryForeground,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    "Tonton Sekarang",
                    color = KyoraPrimaryForeground,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
