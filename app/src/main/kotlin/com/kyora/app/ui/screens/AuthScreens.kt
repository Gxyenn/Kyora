package com.kyora.app.ui.screens

import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.KyoraApplication
import com.kyora.app.data.GoogleSignInResult
import com.kyora.app.ui.components.KyoraFaceLoading
import com.kyora.app.ui.components.KyoraFaceMark
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraAccent
import com.kyora.app.ui.theme.KyoraBackground
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraRose
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

/* ------------------------------------------------------------------------------------- splash ---- */

/** Lama splash tampil sebelum lanjut (ms). */
private const val SPLASH_HOLD_MS = 1900L

/**
 * Layar splash.
 *
 * Isinya sengaja hampir kosong: wajah Kyora masuk dengan skala+opasitas halus, baru kemudian
 * namanya menyusul dari bawah. Di bawah ada garis tipis yang terisi sebagai penanda kemajuan,
 * supaya ada sesuatu yang "bergerak" tanpa perlu spinner.
 *
 * Setelah ini pengguna **tidak** langsung masuk aplikasi: selalu ada syarat & login dulu.
 */
@Composable
fun SplashScreen(onFinished: () -> Unit) {
    var started by remember { mutableStateOf(false) }

    // Tiga gerakan dengan jeda berbeda: wajah → nama → tagline. Bertingkat seperti ini yang
    // membuatnya terasa mengalir, bukan muncul serentak.
    val face by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(820, easing = EaseOutCubic),
        label = "splashFace",
    )
    val title by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(620, delayMillis = 260, easing = EaseOutCubic),
        label = "splashTitle",
    )
    val subtitle by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(620, delayMillis = 420, easing = EaseOutCubic),
        label = "splashSubtitle",
    )
    val bar by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(SPLASH_HOLD_MS.toInt(), easing = LinearEasing),
        label = "splashBar",
    )

    LaunchedEffect(Unit) {
        started = true
        delay(SPLASH_HOLD_MS)
        onFinished()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0A1017), KyoraBackground, KyoraBackground),
                )
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.graphicsLayer {
                    alpha = face
                    val s = 0.78f + 0.22f * face
                    scaleX = s
                    scaleY = s
                }
            ) {
                KyoraFaceLoading(size = 92.dp)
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
                    translationY = (1f - title) * 18f
                },
            )

            Spacer(Modifier.height(7.dp))

            Text(
                "Nonton anime favoritmu",
                color = KyoraMutedForeground,
                fontSize = 12.5.sp,
                letterSpacing = 0.2.sp,
                modifier = Modifier.graphicsLayer {
                    alpha = subtitle
                    translationY = (1f - subtitle) * 14f
                },
            )
        }

        // Garis kemajuan tipis di bawah — pengganti spinner yang lebih tenang.
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 72.dp)
                .width(104.dp)
                .height(2.5.dp)
                .clip(CircleShape)
                .background(KyoraBorder.copy(alpha = 0.55f)),
        ) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(bar)
                    .clip(CircleShape)
                    .background(Brush.horizontalGradient(listOf(KyoraPrimary, KyoraAccent))),
            )
        }
    }
}

/* --------------------------------------------------------------------------------- onboarding ---- */

private data class OnboardPage(
    val icon: ImageVector,
    val eyebrow: String,
    val title: String,
    val body: String,
)

private val ONBOARD_PAGES = listOf(
    OnboardPage(
        icon = KyoraIcons.PlayCircle,
        eyebrow = "PEMUTAR",
        title = "Tonton tanpa\ngangguan",
        body = "Semua episode diputar langsung di aplikasi dengan pemutar bawaan. " +
            "Tidak ada jendela browser, tidak ada iklan yang menutupi video.",
    ),
    OnboardPage(
        icon = KyoraIcons.Forum,
        eyebrow = "KOMENTAR",
        title = "Bahas bareng\ntiap episode",
        body = "Setiap episode punya kolom komentar. Balas komentar orang lain, dan kenali " +
            "admin dari centang biru di samping namanya.",
    ),
    OnboardPage(
        icon = KyoraIcons.Person,
        eyebrow = "KOLEKSI",
        title = "Koleksimu\nikut ke mana saja",
        body = "Bookmark dan riwayat tontonan disimpan ke akunmu, jadi tetap ada walau kamu " +
            "pasang ulang aplikasi atau berganti perangkat.",
    ),
)

