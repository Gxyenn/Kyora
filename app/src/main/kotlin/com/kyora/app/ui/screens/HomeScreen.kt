package com.kyora.app.ui.screens

import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import com.kyora.app.ui.components.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.kyora.app.KyoraApplication
import com.kyora.app.data.Anime
import com.kyora.app.data.InboxState
import com.kyora.app.data.Genre
import com.kyora.app.ui.theme.cahayaLembut
import androidx.compose.ui.layout.layout
import com.kyora.app.data.UserRole
import com.kyora.app.ui.components.kyoraAmbientGlow
import com.kyora.app.ui.components.AdminBadge
import com.kyora.app.ui.components.DevBadge
import com.kyora.app.ui.components.ErrorState
import com.kyora.app.ui.components.SectionHeader
import com.kyora.app.ui.components.SkeletonGrid
import com.kyora.app.ui.components.NotifDot
import com.kyora.app.ui.components.formatScore
import com.kyora.app.ui.components.UserAvatar
import com.kyora.app.ui.components.kyoraBackdropBrush
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.GlassBorder
import com.kyora.app.ui.theme.GlassSurface
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraHairline
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.StyleStore
import com.kyora.app.ui.theme.aksiGradien
import com.kyora.app.ui.theme.KyoraActionFrom
import com.kyora.app.ui.theme.KyoraActionTo
import com.kyora.app.ui.theme.KyoraBannerFrom
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.liquidKaca
import com.kyora.app.ui.theme.KyoraRose
import com.kyora.app.ui.theme.KyoraAdminBadge
import com.kyora.app.ui.theme.KyoraAccent
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import com.kyora.app.ui.theme.kacaCair
import com.kyora.app.ui.theme.kacaCairTipis
import androidx.compose.ui.draw.shadow

private class SectionState {
    var items by mutableStateOf<List<Anime>>(emptyList())
    var loading by mutableStateOf(true)
    var error by mutableStateOf<String?>(null)
}

/**
 * Cache beranda yang hidup selama aplikasi berjalan.
 *
 * Dulu state tiap seksi dibuat ulang dari nol setiap kali beranda dikomposisi ulang (mis. setelah
 * kembali dari halaman detail). Akibatnya daftar dikosongkan dulu, lalu dimuat lagi — berkedip,
 * dan posisi gulir hilang. Sekarang isinya disimpan di sini: saat kembali, daftar lama langsung
 * tampil sementara data terbaru menyusul di belakang **tanpa menghapus apa pun**.
 */
