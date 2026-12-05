package com.kyora.app.ui.screens

import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.animation.animateColorAsState
import androidx.compose.ui.unit.Dp
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.material3.IconButton
import com.kyora.app.KyoraApplication
import com.kyora.app.data.GoogleSignInResult
import com.kyora.app.data.Koneksi
import com.kyora.app.data.KyoraLinks
import com.kyora.app.ui.components.KyoraFaceAvatar
import com.kyora.app.ui.components.KyoraMascotCard
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraBackground
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraRose
import com.kyora.app.ui.theme.StyleStore
import com.kyora.app.ui.theme.beranimasi
import com.kyora.app.ui.theme.latarTema
import com.kyora.app.ui.theme.temaChat
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.kyora.app.ui.theme.kacaCair

/* ---------------------------------------------------------------------------------- tata warna ---- */

/**
 * Latar yang sama dipakai splash, onboarding, dan login — supaya terasa satu alur.
 *
 * Warnanya **mengikuti aksen yang sedang dipilih** pengguna (Pengaturan → Gaya Aplikasi), bukan
 * dipaku ke satu warna biru-gelap. Sebelumnya tiga layar ini selalu tampil biru tua apa pun
 * aksennya, sehingga terasa seperti aplikasi lain begitu pengguna mengubah tema. Sekarang seluruh
 * alur pembuka memakai warna tema yang sama dengan sisa aplikasi.
 */
/**
 * **Aura pembuka** — satu lapisan cahaya yang dipakai BERSAMA oleh splash, langkah penyambut, dan
 * login.
 *
 * Dulu tiap layar menggambar latarnya sendiri dengan ukuran dan posisi berbeda, lalu berganti
 * potongan saat layar berganti — itulah yang membuat alurnya terasa "patah" dan tidak satu tema.
 * Sekarang lapisan ini dipasang sekali di akar alur pembuka (lihat MainActivity), jadi cahayanya
 * benar-benar mengalir dari splash sampai login tanpa pernah terpotong.
 *
 * Gerakannya pelan dan hanya dua: semburat atas bergeser turun-naik, dan terangnya bernapas.
 */
@Composable
fun IntroAura(modifier: Modifier = Modifier) {
    val aksen = StyleStore.aktif.value.aksen
    val terang = Color(aksen.primary)
    val dalam = Color(aksen.glowTop)
    val transisi = rememberInfiniteTransition(label = "auraPembuka")
    val gerak by transisi.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(9_000, easing = EaseInOut), RepeatMode.Reverse),
        label = "auraGerak",
    )
    val napas by transisi.animateFloat(
        0.72f, 1f,
        infiniteRepeatable(tween(5_200, easing = EaseInOut), RepeatMode.Reverse),
        label = "auraNapas",
    )
    val naik by transisi.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(14_000, easing = LinearEasing)),
        label = "auraPartikel",
    )
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        // Cahaya utama di atas: bergeser sedikit mengikuti `gerak`.
        val pusatAtas = Offset(w * 0.5f, h * (0.1f + 0.05f * gerak))
        drawCircle(
            brush = Brush.radialGradient(
                listOf(dalam.copy(alpha = 0.20f * napas), Color.Transparent),
                center = pusatAtas,
                radius = h * 0.62f,
            ),
            radius = h * 0.62f,
            center = pusatAtas,
        )
        // Cahaya kedua dari bawah: tipis, menyeimbangkan layar.
        val pusatBawah = Offset(w * 0.72f, h * (0.98f - 0.04f * gerak))
        drawCircle(
            brush = Brush.radialGradient(
                listOf(terang.copy(alpha = 0.12f * napas), Color.Transparent),
                center = pusatBawah,
                radius = h * 0.5f,
            ),
            radius = h * 0.5f,
            center = pusatBawah,
        )
        // Partikel cahaya yang melayang naik. Posisinya dihitung dari indeks, tanpa alokasi acak.
        repeat(18) { i ->
            val fase = (naik + i * 0.137f) % 1f
            val x = w * ((i * 0.618f) % 1f)
            val redup = 1f - kotlin.math.abs(fase - 0.5f) * 2f
            drawCircle(
                Color.White.copy(alpha = 0.22f * redup),
                radius = (1 + i % 3).dp.toPx() * 0.8f,
                center = Offset(x, h * (1f - fase)),
            )
        }
    }
}

/**
 * Maskot di tengah cincin cahaya yang berputar, dipakai splash, onboarding, dan login.
 * Putaran dibaca di fase gambar saja, jadi tidak memicu rekomposisi tiap bingkai.
 */
