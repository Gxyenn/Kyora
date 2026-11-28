package com.kyora.app.ui.components

import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * **Bingkai foto profil** — satu hiasan beranimasi yang utuh di sekeliling foto bundar.
 *
 * Fitur ini **khusus Developer dan admin** (dijaga di server lewat `/profile/avatar-frame`).
 * Hanya **satu** bingkai yang dipakai; tiap gaya sudah lengkap (cincin gradien + ornamennya).
 * Nilai lama berupa daftar dipisah koma tetap dibaca: yang pertama dikenali yang dipakai.
 */
enum class MotifBingkai {
    POLOS, HALO, BINTANG, SEGMEN, MAHKOTA, DURI, BUNGA, API, ORBIT, DENYUT, CYBER, PERMATA,
    SAYAP, TANDUK, KUCING, HATI, DAUN, PETIR, GELEMBUNG, KAISAR,
}

enum class GayaBingkaiAvatar(
    val id: String,
    val nama: String,
    val motif: MotifBingkai,
    val warna: List<Color>,
) {
    CINCIN("ring", "Royal", MotifBingkai.POLOS, listOf(Color(0xFF60A5FA), Color(0xFF2563EB), Color(0xFFA5B4FC))),
    GLOW("glow", "Plasma", MotifBingkai.HALO, listOf(Color(0xFF22D3EE), Color(0xFF818CF8), Color(0xFFE879F9))),
    AURORA("aurora", "Aurora", MotifBingkai.BINTANG, listOf(Color(0xFF22D3EE), Color(0xFFA78BFA), Color(0xFF34D399))),
    NEON("neon", "Neon", MotifBingkai.SEGMEN, listOf(Color(0xFFF472B6), Color(0xFF22D3EE), Color(0xFFA3E635))),
    EMAS("emas", "Mahkota", MotifBingkai.MAHKOTA, listOf(Color(0xFFFDE68A), Color(0xFFF59E0B), Color(0xFFB45309))),
    ES("es", "Kristal Es", MotifBingkai.DURI, listOf(Color(0xFFE0F2FE), Color(0xFF38BDF8), Color(0xFF6366F1))),
    SAKURA("sakura", "Sakura", MotifBingkai.BUNGA, listOf(Color(0xFFFBCFE8), Color(0xFFF472B6), Color(0xFFFDA4AF))),
    NYALA("nyala", "Api", MotifBingkai.API, listOf(Color(0xFFFDE047), Color(0xFFF97316), Color(0xFFDC2626))),
    KILAU("kilau", "Bintang", MotifBingkai.BINTANG, listOf(Color(0xFFFEF9C3), Color(0xFFC4B5FD), Color(0xFF60A5FA))),
    ORBIT("orbit", "Galaksi", MotifBingkai.ORBIT, listOf(Color(0xFF818CF8), Color(0xFF312E81), Color(0xFF22D3EE))),
    GRADIEN("gradien", "Pelangi", MotifBingkai.POLOS, listOf(Color(0xFFF87171), Color(0xFFFBBF24), Color(0xFF34D399), Color(0xFF38BDF8), Color(0xFFA78BFA))),
    DENYUT("denyut", "Pulsar", MotifBingkai.DENYUT, listOf(Color(0xFF2DD4BF), Color(0xFF34D399), Color(0xFFBEF264))),
    SEGMEN("segmen", "Cyber", MotifBingkai.CYBER, listOf(Color(0xFF38BDF8), Color(0xFF6366F1), Color(0xFF22D3EE))),
    PERAK("perak", "Permata", MotifBingkai.PERMATA, listOf(Color(0xFFF8FAFC), Color(0xFF94A3B8), Color(0xFF67E8F9))),
    MALAIKAT("malaikat", "Malaikat", MotifBingkai.SAYAP, listOf(Color(0xFFFFFFFF), Color(0xFFBAE6FD), Color(0xFFFDE68A))),
    IBLIS("iblis", "Iblis", MotifBingkai.TANDUK, listOf(Color(0xFFF87171), Color(0xFF991B1B), Color(0xFFF97316))),
    NAGA("naga", "Naga", MotifBingkai.SAYAP, listOf(Color(0xFFFCA5A5), Color(0xFFDC2626), Color(0xFFFBBF24))),
    KUCING("kucing", "Kucing", MotifBingkai.KUCING, listOf(Color(0xFFFDA4AF), Color(0xFFC084FC), Color(0xFFF9A8D4))),
    CINTA("cinta", "Cinta", MotifBingkai.HATI, listOf(Color(0xFFFB7185), Color(0xFFE11D48), Color(0xFFF9A8D4))),
    DAUN("daun", "Laurel", MotifBingkai.DAUN, listOf(Color(0xFFBBF7D0), Color(0xFF22C55E), Color(0xFFFDE047))),
    PETIR("petir", "Petir", MotifBingkai.PETIR, listOf(Color(0xFFFEF08A), Color(0xFF38BDF8), Color(0xFF4F46E5))),
    SAMUDRA("samudra", "Samudra", MotifBingkai.GELEMBUNG, listOf(Color(0xFFA5F3FC), Color(0xFF0EA5E9), Color(0xFF1D4ED8))),
    KAISAR("kaisar", "Kaisar", MotifBingkai.KAISAR, listOf(Color(0xFFFEF3C7), Color(0xFFFBBF24), Color(0xFF7C3AED))),
    VOID("void", "Void", MotifBingkai.DURI, listOf(Color(0xFFC084FC), Color(0xFF4C1D95), Color(0xFFF472B6))),
}

