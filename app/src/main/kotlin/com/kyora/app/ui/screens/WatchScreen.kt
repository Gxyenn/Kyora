package com.kyora.app.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import com.kyora.app.ui.components.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kyora.app.ui.components.kyoraAmbientGlow
import com.kyora.app.KyoraApplication
import com.kyora.app.data.AnimeDetail
import com.kyora.app.data.Episode
import com.kyora.app.data.EpisodeDetail
import com.kyora.app.data.HistoryEntry
import com.kyora.app.data.KyoraDownloads
import com.kyora.app.data.KyoraWatchHistory
import com.kyora.app.data.SkipTimes
import com.kyora.app.data.Stream
import com.kyora.app.data.UnduhanPermintaan
import com.kyora.app.player.KyoraVideoPlayer
import com.kyora.app.player.NowPlaying
import com.kyora.app.player.PlayerHub
import com.kyora.app.ui.components.ErrorState
import com.kyora.app.ui.components.LoadingDots
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraAccent
import com.kyora.app.ui.theme.KyoraBackground
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraViolet
import com.kyora.app.ui.theme.KyoraVioletSoft
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import com.kyora.app.ui.theme.kacaCair

/**
 * Layar tonton.
 *
 * **Susunan penting.** Pemutar diletakkan sebagai anak langsung sebuah `Column`, BUKAN di dalam
 * item `LazyColumn`. Daftar yang bisa di-scroll memberi tinggi tak terbatas, sehingga permintaan
 * "penuhi layar" di mode layar penuh diabaikan dan kotak video ambruk jadi strip sempit di tengah
 * layar dengan bar hitam besar di kiri-kanan.
 *
 * **Pindah episode tanpa keluar layar penuh.** Episode berikutnya/sebelumnya tidak lagi membuka
 * rute baru. [`currentSlug`] diubah di tempat, lalu `.episode/...` dimuat ulang dan `streamUrl`
 * pemutar berganti — jadi video berpindah sendiri sementara layar tetap penuh, tanpa mundur ke
 * portrait dan tanpa halaman perantara.
 *
 * Tombol kembali di pemutar mengarah ke halaman detail anime; saat layar penuh, tombol kembali
 * justru mengembalikan ke sebelum layar penuh (ditangani di dalam pemutar).
 */
