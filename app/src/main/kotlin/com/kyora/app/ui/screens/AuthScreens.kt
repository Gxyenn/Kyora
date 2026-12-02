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
    val gaya = StyleStore.aktif.value
    val tema = remember(gaya.idTemaLatar) { temaChat(gaya.idTemaLatar) }
    return if (gaya.idTemaLatar != "kyora") {
        this.latarTema(tema, aktif = tema.beranimasi())
    } else {
        this
    }
}

/* ------------------------------------------------------------------------------------- splash ---- */

private const val SPLASH_HOLD_MS = 1750L

/**
 * Splash.
 *
 * Gerakannya cuma tiga dan semuanya ringan: maskot membesar sedikit sambil muncul, lalu nama dan
 * tagline menyusul. Tidak ada parallax, tidak ada animasi bertumpuk — inilah yang membuat
 * perpindahannya terasa tenang, bukan tersendat.
 */
@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val context = LocalContext.current
    var started by remember { mutableStateOf(false) }
    // Lihat catatan di versi sebelumnya: tanpa internet pembuka ditahan di sini.
    var menunggu by remember { mutableStateOf(false) }

    // Hanya dua gerakan, keduanya halus:
    //  1. seluruh isi muncul sekali — naik sedikit sambil memudar masuk;
    //  2. maskot "bernapas" sangat tipis (±1,5%), tidak pernah berhenti.
    // Cincin berputar dan gelombang memancar dihapus: itulah yang membuat pembuka terasa ramai
    // dan tidak nyambung dengan bahasa visual "kaca & cahaya" di layar lain.
    val masuk by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(620, easing = EaseOutCubic),
        label = "splashMasuk",
    )
    val bar by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(SPLASH_HOLD_MS.toInt(), easing = LinearEasing),
        label = "splashBar",
    )
    val waktu = rememberInfiniteTransition(label = "splashWaktu")
    val napas by waktu.animateFloat(
        0.985f, 1.015f,
        infiniteRepeatable(tween(3400, easing = EaseInOut), RepeatMode.Reverse),
        label = "splashNapas",
    )
    // Halo yang memancar SEKALI saat maskot muncul — bukan gelombang berulang.
    val halo = remember { Animatable(0f) }
    LaunchedEffect(Unit) { halo.animateTo(1f, tween(1_100, easing = EaseOutCubic)) }
    // Jarak huruf "Kyora" merapat pelan: gerakan kecil yang membuat merek terasa "mengendap".
    val tracking by animateFloatAsState(
        targetValue = if (started) -0.9f else 3.2f,
        animationSpec = tween(900, easing = EaseOutCubic),
        label = "splashTracking",
    )

    LaunchedEffect(Unit) {
        started = true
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
            Box(Modifier.size(176.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val p = halo.value
                    if (p < 1f) {
                        val radius = size.minDimension * (0.30f + 0.20f * p)
                        drawCircle(
                            Color.White.copy(alpha = (1f - p) * 0.16f),
                            radius = radius,
                            style = Stroke(1.5.dp.toPx()),
                        )
                    }
                }
                Box(
                    Modifier.graphicsLayer {
                        alpha = masuk
                        val skala = (0.90f + 0.10f * masuk) * napas
                        scaleX = skala
                        scaleY = skala
                        translationY = (1f - masuk) * 16f
                    },
                ) {
                    KyoraMascotCard(size = 112.dp)
                }
            }

            Spacer(Modifier.height(26.dp))

            // Kata merek: satu blok teks, bukan huruf demi huruf — lebih tenang dibaca.
            Text(
                "Kyora",
                color = KyoraForeground,
                fontSize = 32.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = tracking.sp,
                modifier = Modifier.graphicsLayer {
                    alpha = masuk
                    translationY = (1f - masuk) * 12f
                },
            )

            Spacer(Modifier.height(7.dp))

            Text(
                "Nonton anime favoritmu",
                color = KyoraMutedForeground,
                fontSize = 12.5.sp,
                letterSpacing = 0.2.sp,
                modifier = Modifier.graphicsLayer {
                    alpha = masuk * 0.9f
                    translationY = (1f - masuk) * 8f
                },
            )
        }

        // Kaki layar: satu garis kemajuan tipis + keterangan. Tidak ada elemen lain.
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 56.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier
                    .width(112.dp)
                    .height(3.dp)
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
                if (menunggu) "Menunggu koneksi…" else "Menyiapkan…",
                color = KyoraMutedForeground.copy(alpha = 0.7f),
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.3.sp,
                modifier = Modifier.graphicsLayer { alpha = masuk },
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
    val poin: List<Pair<ImageVector, String>> = emptyList(),
)

