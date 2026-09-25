package com.kyora.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.EaseOutBack
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.KyoraApplication
import com.kyora.app.data.GoogleSignInResult
import com.kyora.app.ui.components.KyoraLogoMark
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraBackground
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraRose
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/* ------------------------------------------------------------------------------------- splash ---- */

/** Lama splash tampil sebelum lanjut (ms). */
private const val SPLASH_HOLD_MS = 1700L

/**
 * Layar splash beranimasi.
 *
 * Logo muncul dengan sedikit membesar (overshoot halus), nama Kyora menyusul, lalu layar
 * **tidak langsung masuk ke aplikasi** — setelah ini selalu ada gerbang syarat & login.
 */
@Composable
fun SplashScreen(onFinished: () -> Unit) {
    var started by remember { mutableStateOf(false) }
    val progress by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(760, easing = EaseOutBack),
        label = "splashScale",
    )

    LaunchedEffect(Unit) {
        started = true
        delay(SPLASH_HOLD_MS)
        onFinished()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(KyoraBackground),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // 76 dp — cukup besar sebagai pembuka, tapi tidak sampai terasa "nge-zoom"
            // seperti kotak besar yang memenuhi layar.
            Box(Modifier.scale(0.72f + 0.28f * progress)) {
                KyoraLogoMark(size = 76.dp)
            }
            Spacer(Modifier.height(20.dp))
            Text(
                "Kyora",
                color = KyoraForeground,
                fontSize = 30.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = (-0.8).sp,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Nonton anime favoritmu",
                color = KyoraMutedForeground,
                fontSize = 12.sp,
            )
        }
    }
}

/* --------------------------------------------------------------------------------- onboarding ---- */

private data class OnboardPage(
    val icon: ImageVector,
    val title: String,
    val body: String,
)

private val ONBOARD_PAGES = listOf(
    OnboardPage(
        icon = KyoraIcons.PlayCircle,
        title = "Tonton tanpa ribet",
        body = "Semua episode diputar langsung di aplikasi dengan pemutar bawaan. Tidak ada " +
            "jendela browser, tidak ada iklan yang menutupi video.",
    ),
    OnboardPage(
        icon = KyoraIcons.Forum,
        title = "Bahas bareng di komentar",
        body = "Setiap episode punya kolom komentar. Balas komentar orang lain, dan kenali admin " +
            "dari centang biru di samping namanya.",
    ),
    OnboardPage(
        icon = KyoraIcons.Person,
        title = "Koleksimu tersimpan",
        body = "Bookmark dan riwayat tontonan disimpan ke akunmu, jadi tetap ada walau kamu pasang " +
            "ulang aplikasi atau berganti perangkat.",
    ),
)

/**
 * Onboarding bertahap dengan **syarat & ketentuan** sebagai langkah terakhir.
 *
 * Alurnya sengaja "next, next, setuju": pengguna membaca tiga hal penting dulu, baru mencentang
 * persetujuan. Tombol lanjut tidak aktif sebelum kotak persetujuan dicentang, jadi tidak ada
 * yang lolos tanpa sadar.
 */
