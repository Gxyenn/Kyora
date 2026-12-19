package com.kyora.app.ui.screens

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import com.kyora.app.ui.theme.liquidKaca
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import com.kyora.app.ui.components.Icon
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
import com.kyora.app.ui.components.permukaanPopup
import com.kyora.app.KyoraApplication
import com.kyora.app.data.GoogleSignInResult
import com.kyora.app.data.Koneksi
import com.kyora.app.data.KyoraLinks
import com.kyora.app.ui.components.KyoraFaceAvatar
import com.kyora.app.ui.components.latarUtama
import com.kyora.app.ui.components.KyoraMark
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
    // SAMA persis dengan latar utama aplikasi (Home/Profil/Detail): gradasi LatarKyora + tema
    // latar pilihan (khusus Premium/admin/Developer) + gelembung. Dulu layar pembuka menggambar
    // latarnya sendiri tanpa gelembung, sehingga terlihat beda saat berpindah ke aplikasi.
    return this.latarUtama()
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

private const val SPLASH_HOLD_MS = 3200L

/**
 * Splash.
 *
 * Gerakannya sengaja pelan dan lembut: kedua bilah logo bertemu perlahan sambil membesar tipis,
 * lalu nama "Kyora" muncul mengambang naik dengan jarak huruf yang merapat pelan-pelan.
 */
@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val context = LocalContext.current
    // Lihat catatan di versi sebelumnya: tanpa internet pembuka ditahan di sini.
    var menunggu by remember { mutableStateOf(false) }

    val rakit = remember { Animatable(0f) }
    val kata = remember { Animatable(0f) }
    val lembut = androidx.compose.animation.core.CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    LaunchedEffect(Unit) {
        delay(250)
        rakit.animateTo(1f, tween(1900, easing = lembut))
    }
    LaunchedEffect(Unit) {
        delay(1300)
        kata.animateTo(1f, tween(1300, easing = lembut))
    }

    LaunchedEffect(Unit) {
        var gagal = 0
        while (!Koneksi.online(context)) {
            gagal++
            if (gagal >= 2) menunggu = true
            delay(1_200)
        }
        menunggu = false
        delay(SPLASH_HOLD_MS)
        onFinished()
    }

    Box(Modifier.fillMaxSize().introSurface()) {
        Column(
            Modifier
                .align(Alignment.Center)
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            KyoraMark(
                Modifier
                    .size(120.dp)
                    .graphicsLayer {
                        val k = 0.92f + 0.08f * rakit.value
                        scaleX = k
                        scaleY = k
                    },
                rakit = { rakit.value },
            )

            Spacer(Modifier.height(28.dp))

            Text(
                "Kyora",
                color = KyoraForeground,
                fontSize = 36.sp,
                fontWeight = FontWeight.SemiBold,
                // Jarak huruf merapat pelan dari renggang ke normal selagi teks memudar masuk.
                letterSpacing = (3f - 2f * kata.value).sp,
                modifier = Modifier.graphicsLayer {
                    alpha = kata.value
                    translationY = (1f - kata.value) * 14f
                },
            )
        }

        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (menunggu) {
                Text("Menunggu koneksi…", color = KyoraMutedForeground, fontSize = 11.sp)
                Spacer(Modifier.height(8.dp))
            }
            Text(
                "v${com.kyora.app.BuildConfig.VERSION_NAME}",
                color = KyoraMutedForeground,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp,
            )
        }
    }
}

/* --------------------------------------------------------------------------------- onboarding ---- */

private data class IntroStep(val title: String, val body: String)

private val INTRO_STEPS = listOf(
    IntroStep("Tonton tanpa gangguan", "Layar penuh, tanpa iklan, dan bisa diunduh."),
    IntroStep("Profilmu, gayamu", "Foto, nama, bingkai, dan lencana."),
    IntroStep("Koleksimu aman", "Bookmark dan riwayat ikut ke mana pun."),
)

