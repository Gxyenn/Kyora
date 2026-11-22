package com.kyora.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
        runCatching { repo.detailAnime(slug) }
            .onSuccess {
                if (it == null) {
                    // Judul dewasa: ditolak dengan pesan, bukan dibuka.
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
            .onFailure { error = it.message }
        loading = false
        riwayatSiap = true
    }

    LaunchedEffect(slug) { load() }

    val listState = rememberLazyListState()
    val density = androidx.compose.ui.platform.LocalDensity.current
    val heroPx = with(density) { HERO_H.toPx() }
    // 0 → hero penuh terlihat, 1 → hero sudah hampir habis tergulir (bilah atas jadi solid).
    val progres by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) 1f
            else (listState.firstVisibleItemScrollOffset / (heroPx * 0.55f)).coerceIn(0f, 1f)
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .kyoraAmbientGlow()
    ) {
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
                    // Poster sebagai latar penuh; judul & chip ada di atas poster. Posternya
                    // bergeser separuh kecepatan (parallax) sehingga isi halaman naik dari bawah
                    // dan menutupi sebagian poster saat digulir.
                    item(key = "hero") { DetailHero(d, listState) }
                    item(key = "sheet") { SheetHandle() }

                    item(key = "stats") {
                        Body {
                            StatStrip(d)
                            Spacer(Modifier.height(16.dp))
                        }
                    }

                    item(key = "aksi") {
                        val target = resumeEpisode ?: d.episodes.lastOrNull()
                        Body {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (!riwayatSiap) {
                                    Sk(Modifier.weight(1f).height(44.dp), radius = 14.dp)
                                } else if (target != null) {
                                    Box(Modifier.weight(1f)) {
                                        PlayButton(
                                            label = if (resumeEpisode != null)
                                                "Lanjutkan • EP ${target.number ?: ""}"
                                            else "Tonton Sekarang",
                                            onClick = { onWatch(target) },
                                        )
                                    }
                                }
                                UnduhButton(
                                    tersedia = d.episodes.isNotEmpty(),
                                    jumlahTerunduh = sudahTerunduh.size,
                                    onClick = { showUnduh = true },
                                )
                            }
                            Spacer(Modifier.height(20.dp))
                        }
                    }

                    if (d.genres.isNotEmpty()) {
                        item(key = "genre") {
                            Body {
                                GenreSection(genres = d.genres, onOpenGenre = onOpenGenre)
                                Spacer(Modifier.height(20.dp))
                            }
                        }
                    }

                    if (!d.synopsis.isNullOrBlank()) {
                        item(key = "sinopsis") {
                            Body {
                                Text(
                                    "Sinopsis",
                                    color = KyoraForeground,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = d.synopsis!!,
                                    color = KyoraMutedForeground,
                                    fontSize = 12.sp,
                                    lineHeight = 19.sp,
                                    maxLines = if (synopsisExpanded) Int.MAX_VALUE else 4,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (d.synopsis!!.length > 200) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        if (synopsisExpanded) "Sembunyikan" else "Baca Selengkapnya",
                                        color = KyoraPrimary,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable { synopsisExpanded = !synopsisExpanded }
                                            .padding(vertical = 2.dp),
                                    )
                                }
                                Spacer(Modifier.height(20.dp))
                            }
                        }
                    }

                    item(key = "info") {
                        Body {
                            InfoPanel(d)
                            Spacer(Modifier.height(20.dp))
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
                                    onSelect = onWatch,
                                )
                                Spacer(Modifier.height(24.dp))
                            }
                        }
                    }

                    item(key = "kredit") { Body { CreditFooter() } }
                }
            }
        }

        DetailTopBar(
            title = detail?.title ?: "",
            progres = if (detail == null) 0f else progres,
            isFavourite = isFavourite,
            infoTersedia = detail != null,
            onBack = onBack,
            onInfo = { showInfo = true },
            onFavourite = {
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

/**
 * Tombol unduh di halaman detail.
 *
 * Berbentuk persegi ikon saja, dengan latar kaca tipis dan tepi yang terbaca — pola yang sama
 * dengan tombol bookmark di kanan atas, jadi terasa bagian dari halaman ini sejak awal.
 */
@Composable
private fun UnduhButton(
    tersedia: Boolean,
    jumlahTerunduh: Int,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .size(46.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(KyoraCard)
            .border(1.dp, KyoraBorder.copy(alpha = 0.75f), RoundedCornerShape(14.dp))
            .clickable(enabled = tersedia) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            KyoraIcons.Download,
            contentDescription = "Download",
            tint = if (tersedia) KyoraForeground else KyoraMutedForeground,
            modifier = Modifier.size(19.dp),
        )
        // Penanda kecil kalau sudah ada episode di perangkat: pengguna tahu ada yang bisa
        // ditonton tanpa internet hanya dengan melirik halaman detail.
        if (jumlahTerunduh > 0) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(KyoraViolet),
            )
        }
    }
}