private val INTRO_STEPS = listOf(
    IntroStep(
        KyoraIcons.PlayCircle,
        "PEMUTAR",
        "Tonton tanpa gangguan",
        "Episode diputar langsung di aplikasi dengan layar penuh, tanpa jendela browser dan tanpa " +
            "iklan. Setiap episode juga bisa diunduh untuk ditonton luring.",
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
            "Data minim: hanya nama, email, dan foto Google untuk akun. Komentar dimoderasi.",
        poin = listOf(
            KyoraIcons.Lock to "Data minim",
            KyoraIcons.Verified to "Konten disaring",
            KyoraIcons.Notif to "Kamu yang atur",
        ),
    ),
)

/**
 * Langkah awal: gaya majalah. Nomor besar "01" di kiri atas, judul besar rata kiri, paragraf, lalu
 * daftar poin berbaris dengan garis pemisah. Pindah langkah = isi bergeser ke samping.
 */
@Composable
fun OnboardingScreen(onAccepted: () -> Unit) {
    val repo = KyoraApplication.repo
    var tampilPrivasi by remember { mutableStateOf(false) }
    var step by remember { mutableIntStateOf(0) }
    var accepted by remember { mutableStateOf(repo.termsAccepted) }
    val isLast = step == INTRO_STEPS.lastIndex

    Box(Modifier.fillMaxSize().introSurface()) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp),
        ) {
            Spacer(Modifier.height(22.dp))

            // Garis progres: satu garis per langkah.
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                INTRO_STEPS.indices.forEach { i ->
                    val isi by animateFloatAsState(
                        if (i <= step) 1f else 0f,
                        tween(350, easing = EaseOutCubic),
                        label = "garis$i",
                    )
                    Box(
                        Modifier
                            .weight(1f)
                            .height(3.dp)
                            .background(KyoraBorder),
                    ) {
                        Box(Modifier.fillMaxWidth(isi).fillMaxHeight().background(KyoraPrimary))
                    }
                }
            }

            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        val maju = targetState > initialState
                        (fadeIn(tween(260)) + slideInHorizontally(tween(320, easing = EaseOutCubic)) {
                            if (maju) it / 6 else -it / 6
                        }) togetherWith (fadeOut(tween(140)))
                    },
                    label = "isiLangkah",
                ) { i ->
                    val s = INTRO_STEPS[i]
                    Column(Modifier.fillMaxWidth()) {
                        Spacer(Modifier.height(36.dp))
                        Text(
                            "0${i + 1}",
                            color = KyoraPrimary,
                            fontSize = 64.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = (-2).sp,
                            lineHeight = 64.sp,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            s.eyebrow,
                            color = KyoraMutedForeground,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp,
                        )
                        Spacer(Modifier.height(18.dp))
                        Text(
                            s.title,
                            color = KyoraForeground,
                            fontSize = 30.sp,
                            fontWeight = FontWeight.ExtraBold,
                            lineHeight = 34.sp,
                            letterSpacing = (-0.8).sp,
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            s.body,
                            color = KyoraMutedForeground,
                            fontSize = 13.sp,
                            lineHeight = 20.sp,
                        )
                        Spacer(Modifier.height(26.dp))
                        s.poin.forEach { (ikon, teks) ->
                            Box(Modifier.fillMaxWidth().height(1.dp).background(KyoraBorder))
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(ikon, null, tint = KyoraPrimary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(14.dp))
                                Text(
                                    teks,
                                    color = KyoraForeground,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                        Box(Modifier.fillMaxWidth().height(1.dp).background(KyoraBorder))
                    }
                }

                AnimatedVisibility(
                    visible = isLast,
                    enter = fadeIn(tween(300)),
                    exit = fadeOut(tween(150)),
                ) {
                    Column {
                        Spacer(Modifier.height(22.dp))
                        TermsCard(
                            accepted = accepted,
                            onToggle = { accepted = !accepted },
                            onOpenPrivacy = { tampilPrivasi = true },
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
            }

            Spacer(Modifier.height(12.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (step > 0) {
                    Text(
                        "Kembali",
                        color = KyoraMutedForeground,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { step-- }
                            .padding(horizontal = 4.dp, vertical = 10.dp),
                    )
                    Spacer(Modifier.width(18.dp))
                }
                Box(Modifier.weight(1f)) {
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
                }
            }
            Spacer(Modifier.height(24.dp))
        }

        if (tampilPrivasi) {
            Dialog(onDismissRequest = { tampilPrivasi = false }) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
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
                            Icon(KyoraIcons.Close, "Tutup", tint = KyoraMutedForeground, modifier = Modifier.size(16.dp))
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

/** Syarat: kotak datar berbingkai tipis. */
@Composable
private fun TermsCard(accepted: Boolean, onToggle: () -> Unit, onOpenPrivacy: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .border(1.dp, KyoraBorder, shape)
            .padding(16.dp),
    ) {
        Text("Sebelum mulai", color = KyoraForeground, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        listOf(
            "Kyora hanya aplikasi stream. Video tidak di-host oleh aplikasi ini.",
            "Nama, email, dan foto profil Google dipakai untuk masuk dan menandai komentar.",
            "Bookmark, riwayat, dan komentar disimpan di server dan tersinkron ke akunmu.",
            "Komentar yang melanggar dapat dihapus oleh admin.",
            "Kamu bisa meminta penghapusan data akun kapan saja lewat Kontak di halaman privasi.",
        ).forEach { line ->
            Row(Modifier.padding(bottom = 6.dp)) {
                Box(Modifier.padding(top = 7.dp).size(4.dp).background(KyoraPrimary))
                Spacer(Modifier.width(10.dp))
                Text(line, color = KyoraMutedForeground, fontSize = 11.sp, lineHeight = 16.sp)
            }
        }
        Row(
            Modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable { onOpenPrivacy() }
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(KyoraIcons.Info, null, tint = KyoraPrimary, modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(7.dp))
            Text(
                "Baca Kebijakan Privasi lengkap",
                color = KyoraPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                textDecoration = TextDecoration.Underline,
            )
        }
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(KyoraBorder))
        Spacer(Modifier.height(10.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable { onToggle() }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(22.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (accepted) KyoraPrimary else Color.Transparent)
                    .border(1.5.dp, if (accepted) KyoraPrimary else KyoraMutedForeground, RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center,
            ) {
                if (accepted) Icon(KyoraIcons.CheckCircle, null, tint = Color.White, modifier = Modifier.size(13.dp))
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
 * Gerbang login Google (Google Account Picker bawaan sistem). Tata letak rata kiri: maskot kecil,
 * judul besar "Masuk.", penjelasan, lalu tombol putih datar di bagian bawah.
 */
@Composable
fun LoginScreen(
    onSignedIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val repo = KyoraApplication.repo
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var appear by remember { mutableStateOf(false) }
    val enter by animateFloatAsState(
        targetValue = if (appear) 1f else 0f,
        animationSpec = tween(420, easing = EaseOutCubic),
        label = "loginEnter",
    )
    LaunchedEffect(Unit) { appear = true }

    Box(Modifier.fillMaxSize().introSurface()) {
        Column(
            modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp)
                .graphicsLayer { alpha = enter },
        ) {
            Spacer(Modifier.height(26.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                KyoraFaceAvatar(size = 30.dp)
                Spacer(Modifier.width(10.dp))
                Text(
                    "KYORA",
                    color = KyoraForeground,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 4.sp,
                )
            }

            Spacer(Modifier.weight(1f))

            Text(
                "Masuk.",
                color = KyoraForeground,
                fontSize = 56.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = (-2).sp,
                lineHeight = 58.sp,
            )
            Spacer(Modifier.height(4.dp))
            Box(Modifier.width(48.dp).height(4.dp).background(KyoraPrimary))
            Spacer(Modifier.height(18.dp))
            Text(
                "Gunakan akun Google untuk menyimpan bookmark, riwayat, dan ikut berkomentar.",
                color = KyoraMutedForeground,
                fontSize = 13.sp,
                lineHeight = 20.sp,
            )

            Spacer(Modifier.weight(1f))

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
                    Text("Pilih akun Google", color = KyoraPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            message?.let {
                Spacer(Modifier.height(14.dp))
                Text(
                    it,
                    color = KyoraRose,
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Dengan melanjutkan, kamu menyetujui ", color = KyoraMutedForeground, fontSize = 10.sp)
                Text(
                    "Kebijakan Privasi",
                    color = KyoraPrimary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier.clickable { uriHandler.openUri(KyoraLinks.PRIVACY) },
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(KyoraIcons.Lock, null, tint = KyoraMutedForeground, modifier = Modifier.size(12.dp))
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
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(shape)
            .background(Color.White)
            .clickable(enabled = !busy) { onClick() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (busy) {
            CircularProgressIndicator(color = KyoraPrimary, strokeWidth = 2.5.dp, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Text("Menghubungkan…", color = Color(0xFF1F1F1F), fontSize = 14.sp, fontWeight = FontWeight.Bold)
        } else {
            Text("G", color = Color(0xFF4285F4), fontSize = 18.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.width(12.dp))
            Text("Lanjutkan dengan Google", color = Color(0xFF1F1F1F), fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/* ------------------------------------------------------------------------------- shared ---- */

@Composable
private fun PrimaryButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(shape)
            .background(if (enabled) KyoraPrimary else KyoraCard)
            .clickable(enabled = enabled) { onClick() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Text(
            label,
            color = if (enabled) Color.White else KyoraMutedForeground,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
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
