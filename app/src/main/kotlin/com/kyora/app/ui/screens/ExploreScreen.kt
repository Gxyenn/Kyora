package com.kyora.app.ui.screens

import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.delay
import com.kyora.app.KyoraApplication
import com.kyora.app.data.DonationLeaderEntry
import com.kyora.app.data.LevelLeaderEntry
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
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
import com.kyora.app.ui.theme.KyoraGold
import com.kyora.app.ui.theme.KyoraMutedForeground

/** Status sebuah fitur di Explore. */
private enum class StatusFitur(val label: String) {
    TERSEDIA("Tersedia"),
    PENGEMBANGAN("Dalam pengembangan"),
}

private class FiturExplore(
    val judul: String,
    val keterangan: String,
    val ikon: ImageVector,
    val warna: Color,
    val status: StatusFitur,
    /** Benar bila kartu sudah punya layar tujuan. */
    val siap: Boolean = false,
)

/**
 * Fitur komunitas di Explore. Kartu yang belum punya layar tujuan hanya memunculkan
 * pemberitahuan; yang sudah siap diarahkan lewat [ExploreScreen].
 */
private val FITUR = listOf(
    FiturExplore(
        judul = "Afinitas",
        keterangan = "Temukan pengguna dengan selera anime yang paling cocok denganmu",
        ikon = KyoraIcons.Favorite,
        warna = Color(0xFFFF6B9D),
        status = StatusFitur.PENGEMBANGAN,
    ),
)

/**
 * Tab **Explore**: pintu masuk ke fitur komunitas (Leaderboard, Afinitas). Menggantikan layar
 * Jelajah anime yang lama; katalog anime tetap bisa dibuka lewat Beranda, Cari, Genre, Tipe, dan A–Z.
 */
@Composable
fun ExploreScreen(onOpenLeaderboard: (Int) -> Unit = {}) {
    val context = LocalContext.current
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .kyoraAmbientGlow(),
        contentPadding = PaddingValues(bottom = 120.dp + RuangBawah.mini),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            KyoraPageTitle(
                title = "Explore",
                modifier = Modifier.padding(horizontal = 16.dp),
                ringkas = true,
            )
        }
        item { BannerLeaderboard(onOpenLeaderboard) }
        item {
            Text(
                "Fitur komunitas Kyora",
                color = KyoraMutedForeground,
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
        items(FITUR) { fitur ->
            KartuFitur(fitur) {
                Toast.makeText(context, "${fitur.judul} sedang dalam pengembangan", Toast.LENGTH_SHORT).show()
            }
        }
    }
}

