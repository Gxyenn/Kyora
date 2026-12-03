package com.kyora.app.ui.components

import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

/**
 * Warna **aurora Developer Utama**: emas → violet → cyan → rose. Gradien ini berputar terus di
 * sekeliling bingkai dan dipakai juga oleh pendar lencananya, jadi bingkai dan badge terasa satu
 * pasangan.
 */
private val WARNA_DEV_UTAMA = listOf(
    Color(0xFFFBBF24), // emas
    Color(0xFF8B5CF6), // violet
    Color(0xFF22D3EE), // cyan
    Color(0xFFF43F5E), // rose
)

/**
 * **Bingkai besar beranimasi — khusus Developer Utama.**
 *
 * Bingkainya "hidup": gradien aurora berputar mengelilingi kartu, pendar tiga lapis berdenyut
 * mengikuti irama napas, dan kerlip kecil menyala bergantian di sudut-sudutnya. Konten di dalamnya
 * diberi jarak selebar [tebal] supaya bingkainya terlihat utuh, bukan terpotong.
 *
 * Hanya dipasang di kartu profil pemilik asli — admin dan Developer tambahan tidak mendapatkannya.
 */
@Composable
fun BingkaiDevUtama(
    modifier: Modifier = Modifier,
    radius: Dp = 24.dp,
    tebal: Dp = 3.dp,
    content: @Composable () -> Unit,
) {
    val transisi = rememberInfiniteTransition(label = "devUtama")
    val putar by transisi.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(5200, easing = LinearEasing)),
        label = "putarAurora",
    )
    val napas by transisi.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "napasBingkai",
    )
    val waktu = waktuLencana()

    Box(
        modifier.drawBehind {
            val t = tebal.toPx()
            val r = radius.toPx() - t / 2f
            val tepi = t / 2f
            val rect = Size(size.width - t, size.height - t)
            val dua = 2f * PI.toFloat()

            // Pendar tiga lapis yang bernapas — lapisan terluar paling tipis dan paling samar.
            listOf(3.2f to 0.10f, 2.0f to 0.20f, 1.0f to 0.36f).forEach { (kali, a) ->
                drawRoundRect(
                    brush = Brush.sweepGradient(WARNA_DEV_UTAMA + WARNA_DEV_UTAMA.first(), center),
                    topLeft = Offset(tepi, tepi),
                    size = rect,
                    cornerRadius = CornerRadius(r, r),
                    style = Stroke(t * kali),
                    alpha = a * napas,
                )
            }

            // Garis utama: aurora yang berputar tanpa henti di sekeliling kartu.
            rotate(putar, center) {
                drawRoundRect(
                    brush = Brush.sweepGradient(WARNA_DEV_UTAMA + WARNA_DEV_UTAMA.first(), center),
                    topLeft = Offset(tepi, tepi),
                    size = rect,
                    cornerRadius = CornerRadius(r, r),
                    style = Stroke(t),
                )
            }

            // Kerlip di empat titik — menyala bergantian sepanjang siklus.
            listOf(
                Offset(size.width * 0.12f, 0f),
                Offset(size.width * 0.88f, 0f),
                Offset(size.width * 0.30f, size.height),
                Offset(size.width * 0.72f, size.height),
            ).forEachIndexed { i, titik ->
                val nyala = sin(dua * (waktu.value * 5f + i / 4f)).coerceAtLeast(0f)
                kerlipLencana(titik, t * 0.9f * nyala)
            }
        },
    ) {
        Box(Modifier.padding(tebal)) { content() }
    }
}

/**
 * **Badge "DEVELOPER UTAMA"** — pita besar dengan aura emas yang berdenyut, khusus pemilik asli.
 *
 * Pita memakai gaya tetap (emas + gradien senja + bingkai glow) sehingga selalu terlihat mewah di
 * mana pun tampil, dan diberi pendar radial tambahan yang bernapas di belakangnya supaya tampak
 * lebih besar dari badge peran biasa.
 */
@Composable
fun LencanaDevUtama(
    modifier: Modifier = Modifier,
    /** Kode gaya dari Pengaturan Profil — boleh memakai tema/bingkai eksklusif Developer Utama. */
    gaya: String = "",
    fontSize: Float = 10.5f,
) {
    val transisi = rememberInfiniteTransition(label = "devUtamaBadge")
    val napas by transisi.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(tween(1300, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "napasBadge",
    )
    Box(modifier, contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .matchParentSize()
                .drawBehind {
                    drawCircle(
                        Brush.radialGradient(
                            listOf(
                                Color(0xFFFBBF24).copy(alpha = 0.40f * napas),
                                Color(0xFF8B5CF6).copy(alpha = 0.22f * napas),
                                Color.Transparent,
                            ),
                            center = center,
                            radius = size.maxDimension,
                        ),
                        radius = size.maxDimension,
                        center = center,
                    )
                },
        )
        TagDevBanner(
            style = gayaTagDev(gaya.ifBlank { "amber.pita.mahkota.aurora.glow" }),
            teks = "DEVELOPER UTAMA",
            fontSize = fontSize,
        )
    }
}
