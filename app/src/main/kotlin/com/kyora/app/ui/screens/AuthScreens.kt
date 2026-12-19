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

private data class IntroStep(
    val icon: ImageVector,
    /** Keterangan singkat di dalam pil di atas judul. */
    val pil: String,
    val title: String,
    val body: String,
)

private val INTRO_STEPS = listOf(
    IntroStep(
        KyoraIcons.PlayCircle,
        "Layar penuh · Tanpa iklan",
        "Tonton tanpa gangguan",
        "Episode diputar langsung di aplikasi dengan layar terisi penuh, tanpa jendela browser " +
            "dan tanpa iklan. Setiap episode juga bisa diunduh untuk ditonton luring.",
    ),
    IntroStep(
        KyoraIcons.Person,
        "Foto · Nama · Bingkai",
        "Profilmu, gayamu",
        "Pasang foto profil sendiri atau pilih dari ikon yang tersedia, ubah nama tampilan, dan " +
            "simpan perubahannya kapan saja dari halaman pengaturan profil.",
    ),
    IntroStep(
        KyoraIcons.Bookmark,
        "Bookmark · Riwayat · Kabar",
        "Koleksimu aman",
        "Bookmark dan riwayat tersimpan di akunmu, jadi tetap ada walau dipasang ulang atau ganti " +
            "perangkat — dan kabar episode baru datang lengkap dengan posternya.",
    ),
    // Langkah terakhir: layar sambutan + pratinjau login (gambar hero-nya kartu akun, bukan ikon).
    IntroStep(
        KyoraIcons.Verified,
        "Cuma email & nama",
        "Selamat datang!",
        "Masuk pakai akun Google. Kami cuma butuh email dan nama, tidak ada yang lain. " +
            "Yuk mulai nonton.",
    ),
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
 *    Tolak menutup aplikasi. Fase ini dilewati bila kebijakan sudah pernah disetujui.
 * 2. **Perkenalan** — langkah demi langkah ala layar sambutan: maskot besar, pil keterangan,
 *    judul tengah, titik penanda, tombol bulat besar, dan bisa digeser. Langkah terakhir
 *    adalah sambutan dengan pratinjau login.
 *
 * Seluruh layar ini tanpa garis tepi (border): bidang dibedakan lewat isian kaca saja.
 */
@Composable
fun OnboardingScreen(onAccepted: () -> Unit) {
    val repo = KyoraApplication.repo
    val context = LocalContext.current
    var tampilPrivasi by remember { mutableStateOf(false) }
    var kebijakanSelesai by remember { mutableStateOf(repo.termsAccepted) }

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

/** Fase 2 — perkenalan langkah demi langkah, bisa digeser kiri/kanan. */
@Composable
private fun LangkahPenyambut(onSelesai: () -> Unit) {
    var step by remember { mutableIntStateOf(0) }
    var arah by remember { mutableIntStateOf(1) }
    val terakhir = step == INTRO_STEPS.lastIndex
    val mengambang = rememberMengambang()
    val lembut = androidx.compose.animation.core.CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

    fun maju() {
        if (step >= INTRO_STEPS.lastIndex) onSelesai() else { arah = 1; step++ }
    }
    fun mundur() {
        if (step > 0) { arah = -1; step-- }
    }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 28.dp)
            .geserHorizontal(step) { total ->
                if (total < -90f) maju() else if (total > 90f) mundur()
            },
    ) {
        Spacer(Modifier.height(20.dp))

        // ── kepala: logo + nama, "Lewati" di kanan ─────────────────────────────────────
        Row(Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically) {
            KyoraMascotCard(size = 38.dp, cornerPercent = 0.3f)
            Spacer(Modifier.width(12.dp))
            Text(
                "Kyora",
                color = KyoraForeground,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.3).sp,
            )
            Spacer(Modifier.weight(1f))
            AnimatedVisibility(visible = !terakhir, enter = fadeIn(tween(400)), exit = fadeOut(tween(300))) {
                Text(
                    "Lewati",
                    color = KyoraMutedForeground,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { arah = 1; step = INTRO_STEPS.lastIndex }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                )
            }
        }

        // ── isi tengah ─────────────────────────────────────────────────────────────────
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
            val tinggi = maxHeight
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = tinggi),
                verticalArrangement = Arrangement.Center,
            ) {
                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        val a = arah
                        (fadeIn(tween(620, easing = lembut)) +
                            slideInHorizontally(tween(760, easing = lembut)) { it / 7 * a }) togetherWith
                            (fadeOut(tween(300)) +
                                slideOutHorizontally(tween(500, easing = lembut)) { -it / 9 * a })
                    },
                    label = "langkahSambutan",
                ) { index ->
                    val s = INTRO_STEPS[index]
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        if (index == INTRO_STEPS.lastIndex) {
                            PratinjauLogin(mengambang)
                        } else {
                            HeroLangkah(s.icon, index == 0, mengambang)
                        }
                        Spacer(Modifier.height(30.dp))
                        PilKeterangan(s.pil, s.icon, emas = index == INTRO_STEPS.lastIndex)
                        Spacer(Modifier.height(18.dp))
                        Text(
                            s.title,
                            color = KyoraForeground,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = (-0.8).sp,
                            lineHeight = 38.sp,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            s.body,
                            color = KyoraMutedForeground,
                            fontSize = 15.sp,
                            lineHeight = 23.sp,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }

        // ── titik penanda ──────────────────────────────────────────────────────────────
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            INTRO_STEPS.indices.forEach { i ->
                val aktif = i == step
                val w by animateFloatAsState(
                    targetValue = if (aktif) 30f else 8f,
                    animationSpec = tween(520, easing = lembut),
                    label = "titikW$i",
                )
                Box(
                    Modifier
                        .size(width = w.dp, height = 8.dp)
                        .clip(CircleShape)
                        .background(
                            if (aktif) com.kyora.app.ui.theme.KyoraPrimaryBrush
                            else androidx.compose.ui.graphics.SolidColor(Color.White.copy(alpha = 0.2f)),
                        ),
                )
            }
        }

        Spacer(Modifier.height(22.dp))
        TombolBulat(
            label = if (terakhir) "Mulai sekarang" else "Lanjut",
            onClick = { maju() },
        )
        Spacer(Modifier.height(12.dp))
        Text(
            if (terakhir) "Gratis, tanpa kartu, tanpa ribet." else "Geser untuk lanjut",
            color = KyoraMutedForeground.copy(alpha = 0.85f),
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(24.dp))
    }
}

