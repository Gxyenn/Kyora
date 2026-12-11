package com.kyora.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import coil.request.ImageRequest
import com.kyora.app.ui.components.supportsBlur
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kyora.app.KyoraApplication
import com.kyora.app.data.Anime
import com.kyora.app.data.AnimeDetail
import com.kyora.app.data.Episode
import com.kyora.app.data.HistoryEntry
import com.kyora.app.data.KyoraDownloads
import com.kyora.app.data.UnduhanPermintaan
import com.kyora.app.ui.components.kyoraAmbientGlow
import com.kyora.app.ui.components.AnimeCard
import com.kyora.app.ui.components.AnimeInfoSheet
import com.kyora.app.ui.components.ErrorState
import com.kyora.app.ui.components.GenreChip
import com.kyora.app.ui.components.GenreChips
import com.kyora.app.ui.components.InfoChip
import com.kyora.app.ui.components.InfoRow
import com.kyora.app.ui.components.KyoraTopBar
import com.kyora.app.ui.components.SectionHeader
import com.kyora.app.ui.components.kyoraBackdropBrush
import com.kyora.app.ui.components.softBlur
import com.kyora.app.data.ringkasPesan
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraAccent
import com.kyora.app.ui.theme.KyoraBackground
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraChatAccent
import com.kyora.app.ui.theme.KyoraChatTo
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraGold
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraViolet
import com.kyora.app.ui.theme.KyoraVioletDeep
import com.kyora.app.ui.theme.KyoraVioletSoft
import com.kyora.app.ui.theme.kyoraFieldStyle
import kotlinx.coroutines.launch
import com.kyora.app.ui.theme.kacaCair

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
    // Riwayat tonton (episode lanjutan + penanda ditonton) diambil terpisah dari detail anime.
    // Selama belum siap, tombol "Tonton/Lanjutkan" berupa skeleton — bukan "Tonton Sekarang" yang
    // mendadak berubah jadi "Lanjutkan • EP x".
    var riwayatSiap by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var synopsisExpanded by remember { mutableStateOf(false) }
    var isFavourite by remember { mutableStateOf(repo.isFavourite(slug)) }
    var resumeEpisode by remember { mutableStateOf<Episode?>(null) }
    // Semua episode yang pernah ditonton (bukan hanya yang terakhir) — dipakai menandai daftar.
    var ditonton by remember { mutableStateOf<Map<String, HistoryEntry>>(emptyMap()) }
    var showInfo by remember { mutableStateOf(false) }

    // Unduhan. Panel pemilihan dibuka dari tombol di sebelah "Tonton Sekarang"; [tugasUnduhan]
    // dinaikkan setiap kali ada episode masuk antrean supaya penanda "sudah ada di perangkat"
    // ikut disegarkan tanpa perlu menutup halaman.
    var showUnduh by remember { mutableStateOf(false) }
    var tugasUnduhan by remember { mutableStateOf(0) }
    val appContext = androidx.compose.ui.platform.LocalContext.current

    val sudahTerunduh = remember(detail, tugasUnduhan, KyoraDownloads.siap) {
        if (!KyoraDownloads.siap) emptySet()
        else KyoraDownloads.store.tasks.filter { it.tersedia() }.map { it.episodeSlug }.toSet()
    }

    /**
     * Masukkan episode terpilih ke antrean unduhan.
     *
     * URL stream **tidak** disalin di sini: [KyoraDownloads] mengambilnya sendiri saat episode itu
     * benar-benar diunduh, memakai endpoint episode yang sama dengan pemutar. Alasannya praktis —
     * tautan stream di dalamnya membawa token yang bisa kedaluwarsa, jadi menyimpannya lebih dulu
     * justru berisiko membuat unduhan menunjuk ke tautan mati.
     */
    fun mulaiUnduh(episodes: List<Episode>, kualitas: String) {
        val d = detail ?: return
        val masuk = KyoraDownloads.antrekan(
            episodes.map { ep ->
                UnduhanPermintaan(
                    animeSlug = d.slug,
                    animeTitle = d.title,
                    poster = d.poster,
                    episode = ep,
                    streams = emptyList(),
                    headers = emptyMap(),
                    preferensi = kualitas,
                )
            }
        )
        tugasUnduhan++
        android.widget.Toast.makeText(
            appContext,
            if (masuk > 0) "Mengunduh $masuk episode · $kualitas"
            else "Episode itu sudah ada di perangkat",
            android.widget.Toast.LENGTH_SHORT,
        ).show()
        showUnduh = false
    }

    suspend fun load() {
        loading = true
        riwayatSiap = false
        error = null
        // Simpanan perangkat tampil dulu supaya halaman terasa instan; versi terbaru menyusul.
        runCatching { repo.detailTersimpan(slug) }.getOrNull()?.let {
            detail = it
            loading = false
        }
        runCatching { repo.detailAnime(slug) }
            .onSuccess {
                if (it == null) {
                    // Detail tidak tersedia.
                    detail = null
                    error = "Anime ini tidak tersedia di Kyora."
                    loading = false
                    return@onSuccess
                }
                // Detail ditampilkan lebih dulu (loading = false di bawah); riwayat menyusul.
                detail = it
                loading = false
                resumeEpisode = repo.historyFor(slug)?.let { h ->
                    it.episodes.firstOrNull { e -> e.slug == h.episodeSlug }
                }
                ditonton = repo.watchedEpisodes(slug)
            }
            .onFailure {
                if (detail == null) error = it.message
                else {
                    resumeEpisode = repo.historyFor(slug)?.let { h ->
                        detail?.episodes?.firstOrNull { e -> e.slug == h.episodeSlug }
                    }
                    ditonton = repo.watchedEpisodes(slug)
                }
            }
        loading = false
        riwayatSiap = true
    }

    LaunchedEffect(slug) { load() }

    val listState = rememberLazyListState()
    val density = androidx.compose.ui.platform.LocalDensity.current
    val heroPx = with(density) { HERO_GULIR.toPx() }
    // 0 → hero penuh terlihat, 1 → hero sudah tergulir (bilah atas jadi solid dan judul muncul).
    val progres by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) 1f
            else (listState.firstVisibleItemScrollOffset / heroPx).coerceIn(0f, 1f)
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .kyoraAmbientGlow()
    ) {
        // Latar: poster penuh yang di-blur, ikut bergulir pelan dan larut ke warna latar di bawah.
        DetailBackdrop(poster = detail?.poster, listState = listState)

        when {
            loading -> DetailSkeleton()
            error != null -> Column(Modifier.fillMaxSize()) {
                Spacer(Modifier.statusBarsPadding().height(64.dp))
                ErrorState(message = error!!, onRetry = { scope.launch { load() } })
            }
            detail != null -> {
                val d = detail!!
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 108.dp),
                ) {
                    // Poster di tengah + judul, info, dan genre.
                    item(key = "hero") { DetailHero(d, onOpenGenre) }

                    // Kartu "Lanjutkan Menonton" (atau "Mulai Menonton" kalau belum pernah nonton).
                    item(key = "aksi") {
                        val target = resumeEpisode ?: d.episodes.lastOrNull()
                        Body {
                            if (!riwayatSiap) {
                                Sk(Modifier.fillMaxWidth().height(LANJUT_H), radius = 22.dp)
                            } else if (target != null) {
                                val entry = ditonton[target.slug]
                                val namaEpisode = target.number?.let { "Episode $it" } ?: target.title
                                if (resumeEpisode != null) {
                                    // Sudah pernah nonton → kartu "Lanjutkan Menonton".
                                    LanjutCard(
                                        poster = d.poster,
                                        judul = "Lanjutkan Menonton",
                                        subjudul = if (entry != null && entry.durationMs > 0)
                                            "$namaEpisode · ${waktuTonton(entry.positionMs)} / ${waktuTonton(entry.durationMs)}"
                                        else namaEpisode,
                                        progres = if (entry != null && entry.positionMs > 0) entry.progress else null,
                                        onClick = { onWatch(target) },
                                    )
                                } else {
                                    // Belum pernah nonton → tombol "Tonton Sekarang" (episode pertama).
                                    PlayButton(label = "Tonton Sekarang", onClick = { onWatch(target) })
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                        }
                    }

                    if (!d.synopsis.isNullOrBlank()) {
                        item(key = "sinopsis") {
                            Body {
                                SinopsisCard(
                                    teks = d.synopsis!!,
                                    expanded = synopsisExpanded,
                                    onToggle = { synopsisExpanded = !synopsisExpanded },
                                )
                                Spacer(Modifier.height(22.dp))
                            }
                        }
                    }

                    if (d.related.isNotEmpty() || d.recommendations.isNotEmpty()) {
                        item(key = "rail") {
                            Body {
                                CollapsibleRail(
                                    title = "Anime Terkait",
                                    count = d.related.size,
                                    items = d.related,
                                    onOpen = { onOpenAnimeSlug(it.slug) },
                                )
                                if (d.related.isNotEmpty() && d.recommendations.isNotEmpty()) {
                                    Spacer(Modifier.height(10.dp))
                                }
                                CollapsibleRail(
                                    title = "Rekomendasi",
                                    count = d.recommendations.size,
                                    items = d.recommendations,
                                    onOpen = { onOpenAnimeSlug(it.slug) },
                                )
                                Spacer(Modifier.height(22.dp))
                            }
                        }
                    }

                    if (d.episodes.isNotEmpty()) {
                        item(key = "episode") {
                            Body {
                                EpisodeSection(
                                    episodes = d.episodes,
                                    poster = d.poster,
                                    ditonton = ditonton,
                                    resumeSlug = resumeEpisode?.slug,
                                    jumlahTerunduh = sudahTerunduh.size,
                                    onUnduh = { showUnduh = true },
                                    onSelect = onWatch,
                                )
                                Spacer(Modifier.height(24.dp))
                            }
                        }
                    }

                }
            }
        }

        DetailTopBar(
            title = detail?.title ?: "",
            progres = if (detail == null) 0f else progres,
            tersimpan = isFavourite,
            infoTersedia = detail != null,
            onBack = onBack,
            onInfo = { showInfo = true },
            onSimpan = {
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
        )
    }

    // Sheet informasi anime — dibuka dari ikon tanda seru di kanan atas hero.
    if (showInfo) {
        detail?.let { anime ->
            AnimeInfoSheet(detail = anime, onDismiss = { showInfo = false })
        }
    }

    // Panel unduhan: pilih episode (satu per satu atau semua) → pilih kualitas → unduh.
    if (showUnduh) {
        detail?.let { anime ->
            com.kyora.app.ui.components.DownloadPickerSheet(
                detail = anime,
                episodeAwal = resumeEpisode ?: anime.episodes.lastOrNull(),
                sudahTerunduh = sudahTerunduh,
                onConfirm = { eps, q -> mulaiUnduh(eps, q) },
                onDismiss = { showUnduh = false },
            )
        }
    }
}

