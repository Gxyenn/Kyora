package com.kyora.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Canvas
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.kyora.app.KyoraApplication
import com.kyora.app.data.GiveawayLeaderEntry
import com.kyora.app.data.LevelLeaderEntry
import com.kyora.app.ui.components.PapanPeringkat
import com.kyora.app.ui.components.UserAvatar
import com.kyora.app.ui.theme.KyoraPrimary
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import com.kyora.app.ui.components.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.ui.components.KyoraPageTitle
import com.kyora.app.ui.components.RuangBawah
import com.kyora.app.ui.components.kyoraAmbientGlow
import com.kyora.app.ui.components.kyoraClickable
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground

/**
 * Tab **Explore**: pintu masuk ke fitur komunitas (banner Leaderboard dan banner Afinitas). Menggantikan layar
 * Jelajah anime yang lama; katalog anime tetap bisa dibuka lewat Beranda, Cari, Genre, Tipe, dan A–Z.
 */
@Composable
fun ExploreScreen(
    onOpenLeaderboard: (Int) -> Unit = {},
    onOpenProfile: (String) -> Unit = {},
    /** Membuka Gacha / Toko Kyrstal (kartu menu Gacha). */
    onOpenShop: () -> Unit = {},
    affinityRequested: Boolean = false,
    affinityRefreshKey: Int = 0,
    friendRefreshKey: Int = 0,
) {
    // Teman (tambah, terima, tolak) sekarang dikelola di Chat Manager; Explore tinggal Leaderboard dan Afinitas.
    var showAffinity by remember { mutableStateOf(false) }
    LaunchedEffect(affinityRequested) {
        if (affinityRequested) {
            showAffinity = true
        }
    }
    BackHandler(enabled = showAffinity) { showAffinity = false }
    if (showAffinity) {
        AfinitasScreen(
            onBack = { showAffinity = false },
            onOpenProfile = onOpenProfile,
            refreshKey = affinityRefreshKey,
        )
        return
    }
    var showClan by remember { mutableStateOf(false) }
    BackHandler(enabled = showClan) { showClan = false }
    if (showClan) {
        ClanHubScreen(
            onBack = { showClan = false },
            onOpenProfile = onOpenProfile,
        )
        return
    }
    // Menu fitur dalam kisi dua kolom. Gacha (dulu tombol Toko di pojok kanan atas) kini ada di sini.
    val menu = listOf(
        MenuExplore("Afinitas", "Peta hubungan", PINK_MENU, { Icon(KyoraIcons.Favorite, null, tint = PINK_MENU, modifier = Modifier.size(34.dp)) }) {
            showAffinity = true
        },
        MenuExplore("Clan", "Gabung squad", BIRU_MENU, { Icon(com.kyora.app.ui.icons.ClanIcons.ClanCrestActive, null, tint = BIRU_MENU, modifier = Modifier.size(34.dp)) }) {
            showClan = true
        },
        MenuExplore("Gacha", "Summon border", UNGU_MENU, { com.kyora.app.ui.components.IkonKyrstal(34.dp) }, onKlik = onOpenShop),
    )
    val dimens = com.kyora.app.ui.theme.LocalKyoraDimens.current
    val padLayar = dimens.paddingLayar
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .kyoraAmbientGlow(),
        contentPadding = PaddingValues(bottom = com.kyora.app.ui.theme.ruangBawahNavbar()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            KyoraPageTitle(
                title = "Explore",
                modifier = Modifier.padding(horizontal = padLayar),
                ringkas = true,
            )
        }
        // Banner Leaderboard tetap di paling atas seperti biasa.
        item { BannerLeaderboard(onOpenLeaderboard) }
        item {
            Text(
                "Menu",
                color = KyoraMutedForeground,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = padLayar + 4.dp, end = padLayar + 4.dp, top = 4.dp),
            )
        }
        items(menu.chunked(2)) { baris ->
            Row(
                Modifier.padding(horizontal = padLayar).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                baris.forEach { m -> KartuMenuExplore(m, Modifier.weight(1f)) }
                if (baris.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

private val PINK_MENU = Color(0xFFFF6B9D)
private val BIRU_MENU = Color(0xFF38BDF8)
private val UNGU_MENU = Color(0xFF7052E8)

/** Satu kartu menu di kisi Explore. */
private class MenuExplore(
    val judul: String,
    val subjudul: String,
    val aksen: Color,
    val ikon: @Composable () -> Unit,
    val badge: String? = null,
    val onKlik: () -> Unit,
)

/** Kartu menu bergaya Kyora: tanpa border dan tanpa animasi, gradien aksen halus, ikon di tengah, judul + subjudul. */
@Composable
private fun KartuMenuExplore(m: MenuExplore, modifier: Modifier = Modifier) {
    val bentuk = RoundedCornerShape(24.dp)
    Box(
        modifier
            .height(140.dp)
            .clip(bentuk)
            .background(Brush.verticalGradient(listOf(m.aksen.copy(alpha = 0.22f), m.aksen.copy(alpha = 0.05f), KyoraCard)))
            .kyoraClickable(onClick = m.onKlik),
    ) {
        m.badge?.let {
            Text(
                it,
                color = m.aksen,
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(50))
                    .background(m.aksen.copy(alpha = 0.16f))
                    .padding(horizontal = 7.dp, vertical = 2.dp),
            )
        }
        Column(
            Modifier.fillMaxSize().padding(horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                Modifier.size(52.dp).clip(CircleShape).background(m.aksen.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) { m.ikon() }
            Spacer(Modifier.height(10.dp))
            Text(m.judul, color = KyoraForeground, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
            Text(m.subjudul, color = KyoraMutedForeground, fontSize = 11.5.sp, maxLines = 1)
        }
    }
}

/** Satu baris peringkat di banner, sudah diseragamkan untuk Donatur maupun Level. */
internal class BarisPapan(
    val rank: Int,
    val nama: String,
    val avatar: String,
    val nilai: String,
    val keterangan: String,
    val aksen: Color,
    /** Bingkai foto pengguna (boleh kosong). */
    val bingkai: String? = null,
    /** Warna centang di samping nama; `null` = tanpa centang. */
    val centang: Color? = null,
    /** Badge clan lengkung (khusus halaman podium Clan). */
    val lencanaClan: com.kyora.app.data.LencanaClan? = null,
    /** Aksi opsional saat kolom podium diketuk (mis. buka profil clan). */
    val onClick: (() -> Unit)? = null,
)

internal val EMAS = Color(0xFFFFC53D)

/**
 * Satu set waktu untuk seluruh banner, supaya semua gerakan terasa sepadan:
 * perpindahan halaman cepat (420 md), warna/label berganti singkat (280 md), dan halaman
 * berganti sendiri tiap 3,8 detik. Tidak ada animasi yang lebih lambat dari itu.
 */
private const val JEDA_OTOMATIS_MS = 3_800L
private const val DURASI_PINDAH_MS = 420
private const val DURASI_CEPAT_MS = 280
private const val DURASI_PUTAR_MS = 3_600

private val TINGGI_PODIUM = 188.dp

/** Posisi kilau bintang kecil di atas podium: (x, y) sebagai pecahan ukuran, dan fase kedipnya. */
private val KILAU_BINTANG = listOf(
    floatArrayOf(0.10f, 0.14f, 0.0f),
    floatArrayOf(0.29f, 0.42f, 1.7f),
    floatArrayOf(0.50f, 0.06f, 3.1f),
    floatArrayOf(0.71f, 0.34f, 4.2f),
    floatArrayOf(0.91f, 0.12f, 5.5f),
    floatArrayOf(0.19f, 0.66f, 2.4f),
    floatArrayOf(0.84f, 0.62f, 0.9f),
)

/** Kode tab/halaman banner: sama dengan kode tab di [LeaderboardScreen] (1 = Level, 2 = Giveaway, 3 = Clan). */
private const val TAB_LEVEL = 1
private const val TAB_GIVEAWAY = 2
private const val TAB_CLAN = 3

/** Warna aksen banner per tab. */
private fun aksenTab(tab: Int): Color = when (tab) {
    TAB_GIVEAWAY -> WARNA_GIVEAWAY
    TAB_CLAN -> BIRU_MENU
    else -> KyoraPrimary
}

/**
 * Banner Leaderboard di Explore: **podium tiga teratas** (1-2-3) dengan efek hidup.
 *
 * Isinya **tiga halaman**: **Giveaway**, **Level**, dan **Clan**.
 */
@Composable
private fun BannerLeaderboard(onBuka: (Int) -> Unit) {
    val repo = KyoraApplication.repo
    val clanApi = remember { com.kyora.app.data.ClanApi(repo.cloud) }
    var giveaway by remember { mutableStateOf(repo.giveawayTersimpan()) }
    var level by remember { mutableStateOf(repo.levelTersimpan(10)) }
    var clan by remember { mutableStateOf<List<com.kyora.app.data.ClanLeaderboardItem>?>(null) }
    LaunchedEffect(Unit) {
        repo.leaderboardGiveaway().onSuccess { giveaway = it }.onFailure { if (giveaway == null) giveaway = emptyList() }
    }
    LaunchedEffect(Unit) {
        repo.leaderboardLevel(10).onSuccess { level = it }.onFailure { if (level == null) level = emptyList() }
    }
    LaunchedEffect(Unit) {
        clanApi.getLeaderboard("xp", "all").onSuccess { clan = it }.onFailure { if (clan == null) clan = emptyList() }
    }

    val dGiveaway = giveaway
    val dLevel = level
    if (dGiveaway == null || dLevel == null) {
        BannerKerangka(tab = TAB_GIVEAWAY, onKlik = {}, onPilihTab = null) { PodiumHalaman(null, kosong = "") }
        return
    }
    BannerIsi(dGiveaway, dLevel, clan.orEmpty(), onBuka)
}

/**
 * Efek kilau banner tanpa border: pita cahaya diagonal menyapu dari kiri ke kanan di atas isi
 * (sekali tiap ~5 detik, lalu jeda), ditambah pendar lembut berwarna aksen di sudut kanan atas yang
 * berdenyut pelan. Satu jam saja, dibaca di fase gambar, jadi tidak memicu recomposition.
 */
@Composable
internal fun Modifier.kilauBanner(aksen: Color): Modifier {
    val fase = rememberInfiniteTransition(label = "kilauBanner").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(5_200, easing = LinearEasing), RepeatMode.Restart),
        label = "faseKilauBanner",
    )
    return this.drawWithContent {
        drawContent()
        val t = fase.value
        // Hanya satu sapuan kilau tipis (aktif di 0–60% siklus, sisanya jeda). Pendar aksen yang
        // berdenyut di sudut sudah dibuang: membuat banner tampak menyala terus-menerus.
        val s = (t / 0.6f)
        if (s in 0f..1f) {
            val lebar = size.width * 0.35f
            val x = -lebar + s * (size.width + lebar * 2f)
            val miring = size.height * 0.6f
            drawRect(
                Brush.linearGradient(
                    listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.03f),
                        Color.White.copy(alpha = 0.09f),
                        Color.White.copy(alpha = 0.03f),
                        Color.Transparent,
                    ),
                    start = Offset(x - lebar / 2f, 0f),
                    end = Offset(x + lebar / 2f + miring, size.height),
                ),
            )
        }
    }
}

