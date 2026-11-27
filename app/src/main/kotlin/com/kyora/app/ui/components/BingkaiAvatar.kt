package com.kyora.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * **Bingkai foto profil** — satu gaya utuh yang dipilih bebas. Tiap gaya sudah lengkap: cincin
 * gradien penuh, pendar, dan hiasannya sendiri. Khusus Developer dan admin (dijaga di server).
 */
enum class HiasanBingkai { POLOS, GANDA, PUTUS, MUTIARA, SINAR, KOMET, ORBIT, DENYUT, KELOPAK, LIDAH, BINTANG, MAHKOTA, GERIGI, GELOMBANG, SAYAP, HATI }

enum class GayaBingkaiAvatar(
    val id: String,
    val nama: String,
    val hiasan: HiasanBingkai,
    warnaHex: LongArray,
) {
    MAHKOTA("mahkota", "Raja", HiasanBingkai.MAHKOTA, longArrayOf(0xFFFFE08A, 0xFFF59E0B, 0xFFB45309)),
    SAYAP("sayap", "Sayap", HiasanBingkai.SAYAP, longArrayOf(0xFFE0F2FE, 0xFF38BDF8, 0xFF6366F1)),
    PELANGI("pelangi", "Pelangi", HiasanBingkai.POLOS, longArrayOf(0xFFEF4444, 0xFFF59E0B, 0xFF22C55E, 0xFF06B6D4, 0xFF8B5CF6, 0xFFEC4899)),
    GALAKSI("galaksi", "Galaksi", HiasanBingkai.BINTANG, longArrayOf(0xFF312E81, 0xFF8B5CF6, 0xFFEC4899)),
    NYALA("nyala", "Nyala", HiasanBingkai.LIDAH, longArrayOf(0xFFFDE047, 0xFFF97316, 0xFFDC2626)),
    APIBIRU("apibiru", "Api Biru", HiasanBingkai.LIDAH, longArrayOf(0xFFA5F3FC, 0xFF0EA5E9, 0xFF4338CA)),
    SAKURA("sakura", "Sakura", HiasanBingkai.KELOPAK, longArrayOf(0xFFFBCFE8, 0xFFF472B6, 0xFFDB2777)),
    TERATAI("teratai", "Teratai", HiasanBingkai.KELOPAK, longArrayOf(0xFFA7F3D0, 0xFF14B8A6, 0xFF6366F1)),
    CINTA("cinta", "Cinta", HiasanBingkai.HATI, longArrayOf(0xFFFDA4AF, 0xFFF43F5E, 0xFFBE123C)),
    AURORA("aurora", "Aurora", HiasanBingkai.GELOMBANG, longArrayOf(0xFF22D3EE, 0xFF8B5CF6, 0xFF34D399)),
    OMBAK("ombak", "Ombak", HiasanBingkai.GELOMBANG, longArrayOf(0xFFBAE6FD, 0xFF0EA5E9, 0xFF1D4ED8)),
    NEON("neon", "Neon", HiasanBingkai.GANDA, longArrayOf(0xFFF000B8, 0xFF00E5FF)),
    CINCIN("ring", "Cincin", HiasanBingkai.GANDA, longArrayOf(0xFF60A5FA, 0xFF2563EB)),
    EMAS("emas", "Emas", HiasanBingkai.MUTIARA, longArrayOf(0xFFFFF1B8, 0xFFFBBF24, 0xFFB45309)),
    PERAK("perak", "Perak", HiasanBingkai.MUTIARA, longArrayOf(0xFFF8FAFC, 0xFF94A3B8, 0xFF475569)),
    KILAU("kilau", "Kilau", HiasanBingkai.SINAR, longArrayOf(0xFFFFFFFF, 0xFFC4B5FD, 0xFF7C3AED)),
    SURYA("surya", "Surya", HiasanBingkai.SINAR, longArrayOf(0xFFFEF08A, 0xFFFB923C, 0xFFEF4444)),
    KOMET("komet", "Komet", HiasanBingkai.KOMET, longArrayOf(0xFF67E8F9, 0xFF3B82F6, 0xFF7C3AED)),
    GRADIEN("gradien", "Pusaran", HiasanBingkai.KOMET, longArrayOf(0xFFF472B6, 0xFFF97316, 0xFF8B5CF6)),
    ORBIT("orbit", "Orbit", HiasanBingkai.ORBIT, longArrayOf(0xFF8B5CF6, 0xFF22D3EE)),
    ATOM("atom", "Atom", HiasanBingkai.ORBIT, longArrayOf(0xFFBEF264, 0xFF10B981)),
    DENYUT("denyut", "Denyut", HiasanBingkai.DENYUT, longArrayOf(0xFF34D399, 0xFF14B8A6)),
    GLOW("glow", "Glow", HiasanBingkai.DENYUT, longArrayOf(0xFFC084FC, 0xFF6366F1)),
    ES("es", "Es", HiasanBingkai.GERIGI, longArrayOf(0xFFF0F9FF, 0xFF7DD3FC, 0xFF2563EB)),
    DURI("duri", "Duri", HiasanBingkai.GERIGI, longArrayOf(0xFFFCA5A5, 0xFFDC2626, 0xFF450A0A)),
    SEGMEN("segmen", "Cyber", HiasanBingkai.PUTUS, longArrayOf(0xFF22D3EE, 0xFF6366F1, 0xFFE879F9)),
    TOKSIK("toksik", "Toksik", HiasanBingkai.PUTUS, longArrayOf(0xFFECFCCB, 0xFF84CC16, 0xFF15803D));

    val warna: List<Color> = warnaHex.map { Color(it) }
}

