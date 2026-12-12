package com.kyora.app.ui.components

import androidx.compose.animation.core.EaseInOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary

/**
 * Identitas visual Kyora: monogram "K" dari dua bilah miring, sama persis dengan ikon peluncur
 * (`drawable/ic_launcher_foreground.xml`). Digambar langsung dengan Canvas supaya tajam di semua
 * ukuran dan kedua bilahnya bisa dianimasikan sendiri-sendiri (lihat splash).
 */
private val LatarIkon = listOf(Color(0xFF1B1927), Color(0xFF111016))

/**
 * Monogram Kyora. [rakit] 0 → 1 menyatukan kedua bilah dari arah berlawanan; [kilau] -0.5 → 1.5
 * menggeser pantulan cahaya melintasi bilah (di luar rentang 0..1 berarti tidak terlihat).
 */
@Composable
fun KyoraMark(
    modifier: Modifier = Modifier,
    rakit: () -> Float = { 1f },
    kilau: () -> Float = { -1f },
) {
    Canvas(modifier) {
        // Kotak asli monogram pada desain: x 552..703, y 218..527.
        val s = minOf(size.width / 151f, size.height / 309f)
        val ox = (size.width - 151f * s) / 2f
        val oy = (size.height - 309f * s) / 2f
        fun titik(x: Float, y: Float) = Offset(ox + (x - 552f) * s, oy + (y - 218f) * s)
        fun bidang(p: List<Offset>) = Path().apply {
            moveTo(p[0].x, p[0].y)
            p.drop(1).forEach { lineTo(it.x, it.y) }
            close()
        }
        val atas = bidang(listOf(titik(662f, 218f), titik(662f, 313f), titik(552f, 408f), titik(552f, 313f)))
        val bawah = bidang(listOf(titik(628f, 369f), titik(703f, 432f), titik(703f, 527f), titik(571f, 419f)))

        val t = rakit()
        val sisa = 1f - t
        val alfa = t.coerceIn(0f, 1f)
        val cahaya = kilau()

        fun bilah(path: Path, warna: Brush, dx: Float, dy: Float) {
            translate(dx, dy) {
                drawPath(path, warna, alpha = alfa)
                if (cahaya > -0.5f && cahaya < 1.5f) {
                    val x = size.width * cahaya
                    drawPath(
                        path,
                        Brush.linearGradient(
                            listOf(Color.Transparent, Color(0x80FFFFFF), Color.Transparent),
                            start = Offset(x - size.width * 0.35f, 0f),
                            end = Offset(x + size.width * 0.35f, size.height * 0.35f),
                        ),
                    )
                }
            }
        }

        bilah(
            atas,
            Brush.linearGradient(listOf(Color(0xFF8E7DBA), Color(0xFF5C4E88)), titik(662f, 218f), titik(552f, 408f)),
            sisa * size.width * 0.55f, -sisa * size.height * 0.45f,
        )
        bilah(
            bawah,
            Brush.linearGradient(listOf(Color(0xFF71619E), Color(0xFF51457A)), titik(575f, 375f), titik(703f, 527f)),
            sisa * size.width * 0.55f, sisa * size.height * 0.45f,
        )
    }
}

/** Ubin ikon bersudut membulat — untuk layar penyambut dan login. */
@Composable
fun KyoraMascotCard(
    size: Dp,
    modifier: Modifier = Modifier,
    cornerPercent: Float = 0.24f,
) {
    Box(
        modifier
            .size(size)
            .clip(RoundedCornerShape(size * cornerPercent))
            .background(Brush.linearGradient(LatarIkon)),
        contentAlignment = Alignment.Center,
    ) {
        KyoraMark(Modifier.size(size * 0.64f))
    }
}

/** Ikon bulat kecil — untuk header dan daftar. */
@Composable
fun KyoraFaceAvatar(
    size: Dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(LatarIkon)),
        contentAlignment = Alignment.Center,
    ) {
        KyoraMark(Modifier.size(size * 0.60f))
    }
}

/**
 * Potret maskot bulat dengan **cincin kemajuan** yang berputar di sisinya.
 *
 * Dipakai untuk memuat satu halaman penuh (mis. halaman detail anime) — di situ pengguna menunggu
 * cukup lama, sehingga cincin berputar lebih informatif daripada sekadar gambar berdenyut.
 * Cincinnya diberi jarak 6 dp dari gambar supaya tidak menempel dan tetap terbaca sebagai dua
 * lapisan.
 */
@Composable
fun KyoraFaceLoadingRing(
    size: Dp = 72.dp,
    modifier: Modifier = Modifier,
    /**
     * Keterangan singkat di bawah animasi, mis. "Memuat detail anime…".
     *
     * Sebelumnya penanda memuat hanya berupa gambar berputar tanpa penjelasan, sehingga pengguna
     * tidak tahu sedang menunggu apa. Sekarang teksnya menyatu dengan penandanya.
     */
    label: String? = null,
) {
    Column(
        modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(size), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                color = KyoraPrimary,
                strokeWidth = 2.5.dp,
                trackColor = KyoraBorder.copy(alpha = 0.30f),
                modifier = Modifier.size(size),
            )
            KyoraFaceAvatar(size = size - 12.dp)
        }
        if (!label.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                label,
                color = KyoraMutedForeground,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * Indikator memuat: potret maskot yang berdenyut sangat halus.
 *
 * Sengaja tanpa putaran atau lompatan — hanya skala 0,94–1,03 dan opasitas yang berayun pelan,
 * sehingga mata tidak tertarik ke arahnya saat menunggu.
 */
@Composable
fun KyoraFaceLoading(
    size: Dp = 34.dp,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "kyoraPulse")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = EaseInOut),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse",
    )

    KyoraMark(
        modifier
            .size(size)
            .graphicsLayer {
                val s = 0.94f + 0.09f * pulse
                scaleX = s
                scaleY = s
                alpha = 0.72f + 0.28f * pulse
            },
    )
}

/** Logo lengkap: potret maskot + tulisan "Kyora". */
@Composable
fun KyoraLogo(
    markSize: Dp = 38.dp,
    titleSize: Int = 19,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        KyoraFaceAvatar(size = markSize)
        Spacer(Modifier.width(10.dp))
        Column {
            Text(
                "Kyora",
                color = KyoraForeground,
                fontSize = titleSize.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = (-0.4).sp,
            )
            if (subtitle != null) {
                Text(subtitle, color = KyoraMutedForeground, fontSize = 10.5.sp)
            }
        }
    }
}
