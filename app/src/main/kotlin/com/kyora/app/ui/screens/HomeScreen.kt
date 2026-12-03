package com.kyora.app.ui.screens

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
import androidx.compose.material3.Icon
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
import com.kyora.app.data.Genre
import com.kyora.app.data.UserRole
import com.kyora.app.ui.components.kyoraAmbientGlow
import com.kyora.app.ui.components.AdminBadge
import com.kyora.app.ui.components.AnimeGridStatic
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
import com.kyora.app.ui.theme.KyoraGold
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.StyleStore
import com.kyora.app.ui.theme.aksiGradien
import com.kyora.app.ui.theme.KyoraActionFrom
import com.kyora.app.ui.theme.KyoraActionTo
import com.kyora.app.ui.theme.KyoraBannerFrom
import com.kyora.app.ui.theme.KyoraPrimary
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
    val popular = SectionState()
    val recent = SectionState()
    /** Seksi **Selesai** — dulu "Rekomendasi"; endpoint-nya katalog `completed`. */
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
) {
    val repo = KyoraApplication.repo
    // Scope untuk aksi notifikasi (tandai dibaca / hapus) — keduanya fungsi suspend.
    val scope = rememberCoroutineScope()

    val popular = HomeFeed.popular
    val recent = HomeFeed.recent
    val selesai = HomeFeed.selesai
    val genres = HomeFeed.genres
    var showGenres by remember { mutableStateOf(false) }
    var showNotif by remember { mutableStateOf(false) }

    // Notifikasi diperbarui berkala selama beranda terbuka, jadi loncengnya terasa "hidup"
    // tanpa perlu ada yang menarik-ulang layar.
    LaunchedEffect(repo.currentUser?.id) {
        while (true) {
            repo.refreshInbox()
            // Angka belum dibaca untuk ikon Chat (DM + Chat Global) ikut disegarkan, jadi badge
            // di beranda selalu benar tanpa perlu membuka layar chat.
            repo.refreshUnread()
            delay(10_000)
        }
    }

    // Header chat global: pesan terbaru dari room "Obrolan Global" muncul berganti di header.
    // Disegarkan tiap 15 detik — chat baru langsung terlihat di beranda tanpa membuka chat.
    var chatGlobal by remember { mutableStateOf<List<com.kyora.app.data.GlobalMessage>>(emptyList()) }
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
            val p = async { loadSection(popular, "popular", pertama) }
            val r = async { loadSection(recent, "recent-updates", pertama) }
            val s = async { loadSection(selesai, "completed", pertama) }
            val g = async { runCatching { repo.api.genres() }.getOrDefault(HomeFeed.genres) }
            p.await(); r.await(); s.await()
            HomeFeed.genres = g.await()
        }
    }

    // Penyegaran berkala: selama beranda terbuka, daftar ikut terbarui sendiri kalau API punya
    // data baru. Isinya hanya diperbarui di tempat — tidak dikosongkan lebih dulu.
    LaunchedEffect(reloadToken) {
        while (true) {
            delay(90_000)
            coroutineScope {
                launch { loadSection(popular, "popular", false) }
                launch { loadSection(recent, "recent-updates", false) }
                launch { loadSection(selesai, "completed", false) }
            }
        }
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
                Reveal {
                    HomeHeader(
                        onOpenChatManager = onOpenChatManager,
                        unread = repo.inbox.unread,
                        chatUnread = repo.unread.chat,
                        onNotif = { showNotif = true },
                    )
                }
            }

            // Kolom pencarian + chips filter jenis konten (Semua / Anime / Donghua).
            item {
                Reveal(delayMs = 60) {
                    Column {
                        KyoraSearchBar(onClick = onSearch)
                        Spacer(Modifier.height(16.dp))
                    }
                }
            }

            // Header chat global: pesan terbaru berganti sendiri tiap ada chat baru di global.
            if (chatGlobal.isNotEmpty()) {
                item {
                    Reveal(delayMs = 40) {
                        Column {
                            ChatTicker(pesan = chatGlobal, onOpenChat = onOpenGlobalChat)
                            Spacer(Modifier.height(12.dp))
                        }
                    }
                }
            }

            // Hero banner: sumbernya UPDATE TERBARU (bukan populer), sudah bisa digeser manual.
            val heroSlides = recent.items.take(HERO_SLIDES)
            if (heroSlides.isNotEmpty()) {
                item { Reveal(delayMs = 120) { PopularHeroCarousel(heroSlides, onOpenAnime) } }
            }

            item {
                Reveal(delayMs = 180) {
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
                Reveal(delayMs = 240) {
                    Column {
                        GenreTileRow(
                            genres = genres.take(14),
                            onAll = { showGenres = true },
                            onGenre = onOpenGenre,
                        )
                        Spacer(Modifier.height(26.dp))
                    }
                }
            }

            sectionBlock(
                state = recent,
                title = "Update Terbaru",
                icon = KyoraIcons.NewReleases,
                delayMs = 300,
                onSeeAll = { onSeeAll("recent-updates") },
                onRetry = { reloadToken++ },
                onOpenAnime = onOpenAnime,
            )
            sectionBlock(
                state = popular,
                title = "Populer",
                icon = KyoraIcons.Whatshot,
                delayMs = 360,
                onSeeAll = { onSeeAll("popular") },
                onRetry = { reloadToken++ },
                onOpenAnime = onOpenAnime,
            )
            sectionBlock(
                state = selesai,
                title = "Selesai",
                icon = KyoraIcons.CheckCircle,
                delayMs = 420,
                onSeeAll = { onSeeAll("completed") },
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

    if (showNotif) {
        com.kyora.app.ui.components.NotificationSheet(
            state = repo.inbox,
            onDismiss = { showNotif = false },
            onOpenReply = { item ->
                showNotif = false
                // Notifikasi yang diketuk langsung ditandai terbaca — angkanya di lonceng ikut
                // turun tanpa perlu menekan "tandai semua".
                scope.launch { repo.markInboxRead(item.id) }
                // Buka episodenya sambil membawa id komentar: di sana komentar itu otomatis
                // dibuka, disorot, dan tampilan bergulir ke sana.
                if (item.refSlug.isNotBlank()) onOpenEpisode(item.refSlug, item.refId)
            },
            // Percakapan tidak lagi ditampilkan di panel notifikasi; satu baris ini yang
            // mengantarkan ke Chat Manager.
            onOpenChatManager = {
                showNotif = false
                onOpenChatManager()
            },
            onReadAll = { scope.launch { repo.markInboxRead() } },
            onDelete = { item -> scope.launch { repo.deleteInbox(item.id) } },
        )
    }
}

/**
 * Memunculkan isi dengan animasi halus saat pertama kali tampil.
 *
 * Dipakai di beranda supaya setiap bagian (header, pencarian, hero, genre, tiap seksi katalog)
 * tidak "melompat" muncul sekaligus: masing-masing masuk dengan fade + geser naik yang singkat,
 * dan diberi jeda bertingkat agar urutannya terasa mengalir, bukan berisik.
 *
 * Karena dipasang per-item di dalam daftar yang menggulir, bagian yang baru muncul saat digulir
 * pun ikut beranimasi — jadi beranda terasa hidup terus tanpa biaya besar: animasinya hanya
 * memakai alpha dan translasi (tanpa blur/bayangan).
 */
@Composable
private fun Reveal(
    delayMs: Int = 0,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    var tampil by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { tampil = true }
    AnimatedVisibility(
        visible = tampil,
        enter = fadeIn(
            tween(durationMillis = 420, delayMillis = delayMs, easing = EaseOutCubic)
        ) + slideInVertically(
            animationSpec = tween(durationMillis = 460, delayMillis = delayMs, easing = EaseOutCubic),
            initialOffsetY = { it / 5 },
        ),
        exit = fadeOut(tween(120)),
        modifier = modifier,
    ) { content() }
}

private fun androidx.compose.foundation.lazy.LazyListScope.sectionBlock(
    state: SectionState,
    title: String,
    icon: ImageVector,
    delayMs: Int = 0,
    onSeeAll: () -> Unit,
    onRetry: () -> Unit,
    onOpenAnime: (Anime) -> Unit,
) {
    item {
        Reveal(delayMs = delayMs) {
            Column {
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
            .kacaCair(RoundedCornerShape(50))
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
            Box(Modifier.clickable { onNotif() }) {
                if (pengguna?.avatarUrl != null) {
                    UserAvatar(pengguna.avatarUrl, pengguna.displayName, size = 38.dp, frameStyle = pengguna.avatarFrame.ifBlank { null })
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
                .clip(bentukKartu)
                .background(KyoraCard)
                .border(1.dp, KyoraHairline, bentukKartu)
                .clickable { onOpenChat() }
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Tanpa clip di sekeliling avatar: bingkainya harus tampil utuh.
            Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                UserAvatar(chat.author.avatarUrl, chat.author.name, size = 36.dp, frameStyle = chat.author.avatarFrame.ifBlank { null })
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
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    // Pengirim dan isi pesan digabung dalam satu baris keterangan: ringkas dan
                    // tetap terbaca. Pesan gambar tampil sebagai "mengirim foto".
                    buildString {
                        append(author.displayName)
                        append(" · ")
                        append(
                            when {
                                chat.deleted -> "Pesan dihapus"
                                chat.images.isNotEmpty() -> "Mengirim foto"
                                else -> chat.body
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
 * Palet gradien kartu genre — berputar mengikuti urutan genre supaya barisnya berwarna tapi
 * tetap teratur. Semua pasangannya sengaja gelap-ke-sedang agar teks putih selalu terbaca.
 */
private val GENRE_GRADIENTS = listOf(
    listOf(Color(0xFF3B82F6), Color(0xFF1D4ED8)),
    listOf(Color(0xFF8B5CF6), Color(0xFF6D28D9)),
    listOf(Color(0xFFEC4899), Color(0xFFBE185D)),
    listOf(Color(0xFF14B8A6), Color(0xFF0F766E)),
    listOf(Color(0xFFF59E0B), Color(0xFFB45309)),
    listOf(Color(0xFF6366F1), Color(0xFF4338CA)),
)

/**
 * Baris kartu genre beranda: petak gradien kecil yang bisa digeser, didahului petak netral
 * "Semua Genre". Dulu berupa chip kaca polos yang menyaru dengan sisa konten; sekarang tiap
 * genre tampak sebagai kartu sendiri — lebih hidup dan lebih mudah dituju.
 */
@Composable
private fun GenreTileRow(
    genres: List<Genre>,
    onAll: () -> Unit,
    onGenre: (Genre) -> Unit,
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(horizontal = 2.dp),
    ) {
        item {
            GenreTile(label = "Semua Genre", onClick = onAll, ikon = KyoraIcons.Apps)
        }
        itemsIndexed(genres, key = { _, g -> g.slug }) { index, g ->
            GenreTile(
                label = g.name,
                onClick = { onGenre(g) },
                gradien = GENRE_GRADIENTS[index % GENRE_GRADIENTS.size],
            )
        }
    }
}

/** Satu petak genre: pil gradien dengan teks putih di tengah; petak pertama memakai gaya netral. */
@Composable
private fun GenreTile(
    label: String,
    onClick: () -> Unit,
    gradien: List<Color>? = null,
    ikon: ImageVector? = null,
) {
    val bentuk = RoundedCornerShape(16.dp)
    Box(
        Modifier
            .defaultMinSize(minWidth = if (gradien == null) 104.dp else 94.dp)
            .clip(bentuk)
            .then(
                if (gradien != null) {
                    Modifier.background(Brush.linearGradient(gradien))
                } else {
                    Modifier.background(KyoraCard)
                }
            )
            .border(
                1.dp,
                Color.White.copy(alpha = if (gradien != null) 0.16f else 0.10f),
                bentuk,
            )
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 13.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ikon?.let {
                Icon(
                    it,
                    contentDescription = null,
                    tint = if (gradien != null) Color.White else KyoraPrimary,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                label,
                color = if (gradien != null) Color.White else KyoraForeground,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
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
                .background(if (ada) KyoraPrimary else KyoraCard)
                .clickable { onClick() },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon,
                contentDescription = label,
                tint = if (ada) Color.White else KyoraForeground,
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