/** Ukuran kotak bingkai dibanding foto; ruang lebihnya dipakai hiasan. */
private const val FAKTOR_BINGKAI = 1.3f

/**
 * Bingkai dari kode tersimpan. Data lama bisa berisi beberapa id dipisah koma — hanya yang
 * pertama dikenal yang dipakai.
 */
fun bingkaiAvatarAktif(kode: String?): GayaBingkaiAvatar? =
    (kode ?: "").lowercase().split(",")
        .firstNotNullOfOrNull { id -> GayaBingkaiAvatar.entries.firstOrNull { it.id == id.trim() } }

/** Menggambar satu bingkai. [r] = radius foto, [fase] berjalan 0..1 berulang. */
private fun DrawScope.gambarBingkai(g: GayaBingkaiAvatar, r: Float, fase: Float) {
    val c = center
    val warna = g.warna
    val sapuan = Brush.sweepGradient(warna + warna.first(), c)
    val putar = fase * 360f
    val napas = (sin(fase * 4f * PI.toFloat()) + 1f) / 2f
    val tebal = r * 0.10f
    val rc = r + tebal * 0.55f

    fun titik(derajat: Float, radius: Float): Offset {
        val a = derajat * PI.toFloat() / 180f
        return Offset(c.x + radius * cos(a), c.y + radius * sin(a))
    }

    fun bentuk(p: List<Offset>): Path = Path().apply {
        moveTo(p[0].x, p[0].y)
        for (i in 1 until p.size) lineTo(p[i].x, p[i].y)
        close()
    }

    // Pendar luar dan cincin utama — ada di semua gaya.
    drawCircle(sapuan, rc + tebal * 0.5f, c, alpha = 0.16f + 0.16f * napas, style = Stroke(tebal * 1.8f))
    if (g.hiasan != HiasanBingkai.PUTUS) {
        rotate(putar, c) { drawCircle(sapuan, rc, c, style = Stroke(tebal)) }
    }

    when (g.hiasan) {
        HiasanBingkai.POLOS -> {
            drawCircle(Color.White.copy(alpha = 0.7f), r + tebal * 0.12f, c, style = Stroke(tebal * 0.22f))
            rotate(-putar * 2f, c) { drawCircle(Color.White, tebal * 0.55f, titik(0f, rc)) }
        }
        HiasanBingkai.GANDA ->
            rotate(-putar, c) { drawCircle(sapuan, r * 1.24f, c, style = Stroke(tebal * 0.4f)) }
        HiasanBingkai.PUTUS -> {
            val keliling = 2f * PI.toFloat() * rc
            rotate(putar, c) {
                drawCircle(
                    sapuan, rc, c,
                    style = Stroke(tebal * 1.2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(keliling / 9f, keliling / 36f))),
                )
            }
            val luar = 2f * PI.toFloat() * r * 1.24f
            rotate(-putar * 2f, c) {
                drawCircle(
                    sapuan, r * 1.24f, c,
                    style = Stroke(tebal * 0.4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(luar / 24f, luar / 24f))),
                )
            }
        }
        HiasanBingkai.MUTIARA -> rotate(putar * 0.5f, c) {
            repeat(12) { i ->
                val p = titik(i * 30f, r * 1.2f)
                drawCircle(warna[1], tebal * 0.48f, p)
                drawCircle(Color.White.copy(alpha = if (i % 2 == 0) napas else 1f - napas), tebal * 0.24f, p)
            }
        }
        HiasanBingkai.SINAR -> rotate(putar, c) {
            repeat(16) { i ->
                val panjang = if (i % 2 == 0) 1.28f else 1.19f
                drawLine(warna[i % warna.size], titik(i * 22.5f, rc), titik(i * 22.5f, r * panjang), tebal * 0.45f, StrokeCap.Round)
            }
        }
        HiasanBingkai.KOMET -> repeat(2) { k ->
            rotate(putar * 2f + k * 180f, c) {
                repeat(10) { i ->
                    drawCircle(
                        warna[k % warna.size].copy(alpha = 1f - i * 0.09f),
                        tebal * (0.8f - i * 0.055f),
                        titik(-i * 9f, r * 1.18f),
                    )
                }
                drawCircle(Color.White, tebal * 0.4f, titik(0f, r * 1.18f))
            }
        }
        HiasanBingkai.ORBIT -> repeat(3) { i ->
            rotate(i * 60f, c) {
                if (i < 2) {
                    drawOval(
                        warna[i % warna.size].copy(alpha = 0.65f),
                        Offset(c.x - r * 1.27f, c.y - r * 1.05f),
                        Size(r * 2.54f, r * 2.1f),
                        style = Stroke(tebal * 0.25f),
                    )
                }
            }
            rotate(putar * (i + 1), c) { drawCircle(warna[i % warna.size], tebal * 0.6f, titik(i * 120f, r * 1.2f)) }
        }
        HiasanBingkai.DENYUT -> repeat(2) { i ->
            val f = (fase * 3f + i * 0.5f) % 1f
            drawCircle(warna[i], rc + r * 0.22f * f, c, alpha = 1f - f, style = Stroke(tebal * 0.6f))
        }
        HiasanBingkai.KELOPAK -> rotate(putar * 0.6f, c) {
            repeat(8) { i ->
                rotate(i * 45f, c) {
                    val ukuran = Size(tebal * 1.5f, tebal * 2.4f)
                    drawOval(warna[i % 2 + 0], Offset(c.x - ukuran.width / 2f, c.y - r * 1.29f), ukuran)
                    drawCircle(Color.White.copy(alpha = 0.8f), tebal * 0.25f, Offset(c.x, c.y - r * 1.17f))
                }
            }
        }
        HiasanBingkai.LIDAH -> repeat(14) { i ->
            val sudut = i * (360f / 14f) + putar * 0.5f
            val tinggi = 1.16f + 0.13f * ((sin(fase * 12f * PI.toFloat() + i * 2.1f) + 1f) / 2f)
            drawPath(
                bentuk(listOf(titik(sudut - 11f, rc), titik(sudut + 7f, r * tinggi), titik(sudut + 11f, rc))),
                warna[i % warna.size],
            )
        }
        HiasanBingkai.BINTANG -> repeat(7) { i ->
            val p = titik(i * (360f / 7f) + putar, r * 1.19f)
            val s = tebal * (0.5f + 0.7f * ((sin(fase * 8f * PI.toFloat() + i * 1.7f) + 1f) / 2f))
            drawPath(
                bentuk(listOf(
                    Offset(p.x, p.y - s), Offset(p.x + s * 0.25f, p.y - s * 0.25f), Offset(p.x + s, p.y),
                    Offset(p.x + s * 0.25f, p.y + s * 0.25f), Offset(p.x, p.y + s), Offset(p.x - s * 0.25f, p.y + s * 0.25f),
                    Offset(p.x - s, p.y), Offset(p.x - s * 0.25f, p.y - s * 0.25f),
                )),
                Color.White,
            )
        }
        HiasanBingkai.MAHKOTA -> {
            val y = c.y - r * 0.98f
            val l = r * 0.46f
            val mahkota = bentuk(listOf(
                Offset(c.x - l, y), Offset(c.x - l * 1.15f, y - r * 0.30f), Offset(c.x - l * 0.45f, y - r * 0.14f),
                Offset(c.x, y - r * 0.32f), Offset(c.x + l * 0.45f, y - r * 0.14f), Offset(c.x + l * 1.15f, y - r * 0.30f),
                Offset(c.x + l, y),
            ))
            drawPath(mahkota, Brush.verticalGradient(warna, y - r * 0.32f, y))
            drawPath(mahkota, Color.White.copy(alpha = 0.8f), style = Stroke(tebal * 0.2f))
            drawCircle(Color(0xFFEF4444), tebal * 0.4f, Offset(c.x, y - r * 0.08f))
            repeat(5) { i -> drawCircle(Color.White.copy(alpha = 0.4f + 0.6f * napas), tebal * 0.3f, titik(50f + i * 20f, r * 1.2f)) }
        }
        HiasanBingkai.GERIGI -> rotate(-putar * 0.5f, c) {
            repeat(18) { i ->
                val sudut = i * 20f
                val ujung = if (i % 2 == 0) 1.29f else 1.19f
                drawPath(
                    bentuk(listOf(titik(sudut - 7f, rc), titik(sudut, r * ujung), titik(sudut + 7f, rc))),
                    warna[i % warna.size],
                )
            }
        }
        HiasanBingkai.GELOMBANG -> repeat(2) { k ->
            val jalur = Path()
            for (d in 0..360 step 4) {
                val a = d * PI.toFloat() / 180f
                val rr = r * (1.18f + 0.07f * sin(a * 8f + fase * 2f * PI.toFloat() * (if (k == 0) 3f else -3f)))
                val p = titik(d.toFloat(), rr)
                if (d == 0) jalur.moveTo(p.x, p.y) else jalur.lineTo(p.x, p.y)
            }
            jalur.close()
            drawPath(jalur, sapuan, alpha = if (k == 0) 0.95f else 0.5f, style = Stroke(tebal * 0.35f))
        }
        HiasanBingkai.SAYAP -> for (sisi in listOf(-1f, 1f)) {
            repeat(4) { i ->
                val dasar = if (sisi > 0) 0f else 180f
                val a = dasar - sisi * (42f - i * 24f)
                val panjang = 1.30f - i * 0.04f + 0.01f * napas
                drawPath(
                    bentuk(listOf(titik(a - sisi * 10f, rc), titik(a - sisi * 16f, r * panjang), titik(a + sisi * 12f, rc))),
                    warna[i % warna.size],
                )
            }
        }
        HiasanBingkai.HATI -> repeat(5) { i ->
            val p = titik(i * 72f + putar * 0.6f, r * 1.18f)
            val s = tebal * (0.75f + 0.25f * napas)
            val hati = Path().apply {
                moveTo(p.x, p.y + s)
                cubicTo(p.x - s * 1.7f, p.y - s * 0.2f, p.x - s * 0.6f, p.y - s * 1.3f, p.x, p.y - s * 0.35f)
                cubicTo(p.x + s * 0.6f, p.y - s * 1.3f, p.x + s * 1.7f, p.y - s * 0.2f, p.x, p.y + s)
                close()
            }
            drawPath(hati, warna[i % warna.size])
        }
    }
}

/** Foto profil dengan bingkai. Hiasannya digambar di luar foto, jadi wajah tidak tertutup. */
@Composable
fun BingkaiAvatar(
    frameStyle: String?,
    size: Dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val gaya = remember(frameStyle) { bingkaiAvatarAktif(frameStyle) }
    if (gaya == null) {
        Box(modifier.size(size), contentAlignment = Alignment.Center) { content() }
        return
    }
    val transisi = rememberInfiniteTransition(label = "bingkaiAvatar")
    val fase = transisi.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(6000, easing = LinearEasing)),
        label = "faseBingkai",
    )
    Box(modifier.size(size * FAKTOR_BINGKAI), contentAlignment = Alignment.Center) {
        Box(Modifier.size(size), contentAlignment = Alignment.Center) { content() }
        Canvas(Modifier.matchParentSize()) {
            gambarBingkai(gaya, this.size.minDimension / 2f / FAKTOR_BINGKAI, fase.value)
        }
    }
}