/** Perbandingan kotak bingkai terhadap foto; sisa ruangnya dipakai ornamen (mahkota, sayap). */
private const val FAKTOR_BINGKAI = 1.34f

/** Bingkai yang aktif dari sebuah kode tersimpan (`""`/tidak dikenal → tidak ada). */
fun bingkaiAvatarAktif(kode: String?): GayaBingkaiAvatar? =
    (kode ?: "").trim().lowercase()
        .split(",")
        .firstNotNullOfOrNull { id -> GayaBingkaiAvatar.entries.firstOrNull { it.id == id.trim() } }

/** Menggambar satu bingkai utuh. [r] adalah radius foto; semua ukuran diturunkan darinya. */
private fun DrawScope.gambarBingkai(
    gaya: GayaBingkaiAvatar,
    r: Float,
    putar: Float,
    denyut: Float,
) {
    val c = center
    val w = gaya.warna
    val a = w[0]
    val b = w[1]
    val d = w[2]
    val cincin = r * 1.07f
    val tebal = r * 0.11f

    /** Titik pada jarak [jarak]×r dari pusat; 0° = kanan, -90° = atas. */
    fun titik(derajat: Float, jarak: Float): Offset {
        val rad = derajat * PI.toFloat() / 180f
        return Offset(c.x + r * jarak * cos(rad), c.y + r * jarak * sin(rad))
    }

    fun bentuk(
        warnaIsi: Color,
        p1: Offset,
        p2: Offset,
        p3: Offset,
        p4: Offset? = null,
        p5: Offset? = null,
        p6: Offset? = null,
        p7: Offset? = null,
        p8: Offset? = null,
    ) {
        val path = Path()
        listOfNotNull(p1, p2, p3, p4, p5, p6, p7, p8).forEachIndexed { i, o -> if (i == 0) path.moveTo(o.x, o.y) else path.lineTo(o.x, o.y) }
        path.close()
        drawPath(path, warnaIsi)
    }

    /** Daun/kelopak/bulu/lidah api: dua lengkung dari pangkal ke ujung. */
    fun kelopak(dari: Offset, ke: Offset, lebar: Float, warnaIsi: Color) {
        val tengah = Offset((dari.x + ke.x) / 2f, (dari.y + ke.y) / 2f)
        val panjang = hypot(ke.x - dari.x, ke.y - dari.y).coerceAtLeast(1f)
        val n = Offset(-(ke.y - dari.y) / panjang * lebar, (ke.x - dari.x) / panjang * lebar)
        val path = Path()
        path.moveTo(dari.x, dari.y)
        path.quadraticBezierTo(tengah.x + n.x, tengah.y + n.y, ke.x, ke.y)
        path.quadraticBezierTo(tengah.x - n.x, tengah.y - n.y, dari.x, dari.y)
        path.close()
        drawPath(path, warnaIsi)
    }

    /** Kerlip empat sudut. */
    fun kerlip(p: Offset, besar: Float, warnaIsi: Color) {
        kelopak(Offset(p.x - besar, p.y), Offset(p.x + besar, p.y), besar * 0.36f, warnaIsi)
        kelopak(Offset(p.x, p.y - besar), Offset(p.x, p.y + besar), besar * 0.36f, warnaIsi)
    }

    fun mahkota(isi: Color, permata: Color) {
        bentuk(
            isi,
            titik(-122f, 1.05f), titik(-120f, 1.30f), titik(-103f, 1.17f), titik(-90f, 1.34f),
            titik(-77f, 1.17f), titik(-60f, 1.30f), titik(-58f, 1.05f), titik(-90f, 1.08f),
        )
        drawCircle(permata, r * 0.055f, titik(-90f, 1.17f))
    }

    // Ornamen di belakang cincin.
    when (gaya.motif) {
        MotifBingkai.SAYAP -> listOf(-1f, 1f).forEach { sisi ->
            repeat(4) { i ->
                val sudut = -38f + i * 22f + (denyut - 0.5f) * 6f
                val s = if (sisi > 0) sudut else 180f - sudut
                kelopak(titik(s + sisi * 14f, 0.98f), titik(s, 1.34f - i * 0.04f), r * 0.13f, w[i % 3])
            }
        }
        MotifBingkai.API -> repeat(12) { i ->
            val s = i * 30f + putar * 0.5f
            val tinggi = if (i % 2 == 0) 1.22f + 0.11f * denyut else 1.32f - 0.12f * denyut
            kelopak(titik(s - 12f, 1.02f), titik(s + 8f, tinggi), r * 0.12f, w[i % 3].copy(alpha = 0.92f))
        }
        MotifBingkai.DURI -> repeat(10) { i ->
            val s = i * 36f + putar * 0.35f
            val ujung = if (i % 2 == 0) 1.33f else 1.23f
            bentuk(w[i % 2], titik(s - 8f, 1.07f), titik(s, ujung), titik(s + 8f, 1.07f))
        }
        MotifBingkai.KUCING -> listOf(-128f, -52f).forEach { s ->
            bentuk(a, titik(s - 20f, 1.03f), titik(s, 1.34f), titik(s + 20f, 1.03f))
            bentuk(b, titik(s - 10f, 1.07f), titik(s, 1.24f), titik(s + 10f, 1.07f))
        }
        MotifBingkai.TANDUK -> listOf(-1f, 1f).forEach { sisi ->
            kelopak(titik(-90f + sisi * 38f, 1.0f), titik(-90f + sisi * 22f, 1.34f), r * 0.16f, a)
            kelopak(titik(-90f + sisi * 38f, 1.0f), titik(-90f + sisi * 24f, 1.27f), r * 0.07f, b)
        }
        else -> Unit
    }

    // Pendar + cincin gradien berputar + garis kilap: dasar yang sama untuk semua gaya.
    drawCircle(a.copy(alpha = 0.14f + 0.20f * denyut), cincin, c, style = Stroke(tebal * 2.1f))
    rotate(putar, c) {
        drawCircle(Brush.sweepGradient(w + w.first(), c), cincin, c, style = Stroke(tebal))
    }
    drawCircle(Color.White.copy(alpha = 0.55f), r * 1.015f, c, style = Stroke(r * 0.018f))

    // Ornamen di depan cincin.
    when (gaya.motif) {
        MotifBingkai.POLOS -> {
            drawCircle(d.copy(alpha = 0.75f), r * 1.21f, c, style = Stroke(r * 0.025f))
            rotate(putar * 1.5f, c) { kerlip(titik(-45f, 1.21f), r * 0.11f, Color.White) }
        }
        MotifBingkai.HALO -> {
            drawCircle(b.copy(alpha = 0.55f * denyut), r * 1.19f, c, style = Stroke(r * 0.07f))
            drawCircle(d.copy(alpha = 0.40f * (1f - denyut) + 0.15f), r * 1.28f, c, style = Stroke(r * 0.03f))
        }
        MotifBingkai.BINTANG -> rotate(putar * 0.6f, c) {
            repeat(6) { i ->
                val skala = if (i % 2 == 0) 0.07f + 0.07f * denyut else 0.14f - 0.07f * denyut
                kerlip(titik(i * 60f, 1.18f), r * skala, w[i % 3])
            }
        }
        MotifBingkai.SEGMEN -> rotate(-putar, c) {
            repeat(6) { i ->
                drawArc(
                    w[i % 3], i * 60f, 34f, false,
                    topLeft = Offset(c.x - r * 1.23f, c.y - r * 1.23f),
                    size = Size(r * 2.46f, r * 2.46f),
                    style = Stroke(r * 0.07f, cap = StrokeCap.Round),
                )
            }
        }
        MotifBingkai.MAHKOTA -> {
            mahkota(b, Color.White)
            listOf(35f, 90f, 145f).forEach { drawCircle(a, r * 0.055f, titik(it, 1.20f)) }
        }
        MotifBingkai.KAISAR -> {
            mahkota(b, d)
            listOf(-1f, 1f).forEach { sisi ->
                repeat(5) { i ->
                    val s = 90f - sisi * (18f + i * 22f)
                    kelopak(titik(s, 1.09f), titik(s - sisi * 17f, 1.30f), r * 0.08f, b)
                }
            }
            kerlip(titik(90f, 1.17f), r * (0.12f + 0.05f * denyut), a)
        }
        MotifBingkai.BUNGA -> listOf(-140f, -112f, 40f).forEachIndexed { k, s ->
            val pusat = titik(s, 1.12f)
            val besar = r * (if (k == 1) 0.13f else 0.19f)
            repeat(5) { i ->
                val rad = (i * 72f + putar) * PI.toFloat() / 180f
                kelopak(pusat, Offset(pusat.x + besar * cos(rad), pusat.y + besar * sin(rad)), besar * 0.55f, w[k % 2])
            }
            drawCircle(Color(0xFFFEF08A), besar * 0.24f, pusat)
        }
        MotifBingkai.ORBIT -> {
            listOf(0f, 180f).forEachIndexed { k, mulai ->
                repeat(6) { i ->
                    val s = putar * 2f + mulai - i * 9f
                    drawCircle(w[k * 2].copy(alpha = 1f - i * 0.16f), r * (0.085f - i * 0.011f), titik(s, 1.22f))
                }
            }
        }
        MotifBingkai.DENYUT -> {
            repeat(2) { i ->
                val t = ((putar / 180f) + i * 0.5f) % 1f
                drawCircle(w[i].copy(alpha = 0.8f * (1f - t)), r * (1.07f + 0.25f * t), c, style = Stroke(r * 0.05f))
            }
        }
        MotifBingkai.CYBER -> {
            rotate(putar * 0.5f, c) {
                repeat(4) { i ->
                    val s = i * 90f
                    drawLine(a, titik(s - 22f, 1.22f), titik(s, 1.31f), r * 0.045f)
                    drawLine(a, titik(s, 1.31f), titik(s + 22f, 1.22f), r * 0.045f)
                    drawCircle(Color.White, r * 0.04f, titik(s + 45f, 1.22f))
                }
            }
        }
        MotifBingkai.PERMATA -> repeat(4) { i ->
            val s = i * 90f - 90f
            val besar = if (i == 0) 1.33f else 1.27f
            bentuk(d, titik(s, 0.97f), titik(s - 9f, 1.12f), titik(s, besar), titik(s + 9f, 1.12f))
            bentuk(Color.White.copy(alpha = 0.7f), titik(s, 0.97f), titik(s - 9f, 1.12f), titik(s, besar))
        }
        MotifBingkai.SAYAP -> kerlip(titik(-90f, 1.20f), r * (0.12f + 0.05f * denyut), Color.White)
        MotifBingkai.TANDUK -> bentuk(b, titik(80f, 1.10f), titik(90f, 1.32f), titik(100f, 1.10f))
        MotifBingkai.KUCING -> drawCircle(Color(0xFFFEF08A), r * 0.085f, titik(90f, 1.12f))
        MotifBingkai.HATI -> listOf(-135f, -45f, 90f).forEachIndexed { k, s ->
            val p = titik(s, 1.15f)
            val h = r * (0.12f + 0.025f * denyut)
            val isi = if (k == 2) a else d
            drawCircle(isi, h * 0.62f, Offset(p.x - h * 0.5f, p.y - h * 0.3f))
            drawCircle(isi, h * 0.62f, Offset(p.x + h * 0.5f, p.y - h * 0.3f))
            bentuk(isi, Offset(p.x - h * 1.08f, p.y - h * 0.08f), Offset(p.x + h * 1.08f, p.y - h * 0.08f), Offset(p.x, p.y + h * 1.1f))
        }
        MotifBingkai.DAUN -> {
            listOf(-1f, 1f).forEach { sisi ->
                repeat(6) { i ->
                    val s = 90f - sisi * (14f + i * 24f)
                    kelopak(titik(s, 1.08f), titik(s - sisi * 18f, 1.31f), r * 0.09f, w[i % 2])
                }
            }
            kerlip(titik(-90f, 1.18f), r * 0.13f, d)
        }
        MotifBingkai.PETIR -> rotate(putar * 0.8f, c) {
            repeat(3) { i ->
                val s = i * 120f
                bentuk(
                    a,
                    titik(s - 4f, 1.34f), titik(s - 14f, 1.12f), titik(s - 3f, 1.15f),
                    titik(s + 2f, 0.99f), titik(s + 11f, 1.20f), titik(s, 1.18f),
                )
            }
        }
        MotifBingkai.GELEMBUNG -> repeat(7) { i ->
            val s = i * 51f + putar * (if (i % 2 == 0) 0.4f else -0.3f)
            val besar = r * (0.05f + (i % 3) * 0.028f)
            val p = titik(s, 1.20f)
            drawCircle(w[i % 2].copy(alpha = 0.85f), besar, p)
            drawCircle(Color.White, besar * 0.28f, Offset(p.x - besar * 0.3f, p.y - besar * 0.3f))
        }
        MotifBingkai.API, MotifBingkai.DURI -> Unit
    }
}