/** Tinggi latar poster blur, jarak gulir sampai bilah atas solid, dan tinggi kartu lanjut. */
private val BACKDROP_H = 560.dp
private val HERO_GULIR = 300.dp
private val LANJUT_H = 80.dp

/** Pembungkus isi di bawah hero: transparan (latar poster blur tetap terlihat) + margin kiri-kanan. */
@Composable
private fun Body(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        content = content,
    )
}

/**
 * Latar halaman: poster penuh yang di-blur lalu ditutup gradasi warna latar — tidak sampai
 * pekat di atas supaya warna posternya masih terasa, dan larut penuh ke warna latar di bawah.
 * Ikut bergulir pelan (parallax) lalu hilang saat hero sudah lewat.
 */
@Composable
private fun DetailBackdrop(poster: String?, listState: LazyListState) {
    if (poster.isNullOrBlank()) return
    val konteks = androidx.compose.ui.platform.LocalContext.current
    Box(
        Modifier
            .fillMaxWidth()
            .height(BACKDROP_H)
            .graphicsLayer {
                translationY =
                    if (listState.firstVisibleItemIndex == 0)
                        -listState.firstVisibleItemScrollOffset * 0.55f
                    else -size.height
            },
    ) {
        if (supportsBlur) {
            AsyncImage(
                model = poster,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().softBlur(32.dp),
            )
        } else {
            // Android < 12 tidak punya blur GPU: minta gambar mungil lalu biarkan membesar halus.
            AsyncImage(
                model = ImageRequest.Builder(konteks).data(poster).size(48, 72).crossfade(true).build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                filterQuality = FilterQuality.Medium,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to KyoraBackground.copy(alpha = 0.50f),
                        0.45f to KyoraBackground.copy(alpha = 0.68f),
                        1f to KyoraBackground,
                    )
                ),
        )
    }
}