/** Tinggi hero (poster penuh) dan seberapa banyak sheet isi menimpa bagian bawahnya. */
private val HERO_H = 440.dp
private val SHEET_OVERLAP = 28.dp

/** Pembungkus isi di bawah hero: latar solid (menutupi poster) + margin kiri-kanan. */
@Composable
private fun Body(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(KyoraBackground)
            .padding(horizontal = 16.dp),
        content = content,
    )
}

/** Tepi atas sheet: sudut membulat yang naik menimpa poster. */
@Composable
private fun SheetHandle() {
    Box(
        Modifier
            .fillMaxWidth()
            .height(SHEET_OVERLAP)
            .background(
                KyoraBackground,
                RoundedCornerShape(topStart = SHEET_OVERLAP, topEnd = SHEET_OVERLAP),
            ),
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(
            Modifier
                .padding(top = 9.dp)
                .size(width = 38.dp, height = 4.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.16f)),
        )
    }
}

/**
 * Hero: poster penuh selebar layar dengan gradien ke warna latar di bawahnya; judul, judul Jepang,
 * dan chip info diletakkan di atas poster. Tingginya yang dilaporkan ke daftar dikurangi
 * [SHEET_OVERLAP] supaya item berikutnya (sheet) menimpa ujung bawah poster.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailHero(d: AnimeDetail, listState: LazyListState) {
    val overlapPx = with(androidx.compose.ui.platform.LocalDensity.current) { SHEET_OVERLAP.roundToPx() }
    Box(
        Modifier
            .fillMaxWidth()
            .height(HERO_H)
            .layout { m, c ->
                val p = m.measure(c)
                layout(p.width, p.height - overlapPx) { p.place(0, 0) }
            }
            .clipToBounds()
            .background(KyoraCard),
    ) {
        d.poster?.let {
            AsyncImage(
                model = it,
                contentDescription = d.title,
                contentScale = ContentScale.Crop,
                alignment = BiasAlignment(0f, -0.55f),
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        // Parallax: poster bergerak separuh kecepatan gulir.
                        translationY =
                            if (listState.firstVisibleItemIndex == 0)
                                listState.firstVisibleItemScrollOffset * 0.5f
                            else 0f
                    },
            )
        }
        // Gelap tipis di atas supaya tombol bilah atas terbaca di poster terang.
        Box(
            Modifier
                .fillMaxWidth()
                .height(140.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.62f), Color.Transparent)
                    )
                ),
        )
        // Gradien bawah: poster larut ke warna latar tempat judul berada.
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(HERO_H * 0.62f)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            KyoraBackground.copy(alpha = 0.78f),
                            KyoraBackground,
                        )
                    )
                ),
        )
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, bottom = SHEET_OVERLAP + 12.dp),
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                d.score?.let { InfoChip(label = it, icon = KyoraIcons.Star, accent = true) }
                d.type?.let { InfoChip(label = it, icon = KyoraIcons.MovieCreation) }
                d.status?.let { InfoChip(label = it, icon = KyoraIcons.CalendarMonth) }
                d.quality?.let { InfoChip(label = it) }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                d.title,
                color = Color.White,
                fontSize = 23.sp,
                fontWeight = FontWeight.ExtraBold,
                lineHeight = 28.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            if (!d.japaneseTitle.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    d.japaneseTitle!!,
                    color = Color.White.copy(alpha = 0.66f),
                    fontSize = 11.5.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Bilah atas mengambang di atas hero: tombol kembali / info / simpan berupa lingkaran kaca.
 * Saat halaman digulir ([progres] → 1) latarnya menjadi solid dan judul anime muncul.
 */
