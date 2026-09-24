package com.kyora.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.KyoraApplication
import com.kyora.app.data.AnimeDetail
import com.kyora.app.data.DownloadQuality
import com.kyora.app.data.EpisodeDetail
import com.kyora.app.data.HistoryEntry
import com.kyora.app.data.Stream
import com.kyora.app.player.KyoraVideoPlayer
import com.kyora.app.ui.components.ErrorState
import com.kyora.app.ui.components.LoadingDots
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraAccent
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import kotlinx.coroutines.launch

/**
 * Layar tonton. Player dirender penuh di bagian atas (full-bleed), lalu metadata,
 * pemilih kualitas, daftar download, dan daftar episode di bawahnya.
 */
@Composable
fun WatchScreen(
    episodeSlug: String,
    onOpenAnime: (String) -> Unit,
    onOpenEpisode: (String) -> Unit,
    onBack: () -> Unit,
) {
    val repo = KyoraApplication.repo
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var episode by remember { mutableStateOf<EpisodeDetail?>(null) }
    var anime by remember { mutableStateOf<AnimeDetail?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var selectedStream by remember { mutableStateOf<Stream?>(null) }
    var showDownloads by remember { mutableStateOf(false) }
    var showQuality by remember { mutableStateOf(false) }
    var startPosition by remember { mutableLongStateOf(0L) }
    var currentPosition by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }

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
        load()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(KyoraForeground.copy(alpha = 0f))
            .background(com.kyora.app.ui.theme.KyoraBackground)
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

                LazyColumn(Modifier.fillMaxSize()) {
                    item {
                        if (stream != null) {
                            KyoraVideoPlayer(
                                streamUrl = stream.url,
                                streams = ep.streams,
                                title = anime?.title ?: ep.animeTitle ?: "Kyora",
                                episodeLabel = "Episode ${ep.episode ?: "-"}",
                                startPositionMs = startPosition,
                                episodes = anime?.episodes.orEmpty(),
                                currentEpisodeSlug = episodeSlug,
                                hasNext = nextEpisodeSlug(anime, episodeSlug) != null,
                                hasPrev = prevEpisodeSlug(anime, episodeSlug) != null,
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
                            )
                        } else {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(210.dp)
                                    .background(Color.Black),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    "Stream tidak tersedia untuk episode ini",
                                    color = Color.White.copy(alpha = 0.7f),
                                    fontSize = 12.sp,
                                )
                            }
                        }
                    }

                    item {
                        Column(Modifier.padding(horizontal = 16.dp)) {
                            Spacer(Modifier.height(14.dp))
                            Text(
                                anime?.title ?: ep.animeTitle ?: ep.title,
                                color = KyoraForeground,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                lineHeight = 19.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(5.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "EP ${ep.episode ?: "-"}",
                                    color = KyoraPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                ep.animeSlug?.let { slug ->
                                    Text(
                                        "  ·  ",
                                        color = KyoraMutedForeground.copy(alpha = 0.4f),
                                        fontSize = 11.sp,
                                    )
                                    Text(
                                        ep.animeTitle ?: anime?.title ?: "",
                                        color = KyoraMutedForeground,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.clickable { onOpenAnime(slug) },
                                    )
                                }
                            }

                            Spacer(Modifier.height(14.dp))

                            // Toolbar: kualitas & download.
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                item {
                                    ToolbarButton(
                                        icon = KyoraIcons.HighQuality,
                                        label = stream?.quality ?: "Kualitas",
                                        active = showQuality,
                                        onClick = { showQuality = !showQuality; showDownloads = false },
                                    )
                                }
                                if (ep.downloads.isNotEmpty()) {
                                    item {
                                        ToolbarButton(
                                            icon = KyoraIcons.Download,
                                            label = "Download",
                                            active = showDownloads,
                                            onClick = {
                                                showDownloads = !showDownloads
                                                showQuality = false
                                            },
                                        )
                                    }
                                }
                            }

                            AnimatedVisibility(
                                visible = showQuality,
                                enter = fadeIn() + slideInVertically { -it / 4 },
                                exit = fadeOut() + slideOutVertically { -it / 4 },
                            ) {
                                Column(Modifier.padding(top = 10.dp)) {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(ep.streams, key = { it.url }) { s ->
                                            QualityChip(
                                                label = s.quality,
                                                selected = s.url == stream?.url,
                                                onClick = {
                                                    if (s.url != stream?.url) {
                                                        startPosition = currentPosition
                                                        selectedStream = s
                                                        repo.preferQuality = s.quality
                                                    }
                                                    showQuality = false
                                                },
                                            )
                                        }
                                    }
                                }
                            }

                            AnimatedVisibility(
                                visible = showDownloads && ep.downloads.isNotEmpty(),
                                enter = fadeIn() + slideInVertically { -it / 4 },
                                exit = fadeOut() + slideOutVertically { -it / 4 },
                            ) {
                                Column(
                                    Modifier.padding(top = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    ep.downloads.forEach { dq ->
                                        DownloadGroup(dq) { url ->
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(18.dp))

                            val episodes = anime?.episodes.orEmpty()
                            if (episodes.isNotEmpty()) {
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 10.dp),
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
                                        "Semua Episode",
                                        color = KyoraForeground,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Spacer(Modifier.width(7.dp))
                                    Text(
                                        "${episodes.size} episode",
                                        color = KyoraMutedForeground,
                                        fontSize = 10.5.sp,
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                    episodes.chunked(3).forEach { row ->
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            row.forEach { e ->
                                                val isCurrent = e.slug == episodeSlug
                                                Row(
                                                    Modifier
                                                        .weight(1f)
                                                        .clip(RoundedCornerShape(11.dp))
                                                        .background(
                                                            if (isCurrent)
                                                                KyoraPrimary.copy(alpha = 0.16f)
                                                            else KyoraCard
                                                        )
                                                        .border(
                                                            1.dp,
                                                            if (isCurrent)
                                                                KyoraPrimary.copy(alpha = 0.45f)
                                                            else KyoraBorder,
                                                            RoundedCornerShape(11.dp),
                                                        )
                                                        .clickable { onOpenEpisode(e.slug) }
                                                        .padding(vertical = 10.dp),
                                                    horizontalArrangement = Arrangement.Center,
                                                ) {
                                                    Text(
                                                        "EP ${e.number ?: "?"}",
                                                        color = if (isCurrent) KyoraPrimary
                                                        else KyoraForeground,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                    )
                                                }
                                            }
                                            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(28.dp))
                            Text(
                                "API by Gxyenn • VelyDocs  ·  Sumber: Kuramanime",
                                color = KyoraMutedForeground.copy(alpha = 0.7f),
                                fontSize = 10.sp,
                            )
                            Spacer(Modifier.height(110.dp))
                        }
                    }
                }
            }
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

@Composable
private fun ToolbarButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (active) KyoraPrimary.copy(alpha = 0.16f) else KyoraCard)
            .border(
                1.dp,
                if (active) KyoraPrimary.copy(alpha = 0.4f) else KyoraBorder,
                RoundedCornerShape(12.dp),
            )
            .clickable { onClick() }
            .padding(horizontal = 13.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = if (active) KyoraPrimary else KyoraForeground,
            modifier = Modifier.size(15.dp),
        )
        Spacer(Modifier.width(7.dp))
        Text(
            label,
            color = if (active) KyoraPrimary else KyoraForeground,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun QualityChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(11.dp))
            .background(if (selected) KyoraPrimary else KyoraCard)
            .border(
                1.dp,
                if (selected) KyoraPrimary else KyoraBorder,
                RoundedCornerShape(11.dp),
            )
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 9.dp)
    ) {
        Text(
            label,
            color = if (selected) Color.White else KyoraForeground,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun DownloadGroup(group: DownloadQuality, onOpen: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(KyoraCard)
            .border(1.dp, KyoraBorder.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .padding(horizontal = 13.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                group.quality,
                color = KyoraForeground,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            Text(
                "${group.links.size} server",
                color = KyoraMutedForeground,
                fontSize = 10.sp,
            )
        }
        AnimatedVisibility(visible = expanded) {
            Column(Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                group.links.forEach { link ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(9.dp))
                            .clickable { onOpen(link.url) }
                            .padding(horizontal = 9.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            link.host,
                            color = KyoraForeground,
                            fontSize = 11.5.sp,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            KyoraIcons.OpenInNew,
                            contentDescription = "Buka",
                            tint = KyoraMutedForeground,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
        }
    }
}