/**
 * Onboarding tiga langkah dengan persetujuan syarat sebagai langkah terakhir.
 *
 * Dibangun di atas [HorizontalPager] supaya bisa **digeser**, bukan hanya ditekan — dan tiap
 * halaman punya parallax halus (ilustrasi bergerak lebih pelan dari teks) sehingga
 * perpindahannya terasa dalam, bukan sekadar berganti gambar.
 */
@Composable
fun OnboardingScreen(onAccepted: () -> Unit) {
    val repo = KyoraApplication.repo
    val scope = rememberCoroutineScope()
    val pager = rememberPagerState(pageCount = { ONBOARD_PAGES.size })
    var accepted by remember { mutableStateOf(repo.termsAccepted) }
    val isLast = pager.currentPage == ONBOARD_PAGES.lastIndex

    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to Color(0xFF0A1017),
                    0.42f to KyoraBackground,
                    1f to KyoraBackground,
                )
            ),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            // ── kepala: tanda Kyora + penanda langkah ──────────────────────────────────────
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 24.dp, top = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                KyoraFaceMark(size = 30.dp)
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
                    "0${pager.currentPage + 1} / 0${ONBOARD_PAGES.size}",
                    color = KyoraMutedForeground,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.sp,
                )
            }

            // ── isi tiap langkah ───────────────────────────────────────────────────────────
            HorizontalPager(
                state = pager,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 24.dp),
                pageSpacing = 20.dp,
            ) { page ->
                val offset = (pager.currentPage - page) + pager.currentPageOffsetFraction
                OnboardPageContent(ONBOARD_PAGES[page], offset)
            }

            // ── indikator halaman ──────────────────────────────────────────────────────────
            Row(
                Modifier.padding(start = 24.dp, top = 4.dp, bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ONBOARD_PAGES.indices.forEach { i ->
                    val active = i == pager.currentPage
                    val width by animateFloatAsState(
                        targetValue = if (active) 26f else 7f,
                        animationSpec = tween(320, easing = EaseOutCubic),
                        label = "dotWidth$i",
                    )
                    Box(
                        Modifier
                            .size(width = width.dp, height = 7.dp)
                            .clip(CircleShape)
                            .background(if (active) KyoraPrimary else KyoraBorder)
                            .clickable { scope.launch { pager.animateScrollToPage(i) } }
                    )
                }
            }

            // ── syarat, khusus langkah terakhir ───────────────────────────────────────────
            if (isLast) {
                TermsCard(accepted = accepted, onToggle = { accepted = !accepted })
                Spacer(Modifier.height(16.dp))
            }

            // ── tombol utama ──────────────────────────────────────────────────────────────
            PrimaryButton(
                label = if (isLast) "Setuju & Mulai" else "Lanjut",
                enabled = !isLast || accepted,
                onClick = {
                    if (isLast) {
                        repo.termsAccepted = true
                        onAccepted()
                    } else {
                        scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
                    }
                },
            )
            Spacer(Modifier.height(26.dp))
        }
    }
}

/** Isi satu halaman onboarding, dengan parallax halus saat digeser. */
@Composable
private fun OnboardPageContent(page: OnboardPage, offset: Float) {
    val clamped = offset.coerceIn(-1f, 1f)
    val fade = 1f - abs(clamped) * 0.55f

    Column(
        Modifier
            .fillMaxSize()
            .padding(top = 26.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        // Ilustrasi bergerak lebih pelan daripada teks (parallax).
        Box(
            Modifier.graphicsLayer {
                translationX = clamped * 34f
                alpha = fade
            }
        ) {
            IllustrationCard(page.icon)
        }

        Spacer(Modifier.height(30.dp))

        Column(
            Modifier.graphicsLayer {
                translationX = clamped * 58f
                alpha = fade
            }
        ) {
            Text(
                page.eyebrow,
                color = KyoraPrimary,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                page.title,
                color = KyoraForeground,
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.8).sp,
                lineHeight = 33.sp,
            )
            Spacer(Modifier.height(14.dp))
            Text(
                page.body,
                color = KyoraMutedForeground,
                fontSize = 13.sp,
                lineHeight = 21.sp,
            )
        }
    }
}

/**
 * Kartu ilustrasi: bidang membulat dengan gradien lembut dan ikon di tengahnya.
 *
 * Sengaja tanpa gambar raster — gradien + ikon vektor tetap tajam di semua ukuran dan tidak
 * menambah berat APK.
 */
