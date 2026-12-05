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
                    // Judul dewasa: ditolak dengan pesan, bukan dibuka.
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
    val heroPx = with(density) { POSTER_H.toPx() }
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
                    item(key = "hero") { DetailHero(d, listState, onOpenGenre) }
                    item(key = "sheet") { SheetHandle() }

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

                    if (!d.synopsis.isNullOrBlank()) {
                        item(key = "sinopsis") {
                            Body {
                                Text(
                                    "Sinopsis",
                                    color = KyoraForeground,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                Spacer(Modifier.height(5.dp))
                                Text(
                                    text = d.synopsis!!,
                                    color = KyoraMutedForeground,
                                    fontSize = 12.5.sp,
                                    lineHeight = 20.sp,
                                    maxLines = if (synopsisExpanded) Int.MAX_VALUE else 4,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (d.synopsis!!.length > 200) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        if (synopsisExpanded) "Sembunyikan" else "Baca Selengkapnya",
                                        color = Color.White,
                                        fontSize = 12.sp,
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
            .size(42.dp)
            .kacaCair(RoundedCornerShape(14.dp), elevasi = 14.dp)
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
private val POSTER_H = 330.dp
private val SHEET_OVERLAP = 28.dp

/** Pembungkus isi di bawah hero: latar solid (menutupi poster) + margin kiri-kanan. */
@Composable
private fun Body(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(KyoraBackground)
            // Penangkap sentuhan kosong: ketukan di area isi tidak tembus ke chip genre di
            // poster yang ada di belakangnya.
            .pointerInput(Unit) {}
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
            .pointerInput(Unit) {}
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

/** Jumlah genre yang tampil sebelum "Lihat semua" diketuk. */
private const val GENRE_RINGKAS = 3

/**
 * Hero: poster penuh selebar layar dengan gradien ke warna latar di bawahnya; judul, judul Jepang,
 * dan chip info diletakkan di atas poster. Tingginya yang dilaporkan ke daftar dikurangi
 * [SHEET_OVERLAP] supaya item berikutnya (sheet) menimpa ujung bawah poster.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailHero(
    d: AnimeDetail,
    listState: LazyListState,
    onOpenGenre: (com.kyora.app.data.Genre) -> Unit,
) {
    val overlapPx = with(androidx.compose.ui.platform.LocalDensity.current) { SHEET_OVERLAP.roundToPx() }
    // Genre diringkas dulu supaya blok judul tidak mendesak poster.
    var semuaGenre by androidx.compose.runtime.saveable.rememberSaveable(d.slug) { mutableStateOf(false) }
    // Susunan: poster di atas, lalu judul + chip + genre DI BAWAH poster (bukan menimpa gambar).
    // Tinggi mengikuti isi (jumlah genre berubah-ubah), dan seluruhnya diam saat digulir.
    Column(
        Modifier
            .fillMaxWidth()
            .layout { m, c ->
                val p = m.measure(c)
                layout(p.width, p.height - overlapPx) { p.place(0, 0) }
            }
            .graphicsLayer {
                translationY =
                    if (listState.firstVisibleItemIndex == 0)
                        listState.firstVisibleItemScrollOffset.toFloat()
                    else 0f
            }
            .background(KyoraBackground),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(POSTER_H)
                .background(KyoraCard),
        ) {
            d.poster?.let {
                AsyncImage(
                    model = it,
                    contentDescription = d.title,
                    contentScale = ContentScale.Crop,
                    alignment = BiasAlignment(0f, -0.55f),
                    modifier = Modifier.fillMaxSize(),
                )
            }
            // Gelap tipis di atas supaya tombol bilah atas terbaca di poster terang.
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Black.copy(alpha = 0.6f), Color.Transparent)
                        )
                    ),
            )
            // Tepi bawah poster larut ke warna latar, tempat blok judul dimulai.
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(90.dp)
                    .background(
                        Brush.verticalGradient(listOf(Color.Transparent, KyoraBackground))
                    ),
            )
        }
        Column(
            Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = SHEET_OVERLAP + 14.dp),
        ) {
            Text(
                d.title,
                color = Color.White,
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold,
                lineHeight = 24.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!d.japaneseTitle.isNullOrBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    d.japaneseTitle!!,
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                d.score?.let { InfoPill(it, KyoraIcons.Star, accent = true) }
                d.type?.let { InfoPill(it, KyoraIcons.MovieCreation) }
                d.status?.let { InfoPill(it, KyoraIcons.CalendarMonth) }
                d.quality?.let { InfoPill(it, null) }
                val tampil = if (semuaGenre) d.genres else d.genres.take(GENRE_RINGKAS)
                tampil.forEach { g -> InfoPill(g.name, null, onClick = { onOpenGenre(g) }) }
                if (d.genres.size > GENRE_RINGKAS) {
                    InfoPill(
                        if (semuaGenre) "Sembunyikan"
                        else "+${d.genres.size - GENRE_RINGKAS} Lihat semua",
                        null,
                        accent = true,
                        onClick = { semuaGenre = !semuaGenre },
                    )
                }
            }
        }
    }
}

@Composable
private fun InfoPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    accent: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val warna = if (accent) KyoraGold else Color.White.copy(alpha = 0.85f)
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(com.kyora.app.ui.theme.KacaBrush)
            .border(
                1.dp,
                if (accent) KyoraGold.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.16f),
                RoundedCornerShape(50),
            )
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = warna, modifier = Modifier.size(12.dp))
            Spacer(Modifier.width(5.dp))
        }
        Text(label, color = warna, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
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

/** Deretan horizontal kartu poster besar (terkait / rekomendasi). */
@Composable
private fun RelatedRail(list: List<Anime>, onOpen: (Anime) -> Unit) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(end = 4.dp),
    ) {
        items(list, key = { it.slug }) { anime ->
            RelatedCard(anime) { onOpen(anime) }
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
            .border(1.dp, com.kyora.app.ui.theme.KyoraHairline, bentuk)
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
            anime.title,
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
            .clip(RoundedCornerShape(50))
            .background(com.kyora.app.ui.theme.KyoraPrimaryBrush)
            .clickable { onClick() }
            .padding(vertical = 15.dp),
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
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(50))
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
                fontSize = 16.sp,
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
            .background(
                if (selected) com.kyora.app.ui.theme.KyoraPilihanBrush
                else com.kyora.app.ui.theme.KacaBrush,
            )
            .border(1.dp, com.kyora.app.ui.theme.KacaGarisBrush, RoundedCornerShape(50))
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
    val bentuk = RoundedCornerShape(20.dp)

    Row(
        Modifier
            .fillMaxWidth()
            .clip(bentuk)
            .background(
                if (tersentuh || sedangLanjut) KyoraPrimary.copy(alpha = 0.10f)
                else KyoraCard
            )
            .border(
                1.dp,
                when {
                    sudah || sedangLanjut -> KyoraPrimary.copy(alpha = 0.50f)
                    sebagian -> KyoraPrimary.copy(alpha = 0.32f)
                    else -> com.kyora.app.ui.theme.KyoraHairlineSoft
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
                .size(width = 128.dp, height = 80.dp)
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
                        .background(com.kyora.app.ui.theme.KyoraPrimaryBrush),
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
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 9.dp, bottom = 7.dp),
            )
            if (sebagian && entry != null) {
                Box(
                    Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .height(4.dp)
                        .background(Color.White.copy(alpha = 0.25f)),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(entry.progress.coerceIn(0.03f, 0.98f))
                            .height(4.dp)
                            .background(com.kyora.app.ui.theme.KyoraPrimaryBrush),
                    )
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                episode.title,
                color = KyoraForeground,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 19.sp,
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
                Spacer(Modifier.height(5.dp))
                Text(
                    status,
                    color = KyoraPrimary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Box(
            Modifier
                .size(40.dp)
                .clip(CircleShape)
                .then(
                    if (tersentuh || sedangLanjut) {
                        Modifier.background(com.kyora.app.ui.theme.KyoraPrimaryBrush)
                    } else {
                        Modifier.background(KyoraPrimary.copy(alpha = 0.16f))
                    }
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = KyoraIcons.PlayArrow,
                contentDescription = null,
                tint = if (tersentuh || sedangLanjut) Color.White else KyoraPrimary,
                modifier = Modifier.size(22.dp),
            )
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
private fun SeeAllButton(expanded: Boolean, remaining: Int, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(KyoraPrimary.copy(alpha = 0.12f))
            .border(1.dp, com.kyora.app.ui.theme.KyoraHairline, RoundedCornerShape(12.dp))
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
            .kacaCair(RoundedCornerShape(18.dp), elevasi = 14.dp)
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
        // ── Hero: poster, lalu judul + chip + genre di bawahnya ───────────────────────────────
        Sk(Modifier.fillMaxWidth().height(POSTER_H), radius = 0.dp)
        Column(
            Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 14.dp),
        ) {
            Sk(Modifier.fillMaxWidth(0.8f).height(22.dp), radius = 8.dp)
            Spacer(Modifier.height(5.dp))
            Sk(Modifier.fillMaxWidth(0.45f).height(12.dp), radius = 6.dp)
            Spacer(Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf(54, 62, 84, 48, 66, 58, 74, 52).forEach { w ->
                    Sk(Modifier.size(width = w.dp, height = 26.dp), radius = 50.dp)
                }
            }
        }
        SheetHandle()
        Column(
            Modifier
                .fillMaxWidth()
                .background(KyoraBackground)
                .padding(horizontal = 16.dp),
        ) {
            // Tombol Tonton + Unduh
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Sk(Modifier.weight(1f).height(41.dp), radius = 14.dp)
                Sk(Modifier.size(42.dp), radius = 14.dp)
            }
            Spacer(Modifier.height(20.dp))

            // Sinopsis
            Text("Sinopsis", color = KyoraForeground, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(5.dp))
            repeat(4) { i ->
                Sk(Modifier.fillMaxWidth(if (i == 3) 0.55f else 1f).height(11.dp), radius = 5.dp)
                if (i < 3) Spacer(Modifier.height(7.dp))
            }
            Spacer(Modifier.height(20.dp))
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
                    fontSize = 16.sp,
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
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                repeat(6) {
                    // Baris episode: padding 10 + gambar mini 80 + padding 10 = 100dp.
                    Sk(Modifier.fillMaxWidth().height(100.dp), radius = 20.dp)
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