/**
 * Foto profil dengan bingkai bergaya.
 *
 * Bingkai digambar **di luar** area foto, jadi wajah tidak tertutup. [animasi] dimatikan di
 * daftar pemilih supaya puluhan pratinjau tidak berjalan sekaligus.
 */
@Composable
fun BingkaiAvatar(
    frameStyle: String?,
    size: Dp,
    modifier: Modifier = Modifier,
    animasi: Boolean = true,
    content: @Composable () -> Unit,
) {
    val gaya = remember(frameStyle) { bingkaiAvatarAktif(frameStyle) }
    if (gaya == null) {
        Box(modifier.size(size), contentAlignment = Alignment.Center) { content() }
        return
    }
    var putar = 20f
    var denyut = 0.7f
    if (animasi) {
        val transisi = rememberInfiniteTransition(label = "bingkaiAvatar")
        val sudut by transisi.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(7000, easing = LinearEasing)),
            label = "putarBingkai",
        )
        val napas by transisi.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1500, easing = EaseInOutSine), RepeatMode.Reverse),
            label = "denyutBingkai",
        )
        putar = sudut
        denyut = napas
    }
    Box(modifier.size(size * FAKTOR_BINGKAI), contentAlignment = Alignment.Center) {
        Box(Modifier.size(size), contentAlignment = Alignment.Center) { content() }
        Canvas(Modifier.matchParentSize()) {
            val rFoto = this.size.minDimension / 2f / FAKTOR_BINGKAI
            gambarBingkai(gaya, rFoto, putar, denyut)
        }
    }
}