private val POIN_KEBIJAKAN = listOf(
    "Kyora hanya aplikasi stream. Video tidak di-host oleh aplikasi ini.",
    "Data minim: hanya nama, email, dan foto Google untuk masuk dan menandai komentar.",
    "Bookmark, riwayat, dan komentar disimpan di server dan tersinkron ke akunmu.",
    "Komentar yang melanggar dapat dihapus oleh admin.",
    "Kamu yang atur notifikasi & cache kapan saja di Pengaturan.",
    "Kamu bisa meminta penghapusan data akun kapan saja lewat Kontak di halaman privasi.",
)

private fun android.content.Context.cariActivity(): android.app.Activity? {
    var c: android.content.Context = this
    while (c is android.content.ContextWrapper) {
        if (c is android.app.Activity) return c
        c = c.baseContext
    }
    return null
}

/**
 * Alur pembuka setelah splash, dua fase:
 *
 * 1. **Kebijakan** — layar tunggal (Tolak / Setuju), tampil lebih dulu sebelum perkenalan.
 *    Tolak menutup aplikasi. Selalu tampil lagi setelah keluar akun.
 * 2. **Perkenalan** — tiga halaman dengan pager yang mengikuti jari; gambar tiap halaman adalah
 *    pratinjau mini fitur aslinya, dan tombol bundar memanjang jadi "Mulai" di halaman akhir.
 *
 * Seluruh layar ini tanpa garis tepi (border): bidang dibedakan lewat isian kaca saja.
 */
@Composable
fun OnboardingScreen(onAccepted: () -> Unit) {
    val repo = KyoraApplication.repo
    val context = LocalContext.current
    var tampilPrivasi by remember { mutableStateOf(false) }
    // Selalu mulai dari kebijakan: juga saat pengguna keluar akun lalu kembali ke sini.
    var kebijakanSelesai by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize().introSurface()) {
        AnimatedContent(
            targetState = kebijakanSelesai,
            transitionSpec = {
                fadeIn(tween(600, easing = EaseOutCubic)) togetherWith fadeOut(tween(300))
            },
            label = "fasePembuka",
        ) { selesai ->
            if (!selesai) {
                KebijakanFase(
                    onTolak = { context.cariActivity()?.finish() },
                    onSetuju = {
                        repo.termsAccepted = true
                        kebijakanSelesai = true
                    },
                    onOpenPrivacy = { tampilPrivasi = true },
                )
            } else {
                LangkahPenyambut(onSelesai = onAccepted)
            }
        }

        // Kebijakan privasi: WebView di dalam aplikasi, bukan membuka peramban.
        if (tampilPrivasi) {
            Dialog(onDismissRequest = { tampilPrivasi = false }) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .permukaanPopup(),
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

/** Fase 1 — kebijakan sebagai layar tunggal: judul tengah, kartu kaca, lalu Tolak / Setuju. */
@Composable
private fun KebijakanFase(
    onTolak: () -> Unit,
    onSetuju: () -> Unit,
    onOpenPrivacy: () -> Unit,
) {
    val mengambang = rememberMengambang()
    val masuk = remember { Animatable(0f) }
    LaunchedEffect(Unit) { masuk.animateTo(1f, tween(900, easing = EaseOutCubic)) }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp),
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
            val tinggi = maxHeight
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = tinggi)
                    .graphicsLayer {
                        alpha = masuk.value
                        translationY = (1f - masuk.value) * 16f
                    }
                    .padding(vertical = 20.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.graphicsLayer { translationY = mengambang * 6f }) {
                    KyoraMascotCard(size = 72.dp)
                }
                Spacer(Modifier.height(20.dp))
                Text(
                    "Konten aman & privasi",
                    color = KyoraForeground,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.6).sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Baca singkat dulu sebelum mulai, ya.",
                    color = KyoraMutedForeground,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(22.dp))

                Column(
                    Modifier
                        .fillMaxWidth()
                        .liquidKaca(RoundedCornerShape(26.dp))
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                ) {
                    POIN_KEBIJAKAN.forEach { baris ->
                        Row(Modifier.padding(bottom = 10.dp)) {
                            Box(
                                Modifier
                                    .padding(top = 7.dp)
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(KyoraPrimary),
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                baris,
                                color = KyoraForeground.copy(alpha = 0.82f),
                                fontSize = 13.5.sp,
                                lineHeight = 20.sp,
                            )
                        }
                    }
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onOpenPrivacy() }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(KyoraIcons.Info, null, tint = KyoraPrimary, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Baca Kebijakan Privasi lengkap",
                            color = KyoraPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            textDecoration = TextDecoration.Underline,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TombolBulat(
                label = "Tolak",
                onClick = onTolak,
                modifier = Modifier.weight(0.8f),
                isi = androidx.compose.ui.graphics.SolidColor(KyoraRose.copy(alpha = 0.14f)),
                warnaTeks = KyoraRose,
                ikon = null,
            )
            TombolBulat(
                label = "Setuju",
                onClick = onSetuju,
                modifier = Modifier.weight(1.2f),
                ikon = null,
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            "Kyora · Nonton dengan nyaman",
            color = KyoraMutedForeground.copy(alpha = 0.8f),
            fontSize = 12.5.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(22.dp))
    }
}