@Composable
fun OnboardingScreen(onAccepted: () -> Unit) {
    val repo = KyoraApplication.repo
    var page by remember { mutableIntStateOf(0) }
    var accepted by remember { mutableStateOf(repo.termsAccepted) }
    val isLast = page == ONBOARD_PAGES.lastIndex

    Column(
        Modifier
            .fillMaxSize()
            .background(KyoraBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp),
    ) {
        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            KyoraLogoMark(size = 30.dp)
            Spacer(Modifier.width(9.dp))
            Text("Kyora", color = KyoraForeground, fontSize = 15.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.weight(1f))
            Text(
                "${page + 1}/${ONBOARD_PAGES.size}",
                color = KyoraMutedForeground,
                fontSize = 11.sp,
            )
        }

        Spacer(Modifier.weight(1f))

        AnimatedContent(
            targetState = page,
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
            label = "onboardPage",
        ) { index ->
            val p = ONBOARD_PAGES[index]
            Column(Modifier.fillMaxWidth()) {
                Box(
                    Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(KyoraPrimary.copy(alpha = 0.14f))
                        .border(1.dp, KyoraPrimary.copy(alpha = 0.3f), RoundedCornerShape(20.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(p.icon, contentDescription = null, tint = KyoraPrimary, modifier = Modifier.size(28.dp))
                }
                Spacer(Modifier.height(22.dp))
                Text(
                    p.title,
                    color = KyoraForeground,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.4).sp,
                    lineHeight = 29.sp,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    p.body,
                    color = KyoraMutedForeground,
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                )
            }
        }

        Spacer(Modifier.height(26.dp))

        // Syarat hanya muncul di langkah terakhir, supaya tidak menumpuk di semua halaman.
        if (isLast) {
            TermsCard(accepted = accepted, onToggle = { accepted = !accepted })
            Spacer(Modifier.height(18.dp))
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ONBOARD_PAGES.indices.forEach { i ->
                Box(
                    Modifier
                        .size(width = if (i == page) 22.dp else 7.dp, height = 7.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (i == page) KyoraPrimary else KyoraBorder)
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        PrimaryButton(
            label = if (isLast) "Setuju & Lanjut" else "Berikutnya",
            enabled = !isLast || accepted,
            onClick = {
                if (isLast) {
                    repo.termsAccepted = true
                    onAccepted()
                } else {
                    page++
                }
            },
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun TermsCard(accepted: Boolean, onToggle: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(KyoraCard)
            .border(1.dp, KyoraBorder.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
            .padding(14.dp),
    ) {
        Text(
            "Syarat & Ketentuan",
            color = KyoraForeground,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(8.dp))
        listOf(
            "Kyora hanya pemutar. Seluruh video dialirkan langsung ke pemutar; aplikasi tidak meng-host konten.",
            "Kami menyimpan nama, email, dan foto profil Google-mu untuk login dan menandai komentar.",
            "Bookmark, riwayat, dan komentar disimpan di server kami dan tersinkron ke akunmu.",
            "Komentar yang melanggar dapat dihapus oleh admin.",
        ).forEach { line ->
            Row(Modifier.padding(bottom = 5.dp)) {
                Text("•", color = KyoraPrimary, fontSize = 11.5.sp, modifier = Modifier.width(12.dp))
                Text(line, color = KyoraMutedForeground, fontSize = 11.sp, lineHeight = 16.sp)
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(11.dp))
                .clickable { onToggle() }
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(21.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(if (accepted) KyoraPrimary else Color.Transparent)
                    .border(
                        1.5.dp,
                        if (accepted) KyoraPrimary else KyoraBorder,
                        RoundedCornerShape(7.dp),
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
            Spacer(Modifier.width(10.dp))
            Text(
                "Saya setuju dengan syarat & ketentuan di atas",
                color = KyoraForeground,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

/* -------------------------------------------------------------------------------------- login ---- */

/**
 * Gerbang login Google.
 *
 * Setelah splash dan persetujuan, pengguna **wajib** login dulu sebelum masuk ke aplikasi.
 * Tombolnya membuka **Google Account Picker** (sheet akun asli milik sistem).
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

    Column(
        modifier
            .fillMaxSize()
            .background(KyoraBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp),
    ) {
        Spacer(Modifier.weight(1f))

        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            KyoraLogoMark(size = 66.dp)
            Spacer(Modifier.height(20.dp))
            Text(
                "Masuk ke Kyora",
                color = KyoraForeground,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.5).sp,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Gunakan akun Google untuk menyimpan bookmark, riwayat, dan ikut berkomentar.",
                color = KyoraMutedForeground,
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                textAlign = TextAlign.Center,
            )
        }

        Spacer(Modifier.height(30.dp))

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

        Spacer(Modifier.height(18.dp))
        Text(
            "Dengan masuk, kamu menyetujui syarat & ketentuan yang sudah kamu centang sebelumnya.",
            color = KyoraMutedForeground.copy(alpha = 0.75f),
            fontSize = 10.sp,
            lineHeight = 14.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.weight(1f))

        Row(
            Modifier
                .fillMaxWidth()
                .padding(bottom = 18.dp),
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
    }
}

/** Tombol putih khas Google, dengan lambang "G" empat warna. */
@Composable
private fun GoogleButton(busy: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(15.dp))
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
            GoogleGlyph()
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

/** Lambang Google empat warna, digambar sebagai vektor sederhana. */
@Composable
private fun GoogleGlyph() {
    Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) {
        Text(
            "G",
            color = Color(0xFF4285F4),
            fontSize = 17.sp,
            fontWeight = FontWeight.Black,
        )
    }
}

/* ------------------------------------------------------------------------------- shared ---- */

/** Tombol aksi utama bertema Kyora, dipakai onboarding. */
@Composable
private fun PrimaryButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(if (enabled) KyoraPrimary else KyoraBorder)
            .clickable(enabled = enabled) { onClick() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Text(
            label,
            color = if (enabled) Color.White else KyoraMutedForeground,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.width(6.dp))
        Icon(
            KyoraIcons.ChevronRight,
            contentDescription = null,
            tint = if (enabled) Color.White else KyoraMutedForeground,
            modifier = Modifier.size(16.dp),
        )
    }
}