/** Geser horizontal: [saatSelesai] menerima total gerakan (negatif = ke kiri = lanjut). */
private fun Modifier.geserHorizontal(kunci: Any, saatSelesai: (Float) -> Unit): Modifier =
    this.pointerInput(kunci) {
        var total = 0f
        detectHorizontalDragGestures(
            onDragStart = { total = 0f },
            onDragEnd = { saatSelesai(total) },
            onDragCancel = { total = 0f },
            onHorizontalDrag = { _, d -> total += d },
        )
    }

/** Gambar utama langkah: ubin besar mengambang dengan cahaya lembut di belakangnya. */
@Composable
private fun HeroLangkah(ikon: ImageVector, pakaiMaskot: Boolean, mengambang: Float) {
    Box(
        Modifier
            .size(230.dp)
            .graphicsLayer { translationY = mengambang * 8f },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(230.dp)
                .background(
                    Brush.radialGradient(listOf(KyoraPrimary.copy(alpha = 0.28f), Color.Transparent)),
                    CircleShape,
                ),
        )
        if (pakaiMaskot) {
            KyoraMascotCard(size = 136.dp)
        } else {
            Box(
                Modifier
                    .size(136.dp)
                    .clip(RoundedCornerShape(34.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF1C1A24), Color(0xFF131219)))),
                contentAlignment = Alignment.Center,
            ) {
                Icon(ikon, contentDescription = null, tint = KyoraPrimary, modifier = Modifier.size(62.dp))
            }
        }
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .padding(top = 30.dp, end = 36.dp)
                .size(14.dp)
                .background(KyoraPrimary, CircleShape),
        )
        Box(
            Modifier
                .align(Alignment.BottomStart)
                .padding(bottom = 34.dp, start = 34.dp)
                .size(10.dp)
                .background(Color(0xFFF5C451), CircleShape),
        )
    }
}