private object HomeFeed {
    val recent = SectionState()
    /** Seksi **Selesai**; endpoint-nya katalog `completed`. */
    val selesai = SectionState()
    var genres by mutableStateOf<List<Genre>>(emptyList())
    /** Bernilai benar setelah pemuatan pertama selesai. */
    var pernahDimuat: Boolean = false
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
    /** Membuka episode dari sebuah notifikasi balasan komentar (slug episode, id komentar). */
    onOpenEpisode: (String, String?) -> Unit = { _, _ -> },
    /** Membuka **Chat Manager**: daftar percakapan, Chat Global, dan pencarian orang. */
    onOpenChatManager: () -> Unit = {},
    /** Membuka **Chat Global langsung** (dari header chat global di beranda). */
    onOpenGlobalChat: () -> Unit = {},
    /** Membuka halaman pembelian Kyora Premium langsung (tanpa popup). */
    onOpenPremium: () -> Unit = {},
    /** Membuka halaman Afinitas dari kabar hubungan di panel lonceng. */
    onOpenAffinity: () -> Unit = {},
) {
    val repo = KyoraApplication.repo
    // Scope untuk aksi notifikasi (tandai dibaca / hapus) — keduanya fungsi suspend.
    val scope = rememberCoroutineScope()

    val recent = HomeFeed.recent
    val selesai = HomeFeed.selesai
    val genres = HomeFeed.genres
    var showGenres by remember { mutableStateOf(false) }
    var showNotif by remember { mutableStateOf(false) }

    // Notifikasi diperbarui berkala selama beranda terbuka, jadi loncengnya terasa "hidup"
    // tanpa perlu ada yang menarik-ulang layar.
    //
    // Perbaikan #3: isi lonceng tidak lagi datang dari database. Notifikasi balasan komentar
    // dicatat di perangkat begitu push tiba ([KyoraMessagingService]), dan `repo.notifikasiLokal`
    // langsung terbarui — jadi lonceng tetap hidup tanpa pembaruan ini. Yang tersisa di sini:
    // angka belum dibaca untuk ikon **Chat** ([refreshUnread]) dan pemindahan sekali saja dari
    // sisa notifikasi lama; setelah sisa itu terbaca, [refreshInbox] tidak lagi menghubungi server.
    LaunchedEffect(repo.currentUser?.id) {
        var putaran = 0
        while (true) {
            repo.refreshInbox()
            // Angka belum dibaca untuk ikon Chat sudah disegarkan berkala oleh MainActivity.
            // Permintaan afinitas/teman yang masuk dicatat ke lonceng. Dicek tiap tiga putaran
            // (30 detik) supaya tidak menambah beban jaringan setiap 10 detik.
            if (putaran % 3 == 0) {
                val masukAfinitas = repo.cloud.affinityState().getOrNull()?.incoming.orEmpty()
                val masukTeman = repo.cloud.friendState().getOrNull()?.incoming.orEmpty()
                repo.catatPermintaanMasuk(masukAfinitas, masukTeman)
                // Balasan komentar yang push-nya tidak sampai ikut masuk lonceng (lokal saja).
                runCatching { repo.sinkronBalasanKomentar() }
            }
            putaran++
            delay(10_000)
        }
    }

    // Header chat global: pesan terbaru dari room "Obrolan Global" muncul berganti di header.
    // Disegarkan tiap 15 detik — chat baru langsung terlihat di beranda tanpa membuka chat.
    var chatGlobal by remember { mutableStateOf<List<com.kyora.app.data.GlobalMessage>>(emptyList()) }
    var topClans by remember { mutableStateOf<List<com.kyora.app.data.ClanLeaderboardItem>>(emptyList()) }
    LaunchedEffect(repo.currentUser?.id) {
        while (true) {
            runCatching {
                com.kyora.app.data.ClanApi(repo.cloud).getLeaderboard("level", "all").getOrDefault(emptyList()).take(3)
            }.onSuccess { topClans = it }
            delay(60_000)
        }
    }
    LaunchedEffect(repo.currentUser?.id) {
        while (true) {
            runCatching {
                // Pakai salinan room terakhir / room bawaan supaya ticker tidak selalu menunggu
                // daftar room dari server. Bila id aslinya belum diketahui, ambil daftar sekali.
                var rooms = repo.cloud.cacheDaftarRoom() ?: com.kyora.app.data.ChatDefaults.rooms
                var room = rooms.firstOrNull { !it.isAnnouncement } ?: rooms.firstOrNull()
                if (room == null || !com.kyora.app.data.ChatDefaults.isUuid(room.id)) {
                    val gabung = com.kyora.app.data.ChatDefaults.gabung(
                        repo.cloud.globalRooms().getOrDefault(emptyList()),
                    )
                    repo.cloud.simpanCacheDaftarRoom(gabung)
                    rooms = gabung
                    room = gabung.firstOrNull { !it.isAnnouncement } ?: gabung.firstOrNull()
                }
                val id = room?.id.orEmpty()
                if (!com.kyora.app.data.ChatDefaults.isUuid(id)) {
                    return@runCatching emptyList<com.kyora.app.data.GlobalMessage>()
                }
                // Tampilkan salinan cache lebih dulu supaya header tidak berkedip kosong.
                repo.cloud.cachePesanGlobal(id)?.takeIf { it.isNotEmpty() }?.let {
                    chatGlobal = it.filterNot { m -> m.deleted }
                }
                repo.cloud.globalMessages(id, limit = 8).getOrDefault(emptyList())
            }.getOrNull()?.let { chatGlobal = it.filterNot { m -> m.deleted } }
            // Cukup sering supaya chat baru di Global langsung muncul (dengan animasi geser)
            // di beranda tanpa harus membuka layar chat.
            delay(10_000)
        }
    }

    /**
     * Memuat satu seksi.
     *
     * [tampilkanKerangka] hanya benar saat pemuatan **pertama**: kalau daftar sudah ada, isi lama
     * tetap tampil dan data baru menggantikannya begitu tiba — tidak ada kedipan "kerangka lalu
     * muat ulang". Saat menyegarkan (bukan pemuatan pertama) respons diambil segar dari jaringan,
     * jadi perubahan di API langsung ikut terbarui.
     */
    suspend fun loadSection(state: SectionState, action: String, tampilkanKerangka: Boolean) {
        if (tampilkanKerangka && state.items.isEmpty()) state.loading = true
        state.error = null
        runCatching { repo.api.list(action, refresh = !tampilkanKerangka) }
            .onSuccess { state.items = it.items }
            .onFailure {
                // Kegagalan menyegarkan tidak boleh menghapus daftar yang sudah tampil.
                if (state.items.isEmpty()) state.error = it.message
            }
        state.loading = false
    }

    var reloadToken by remember { mutableIntStateOf(0) }

    LaunchedEffect(reloadToken) {
        val pertama = !HomeFeed.pernahDimuat
        HomeFeed.pernahDimuat = true
        coroutineScope {
            val r = async { loadSection(recent, "ongoing", pertama) }
            val s = async { loadSection(selesai, "completed", pertama) }
            val g = async { runCatching { repo.api.genres() }.getOrDefault(HomeFeed.genres) }
            r.await(); s.await()
            HomeFeed.genres = g.await()
        }
    }

    // Penyegaran berkala: selama beranda terbuka, daftar ikut terbarui sendiri kalau API punya
    // data baru. Isinya hanya diperbarui di tempat — tidak dikosongkan lebih dulu.
    LaunchedEffect(reloadToken) {
        while (true) {
            delay(90_000)
            coroutineScope {
                launch { loadSection(recent, "ongoing", false) }
                launch { loadSection(selesai, "completed", false) }
            }
        }
    }

    // Animasi masuk hanya untuk pembukaan pertama: jendelanya ditutup tak lama setelah beranda
    // tampil, supaya menggulir tidak pernah memicu animasi lagi.
    LaunchedEffect(Unit) {
        delay(1500)
        RevealBeranda.jendelaAwal = false
    }

    Box(
        Modifier
            .fillMaxSize()
            .kyoraAmbientGlow()
    ) {
        LazyColumn(
            Modifier.fillMaxSize(),
            // Posisi gulir beranda juga dipertahankan saat membuka detail lalu kembali.
            state = rememberSaveable(saver = LazyListState.Saver) { LazyListState() },
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 0.dp, bottom = 108.dp),
        ) {
            item {
                Reveal("header") {
                    HomeHeader(
                        onOpenChatManager = onOpenChatManager,
                        // Perbaikan #3: angka di lonceng dihitung dari daftar lokal, bukan dari
                        // kotak masuk server — karena server tidak lagi menyimpan kabar balasan.
                        unread = repo.jumlahNotifikasiLokal,
                        chatUnread = repo.unread.chat,
                        onNotif = { showNotif = true },
                    )
                }
            }

            // Kolom pencarian + chips filter jenis konten (Semua / Anime / Donghua).
            item {
                Reveal("cari", delayMs = 60) {
                    Column {
                        KyoraSearchBar(onClick = onSearch)
                        Spacer(Modifier.height(16.dp))
                    }
                }
            }

            if (topClans.isNotEmpty()) {
                item {
                    Reveal("top-clan", delayMs = 45) {
                        Column(Modifier.padding(bottom = 12.dp)) {
                            SectionHeader(title = "TOP CLAN")
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                topClans.forEachIndexed { idx, c ->
                                    Row(
                                        Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(KyoraCard).padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text("#${idx + 1}", color = KyoraPrimary, fontSize = 11.sp, fontWeight = FontWeight.Black)
                                        Spacer(Modifier.width(6.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(c.name, color = KyoraForeground, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("Lv.${c.level} · ${c.memberCount} anggota", color = KyoraMutedForeground, fontSize = 9.5.sp, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Header chat global: pesan terbaru berganti sendiri tiap ada chat baru di global.
            if (chatGlobal.isNotEmpty()) {
                item {
                    Reveal("ticker", delayMs = 40, gaya = GayaReveal.DariKiri) {
                        Column {
                            ChatTicker(pesan = chatGlobal, onOpenChat = onOpenGlobalChat)
                            Spacer(Modifier.height(12.dp))
                        }
                    }
                }
            }

            // Hero banner: sumbernya daftar ONGOING (bukan populer), sudah bisa digeser manual.
            val heroSlides = recent.items.take(HERO_SLIDES)
            if (heroSlides.isNotEmpty()) {
                item { Reveal("hero", delayMs = 120, gaya = GayaReveal.Zoom) { PopularHeroCarousel(heroSlides, onOpenAnime) } }
            }

            // Banner "Unlock Kyora Premium" → ukurannya sama dengan banner Global Chat, langsung buka halaman Premium.
            item {
                Reveal("premium", delayMs = 150, gaya = GayaReveal.Zoom) {
                    com.kyora.app.ui.components.BannerPremium(
                        modifier = Modifier.padding(top = 12.dp),
                        onClick = onOpenPremium,
                    )
                }
            }

            item {
                Reveal("genreJudul", delayMs = 180, gaya = GayaReveal.DariKiri) {
                    Column {
                        Spacer(Modifier.height(20.dp))
                        SectionHeader(
                            title = "Genre",
                            onSeeAll = if (genres.isNotEmpty()) ({ showGenres = true }) else null,
                        )
                    }
                }
            }
            item {
                Reveal("genreBaris", delayMs = 240) {
                    Column {
                        GenreTileRow(
                            // Cukup 8 genre: pilnya membungkus, jadi jumlah ini setara ±3 baris.
                            genres = genres.take(8),
                            onAll = { showGenres = true },
                            onGenre = onOpenGenre,
                        )
                        Spacer(Modifier.height(26.dp))
                    }
                }
            }

            item {
                Reveal("seksi-update", delayMs = 300) {
                    UpdateTerbaru(
                        state = recent,
                        onSeeAll = { onSeeAll("ongoing") },
                        onRetry = { reloadToken++ },
                        onOpenAnime = onOpenAnime,
                    )
                }
            }

            item {
                Column {
                    SectionHeader(
                        title = "Selesai",
                        icon = KyoraIcons.CheckCircle,
                        onSeeAll = { onSeeAll("completed") },
                    )
                    when {
                        selesai.loading -> SkeletonGrid(count = 6)
                        selesai.error != null -> ErrorState(selesai.error!!, { reloadToken++ })
                        selesai.items.isEmpty() -> Text(
                            "Belum ada data",
                            color = KyoraMutedForeground,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(vertical = 18.dp),
                        )
                    }
                }
            }
            val daftarBawah =
                if (selesai.loading || selesai.error != null) emptyList() else selesai.items.take(10)
            items(daftarBawah.size) { i ->
                val anime = daftarBawah[i]
                com.kyora.app.ui.components.AnimeListRow(
                    anime = anime,
                    onClick = { onOpenAnime(anime) },
                    modifier = Modifier.padding(bottom = 10.dp),
                    tepi = 0.dp,
                )
            }
        }
    }

    if (showGenres && genres.isNotEmpty()) {
        com.kyora.app.ui.components.GenreBottomSheet(
            genres = genres,
            onGenre = { showGenres = false; onOpenGenre(it) },
            onDismiss = { showGenres = false },
        )
    }

    if (showNotif) {
        com.kyora.app.ui.components.NotificationSheet(
            // Perbaikan #3: isi panel dibangun dari daftar lokal. `InboxState` dipakai apa adanya
            // supaya bentuk panel tidak berubah sedikit pun — yang berubah hanya sumber datanya.
            state = InboxState(
                items = repo.notifikasiLokal,
                unread = repo.jumlahNotifikasiLokal,
            ),
            onDismiss = { showNotif = false },
            onOpenReply = { item ->
                showNotif = false
                // Notifikasi yang diketuk langsung ditandai terbaca — angkanya di lonceng ikut
                // turun tanpa perlu menekan "tandai semua". Penandaannya lokal, karena barisnya
                // memang tidak ada di server.
                repo.tandaiNotifikasiLokalDibaca(item.id)
                // Buka episodenya sambil membawa id komentar: di sana komentar itu otomatis
                // dibuka, disorot, dan tampilan bergulir ke sana.
                if (item.refSlug.isNotBlank()) onOpenEpisode(item.refSlug, item.refId)
            },
            onOpenAffinity = { item ->
                showNotif = false
                repo.tandaiNotifikasiLokalDibaca(item.id)
                // Permintaan teman dikelola di Chat Manager; permintaan afinitas di layar Afinitas.
                if (item.isFriend) onOpenChatManager() else onOpenAffinity()
            },
            // Percakapan tidak lagi ditampilkan di panel notifikasi; satu baris ini yang
            // mengantarkan ke Chat Manager.
            onOpenChatManager = {
                showNotif = false
                onOpenChatManager()
            },
            onReadAll = { repo.tandaiSemuaNotifikasiLokalDibaca() },
            onDelete = { item -> repo.hapusNotifikasiLokal(item.id) },
        )
    }
}

/**
 * Catatan animasi masuk beranda — hidup selama proses aplikasi, bukan selama item ada di layar.
 *
 * Item `LazyColumn` dibuang dari komposisi saat keluar layar dan dibuat lagi saat digulir
 * kembali. Kalau animasi masuk disimpan di dalam item, ia **terputar ulang setiap kali item
 * muncul lagi** — terasa seperti daftar "berkedip" dan menahan gulir. Karena itu status
 * "sudah dianimasikan" disimpan di sini.
 */
private object RevealBeranda {
    /** Kunci bagian yang sudah beranimasi masuk sekali. */
    val sudah = mutableSetOf<String>()

    /**
     * Hanya bagian yang sudah ada di komposisi awal beranda yang beranimasi. Setelah jendela
     * singkat ini lewat, bagian yang baru muncul karena digulir langsung tampil tanpa animasi.
     */
    @Volatile
    var jendelaAwal = true
}

/**
 * Memunculkan isi dengan animasi halus **satu kali saja**, saat beranda pertama dibuka.
 *
 * Tiap bagian (header, pencarian, hero, genre, seksi katalog) masuk dengan fade + geser naik yang
 * singkat dan jeda bertingkat. Sesudahnya — saat digulir keluar lalu masuk lagi, atau bagian yang
 * baru terlihat karena menggulir — isi langsung tampil apa adanya: tanpa animasi, tanpa menahan
 * gulir. [kunci] harus unik per bagian.
 */
@Composable
private fun Reveal(
    kunci: String,
    delayMs: Int = 0,
    gaya: GayaReveal = GayaReveal.Naik,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val perluAnimasi = remember { RevealBeranda.jendelaAwal && kunci !in RevealBeranda.sudah }
    if (!perluAnimasi) {
        Box(modifier) { content() }
        return
    }
    var tampil by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        tampil = true
        RevealBeranda.sudah += kunci
    }
    AnimatedVisibility(
        visible = tampil,
        enter = when (gaya) {
            // Naik: fade + geser naik singkat (header, pencarian, seksi katalog).
            GayaReveal.Naik -> fadeIn(
                tween(durationMillis = 360, delayMillis = delayMs, easing = EaseOutCubic)
            ) + slideInVertically(
                animationSpec = tween(durationMillis = 400, delayMillis = delayMs, easing = EaseOutCubic),
                initialOffsetY = { it / 6 },
            )
            // Zoom: banner membesar halus dari 92% sambil memudar masuk, sedikit lebih lambat
            // supaya terasa sebagai elemen utama.
            GayaReveal.Zoom -> fadeIn(
                tween(durationMillis = 480, delayMillis = delayMs, easing = EaseOutCubic)
            ) + scaleIn(
                animationSpec = tween(durationMillis = 560, delayMillis = delayMs, easing = EaseOutCubic),
                initialScale = 0.92f,
            ) + slideInVertically(
                animationSpec = tween(durationMillis = 520, delayMillis = delayMs, easing = EaseOutCubic),
                initialOffsetY = { it / 12 },
            )
            // Dari samping: ticker chat & judul seksi menyelinap dari tepi kiri/kanan.
            GayaReveal.DariKiri -> fadeIn(
                tween(durationMillis = 360, delayMillis = delayMs, easing = EaseOutCubic)
            ) + slideInHorizontally(
                animationSpec = tween(durationMillis = 420, delayMillis = delayMs, easing = EaseOutCubic),
                initialOffsetX = { -it / 5 },
            )
            GayaReveal.DariKanan -> fadeIn(
                tween(durationMillis = 360, delayMillis = delayMs, easing = EaseOutCubic)
            ) + slideInHorizontally(
                animationSpec = tween(durationMillis = 420, delayMillis = delayMs, easing = EaseOutCubic),
                initialOffsetX = { it / 5 },
            )
        },
        modifier = modifier,
    ) { content() }
}

/** Jenis animasi masuk untuk [Reveal] di beranda. */
private enum class GayaReveal { Naik, Zoom, DariKiri, DariKanan }

/** Seksi **Update Terbaru**: kartu poster yang digeser ke samping. */
@Composable
private fun UpdateTerbaru(
    state: SectionState,
    onSeeAll: () -> Unit,
    onRetry: () -> Unit,
    onOpenAnime: (Anime) -> Unit,
) {
    Column {
        SectionHeader(title = "Update Terbaru", icon = KyoraIcons.NewReleases, onSeeAll = onSeeAll)
        when {
            state.loading -> SkeletonGrid(count = 3)
            state.error != null -> ErrorState(state.error!!, onRetry)
            state.items.isEmpty() -> Text(
                "Belum ada data",
                color = KyoraMutedForeground,
                fontSize = 12.sp,
                modifier = Modifier.padding(vertical = 18.dp),
            )
            else -> androidx.compose.foundation.lazy.LazyRow(
                // Melebar 16dp ke kiri-kanan (menembus padding halaman) supaya cahaya lembut
                // kartu pertama/terakhir tidak terpotong di tepi baris.
                modifier = Modifier.layout { ukur, batas ->
                    val ekstra = 16.dp.roundToPx()
                    val p = ukur.measure(batas.copy(maxWidth = batas.maxWidth + ekstra * 2))
                    layout(p.width - ekstra * 2, p.height) { p.place(-ekstra, 0) }
                },
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp),
            ) {
                val daftar = state.items.take(18)
                items(daftar.size) { i -> KartuUpdate(daftar[i], kecil = true) { onOpenAnime(daftar[i]) } }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
internal fun KartuUpdate(
    anime: Anime,
    /** Penanda hubungan/tipe di kiri atas (dipakai halaman detail). */
    label: String? = null,
    /** Skor di kanan atas (dipakai halaman detail). */
    skor: String? = null,
    /** Varian besar untuk beranda (nama lama `kecil`): kartu lebih lega. Halaman lain memakai ukuran biasa. */
    kecil: Boolean = false,
    onClick: () -> Unit,
) {
    val judul = com.kyora.app.data.judulTampil(anime)
    val episode = com.kyora.app.ui.components.EpisodeBadgeText(anime.episode)
    Column(
        Modifier
            .width(if (kecil) 130.dp else 122.dp)
            .then(if (kecil) Modifier.cahayaLembut(jangkauan = 16.dp, intensitas = 0.15f, geserY = 8.dp) else Modifier)
            .clip(RoundedCornerShape(if (kecil) 22.dp else 20.dp))
            .background(KyoraCard)
            .clickable(onClick = onClick),
    ) {
        Box(Modifier.fillMaxWidth().height(if (kecil) 174.dp else 160.dp)) {
            coil.compose.AsyncImage(
                model = anime.poster,
                contentDescription = judul,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            label?.let {
                Text(
                    it,
                    color = Color.White,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .widthIn(max = if (skor == null) 106.dp else 62.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(com.kyora.app.ui.theme.KyoraPrimaryBrush)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
            skor?.let {
                Text(
                    "★ $it",
                    color = Color.White,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black.copy(alpha = 0.65f))
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                )
            }
            if (episode != null) {
                Text(
                    "Ep $episode",
                    color = Color.White,
                    fontSize = if (kecil) 11.5.sp else 11.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(9.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black.copy(alpha = 0.65f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
        // Tinggi tetap supaya semua kartu sejajar, judul satu maupun dua baris.
        Box(Modifier.fillMaxWidth().height(if (kecil) 58.dp else 56.dp).padding(horizontal = if (kecil) 11.dp else 11.dp, vertical = if (kecil) 9.dp else 9.dp)) {
            Text(
                judul,
                color = KyoraForeground,
                fontSize = if (kecil) 12.sp else 11.5.sp,
                lineHeight = if (kecil) 15.5.sp else 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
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
            // Solid (bukan kaca putih bergradien) supaya senada dengan kartu lain.
            .liquidKaca(RoundedCornerShape(50))
            .clickable { onClick() }
            .heightIn(min = 52.dp)
            .padding(start = 18.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = KyoraIcons.Search,
            contentDescription = null,
            tint = KyoraPrimary,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(11.dp))
        Text(
            text = "Cari anime, genre, atau judul…",
            color = KyoraMutedForeground,
            fontSize = 13.sp,
            modifier = Modifier.weight(1f),
        )
        Box(
            Modifier
                .clip(RoundedCornerShape(50))
                .background(com.kyora.app.ui.theme.KyoraPrimaryBrush)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Text(
                "Cari",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

/**
 * Header beranda: logo Kyora dan tombol informasi.
 *
 * Ikon gerigi (Setelan) dan popup "Tentang Kyora" sekarang tinggal di tab **Profil**. Di header
 * yang tersisa hanya dua hal yang memang sering dipakai: **lonceng komentar** dan **ikon Chat**
 * (Chat Manager: percakapan pribadi, Chat Global, dan pencarian orang).
 */
@Composable
private fun HomeHeader(
    onOpenChatManager: () -> Unit,
    unread: Int,
    chatUnread: Int,
    onNotif: () -> Unit,
) {
    val repo = KyoraApplication.repo
    val pengguna = repo.currentUser
    Row(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 12.dp, bottom = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
        ) {
            // Avatar akun sendiri (bukan logo Kyora): foto profil bila ada, else wajah Kyora.
            // Pakai overload KyoraUser supaya bingkai peringkat Leaderboard ikut terpasang.
            Box(Modifier.clickable { onNotif() }) {
                if (pengguna?.avatarUrl != null) {
                    UserAvatar(pengguna, size = 38.dp)
                } else {
                    com.kyora.app.ui.components.KyoraFaceAvatar(size = 38.dp)
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    // Nama akun yang login — tamu tetap melihat "Kyora".
                    pengguna?.displayName?.takeIf { it.isNotBlank() } ?: "Kyora",
                    color = KyoraForeground,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-0.4).sp,
                    maxLines = 1,
                )
                // Deskripsi diganti ikon mini: riwayat & bookmark — dengan angka masing-masing.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    HeaderMiniStat(
                        icon = KyoraIcons.History,
                        label = "${repo.history().size}",
                    )
                    Spacer(Modifier.width(10.dp))
                    HeaderMiniStat(
                        icon = KyoraIcons.Bookmark,
                        label = "${repo.favourites().size}",
                    )
                }
            }
        }
        // Setelan pindah ke tab Profil. Di sini: lonceng notifikasi + ikon info aplikasi.
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            HeaderNotif(unread = unread, onClick = onNotif)
            HeaderIcon(
                icon = KyoraIcons.ChatBubble,
                label = "Chat",
                badge = chatUnread,
                onClick = onOpenChatManager,
            )
        }
    }
}

/** Statistik mini di bawah nama akun: ikon riwayat/bookmark + angka. */
@Composable
private fun HeaderMiniStat(icon: ImageVector, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            icon,
            contentDescription = null,
            tint = KyoraMutedForeground,
            modifier = Modifier.size(12.dp),
        )
        Spacer(Modifier.width(3.dp))
        Text(
            label,
            color = KyoraMutedForeground,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

/**
 * Header chat global di beranda: pesan terbaru berganti otomatis.
 *
 * Menampilkan satu pesan chat global dalam kapsul kecil (avatar + nama + isi pesan). Tiap ada
 * pesan baru masuk (daftar berubah), tampilan langsung berganti ke pesan terbaru; bila cuma
 * satu–dua pesan, tetap beranimasi bolak-balik supaya header terasa hidup. Diketuk → chat global.
 */
@Composable
private fun ChatTicker(
    pesan: List<com.kyora.app.data.GlobalMessage>,
    onOpenChat: () -> Unit,
) {
    if (pesan.isEmpty()) return
    // Hanya pesan TERBARU yang ditampilkan. Urutan kiriman server tidak diandalkan (ada versi
    // yang mengirim menaik, ada yang menurun), jadi yang terbaru dicari langsung dari
    // stempel waktunya — bukan sekadar mengambil elemen pertama.
    val current = pesan.maxByOrNull { it.createdAt } ?: pesan.first()

    // Setiap kali pesan terbaru berganti, isi header bergeser halus (fade + slide) ke pesan
    // baru — bukan melompat tiba-tiba. Border dan lencana menyesuaikan peran pengirim:
    // Developer/admin mendapat garis aksen, member biasa tetap hairline netral.
    AnimatedContent(
        targetState = current,
        transitionSpec = {
            (fadeIn(tween(320)) + slideInVertically(tween(320)) { it / 2 }) togetherWith
                (fadeOut(tween(180)) + slideOutVertically(tween(180)) { -it / 2 })
        },
        label = "tickerChatGlobal",
    ) { chat ->
        val author = chat.author
        // Gaya baru: banner tenang dan modern — kartu gelap bergaris tipis, titik LIVE berdenyut,
        // dan pengirim + pesan dalam satu baris keterangan. Tidak lagi meniru gelembung chat
        // biasa, supaya jelas ini ringkasan resmi dari Chat Global, bukan isi pengguna biasa.
        val bentukKartu = RoundedCornerShape(18.dp)
        val denyut by androidx.compose.animation.core.rememberInfiniteTransition(label = "liveChat").animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                tween(900),
                androidx.compose.animation.core.RepeatMode.Reverse,
            ),
            label = "denyutLive",
        )
        Row(
            Modifier
                .fillMaxWidth()
                .liquidKaca(bentukKartu)
                .clickable { onOpenChat() }
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Tanpa clip di sekeliling avatar: bingkainya harus tampil utuh.
            Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                UserAvatar(chat.author, size = 36.dp)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(6.dp)
                            .background(Color(0xFF22C55E).copy(alpha = denyut), CircleShape),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "Chat Global",
                        color = KyoraForeground,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Spacer(Modifier.width(7.dp))
                    com.kyora.app.ui.components.LencanaPeran(
                        isOwner = author.isOwner,
                        role = author.role,
                        tag = author.tag,
                        devTagStyle = author.devTagStyle,
                        adminTagStyle = author.adminTagStyle,
                        fontSize = 6.5f,
                        userId = author.id,
                        levelRank = author.levelRank,
                        donorRank = author.donorRank,
                        giveawayRank = author.giveawayRank,
                    )
                }
                Spacer(Modifier.height(3.dp))
                if (!chat.deleted && com.kyora.app.data.idGift(chat.body) != null) {
                    com.kyora.app.ui.components.TeksKilau("🎁 ${author.displayName} mengirim Gift Premium", fontSize = 11.sp)
                } else Text(
                    // Pengirim dan isi pesan digabung dalam satu baris keterangan: ringkas dan
                    // tetap terbaca. Pesan gambar tampil sebagai "mengirim foto".
                    buildString {
                        append(author.displayName)
                        append(" · ")
                        append(
                            when {
                                chat.deleted -> "Pesan dihapus"
                                chat.sticker.isNotEmpty() -> "Mengirim stiker"
                                chat.images.isNotEmpty() -> "Mengirim foto"
                                else -> com.kyora.app.data.censorImageBody(chat.body)
                            },
                        )
                    },
                    color = KyoraMutedForeground,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(6.dp))
            Icon(
                KyoraIcons.ChevronRight,
                contentDescription = null,
                tint = KyoraMutedForeground,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

/** Lonceng notifikasi di beranda; bergoyang selama ada yang belum dibaca. */
@Composable
private fun HeaderNotif(unread: Int, onClick: () -> Unit) {
    HeaderIcon(icon = KyoraIcons.Notif, label = "Notifikasi", badge = unread, onClick = onClick, goyang = true)
}

/* ──────────────────────────────────────────────────────────────────── genre beranda ── */

/**
 * Baris genre beranda — **pil gelap yang membungkus** ke baris berikutnya, sama seperti daftar
 * "Semua Genre": tiap pil berisi nama genre lalu tanda panah kecil di kanan.
 *
 * Sebelumnya deretan petak gradien yang harus digeser ke samping: warnanya ramai, hanya sebagian
 * genre yang terlihat, dan arah gesernya tidak jelas. Versi membungkus ini lebih tenang (satu
 * warna permukaan + hairline), semua genre kebaca sekaligus, dan panahnya menandakan "masuk".
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun GenreTileRow(
    genres: List<Genre>,
    onAll: () -> Unit,
    onGenre: (Genre) -> Unit,
) {
    androidx.compose.foundation.layout.FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(9.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        GenrePill(label = "Semua Genre", onClick = onAll, ikon = KyoraIcons.Apps, unggulan = true)
        genres.forEach { g ->
            GenrePill(label = g.name, onClick = { onGenre(g) })
        }
    }
}

/**
 * Satu pil genre: permukaan gelap membulat penuh, teks terang, lalu panah kecil di ujung kanan.
 * Pil "Semua Genre" memakai ikon petak dan teks aksen — satu-satunya penanda ungu di baris ini.
 */
@Composable
private fun GenrePill(
    label: String,
    onClick: () -> Unit,
    ikon: ImageVector? = null,
    unggulan: Boolean = false,
) {
    val bentuk = RoundedCornerShape(50)
    Row(
        Modifier
            .then(if (unggulan) Modifier.cahayaLembut(jangkauan = 12.dp, intensitas = 0.20f, geserY = 3.dp) else Modifier)
            .liquidKaca(bentuk, if (unggulan) 1.5f else 1f)
            .clickable { onClick() }
            .padding(start = 14.dp, end = 11.dp, top = 9.dp, bottom = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (ikon != null) {
            Icon(
                ikon,
                contentDescription = null,
                tint = KyoraPrimary,
                modifier = Modifier.size(13.dp),
            )
            Spacer(Modifier.width(7.dp))
        }
        Text(
            label,
            color = if (unggulan) KyoraPrimary else KyoraForeground.copy(alpha = 0.95f),
            fontSize = 12.5.sp,
            fontWeight = if (unggulan) FontWeight.Bold else FontWeight.SemiBold,
            maxLines = 1,
        )
        Spacer(Modifier.width(7.dp))
        Icon(
            KyoraIcons.ChevronRight,
            contentDescription = null,
            tint = if (unggulan) KyoraPrimary.copy(alpha = 0.85f)
            else KyoraMutedForeground.copy(alpha = 0.85f),
            modifier = Modifier.size(13.dp),
        )
    }
}

/** Tombol aksi header: bulat polos, berubah biru saat ada yang baru, dengan angka di sudutnya. */
@Composable
private fun HeaderIcon(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    badge: Int = 0,
    goyang: Boolean = false,
) {
    val ada = badge > 0
    val sudut = remember { Animatable(0f) }
    // Goyang (atau membal) sebentar, lalu diam beberapa detik.
    LaunchedEffect(ada) {
        sudut.snapTo(0f)
        while (ada) {
            listOf(1f, -0.8f, 0.6f, -0.4f, 0.2f, 0f).forEach { sudut.animateTo(it, tween(90)) }
            delay(2_600)
        }
    }
    Box(Modifier.size(46.dp)) {
        Box(
            Modifier
                .align(Alignment.Center)
                .size(42.dp)
                .clip(CircleShape)
                // Tanpa latar: ikon menyatu dengan halaman; tandanya cukup lencana berangka.
                .clickable { onClick() },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon,
                contentDescription = label,
                tint = KyoraForeground,
                modifier = Modifier
                    .size(21.dp)
                    .graphicsLayer {
                        if (goyang) {
                            rotationZ = sudut.value * 18f
                            transformOrigin = TransformOrigin(0.5f, 0.1f)
                        } else {
                            val s = 1f + kotlin.math.abs(sudut.value) * 0.18f
                            scaleX = s
                            scaleY = s
                        }
                    },
            )
        }
        NotifDot(count = badge, modifier = Modifier.align(Alignment.TopEnd))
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
    // Pager: bisa DIGESER manual dengan jari, dan tetap berpindah otomatis bila dibiarkan.
    val pagerState = rememberPagerState(pageCount = { slides.size })

    LaunchedEffect(pagerState, slides.size) {
        if (slides.size <= 1) return@LaunchedEffect
        while (true) {
            delay(HERO_INTERVAL_MS)
            // Jangan berpindah saat pengguna sedang memegang/g menggeser halaman.
            if (!pagerState.isScrollInProgress && pagerState.settledPage < slides.size) {
                val target = (pagerState.settledPage + 1) % slides.size
                pagerState.animateScrollToPage(target)
            } else if (pagerState.isScrollInProgress) {
                delay(1200)
            }
        }
    }

    Column(Modifier.fillMaxWidth()) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth(),
            pageSpacing = 12.dp,
        ) { page ->
            val anime = slides.getOrNull(page) ?: slides.first()
            // Bentuk banner sama dengan kartu unggulan di Jelajah.
            FeaturedBrowseCard(
                anime = anime,
                onClick = { onOpenAnime(anime) },
                label = "TERBARU #${page + 1}",
            )
        }

        if (slides.size > 1) {
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                slides.indices.forEach { i ->
                    val active = i == pagerState.settledPage
                    val lebar by animateDpAsState(
                        targetValue = if (active) 20.dp else 7.dp,
                        animationSpec = tween(360, easing = EaseOutCubic),
                        label = "heroDotWidth",
                    )
                    val warna by animateColorAsState(
                        targetValue = if (active) KyoraPrimary else KyoraMutedForeground.copy(alpha = 0.35f),
                        animationSpec = tween(360, easing = EaseOutCubic),
                        label = "heroDotColor",
                    )
                    Box(
                        Modifier
                            .padding(horizontal = 3.dp)
                            .size(width = lebar, height = 7.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(warna)
                            .clickable { }
                    )
                }
            }
        }
    }
}
