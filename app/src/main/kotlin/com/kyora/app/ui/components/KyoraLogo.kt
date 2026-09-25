package com.kyora.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground

/**
 * Wajah Kyora — tanda aplikasi bergaya "blockhead".
 *
 * Kotak gelap dengan wajah terang berponi bergelombang, satu mata bulat, dan satu mata yang
 * **berkedip**. Gaya ini dipakai seragam di tiga tempat supaya identitasnya konsisten:
 *
 *   1. ikon peluncur (`res/drawable/ic_launcher_foreground.xml` dan PNG `mipmap-*`),
 *   2. layar splash (dengan animasi masuk + kedip),
 *   3. indikator memuat di seluruh layar.
 *
 * Semua koordinat memakai kanvas **108 unit** — sama persis dengan berkas ikon, jadi bentuk di
 * dalam aplikasi tidak mungkin berbeda dari ikonnya.
 */
private const val GRID = 108f

/** Warna: rambut/latar gelap, wajah terang — sama dengan ikon. */
private val HairColor = Color(0xFF0B0D10)
private val FaceColor = Color(0xFFF4F6F7)

private const val EYE_LEFT_X = 36f
private const val EYE_Y = 66f
private const val EYE_R = 5f
private const val WINK_X0 = 56f
private const val WINK_X1 = 76f
private const val MOUTH_X0 = 44f
private const val MOUTH_X1 = 59f
private const val MOUTH_Y = 79f
private const val MOUTH_DIP = 86f

/**
 * Gambar wajah pada sebuah [DrawScope].
 *
 * @param wink 0 = mata kanan bulat penuh (seperti mata kiri), 1 = garis mendatar penuh.
 *             Nilai di antaranya menghasilkan gerakan kedip yang halus.
 * @param x,y,side kotak tujuan di dalam DrawScope.
 */
private fun DrawScope.drawKyoraFace(
    x: Float,
    y: Float,
    side: Float,
    wink: Float,
) {
    val u = side / GRID

    fun px(v: Float) = x + v * u
    fun py(v: Float) = y + v * u

    // ── wajah: tepi atas bergelombang (poni), menutup sisi & dasar ──────────────────────────
    val face = Path().apply {
        moveTo(px(0f), py(32f))
        cubicTo(px(14f), py(54f), px(30f), py(54f), px(44f), py(40f))
        cubicTo(px(58f), py(26f), px(78f), py(46f), px(108f), py(32f))
        lineTo(px(108f), py(108f))
        lineTo(px(0f), py(108f))
        close()
    }
    drawPath(face, FaceColor)

    // ── mata kiri: bulatan ─────────────────────────────────────────────────────────────────
    drawCircle(HairColor, EYE_R * u, Offset(px(EYE_LEFT_X), py(EYE_Y)))

    // ── mata kanan: "kedip". Panjang 0 = bulatan sebesar mata kiri (lebar goresan 11 ≈ 2r),
    //    panjang penuh = garis mendatar. Jadi kedipannya berubah bentuk, bukan menghilang.
    val winkWidth = EYE_R * 2f
    val winkLen = (WINK_X1 - WINK_X0) * wink
    drawLine(
        color = HairColor,
        start = Offset(px(WINK_X0), py(EYE_Y)),
        end = Offset(px(WINK_X0 + winkLen), py(EYE_Y)),
        strokeWidth = winkWidth * u,
        cap = StrokeCap.Round,
    )

    // ── mulut: lengkung senyum pendek ──────────────────────────────────────────────────────
    val mouth = Path().apply {
        moveTo(px(MOUTH_X0), py(MOUTH_Y))
        quadraticBezierTo(px((MOUTH_X0 + MOUTH_X1) / 2f), py(MOUTH_DIP), px(MOUTH_X1), py(MOUTH_Y))
    }
    drawPath(mouth, HairColor, style = Stroke(width = 4f * u, cap = StrokeCap.Round))
}

/**
 * Tanda wajah statis: kotak gelap membulat + wajah.
 *
 * Dipakai di header beranda dan layar login. Kotaknya diberi garis tipis supaya tetap terbaca
 * di atas latar hitam aplikasi (kalau tidak, kotak gelapnya menyatu dengan latar).
 */
@Composable
fun KyoraFaceMark(
    size: Dp = 38.dp,
    modifier: Modifier = Modifier,
    wink: Float = 1f,
) {
    val shape = RoundedCornerShape(size * 0.24f)
    Canvas(
        modifier
            .size(size)
            .clip(shape)
            .border(1.dp, KyoraBorder.copy(alpha = 0.6f), shape)
    ) {
        val side = this.size.minDimension
        drawRoundRect(
            color = KyoraCard,
            size = Size(side, side),
            cornerRadius = CornerRadius(side * 0.24f, side * 0.24f),
        )
        drawKyoraFace(0f, 0f, side, wink)
    }
}

/**
 * Wajah beranimasi — dipakai untuk **indikator memuat** dan **layar splash**.
 *
 * Gerakannya sengaja tenang: mata kanan berkedip pelan lalu jeda, bukan berputar atau berdenyut
 * cepat. Kesannya "hidup" tanpa mengganggu.
 */
@Composable
fun KyoraFaceLoading(
    size: Dp = 28.dp,
    modifier: Modifier = Modifier,
    showCard: Boolean = true,
) {
    val transition = rememberInfiniteTransition(label = "kyoraFace")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "winkPhase",
    )

    // 0..0.18 kedip menutup, 0.18..0.30 membuka; sisanya diam dengan mata terbuka.
    val wink = when {
        phase < 0.18f -> phase / 0.18f
        phase < 0.30f -> 1f - (phase - 0.18f) / 0.12f
        else -> 0f
    }

    val shape = RoundedCornerShape(size * 0.24f)
    Canvas(modifier.size(size)) {
        val side = this.size.minDimension
        if (showCard) {
            drawRoundRect(
                color = KyoraCard,
                size = Size(side, side),
                cornerRadius = CornerRadius(side * 0.24f, side * 0.24f),
            )
            drawRoundRect(
                color = KyoraBorder.copy(alpha = 0.6f),
                size = Size(side, side),
                cornerRadius = CornerRadius(side * 0.24f, side * 0.24f),
                style = Stroke(width = 1.5f),
            )
        }
        drawKyoraFace(0f, 0f, side, wink)
    }
}

/** Logo lengkap: wajah + tulisan "Kyora". */
@Composable
fun KyoraLogo(
    markSize: Dp = 38.dp,
    titleSize: Int = 19,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        KyoraFaceMark(size = markSize)
        Spacer(Modifier.width(10.dp))
        androidx.compose.foundation.layout.Column {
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