@Composable
private fun HeroOrbit(ukuran: Dp, modifier: Modifier = Modifier) {
    val aksen = KyoraPrimary
    val t = rememberInfiniteTransition(label = "orbit")
    val putar = t.animateFloat(
        0f, 360f,
        infiniteRepeatable(tween(4_800, easing = LinearEasing)),
        label = "orbitPutar",
    )
    val napas = t.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(2_600, easing = EaseInOut), RepeatMode.Reverse),
        label = "orbitNapas",
    )
    Box(modifier.size(ukuran), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f
            drawCircle(
                Brush.radialGradient(
                    listOf(aksen.copy(alpha = 0.28f + 0.14f * napas.value), Color.Transparent),
                    radius = r,
                ),
                radius = r,
            )
            listOf(0.84f to 1f, 0.97f to -0.6f).forEachIndexed { i, (skala, arah) ->
                val d = r * 2f * skala
                val sudut = Offset((size.width - d) / 2f, (size.height - d) / 2f)
                rotate(putar.value * arah) {
                    repeat(2) { k ->
                        drawArc(
                            color = aksen.copy(alpha = if (i == 0) 0.95f else 0.45f),
                            startAngle = k * 180f,
                            sweepAngle = if (i == 0) 92f else 48f,
                            useCenter = false,
                            topLeft = sudut,
                            size = Size(d, d),
                            style = Stroke((if (i == 0) 2.5f else 1.5f).dp.toPx(), cap = StrokeCap.Round),
                        )
                    }
                    drawCircle(Color.White, radius = 2.5.dp.toPx(), center = Offset(center.x + d / 2f, center.y))
                }
            }
        }
        KyoraMascotCard(
            size = ukuran * 0.56f,
            cornerPercent = 0.5f,
            modifier = Modifier.graphicsLayer {
                val skala = 0.98f + 0.04f * napas.value
                scaleX = skala
                scaleY = skala
            },
        )
    }
}

/** Muncul berurutan: naik sambil memudar masuk, tertunda sesuai [urutan]. */
@Composable
private fun Modifier.munculBerurutan(urutan: Int, kunci: Any = Unit): Modifier {
    val a = remember(kunci) { Animatable(0f) }
    LaunchedEffect(kunci) {
        delay(80L * urutan)
        a.animateTo(1f, spring(dampingRatio = 0.7f, stiffness = 260f))
    }
    return this.graphicsLayer {
        alpha = a.value.coerceIn(0f, 1f)
        translationY = (1f - a.value) * 28.dp.toPx()
    }
}

/**
 * Permukaan layar pembuka.
 *
 * Latar & cahayanya sudah disediakan [IntroAura] di akar alur, jadi di sini hanya lapisan **tema
 * latar pilihan pengguna** (bila bukan bawaan). Dengan begitu tidak ada dua latar yang saling
 * menimpa saat layar berganti.
 */
@Composable
private fun Modifier.introSurface(): Modifier {
    val gaya = StyleStore.aktif.value
    val tema = remember(gaya.idTemaLatar) { temaChat(gaya.idTemaLatar) }
    return if (gaya.idTemaLatar != "kyora") {
        this.latarTema(tema, aktif = tema.beranimasi())
    } else {
        this
    }
}


@Composable
private fun rememberMengambang(): Float {
    val t = rememberInfiniteTransition(label = "mengambang")
    val v by t.animateFloat(
        -1f, 1f,
        infiniteRepeatable(tween(2800, easing = EaseInOut), RepeatMode.Reverse),
        label = "mengambangY",
    )
    return v
}

/* ------------------------------------------------------------------------------------- splash ---- */

private const val SPLASH_HOLD_MS = 2100L

/**
 * Splash: maskot berputar masuk dengan efek pegas, dua gelombang memancar, huruf merek muncul
 * satu per satu, lalu seluruh isi membesar dan memudar saat berpindah.
 */