@Composable
private fun KartuFitur(fitur: FiturExplore, onClick: () -> Unit) {
    val bentuk = RoundedCornerShape(22.dp)
    Row(
        Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .kyoraClickable(onClick = onClick)
            .clip(bentuk)
            .background(KyoraCard)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Brush.linearGradient(listOf(fitur.warna.copy(alpha = 0.35f), fitur.warna.copy(alpha = 0.12f)))),
            contentAlignment = Alignment.Center,
        ) {
            Icon(fitur.ikon, contentDescription = null, tint = fitur.warna, modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(fitur.judul, color = KyoraForeground, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(2.dp))
            Text(fitur.keterangan, color = KyoraMutedForeground, fontSize = 12.sp, lineHeight = 17.sp)
            Spacer(Modifier.height(8.dp))
            Text(
                fitur.status.label,
                color = KyoraGold,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(KyoraGold.copy(alpha = 0.14f))
                    .padding(horizontal = 9.dp, vertical = 3.dp),
            )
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
)

private val EMAS = Color(0xFFFFC53D)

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

/**
 * Banner Leaderboard di Explore: **podium tiga teratas** (1-2-3) dengan efek hidup.
 *
 * Halaman yang tampil mengikuti data: **Donatur hanya muncul bila sudah ada donatur**, dan
 * ditaruh paling depan; **Level** menyusul (atau jadi satu-satunya halaman bila belum ada
 * donasi). Banner baru digambar setelah kedua daftar selesai dimuat, jadi tidak ada halaman
 * kosong yang sempat tampil lalu bergeser sendiri saat Explore dibuka. Dengan dua halaman,
 * banner berpindah sendiri tiap beberapa detik (bisa juga digeser manual); dengan satu halaman
 * ia diam. Mengetuk banner membuka Leaderboard di tab yang sedang terlihat.
 */
@Composable
private fun BannerLeaderboard(onBuka: (Int) -> Unit) {
    val repo = KyoraApplication.repo
    var donasi by remember { mutableStateOf<List<DonationLeaderEntry>?>(null) }
    var level by remember { mutableStateOf<List<LevelLeaderEntry>?>(null) }
    // Cache dulu (tampil seketika, tanpa kerangka "Memuat…"); server hanya dipanggil bila basi.
    LaunchedEffect(Unit) {
        repo.cacheLeaderboardDonasi("all")?.let { donasi = it.data }
        repo.leaderboardDonasi("all")
            .onSuccess { donasi = it }
            .onFailure { if (donasi == null) donasi = emptyList() }
    }
    LaunchedEffect(Unit) {
        repo.cacheLeaderboardLevel(10)?.let { level = it.data.take(10) }
        repo.leaderboardLevel(10)
            .onSuccess { level = it }
            .onFailure { if (level == null) level = emptyList() }
    }

    val dDonasi = donasi
    val dLevel = level
    if (dDonasi == null || dLevel == null) {
        BannerKerangka(tab = 1, onKlik = {}) { PodiumHalaman(null, kosong = "") }
        return
    }
    // 0 = Donatur, 1 = Level. Donatur hanya bila ada isinya; bila keduanya kosong, tampilkan
    // keterangan kosong milik Level.
    val halaman = buildList {
        if (dDonasi.isNotEmpty()) add(0)
        if (dLevel.isNotEmpty()) add(1)
    }.ifEmpty { listOf(1) }
    BannerIsi(halaman, dDonasi, dLevel, onBuka)
}

/** Bingkai banner (judul, label tab, "Lihat semua") dengan isi yang diberikan pemanggil. */
@Composable
private fun BannerKerangka(
    tab: Int,
    onKlik: (() -> Unit)?,
    padH: androidx.compose.ui.unit.Dp = 16.dp,
    isi: @Composable ColumnScope.() -> Unit,
) {
    val aksen by animateColorAsState(
        if (tab == 0) EMAS else KyoraPrimary,
        animationSpec = tween(DURASI_CEPAT_MS),
        label = "aksenBanner",
    )
    val bentuk = RoundedCornerShape(28.dp)
    Column(
        Modifier
            .padding(horizontal = padH)
            .fillMaxWidth()
            .bingkaiMewah(aksen = aksen, bentuk = bentuk, tebal = 1.5.dp, cahaya = 14.dp)
            .clip(bentuk)
            .background(
                Brush.verticalGradient(
                    listOf(aksen.copy(alpha = 0.24f), aksen.copy(alpha = 0.06f), KyoraCard),
                )
            )
            .then(if (onKlik != null) Modifier.kyoraClickable(onClick = onKlik) else Modifier)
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
            Spacer(Modifier.width(8.dp))
            Crossfade(targetState = tab, animationSpec = tween(DURASI_CEPAT_MS), label = "labelBanner") { h ->
                Text(
                    if (h == 0) "DONATUR" else "LEVEL",
                    color = aksen,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(aksen.copy(alpha = 0.16f))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
            if (onKlik != null) {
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
            } else {
                Spacer(Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(8.dp))
        isi()
    }
}

@Composable
private fun BannerIsi(
    halaman: List<Int>,
    donasi: List<DonationLeaderEntry>,
    level: List<LevelLeaderEntry>,
    onBuka: (Int) -> Unit,
) {
    val banyak = halaman.size
    val pager = rememberPagerState(pageCount = { banyak })
    val tabAktif = halaman[pager.currentPage.coerceIn(0, banyak - 1)]

    // Berpindah otomatis hanya bila ada lebih dari satu halaman; kunci `currentPage` membuat
    // hitungan mulai ulang setelah geseran manual.
    if (banyak > 1) {
        LaunchedEffect(pager.currentPage) {
            delay(JEDA_OTOMATIS_MS)
            if (!pager.isScrollInProgress) {
                pager.animateScrollToPage(
                    (pager.currentPage + 1) % banyak,
                    animationSpec = tween(durationMillis = DURASI_PINDAH_MS, easing = EaseOutCubic),
                )
            }
        }
    }

    BannerKerangka(tab = tabAktif, onKlik = { onBuka(tabAktif) }) {
        HorizontalPager(
            state = pager,
            beyondViewportPageCount = 1,
            userScrollEnabled = banyak > 1,
            modifier = Modifier.fillMaxWidth(),
        ) { indeks ->
            // 0 = halaman ini di tengah, 1 = sudah sepenuhnya di luar. Dipakai memudarkan dan
            // mengecilkan halaman yang sedang bergeser supaya peralihannya mulus.
            val jarak = abs((pager.currentPage - indeks) + pager.currentPageOffsetFraction).coerceIn(0f, 1f)
            val baris: List<BarisPapan>? = if (halaman[indeks] == 0) {
                donasi.map {
                    BarisPapan(
                        it.rank, it.donorName, it.avatarUrl,
                        "Rp${com.kyora.app.ui.screens.formatRupiah(it.total)}", "${it.count}x donasi",
                        warnaPeringkat(it.rank),
                    )
                }
            } else {
                level.map {
                    BarisPapan(
                        it.rank, it.username, it.avatarUrl,
                        "Lv.${it.level}", "${com.kyora.app.ui.screens.formatRupiah(it.xp)} XP",
                        warnaTier(it.tierIndex),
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
                PodiumHalaman(baris, kosong = "Belum ada peringkat level")
            }
        }

        if (banyak > 1) {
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
                                if (aktif) (if (tabAktif == 0) EMAS else KyoraPrimary)
                                else KyoraMutedForeground.copy(alpha = 0.35f)
                            ),
                    )
                }
            }
        } else {
            Spacer(Modifier.height(6.dp))
        }
    }
}

/** Isi satu halaman banner: podium tiga teratas, atau keterangan saat memuat / kosong. */
@Composable
private fun PodiumHalaman(baris: List<BarisPapan>?, kosong: String) {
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

    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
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

    Column(
        modifier.graphicsLayer { alpha = kemajuan },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom,
    ) {
        if (juara) {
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
                        translationY = -3f * denyut
                    },
            )
        }
        Box(Modifier.size(ukuranAvatar + 10.dp), contentAlignment = Alignment.Center) {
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
                UserAvatar(avatarUrl = b.avatar.ifBlank { null }, name = b.nama, size = ukuranAvatar)
            } else {
                Box(
                    Modifier
                        .size(ukuranAvatar)
                        .clip(RoundedCornerShape(50))
                        .background(KyoraMutedForeground.copy(alpha = 0.14f)),
                )
            }
        }
        Text(
            b?.nama ?: "—",
            color = KyoraForeground,
            fontSize = if (juara) 13.sp else 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp).fillMaxWidth(),
        )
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


