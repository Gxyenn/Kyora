package com.kyora.app.ui.screens

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.KyoraApplication
import com.kyora.app.data.AnimeDetail
import com.kyora.app.data.Episode
import com.kyora.app.data.EpisodeDetail
import com.kyora.app.data.HistoryEntry
import com.kyora.app.data.Stream
import com.kyora.app.player.KyoraVideoPlayer
import com.kyora.app.ui.components.ErrorState
import com.kyora.app.ui.components.LoadingDots
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraBackground
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraPrimaryForeground
import kotlinx.coroutines.launch

/**
 * Layar tonton.
 *
 * **Susunan penting.** Pemutar diletakkan sebagai anak langsung sebuah `Column`, BUKAN di dalam
 * item `LazyColumn`. Daftar yang bisa di-scroll memberi tinggi tak terbatas, sehingga permintaan
 * "penuhi layar" di mode layar penuh diabaikan dan kotak video ambruk jadi strip sempit di tengah
 * layar dengan bar hitam besar di kiri-kanan.
 *
 * Dengan `Column`, pemutar memakai `weight(1f)` saat layar penuh — tinggi yang diberikan jadi
 * terbatas dan pasti, jadi videonya benar-benar penuh layar. Halaman di bawahnya disembunyikan
 * selama layar penuh, dan muncul lagi saat kembali.
 *
 * Resolusi dan download tidak lagi punya baris chip sendiri di halaman ini: keduanya pindah ke
 * panel pengaturan di dalam pemutar.
 */
