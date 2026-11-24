package com.kyora.app.ui.screens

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
import com.kyora.app.ui.components.AllGenresChip
import com.kyora.app.ui.components.AnimeGridStatic
import com.kyora.app.ui.components.DevBadge
import com.kyora.app.ui.components.ErrorState
import com.kyora.app.ui.components.GenreChip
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
    val recommended = SectionState()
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
    val recommended = HomeFeed.recommended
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
            val rc = async { loadSection(recommended, "recommended", pertama) }
            val g = async { runCatching { repo.api.genres() }.getOrDefault(HomeFeed.genres) }
            p.await(); r.await(); rc.await()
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
                launch { loadSection(recommended, "recommended", false) }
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
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item { AllGenresChip { showGenres = true } }
                            items(genres.take(18), key = { it.slug }) { g ->
                                GenreChip(label = g.name, onClick = { onOpenGenre(g) })
                            }
                        }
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
                state = recommended,
                title = "Rekomendasi",
                icon = KyoraIcons.Star,
                delayMs = 420,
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
            .kacaCair(RoundedCornerShape(18.dp), elevasi = 14.dp)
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
                    UserAvatar(pengguna.avatarUrl, pengguna.name, size = 38.dp, frameStyle = pengguna.avatarFrame.ifBlank { null })
                } else {
                    com.kyora.app.ui.components.KyoraFaceAvatar(size = 38.dp)
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    // Nama akun yang login — tamu tetap melihat "Kyora".
                    pengguna?.name?.takeIf { it.isNotBlank() } ?: "Kyora",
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
                tint = if (chatUnread > 0) KyoraPrimary else KyoraForeground,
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
        val sebagaiDeveloper = author.isDeveloper || author.isOwner ||
            author.tag.trim().equals("developer", ignoreCase = true)
        val sebagaiAdmin = author.role == UserRole.ADMIN
        val warnaBorder = when {
            sebagaiDeveloper -> KyoraPrimary.copy(alpha = 0.55f)
            sebagaiAdmin -> KyoraAdminBadge.copy(alpha = 0.45f)
            else -> KyoraHairline
        }
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(com.kyora.app.ui.theme.KacaBrush)
                .background(com.kyora.app.ui.theme.KacaCairKilau)
                .border(1.dp, warnaBorder, RoundedCornerShape(14.dp))
                .clickable { onOpenChat() }
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Ukuran & bingkai sama seperti baris pesan di chat (30.dp), supaya tampilan
            // identitas pengirim tidak berbeda antara beranda dan layar chat.
            Box(Modifier.size(30.dp)) {
                UserAvatar(chat.author.avatarUrl, chat.author.name, size = 30.dp, frameStyle = chat.author.avatarFrame.ifBlank { null })
            }
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        chat.author.name,
                        color = KyoraForeground,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (sebagaiDeveloper) {
                        Spacer(Modifier.width(4.dp))
                        DevBadge(size = 13.dp, gayaBingkai = com.kyora.app.ui.components.gayaTagDev(author.devTagStyle).bingkai)
                        Spacer(Modifier.width(5.dp))
                        // Pita DEVELOPER bergaya sama seperti di chat — bukan teks "DEV" polos.
                        com.kyora.app.ui.components.DevRoleChip(
                            fontSize = 7.5f,
                            gaya = author.devTagStyle,
                            denganLencana = false,
                        )
                    } else if (sebagaiAdmin) {
                        Spacer(Modifier.width(4.dp))
                        AdminBadge(size = 13.dp)
                        // Admin dengan pita khusus tampil seperti di chat; tanpa pita, tetap
                        // memakai label teks kecil.
                        if (author.adminTagStyle.isNotBlank()) {
                            Spacer(Modifier.width(5.dp))
                            com.kyora.app.ui.components.TagDevBanner(
                                style = com.kyora.app.ui.components.gayaTagDev(author.adminTagStyle),
                                teks = author.tag.ifBlank { "ADMIN" }.uppercase(),
                                fontSize = 7.5f,
                            )
                        } else {
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "ADMIN",
                                color = KyoraAdminBadge,
                                fontSize = 7.5.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.5.sp,
                            )
                        }
                    }
                }
                Text(
                    // Pesan gambar tampil sebagai teks "mengirim foto"; pesan terhapus disembunyikan.
                    when {
                        chat.deleted -> "Pesan dihapus"
                        chat.images.isNotEmpty() -> "🖼 Mengirim foto"
                        else -> chat.body
                    },
                    color = KyoraMutedForeground,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                KyoraIcons.ChevronRight,
                contentDescription = null,
                tint = KyoraMutedForeground,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

/**
 * Lonceng notifikasi di beranda.
 *
 * Pita kecil di atasnya menampilkan jumlah yang belum dibaca, dan berdenyut sangat halus supaya
 * terlihat ada yang baru tanpa menarik perhatian berlebihan. Tidak ada angka bila tidak ada
 * notifikasi — jadi kehadirannya selalu berarti sesuatu.
 */
@Composable
private fun HeaderNotif(unread: Int, onClick: () -> Unit) {
    Box(
        Modifier
            .size(38.dp)
            // Ubin aksi header memakai kaca cair ringan — sama dengan ubin di Profil.
            .kacaCairTipis(RoundedCornerShape(13.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            KyoraIcons.Notif,
            contentDescription = "Notifikasi",
            tint = if (unread > 0) KyoraPrimary else KyoraForeground,
            modifier = Modifier.size(19.dp),
        )
        // Titik kecil di sudut — tidak lagi berdenyut dan tidak lebih besar dari ikonnya.
        NotifDot(
            count = unread,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 3.dp, end = 3.dp),
        )
    }
}

@Composable
private fun HeaderIcon(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    badge: Int = 0,
    tint: Color = KyoraForeground,
) {
    Box(
        Modifier
            .size(38.dp)
            .kacaCairTipis(RoundedCornerShape(13.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(19.dp))
        // Penanda jumlah: bulat kecil, tanpa angka kalau tidak ada yang baru — jadi
        // kehadirannya selalu berarti sesuatu.
        NotifDot(
            count = badge,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 3.dp, end = 3.dp),
        )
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
        ) { page ->
            val anime = slides.getOrNull(page) ?: slides.first()
            HeroCard(anime = anime, rank = page + 1) { onOpenAnime(anime) }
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

/** Satu kartu di dalam hero: poster, badge peringkat, judul, dan tombol tonton. */
@Composable
private fun HeroCard(anime: Anime, rank: Int, onClick: () -> Unit) {
    // "Ken Burns" pelan: poster membesar-mengecil sangat halus (± 9 detik sekali ayun) supaya
    // hero terasa hidup dan tidak seperti gambar diam. Hanya skala lewat graphicsLayer, jadi
    // tidak ada perhitungan ulang tata letak dan biayanya ringan.
    val zoom by rememberInfiniteTransition(label = "heroZoom").animateFloat(
        initialValue = 1f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(9000, easing = EaseInOut),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "heroZoomValue",
    )

    Box(
        Modifier
            .fillMaxWidth()
            .height(226.dp)
            // Hero tetap gelap (poster menutupi isinya), tetapi diberi bayangan + garis kaca
            // supaya tepinya menyatu dengan kartu kaca lain di halaman ini.
            .shadow(
                elevation = 20.dp,
                shape = RoundedCornerShape(20.dp),
                ambientColor = Color.Black.copy(alpha = 0.5f),
                spotColor = KyoraPrimary.copy(alpha = 0.20f),
            )
            .clip(RoundedCornerShape(20.dp))
            .background(KyoraCard)
            .border(1.dp, com.kyora.app.ui.theme.KacaCairGaris, RoundedCornerShape(20.dp))
            .clickable { onClick() }
    ) {
        val poster = anime.poster
        if (!poster.isNullOrBlank()) {
            AsyncImage(
                model = poster,
                contentDescription = anime.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = zoom
                        scaleY = zoom
                    },
            )
        }
        // Scrim netral: hanya menghitamkan sisi kiri dan kaki poster supaya teks selalu
        // terbaca. Tidak ada lagi lapisan gradasi ungu — banner dibuat lebih bersih.
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.86f),
                            Color.Black.copy(alpha = 0.45f),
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
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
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
                        .background(com.kyora.app.ui.theme.KyoraPrimaryBrush)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        "TERBARU #$rank",
                        color = Color.White,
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
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
            Spacer(Modifier.height(7.dp))
            Text(
                anime.title,
                fontSize = 19.sp,
                // Tidak tebal **bukan** berarti dikecilkan: ukurannya tetap, yang dikurangi
                // bobotnya — dan warnanya diredupkan sedikit supaya terasa seperti keterangan
                // di kaki poster, bukan judul yang berteriak.
                fontWeight = FontWeight.SemiBold,
                color = Color.White.copy(alpha = 0.90f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 23.sp,
            )
            Spacer(Modifier.height(6.dp))
            // Tag ringkas: jenis, kualitas, status, dan jumlah episode. Semua memakai latar
            // putih transparan yang sama — bukan gradasi — supaya mudah dibaca di poster apa pun.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                anime.type?.takeIf { it.isNotBlank() }?.let { HeroTag(it) }
                anime.quality?.takeIf { it.isNotBlank() }?.let { HeroTag(it) }
                anime.status?.takeIf { it.isNotBlank() }?.let { HeroTag(it) }
                anime.episode?.takeIf { it.isNotBlank() }?.let { HeroTag("Ep $it") }
            }
            Spacer(Modifier.height(11.dp))
            Row(
                Modifier
                    // Tombol aksi utama: isian aksen penuh, tanpa gradasi.
                    .clip(RoundedCornerShape(50))
                    .background(com.kyora.app.ui.theme.KyoraPrimaryBrush)
                    .padding(horizontal = 15.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    KyoraIcons.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    "Tonton Sekarang",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

/** Tag kecil di atas tombol hero — latar putih transparan, bukan gradasi. */
@Composable
private fun HeroTag(text: String) {
    Text(
        text,
        color = Color.White.copy(alpha = 0.88f),
        fontSize = 9.5.sp,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.14f))
            .padding(horizontal = 8.dp, vertical = 3.dp),
    )
}