/** Fase 2 — perkenalan tiga langkah. Pager sungguhan: isinya mengikuti jari dan bergeser berlapis (parallax). */
@Composable
private fun LangkahPenyambut(onSelesai: () -> Unit) {
    val pager = androidx.compose.foundation.pager.rememberPagerState(pageCount = { INTRO_STEPS.size })
    val scope = rememberCoroutineScope()
    val mengambang = rememberMengambang()
    val lembut = androidx.compose.animation.core.CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val terakhir = pager.currentPage == INTRO_STEPS.lastIndex
    val posisi = pager.currentPage + pager.currentPageOffsetFraction

    fun keHalaman(n: Int) {
        scope.launch { pager.animateScrollToPage(n, animationSpec = tween(800, easing = lembut)) }
    }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 28.dp),
    ) {
        Spacer(Modifier.height(20.dp))

        // ── kepala: penghitung halus di kiri, "Lewati" di kanan ────────────────────────
        Row(Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically) {
            AnimatedContent(
                targetState = pager.currentPage,
                transitionSpec = { fadeIn(tween(350)) togetherWith fadeOut(tween(200)) },
                label = "hitungHalaman",
            ) { h ->
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("0${h + 1}", color = KyoraForeground, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                    Text(
                        " / 0${INTRO_STEPS.size}",
                        color = KyoraMutedForeground,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(bottom = 3.dp),
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            AnimatedVisibility(visible = !terakhir, enter = fadeIn(tween(400)), exit = fadeOut(tween(300))) {
                Text(
                    "Lewati",
                    color = KyoraMutedForeground,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { keHalaman(INTRO_STEPS.lastIndex) }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                )
            }
        }

        // ── halaman: gambar & teks bergerak dengan kecepatan berbeda ──────────────────
        androidx.compose.foundation.pager.HorizontalPager(
            state = pager,
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) { halaman ->
            val s = INTRO_STEPS[halaman]
            Column(
                Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier.graphicsLayer {
                        val o = (pager.currentPage - halaman) + pager.currentPageOffsetFraction
                        val a = 1f - kotlin.math.abs(o).coerceIn(0f, 1f)
                        alpha = a
                        scaleX = 0.88f + 0.12f * a
                        scaleY = 0.88f + 0.12f * a
                        translationX = -o * size.width * 0.35f
                        translationY = mengambang * 7f
                    },
                ) {
                    when (halaman) {
                        0 -> HeroPemutar()
                        1 -> HeroProfil()
                        else -> HeroKoleksi()
                    }
                }
                Spacer(Modifier.height(36.dp))
                Column(
                    Modifier.graphicsLayer {
                        val o = (pager.currentPage - halaman) + pager.currentPageOffsetFraction
                        alpha = (1f - kotlin.math.abs(o) * 1.6f).coerceIn(0f, 1f)
                        translationX = -o * size.width * 0.12f
                    },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        s.title,
                        color = KyoraForeground,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.7).sp,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        s.body,
                        color = KyoraMutedForeground,
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        // ── bawah: titik yang melar mengikuti geseran + tombol yang memanjang di akhir ──
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                INTRO_STEPS.indices.forEach { i ->
                    val dekat = 1f - kotlin.math.abs(i - posisi).coerceIn(0f, 1f)
                    Box(
                        Modifier
                            .size(width = (8f + 22f * dekat).dp, height = 8.dp)
                            .clip(CircleShape)
                            .background(lerp(Color.White.copy(alpha = 0.2f), KyoraPrimary, dekat))
                            .clickable { keHalaman(i) },
                    )
                }
            }
            val lebar by androidx.compose.animation.core.animateDpAsState(
                targetValue = if (terakhir) 150.dp else 64.dp,
                animationSpec = tween(650, easing = lembut),
                label = "lebarTombol",
            )
            val sentuh = remember { MutableInteractionSource() }
            val ditekan by sentuh.collectIsPressedAsState()
            val skala by animateFloatAsState(
                if (ditekan) 0.95f else 1f,
                tween(220, easing = EaseOutCubic),
                label = "tekanLanjut",
            )
            Row(
                Modifier
                    .width(lebar)
                    .height(64.dp)
                    .graphicsLayer { scaleX = skala; scaleY = skala }
                    .clip(CircleShape)
                    .background(com.kyora.app.ui.theme.KyoraPrimaryBrush)
                    .clickable(interactionSource = sentuh, indication = null) {
                        if (terakhir) onSelesai() else keHalaman(pager.currentPage + 1)
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                AnimatedVisibility(
                    visible = terakhir,
                    enter = fadeIn(tween(350, delayMillis = 200)) +
                        androidx.compose.animation.expandHorizontally(tween(500, easing = lembut)),
                    exit = fadeOut(tween(150)) +
                        androidx.compose.animation.shrinkHorizontally(tween(300)),
                ) {
                    Row {
                        Text("Mulai", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                        Spacer(Modifier.width(8.dp))
                    }
                }
                Icon(KyoraIcons.ChevronRight, null, tint = Color.White, modifier = Modifier.size(22.dp))
            }
        }
        Spacer(Modifier.height(28.dp))
    }
}

private val KartuGelap = Brush.linearGradient(listOf(Color(0xFF1C1A24), Color(0xFF131219)))

@Composable
private fun Garis(lebar: Int, tinggi: Int, alfa: Float) {
    Box(
        Modifier
            .size(width = lebar.dp, height = tinggi.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = alfa)),
    )
}

@Composable
private fun CahayaHero() {
    Box(
        Modifier
            .size(230.dp)
            .background(Brush.radialGradient(listOf(KyoraPrimary.copy(alpha = 0.22f), Color.Transparent)), CircleShape),
    )
}

/** Langkah 1: kartu pemutar bersusun, tombol putar, dan bilah progres. */
@Composable
private fun HeroPemutar() {
    Box(Modifier.size(width = 260.dp, height = 220.dp), contentAlignment = Alignment.Center) {
        CahayaHero()
        Box(
            Modifier
                .offset(y = (-42).dp)
                .size(width = 200.dp, height = 110.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Color.White.copy(alpha = 0.07f)),
        )
        Box(
            Modifier
                .offset(y = (-22).dp)
                .size(width = 222.dp, height = 120.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Color.White.copy(alpha = 0.10f)),
        )
        Box(
            Modifier
                .offset(y = 14.dp)
                .size(width = 240.dp, height = 140.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(KartuGelap),
        ) {
            Box(Modifier.align(Alignment.TopStart).padding(16.dp)) { Garis(56, 8, 0.18f) }
            Box(
                Modifier
                    .align(Alignment.Center)
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(com.kyora.app.ui.theme.KyoraPrimaryBrush),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.size(18.dp)) {
                    val segitiga = androidx.compose.ui.graphics.Path().apply {
                        moveTo(size.width * 0.15f, 0f)
                        lineTo(size.width, size.height / 2f)
                        lineTo(size.width * 0.15f, size.height)
                        close()
                    }
                    drawPath(segitiga, Color.White)
                }
            }
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 16.dp, end = 16.dp, bottom = 14.dp)
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f)),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(0.42f)
                        .fillMaxHeight()
                        .background(com.kyora.app.ui.theme.KyoraPrimaryBrush),
                )
            }
        }
    }
}