/**
 * Hero: poster di tengah dengan lencana skor, lalu judul, baris info (studio | tipe | status |
 * rilis), dan chip genre — semuanya rata tengah.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailHero(
    d: AnimeDetail,
    onOpenGenre: (com.kyora.app.data.Genre) -> Unit,
) {
    var semuaGenre by rememberSaveable(d.slug) { mutableStateOf(false) }
    Column(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 60.dp, bottom = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .fillMaxWidth(0.42f)
                .aspectRatio(0.66f),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(26.dp))
                    .background(KyoraCard),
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
            d.score?.takeIf { it.isNotBlank() }?.let { skor ->
                Row(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 10.dp, end = 10.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.58f))
                        .padding(horizontal = 9.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(KyoraIcons.Star, contentDescription = null, tint = KyoraGold, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(skor, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Text(
            com.kyora.app.data.judulTampil(d),
            color = Color.White,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 28.sp,
            textAlign = TextAlign.Center,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
        if (!d.japaneseTitle.isNullOrBlank()) {
            Spacer(Modifier.height(3.dp))
            Text(
                d.japaneseTitle!!,
                color = Color.White.copy(alpha = 0.55f),
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // Studio (berwarna aksen) | tipe | status | tanggal rilis.
        val studio = d.studio?.trim()?.takeIf { it.isNotEmpty() }
        val rilis = d.aired?.replace(Regex("\\s+"), " ")?.trim()?.takeIf { it.isNotEmpty() && it.length <= 28 }
        val lain = listOfNotNull(d.type, d.status, rilis).filter { it.isNotBlank() }
        if (studio != null || lain.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = buildAnnotatedString {
                    var awal = true
                    if (studio != null) {
                        withStyle(SpanStyle(color = KyoraVioletSoft, fontWeight = FontWeight.SemiBold)) {
                            append(studio)
                        }
                        awal = false
                    }
                    lain.forEach { s ->
                        if (!awal) append("  |  ")
                        append(s)
                        awal = false
                    }
                },
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 13.5.sp,
                lineHeight = 20.sp,
                textAlign = TextAlign.Center,
            )
        }

        if (d.genres.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val tampil = if (semuaGenre) d.genres else d.genres.take(GENRE_RINGKAS)
                tampil.forEach { g -> GenrePil(g.name, onClick = { onOpenGenre(g) }) }
                if (d.genres.size > GENRE_RINGKAS) {
                    GenrePil(
                        if (semuaGenre) "Sembunyikan" else "+${d.genres.size - GENRE_RINGKAS}",
                        aksen = true,
                        onClick = { semuaGenre = !semuaGenre },
                    )
                }
            }
        }
    }
}

/** Jumlah genre yang tampil sebelum "+N" diketuk. */
private const val GENRE_RINGKAS = 3

