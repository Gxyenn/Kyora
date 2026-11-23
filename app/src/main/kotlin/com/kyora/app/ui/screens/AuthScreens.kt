package com.kyora.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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

/* ---------------------------------------------------------------------------------- tata warna ---- */

/**
 * Latar yang sama dipakai splash, onboarding, dan login — supaya terasa satu alur.
 *
 * Warnanya **mengikuti aksen yang sedang dipilih** pengguna (Pengaturan → Gaya Aplikasi), bukan
 * dipaku ke satu warna biru-gelap. Sebelumnya tiga layar ini selalu tampil biru tua apa pun
 * aksennya, sehingga terasa seperti aplikasi lain begitu pengguna mengubah tema. Sekarang seluruh
 * alur pembuka memakai warna tema yang sama dengan sisa aplikasi.
 */
@Composable
private fun introBackdrop(): Brush {
    val gaya = StyleStore.aktif.value
    val aksen = gaya.aksen
    // Bawaan Kyora: hitam pekat tanpa gradasi ungu — sama dengan latar layar utama.
    if (gaya.latar.id == "kyora") {
        return androidx.compose.ui.graphics.SolidColor(Color(0xFF07070C))
    }
    return Brush.verticalGradient(
        0f to lerp(KyoraBackground, Color(aksen.glowTop), 0.26f),
        0.45f to Color(0xFF06080C),
        1f to lerp(KyoraBackground, Color(aksen.glowBottom), 0.14f),
    )
}

/**
 * Permukaan layar pembuka: warna aksen, lalu **tema latar** yang dipilih pengguna (bila bukan
 * bawaan) digambar di belakang konten. Dipakai splash, onboarding, dan login supaya ketiganya
 * benar-benar mengikuti Gaya Aplikasi — bukan hanya layar-layar di dalam aplikasi.
 */