@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val context = LocalContext.current
    var started by remember { mutableStateOf(false) }
    // Tanpa internet pembuka ditahan di sini.
    var menunggu by remember { mutableStateOf(false) }

    val masuk = remember { Animatable(0f) }
    val gelombang = remember { Animatable(0f) }
    val keluar = remember { Animatable(0f) }
    val bar by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(SPLASH_HOLD_MS.toInt(), easing = EaseInOut),
        label = "splashBar",
    )
    val aksen = KyoraPrimary

    LaunchedEffect(Unit) {
        launch { masuk.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 140f)) }
        launch {
            delay(260)
            gelombang.animateTo(1f, tween(1_300, easing = EaseOutCubic))
        }
        var gagal = 0
        while (!Koneksi.online(context)) {
            gagal++
            if (gagal >= 2) menunggu = true
            delay(1_200)
        }
        menunggu = false
        started = true
        delay(SPLASH_HOLD_MS)
        keluar.animateTo(1f, tween(320, easing = EaseInOut))
        onFinished()
    }

    Box(Modifier.fillMaxSize().introSurface()) {
        Column(
            Modifier
                .align(Alignment.Center)
                .graphicsLayer {
                    val skala = 1f + 0.18f * keluar.value
                    scaleX = skala
                    scaleY = skala
                    alpha = 1f - keluar.value
                },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.size(240.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    listOf(0f, 0.25f).forEach { tunda ->
                        val q = ((gelombang.value - tunda) / (1f - tunda)).coerceIn(0f, 1f)
                        if (q > 0f && q < 1f) {
                            drawCircle(
                                aksen.copy(alpha = (1f - q) * 0.5f),
                                radius = size.minDimension * (0.28f + 0.55f * q),
                                style = Stroke(2.dp.toPx()),
                            )
                        }
                    }
                }
                HeroOrbit(
                    220.dp,
                    Modifier.graphicsLayer {
                        val v = masuk.value
                        alpha = v.coerceIn(0f, 1f)
                        scaleX = 0.4f + 0.6f * v
                        scaleY = 0.4f + 0.6f * v
                        rotationY = (1f - v) * 140f
                        cameraDistance = 14f * density
                    },
                )
            }

            Spacer(Modifier.height(20.dp))

            Row {
                "Kyora".forEachIndexed { i, huruf ->
                    Text(
                        huruf.toString(),
                        color = if (i == 0) KyoraPrimary else KyoraForeground,
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.munculBerurutan(i + 3),
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "Nonton anime favoritmu",
                color = KyoraMutedForeground,
                fontSize = 13.sp,
                letterSpacing = 1.2.sp,
                modifier = Modifier.munculBerurutan(9),
            )
        }

        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 52.dp)
                .graphicsLayer { alpha = 1f - keluar.value },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier
                    .width(160.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.1f)),
            ) {
                Box(
                    Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(if (menunggu) 0.35f else bar)
                        .clip(CircleShape)
                        .background(com.kyora.app.ui.theme.KyoraPrimaryBrush),
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                if (menunggu) "Menunggu koneksi…" else "Menyiapkan ${(bar * 100).toInt()}%",
                color = KyoraMutedForeground,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

/* --------------------------------------------------------------------------------- onboarding ---- */

private data class IntroStep(
    val icon: ImageVector,
    val eyebrow: String,
    val title: String,
    val body: String,
    /** Tiga hal singkat yang jadi isi langkah ini, ditampilkan sebagai lencana. */
    val poin: List<Pair<ImageVector, String>> = emptyList(),
)

private val INTRO_STEPS = listOf(
    IntroStep(
        KyoraIcons.PlayCircle,
        "PEMUTAR",
        "Tonton tanpa gangguan",
        "Episode diputar langsung di aplikasi dengan layar terisi penuh, tanpa jendela browser " +
            "dan tanpa iklan. Setiap episode juga bisa diunduh untuk ditonton luring.",
        poin = listOf(
            KyoraIcons.PlayCircle to "Layar penuh",
            KyoraIcons.Download to "Unduh luring",
            KyoraIcons.Bookmark to "Lanjut otomatis",
        ),
    ),
    IntroStep(
        KyoraIcons.Person,
        "PROFIL",
        "Profilmu, gayamu",
        "Pasang foto profil sendiri atau pilih dari ikon yang tersedia, ubah nama tampilan, dan " +
            "simpan perubahannya kapan saja dari halaman pengaturan profil.",
        poin = listOf(
            KyoraIcons.Person to "Foto & nama",
            KyoraIcons.Verified to "Bingkai & lencana",
            KyoraIcons.Forum to "Chat pribadi",
        ),
    ),
    IntroStep(
        KyoraIcons.Forum,
        "KOLEKSI & KABAR",
        "Koleksimu aman",
        "Bookmark dan riwayat tersimpan di akunmu, jadi tetap ada walau dipasang ulang atau ganti " +
            "perangkat — dan kabar episode baru datang lengkap dengan posternya.",
        poin = listOf(
            KyoraIcons.Bookmark to "Bookmark",
            KyoraIcons.History to "Riwayat tonton",
            KyoraIcons.Notif to "Kabar episode",
        ),
    ),
    IntroStep(
        KyoraIcons.Verified,
        "KEBIJAKAN",
        "Konten aman & privasi",
        "Konten dewasa (hentai) otomatis disembunyikan dari beranda, pencarian, dan notifikasi. " +
            "Data minim: hanya nama, email, dan foto Google untuk akun. Komentar dimoderasi. " +
            "Kamu kendali notifikasi & cache kapan saja di Pengaturan.",
        poin = listOf(
            KyoraIcons.Lock to "Data minim",
            KyoraIcons.Verified to "Konten disaring",
            KyoraIcons.Notif to "Kamu yang atur",
        ),
    ),
)

/**
 * Layar penyambut.
 *
 * Strukturnya dibuat **satu layar tetap** — maskot, judul, dan tombol tidak berpindah tempat.
 * Hanya isi teksnya yang berganti dengan silang-pudar lembut. Tiga halaman yang masing-masing
 * menata ulang seluruh layar terasa gelisah; versi ini terasa tenang dan konsisten.
 */
@Composable
fun OnboardingScreen(onAccepted: () -> Unit) {
    val repo = KyoraApplication.repo
    // Kebijakan privasi dibuka sebagai WebView di dalam aplikasi, bukan dilempar ke peramban.
    var tampilPrivasi by remember { mutableStateOf(false) }
    var step by remember { mutableIntStateOf(0) }
    var accepted by remember { mutableStateOf(repo.termsAccepted) }
    val isLast = step == INTRO_STEPS.lastIndex
    val mengambang = rememberMengambang()
    val current = INTRO_STEPS[step]

    Box(Modifier.fillMaxSize().introSurface()) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp),
        ) {
            Spacer(Modifier.height(26.dp))

            // ── kepala ─────────────────────────────────────────────────────────────────────
            Row(verticalAlignment = Alignment.CenterVertically) {
                KyoraFaceAvatar(size = 30.dp)
                Spacer(Modifier.width(9.dp))
                Text(
                    "Kyora",
                    color = KyoraForeground,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-0.3).sp,
                )
                Spacer(Modifier.weight(1f))
                // Angka langkah berganti dengan silang-pudar + naik tipis, bukan "melompat".
                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        (fadeIn(tween(220)) + slideInVertically(tween(220, easing = EaseOutCubic)) { it / 2 }) togetherWith
                            fadeOut(tween(140))
                    },
                    label = "hitungLangkah",
                ) { i ->
                    Text(
                        "${i + 1} / ${INTRO_STEPS.size}",
                        color = KyoraMutedForeground,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.6.sp,
                    )
                }
            }

            // Progres: SATU garis yang terisi mulus dari langkah 1 ke langkah terakhir.
            // Versi sebelumnya memakai empat segmen terpisah yang masing-masing "menyala" —
            // gerakannya terasa seperti empat potongan, bukan satu perjalanan.
            Spacer(Modifier.height(14.dp))
            val progres by animateFloatAsState(
                targetValue = (step + 1f) / INTRO_STEPS.size,
                animationSpec = tween(560, easing = EaseOutCubic),
                label = "progresIntro",
            )
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f)),
            ) {
                Box(
                    Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(progres)
                        .clip(CircleShape)
                        .background(com.kyora.app.ui.theme.KyoraPrimaryBrush),
                )
            }

            // ── isi: satu-satunya bagian yang bergulir ─────────────────────────────────────
            //
            // Penanda langkah dan tombol sengaja diletakkan **di luar** area ini supaya selalu
            // terlihat. Versi sebelumnya menaruh seluruh isi dalam satu kolom dengan
            // `Spacer(weight = 1f)` di atasnya: begitu kartu syarat muncul di langkah terakhir,
            // tinggi isinya melebihi layar sehingga tombol "Setuju & Mulai" terdorong ke luar
            // layar — dan karena kolom induknya tidak bisa digulir, tombol itu **tidak bisa
            // dijangkau sama sekali**.
            //
            // `heightIn(min = tinggi layar)` membuat isi tetap terpusat seperti semula ketika
            // pendek, lalu bergulir begitu lebih panjang dari layar.
            var geser by remember { mutableFloatStateOf(0f) }
            BoxWithConstraints(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    // Usap kiri = lanjut, usap kanan = kembali.
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragStart = { geser = 0f },
                            onDragEnd = {
                                if (geser < -80f && step < INTRO_STEPS.lastIndex) step++
                                else if (geser > 80f && step > 0) step--
                            },
                        ) { _, jarak -> geser += jarak }
                    },
            ) {
                val tinggiIsi = maxHeight
                Column(
                    Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                ) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = tinggiIsi),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        // ── hero: mengecil di langkah syarat; lencana ikon berganti tiap langkah ──
                        val ukuranHero by animateDpAsState(
                            if (isLast) 132.dp else 208.dp,
                            spring(dampingRatio = 0.75f, stiffness = 220f),
                            label = "ukuranHero",
                        )
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Box(Modifier.graphicsLayer { translationY = mengambang * 8f }) {
                                HeroOrbit(ukuranHero)
                                AnimatedContent(
                                    targetState = step,
                                    transitionSpec = {
                                        scaleIn(spring(dampingRatio = 0.5f, stiffness = 380f)) togetherWith
                                            (scaleOut(tween(160)) + fadeOut(tween(160)))
                                    },
                                    modifier = Modifier.align(Alignment.BottomEnd),
                                    label = "lencanaLangkah",
                                ) { i ->
                                    Box(
                                        Modifier
                                            .padding(10.dp)
                                            .size(46.dp)
                                            .clip(CircleShape)
                                            .background(com.kyora.app.ui.theme.KyoraPrimaryBrush),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(INTRO_STEPS[i].icon, null, tint = Color.White, modifier = Modifier.size(22.dp))
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(24.dp))

            // ── isi langkah: silang-pudar + geser tipis ────────────────────────────────────
            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    val arah = if (targetState >= initialState) 1 else -1
                    (fadeIn(tween(300, delayMillis = 90)) +
                        slideInHorizontally(spring(dampingRatio = 0.8f, stiffness = 260f)) { it / 2 * arah }) togetherWith
                        (fadeOut(tween(140)) +
                            slideOutHorizontally(tween(260, easing = EaseOutCubic)) { -it / 3 * arah })
                },
                label = "introStep",
            ) { index ->
                val s = INTRO_STEPS[index]
                Column(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(KyoraPrimary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                s.icon,
                                contentDescription = null,
                                tint = KyoraPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            s.eyebrow,
                            color = KyoraPrimary,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.8.sp,
                        )
                    }
                    Spacer(Modifier.height(11.dp))
                    Text(
                        s.title,
                        color = KyoraForeground,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.7).sp,
                        lineHeight = 31.sp,
                    )
                    Spacer(Modifier.height(11.dp))
                    Text(
                        s.body,
                        color = KyoraMutedForeground,
                        fontSize = 13.sp,
                        lineHeight = 20.sp,
                    )
                    Spacer(Modifier.height(16.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        s.poin.forEachIndexed { n, (ikon, teks) ->
                            BarisFitur(ikon, teks, Modifier.munculBerurutan(n + 1, index))
                        }
                    }
                }
            }

            // ── syarat: hanya di langkah terakhir, muncul dengan lembut ─────────────────────
            AnimatedVisibility(
                visible = isLast,
                enter = fadeIn(tween(300)) + slideInHorizontally(tween(300, easing = EaseOutCubic)) { it / 10 },
                exit = fadeOut(tween(180)),
            ) {
                Column {
                    Spacer(Modifier.height(24.dp))
                    TermsCard(
                        accepted = accepted,
                        onToggle = { accepted = !accepted },
                        onOpenPrivacy = { tampilPrivasi = true },
                    )
                }
            }
                    }
                }
            }

            Spacer(Modifier.height(22.dp))

            // ── penanda langkah ───────────────────────────────────────────────────────────
            Row(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                INTRO_STEPS.indices.forEach { i ->
                    val active = i == step
                    val w by animateFloatAsState(
                        targetValue = if (active) 26f else 7f,
                        animationSpec = spring(dampingRatio = 0.62f, stiffness = 700f),
                        label = "dotW$i",
                    )
                    Box(
                        Modifier
                            .size(width = w.dp, height = 7.dp)
                            .clip(CircleShape)
                            .background(if (active) KyoraPrimary else com.kyora.app.ui.theme.KyoraSecondary)
                            .clickable { if (i <= step) step = i }
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            PrimaryButton(
                label = if (isLast) "Setuju & Mulai" else "Lanjut",
                enabled = !isLast || accepted,
                onClick = {
                    if (isLast) {
                        repo.termsAccepted = true
                        onAccepted()
                    } else {
                        step++
                    }
                },
            )

            Spacer(Modifier.height(26.dp))
        }

        // Kebijakan privasi: WebView di dalam aplikasi, bukan membuka peramban.
        if (tampilPrivasi) {
            Dialog(onDismissRequest = { tampilPrivasi = false }) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(KyoraBackground),
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Kebijakan Privasi",
                            color = KyoraForeground,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { tampilPrivasi = false }) {
                            Icon(
                                KyoraIcons.Close,
                                contentDescription = "Tutup",
                                tint = KyoraMutedForeground,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    AndroidView(
                        modifier = Modifier.fillMaxWidth().height(440.dp),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                webViewClient = WebViewClient()
                                settings.javaScriptEnabled = true
                                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                                loadUrl(KyoraLinks.PRIVACY)
                            }
                        },
                    )
                }
            }
        }
    }
}