/** Bingkai banner (judul, tab Giveaway/Level, "Lihat semua") dengan isi yang diberikan pemanggil. */
@Composable
private fun BannerKerangka(
    tab: Int,
    onKlik: () -> Unit,
    /** Dipanggil saat tab ditekan; `null` = tab hanya tampilan (saat data masih dimuat). */
    onPilihTab: ((Int) -> Unit)?,
    isi: @Composable ColumnScope.() -> Unit,
) {
    val aksen by animateColorAsState(
        aksenTab(tab),
        animationSpec = tween(DURASI_CEPAT_MS),
        label = "aksenBanner",
    )
    val bentuk = RoundedCornerShape(28.dp)
    Column(
        Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            // Tanpa bingkai/border: tampilan bersih, hidupnya dari kilau yang menyapu di atas isi banner.
            .clip(bentuk)
            .background(
                Brush.verticalGradient(
                    listOf(aksen.copy(alpha = 0.24f), aksen.copy(alpha = 0.06f), KyoraCard),
                )
            )
            .kilauBanner(aksen)
            .kyoraClickable(onClick = onKlik)
            .padding(top = 14.dp, bottom = 12.dp),
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(KyoraIcons.Star, contentDescription = null, tint = aksen, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                "LEADERBOARD",
                color = KyoraForeground,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp,
                maxLines = 1,
                softWrap = false,
            )
            Text(
                "Lihat semua ›",
                color = KyoraMutedForeground,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f).padding(start = 8.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        // Tab di dalam banner: Giveaway | Level | Clan. Warna chip aktif mengikuti aksen tab-nya.
        Row(
            Modifier.padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf(TAB_GIVEAWAY to "GIVEAWAY", TAB_LEVEL to "LEVEL", TAB_CLAN to "CLAN").forEach { (nomor, label) ->
                val aktif = tab == nomor
                val warna = aksenTab(nomor)
                Text(
                    label,
                    color = if (aktif) warna else KyoraMutedForeground,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (aktif) warna.copy(alpha = 0.18f) else KyoraMutedForeground.copy(alpha = 0.10f))
                        .then(if (onPilihTab != null) Modifier.kyoraClickable { onPilihTab(nomor) } else Modifier)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        isi()
    }
}

@Composable
private fun BannerIsi(
    giveaway: List<GiveawayLeaderEntry>,
    level: List<LevelLeaderEntry>,
    clan: List<com.kyora.app.data.ClanLeaderboardItem>,
    onBuka: (Int) -> Unit,
) {
    // Urutan halaman: Giveaway → Level → Clan.
    val halaman = listOf(TAB_GIVEAWAY, TAB_LEVEL, TAB_CLAN)
    val banyak = halaman.size
    // Sengaja `remember`, bukan `rememberPagerState`: posisi tidak disimpan, jadi banner selalu
    // mulai dari Giveaway dan tidak pernah dipulihkan dalam keadaan setengah geser.
    val pager = remember { PagerState(pageCount = { banyak }) }
    val disentuh by pager.interactionSource.collectIsDraggedAsState()
    val scope = rememberCoroutineScope()
    val tabAktif = halaman[pager.currentPage.coerceIn(0, banyak - 1)]

    // Berpindah otomatis (Giveaway → Level → Giveaway …). Kuncinya `settledPage`, BUKAN
    // `currentPage`: `currentPage` sudah berganti di tengah geseran, sehingga animasinya ikut
    // dibatalkan dan banner berhenti di antara dua halaman.
    LaunchedEffect(pager.settledPage, disentuh) {
        if (disentuh) return@LaunchedEffect
        delay(JEDA_OTOMATIS_MS)
        if (!pager.isScrollInProgress) {
            pager.animateScrollToPage(
                (pager.settledPage + 1) % banyak,
                animationSpec = tween(durationMillis = DURASI_PINDAH_MS, easing = EaseOutCubic),
            )
        }
    }

    BannerKerangka(
        tab = tabAktif,
        onKlik = { onBuka(tabAktif) },
        onPilihTab = { nomor ->
            val tujuan = halaman.indexOf(nomor)
            if (tujuan >= 0 && tujuan != pager.currentPage) {
                scope.launch {
                    pager.animateScrollToPage(
                        tujuan,
                        animationSpec = tween(durationMillis = DURASI_PINDAH_MS, easing = EaseOutCubic),
                    )
                }
            }
        },
    ) {
        HorizontalPager(
            state = pager,
            beyondViewportPageCount = 1,
            modifier = Modifier.fillMaxWidth(),
        ) { indeks ->
            // 0 = halaman ini di tengah, 1 = sudah sepenuhnya di luar. Dipakai memudarkan dan
            // mengecilkan halaman yang sedang bergeser supaya peralihannya mulus.
            val jarak = abs((pager.currentPage - indeks) + pager.currentPageOffsetFraction).coerceIn(0f, 1f)
            val baris: List<BarisPapan> = when (halaman[indeks]) {
                TAB_GIVEAWAY -> giveaway.map {
                    BarisPapan(
                        it.rank, it.username, it.avatarUrl,
                        "${com.kyora.app.ui.screens.formatRupiah(it.totalDays.toLong())} hari",
                        "${com.kyora.app.ui.screens.formatRupiah(it.recipients.toLong())} penerima",
                        warnaPeringkat(it.rank),
                        bingkai = com.kyora.app.ui.components.kodeBingkaiUntuk(it.userId, it.avatarFrame),
                        centang = centangGiveaway(it),
                    )
                }
                TAB_CLAN -> clan.map {
                    BarisPapan(
                        rank = it.rank,
                        nama = it.name,
                        avatar = it.logoUrl,
                        nilai = "Lv.${it.level}",
                        keterangan = "${it.memberCount} anggota",
                        aksen = warnaPeringkat(it.rank),
                        lencanaClan = com.kyora.app.data.LencanaClan(
                            tag = it.tag,
                            tier = tierDariLevel(it.level),
                            warnaHex = it.equippedColorHex,
                            emblem = it.equippedEmblemIcon,
                        ),
                    )
                }
                else -> level.map {
                    BarisPapan(
                        it.rank, it.username, it.avatarUrl,
                        "Lv.${it.level}", "${com.kyora.app.ui.screens.formatRupiah(it.xp)} XP",
                        warnaTier(it.tierIndex),
                        bingkai = com.kyora.app.ui.components.kodeBingkaiUntuk(it.userId, it.avatarFrame),
                        centang = centangEntri(it),
                    )
                }
            }
            Box(
                Modifier.graphicsLayer {
                    alpha = 1f - jarak * 0.9f
                    val skala = 1f - 0.05f * jarak
                    scaleX = skala
                    scaleY = skala
                },
            ) {
                PodiumHalaman(
                    baris,
                    kosong = when (halaman[indeks]) {
                        TAB_GIVEAWAY -> "Belum ada giveaway"
                        TAB_CLAN -> "Belum ada peringkat clan"
                        else -> "Belum ada peringkat level"
                    },
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
        ) {
            repeat(banyak) { i ->
                val aktif = pager.currentPage == i
                val lebar by animateDpAsState(if (aktif) 18.dp else 6.dp, tween(DURASI_CEPAT_MS), label = "titik$i")
                Box(
                    Modifier
                        .padding(horizontal = 3.dp)
                        .height(6.dp)
                        .width(lebar)
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (aktif) aksenTab(tabAktif)
                            else KyoraMutedForeground.copy(alpha = 0.35f)
                        ),
                )
            }
        }
    }
}

/** Isi satu halaman banner: podium tiga teratas, atau keterangan saat memuat / kosong. */
@Composable
internal fun PodiumHalaman(baris: List<BarisPapan>?, kosong: String) {
    Box(Modifier.fillMaxWidth().height(TINGGI_PODIUM)) {
        when {
            baris == null -> Text(
                "Memuat…",
                color = KyoraMutedForeground,
                fontSize = 12.sp,
                modifier = Modifier.align(Alignment.Center),
            )
            baris.isEmpty() -> Text(
                kosong,
                color = KyoraMutedForeground,
                fontSize = 12.sp,
                modifier = Modifier.align(Alignment.Center),
            )
            else -> Podium(baris.sortedBy { it.rank }.take(3))
        }
    }
}

/**
 * Podium 2 · 1 · 3. Juara satu di tengah, paling tinggi: cincin emas berputar, halo berdenyut,
 * dan bintang di atas avatar. Balok podium naik berurutan saat pertama muncul, lalu kilau
 * diagonal menyapunya tanpa henti. Hanya satu jam (`waktu`) yang menggerakkan semuanya, jadi
 * seluruh efek selaras dan ringan.
 */
@Composable
private fun Podium(top: List<BarisPapan>) {
    val waktu by rememberInfiniteTransition(label = "podium").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(DURASI_PUTAR_MS, easing = LinearEasing)),
        label = "waktuPodium",
    )
    val naik = remember { Animatable(0f) }
    LaunchedEffect(Unit) { naik.animateTo(1f, tween(DURASI_PINDAH_MS + 120, easing = EaseOutCubic)) }

    // Kemajuan masuk per kolom: tengah lebih dulu, lalu kiri, lalu kanan.
    fun kemajuan(jeda: Float): Float = ((naik.value - jeda) / (1f - jeda)).coerceIn(0f, 1f)

    // Halaman Clan tampil bersih: lencana clan sudah punya animasinya sendiri, jadi tanpa kilau
    // bintang, tanpa cincin berputar, dan tanpa halo di sekelilingnya.
    val halamanClan = top.any { it.lencanaClan != null }
    Box(Modifier.fillMaxSize()) {
        if (!halamanClan) Canvas(Modifier.fillMaxSize()) {
            KILAU_BINTANG.forEach { k ->
                val denyut = sin(waktu * 2f * PI.toFloat() + k[2]) * 0.5f + 0.5f
                val pusat = Offset(size.width * k[0], size.height * k[1])
                val r = (2.5f + 3f * denyut).dp.toPx()
                val a = 0.12f + 0.55f * denyut
                drawLine(Color.White.copy(alpha = a), Offset(pusat.x - r, pusat.y), Offset(pusat.x + r, pusat.y), strokeWidth = 1.2f)
                drawLine(Color.White.copy(alpha = a), Offset(pusat.x, pusat.y - r), Offset(pusat.x, pusat.y + r), strokeWidth = 1.2f)
                drawCircle(Color(0xFFFFE9A8).copy(alpha = a * 0.8f), 1.3.dp.toPx(), pusat)
            }
        }
        Row(
            Modifier.fillMaxSize().padding(horizontal = 14.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            KolomPodium(top.getOrNull(1), 2, kemajuan(0.15f), waktu, Modifier.weight(0.92f))
            KolomPodium(top.getOrNull(0), 1, kemajuan(0f), waktu, Modifier.weight(1.12f))
            KolomPodium(top.getOrNull(2), 3, kemajuan(0.30f), waktu, Modifier.weight(0.92f))
        }
    }
}

@Composable
private fun KolomPodium(
    b: BarisPapan?,
    posisi: Int,
    kemajuan: Float,
    waktu: Float,
    modifier: Modifier = Modifier,
) {
    val medali = warnaPeringkat(posisi)
    val juara = posisi == 1
    val ukuranAvatar = if (juara) 58.dp else 46.dp
    val tinggiBalok = when (posisi) {
        1 -> 60.dp
        2 -> 44.dp
        else -> 34.dp
    }
    val denyut = sin(waktu * 2f * PI.toFloat()) * 0.5f + 0.5f

    val aksiKlik = b?.onClick
    Column(
        modifier
            .graphicsLayer { alpha = kemajuan }
            .let { m -> if (aksiKlik != null) m.kyoraClickable { aksiKlik() } else m },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom,
    ) {
        if (juara && b?.lencanaClan == null) {
            Icon(
                KyoraIcons.Star,
                contentDescription = null,
                tint = medali,
                modifier = Modifier
                    .size(18.dp)
                    .graphicsLayer {
                        val d = 1f + 0.16f * denyut
                        scaleX = d
                        scaleY = d
                        translationY = -1.5.dp.toPx() * denyut
                    },
            )
        }
        if (b?.lencanaClan != null) {
            // Lencana clan berbentuk plat lebar: ditaruh apa adanya (tanpa cincin lingkaran) dan
            // dibiarkan selebar aslinya supaya tag-nya tidak terpotong.
            Box(Modifier.height(ukuranAvatar + 10.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
                LencanaClanBadge(
                    tag = b.lencanaClan.tag,
                    tier = b.lencanaClan.tier,
                    warnaHex = b.lencanaClan.warnaHex,
                    emblem = b.lencanaClan.emblem,
                    tinggi = if (juara) 42.dp else 34.dp,
                    modifier = Modifier.wrapContentSize(unbounded = true),
                )
            }
        } else Box(Modifier.size(ukuranAvatar + 10.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val tebal = (if (juara) 3.dp else 2.dp).toPx()
                if (juara) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(medali.copy(alpha = 0.20f + 0.25f * denyut), Color.Transparent),
                            radius = size.minDimension * 0.78f,
                        ),
                        radius = size.minDimension * 0.78f,
                    )
                }
                rotate(degrees = if (juara) waktu * 360f else 0f) {
                    drawCircle(
                        brush = Brush.sweepGradient(
                            listOf(
                                medali,
                                medali.copy(alpha = 0.18f),
                                Color.White.copy(alpha = 0.95f),
                                medali.copy(alpha = 0.18f),
                                medali,
                            ),
                        ),
                        radius = size.minDimension / 2f - tebal / 2f,
                        style = Stroke(tebal),
                    )
                }
            }
            if (b != null) {
                UserAvatar(
                    avatarUrl = b.avatar.ifBlank { null },
                    name = b.nama,
                    size = ukuranAvatar,
                    frameStyle = b.bingkai,
                )
            } else {
                Box(
                    Modifier
                        .size(ukuranAvatar)
                        .clip(RoundedCornerShape(50))
                        .background(KyoraMutedForeground.copy(alpha = 0.14f)),
                )
            }
        }
        // Top 3 hanya menampilkan centang + bingkai (tanpa pita badge).
        Box(Modifier.padding(top = 4.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
            com.kyora.app.ui.components.NamaBercentang(
                name = b?.nama ?: "—",
                centang = b?.centang,
                fontSize = if (juara) 13f else 12f,
            )
        }
        Text(
            b?.nilai ?: "",
            color = medali,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        val bentukBalok = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)
        Box(
            Modifier
                .padding(top = 6.dp)
                .fillMaxWidth()
                .height(tinggiBalok * kemajuan)
                .clip(bentukBalok)
                .background(Brush.verticalGradient(listOf(medali.copy(alpha = 0.55f), medali.copy(alpha = 0.08f))))
                .border(1.dp, Brush.verticalGradient(listOf(medali.copy(alpha = 0.85f), Color.Transparent)), bentukBalok)
                .drawWithContent {
                    drawContent()
                    // Kilau diagonal yang menyapu balok; tiap posisi punya fase berbeda.
                    val x = ((waktu + posisi * 0.23f) % 1f) * size.width * 2.2f - size.width * 0.6f
                    drawRect(
                        Brush.linearGradient(
                            listOf(Color.Transparent, Color.White.copy(alpha = 0.22f), Color.Transparent),
                            start = Offset(x - 40f, 0f),
                            end = Offset(x + 40f, size.height),
                        ),
                    )
                },
            contentAlignment = Alignment.TopCenter,
        ) {
            Text(
                "$posisi",
                color = Color.White.copy(alpha = 0.92f),
                fontSize = 22.sp,
                fontWeight = FontWeight.Black,
                modifier = Modifier.padding(top = 3.dp),
            )
        }
    }
}
