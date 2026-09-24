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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kyora.app.KyoraApplication
import com.kyora.app.data.Anime
import com.kyora.app.data.AnimeDetail
import com.kyora.app.data.Episode
import com.kyora.app.ui.components.AnimeCard
import com.kyora.app.ui.components.ErrorState
import com.kyora.app.ui.components.GenreChip
import com.kyora.app.ui.components.InfoChip
import com.kyora.app.ui.components.InfoRow
import com.kyora.app.ui.components.KyoraTopBar
import com.kyora.app.ui.components.SectionHeader
import com.kyora.app.ui.components.kyoraBackdropBrush
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraAccent
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraGold
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import kotlinx.coroutines.launch

/** Halaman detail anime. */
@Composable
fun DetailScreen(
    slug: String,
    onWatch: (Episode) -> Unit,
    onOpenAnimeSlug: (String) -> Unit,
    onOpenGenre: (com.kyora.app.data.Genre) -> Unit,
    onBack: () -> Unit,
) {
    val repo = KyoraApplication.repo
    val scope = rememberCoroutineScope()
    var detail by remember { mutableStateOf<AnimeDetail?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var synopsisExpanded by remember { mutableStateOf(false) }
    var allEpisodes by remember { mutableStateOf(false) }
    var isFavourite by remember { mutableStateOf(repo.isFavourite(slug)) }
    var resumeEpisode by remember { mutableStateOf<Episode?>(null) }

    suspend fun load() {
        loading = true
        error = null
        runCatching { repo.api.detail(slug) }
            .onSuccess {
                detail = it
                resumeEpisode = repo.historyFor(slug)?.let { h ->
                    it.episodes.firstOrNull { e -> e.slug == h.episodeSlug }
                }
            }
            .onFailure { error = it.message }
        loading = false
    }

    LaunchedEffect(slug) { load() }

    Column(
        Modifier
            .fillMaxSize()
            .background(kyoraBackdropBrush())
    ) {
        Box(Modifier.padding(horizontal = 16.dp)) {
            KyoraTopBar(
                title = detail?.title ?: "Detail Anime",
                onBack = onBack,
                actions = {
                    Box(
                        Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(KyoraCard)
                            .clickable {
                                detail?.let {
                                    isFavourite = repo.toggleFavourite(
                                        Anime(
                                            title = it.title,
                                            slug = it.slug,
                                            poster = it.poster,
                                            type = it.type,
                                            quality = it.quality,
                                            status = it.status,
                                            score = it.score,
                                            totalEpisodes = it.episodesTotal,
                                        )
                                    )
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (isFavourite) KyoraIcons.Favorite
                            else KyoraIcons.FavoriteBorder,
                            contentDescription = "Favorit",
                            tint = if (isFavourite) KyoraPrimary else KyoraForeground,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                },
            )
        }

        when {
            loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                com.kyora.app.ui.components.LoadingDots()
            }
            error != null -> ErrorState(message = error!!, onRetry = { scope.launch { load() } })
            detail != null -> {
                val d = detail!!
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 108.dp),
                ) {
                    item { DetailHeader(d) }

                    item {
                        val target = resumeEpisode ?: d.episodes.lastOrNull()
                        if (target != null) {
                            PlayButton(
                                label = if (resumeEpisode != null)
                                    "Lanjutkan • EP ${target.number ?: ""}"
                                else "Tonton Sekarang",
                                onClick = { onWatch(target) },
                            )
                        }
                        Spacer(Modifier.height(18.dp))
                    }

                    if (!d.synopsis.isNullOrBlank()) {
                        item {
                            Text(
                                "Sinopsis",
                                color = KyoraForeground,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = d.synopsis!!,
                                color = KyoraMutedForeground,
                                fontSize = 11.5.sp,
                                lineHeight = 18.sp,
                                maxLines = if (synopsisExpanded) Int.MAX_VALUE else 4,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (d.synopsis!!.length > 200) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    if (synopsisExpanded) "Sembunyikan" else "Baca Selengkapnya",
                                    color = KyoraPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { synopsisExpanded = !synopsisExpanded }
                                        .padding(vertical = 2.dp),
                                )
                            }
                            Spacer(Modifier.height(18.dp))
                        }
                    }

                    item { InfoPanel(d); Spacer(Modifier.height(18.dp)) }

                    if (d.episodes.isNotEmpty()) {
                        item {
                            SectionHeader(
                                title = "Daftar Episode",
                                icon = KyoraIcons.LiveTv,
                                onSeeAll = if (d.episodes.size > 48)
                                    ({ allEpisodes = !allEpisodes }) else null,
                            )
                            EpisodePicker(
                                episodes = if (allEpisodes) d.episodes else d.episodes.take(48),
                                watchedSlug = resumeEpisode?.slug,
                                onSelect = onWatch,
                            )
                            Spacer(Modifier.height(22.dp))
                        }
                    }

                    if (d.related.isNotEmpty()) {
                        item {
                            SectionHeader(title = "Anime Terkait")
                            d.related.forEach { related ->
                                RelatedRow(related) { onOpenAnimeSlug(related.slug) }
                                Spacer(Modifier.height(8.dp))
                            }
                            Spacer(Modifier.height(16.dp))
                        }
                    }

                    if (d.recommendations.isNotEmpty()) {
                        item {
                            SectionHeader(title = "Rekomendasi")
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                d.recommendations.chunked(3).forEach { row ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                                        row.forEach { rec ->
                                            AnimeCard(
                                                anime = rec,
                                                onClick = { onOpenAnimeSlug(rec.slug) },
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                                    }
                                }
                            }
                            Spacer(Modifier.height(20.dp))
                        }
                    }

                    item { CreditFooter() }
                }
            }
        }
    }
}