@Composable
private fun GenrePil(label: String, aksen: Boolean = false, onClick: () -> Unit) {
    Text(
        label,
        color = if (aksen) KyoraVioletSoft else Color.White.copy(alpha = 0.88f),
        fontSize = 12.5.sp,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.11f))
            .clickable { onClick() }
            .padding(horizontal = 13.dp, vertical = 6.dp),
    )
}

/**
 * Kartu "Lanjutkan Menonton": gambar mini dengan tombol putar di kiri, judul + episode dan posisi
 * terakhir di tengah, tombol putar berwarna aksen di kanan.
 */
@Composable
private fun LanjutCard(
    poster: String?,
    judul: String,
    subjudul: String,
    progres: Float?,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(KyoraCard)
            .clickable { onClick() }
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(width = 96.dp, height = 60.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(KyoraCard),
        ) {
            if (poster != null) {
                AsyncImage(
                    model = poster,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alignment = BiasAlignment(0f, -0.4f),
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.30f)))
            Box(
                Modifier
                    .align(Alignment.Center)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color.White),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    KyoraIcons.PlayArrow,
                    contentDescription = null,
                    tint = KyoraBackground,
                    modifier = Modifier.size(18.dp),
                )
            }
            if (progres != null) {
                Box(
                    Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(Color.White.copy(alpha = 0.25f)),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(progres.coerceIn(0.03f, 1f))
                            .height(3.dp)
                            .background(KyoraPrimary),
                    )
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                judul,
                color = KyoraForeground,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                subjudul,
                color = Color.White.copy(alpha = 0.62f),
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(10.dp))
        Box(
            Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(KyoraPrimary),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                KyoraIcons.PlayArrow,
                contentDescription = "Putar",
                tint = Color.White,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

/**
 * Kartu sinopsis. Teks dipotong 4 baris dengan ujung bawah memudar; ketuk kartu atau
 * "Lihat Selengkapnya" untuk membentangkan.
 */
@Composable
private fun SinopsisCard(teks: String, expanded: Boolean, onToggle: () -> Unit) {
    val panjang = teks.length > 160
    val pudar = panjang && !expanded
    Column(
        Modifier
            .fillMaxWidth()
            .animateContentSize()
            .clip(RoundedCornerShape(22.dp))
            .background(KyoraCard)
            .then(if (panjang) Modifier.clickable { onToggle() } else Modifier)
            .padding(horizontal = 18.dp, vertical = 16.dp),
    ) {
        Text(
            "Sinopsis",
            color = KyoraForeground,
            fontSize = 19.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = teks,
            color = Color.White.copy(alpha = 0.85f),
            fontSize = 14.5.sp,
            lineHeight = 22.sp,
            maxLines = if (expanded) Int.MAX_VALUE else 4,
            overflow = if (pudar) TextOverflow.Clip else TextOverflow.Ellipsis,
            modifier = if (pudar) {
                Modifier
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color.Black, Color.Transparent),
                                startY = size.height - 46.dp.toPx(),
                                endY = size.height,
                            ),
                            blendMode = BlendMode.DstIn,
                        )
                    }
            } else Modifier,
        )
        if (panjang) {
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (expanded) "Sembunyikan" else "Lihat Selengkapnya",
                    color = KyoraVioletSoft,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.width(4.dp))
                Icon(
                    KyoraIcons.ChevronRight,
                    contentDescription = null,
                    tint = KyoraVioletSoft,
                    modifier = Modifier
                        .size(18.dp)
                        .rotate(if (expanded) -90f else 90f),
                )
            }
        }
    }
}

/**
 * Bilah atas mengambang di atas hero: panah kembali polos, tombol "Simpan" berbentuk pil dengan
 * ikon bookmark, dan tombol info bulat. Saat halaman digulir ([progres] → 1) latarnya menjadi
 * solid dan judul anime muncul di antara panah dan tombol.
 */