/** Ubah daftar donatur / level jadi baris podium. */
internal fun barisPodiumDonasi(daftar: List<DonationLeaderEntry>): List<BarisPapan> = daftar.map {
    BarisPapan(
        it.rank, it.donorName, it.avatarUrl,
        "Rp${com.kyora.app.ui.screens.formatRupiah(it.total)}", "${it.count}x donasi",
        warnaPeringkat(it.rank),
    )
}

internal fun barisPodiumLevel(daftar: List<LevelLeaderEntry>): List<BarisPapan> = daftar.map {
    BarisPapan(
        it.rank, it.username, it.avatarUrl,
        "Lv.${it.level}", "${com.kyora.app.ui.screens.formatRupiah(it.xp)} XP",
        warnaTier(it.tierIndex),
    )
}

/**
 * Banner podium 1-2-3 yang sama dengan banner Explore, dipakai di dalam halaman Leaderboard
 * (tanpa "Lihat semua" dan tidak bisa diketuk). [tab] 0 = Donatur (emas), 1 = Level (ungu).
 */
@Composable
internal fun BannerPodiumLeaderboard(
    tab: Int,
    baris: List<BarisPapan>,
    padH: androidx.compose.ui.unit.Dp = 0.dp,
) {
    BannerKerangka(tab = tab, onKlik = null, padH = padH) {
        PodiumHalaman(baris, kosong = "Belum ada peringkat")
        Spacer(Modifier.height(6.dp))
    }
}