@Composable
fun WatchScreen(
    episodeSlug: String,
    onBackToDetail: (String) -> Unit,
    onBack: () -> Unit,
    onRequireLogin: () -> Unit,
    /** Membuka kartu profil pengguna dari komentar (dikerjakan di lapisan navigasi). */
    onOpenProfile: (String) -> Unit = {},
    /** Komentar yang harus dibuka & disorot — datang dari notifikasi balasan. */
    focusCommentId: String? = null,
    /** Membuka layar Premium (pengingat batas komentar per episode). */
    onOpenPremium: () -> Unit = {},
) {
    val repo = KyoraApplication.repo
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Slug episode yang sedang diputar. Direset ke slug rute saat rute berubah, tetapi tetap
    // tersimpan saat aplikasi dibuat ulang.
    var currentSlug by rememberSaveable(episodeSlug) { mutableStateOf(episodeSlug) }

    // XP: detik dihitung di level aplikasi (MainActivity) supaya mini player ikut terhitung.
    // Meninggalkan layar ini hanya mengirim XP ke server; popup baru tampil setelah mini player
    // ditutup. Pindah episode (next) langsung menampilkan popup bila sudah cukup menonton.
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose {
            var c: android.content.Context? = context
            while (c is android.content.ContextWrapper && c !is android.app.Activity) c = c.baseContext
            if ((c as? android.app.Activity)?.isChangingConfigurations != true) {
                com.kyora.app.data.XpStore.selesaiSesi()
            }
        }
    }

    var episode by remember { mutableStateOf<EpisodeDetail?>(null) }
    var anime by remember { mutableStateOf<AnimeDetail?>(null) }
    // Detail anime (sinopsis, poster, daftar episode) datang lewat permintaan kedua, setelah data
    // episode. Selama itu, kartu info & daftar episode tampil sebagai skeleton berukuran sama —
    // bukan menghilang lalu muncul mendadak dan menggeser halaman.
    var animeMemuat by remember { mutableStateOf(true) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var selectedStream by remember { mutableStateOf<Stream?>(null) }
    var startPosition by remember { mutableLongStateOf(0L) }
    // Benar selama server baru belum memutar; selama itu riwayat tidak ditulis.
    var menungguServer by remember { mutableStateOf(false) }
    var currentPosition by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var playbackSpeed by remember { mutableFloatStateOf(repo.playbackSpeed.coerceIn(0.5f, 2f)) }
    var fullscreen by rememberSaveable { mutableStateOf(false) }
    var showDownload by remember { mutableStateOf(false) }
    // Mode popup (Picture-in-Picture): pemutar memenuhi jendela kecil dan halaman bawah
    // disembunyikan, sama seperti layar penuh.
    var inPip by remember { mutableStateOf(false) }
    // Episode yang pernah ditonton untuk judul ini — dipakai menandai daftar episode di bawah
    // pemutar, sama seperti penanda di halaman detail.
    var ditonton by remember { mutableStateOf<Map<String, com.kyora.app.data.HistoryEntry>>(emptyMap()) }
    // Episode yang sedang dituju saat berpindah episode. Selama tidak kosong, pemutar menampilkan
    // lapisan "sedang memuat" supaya perpindahan episode terlihat jelas — juga di layar penuh.
    // Job & nomor urut memastikan perpindahan beruntun tidak saling menimpa dan overlay selalu
    // ditutup walau pemuatan episode gagal/timeout.
    var switching by remember { mutableStateOf<String?>(null) }
    var switchJob by remember { mutableStateOf<Job?>(null) }
    var switchSeq by remember { mutableStateOf(0) }
    // Jendela intro/outro episode ini. Diambil di latar belakang, TIDAK menghalangi pemutaran:
    // tombol lewati muncul begitu datanya tiba, dan kalau tidak ada data sama sekali tidak ada
    // yang ditampilkan. Banyak judul - terutama donghua - memang belum punya datanya.
    // Fitur lewati intro dihapus: datanya kerap tidak akurat (hanya memotong ±80 detik),
    // jadi tombolnya tidak ditampilkan sama sekali.
    val skipTimes = SkipTimes()

    // Durasi asli baru diketahui setelah pemutaran berjalan.
    val panjangDetik = if (duration > 0) (duration / 1000L).toInt() else 0

    suspend fun load(showSpinner: Boolean) {
        // Episode yang sudah diunduh tidak menunggu server sama sekali: berkasnya dipakai apa
        // adanya, dan katalognya (judul, daftar episode, komentar) menyusul di latar belakang.
        // Karena itu membuka episode offline tidak pernah berhenti di "Menyiapkan stream…".
        val adaLokal = KyoraDownloads.siap && KyoraDownloads.store.berkasLokal(currentSlug) != null
        if (showSpinner) loading = !adaLokal
        error = null
        val slug = currentSlug
        runCatching { repo.api.episode(slug, repo.serverUtama) }
            .onSuccess { ep ->
                val (epTerpilih, streamTerpilih) = com.kyora.app.data.pilihResolusiDanServer(
                    ep = ep,
                    preferredQuality = repo.preferQuality,
                    preferredServer = repo.serverUtama,
                )
                episode = epTerpilih
                // Simpan supaya kembali dari Mini Player bisa memakai data ini lagi (tanpa muat ulang).
                PlayerHub.lastEpisode = epTerpilih
                // Daftar stream dicatat supaya pengunduh bisa memakainya kalau endpoint episode
                // sedang tidak bisa dihubungi.
                KyoraDownloads.simpanStream(slug, epTerpilih.streams)
                // Posisi melanjutkan diambil dari catatan lokal lebih dulu, lalu server sebagai
                // cadangan; yang lebih jauh dipakai supaya tontonan tidak pernah "mundur".
                startPosition = maxOf(KyoraWatchHistory.posisi(slug), repo.resumePosition(slug))
                selectedStream = streamTerpilih
                ep.animeSlug?.let { animeSlug ->
                    // Lewat `repo.detailAnime`, bukan `repo.api.detail`: jalur itu menolak judul
                    // dewasa (mengembalikan null) dan menyaring daftar terkait/rekomendasinya.
                    // Jadi walau episode ini sampai ke pemutar lewat jalur tak terduga, metadata
                    // judul dewasa tidak ikut dimuat ke panel pemutar.
                    runCatching { repo.detailAnime(animeSlug) }
                        .onSuccess { d ->
                            if (d != null) {
                                anime = d
                                PlayerHub.lastAnime = d
                            }
                        }
                    ditonton = repo.watchedEpisodes(animeSlug)
                }
            }
            .onFailure { err ->
                // Tanpa internet, episode yang sudah diunduh tetap harus bisa diputar. Detailnya
                // disusun dari catatan unduhan lokal, jadi pemutar tidak pernah berhenti hanya
                // karena katalognya tidak bisa dihubungi.
                val dari = if (KyoraDownloads.siap) KyoraDownloads.store.berkasLokal(slug) else null
                if (dari != null) {
                    episode = EpisodeDetail(
                        title = dari.episodeTitle.ifBlank { dari.label },
                        episode = dari.episodeNumber,
                        animeSlug = dari.animeSlug,
                        animeTitle = dari.animeTitle,
                        streams = emptyList(),
                    )
                    startPosition = KyoraWatchHistory.posisi(slug)
                    ditonton = repo.watchedEpisodes(dari.animeSlug)
                } else {
                    error = err.message
                }
            }
        animeMemuat = false
        if (showSpinner) loading = false
    }

    /**
     * Berpindah ke episode lain tanpa berpindah halaman.
     * Tidak memakai `onOpenEpisode` + navigasi supaya layar penuh tidak ikut di-reset.
     */
    fun switchEpisode(slug: String) {
        if (slug == currentSlug) return
        // Nama episode tujuan dipasang lebih dulu: lapisan pemuatan muncul seketika, jadi tidak
        // ada jeda membingungkan antara menekan tombol dan video berganti.
        val tujuan = anime?.episodes?.firstOrNull { it.slug == slug }
        switching = tujuan?.let { "Episode ${it.number ?: "-"}" } ?: "episode baru"
        com.kyora.app.data.XpStore.selesaiSesi(segera = true)
        currentSlug = slug
        currentPosition = 0L
        duration = 0L
        menungguServer = false
        val nomor = ++switchSeq
        switchJob?.cancel()
        switchJob = scope.launch {
            try {
                // Batas waktu supaya overlay tidak pernah nyangkut bila API episode tidak menjawab.
                val selesai = withTimeoutOrNull(30_000L) {
                    load(showSpinner = false)
                    true
                }
                if (selesai == null && nomor == switchSeq) {
                    error = "Episode terlalu lama dimuat. Coba lagi."
                }
                (anime?.slug ?: episode?.animeSlug)?.let { ditonton = repo.watchedEpisodes(it) }
            } finally {
                if (nomor == switchSeq) switching = null
            }
        }
    }

    LaunchedEffect(episodeSlug) {
        // Rute berubah (dibuka dari detail/riwayat): keluar dari layar penuh.
        switchJob?.cancel()
        switchSeq++
        switching = null
        fullscreen = false
        playbackSpeed = repo.playbackSpeed.coerceIn(0.5f, 2f)

        // Kalau episode ini memang sedang diputar (mis. kembali dari Mini Player), pakai data yang
        // sudah ada dan **jangan muat ulang** — supaya tidak muncul "Menyiapkan stream…" lagi dan
        // video tidak berkedip/berhenti.
        val hub = PlayerHub.nowPlaying
        val epTerakhir = PlayerHub.lastEpisode
        if (hub?.episodeSlug == episodeSlug && epTerakhir != null) {
            episode = epTerakhir
            anime = PlayerHub.lastAnime
            selectedStream = epTerakhir.streams.firstOrNull { it.url == PlayerHub.loadedUrl }
                ?: com.kyora.app.data.pilihStreamUntukKualitas(epTerakhir.streams, repo.preferQuality)
            startPosition = 0L
            currentPosition = 0L
            duration = 0L
            switching = null
            loading = false
            animeMemuat = false
            error = null
            ditonton = (anime?.slug ?: epTerakhir.animeSlug)
                ?.let { repo.watchedEpisodes(it) } ?: emptyMap()
            return@LaunchedEffect
        }

        anime = null
        animeMemuat = true
        ditonton = emptyMap()
        currentPosition = 0L
        duration = 0L
        load(showSpinner = true)
    }

    Box(
        Modifier
            .fillMaxSize()
            // Latar tema, sama seperti layar lain. Video menutupinya saat tampil, tapi bagian
            // informasi di bawah jadi ikut bertema.
            .kyoraAmbientGlow(),
    ) {
        when {
            episode == null && error != null -> ErrorState(
                message = error!!,
                onRetry = { scope.launch { load(showSpinner = true) } },
            )

            // Data episode belum tiba: tampilkan bentuk halaman versi skeleton, bukan
            // layar "Menyiapkan stream…" yang menahan seluruh layar.
            episode == null -> WatchSkeleton()

            else -> {
                val ep = episode!!
                val stream = selectedStream
                // Daftar episode: dari katalog kalau ada; kalau tidak (mis. sedang offline) dari
                // episode yang sudah diunduh. Dengan begitu daftar episode dan tombol episode
                // berikutnya/sebelumnya tetap berfungsi tanpa internet.
                val episodes = anime?.episodes?.takeIf { it.isNotEmpty() }
                    ?: if (KyoraDownloads.siap) {
                        KyoraDownloads.episodeTerunduh(ep.animeSlug.orEmpty())
                    } else emptyList()

                // Episode yang berkasnya ada di perangkat diputar langsung dari berkas itu, tanpa
                // menyentuh jaringan sama sekali. Inilah yang membuat tontonan offline benar-benar
                // offline — bukan sekadar "biasanya masih bisa".
                val berkasLokal =
                    if (KyoraDownloads.siap) KyoraDownloads.store.berkasLokal(currentSlug) else null
                val uriLokal = berkasLokal?.file?.let { "file://${it.absolutePath}" }

                Column(Modifier.fillMaxSize()) {
                    if (stream != null || uriLokal != null) {
                        // Beri tahu PlayerHub apa yang sedang diputar, supaya Mini Player bisa
                        // menampilkan judul dan episode yang benar saat pengguna pindah halaman.
                        val nextSlug = nextEpisodeSlug(episodes, currentSlug)
                            ?: ep.nav?.nextEpisode?.takeIf { it.isNotBlank() }
                        val prevSlug = prevEpisodeSlug(episodes, currentSlug)
                            ?: ep.nav?.prevEpisode?.takeIf { it.isNotBlank() }
                        LaunchedEffect(ep, anime, currentSlug, prevSlug, nextSlug) {
                            PlayerHub.nowPlaying = NowPlaying(
                                episodeSlug = currentSlug,
                                animeSlug = anime?.slug ?: ep.animeSlug,
                                title = anime?.title ?: ep.animeTitle ?: ep.title,
                                episodeLabel = "Ep ${ep.episode ?: "-"}",
                                prevSlug = prevSlug,
                                nextSlug = nextSlug,
                            )
                        }
                        // Pindah server: semua server sudah ada di respons episode, jadi cukup
                        // mengganti daftar stream + header server itu. Posisi tontonan dibawa ke
                        // server baru; pencatatan riwayat dijeda sampai server baru benar-benar
                        // memutar, supaya posisi 0 / durasi sementara tidak menimpa riwayat.
                        val gantiServer: (Int) -> Unit = { nomor ->
                            ep.servers.firstOrNull { it.nomor == nomor }
                                ?.takeIf { it.tersedia && it.streams.isNotEmpty() }
                                ?.let { sv ->
                                    val baru = ep.copy(
                                        streams = sv.streams,
                                        streamHeaders = sv.headers.ifEmpty { ep.streamHeaders },
                                        serverTerpilih = sv.nomor,
                                        subtitles = sv.subtitles.ifEmpty { ep.subtitles },
                                    )
                                    // Posisi nyata dari pemutar (currentPosition hanya diperbarui tiap ~5 dtk).
                                    startPosition = maxOf(
                                        currentPosition,
                                        com.kyora.app.player.PlayerHub.playerOrNull()?.currentPosition ?: 0L,
                                    )
                                    menungguServer = true
                                    episode = baru
                                    PlayerHub.lastEpisode = baru
                                    KyoraDownloads.simpanStream(currentSlug, baru.streams)
                                    repo.serverUtama = sv.nomor
                                    selectedStream = com.kyora.app.data.pilihStreamUntukKualitas(
                                        baru.streams,
                                        repo.preferQuality,
                                    )
                                }
                        }
                        val serverAktifObj = ep.servers.firstOrNull { it.nomor == ep.serverTerpilih }
                        val headerGabungan = if (uriLokal != null) {
                            emptyMap()
                        } else {
                            // Gabungkan header server + stream.headers (stream.headers menang).
                            LinkedHashMap<String, String>().apply {
                                putAll(ep.streamHeaders)
                                serverAktifObj?.headers?.let { putAll(it) }
                                stream?.headers?.let { putAll(it) }
                            }
                        }
                        val subtitlesAktif = if (uriLokal != null) {
                            emptyList()
                        } else {
                            stream?.subtitles?.takeIf { it.isNotEmpty() }
                                ?: serverAktifObj?.subtitles?.takeIf { it.isNotEmpty() }
                                ?: ep.subtitles
                        }
                        KyoraVideoPlayer(
                            servers = if (uriLokal != null) emptyList() else ep.servers,
                            serverTerpilih = ep.serverTerpilih,
                            onSelectServer = gantiServer,
                            penyedia = serverAktifObj?.penyedia.orEmpty(),
                            subPenyedia = listOfNotNull(
                                serverAktifObj?.nama,
                                stream?.provider,
                            ).joinToString(" "),
                            subtitles = subtitlesAktif,
                            // Berkas lokal menang atas stream: kalau episodenya ada di perangkat,
                            // tidak ada permintaan jaringan sama sekali. Pemilih kualitas pun
                            // disembunyikan karena berkasnya sudah beresolusi pasti.
                            streamUrl = uriLokal ?: stream?.url.orEmpty(),
                            streams = if (uriLokal != null) emptyList() else ep.streams,
                            // Header datang dari API (Referer/Origin/User-Agent server video).
                            streamHeaders = headerGabungan,
                            onMuatUlangStream = { load(showSpinner = false) },
                            title = anime?.title ?: ep.animeTitle ?: "Kyora",
                            episodeLabel = "Ep ${ep.episode ?: "-"}",
                            switchingLabel = switching,
                            startPositionMs = startPosition,
                            playbackSpeed = playbackSpeed,
                            onPlaybackSpeedChange = { speed ->
                                playbackSpeed = speed
                                repo.playbackSpeed = speed
                            },
                            mediaId = currentSlug,
                            animeSlug = ep.animeSlug,
                            animeTitle = anime?.title ?: ep.animeTitle,
                            poster = anime?.poster,
                            currentEpisodeNumber = ep.episode,
                            episodes = episodes,
                            currentEpisodeSlug = currentSlug,
                            hasNext = nextSlug != null,
                            hasPrev = prevSlug != null,
                            isFullscreen = fullscreen,
                            onFullscreenChange = { fullscreen = it },
                            onPipChange = { inPip = it },
                            onSelectQuality = { chosen ->
                                if (chosen.url != stream?.url) {
                                    startPosition = maxOf(
                                        currentPosition,
                                        com.kyora.app.player.PlayerHub.playerOrNull()?.currentPosition ?: 0L,
                                    )
                                    selectedStream = chosen
                                    repo.preferQuality = chosen.quality
                                }
                            },
                            onSelectEpisode = { switchEpisode(it.slug) },
                            onNext = {
                                nextSlug?.let { switchEpisode(it) }
                            },
                            onPrev = {
                                prevSlug?.let { switchEpisode(it) }
                            },
                            onBack = {
                                // Di luar layar penuh, tombol kembali menuju detail anime ini.
                                val slug = anime?.slug ?: ep.animeSlug
                                if (slug != null) onBackToDetail(slug) else onBack()
                            },
                            onProgress = { pos, dur ->
                              var abaikan = false
                              if (menungguServer) {
                                  // Server baru dianggap sudah memutar bila durasinya terbaca dan
                                  // posisinya sudah dekat titik lanjut (atau mulai dari awal).
                                  if (dur > 0L && (startPosition <= 1500L || kotlin.math.abs(pos - startPosition) < 6000L)) {
                                      menungguServer = false
                                  } else abaikan = true
                              }
                              if (!abaikan) {
                                currentPosition = pos
                                duration = dur
                                val catatan = HistoryEntry(
                                    episodeSlug = currentSlug,
                                    animeSlug = ep.animeSlug ?: "",
                                    animeTitle = anime?.title ?: ep.animeTitle ?: "",
                                    episodeTitle = "Episode ${ep.episode ?: "-"}",
                                    poster = anime?.poster,
                                    positionMs = pos,
                                    durationMs = dur,
                                    updatedAt = System.currentTimeMillis(),
                                )
                                // Dicatat di dua tempat, bukan salah satu: server untuk sinkronisasi
                                // antarperangkat, sedangkan catatan lokal inilah yang membuat
                                // tontonan bisa dilanjutkan tanpa internet sama sekali.
                                repo.saveProgress(catatan)
                                KyoraWatchHistory.simpan(
                                    episodeSlug = catatan.episodeSlug,
                                    animeSlug = catatan.animeSlug,
                                    animeTitle = catatan.animeTitle,
                                    episodeTitle = catatan.episodeTitle,
                                    poster = catatan.poster,
                                    positionMs = pos,
                                    durationMs = dur,
                                )
                              }
                            },
                            onEnded = {
                                if (nextSlug != null && repo.autoplayNext) switchEpisode(nextSlug)
                            },
                            skipTimes = skipTimes,
                            // Tombol lewati intro dimatikan permanen.
                            skipAktif = false,
                            onSeekSample = { dari, ke ->
                                val slug = anime?.slug ?: ep.animeSlug ?: ""
                                val nomor = ep.episode.orEmpty()
                                if (slug.isNotBlank() && nomor.isNotBlank()) {
                                    scope.launch { repo.kirimSampelSeek(slug, nomor, dari, ke) }
                                }
                            },
                            modifier = if (fullscreen || inPip) Modifier.weight(1f) else Modifier,
                        )
                    } else {
                        NoStreamPanel(onRetry = { scope.launch { load(showSpinner = true) } })
                    }

                    // Halaman di bawah pemutar disembunyikan selama layar penuh atau popup.
                    if (!fullscreen && !inPip) {
                        LazyColumn(
                            Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentPadding = PaddingValues(bottom = 110.dp),
                        ) {
                            item {
                                Column(Modifier.padding(horizontal = 16.dp)) {
                                    Spacer(Modifier.height(16.dp))

                                    // Penanda episode yang sedang diputar, lalu judulnya.
                                    Text(
                                        "▶  EPISODE ${ep.episode ?: "-"}",
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.6.sp,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(com.kyora.app.ui.theme.KyoraPrimaryBrush)
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        anime?.title ?: ep.animeTitle ?: ep.title,
                                        color = KyoraForeground,
                                        fontSize = 21.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        lineHeight = 27.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )

                                    // Ringkasan singkat: poster kecil, deskripsi, tanggal rilis,
                                    // status, dan skor. Sengaja diredupkan supaya tidak menyaingi
                                    // pemutar dan judul.
                                    val judulInfo = anime?.title ?: ep.animeTitle ?: ep.title
                                    val posterInfo = anime?.poster
                                    val sinopsis = anime?.synopsis?.trim().orEmpty()
                                    val rilis = anime?.aired?.trim().orEmpty()
                                    val statusInfo = anime?.status?.trim().orEmpty()
                                    val skorInfo = anime?.score?.trim().orEmpty()
                                    if (animeMemuat && anime == null) {
                                        Spacer(Modifier.height(12.dp))
                                        WatchInfoCardSkeleton()
                                    } else if (posterInfo != null || sinopsis.isNotBlank() || rilis.isNotBlank()) {
                                        Spacer(Modifier.height(12.dp))
                                        Row(
                                            Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(com.kyora.app.ui.components.LIST_CARD_RADIUS))
                                                .background(KyoraCard)
                                                .padding(12.dp),
                                            verticalAlignment = Alignment.Top,
                                        ) {
                                            if (!posterInfo.isNullOrBlank()) {
                                                // Ukuran poster sama dengan kartu daftar (LIST_POSTER_*).
                                                AsyncImage(
                                                    model = posterInfo,
                                                    contentDescription = judulInfo,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .size(
                                                            width = com.kyora.app.ui.components.LIST_POSTER_W,
                                                            height = com.kyora.app.ui.components.LIST_POSTER_H,
                                                        )
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(KyoraBorder.copy(alpha = 0.3f)),
                                                )
                                                Spacer(Modifier.width(12.dp))
                                            }
                                            Column(Modifier.weight(1f)) {
                                                Text(
                                                    sinopsis.ifBlank { "Deskripsi belum tersedia untuk judul ini." },
                                                    color = KyoraMutedForeground,
                                                    fontSize = 12.5.sp,
                                                    lineHeight = 18.sp,
                                                    maxLines = 5,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Spacer(Modifier.height(8.dp))
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    if (rilis.isNotBlank()) {
                                                        WatchInfoTag(if (rilis.length > 18) rilis.take(18) else rilis)
                                                    }
                                                    if (statusInfo.isNotBlank()) WatchInfoTag(statusInfo)
                                                    if (skorInfo.isNotBlank()) WatchInfoTag("★ $skorInfo")
                                                }
                                            }
                                        }
                                    }

                                    // Download sekarang **satu baris saja** (ikon + judul).
                                    // Daftar kualitas & server muncul di bottom sheet setelah
                                    // baris ini diketuk — lihat DownloadSheet.
                                    // Unduhan memakai URL **stream** (berkas yang benar-benar
                                    // diputar), bukan tautan pihak ketiga dari API.
                                    if (animeMemuat && episodes.isEmpty()) {
                                        Spacer(Modifier.height(24.dp))
                                        WatchEpisodeListSkeleton()
                                    } else if (episodes.isNotEmpty()) {
                                        Spacer(Modifier.height(24.dp))
                                        Column(Modifier.kartuTonton()) {
                                            com.kyora.app.ui.components.SectionHeader(
                                                title = "Daftar Episode (${episodes.size})",
                                                icon = KyoraIcons.PlaylistPlay,
                                            )
                                            EpisodeRow(
                                                episodes = episodes,
                                                currentSlug = currentSlug,
                                                ditonton = ditonton,
                                                onSelect = { switchEpisode(it.slug) },
                                                onDownload = if (ep.streams.isNotEmpty()) {
                                                    { showDownload = true }
                                                } else null,
                                                unduhanSiap = KyoraDownloads.siap &&
                                                    KyoraDownloads.store.berkasLokal(currentSlug) != null,
                                            )
                                        }
                                    }

                                    // Komentar per episode, tepat di bawah daftar episode.
                                    Spacer(Modifier.height(28.dp))
                                    CommentsSection(
                                        episodeSlug = currentSlug,
                                        animeSlug = anime?.slug ?: ep.animeSlug,
                                        onRequireLogin = onRequireLogin,
                                        onOpenProfile = onOpenProfile,
                                        // Dari notifikasi: komentar tujuan langsung dibuka,
                                        // disorot, dan tampilan bergulir ke sana.
                                        focusCommentId = focusCommentId,
                                        onOpenPremium = onOpenPremium,
                                    )

                                    Spacer(Modifier.height(24.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Panel unduhan dari pemutar.
    //
    // Menggantikan jalur lama yang mengunduh satu stream lewat `DownloadManager` ke folder
    // Downloads publik: berkas di sana tidak bisa dikelola Kyora — tidak ada status, tidak bisa
    // dilanjutkan, tidak bisa diputar kembali di dalam aplikasi, dan episode yang sudah ada bisa
    // terunduh ulang berkali-kali. Sekarang pemutar memakai [KyoraDownloads] yang sama dengan
    // tombol unduh di halaman detail, jadi satu episode hanya punya satu catatan unduhan.
    if (showDownload) {
        val d = anime
        if (d != null) {
            com.kyora.app.ui.components.DownloadPickerSheet(
                detail = d,
                episodeAwal = d.episodes.firstOrNull { it.slug == currentSlug },
                sudahTerunduh = if (KyoraDownloads.siap)
                    KyoraDownloads.store.tasks.filter { it.tersedia() }.map { it.episodeSlug }.toSet()
                else emptySet(),
                onConfirm = { eps, kualitas ->
                    val masuk = KyoraDownloads.antrekan(
                        eps.map { e ->
                            UnduhanPermintaan(
                                animeSlug = d.slug,
                                animeTitle = d.title,
                                poster = d.poster,
                                episode = e,
                                streams = emptyList(),
                                headers = emptyMap(),
                                preferensi = kualitas,
                            )
                        }
                    )
                    Toast.makeText(
                        context,
                        if (masuk > 0) "Mengunduh $masuk episode · $kualitas"
                        else "Episode itu sudah ada di perangkat",
                        Toast.LENGTH_SHORT,
                    ).show()
                    showDownload = false
                },
                onDismiss = { showDownload = false },
            )
        } else {
            showDownload = false
        }
    }
}

/**
 * Satu baris pintu masuk ke unduhan: **ikon unduh + judul "Download"** saja.
 *
 * Dulu seluruh kualitas dan server terhampar di sini — panjang, dan mendorong daftar episode
 * jauh ke bawah. Sekarang semuanya masuk ke [com.kyora.app.ui.components.DownloadSheet].
 */
@Composable
private fun DownloadEntryRow(
    episodeLabel: String,
    qualityCount: Int,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .kacaCair(RoundedCornerShape(14.dp), elevasi = 14.dp)
            .clickable { onClick() }
            .padding(horizontal = 13.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(KyoraPrimary.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                KyoraIcons.Download,
                contentDescription = null,
                tint = KyoraPrimary,
                modifier = Modifier.size(17.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                "Download",
                color = KyoraForeground,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(1.dp))
            Text(
                "$episodeLabel · $qualityCount kualitas",
                color = KyoraMutedForeground,
                fontSize = 10.5.sp,
            )
        }
        Icon(
            KyoraIcons.ChevronRight,
            contentDescription = null,
            tint = KyoraMutedForeground,
            modifier = Modifier.size(16.dp),
        )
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
    /** Episode yang pernah ditonton → entri riwayatnya. */
    ditonton: Map<String, com.kyora.app.data.HistoryEntry> = emptyMap(),
    onSelect: (Episode) -> Unit,
    /** Unduh episode aktif — ubin ikon download di pojok kiri yang TIDAK ikut kegeser. */
    onDownload: (() -> Unit)? = null,
    unduhanSiap: Boolean = false,
) {
    val listState = rememberLazyListState()
    val currentIndex = episodes.indexOfFirst { it.slug == currentSlug }

    LaunchedEffect(currentSlug, episodes.size) {
        if (currentIndex >= 0) {
            listState.animateScrollToItem((currentIndex - 2).coerceAtLeast(0))
        }
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
        if (onDownload != null) {
            // Ubin unduh DI LUAR area scroll: tidak pernah ikut kegeser/tersembunyi.
            Box(
                Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (unduhanSiap) KyoraViolet.copy(alpha = 0.26f) else KyoraBorder
                    )
                    .clickable { onDownload() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = KyoraIcons.Download,
                    contentDescription = "Unduh episode ini",
                    tint = if (unduhanSiap) KyoraViolet else KyoraPrimary,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(9.dp))
        }
        LazyRow(
            state = listState,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            contentPadding = PaddingValues(vertical = 2.dp),
            modifier = Modifier.weight(1f),
        ) {
        items(episodes, key = { it.slug }) { ep ->
            val isCurrent = ep.slug == currentSlug
            val entri = ditonton[ep.slug]
            val sudah = entri != null && entri.durationMs > 0 && entri.progress >= 0.95f
            // Episode yang baru sebagian ditonton: ubinnya **terisi setinggi progres sebenarnya**
            // (50% = separuh ubin), bukan hanya tanda di ambang tertentu.
            val sebagian = entri != null && !sudah && entri.positionMs > 0 && entri.durationMs > 0

            // Ungu Kyora dipakai untuk SEMUA keadaan "pernah ditonton" — bukan hijau. Jadi
            // sekilas mata langsung menangkap: ungu = sudah kulewati, abu = belum.
            val latar by animateColorAsState(
                targetValue = when {
                    isCurrent -> KyoraViolet.copy(alpha = 0.38f)
                    sudah -> KyoraViolet.copy(alpha = 0.26f)
                    // Satu tingkat di atas kartu pembungkus supaya ubin jelas terlihat.
                    else -> KyoraBorder
                },
                label = "epBg",
            )
            val teks by animateColorAsState(
                targetValue = if (isCurrent) Color.White else KyoraForeground,
                label = "epFg",
            )
            val ukuran by animateDpAsState(
                targetValue = if (isCurrent) 52.dp else 48.dp,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                label = "epUkuran",
            )

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier
                        .size(ukuran)
                        .clip(RoundedCornerShape(15.dp))
                        .background(latar)
                        .clickable { onSelect(ep) },
                    contentAlignment = Alignment.Center,
                ) {
                    // "Tanda watch" yang bersih: **lingkar progres** mengelilingi nomor episode.
                    // 50% tontonan = lingkar terisi separuh. Nomor tidak pernah tertutup, jadi
                    // tetap terbaca dan tema tidak dirusak oleh blok warna besar.
                    if (sebagian && !isCurrent && entri != null) {
                        val maju = entri.progress.coerceIn(0f, 1f)
                        Canvas(
                            Modifier
                                .matchParentSize()
                                .padding(2.dp),
                        ) {
                            val tebal = 2.5.dp.toPx()
                            val geser = tebal / 2f
                            val busur = Size(size.width - tebal, size.height - tebal)
                            // Jalur dasar: samar, menandakan "pernah ditonton".
                            drawArc(
                                color = KyoraViolet.copy(alpha = 0.16f),
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(geser, geser),
                                size = busur,
                                style = Stroke(width = tebal, cap = StrokeCap.Round),
                            )
                            // Bagian yang sudah ditonton.
                            drawArc(
                                color = KyoraViolet,
                                startAngle = -90f,
                                sweepAngle = 360f * maju,
                                useCenter = false,
                                topLeft = Offset(geser, geser),
                                size = busur,
                                style = Stroke(width = tebal, cap = StrokeCap.Round),
                            )
                        }
                    }

                    // Nomor episode SELALU terlihat, dalam keadaan apa pun.
                    Text(
                        text = ep.number ?: ep.title.filter { it.isDigit() }.ifBlank { "?" },
                        color = teks,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )

                    // Sudah ditonton: lencana centang bulat penuh di sudut, kontras tinggi.
                    if (sudah && !isCurrent) {
                        Box(
                            Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 4.dp, y = (-4).dp)
                                .size(16.dp)
                                .clip(RoundedCornerShape(50))
                                .background(com.kyora.app.ui.theme.KyoraPrimaryBrush)
                                .border(1.5.dp, KyoraBackground, RoundedCornerShape(50)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                KyoraIcons.CheckCircle,
                                contentDescription = "Sudah ditonton",
                                tint = Color.White,
                                modifier = Modifier.size(11.dp),
                            )
                        }
                    }

                }
            }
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

private fun nextEpisodeSlug(episodes: List<Episode>, current: String): String? {
    val index = episodes.indexOfFirst { it.slug == current }
    if (index < 0 || index >= episodes.lastIndex) return null
    return episodes[index + 1].slug
}

private fun prevEpisodeSlug(episodes: List<Episode>, current: String): String? {
    val index = episodes.indexOfFirst { it.slug == current }
    if (index <= 0) return null
    return episodes[index - 1].slug
}


/**
 * Skeleton seluruh halaman Watch saat data episode belum tiba.
 *
 * Mengikuti tata letak asli: kotak pemutar 16:9 di bawah status bar (sama dengan
 * [com.kyora.app.player.KyoraVideoPlayer]), judul 2 baris + label episode, kartu info, lalu
 * daftar episode dan komentar.
 */
@Composable
private fun WatchSkeleton() {
    Column(Modifier.fillMaxSize()) {
        // Kotak pemutar: hitam seperti pemutar sungguhan, dengan kilau di atasnya.
        Box(
            Modifier
                .statusBarsPadding()
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(Color.Black),
        ) {
            com.kyora.app.ui.components.KyoraSkeleton(Modifier.fillMaxSize(), radius = 0.dp)
        }
        Column(
            Modifier
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState(), enabled = false),
        ) {
            Spacer(Modifier.height(16.dp))
            com.kyora.app.ui.components.KyoraSkeleton(
                Modifier.fillMaxWidth(0.8f).height(17.dp),
                radius = 6.dp,
            )
            Spacer(Modifier.height(4.dp))
            com.kyora.app.ui.components.KyoraSkeleton(
                Modifier.fillMaxWidth(0.5f).height(17.dp),
                radius = 6.dp,
            )
            Spacer(Modifier.height(3.dp))
            com.kyora.app.ui.components.KyoraSkeleton(
                Modifier.size(width = 70.dp, height = 14.dp),
                radius = 5.dp,
            )
            Spacer(Modifier.height(12.dp))
            WatchInfoCardSkeleton()
            Spacer(Modifier.height(24.dp))
            WatchEpisodeListSkeleton()
            Spacer(Modifier.height(28.dp))
            WatchCommentsHeaderSkeleton()
        }
    }
}

/** Kartu ringkasan (poster 58×82 + deskripsi + tag) — ukuran sama dengan kartu aslinya. */
@Composable
private fun WatchInfoCardSkeleton() {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(com.kyora.app.ui.components.LIST_CARD_RADIUS))
            .background(KyoraCard)
            .padding(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        com.kyora.app.ui.components.KyoraSkeleton(
            Modifier.size(
                width = com.kyora.app.ui.components.LIST_POSTER_W,
                height = com.kyora.app.ui.components.LIST_POSTER_H,
            ),
            radius = 12.dp,
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            // 5 baris deskripsi (tinggi baris 18dp seperti aslinya).
            repeat(5) { i ->
                com.kyora.app.ui.components.KyoraSkeleton(
                    Modifier.fillMaxWidth(if (i == 4) 0.55f else 1f).height(12.dp),
                    radius = 5.dp,
                )
                if (i < 4) Spacer(Modifier.height(6.dp))
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf(60, 48, 38).forEach { w ->
                    com.kyora.app.ui.components.KyoraSkeleton(
                        Modifier.size(width = w.dp, height = 18.dp),
                        radius = 50.dp,
                    )
                }
            }
        }
    }
}

/**
 * Header "Daftar Episode" (asli) + baris ubin episode (skeleton), ukuran sama dengan [EpisodeRow]:
 * ubin unduh 52dp, lalu ubin nomor 48dp yang bisa digeser.
 */
@Composable
private fun WatchEpisodeListSkeleton() {
    Column(Modifier.kartuTonton()) {
        com.kyora.app.ui.components.SectionHeader(
            title = "Daftar Episode",
            icon = KyoraIcons.PlaylistPlay,
        )
        Row(
            Modifier.padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            com.kyora.app.ui.components.KyoraSkeleton(Modifier.size(52.dp), radius = 12.dp)
            Spacer(Modifier.width(9.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                repeat(6) {
                    com.kyora.app.ui.components.KyoraSkeleton(Modifier.size(48.dp), radius = 15.dp)
                }
            }
        }
    }
}

/** Judul seksi komentar (asli) dengan jumlah berupa skeleton — dipakai di skeleton penuh. */
@Composable
private fun WatchCommentsHeaderSkeleton() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(KyoraPrimary.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                KyoraIcons.ChatBubble,
                contentDescription = null,
                tint = KyoraPrimary,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(
                "Komentar",
                color = KyoraForeground,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.2).sp,
            )
            Text(
                "Bahas episode ini bersama yang lain",
                color = KyoraMutedForeground,
                fontSize = 9.5.sp,
            )
        }
    }
    Spacer(Modifier.height(16.dp))
    repeat(2) {
        com.kyora.app.ui.components.KyoraSkeleton(
            Modifier.fillMaxWidth().height(64.dp),
            radius = 14.dp,
        )
        Spacer(Modifier.height(10.dp))
    }
}

/** Tag kecil di kartu info Watch — netral dan tidak mencolok, hanya pelengkap. */
@Composable
private fun WatchInfoTag(text: String) {
    Text(
        text,
        color = com.kyora.app.ui.theme.KyoraTagTeks,
        fontSize = 10.5.sp,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(com.kyora.app.ui.theme.KyoraTagIsi)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

/** Kartu seksi halaman Tonton: permukaan malam membulat dengan garis tipis. */
private fun Modifier.kartuTonton(): Modifier = this
    .fillMaxWidth()
    .clip(RoundedCornerShape(22.dp))
    .background(KyoraCard)
    .padding(14.dp)