/** Kartu syarat: rapi, tenang, tanpa kotak centang bawaan yang melompat. */
@Composable
private fun TermsCard(accepted: Boolean, onToggle: () -> Unit, onOpenPrivacy: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .kacaCair(shape, elevasi = 14.dp)
            .border(1.dp, com.kyora.app.ui.theme.KyoraGarisForm, shape)
            .padding(16.dp),
    ) {
        Text(
            "Sebelum mulai",
            color = KyoraForeground,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(10.dp))

        // Daftar ini **tidak mengulang** kalimat di paragraf atas kartu. Sebelumnya tiga butir
        // di sini menyalin persis isi paragraf tersebut, sehingga kalimat yang sama muncul dua
        // kali dalam satu layar.
        //
        // Kartu ini juga tidak lagi punya area gulir sendiri: sekarang seluruh isi layar yang
        // bergulir (lihat [OnboardingScreen]), jadi tidak ada lagi gulir bersarang yang membuat
        // isi kartu terpotong.
        Column(Modifier.fillMaxWidth()) {
            listOf(
                "Kyora hanya aplikasi stream. Video tidak di-host oleh aplikasi ini.",
                "Nama, email, dan foto profil Google dipakai untuk masuk dan menandai komentar.",
                "Bookmark, riwayat, dan komentar disimpan di server dan tersinkron ke akunmu.",
                "Komentar yang melanggar dapat dihapus oleh admin.",
                "Kamu bisa meminta penghapusan data akun kapan saja lewat Kontak di halaman privasi.",
            ).forEachIndexed { n, line ->
                Row(Modifier.padding(bottom = 8.dp).munculBerurutan(n + 2)) {
                    Box(
                        Modifier
                            .padding(top = 6.dp)
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(KyoraPrimary.copy(alpha = 0.8f))
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(line, color = KyoraMutedForeground, fontSize = 11.sp, lineHeight = 16.sp)
                }
            }

            Spacer(Modifier.height(2.dp))

            // Tautan ke halaman kebijakan privasi di situs resmi Kyora. Dibuka di peramban,
            // jadi teks lengkapnya selalu versi terbaru — tidak ikut menua bersama APK.
            Row(
                Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onOpenPrivacy() }
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    KyoraIcons.Info,
                    contentDescription = null,
                    tint = KyoraPrimary,
                    modifier = Modifier.size(13.dp),
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    "Baca Kebijakan Privasi lengkap",
                    color = KyoraPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    textDecoration = TextDecoration.Underline,
                )
            }
        }

        Spacer(Modifier.height(6.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(KyoraBorder.copy(alpha = 0.45f)))
        Spacer(Modifier.height(10.dp))

        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { onToggle() }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val pop by animateFloatAsState(
                if (accepted) 1.15f else 1f,
                spring(dampingRatio = 0.35f, stiffness = 500f),
                label = "popCentang",
            )
            Box(
                Modifier
                    .size(22.dp)
                    .graphicsLayer { scaleX = pop; scaleY = pop }
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (accepted) KyoraPrimary else Color.Transparent)
                    .border(
                        1.5.dp,
                        if (accepted) KyoraPrimary else com.kyora.app.ui.theme.KyoraGarisForm,
                        RoundedCornerShape(8.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (accepted) {
                    Icon(
                        KyoraIcons.CheckCircle,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
            Spacer(Modifier.width(11.dp))
            Text(
                "Saya setuju dengan syarat & ketentuan di atas",
                color = KyoraForeground,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                lineHeight = 16.sp,
            )
        }
    }
}

/* -------------------------------------------------------------------------------------- login ---- */

/**
 * Gerbang login Google.
 *
 * Membuka **Google Account Picker** (sheet akun asli milik sistem), bukan WebView dan bukan dialog
 * buatan sendiri.
 */
@Composable
fun LoginScreen(
    onSignedIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val mengambangLogin = rememberMengambang()
    val repo = KyoraApplication.repo
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var appear by remember { mutableStateOf(false) }
    // Tiga bagian masuk berurutan (70 ms): penanda langkah → judul → tombol. Satu gerakan besar
    // sekaligus terasa kaku; urutan kecil seperti ini membuat layar "menyusun diri".
    val masukAtas by animateFloatAsState(
        targetValue = if (appear) 1f else 0f,
        animationSpec = tween(460, easing = EaseOutCubic),
        label = "loginAtas",
    )
    val masukTengah by animateFloatAsState(
        targetValue = if (appear) 1f else 0f,
        animationSpec = tween(560, delayMillis = 90, easing = EaseOutCubic),
        label = "loginTengah",
    )
    val masukBawah by animateFloatAsState(
        targetValue = if (appear) 1f else 0f,
        animationSpec = tween(560, delayMillis = 190, easing = EaseOutCubic),
        label = "loginBawah",
    )
    val napasHero = rememberInfiniteTransition(label = "loginHero")
    val skalaHero by napasHero.animateFloat(
        0.99f, 1.01f,
        infiniteRepeatable(tween(4_200, easing = EaseInOut), RepeatMode.Reverse),
        label = "loginSkala",
    )
    LaunchedEffect(Unit) { appear = true }

    Box(Modifier.fillMaxSize().introSurface()) {
        Column(
            modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp),
        ) {
            Spacer(Modifier.height(24.dp))

            Column(
                Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = masukTengah
                        translationY = (1f - masukTengah) * 18f
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier.graphicsLayer {
                        scaleX = skalaHero
                        scaleY = skalaHero
                    },
                ) {
                    Box(Modifier.graphicsLayer { translationY = mengambangLogin * 8f }) {
                        HeroOrbit(212.dp)
                    }
                }
                Spacer(Modifier.height(22.dp))
                Text(
                    "Masuk ke Kyora",
                    color = KyoraForeground,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.6).sp,
                )
                Spacer(Modifier.height(9.dp))
                Text(
                    "Satu ketukan, semua tontonanmu tersimpan.",
                    color = KyoraMutedForeground,
                    fontSize = 12.5.sp,
                    lineHeight = 19.sp,
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(Modifier.height(20.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BarisFitur(KyoraIcons.Bookmark, "Bookmark tersinkron", Modifier.munculBerurutan(3))
                BarisFitur(KyoraIcons.History, "Lanjutkan riwayat tontonan", Modifier.munculBerurutan(4))
                BarisFitur(KyoraIcons.Forum, "Ikut komentar dan chat", Modifier.munculBerurutan(5))
            }
            Spacer(Modifier.height(22.dp))

            Box(
                Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = masukBawah
                        translationY = (1f - masukBawah) * 22f
                    },
            ) {
            GoogleButton(
                busy = busy,
                onClick = {
                    message = null
                    busy = true
                    scope.launch {
                        val result = repo.signInWithGoogle(context)
                        busy = false
                        when (result) {
                            is GoogleSignInResult.Success -> onSignedIn()
                            is GoogleSignInResult.Cancelled -> Unit
                            is GoogleSignInResult.Unavailable -> message = result.message
                            is GoogleSignInResult.Failed -> message = result.message
                        }
                    }
                },
            )
            }

            // Jalan keluar bila login otomatis tidak menemukan akun: pilih akunnya sendiri.
            // Berguna saat di perangkat ada lebih dari satu akun Google.
            if (message != null) {
                Spacer(Modifier.height(10.dp))
                TextButton(
                    onClick = {
                        message = null
                        busy = true
                        scope.launch {
                            val hasil = repo.pickGoogleAccount(context)
                            busy = false
                            when (hasil) {
                                is GoogleSignInResult.Success -> onSignedIn()
                                is GoogleSignInResult.Cancelled -> Unit
                                is GoogleSignInResult.Unavailable -> message = hasil.message
                                is GoogleSignInResult.Failed -> message = hasil.message
                            }
                        }
                    },
                ) {
                    Text(
                        "Pilih akun Google",
                        color = KyoraPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            message?.let {
                Spacer(Modifier.height(14.dp))
                Text(
                    it,
                    color = KyoraRose,
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // Persetujuan + tautan kebijakan privasi. Ditulis di sini (bukan hanya di langkah
            // onboarding) supaya pengguna yang masuk lewat jalur "masuk lagi" tetap melihatnya,
            // dan bisa membacanya sebelum menekan tombol Google.
            Spacer(Modifier.height(14.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Dengan melanjutkan, kamu menyetujui",
                    color = KyoraMutedForeground,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    "Kebijakan Privasi",
                    color = KyoraPrimary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier.clickable { uriHandler.openUri(KyoraLinks.PRIVACY) },
                )
            }

            Spacer(Modifier.height(12.dp))

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    KyoraIcons.Lock,
                    contentDescription = null,
                    tint = KyoraMutedForeground,
                    modifier = Modifier.size(12.dp),
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    "Kyora tidak pernah melihat kata sandi Google-mu",
                    color = KyoraMutedForeground,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun GoogleButton(busy: Boolean, onClick: () -> Unit) {
    val sentuh = remember { MutableInteractionSource() }
    val ditekan by sentuh.collectIsPressedAsState()
    val skala by animateFloatAsState(
        if (ditekan) 0.95f else 1f,
        spring(dampingRatio = 0.45f, stiffness = 520f),
        label = "tekanGoogle",
    )
    // Kilau halus menyapu tombol selagi menunggu ditekan.
    val kilau by rememberInfiniteTransition(label = "kilauGoogle").animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(2600, easing = LinearEasing)),
        label = "kilauGeser",
    )
    val warnaTombol by animateColorAsState(
        if (busy) Color(0xFFE8EEFF) else Color.White,
        label = "warnaGoogle",
    )
    Row(
        Modifier
            .fillMaxWidth()
            .height(56.dp)
            .graphicsLayer { scaleX = skala; scaleY = skala }
            .clip(RoundedCornerShape(18.dp))
            .background(warnaTombol)
            .drawWithContent {
                drawContent()
                if (!busy) {
                    val x = (-0.4f + 1.8f * kilau) * size.width
                    drawRect(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, Color(0x33A5C4FF), Color.Transparent),
                            startX = x - size.width * 0.2f,
                            endX = x + size.width * 0.2f,
                        ),
                    )
                }
            }
            .clickable(interactionSource = sentuh, indication = null, enabled = !busy) { onClick() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (busy) {
            CircularProgressIndicator(
                color = KyoraPrimary,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(12.dp))
            Text(
                "Menghubungkan…",
                color = Color(0xFF1F1F1F),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
            )
        } else {
            Box(
                Modifier.size(26.dp).clip(CircleShape).background(Color(0xFFF1F5FF)),
                contentAlignment = Alignment.Center,
            ) {
                Text("G", color = Color(0xFF4285F4), fontSize = 16.sp, fontWeight = FontWeight.Black)
            }
            Spacer(Modifier.width(12.dp))
            Text(
                "Lanjutkan dengan Google",
                color = Color(0xFF1F1F1F),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

/* ------------------------------------------------------------------------------- shared ---- */

/** Satu baris fitur: ikon dalam kotak aksen + teks, di atas permukaan tipis. */
@Composable
private fun BarisFitur(ikon: ImageVector, teks: String, modifier: Modifier = Modifier) {
    val bentuk = RoundedCornerShape(16.dp)
    Row(
        modifier
            .fillMaxWidth()
            .clip(bentuk)
            .background(Color.White.copy(alpha = 0.05f))
            .border(1.dp, Color.White.copy(alpha = 0.08f), bentuk)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(KyoraPrimary.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(ikon, null, tint = KyoraPrimary, modifier = Modifier.size(17.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text(teks, color = KyoraForeground, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun PrimaryButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    val sentuh = remember { MutableInteractionSource() }
    val ditekan by sentuh.collectIsPressedAsState()
    val skala by animateFloatAsState(
        if (ditekan) 0.96f else 1f,
        spring(dampingRatio = 0.5f, stiffness = 500f),
        label = "tekanPrimer",
    )
    Row(
        Modifier
            .fillMaxWidth()
            .height(54.dp)
            .graphicsLayer { scaleX = skala; scaleY = skala }
            .clip(shape)
            // Memakai isian aksi yang sama dengan tombol utama di dalam aplikasi
            // (KyoraPrimaryBrush) — bukan warna aksen terang — supaya teks putih selalu
            // terbaca dan tombolnya terasa satu keluarga dengan sisa antarmuka.
            .background(com.kyora.app.ui.theme.KacaIsi)
            .then(
                if (enabled) Modifier.background(com.kyora.app.ui.theme.KyoraPrimaryBrush) else Modifier,
            )
            .clickable(interactionSource = sentuh, indication = null, enabled = enabled) { onClick() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Text(
            label,
            color = if (enabled) Color.White else KyoraMutedForeground,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.2.sp,
        )
        Spacer(Modifier.width(7.dp))
        Icon(
            KyoraIcons.ChevronRight,
            contentDescription = null,
            tint = if (enabled) Color.White else KyoraMutedForeground,
            modifier = Modifier.size(16.dp),
        )
    }
}