@Composable
private fun DetailTopBar(
    title: String,
    progres: Float,
    isFavourite: Boolean,
    infoTersedia: Boolean,
    onBack: () -> Unit,
    onInfo: () -> Unit,
    onFavourite: () -> Unit,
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
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassButton(KyoraIcons.ArrowBack, "Kembali", onBack)
            Spacer(Modifier.width(10.dp))
            Text(
                title,
                color = KyoraForeground.copy(alpha = progres),
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (infoTersedia) {
                GlassButton(KyoraIcons.Info, "Informasi anime", onInfo)
                Spacer(Modifier.width(8.dp))
            }
            GlassButton(
                icon = if (isFavourite) KyoraIcons.Favorite else KyoraIcons.FavoriteBorder,
                desc = "Simpan",
                onClick = onFavourite,
                tint = if (isFavourite) KyoraPrimary else Color.White,
                aktif = isFavourite,
            )
        }
    }
}

@Composable
private fun GlassButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    onClick: () -> Unit,
    tint: Color = Color.White,
    aktif: Boolean = false,
) {
    Box(
        Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(
                if (aktif) KyoraPrimary.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.42f)
            )
            .border(
                1.dp,
                if (aktif) KyoraPrimary.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.16f),
                CircleShape,
            )
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = desc, tint = tint, modifier = Modifier.size(19.dp))
    }
}

/** Tiga angka kunci (skor, jumlah episode, durasi) dalam satu kartu. */
@Composable
private fun StatStrip(d: AnimeDetail) {
    val stats = buildList {
        d.score?.let { add("Skor" to it) }
        d.episodesTotal?.let { add("Episode" to it) }
        d.duration?.let { add("Durasi" to it) }
        if (size < 3) d.season?.let { add("Season" to it) }
    }.take(3)
    if (stats.isEmpty()) return
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(KyoraCard)
            .border(1.dp, KyoraBorder.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        stats.forEachIndexed { i, (label, value) ->
            if (i > 0) {
                Box(
                    Modifier
                        .width(1.dp)
                        .height(28.dp)
                        .background(KyoraBorder.copy(alpha = 0.7f)),
                )
            }
            Column(
                Modifier.weight(1f).padding(horizontal = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    value,
                    color = KyoraForeground,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(label, color = KyoraMutedForeground, fontSize = 10.sp)
            }
        }
    }
}

/**
 * Satu seksi yang bisa dibuka-tutup (terkait / rekomendasi).
 *
 * Keadaannya **tertutup saat halaman baru dibuka**, dan pilihannya diingat per judul — jadi kamu
 * tidak perlu membukanya berulang kali saat berpindah antar-episode.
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
    var expanded by rememberSaveable(title) { mutableStateOf(false) }

    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(13.dp))
                .background(KyoraCard)
                .border(1.dp, KyoraBorder.copy(alpha = 0.6f), RoundedCornerShape(13.dp))
                .clickable { expanded = !expanded }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                title,
                color = KyoraForeground,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier
                    .clip(CircleShape)
                    .background(KyoraBorder.copy(alpha = 0.6f))
                    .padding(horizontal = 7.dp, vertical = 2.dp),
            ) {
                Text("$count", color = KyoraMutedForeground, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.weight(1f))
            Text(
                if (expanded) "Sembunyikan" else "Tampilkan",
                color = KyoraPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.width(4.dp))
            Icon(
                KyoraIcons.ChevronRight,
                contentDescription = null,
                tint = KyoraPrimary,
                modifier = Modifier
                    .size(15.dp)
                    .rotate(if (expanded) 90f else 0f),
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(240, easing = EaseOutCubic)) + fadeIn(tween(200)),
            exit = shrinkVertically(tween(180)) + fadeOut(tween(140)),
        ) {
            Column {
                Spacer(Modifier.height(12.dp))
                RelatedRail(list = items, onOpen = onOpen)
            }
        }
    }
}

/**
 * Deretan horizontal kartu anime (terkait / rekomendasi).
 *
 * Kartunya sengaja **kecil** (92 dp) dan berukuran seragam, karena rail ini berfungsi sebagai
 * pintasan "lihat yang lain", bukan konten utama halaman. Dengan lebar 92 dp, sekitar empat
 * kartu terlihat sekaligus di layar ponsel — jadi terasa seperti rail, bukan kisi.
 */
private val RelatedCardWidth = 92.dp

@Composable
private fun RelatedRail(list: List<Anime>, onOpen: (Anime) -> Unit) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(9.dp),
        contentPadding = PaddingValues(end = 4.dp),
    ) {
        items(list, key = { it.slug }) { anime ->
            Box(Modifier.width(RelatedCardWidth)) {
                AnimeCard(anime = anime, onClick = { onOpen(anime) })
            }
        }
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
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.weight(1f))
            Text(
                "${genres.size}",
                color = KyoraMutedForeground,
                fontSize = 10.5.sp,
            )
        }
        Spacer(Modifier.height(11.dp))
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
            .clip(RoundedCornerShape(14.dp))
            .background(KyoraPrimary)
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

    Text(
        "Informasi",
        color = KyoraForeground,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
    )
    Spacer(Modifier.height(10.dp))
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