@Composable
private fun IllustrationCard(icon: ImageVector) {
    val shape = RoundedCornerShape(28.dp)
    Box(
        Modifier
            .size(148.dp)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        KyoraPrimary.copy(alpha = 0.22f),
                        KyoraAccent.copy(alpha = 0.10f),
                    )
                )
            )
            .border(1.dp, KyoraBorder.copy(alpha = 0.7f), shape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = KyoraForeground,
            modifier = Modifier.size(56.dp),
        )
    }
}

/**
 * Kartu syarat & ketentuan.
 *
 * Dipisah dari daftar poin dengan garis tipis, dan kotak centangnya digambar sendiri supaya
 * perubahannya bisa dianimasikan — bukan kotak bawaan yang melompat.
 */
@Composable
private fun TermsCard(accepted: Boolean, onToggle: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .clip(shape)
            .background(KyoraCard)
            .border(1.dp, KyoraBorder.copy(alpha = 0.65f), shape)
            .padding(16.dp),
    ) {
        Text(
            "Sebelum mulai",
            color = KyoraForeground,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            "Empat hal singkat yang perlu kamu tahu.",
            color = KyoraMutedForeground,
            fontSize = 10.5.sp,
        )
        Spacer(Modifier.height(12.dp))

        listOf(
            "Kyora hanya pemutar. Video tidak di-host oleh aplikasi ini.",
            "Nama, email, dan foto profil Google dipakai untuk masuk dan menandai komentar.",
            "Bookmark, riwayat, dan komentar disimpan di server dan tersinkron ke akunmu.",
            "Komentar yang melanggar dapat dihapus oleh admin.",
        ).forEach { line ->
            Row(Modifier.padding(bottom = 7.dp)) {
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

        Spacer(Modifier.height(6.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(KyoraBorder.copy(alpha = 0.5f))
        )
        Spacer(Modifier.height(12.dp))

        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { onToggle() }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val boxColor by animateFloatAsState(
                targetValue = if (accepted) 1f else 0f,
                animationSpec = tween(220),
                label = "checkFill",
            )
            Box(
                Modifier
                    .size(22.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (accepted) KyoraPrimary
                        else Color.Transparent
                    )
                    .border(
                        1.5.dp,
                        if (accepted) KyoraPrimary else KyoraBorder,
                        RoundedCornerShape(8.dp),
                    )
                    .graphicsLayer { alpha = 0.75f + 0.25f * boxColor },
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
 * Membuka **Google Account Picker** (sheet akun asli milik sistem), bukan WebView dan bukan
 * dialog buatan sendiri.
 */
@Composable
fun LoginScreen(
    onSignedIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val repo = KyoraApplication.repo
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var appear by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { appear = true }
    val enter by animateFloatAsState(
        targetValue = if (appear) 1f else 0f,
        animationSpec = tween(560, easing = EaseOutCubic),
        label = "loginEnter",
    )

    Column(
        modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to Color(0xFF0A1017),
                    0.45f to KyoraBackground,
                    1f to KyoraBackground,
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 28.dp)
            .graphicsLayer {
                alpha = enter
                translationY = (1f - enter) * 22f
            },
    ) {
        Spacer(Modifier.weight(1f))

        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            KyoraFaceMark(size = 76.dp)
            Spacer(Modifier.height(24.dp))
            Text(
                "Masuk ke Kyora",
                color = KyoraForeground,
                fontSize = 25.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.6).sp,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "Gunakan akun Google untuk menyimpan bookmark, riwayat, dan ikut berkomentar.",
                color = KyoraMutedForeground,
                fontSize = 12.5.sp,
                lineHeight = 19.sp,
                textAlign = TextAlign.Center,
            )
        }

        Spacer(Modifier.height(34.dp))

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

/** Tombol putih khas Google. */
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
                color = Color(0xFF3B82F6),
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(20.dp),
            )
        } else {
            Text(
                "G",
                color = Color(0xFF4285F4),
                fontSize = 18.sp,
                fontWeight = FontWeight.Black,
            )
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

/** Tombol aksi utama; saat tidak aktif warnanya meredup dan aksennya hilang. */
@Composable
private fun PrimaryButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .height(54.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (enabled) KyoraPrimary else KyoraCard)
            .border(
                1.dp,
                if (enabled) Color.Transparent else KyoraBorder,
                RoundedCornerShape(16.dp),
            )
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

/** Dipakai agar `scale` tetap terpakai kalau nanti butuh animasi tekan. */
@Suppress("unused")
private fun Modifier.subtleScale(v: Float): Modifier = scale(v)