@Composable
private fun DetailTopBar(
    title: String,
    progres: Float,
    tersimpan: Boolean,
    infoTersedia: Boolean,
    onBack: () -> Unit,
    onInfo: () -> Unit,
    onSimpan: () -> Unit,
) {
    Box(
        Modifier
            .fillMaxWidth()
            .background(KyoraBackground.copy(alpha = progres * 0.96f)),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable { onBack() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    KyoraIcons.ArrowBack,
                    contentDescription = "Kembali",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                title,
                color = KyoraForeground.copy(alpha = progres),
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            SimpanPil(tersimpan = tersimpan, onClick = onSimpan)
            if (infoTersedia) {
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                        .clickable { onInfo() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        KyoraIcons.Info,
                        contentDescription = "Informasi anime",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
        // Garis tipis di dasar bilah, muncul bersama latar solidnya.
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(1.dp)
                .background(Color.White.copy(alpha = 0.07f * progres)),
        )
    }
}

/** Tombol "Simpan": ikon bookmark (bukan hati). Terisi dan berwarna aksen kalau sudah disimpan. */
@Composable
private fun SimpanPil(tersimpan: Boolean, onClick: () -> Unit) {
    val latar by androidx.compose.animation.animateColorAsState(
        if (tersimpan) KyoraPrimary.copy(alpha = 0.34f) else Color.White.copy(alpha = 0.14f),
        label = "simpanLatar",
    )
    Row(
        Modifier
            .height(40.dp)
            .clip(RoundedCornerShape(50))
            .background(latar)
            .clickable { onClick() }
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            if (tersimpan) KyoraIcons.Bookmark else KyoraIcons.BookmarkBorder,
            contentDescription = if (tersimpan) "Hapus dari simpanan" else "Simpan",
            tint = Color.White,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(7.dp))
        Text(
            if (tersimpan) "Tersimpan" else "Simpan",
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

/**
 * Satu seksi anime (terkait / rekomendasi).
 *
 * **Terbuka sejak awal** supaya langsung kelihatan; tetap bisa disembunyikan, dan pilihannya
 * diingat per judul seksi.
 */
@Composable
private fun CollapsibleRail(
    title: String,
    count: Int,
    items: List<Anime>,
    onOpen: (Anime) -> Unit,
) {
    if (items.isEmpty()) return
    // Kunci berdasarkan judul seksi supaya "Terkait" dan "Rekomendasi" punya keadaan sendiri.
    var expanded by rememberSaveable(title) { mutableStateOf(true) }

    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable { expanded = !expanded }
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(width = 5.dp, height = 24.dp)
                    .clip(RoundedCornerShape(50))
                    .background(com.kyora.app.ui.theme.KyoraPrimaryBrush),
            )
            Spacer(Modifier.width(10.dp))
            Text(
                title,
                color = KyoraForeground,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                "$count",
                color = KyoraPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(KyoraPrimary.copy(alpha = 0.15f))
                    .padding(horizontal = 9.dp, vertical = 2.dp),
            )
            Spacer(Modifier.weight(1f))
            Icon(
                KyoraIcons.ChevronRight,
                contentDescription = if (expanded) "Sembunyikan" else "Tampilkan",
                tint = KyoraPrimary,
                modifier = Modifier
                    .size(22.dp)
                    .rotate(if (expanded) 90f else 0f),
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(240, easing = EaseOutCubic)) + fadeIn(tween(200)),
            exit = shrinkVertically(tween(180)) + fadeOut(tween(140)),
        ) {
            Column {
                Spacer(Modifier.height(8.dp))
                RelatedRail(list = items, onOpen = onOpen)
            }
        }
    }
}

/** Berapa anime terkait / rekomendasi yang tampil sebelum "Lihat semua". */
private const val RELASI_RINGKAS = 4

/** Daftar anime terkait / rekomendasi memakai kartu daftar kompak yang sama dengan Home. */
@Composable
private fun RelatedRail(list: List<Anime>, onOpen: (Anime) -> Unit) {
    var semua by remember { mutableStateOf(false) }
    val tampil = if (semua) list else list.take(RELASI_RINGKAS)
    Column(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        tampil.forEach { anime ->
            com.kyora.app.ui.components.AnimeListRow(
                anime = anime,
                onClick = { onOpen(anime) },
                tepi = 0.dp,
                kompak = true,
            )
        }
        if (list.size > RELASI_RINGKAS) {
            SeeAllButton(
                expanded = semua,
                remaining = list.size - RELASI_RINGKAS,
                satuan = "anime",
                onClick = { semua = !semua },
            )
        }
    }
}

/** Poster dengan hubungan/tipe di atasnya, skor di pojok bawah, dan judul di bawah poster. */
@Composable
private fun RelatedCard(anime: Anime, onClick: () -> Unit) {
    val bentuk = RoundedCornerShape(14.dp)
    Column(
        Modifier
            .width(106.dp)
            .clip(bentuk)
            .background(KyoraCard)
            .clickable { onClick() },
    ) {
        Box(Modifier.fillMaxWidth().height(146.dp)) {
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
                            0.55f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.75f),
                        )
                    ),
            )
            (anime.relation ?: anime.type)?.takeIf { it.isNotBlank() }?.let {
                Text(
                    it,
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(com.kyora.app.ui.theme.KyoraPrimaryBrush)
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                )
            }
            anime.score?.takeIf { it.isNotBlank() }?.let {
                Text(
                    "★ ${com.kyora.app.ui.components.formatScore(it)}",
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(7.dp),
                )
            }
        }
        Text(
            com.kyora.app.data.judulTampil(anime),
            color = KyoraForeground,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            lineHeight = 14.sp,
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
        )
    }
}