@Composable
fun WatchScreen(
    episodeSlug: String,
    onOpenAnime: (String) -> Unit,
    onOpenEpisode: (String) -> Unit,
    onBack: () -> Unit,
) {
    val repo = KyoraApplication.repo
    val scope = rememberCoroutineScope()

    var episode by remember { mutableStateOf<EpisodeDetail?>(null) }
    var anime by remember { mutableStateOf<AnimeDetail?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var selectedStream by remember { mutableStateOf<Stream?>(null) }
    var startPosition by remember { mutableLongStateOf(0L) }
    var currentPosition by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var fullscreen by remember { mutableStateOf(false) }

    suspend fun load() {
        loading = true
        error = null
        runCatching { repo.api.episode(episodeSlug) }
            .onSuccess { ep ->
                episode = ep
                startPosition = repo.resumePosition(episodeSlug)
                val preferred = repo.preferQuality
                selectedStream = ep.streams.firstOrNull { it.quality.equals(preferred, true) }
                    ?: ep.streams.firstOrNull { it.quality == "720p" }
                    ?: ep.streams.firstOrNull()
                ep.animeSlug?.let { slug ->
                    runCatching { repo.api.detail(slug) }
                        .onSuccess { anime = it }
                }
            }
            .onFailure { error = it.message }
        loading = false
    }

    LaunchedEffect(episodeSlug) {
        anime = null
        currentPosition = 0L
        duration = 0L
        fullscreen = false
        load()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(KyoraBackground)
    ) {
        when {
            loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                LoadingDots()
            }

            error != null -> ErrorState(
                message = error!!,
                onRetry = { scope.launch { load() } },
            )

            episode != null -> {
                val ep = episode!!
                val stream = selectedStream
                val episodes = anime?.episodes.orEmpty()

                Column(Modifier.fillMaxSize()) {
                    if (stream != null) {
                        KyoraVideoPlayer(
                            streamUrl = stream.url,
                            streams = ep.streams,
                            downloads = ep.downloads,
                            title = anime?.title ?: ep.animeTitle ?: "Kyora",
                            episodeLabel = "Ep ${ep.episode ?: "-"}",
                            startPositionMs = startPosition,
                            episodes = episodes,
                            currentEpisodeSlug = episodeSlug,
                            hasNext = nextEpisodeSlug(anime, episodeSlug) != null,
                            hasPrev = prevEpisodeSlug(anime, episodeSlug) != null,
                            isFullscreen = fullscreen,
                            onFullscreenChange = { fullscreen = it },
                            onSelectQuality = { chosen ->
                                if (chosen.url != stream.url) {
                                    startPosition = currentPosition
                                    selectedStream = chosen
                                    repo.preferQuality = chosen.quality
                                }
                            },
                            onSelectEpisode = { onOpenEpisode(it.slug) },
                            onNext = {
                                nextEpisodeSlug(anime, episodeSlug)?.let { onOpenEpisode(it) }
                            },
                            onPrev = {
                                prevEpisodeSlug(anime, episodeSlug)?.let { onOpenEpisode(it) }
                            },
                            onBack = onBack,
                            onProgress = { pos, dur ->
                                currentPosition = pos
                                duration = dur
                                repo.saveProgress(
                                    HistoryEntry(
                                        episodeSlug = episodeSlug,
                                        animeSlug = ep.animeSlug ?: "",
                                        animeTitle = anime?.title ?: ep.animeTitle ?: "",
                                        episodeTitle = "Episode ${ep.episode ?: "-"}",
                                        poster = anime?.poster,
                                        positionMs = pos,
                                        durationMs = dur,
                                        updatedAt = System.currentTimeMillis(),
                                    )
                                )
                            },
                            onEnded = {
                                val next = nextEpisodeSlug(anime, episodeSlug)
                                if (next != null && repo.autoplayNext) onOpenEpisode(next)
                            },
                            modifier = if (fullscreen) Modifier.weight(1f) else Modifier,
                        )
                    } else {
                        NoStreamPanel(onRetry = { scope.launch { load() } })
                    }

                    // Halaman di bawah pemutar disembunyikan selama layar penuh.
                    if (!fullscreen) {
                        LazyColumn(
                            Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentPadding = PaddingValues(bottom = 110.dp),
                        ) {
                            item {
                                Column(Modifier.padding(horizontal = 16.dp)) {
                                    Spacer(Modifier.height(16.dp))

                                    Text(
                                        anime?.title ?: ep.animeTitle ?: ep.title,
                                        color = KyoraForeground,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        lineHeight = 25.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "Episode ${ep.episode ?: "-"}",
                                        color = KyoraMutedForeground,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                    )

                                    ep.animeSlug?.let { slug ->
                                        Spacer(Modifier.height(8.dp))
                                        Row(
                                            Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { onOpenAnime(slug) },
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                "Lihat detail anime",
                                                color = KyoraPrimary,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                            Spacer(Modifier.width(3.dp))
                                            Icon(
                                                KyoraIcons.ChevronRight,
                                                contentDescription = null,
                                                tint = KyoraPrimary,
                                                modifier = Modifier.size(14.dp),
                                            )
                                        }
                                    }

                                    if (episodes.isNotEmpty()) {
                                        Spacer(Modifier.height(24.dp))
                                        Row(
                                            Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(
                                                KyoraIcons.PlaylistPlay,
                                                contentDescription = null,
                                                tint = KyoraPrimary,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                "Daftar Episode",
                                                color = KyoraForeground,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            Spacer(Modifier.weight(1f))
                                            Text(
                                                "${episodes.size} episode",
                                                color = KyoraMutedForeground,
                                                fontSize = 10.5.sp,
                                            )
                                        }
                                        Spacer(Modifier.height(12.dp))
                                        EpisodeRow(
                                            episodes = episodes,
                                            currentSlug = episodeSlug,
                                            onSelect = { onOpenEpisode(it.slug) },
                                        )
                                    }

                                    Spacer(Modifier.height(26.dp))
                                    Column(
                                        Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Text(
                                            "Powered by Gxyenn · VelyDocs",
                                            color = KyoraMutedForeground.copy(alpha = 0.75f),
                                            fontSize = 10.sp,
                                        )
                                    }
                                    Spacer(Modifier.height(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Daftar episode sebagai baris tombol angka yang bisa digeser.
 * Episode yang sedang diputar disorot dan otomatis digulirkan ke posisi terlihat.
 */
@Composable
private fun EpisodeRow(
    episodes: List<Episode>,
    currentSlug: String,
    onSelect: (Episode) -> Unit,
) {
    val listState = rememberLazyListState()
    val currentIndex = episodes.indexOfFirst { it.slug == currentSlug }

    LaunchedEffect(currentSlug, episodes.size) {
        if (currentIndex >= 0) {
            listState.animateScrollToItem((currentIndex - 2).coerceAtLeast(0))
        }
    }

    LazyRow(
        state = listState,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
        contentPadding = PaddingValues(vertical = 2.dp),
    ) {
        items(episodes, key = { it.slug }) { ep ->
            val isCurrent = ep.slug == currentSlug
            val bg by animateColorAsState(
                targetValue = if (isCurrent) KyoraPrimary else KyoraCard,
                label = "epBg",
            )
            val fg by animateColorAsState(
                targetValue = if (isCurrent) KyoraPrimaryForeground else KyoraForeground,
                label = "epFg",
            )
            Box(
                Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(50))
                    .background(bg)
                    .border(
                        1.dp,
                        if (isCurrent) KyoraPrimary else KyoraBorder,
                        RoundedCornerShape(50),
                    )
                    .clickable { onSelect(ep) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = ep.number ?: ep.title.filter { it.isDigit() }.ifBlank { "?" },
                    color = fg,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

/** Panel pengganti pemutar ketika episode tidak menyediakan berkas video. */
@Composable
private fun NoStreamPanel(onRetry: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .height(220.dp)
            .background(Color.Black),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            KyoraIcons.BrokenImage,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.45f),
            modifier = Modifier.size(28.dp),
        )
        Spacer(Modifier.height(10.dp))
        Text(
            "Berkas video untuk episode ini tidak tersedia",
            color = Color.White.copy(alpha = 0.8f),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
        )
        Spacer(Modifier.height(3.dp))
        Text(
            "Coba muat ulang, atau pilih episode lain di daftar bawah.",
            color = Color.White.copy(alpha = 0.5f),
            fontSize = 10.5.sp,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(14.dp))
        Box(
            Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(Color.White.copy(alpha = 0.14f))
                .clickable { onRetry() }
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(
                "Muat Ulang",
                color = Color.White,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

private fun nextEpisodeSlug(anime: AnimeDetail?, current: String): String? {
    val list = anime?.episodes ?: return null
    val index = list.indexOfFirst { it.slug == current }
    if (index < 0 || index >= list.lastIndex) return null
    return list[index + 1].slug
}

private fun prevEpisodeSlug(anime: AnimeDetail?, current: String): String? {
    val list = anime?.episodes ?: return null
    val index = list.indexOfFirst { it.slug == current }
    if (index <= 0) return null
    return list[index - 1].slug
}