/** Langkah 2: kartu profil — avatar bercincin, nama, level, dan centang. */
@Composable
private fun HeroProfil() {
    Box(Modifier.size(width = 260.dp, height = 220.dp), contentAlignment = Alignment.Center) {
        CahayaHero()
        Row(
            Modifier
                .size(width = 244.dp, height = 112.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(KartuGelap)
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(66.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(KyoraPrimary, Color(0xFFF5C451)))),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier.size(56.dp).clip(CircleShape).background(KyoraCard),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(KyoraIcons.Person, null, tint = KyoraMutedForeground, modifier = Modifier.size(28.dp))
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Garis(98, 12, 0.85f)
                Garis(64, 8, 0.22f)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Lv.1",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(KyoraPrimary.copy(alpha = 0.85f))
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                    Icon(KyoraIcons.Verified, null, tint = KyoraPrimary, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

/** Langkah 3: tiga baris koleksi bersusun dengan penanda bookmark. */
@Composable
private fun HeroKoleksi() {
    val warna = listOf(
        Color(0xFF7052E8) to Color(0xFF4A52C9),
        Color(0xFFF5C451) to Color(0xFFDC9D2E),
        Color(0xFF34D399) to Color(0xFF0EA5A4),
    )
    val geser = listOf(0, 14, (-8))
    Box(Modifier.size(width = 260.dp, height = 220.dp), contentAlignment = Alignment.Center) {
        CahayaHero()
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            warna.forEachIndexed { i, (a, b) ->
                Row(
                    Modifier
                        .offset(x = geser[i].dp)
                        .size(width = 232.dp, height = 56.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (i == 0) KartuGelap else Brush.linearGradient(listOf(Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.08f))))
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(Brush.linearGradient(listOf(a, b))),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Garis(104 - i * 14, 9, 0.8f)
                        Garis(62, 7, 0.2f)
                    }
                    Icon(
                        KyoraIcons.Bookmark,
                        null,
                        tint = if (i == 1) Color.White.copy(alpha = 0.3f) else KyoraPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

/** Tombol bulat besar tanpa garis tepi; menyusut halus saat ditekan. */
@Composable
private fun TombolBulat(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isi: Brush = com.kyora.app.ui.theme.KyoraPrimaryBrush,
    warnaTeks: Color = Color.White,
    ikon: ImageVector? = KyoraIcons.ChevronRight,
) {
    val sentuh = remember { MutableInteractionSource() }
    val ditekan by sentuh.collectIsPressedAsState()
    val skala by animateFloatAsState(
        if (ditekan) 0.97f else 1f,
        tween(220, easing = EaseOutCubic),
        label = "tekanBulat",
    )
    Row(
        modifier
            .fillMaxWidth()
            .height(60.dp)
            .graphicsLayer { scaleX = skala; scaleY = skala }
            .clip(CircleShape)
            .background(isi)
            .clickable(interactionSource = sentuh, indication = null) { onClick() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Text(label, color = warnaTeks, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
        if (ikon != null) {
            Spacer(Modifier.width(8.dp))
            Icon(ikon, null, tint = warnaTeks, modifier = Modifier.size(19.dp))
        }
    }
}

/* -------------------------------------------------------------------------------------- login ---- */

/**
 * Gerbang login Google.
 *
 * Sengaja ringkas: logo, satu judul, satu kalimat, tombol, dan satu baris persetujuan.
 * Membuka **Google Account Picker** (sheet akun asli milik sistem), bukan WebView.
 */
@Composable
fun LoginScreen(
    onSignedIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val mengambang = rememberMengambang()
    val repo = KyoraApplication.repo
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val lembut = androidx.compose.animation.core.CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val masukAtas = remember { Animatable(0f) }
    val masukBawah = remember { Animatable(0f) }
    LaunchedEffect(Unit) { masukAtas.animateTo(1f, tween(900, easing = lembut)) }
    LaunchedEffect(Unit) {
        delay(200)
        masukBawah.animateTo(1f, tween(900, easing = lembut))
    }

    Box(Modifier.fillMaxSize().introSurface()) {
        Column(
            modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp),
        ) {
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = masukAtas.value
                        translationY = (1f - masukAtas.value) * 20f
                    },
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.graphicsLayer { translationY = mengambang * 8f }) {
                    KyoraMascotCard(size = 104.dp)
                }
                Spacer(Modifier.height(26.dp))
                Text(
                    "Masuk ke Kyora",
                    color = KyoraForeground,
                    fontSize = 29.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.7).sp,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Simpan bookmark dan riwayatmu.",
                    color = KyoraMutedForeground,
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center,
                )
            }

            Column(
                Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = masukBawah.value
                        translationY = (1f - masukBawah.value) * 24f
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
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

                // Jalan keluar bila login otomatis tidak menemukan akun: pilih akunnya sendiri.
                if (message != null) {
                    Spacer(Modifier.height(6.dp))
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
                        Text("Pilih akun Google", color = KyoraPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                message?.let {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        it,
                        color = KyoraRose,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Text("Dengan masuk, kamu setuju ", color = KyoraMutedForeground, fontSize = 11.5.sp)
                    Text(
                        "Kebijakan Privasi",
                        color = KyoraPrimary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { uriHandler.openUri(KyoraLinks.PRIVACY) },
                    )
                }
                Spacer(Modifier.height(26.dp))
            }
        }
    }
}

@Composable
private fun GoogleButton(busy: Boolean, onClick: () -> Unit) {
    val sentuh = remember { MutableInteractionSource() }
    val ditekan by sentuh.collectIsPressedAsState()
    val skala by animateFloatAsState(
        if (ditekan) 0.97f else 1f,
        tween(220, easing = EaseOutCubic),
        label = "tekanGoogle",
    )
    Row(
        Modifier
            .fillMaxWidth()
            .height(60.dp)
            .graphicsLayer { scaleX = skala; scaleY = skala }
            .clip(CircleShape)
            .background(Color.White)
            .clickable(interactionSource = sentuh, indication = null, enabled = !busy) { onClick() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (busy) {
            CircularProgressIndicator(color = KyoraPrimary, strokeWidth = 2.5.dp, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Text("Menghubungkan…", color = Color(0xFF1F1F1F), fontSize = 16.sp, fontWeight = FontWeight.Bold)
        } else {
            Box(
                Modifier.size(28.dp).clip(CircleShape).background(Color(0xFFF1F5FF)),
                contentAlignment = Alignment.Center,
            ) {
                Text("G", color = Color(0xFF4285F4), fontSize = 17.sp, fontWeight = FontWeight.Black)
            }
            Spacer(Modifier.width(12.dp))
            Text("Lanjut dengan Google", color = Color(0xFF1F1F1F), fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}