/**
 * Genre anime sebagai deretan chip yang bisa diketuk.
 *
 * Sebelumnya genre hanya ditulis sebagai satu baris teks abu-abu, jadi terlihat polos dan tidak
 * memberi tanda bahwa ia bisa dijelajahi. Sekarang setiap genre punya chip sendiri.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GenreSection(
    genres: List<com.kyora.app.data.Genre>,
    onOpenGenre: (com.kyora.app.data.Genre) -> Unit,
) {
    if (genres.isEmpty()) return
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = KyoraIcons.Apps,
                contentDescription = null,
                tint = KyoraPrimary,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                "Genre",
                color = KyoraForeground,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.height(9.dp))
        // Semua genre tampil sekaligus, membungkus ke baris berikutnya — tanpa geser samping.
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            genres.forEach { g -> GenreChip(label = g.name, onClick = { onOpenGenre(g) }) }
        }
    }
}

@Composable
private fun PlayButton(label: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(KyoraPrimary)
            .clickable { onClick() },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            KyoraIcons.PlayArrow,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            label,
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InfoPanel(d: AnimeDetail) {
    val rows = buildList {
        d.studio?.let { add("Studio" to it) }
        d.season?.let { add("Season" to it) }
        d.episodesTotal?.let { add("Episode" to it) }
        d.duration?.let { add("Durasi" to it) }
        d.country?.let { add("Negara" to it) }
        d.aired?.let { add("Rilis" to it.replace("\n", " ").replace(Regex("\\s+"), " ").trim()) }
        d.adaptation?.let { add("Adaptasi" to it) }
        d.demographic?.let { add("Demografi" to it) }
        d.theme?.let { add("Tema" to it) }
        d.ageRating?.let { add("Usia" to it) }
    }.filter { it.second.isNotBlank() }
    if (rows.isEmpty()) return

    // Informasi sebagai chip bergaya genre: transparan, ujung membulat — "Label  nilai".
    Text(
        "Informasi",
        color = KyoraForeground,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
    )
    Spacer(Modifier.height(8.dp))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        rows.forEach { (label, value) ->
            Row(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(com.kyora.app.ui.theme.KacaBrush)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    label,
                    color = Color.White.copy(alpha = 0.55f),
                    fontSize = 11.5.sp,
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    value,
                    color = Color.White,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 220.dp),
                )
            }
        }
    }
    Spacer(Modifier.height(20.dp))
}

/** Berapa episode yang tampil sebelum tombol "Lihat semua" muncul (daftar / kisi). */
private const val EPISODES_COLLAPSED = 12
private const val GRID_COLLAPSED = 30
private const val GRID_KOLOM = 5

/** Kolom cari episode hanya muncul untuk serial panjang. */
private const val CARI_MULAI = 24

/** Tinggi gambar mini episode; tinggi baris = ini + padding 8 × 2. */
private val EP_THUMB_H = 74.dp
private val EP_ROW_H = 90.dp

/** Ubah milidetik jadi `mm:ss` atau `h:mm:ss`. */
private fun waktuTonton(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val jam = total / 3600
    val menit = (total % 3600) / 60
    val detik = total % 60
    return if (jam > 0) "%d:%02d:%02d".format(jam, menit, detik) else "%02d:%02d".format(menit, detik)
}

/**
 * Daftar episode di halaman detail.
 *
 * Kepala "Episode (N)" dengan tiga tombol bulat di kanan: unduh, ganti tampilan daftar/kisi, dan
 * urutan (terlama ↔ terbaru). Tiap baris episode berisi gambar mini dengan persen tonton dan
 * garis progres, judul, serta posisi terakhir.
 */