/** Berapa episode yang ditampilkan sebelum tombol "Lihat semua" muncul. */
private const val EPISODES_COLLAPSED = 12

/**
 * Daftar episode di halaman detail.
 *
 * Berbentuk **daftar menurun** — satu episode satu baris, mengikuti gulir halaman ke bawah. Bentuk
 * ini yang paling enak dibaca: nomor, judul, dan penanda tonton tersusun rapi dari atas ke bawah,
 * tanpa memaksa mata menengok ke samping.
 *
 * Di atasnya ada pemilih urutan (terlama / terbaru) dan pencarian episode. Untuk serial panjang,
 * hanya [EPISODES_COLLAPSED] episode pertama yang tampil; tombol "Lihat semua" membentangkan
 * sisanya.
 */
@Composable
private fun EpisodeSection(
    episodes: List<Episode>,
    /** Poster anime, dipakai sebagai gambar mini di tiap baris episode. */
    poster: String?,
    /** Episode yang sudah pernah ditonton → entri riwayatnya (untuk tahu progresnya). */
    ditonton: Map<String, HistoryEntry>,
    /** Episode yang terakhir ditonton — barisnya diberi penanda "terakhir ditonton". */
    resumeSlug: String?,
    onSelect: (Episode) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var newestFirst by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }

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
    val shown = if (searching || expanded) filtered else filtered.take(EPISODES_COLLAPSED)
    val remaining = (filtered.size - shown.size).coerceAtLeast(0)

    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(KyoraPrimary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = KyoraIcons.LiveTv,
                    contentDescription = null,
                    tint = KyoraPrimary,
                    modifier = Modifier.size(15.dp),
                )
            }
            Spacer(Modifier.width(9.dp))
            Text(
                "Daftar Episode",
                color = KyoraForeground,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.2).sp,
            )
            Spacer(Modifier.weight(1f))
            Text(
                if (searching) "${filtered.size} dari ${episodes.size}" else "${episodes.size} episode",
                color = KyoraMutedForeground,
                fontSize = 10.5.sp,
            )
        }

        Spacer(Modifier.height(12.dp))

        // Urutan episode: beberapa orang ingin mulai dari episode terbaru.
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OrderChip("Terlama", selected = !newestFirst) { newestFirst = false }
            OrderChip("Terbaru", selected = newestFirst) { newestFirst = true }
        }

        Spacer(Modifier.height(10.dp))
        EpisodeSearchField(value = query, onValueChange = { query = it })
        Spacer(Modifier.height(12.dp))

        if (filtered.isEmpty()) {
            Text(
                "Episode \"$keyword\" tidak ditemukan.",
                color = KyoraMutedForeground,
                fontSize = 11.5.sp,
                modifier = Modifier.padding(vertical = 10.dp),
            )
        } else {
            // Daftar menurun: satu episode satu baris.
            Column(
                Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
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

            if (!searching && filtered.size > EPISODES_COLLAPSED) {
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

@Composable
private fun OrderChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) KyoraPrimary.copy(alpha = 0.18f) else KyoraCard)
            .border(
                1.dp,
                if (selected) KyoraPrimary.copy(alpha = 0.45f) else KyoraBorder,
                RoundedCornerShape(50),
            )
            .clickable { onClick() }
            .padding(horizontal = 15.dp, vertical = 8.dp)
    ) {
        Text(
            label,
            color = if (selected) KyoraPrimary else KyoraForeground,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun EpisodeSearchField(value: String, onValueChange: (String) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(KyoraCard)
            .border(1.dp, KyoraBorder, RoundedCornerShape(12.dp))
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

/**
 * Satu baris episode.
 *
 * Simpel tetapi jelas: kotak nomor di kiri, judul episode, lalu penanda tonton. Episode yang sudah
 * selesai memakai nomor bergaya ungu bercentang; yang baru separuh diberi garis progres tipis dan
 * ajakan "Lanjut dari …"; yang belum disentuh tampil bersih tanpa penanda — jadi sekali lihat pun
 * langsung terbaca mana yang sudah dan mana yang belum.
 */
@Composable
private fun EpisodeRow(
    episode: Episode,
    poster: String?,
    entry: HistoryEntry?,
    sedangLanjut: Boolean,
    onClick: () -> Unit,
) {
    val sudah = entry != null && entry.durationMs > 0 && entry.progress >= 0.95f
    val sebagian = entry != null && !sudah && entry.positionMs > 0
    val tersentuh = sudah || sebagian
    val nomor = episode.number ?: episode.title.filter { it.isDigit() }.ifBlank { "?" }
    val bentuk = RoundedCornerShape(16.dp)

    Row(
        Modifier
            .fillMaxWidth()
            .clip(bentuk)
            .background(
                if (tersentuh || sedangLanjut) KyoraPrimary.copy(alpha = 0.12f)
                else Color.White.copy(alpha = 0.04f)
            )
            .border(
                1.dp,
                when {
                    sudah || sedangLanjut -> KyoraPrimary.copy(alpha = 0.50f)
                    sebagian -> KyoraPrimary.copy(alpha = 0.32f)
                    else -> Color.White.copy(alpha = 0.10f)
                },
                bentuk,
            )
            .clickable { onClick() }
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Gambar mini 16:10 dari poster anime; nomor episode di pojok, progres di dasar.
        Box(
            Modifier
                .size(width = 104.dp, height = 64.dp)
                .clip(RoundedCornerShape(11.dp))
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
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.62f))
                        )
                    ),
            )
            if (sudah) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(KyoraPrimary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        KyoraIcons.CheckCircle,
                        contentDescription = "Sudah ditonton",
                        tint = Color.White,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
            Text(
                "EP $nomor",
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 7.dp, bottom = 6.dp),
            )
            if (sebagian && entry != null) {
                Box(
                    Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(Color.White.copy(alpha = 0.25f)),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(entry.progress.coerceIn(0.03f, 0.98f))
                            .height(3.dp)
                            .background(KyoraPrimary),
                    )
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                episode.title,
                color = KyoraForeground,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 17.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val status = when {
                sudah -> "Sudah ditonton"
                sebagian -> "Lanjut dari ${menitDetik(entry!!.positionMs)}"
                sedangLanjut -> "Terakhir ditonton"
                else -> null
            }
            if (status != null) {
                Spacer(Modifier.height(3.dp))
                Text(
                    status,
                    color = KyoraPrimary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
        Spacer(Modifier.width(6.dp))
        Icon(
            imageVector = KyoraIcons.PlayArrow,
            contentDescription = null,
            tint = if (tersentuh || sedangLanjut) KyoraPrimary else KyoraMutedForeground,
            modifier = Modifier.size(20.dp),
        )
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
private fun SeeAllButton(expanded: Boolean, remaining: Int, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(KyoraPrimary.copy(alpha = 0.12f))
            .border(1.dp, KyoraPrimary.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            if (expanded) "Tampilkan lebih sedikit" else "Lihat semua · $remaining episode lagi",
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
            "Dibuat oleh Gxyenn",
            color = KyoraMutedForeground,
            fontSize = 10.sp,
            textAlign = TextAlign.Center,
        )
    }
}


/**
 * Skeleton halaman detail — **kerangka yang ukurannya sama persis dengan halaman asli**.
 *
 * Bagian yang isinya sudah pasti (judul seksi "Genre", "Sinopsis", "Daftar Episode", tombol urutan,
 * kolom cari) ditampilkan ASLI sejak awal; hanya bagian yang menunggu data (poster, judul, chip,
 * genre, tombol tonton, teks sinopsis, baris episode) yang berupa blok shimmer. Jarak, tinggi, dan
 * radius dibuat mengikuti [DetailHeader], [GenreSection], [PlayButton], [EpisodeSection], dan
 * [EpisodeRow] supaya tidak ada lompatan tata letak ketika data tiba.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailSkeleton() {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState(), enabled = false),
    ) {
        // ── Hero: poster penuh + chip + judul (tinggi = HERO_H − tumpang-tindih sheet) ─────────
        Box(
            Modifier
                .fillMaxWidth()
                .height(HERO_H - SHEET_OVERLAP),
        ) {
            Sk(Modifier.fillMaxSize(), radius = 0.dp)
            Column(
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 18.dp, end = 18.dp, bottom = 12.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(54, 62, 78, 48).forEach { w ->
                        Sk(Modifier.size(width = w.dp, height = 23.dp), radius = 10.dp)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Sk(Modifier.fillMaxWidth(0.78f).height(24.dp), radius = 8.dp)
                Spacer(Modifier.height(4.dp))
                Sk(Modifier.fillMaxWidth(0.5f).height(14.dp), radius = 6.dp)
            }
        }
        SheetHandle()
        Column(
            Modifier
                .fillMaxWidth()
                .background(KyoraBackground)
                .padding(horizontal = 16.dp),
        ) {
            // Kartu statistik
            Sk(Modifier.fillMaxWidth().height(64.dp), radius = 16.dp)
            Spacer(Modifier.height(16.dp))
            // Tombol Tonton + Unduh
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Sk(Modifier.weight(1f).height(44.dp), radius = 14.dp)
                Sk(Modifier.size(46.dp), radius = 14.dp)
            }
            Spacer(Modifier.height(20.dp))

            // Genre: judul seksi asli, chip menunggu
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = KyoraIcons.Apps,
                    contentDescription = null,
                    tint = KyoraPrimary,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text("Genre", color = KyoraForeground, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Sk(Modifier.size(width = 14.dp, height = 11.dp), radius = 4.dp)
            }
            Spacer(Modifier.height(11.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(66, 82, 60, 74, 70, 90, 58).forEach { w ->
                    Sk(Modifier.size(width = w.dp, height = 32.dp), radius = 50.dp)
                }
            }
            Spacer(Modifier.height(20.dp))

            // Sinopsis
            Text("Sinopsis", color = KyoraForeground, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            repeat(4) { i ->
                Sk(Modifier.fillMaxWidth(if (i == 3) 0.55f else 1f).height(12.dp), radius = 5.dp)
                if (i < 3) Spacer(Modifier.height(7.dp))
            }
            Spacer(Modifier.height(24.dp))

            // Daftar episode
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(KyoraPrimary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = KyoraIcons.LiveTv,
                        contentDescription = null,
                        tint = KyoraPrimary,
                        modifier = Modifier.size(15.dp),
                    )
                }
                Spacer(Modifier.width(9.dp))
                Text(
                    "Daftar Episode",
                    color = KyoraForeground,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.2).sp,
                )
                Spacer(Modifier.weight(1f))
                Sk(Modifier.size(width = 56.dp, height = 11.dp), radius = 5.dp)
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Sk(Modifier.size(width = 74.dp, height = 34.dp), radius = 50.dp)
                Sk(Modifier.size(width = 76.dp, height = 34.dp), radius = 50.dp)
            }
            Spacer(Modifier.height(10.dp))
            Sk(Modifier.fillMaxWidth().height(42.dp), radius = 12.dp)
            Spacer(Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(6) {
                    // Baris episode: padding 10 + gambar mini 64 + padding 10 = 84dp.
                    Sk(Modifier.fillMaxWidth().height(84.dp), radius = 16.dp)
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