@Composable
private fun DetailHeader(d: AnimeDetail) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            Modifier
                .size(width = 118.dp, height = 168.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(KyoraCard)
        ) {
            d.poster?.let {
                AsyncImage(
                    model = it,
                    contentDescription = d.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        Column(Modifier.weight(1f)) {
            Text(
                d.title,
                color = KyoraForeground,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                lineHeight = 20.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            if (!d.japaneseTitle.isNullOrBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    d.japaneseTitle!!,
                    color = KyoraMutedForeground,
                    fontSize = 10.5.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(9.dp))
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    d.score?.let {
                        InfoChip(label = it, icon = KyoraIcons.Star, accent = true)
                    }
                    d.type?.let { InfoChip(label = it, icon = KyoraIcons.MovieCreation) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    d.status?.let { InfoChip(label = it, icon = KyoraIcons.CalendarMonth) }
                    d.quality?.let { InfoChip(label = it) }
                }
            }
            if (d.genres.isNotEmpty()) {
                Spacer(Modifier.height(9.dp))
                Text(
                    d.genres.take(3).joinToString(", ") { it.name },
                    color = KyoraMutedForeground,
                    fontSize = 10.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun PlayButton(label: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.horizontalGradient(listOf(KyoraPrimary, KyoraAccent))
            )
            .clickable { onClick() }
            .padding(vertical = 13.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            KyoraIcons.PlayArrow,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(17.dp),
        )
        Spacer(Modifier.width(7.dp))
        Text(
            label,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun InfoPanel(d: AnimeDetail) {
    val rows = buildList {
        d.studio?.let { add("Studio" to it) }
        d.season?.let { add("Season" to it) }
        d.duration?.let { add("Durasi" to it) }
        d.country?.let { add("Negara" to it) }
        d.episodesTotal?.let { add("Total EP" to it) }
        d.aired?.let { add("Rilis" to it.replace("\n", " ").replace(Regex("\\s+"), " ").trim()) }
        d.adaptation?.let { add("Adaptasi" to it) }
        d.demographic?.let { add("Demographic" to it) }
        d.theme?.let { add("Theme" to it) }
        d.fansCount?.let { add("Fans" to it) }
        d.ageRating?.let { add("Rating Usia" to it) }
    }
    if (rows.isEmpty()) return

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(KyoraCard)
            .border(1.dp, KyoraBorder.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        rows.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                pair.forEach { (label, value) ->
                    InfoRow(label = label, value = value, modifier = Modifier.weight(1f))
                }
                repeat(2 - pair.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun EpisodePicker(
    episodes: List<Episode>,
    watchedSlug: String?,
    onSelect: (Episode) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        episodes.chunked(4).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                row.forEach { ep ->
                    val isWatched = ep.slug == watchedSlug
                    Box(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isWatched) KyoraPrimary.copy(alpha = 0.18f) else KyoraCard
                            )
                            .border(
                                1.dp,
                                if (isWatched) KyoraPrimary.copy(alpha = 0.5f) else KyoraBorder,
                                RoundedCornerShape(10.dp),
                            )
                            .clickable { onSelect(ep) }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = ep.number ?: ep.title.filter { it.isDigit() }.ifBlank { "?" },
                            color = if (isWatched) KyoraPrimary else KyoraForeground,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun RelatedRow(anime: Anime, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(KyoraCard)
            .border(1.dp, KyoraBorder.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                anime.title,
                color = KyoraForeground,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            anime.relation?.let {
                Spacer(Modifier.height(2.dp))
                Text(it, color = KyoraMutedForeground, fontSize = 10.sp)
            }
        }
        Icon(
            KyoraIcons.PlayArrow,
            contentDescription = null,
            tint = KyoraPrimary,
            modifier = Modifier.size(18.dp),
        )
    }
}

/**
 * Penutup halaman detail.
 *
 * Hanya menampilkan branding pengembang. Nama sumber data tidak pernah ditampilkan di
 * antarmuka — itu detail internal.
 */
@Composable
private fun CreditFooter() {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            "Kyora",
            color = KyoraForeground,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(3.dp))
        Text(
            "Powered by Gxyenn · VelyDocs",
            color = KyoraMutedForeground,
            fontSize = 10.sp,
            textAlign = TextAlign.Center,
        )
    }
}