@Composable
private fun EpisodeSection(
    episodes: List<Episode>,
    /** Poster anime, dipakai sebagai gambar mini di tiap baris episode. */
    poster: String?,
    /** Episode yang sudah pernah ditonton → entri riwayatnya (untuk tahu progresnya). */
    ditonton: Map<String, HistoryEntry>,
    /** Episode yang terakhir ditonton — barisnya diberi penanda. */
    resumeSlug: String?,
    /** Jumlah episode yang sudah ada di perangkat (titik penanda di tombol unduh). */
    jumlahTerunduh: Int,
    onUnduh: () -> Unit,
    onSelect: (Episode) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var newestFirst by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }
    var kisi by rememberSaveable { mutableStateOf(false) }

    val ordered = remember(episodes, newestFirst) {
        if (newestFirst) episodes.reversed() else episodes
    }
    val keyword = query.trim()
    val filtered = remember(ordered, keyword) {
        if (keyword.isBlank()) {
            ordered
        } else {
            ordered.filter {
                it.title.contains(keyword, ignoreCase = true) ||
                    (it.number?.contains(keyword) ?: false)
            }
        }
    }
    val searching = keyword.isNotBlank()
    val batas = if (kisi) GRID_COLLAPSED else EPISODES_COLLAPSED
    val shown = if (searching || expanded) filtered else filtered.take(batas)
    val remaining = (filtered.size - shown.size).coerceAtLeast(0)

    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (searching) "Episode (${filtered.size}/${episodes.size})" else "Episode (${episodes.size})",
                color = KyoraForeground,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            EpisodeAksi(
                icon = KyoraIcons.Download,
                desc = "Unduh episode",
                penanda = jumlahTerunduh > 0,
                onClick = onUnduh,
            )
            Spacer(Modifier.width(8.dp))
            EpisodeAksi(
                icon = KyoraIcons.Apps,
                desc = if (kisi) "Tampilan daftar" else "Tampilan kisi",
                aktif = kisi,
                onClick = { kisi = !kisi },
            )
            Spacer(Modifier.width(8.dp))
            EpisodeAksi(
                icon = KyoraIcons.Sort,
                desc = if (newestFirst) "Urutkan dari terlama" else "Urutkan dari terbaru",
                putar = newestFirst,
                onClick = { newestFirst = !newestFirst },
            )
        }

        if (episodes.size > CARI_MULAI) {
            Spacer(Modifier.height(12.dp))
            EpisodeSearchField(value = query, onValueChange = { query = it })
        }
        Spacer(Modifier.height(14.dp))

        if (filtered.isEmpty()) {
            Text(
                "Episode \"$keyword\" tidak ditemukan.",
                color = KyoraMutedForeground,
                fontSize = 11.5.sp,
                modifier = Modifier.padding(vertical = 10.dp),
            )
        } else {
            if (kisi) {
                Column(
                    Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    shown.chunked(GRID_KOLOM).forEach { baris ->
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            baris.forEach { ep ->
                                EpisodeTile(
                                    episode = ep,
                                    entry = ditonton[ep.slug],
                                    sedangLanjut = ep.slug == resumeSlug,
                                    modifier = Modifier.weight(1f),
                                    onClick = { onSelect(ep) },
                                )
                            }
                            repeat(GRID_KOLOM - baris.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            } else {
                Column(
                    Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    shown.forEach { ep ->
                        EpisodeRow(
                            episode = ep,
                            poster = poster,
                            entry = ditonton[ep.slug],
                            sedangLanjut = ep.slug == resumeSlug,
                            onClick = { onSelect(ep) },
                        )
                    }
                }
            }

            if (!searching && filtered.size > batas) {
                Spacer(Modifier.height(12.dp))
                SeeAllButton(
                    expanded = expanded,
                    remaining = remaining,
                    onClick = { expanded = !expanded },
                )
            }
        }
    }
}

/** Tombol bulat kecil di kepala daftar episode. */
@Composable
private fun EpisodeAksi(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    aktif: Boolean = false,
    penanda: Boolean = false,
    putar: Boolean = false,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(if (aktif) KyoraPrimary.copy(alpha = 0.34f) else Color.White.copy(alpha = 0.12f))
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = desc,
            tint = Color.White,
            modifier = Modifier
                .size(20.dp)
                .graphicsLayer { scaleY = if (putar) -1f else 1f },
        )
        if (penanda) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(KyoraPrimary),
            )
        }
    }
}

@Composable
private fun EpisodeSearchField(value: String, onValueChange: (String) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .kacaCair(RoundedCornerShape(12.dp), elevasi = 14.dp)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = KyoraIcons.Search,
            contentDescription = null,
            tint = KyoraMutedForeground,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(9.dp))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text("Cari episode…", color = KyoraMutedForeground, fontSize = 12.sp)
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = kyoraFieldStyle(KyoraForeground, 12.sp),
                cursorBrush = SolidColor(KyoraPrimary),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (value.isNotEmpty()) {
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier
                    .size(20.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(KyoraBorder.copy(alpha = 0.7f))
                    .clickable { onValueChange("") },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = KyoraIcons.Close,
                    contentDescription = "Hapus pencarian",
                    tint = KyoraForeground,
                    modifier = Modifier.size(13.dp),
                )
            }
        }
    }
}