/** Langkah terakhir: pratinjau kartu akun dengan tombol Google, seperti layar sambutan login. */
@Composable
private fun PratinjauLogin(mengambang: Float) {
    Column(
        Modifier
            .fillMaxWidth()
            .graphicsLayer { translationY = mengambang * 6f }
            .liquidKaca(RoundedCornerShape(30.dp), 1.2f)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(58.dp).clip(CircleShape).background(KyoraCard),
                contentAlignment = Alignment.Center,
            ) {
                Icon(KyoraIcons.Person, null, tint = KyoraMutedForeground, modifier = Modifier.size(30.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "Namamu di sini",
                    color = KyoraForeground,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(7.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ChipKecil("Lv.1", aktif = true)
                    ChipKecil("Member", aktif = false)
                }
            }
            Box(
                Modifier.size(36.dp).clip(CircleShape).background(Color(0xFF22C55E).copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(KyoraIcons.CheckCircle, null, tint = Color(0xFF34D399), modifier = Modifier.size(20.dp))
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(
            Modifier.fillMaxWidth().height(52.dp).clip(CircleShape).background(Color.White),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Box(
                Modifier.size(24.dp).clip(CircleShape).background(Color(0xFFF1F5FF)),
                contentAlignment = Alignment.Center,
            ) {
                Text("G", color = Color(0xFF4285F4), fontSize = 15.sp, fontWeight = FontWeight.Black)
            }
            Spacer(Modifier.width(10.dp))
            Text(
                "Lanjut dengan Google",
                color = Color(0xFF1F1F1F),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun ChipKecil(teks: String, aktif: Boolean) {
    Text(
        teks,
        color = if (aktif) Color.White else KyoraMutedForeground,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (aktif) KyoraPrimary.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.1f))
            .padding(horizontal = 9.dp, vertical = 3.dp),
    )
}

/** Pil keterangan di atas judul: ikon dalam lingkaran + teks. [emas] untuk langkah sambutan. */
@Composable
private fun PilKeterangan(teks: String, ikon: ImageVector, emas: Boolean) {
    val isi: Brush = if (emas) {
        Brush.horizontalGradient(listOf(Color(0xFFF6C851), Color(0xFFDC9D2E)))
    } else {
        androidx.compose.ui.graphics.SolidColor(KyoraPrimary.copy(alpha = 0.18f))
    }
    Row(
        Modifier
            .clip(CircleShape)
            .background(isi)
            .padding(start = 6.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(28.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(ikon, null, tint = if (emas) Color.White else KyoraPrimary, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.width(9.dp))
        Text(
            teks,
            color = if (emas) Color(0xFF3A2704) else KyoraForeground,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
        )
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
                .padding(horizontal = 28.dp),
        ) {
            Spacer(Modifier.height(18.dp))
            Spacer(Modifier.weight(1f))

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
                    Box(Modifier.graphicsLayer { translationY = mengambangLogin * 10f }) {
                        KyoraMascotCard(size = 116.dp)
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
                    "Gunakan akun Google untuk menyimpan bookmark, riwayat, dan ikut berkomentar.",
                    color = KyoraMutedForeground,
                    fontSize = 12.5.sp,
                    lineHeight = 19.sp,
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(Modifier.height(30.dp))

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

            Spacer(Modifier.weight(1f))
            Spacer(Modifier.height(20.dp))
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