@Composable
private fun Modifier.introSurface(): Modifier {
    val gaya = StyleStore.aktif.value
    val tema = remember(gaya.idTemaLatar) { temaChat(gaya.idTemaLatar) }
    val dasar = this.background(introBackdrop())
    // Tema "kyora" adalah bawaan: tidak perlu lapisan tambahan, warnanya sudah dari aksen.
    return if (gaya.idTemaLatar != "kyora") {
        dasar.latarTema(tema, aktif = tema.beranimasi())
    } else {
        dasar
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
    // Keadaan koneksi dipantau dari pembuka: kalau internet putus, penanda memuat tetap berjalan
    // sambil memberi tahu pengguna apa yang sedang terjadi. Nilainya mulai dari `true` supaya
    // peringatan tidak berkedip di awal peluncuran, saat jaringan baru selesai divalidasi.
    // Benar bila perangkat sudah dipastikan tanpa internet: pembuka **ditahan** di sini sampai
    // koneksi kembali. Tanpa internet, katalog dan akun tidak bisa dimuat sama sekali, jadi masuk
    // ke aplikasi hanya akan menampilkan halaman kosong — lebih baik menunggu di sini dengan
    // keterangan yang jelas.
    var menunggu by remember { mutableStateOf(false) }
    // Dinaikkan saat pengguna menekan "Coba lagi" — memicu pemeriksaan ulang segera.
    var cobaLagi by remember { mutableIntStateOf(0) }
    // Benar selama pemeriksaan ulang berjalan, supaya tombolnya memberi umpan balik.
    var memeriksa by remember { mutableStateOf(false) }

    val mascot by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(720, easing = EaseOutCubic),
        label = "splashMascot",
    )
    val title by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(560, delayMillis = 220, easing = EaseOutCubic),
        label = "splashTitle",
    )
    val subtitle by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(560, delayMillis = 340, easing = EaseOutCubic),
        label = "splashSubtitle",
    )
    val bar by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(SPLASH_HOLD_MS.toInt(), easing = LinearEasing),
        label = "splashBar",
    )

    // Tanpa internet, pembuka **ditahan** di sini: katalog dan akun tidak bisa dimuat sama sekali,
    // jadi masuk ke aplikasi hanya akan menampilkan halaman kosong. Yang tampil adalah keterangan
    // "Menunggu koneksi…" beserta tombol Coba lagi, dan begitu internet kembali pembuka lanjut
    // sendiri — tidak ada penantian tanpa akhir dan tidak ada jalan buntu.
    LaunchedEffect(cobaLagi) {
        started = true
        if (cobaLagi > 0) memeriksa = true
        var gagal = 0
        // Tunggu koneksi. Selama belum ada, keadaan "menunggu" ditampilkan dan `onFinished()`
        // tidak pernah dipanggil — jadi aplikasi tidak pernah masuk ke beranda luring.
        while (!Koneksi.online(context)) {
            gagal++
            // Baru dinyatakan putus setelah dua kali berturut-turut gagal, supaya tidak sekadar
            // salah baca sesaat saat jaringan baru selesai divalidasi.
            if (gagal >= 2) menunggu = true
            delay(1_200)
        }
        // Koneksi tersedia: beri jeda singkat supaya animasi pembuka tidak terpotong, lalu lanjut.
        menunggu = false
        memeriksa = false
        delay(SPLASH_HOLD_MS)
        onFinished()
    }

    Box(
        Modifier.fillMaxSize().introSurface(),
        contentAlignment = Alignment.Center,
    ) {
        // Cahaya lembut di belakang maskot — memberi kedalaman tanpa gambar tambahan.
        Box(
            Modifier
                .size(340.dp)
                .background(
                    Brush.radialGradient(
                        listOf(KyoraPrimary.copy(alpha = 0.16f), Color.Transparent),
                    )
                )
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.graphicsLayer {
                    alpha = mascot
                    val s = 0.88f + 0.12f * mascot
                    scaleX = s
                    scaleY = s
                }
            ) {
                KyoraMascotCard(size = 132.dp)
            }

            Spacer(Modifier.height(26.dp))

            Text(
                "Kyora",
                color = KyoraForeground,
                fontSize = 30.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = (-1).sp,
                modifier = Modifier.graphicsLayer {
                    alpha = title
                    translationY = (1f - title) * 14f
                },
            )

            Spacer(Modifier.height(6.dp))

            Text(
                "Nonton anime favoritmu",
                color = KyoraMutedForeground,
                fontSize = 12.5.sp,
                modifier = Modifier.graphicsLayer {
                    alpha = subtitle
                    translationY = (1f - subtitle) * 12f
                },
            )
        }

        // Keterangan di bawah animasi pembuka. Saat internet putus, pesannya berganti jadi
        // peringatan yang jelas beserta tombol Coba lagi — jadi pengguna tahu kenapa aplikasi
        // belum lanjut, dan punya jalan memeriksa ulang tanpa menunggu putaran berikutnya.
        Text(
            if (menunggu) "Menunggu koneksi…" else "Menyiapkan…",
            color = if (menunggu) KyoraRose else KyoraMutedForeground.copy(alpha = 0.75f),
            fontSize = 10.5.sp,
            fontWeight = if (menunggu) FontWeight.Bold else FontWeight.Medium,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = if (menunggu) 130.dp else 82.dp)
                .graphicsLayer { alpha = subtitle },
        )
        if (menunggu) {
            Text(
                "Sambungkan kembali, atau buka unduhan yang sudah tersimpan.",
                color = KyoraMutedForeground.copy(alpha = 0.85f),
                fontSize = 10.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 112.dp)
                    .graphicsLayer { alpha = subtitle },
            )
            // Jalan masuk tanpa internet. Layar ini tidak punya akses ke navigasi (NavHost
            // dibuat di lapisan lain), jadi yang dilakukan adalah melanjutkan masuk aplikasi:
            // tab Unduhan membaca penyimpanan lokal dan tetap bisa dibuka tanpa koneksi.
            Text(
                "Masuk tanpa internet",
                color = KyoraPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                textDecoration = TextDecoration.Underline,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 94.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onFinished() }
                    .padding(horizontal = 10.dp, vertical = 4.dp)
                    .graphicsLayer { alpha = subtitle },
            )
            // Tombol Coba lagi: memeriksa koneksi segera, bukan menunggu putaran berikutnya.
            Row(
                Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 66.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(com.kyora.app.ui.theme.KyoraPrimaryBrush)
                    .clickable(enabled = !memeriksa) { cobaLagi++ }
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (memeriksa) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(14.dp),
                    )
                } else {
                    Icon(
                        KyoraIcons.Refresh,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp),
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    if (memeriksa) "Memeriksa…" else "Coba lagi",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        // Penanda memuat hanya tampil saat aplikasi memang sedang menyiapkan diri — saat menunggu
        // koneksi, yang tampil tombol Coba lagi, jadi bilahnya disembunyikan supaya tidak bertumpuk.
        if (!menunggu) {
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 68.dp)
                    .width(92.dp)
                    .height(2.dp)
                    .clip(CircleShape)
                    .background(KyoraBorder.copy(alpha = 0.5f)),
            ) {
                Box(
                    Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(bar)
                        .clip(CircleShape)
                        .background(com.kyora.app.ui.theme.KyoraPrimaryBrush),
                )
            }
        }
    }
}

/* --------------------------------------------------------------------------------- onboarding ---- */

private data class IntroStep(
    val icon: ImageVector,
    val eyebrow: String,
    val title: String,
    val body: String,
)