/** Satu petak nomor episode pada tampilan kisi. */
@Composable
private fun EpisodeTile(
    episode: Episode,
    entry: HistoryEntry?,
    sedangLanjut: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val sudah = entry != null && (entry.selesai || (entry.durationMs > 0 && entry.progress >= 0.95f))
    val sebagian = entry != null && !sudah && entry.positionMs > 0
    val nomor = episode.number ?: episode.title.filter { it.isDigit() }.ifBlank { "?" }
    Box(
        modifier
            .height(46.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (sudah || sebagian) KyoraPrimary.copy(alpha = 0.22f) else KyoraCard)
            .then(
                if (sedangLanjut) Modifier.border(1.5.dp, KyoraPrimary, RoundedCornerShape(14.dp))
                else Modifier
            )
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            nomor,
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

/**
 * Satu baris episode: gambar mini di kiri (persen tonton + garis progres bila sudah pernah
 * ditonton, tombol putar kecil bila belum), lalu judul dan posisi terakhir.
 */
@Composable
private fun EpisodeRow(
    episode: Episode,
    poster: String?,
    entry: HistoryEntry?,
    sedangLanjut: Boolean,
    onClick: () -> Unit,
) {
    val sudah = entry != null && (entry.selesai || (entry.durationMs > 0 && entry.progress >= 0.95f))
    val sebagian = entry != null && !sudah && entry.positionMs > 0
    val tersentuh = sudah || sebagian
    val persen = when {
        entry == null -> 0
        entry.selesai -> 100
        else -> (entry.progress * 100).toInt().coerceIn(0, 100)
    }

    Row(
        Modifier
            .fillMaxWidth()
            .height(EP_ROW_H)
            .clip(RoundedCornerShape(20.dp))
            .background(
                if (tersentuh || sedangLanjut) KyoraPrimary.copy(alpha = 0.10f)
                else KyoraCard
            )
            .clickable { onClick() }
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(width = 124.dp, height = EP_THUMB_H)
                .clip(RoundedCornerShape(14.dp))
                .background(KyoraCard),
        ) {
            if (poster != null) {
                AsyncImage(
                    model = poster,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alignment = BiasAlignment(0f, -0.4f),
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = if (tersentuh) 0.46f else 0.20f)),
            )
            if (tersentuh) {
                Text(
                    "$persen%",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.align(Alignment.Center),
                )
                Box(
                    Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .height(4.dp)
                        .background(Color.White.copy(alpha = 0.25f)),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(if (sudah) 1f else (entry?.progress ?: 0f).coerceIn(0.03f, 0.98f))
                            .height(4.dp)
                            .background(KyoraPrimary),
                    )
                }
            } else {
                Box(
                    Modifier
                        .align(Alignment.Center)
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        KyoraIcons.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                episode.title,
                color = KyoraForeground,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 20.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            val adaPosisi = entry != null && entry.durationMs > 0 && entry.positionMs > 0
            when {
                adaPosisi -> Text(
                    "${waktuTonton(entry!!.positionMs)} / ${waktuTonton(entry.durationMs)}",
                    color = KyoraVioletSoft,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                )
                sudah -> Text(
                    "Sudah ditonton",
                    color = KyoraVioletSoft,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                )
                sedangLanjut -> Text(
                    "Terakhir ditonton",
                    color = KyoraVioletSoft,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                )
                else -> Text(
                    "Belum ditonton",
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 13.sp,
                )
            }
        }
    }
}

/** Ubah milidetik jadi `m:ss` atau `h:mm:ss`. */
internal fun menitDetik(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val jam = total / 3600
    val menit = (total % 3600) / 60
    val detik = total % 60
    return if (jam > 0) "%d:%02d:%02d".format(jam, menit, detik) else "%d:%02d".format(menit, detik)
}

/** Tombol buka/tutup daftar episode, dengan label yang menyebut keadaannya. */
@Composable
private fun SeeAllButton(expanded: Boolean, remaining: Int, onClick: () -> Unit, satuan: String = "episode") {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(KyoraPrimary.copy(alpha = 0.12f))
            .clickable { onClick() }
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            if (expanded) "Tampilkan lebih sedikit" else "Lihat semua · $remaining $satuan lagi",
            color = KyoraPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.width(5.dp))
        Icon(
            imageVector = KyoraIcons.ChevronRight,
            contentDescription = null,
            tint = KyoraPrimary,
            modifier = Modifier
                .size(15.dp)
                .rotate(if (expanded) -90f else 90f),
        )
    }
}

@Composable
private fun RelatedRow(anime: Anime, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .kacaCair(RoundedCornerShape(18.dp), elevasi = 14.dp)
            .clickable { onClick() }
            .padding(11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                com.kyora.app.data.judulTampil(anime),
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
        Box(
            Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(com.kyora.app.ui.theme.kilapBrush(com.kyora.app.ui.theme.gradienDari(anime.title))),
            contentAlignment = Alignment.Center,
        ) {
            Icon(KyoraIcons.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
        }
    }
}

/**
 * Skeleton halaman detail — kerangka dengan ukuran yang sama dengan halaman asli (poster di
 * tengah, judul, info, genre, kartu lanjut, kartu sinopsis, kepala "Episode", baris episode)
 * supaya tidak ada lompatan tata letak ketika data tiba. Bagian yang pasti (kata "Episode") tampil
 * asli; sisanya blok shimmer.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailSkeleton() {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState(), enabled = false),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 16.dp, end = 16.dp, top = 60.dp, bottom = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Sk(Modifier.fillMaxWidth(0.42f).aspectRatio(0.66f), radius = 26.dp)
            Spacer(Modifier.height(16.dp))
            Sk(Modifier.fillMaxWidth(0.62f).height(24.dp), radius = 8.dp)
            Spacer(Modifier.height(10.dp))
            Sk(Modifier.fillMaxWidth(0.78f).height(14.dp), radius = 6.dp)
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(64, 84, 70).forEach { w ->
                    Sk(Modifier.size(width = w.dp, height = 27.dp), radius = 50.dp)
                }
            }
        }
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        ) {
            Sk(Modifier.fillMaxWidth().height(LANJUT_H), radius = 22.dp)
            Spacer(Modifier.height(14.dp))
            Sk(Modifier.fillMaxWidth().height(150.dp), radius = 22.dp)
            Spacer(Modifier.height(22.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Episode",
                    color = KyoraForeground,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                repeat(3) { i ->
                    if (i > 0) Spacer(Modifier.width(8.dp))
                    Sk(Modifier.size(40.dp), radius = 50.dp)
                }
            }
            Spacer(Modifier.height(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                repeat(6) {
                    Sk(Modifier.fillMaxWidth().height(EP_ROW_H), radius = 20.dp)
                }
            }
        }
    }
}

/** Pembungkus singkat blok shimmer, supaya skeleton di atas mudah dibaca. */
@Composable
private fun Sk(modifier: Modifier, radius: androidx.compose.ui.unit.Dp = 10.dp) {
    com.kyora.app.ui.components.KyoraSkeleton(modifier, radius = radius)
}