private val INTRO_STEPS = listOf(
    IntroStep(
        KyoraIcons.PlayCircle,
        "PEMUTAR",
        "Tonton tanpa gangguan",
        "Episode diputar langsung di aplikasi dengan layar terisi penuh, tanpa jendela browser " +
            "dan tanpa iklan. Setiap episode juga bisa diunduh untuk ditonton luring.",
    ),
    IntroStep(
        KyoraIcons.Person,
        "PROFIL",
        "Profilmu, gayamu",
        "Pasang foto profil sendiri atau pilih dari ikon yang tersedia, ubah nama tampilan, dan " +
            "simpan perubahannya kapan saja dari halaman pengaturan profil.",
    ),
    IntroStep(
        KyoraIcons.Forum,
        "KOLEKSI & KABAR",
        "Koleksimu aman",
        "Bookmark dan riwayat tersimpan di akunmu, jadi tetap ada walau dipasang ulang atau ganti " +
            "perangkat — dan kabar episode baru datang lengkap dengan posternya.",
    ),
    IntroStep(
        KyoraIcons.Verified,
        "KEBIJAKAN",
        "Konten aman & privasi",
        "Konten dewasa (hentai) otomatis disembunyikan dari beranda, pencarian, dan notifikasi. " +
            "Data minim: hanya nama, email, dan foto Google untuk akun. Komentar dimoderasi. " +
            "Kamu kendali notifikasi & cache kapan saja di Pengaturan.",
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
    val current = INTRO_STEPS[step]

    Box(Modifier.fillMaxSize().introSurface()) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(300.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.radialGradient(
                        listOf(KyoraPrimary.copy(alpha = 0.13f), Color.Transparent),
                    )
                )
        )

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
                Text(
                    "0${step + 1} / 0${INTRO_STEPS.size}",
                    color = KyoraMutedForeground,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.sp,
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
            BoxWithConstraints(
                Modifier
                    .fillMaxWidth()
                    .weight(1f),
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
                        // ── maskot: tidak ikut berganti, jadi tidak ada lompatan tata letak ──
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            KyoraMascotCard(size = 132.dp)
                        }

                        Spacer(Modifier.height(30.dp))

            // ── isi langkah: silang-pudar + geser tipis ────────────────────────────────────
            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    val forward = targetState > initialState
                    val dir = if (forward) 1 else -1
                    (fadeIn(tween(320)) + slideInHorizontally(tween(320, easing = EaseOutCubic)) { it / 12 * dir }) togetherWith
                        (fadeOut(tween(200)) + slideOutHorizontally(tween(200)) { -it / 14 * dir })
                },
                label = "introStep",
            ) { index ->
                val s = INTRO_STEPS[index]
                Column(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            s.icon,
                            contentDescription = null,
                            tint = KyoraPrimary,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(Modifier.width(7.dp))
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
                        targetValue = if (active) 24f else 7f,
                        animationSpec = tween(280, easing = EaseOutCubic),
                        label = "dotW$i",
                    )
                    Box(
                        Modifier
                            .size(width = w.dp, height = 7.dp)
                            .clip(CircleShape)
                            .background(if (active) KyoraPrimary else KyoraBorder)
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
            .clip(shape)
            .background(com.kyora.app.ui.theme.KacaBrush)
            .border(1.dp, com.kyora.app.ui.theme.KacaGarisBrush, shape)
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
            ).forEach { line ->
                Row(Modifier.padding(bottom = 6.dp)) {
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
            Box(
                Modifier
                    .size(22.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (accepted) KyoraPrimary else Color.Transparent)
                    .border(
                        1.5.dp,
                        if (accepted) KyoraPrimary else com.kyora.app.ui.theme.KacaGaris,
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
    val repo = KyoraApplication.repo
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var appear by remember { mutableStateOf(false) }
    val enter by animateFloatAsState(
        targetValue = if (appear) 1f else 0f,
        animationSpec = tween(480, easing = EaseOutCubic),
        label = "loginEnter",
    )
    LaunchedEffect(Unit) { appear = true }

    Box(Modifier.fillMaxSize().introSurface()) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(320.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.radialGradient(
                        listOf(KyoraPrimary.copy(alpha = 0.13f), Color.Transparent),
                    )
                )
        )

        Column(
            modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp)
                .graphicsLayer {
                    alpha = enter
                    translationY = (1f - enter) * 16f
                },
        ) {
            Spacer(Modifier.weight(1f))

            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                KyoraMascotCard(size = 120.dp)
                Spacer(Modifier.height(24.dp))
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

            Spacer(Modifier.height(32.dp))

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
    Row(
        Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .clickable(enabled = !busy) { onClick() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (busy) {
            CircularProgressIndicator(
                color = KyoraPrimary,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(20.dp),
            )
        } else {
            Text("G", color = Color(0xFF4285F4), fontSize = 18.sp, fontWeight = FontWeight.Black)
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

@Composable
private fun PrimaryButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(shape)
            .background(if (enabled) KyoraPrimary else com.kyora.app.ui.theme.KacaIsi)
            .border(1.dp, if (enabled) Color.Transparent else com.kyora.app.ui.theme.KacaGaris, shape)
            .clickable(enabled = enabled) { onClick() },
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