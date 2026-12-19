package com.kyora.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kyora.app.data.HasilXp
import com.kyora.app.data.XpStore
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay

/**
 * Sepuluh tier level. Tiap tier punya judul, warna, **logo sendiri**, dan efek sendiri; logonya
 * baru berganti saat level menembus batas tier (lihat [XpStore.BATAS_TIER]): Stone 1–49,
 * Bronze 50–99, Silver 100–399, Gold 400–1499, Emerald 1500–5499, Sapphire 5500–9999,
 * Amethyst 10000–24999, Ruby Star 25000–74999, Celestial 75000–149999, Eternal 150000+.
 *
 * Makin tinggi tier, makin ramai efeknya: kilau → aura → sinar berputar → partikel mengorbit →
 * cincin planet → sayap, halo, dan cincin pelangi di Eternal.
 */
private class Tier(val nama: String, val warna: Color, val aksen: Color)

private val TIER = listOf(
    Tier("Stone", Color(0xFF9AA3B2), Color(0xFFD3D9E3)),
    Tier("Bronze", Color(0xFFE08A45), Color(0xFFFFC890)),
    Tier("Silver", Color(0xFFCBD5E6), Color(0xFFFFFFFF)),
    Tier("Gold", Color(0xFFFFC53D), Color(0xFFFFF0B0)),
    Tier("Emerald", Color(0xFF2FD27A), Color(0xFFB8FFD9)),
    Tier("Sapphire", Color(0xFF4FB8FF), Color(0xFFC4EAFF)),
    Tier("Amethyst", Color(0xFFB076FF), Color(0xFFE6D0FF)),
    Tier("Ruby Star", Color(0xFFFF4D6D), Color(0xFFFFB3C1)),
    Tier("Celestial", Color(0xFFFF9F43), Color(0xFFFFE0B0)),
    Tier("Eternal", Color(0xFFB794FF), Color(0xFFFF9AE0)),
)

private fun tier(level: Int) = TIER[XpStore.indeksTier(level)]

private const val TAU = 6.2832f

/* ------------------------------------------------------------------------ bantuan gambar ---- */

private fun DrawScope.at(r: Float, x: Float, y: Float) = Offset(center.x + r * x, center.y + r * y)

private fun DrawScope.titik(jari: Float, sudut: Float) =
    Offset(center.x + jari * cos(sudut), center.y + jari * sin(sudut))

private fun poli(o: List<Offset>): Path = Path().apply {
    o.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }
    close()
}

private fun bintangPath(c: Offset, jari: Float, ujung: Int, dalam: Float, geser: Float = 0f): Path = Path().apply {
    repeat(ujung * 2) { i ->
        val a = (i / (ujung * 2f) + geser) * TAU - 1.5708f
        val j = if (i % 2 == 0) jari else jari * dalam
        val x = c.x + j * cos(a)
        val y = c.y + j * sin(a)
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

/** Naik-turun halus 0..1; [fase] menggeser supaya beberapa kilau tidak berkedip bersamaan. */
private fun kedip(p: Float, fase: Float) = 0.5f + 0.5f * sin((p * 3f + fase) * TAU)

/** Kilau empat sudut yang berkedip. */
private fun DrawScope.kilau(c: Offset, jari: Float, warna: Color, kedip: Float) {
    val j = jari * (0.45f + 0.55f * kedip)
    drawPath(bintangPath(c, j, 4, 0.2f), warna.copy(alpha = 0.5f + 0.5f * kedip))
}

/** Pita cahaya miring yang melintasi [bentuk] sekali per putaran. [q] 0..1 = posisi pita. */
private fun DrawScope.kilatan(bentuk: Path, r: Float, q: Float, alpha: Float = 0.55f) {
    clipPath(bentuk) {
        val x = center.x + r * (-1.6f + 3.2f * q)
        val pita = Path().apply {
            moveTo(x - r * 0.12f, center.y - r)
            lineTo(x + r * 0.12f, center.y - r)
            lineTo(x - r * 0.28f, center.y + r)
            lineTo(x - r * 0.52f, center.y + r)
            close()
        }
        drawPath(pita, Color.White.copy(alpha = alpha))
    }
}

private fun gelap(c: Color, k: Float = 0.5f) = lerp(c, Color.Black, k)

/* ------------------------------------------------------------------------------ logo tier ---- */

/** Stone: batu bersisi, tanpa animasi. */
private fun DrawScope.gambarBatu(r: Float, t: Tier) {
    val badan = poli(listOf(
        at(r, -0.62f, 0.22f), at(r, -0.48f, -0.2f), at(r, -0.12f, -0.5f),
        at(r, 0.32f, -0.42f), at(r, 0.62f, -0.04f), at(r, 0.52f, 0.38f), at(r, 0.05f, 0.52f),
    ))
    drawPath(
        badan,
        Brush.linearGradient(listOf(t.aksen, t.warna, gelap(t.warna, 0.55f)), start = at(r, -0.5f, -0.5f), end = at(r, 0.5f, 0.55f)),
    )
    drawPath(poli(listOf(at(r, -0.48f, -0.2f), at(r, -0.12f, -0.5f), at(r, 0.05f, 0f))), Color.White.copy(alpha = 0.22f))
    drawPath(poli(listOf(at(r, 0.05f, 0f), at(r, 0.32f, -0.42f), at(r, 0.62f, -0.04f))), Color.White.copy(alpha = 0.1f))
    drawPath(poli(listOf(at(r, 0.05f, 0f), at(r, 0.52f, 0.38f), at(r, 0.05f, 0.52f))), Color.Black.copy(alpha = 0.22f))
    drawPath(badan, Color.White.copy(alpha = 0.35f), style = Stroke(r * 0.03f))
}

/** Satu batang logam (sisi atas + sisi depan). Dipakai Bronze, Silver, dan Gold. */
private fun DrawScope.batang(r: Float, dx: Float, dy: Float, s: Float, warna: Color, aksen: Color, q: Float) {
    fun k(x: Float, y: Float) = at(r, dx + s * x, dy + s * y)
    val atas = poli(listOf(k(-0.42f, -0.22f), k(0.42f, -0.22f), k(0.66f, 0.10f), k(-0.66f, 0.10f)))
    val depan = poli(listOf(k(-0.66f, 0.10f), k(0.66f, 0.10f), k(0.52f, 0.40f), k(-0.52f, 0.40f)))
    drawPath(depan, Brush.linearGradient(listOf(warna, gelap(warna)), start = k(0f, 0.10f), end = k(0f, 0.40f)))
    drawPath(atas, Brush.linearGradient(listOf(aksen, warna), start = k(0f, -0.22f), end = k(0f, 0.10f)))
    drawLine(Color.White.copy(alpha = 0.7f), k(-0.66f, 0.10f), k(0.66f, 0.10f), r * 0.02f)
    drawPath(atas, Color.White.copy(alpha = 0.4f), style = Stroke(r * 0.02f))
    drawPath(depan, Color.Black.copy(alpha = 0.2f), style = Stroke(r * 0.02f))
    kilatan(atas, r, q)
    kilatan(depan, r, q)
}

/** Bronze: satu batang perunggu dengan kilatan lewat. */
private fun DrawScope.gambarBronze(r: Float, t: Tier, q: Float) {
    batang(r, 0f, -0.09f, 1f, t.warna, t.aksen, q)
}

/** Silver: batang perak, lebih terang, dengan satu kilau. */
private fun DrawScope.gambarSilver(r: Float, t: Tier, p: Float, q: Float) {
    batang(r, 0f, -0.09f, 1f, t.warna, t.aksen, q)
    kilau(at(r, 0.62f, -0.5f), r * 0.26f, Color.White, kedip(p, 0f))
}

/** Gold: tumpukan tiga batang emas dengan kilau di sekelilingnya. */
private fun DrawScope.gambarGold(r: Float, t: Tier, p: Float, q: Float) {
    batang(r, -0.37f, 0.30f, 0.55f, t.warna, t.aksen, q)
    batang(r, 0.37f, 0.30f, 0.55f, t.warna, t.aksen, q)
    batang(r, 0f, -0.06f, 0.55f, t.warna, t.aksen, q)
    kilau(at(r, -0.62f, -0.5f), r * 0.24f, Color.White, kedip(p, 0f))
    kilau(at(r, 0.66f, -0.34f), r * 0.2f, t.aksen, kedip(p, 0.35f))
    kilau(at(r, 0.1f, -0.72f), r * 0.16f, Color.White, kedip(p, 0.7f))
}

/** Emerald: permata segi enam dengan sisi-sisi terang-gelap dan cahaya yang "bernapas". */
private fun DrawScope.gambarEmerald(r: Float, t: Tier, n: Float, q: Float) {
    val luar = (0 until 6).map { titik(r * 0.66f, (it / 6f) * TAU - 1.5708f) }
    val dalam = (0 until 6).map { titik(r * 0.34f, (it / 6f) * TAU - 1.5708f) }
    val badan = poli(luar)
    drawPath(badan, Brush.linearGradient(listOf(t.aksen, t.warna, gelap(t.warna, 0.55f)), start = at(r, -0.5f, -0.6f), end = at(r, 0.5f, 0.6f)))
    repeat(6) { i ->
        val j = (i + 1) % 6
        val sisi = poli(listOf(luar[i], luar[j], dalam[j], dalam[i]))
        drawPath(sisi, (if (i % 2 == 0) Color.White else Color.Black).copy(alpha = if (i % 2 == 0) 0.18f else 0.16f))
    }
    drawPath(poli(dalam), Color.White.copy(alpha = 0.18f + 0.18f * n))
    drawPath(poli(dalam), Color.White.copy(alpha = 0.5f), style = Stroke(r * 0.02f))
    drawPath(badan, Color.White.copy(alpha = 0.6f), style = Stroke(r * 0.03f))
    kilatan(badan, r, q)
}

/** Berlian potongan brilian; dipakai Sapphire dan Eternal. */
private fun DrawScope.berlian(r: Float, s: Float, dy: Float, warna: Color, aksen: Color, q: Float) {
    fun k(x: Float, y: Float) = at(r, s * x, dy + s * y)
    val badan = poli(listOf(k(-0.34f, -0.46f), k(0.34f, -0.46f), k(0.6f, -0.14f), k(0f, 0.56f), k(-0.6f, -0.14f)))
    drawPath(badan, Brush.linearGradient(listOf(aksen, warna, gelap(warna, 0.5f)), start = k(-0.5f, -0.5f), end = k(0.5f, 0.55f)))
    drawPath(poli(listOf(k(-0.34f, -0.46f), k(0f, -0.46f), k(-0.2f, -0.14f))), Color.White.copy(alpha = 0.35f))
    drawPath(poli(listOf(k(0f, -0.46f), k(0.34f, -0.46f), k(0.2f, -0.14f))), Color.Black.copy(alpha = 0.1f))
    drawPath(poli(listOf(k(-0.2f, -0.14f), k(0.2f, -0.14f), k(0f, 0.56f))), Color.White.copy(alpha = 0.16f))
    drawLine(Color.White.copy(alpha = 0.55f), k(-0.6f, -0.14f), k(0.6f, -0.14f), r * 0.02f)
    drawLine(Color.White.copy(alpha = 0.35f), k(-0.2f, -0.14f), k(0f, 0.56f), r * 0.015f)
    drawLine(Color.White.copy(alpha = 0.35f), k(0.2f, -0.14f), k(0f, 0.56f), r * 0.015f)
    drawPath(badan, Color.White.copy(alpha = 0.65f), style = Stroke(r * 0.028f))
    kilatan(badan, r, q)
}

/** Sapphire: berlian biru dengan dua kilau yang berkedip bergantian. */
private fun DrawScope.gambarSapphire(r: Float, t: Tier, p: Float, q: Float) {
    berlian(r, 1f, 0.02f, t.warna, t.aksen, q)
    kilau(at(r, -0.66f, -0.5f), r * 0.26f, Color.White, kedip(p, 0f))
    kilau(at(r, 0.7f, -0.12f), r * 0.2f, t.aksen, kedip(p, 0.5f))
}

/** Amethyst: bintang empat sudut dengan sinar berputar dan tiga titik cahaya mengorbit. */
private fun DrawScope.gambarAmetis(r: Float, t: Tier, p: Float, n: Float) {
    repeat(12) { i ->
        val a = (i / 12f + p) * TAU
        drawLine(
            t.warna.copy(alpha = 0.55f),
            titik(r * 0.62f, a),
            titik(r * (if (i % 2 == 0) 0.98f else 0.82f), a),
            r * 0.035f,
        )
    }
    drawPath(bintangPath(center, r * 0.7f, 4, 0.3f, 0.125f), t.warna.copy(alpha = 0.4f))
    val badan = bintangPath(center, r * 0.8f * (0.96f + 0.04f * n), 4, 0.3f)
    drawPath(
        badan,
        Brush.linearGradient(listOf(Color.White, t.aksen, t.warna, gelap(t.warna)), start = at(r, -0.5f, -0.6f), end = at(r, 0.5f, 0.6f)),
    )
    drawPath(badan, Color.White.copy(alpha = 0.6f), style = Stroke(r * 0.025f))
    drawCircle(Color.White.copy(alpha = 0.85f), radius = r * 0.08f)
    repeat(3) { k ->
        drawCircle(Color.White, radius = r * 0.05f, center = titik(r * 0.9f, (-p * 2f + k / 3f) * TAU))
    }
}

/** Ruby Star: bintang lima ujung yang berdenyut, dengan empat percikan mengorbit. */
private fun DrawScope.gambarRubi(r: Float, t: Tier, p: Float, n: Float) {
    drawPath(bintangPath(center, r * (0.9f + 0.08f * n), 5, 0.45f), t.warna.copy(alpha = 0.3f))
    val badan = bintangPath(center, r * 0.74f, 5, 0.45f)
    drawPath(
        badan,
        Brush.linearGradient(listOf(t.aksen, t.warna, gelap(t.warna, 0.55f)), start = at(r, -0.5f, -0.7f), end = at(r, 0.5f, 0.7f)),
    )
    repeat(5) { i ->
        val a = (i / 5f) * TAU - 1.5708f
        drawLine(Color.White.copy(alpha = 0.25f), center, titik(r * 0.74f, a), r * 0.02f)
    }
    drawPath(badan, Color.White.copy(alpha = 0.65f), style = Stroke(r * 0.03f))
    drawCircle(Brush.radialGradient(listOf(Color.White, Color.Transparent), radius = r * 0.28f), radius = r * 0.28f)
    repeat(4) { k ->
        kilau(titik(r * 0.9f, (p * 1.5f + k / 4f) * TAU), r * 0.12f, Color.White, kedip(p, k * 0.25f))
    }
}

/** Celestial: planet bercincin dengan satelit mengorbit dan bintang-bintang kecil. */
private fun DrawScope.gambarCelestial(r: Float, t: Tier, p: Float) {
    val w = r * 1.78f
    val h = r * 0.5f
    val pojok = Offset(center.x - w / 2f, center.y - h / 2f)
    // Separuh cincin belakang, planet, lalu separuh cincin depan: memberi kesan melingkar.
    rotate(-22f) {
        drawArc(
            color = t.aksen.copy(alpha = 0.7f), startAngle = 180f, sweepAngle = 180f, useCenter = false,
            topLeft = pojok, size = Size(w, h), style = Stroke(r * 0.07f),
        )
    }
    drawCircle(
        Brush.linearGradient(listOf(t.aksen, t.warna, gelap(t.warna, 0.6f)), start = at(r, -0.4f, -0.4f), end = at(r, 0.4f, 0.45f)),
        radius = r * 0.4f,
    )
    drawCircle(Color.White.copy(alpha = 0.22f), radius = r * 0.16f, center = at(r, -0.14f, -0.16f))
    rotate(-22f) {
        drawArc(
            color = t.aksen.copy(alpha = 0.95f), startAngle = 0f, sweepAngle = 180f, useCenter = false,
            topLeft = pojok, size = Size(w, h), style = Stroke(r * 0.07f),
        )
    }
    drawCircle(Color.White, radius = r * 0.06f, center = titik(r * 0.92f, -p * TAU))
    kilau(at(r, -0.7f, -0.62f), r * 0.2f, Color.White, kedip(p, 0f))
    kilau(at(r, 0.72f, -0.55f), r * 0.14f, t.aksen, kedip(p, 0.4f))
    kilau(at(r, 0.58f, 0.66f), r * 0.16f, Color.White, kedip(p, 0.8f))
}

/** Eternal: berlian bersayap dengan halo emas dan cincin pelangi yang berputar. */
private fun DrawScope.gambarAbadi(r: Float, t: Tier, p: Float, n: Float, q: Float) {
    listOf(-1f, 1f).forEach { sisi ->
        repeat(3) { k ->
            val y = center.y - r * 0.2f + k * r * 0.2f
            val helai = Path().apply {
                moveTo(center.x + sisi * r * 0.3f, y)
                lineTo(center.x + sisi * r * (0.98f - k * 0.1f), y - r * (0.26f - k * 0.05f) - r * 0.04f * n)
                lineTo(center.x + sisi * r * 0.38f, y + r * 0.16f)
                close()
            }
            drawPath(helai, lerp(t.warna, t.aksen, k / 3f).copy(alpha = 0.9f - k * 0.18f))
        }
    }
    berlian(r, 0.8f, 0.1f, t.warna, t.aksen, q)
    drawOval(
        color = Color(0xFFFFE08A).copy(alpha = 0.95f),
        topLeft = at(r, -0.3f, -0.88f),
        size = Size(r * 0.6f, r * 0.2f),
        style = Stroke(r * 0.05f),
    )
    rotate(p * 360f) {
        drawCircle(
            Brush.sweepGradient(
                listOf(Color(0xFFFF5CA8), Color(0xFFFFD76A), Color(0xFF3DE0D0), Color(0xFF7C8CFF), Color(0xFFFF5CA8)),
            ),
            radius = r * 0.96f,
            style = Stroke(r * 0.06f),
        )
    }
    repeat(3) { k ->
        kilau(titik(r * 0.82f, (-p * 2f + k / 3f) * TAU), r * 0.14f, Color.White, kedip(p, k * 0.33f))
    }
}

/**
 * Logo tier untuk sebuah [level]. [bergerak] = false untuk daftar/pratinjau kecil supaya ringan
 * (efek diam, tanpa animasi).
 */
@Composable
fun IkonLevel(level: Int, ukuran: Dp, modifier: Modifier = Modifier, bergerak: Boolean = true) {
    val idx = XpStore.indeksTier(level)
    val t = TIER[idx]
    var putar: State<Float>? = null
    var napas: State<Float>? = null
    if (bergerak && idx >= 1) {
        val transisi = rememberInfiniteTransition(label = "level")
        putar = transisi.animateFloat(
            0f, 1f, infiniteRepeatable(tween(if (idx >= 8) 6_000 else 8_000, easing = LinearEasing)), label = "levelPutar",
        )
        napas = transisi.animateFloat(
            0f, 1f, infiniteRepeatable(tween(1_800), RepeatMode.Reverse), label = "levelNapas",
        )
    }
    Canvas(modifier.size(ukuran)) {
        val p = putar?.value ?: 0f
        val n = napas?.value ?: 0.5f
        val r = size.minDimension / 2f
        // Kilatan melintas di paruh pertama putaran, lalu menghilang di luar bentuk.
        val q = (p * 2f).coerceAtMost(1f)
        if (idx >= 1) {
            val kuat = (0.1f + 0.04f * idx) * (0.6f + 0.6f * n)
            drawCircle(Brush.radialGradient(listOf(t.warna.copy(alpha = kuat), Color.Transparent), radius = r), radius = r)
        }
        when (idx) {
            0 -> gambarBatu(r, t)
            1 -> gambarBronze(r, t, q)
            2 -> gambarSilver(r, t, p, q)
            3 -> gambarGold(r, t, p, q)
            4 -> gambarEmerald(r, t, n, q)
            5 -> gambarSapphire(r, t, p, q)
            6 -> gambarAmetis(r, t, p, n)
            7 -> gambarRubi(r, t, p, n)
            8 -> gambarCelestial(r, t, p)
            else -> gambarAbadi(r, t, p, n, q)
        }
    }
}

/* ----------------------------------------------------------------------------- komponen UI ---- */

private fun angka(v: Long): String =
    java.text.NumberFormat.getIntegerInstance(java.util.Locale("id", "ID")).format(v)

/** "865j 2m" dari total XP (100 XP per menit tonton). */
private fun waktuTonton(xp: Long): String {
    val menit = xp / XpStore.XP_PER_MENIT
    return "${menit / 60}j ${menit % 60}m"
}

@Composable
private fun BarPersen(fraksi: Float, warna: Color, tinggi: Dp = 5.dp) {
    val gerak = remember { Animatable(0f) }
    LaunchedEffect(fraksi) { gerak.animateTo(fraksi.coerceIn(0f, 1f), tween(900)) }
    Box(Modifier.fillMaxWidth().height(tinggi).clip(CircleShape).background(Color.White.copy(alpha = 0.1f))) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(gerak.value).clip(CircleShape).background(warna))
    }
}

@Composable
private fun BarXp(xp: Long, warna: Color) {
    BarPersen((xp % XpStore.XP_PER_LEVEL).toFloat() / XpStore.XP_PER_LEVEL, warna)
}

/**
 * Dialog "Progres Level": semua tier beserta logonya, tier yang sudah lewat bertanda centang,
 * tier sekarang menampilkan bilah progres menuju tier berikutnya, sisanya terkunci.
 */
@Composable
fun DialogLevel(userId: String, onTutup: () -> Unit) {
    val xp = XpStore[userId] ?: 0L
    val level = XpStore.level(xp)
    val idx = XpStore.indeksTier(level)
    Dialog(onDismissRequest = onTutup, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier
                .padding(horizontal = 24.dp, vertical = 24.dp)
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .permukaanPopup()
                .padding(start = 18.dp, end = 18.dp, bottom = 18.dp),
        ) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { KyoraDragHandle() }
            Text(
                "Progres Level",
                color = KyoraForeground,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                "Level $level · ${TIER[idx].nama}",
                color = KyoraMutedForeground,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 10.dp),
            )
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                TIER.forEachIndexed { i, t ->
                    val dari = XpStore.BATAS_TIER[i]
                    val berikut = XpStore.BATAS_TIER.getOrNull(i + 1)
                    val terbuka = i <= idx
                    val sekarang = i == idx
                    val redup = if (terbuka) 1f else 0.4f
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (sekarang) t.warna.copy(alpha = 0.12f) else Color.Transparent)
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier.size(46.dp).graphicsLayer { alpha = redup },
                            contentAlignment = Alignment.Center,
                        ) { IkonLevel(dari, 42.dp, bergerak = terbuka) }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(t.nama, color = t.warna.copy(alpha = redup), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text(
                                if (berikut != null) "Level $dari – ${berikut - 1}" else "Level $dari+",
                                color = KyoraMutedForeground.copy(alpha = redup),
                                fontSize = 12.sp,
                            )
                            if (sekarang && berikut != null) {
                                Spacer(Modifier.height(6.dp))
                                BarPersen((level - dari).toFloat() / (berikut - dari), t.warna)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "${((level - dari) * 100L / (berikut - dari))}% · ${angka((berikut - level).toLong())} level lagi ke ${TIER[i + 1].nama}",
                                    color = KyoraForeground,
                                    fontSize = 11.sp,
                                )
                            } else if (sekarang) {
                                Spacer(Modifier.height(4.dp))
                                Text("Tier tertinggi", color = KyoraForeground, fontSize = 11.sp)
                            }
                        }
                        Icon(
                            if (terbuka) KyoraIcons.CheckCircle else KyoraIcons.Lock,
                            contentDescription = if (terbuka) "Terbuka" else "Terkunci",
                            tint = when {
                                sekarang -> Color.White
                                terbuka -> Color(0xFF4ADE80)
                                else -> KyoraMutedForeground.copy(alpha = 0.6f)
                            },
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "EXP: ${angka(xp)}",
                    color = KyoraForeground,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    "Waktu: ${waktuTonton(xp)}",
                    color = KyoraForeground,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

/** Lencana kecil "Lv.N" di samping ID / badge peran. Tidak digambar selama datanya belum ada. */
@Composable
fun LevelChip(
    userId: String,
    modifier: Modifier = Modifier,
    fontSize: Float = 10f,
    xpOverride: Long? = null,
    /** Tambahan ukuran ikon di atas ukuran huruf; dinaikkan di halaman profil agar badge besar. */
    ikonExtra: Float = 5.5f,
    /** Bila diisi, chip digambar tepat setinggi ini (dipakai agar rata dengan badge lain di profil). */
    tinggi: androidx.compose.ui.unit.Dp? = null,
) {
    LaunchedEffect(userId) { if (userId.isNotBlank()) XpStore.minta(userId) }
    val xp = xpOverride ?: XpStore[userId] ?: return
    val fs = fontSize.coerceAtLeast(9.5f)
    val level = XpStore.level(xp)
    val idx = XpStore.indeksTier(level)
    val t = TIER[idx]
    val bentuk = RoundedCornerShape(50)
    Row(
        modifier
            .then(if (tinggi != null) Modifier.height(tinggi) else Modifier)
            .clip(bentuk)
            // Isian gelap berkilau dengan tepi logam sewarna tingkatnya.
            .background(
                Brush.horizontalGradient(
                    listOf(lerp(t.warna, Color.Black, 0.55f), lerp(t.aksen, Color.Black, 0.70f)),
                ),
            )
            .background(
                Brush.verticalGradient(
                    0f to Color.White.copy(alpha = if (idx >= 6) 0.28f else 0.18f),
                    0.5f to Color.Transparent,
                ),
            )
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(lerp(t.warna, Color.White, 0.55f), t.warna.copy(alpha = 0.55f), t.aksen),
                ),
                bentuk,
            )
            .padding(
                start = if (ikonExtra > 5.5f) 4.dp else 3.dp,
                end = if (ikonExtra > 5.5f) 10.dp else 7.dp,
                top = if (ikonExtra > 5.5f) 2.5.dp else 1.5.dp,
                bottom = if (ikonExtra > 5.5f) 2.5.dp else 1.5.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IkonLevel(level, (fs + ikonExtra).dp)
        Spacer(Modifier.width(if (ikonExtra > 5.5f) 4.dp else 2.5.dp))
        Text(
            "Lv.$level",
            color = lerp(t.warna, Color.White, 0.65f),
            fontSize = fs.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            softWrap = false,
            style = gayaTeksRapat(fs),
        )
    }
}

/** Pratinjau ringkas level & XP untuk halaman profil dan pengaturan. Diketuk = dialog progres. */
@Composable
fun KartuLevel(userId: String, modifier: Modifier = Modifier) {
    LaunchedEffect(userId) { XpStore.minta(userId) }
    val xp = XpStore[userId] ?: return
    val level = XpStore.level(xp)
    val t = tier(level)
    var buka by remember { mutableStateOf(false) }
    if (buka) DialogLevel(userId) { buka = false }
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(KyoraCard)
            .clickable { buka = true }
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IkonLevel(level, 38.dp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Row(Modifier.fillMaxWidth()) {
                Text(
                    "Lv.$level · ${t.nama}",
                    color = KyoraForeground,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                Text("${xp % XpStore.XP_PER_LEVEL}/${XpStore.XP_PER_LEVEL} XP", color = KyoraMutedForeground, fontSize = 10.5.sp)
            }
            Spacer(Modifier.height(6.dp))
            BarXp(xp, t.warna)
        }
    }
}

/** Popup setelah keluar dari pemutar. Hilang sendiri, atau diketuk. */
@Composable
fun PopupXp(hasil: HasilXp, animasiNaik: Boolean, onTutup: () -> Unit) {
    val naik = hasil.naikLevel && animasiNaik
    val tierBaru = hasil.naikTier && animasiNaik
    val t = tier(hasil.level)
    val warna = t.warna
    val masuk = remember(hasil) { Animatable(0f) }
    val pancar = remember(hasil) { Animatable(0f) }
    // Tambahan Kyrstal dari naik level: tontonan (100/level) maupun bonus gift/giveaway (50/level).
    val adaKyrstal = hasil.kyrstal > 0
    val kyrstalMuncul = remember(hasil) { Animatable(0f) }
    val kyrstalHitung = remember(hasil) { Animatable(0f) }
    LaunchedEffect(hasil) {
        masuk.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 260f))
        if (adaKyrstal) {
            kyrstalMuncul.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 320f))
            kyrstalHitung.animateTo(1f, tween(900, easing = LinearEasing))
        }
        if (naik) pancar.animateTo(1f, tween(if (tierBaru) 1_500 else 1_100))
        delay(if (tierBaru) 4_200L else if (naik) 3_200L else 3_000L)
        onTutup()
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = if (naik) 0.4f else 0.25f))
            .clickable { onTutup() },
        contentAlignment = Alignment.Center,
    ) {
        if (naik) {
            Canvas(Modifier.fillMaxSize()) {
                val q = pancar.value
                if (q > 0f && q < 1f) {
                    val jumlah = if (tierBaru) 40 else 24
                    repeat(jumlah) { i ->
                        val a = i / jumlah.toFloat() * 6.2832f
                        val jauh = size.minDimension * (0.15f + 0.45f * q) * if (i % 2 == 0) 1f else 0.75f
                        drawCircle(
                            (if (tierBaru && i % 2 == 1) t.aksen else warna).copy(alpha = 1f - q),
                            radius = 4.dp.toPx(),
                            center = Offset(center.x + jauh * cos(a), center.y + jauh * sin(a)),
                        )
                    }
                }
            }
        }
        Column(
            Modifier
                .padding(horizontal = 24.dp)
                .widthIn(max = 240.dp)
                .graphicsLayer {
                    scaleX = 0.6f + 0.4f * masuk.value
                    scaleY = 0.6f + 0.4f * masuk.value
                    alpha = masuk.value.coerceIn(0f, 1f)
                }
                // Permukaan kaca gelap tembus yang sama dengan popup lain (KyoraSheetSurface).
                // Sengaja tidak memakai `permukaanPopup()` karena ini overlay, bukan Dialog, dan
                // efek kaburnya akan ikut memburamkan popup ini sendiri.
                .clip(RoundedCornerShape(28.dp))
                .background(com.kyora.app.ui.theme.KyoraSheetSurface)
                .padding(horizontal = 18.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (hasil.dariGift) {
                // Penanda sumber: pil kaca ungu bergambar kado, sama dengan elemen gift lainnya.
                Row(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(com.kyora.app.ui.theme.KyoraPrimary.copy(alpha = 0.18f))
                        .padding(start = 9.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        com.kyora.app.ui.icons.KyoraIcons.Gift,
                        contentDescription = null,
                        tint = com.kyora.app.ui.theme.KyoraTagTeks,
                        modifier = Modifier.size(13.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        "BONUS GIVEAWAY",
                        color = com.kyora.app.ui.theme.KyoraTagTeks,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp,
                    )
                }
                Spacer(Modifier.height(10.dp))
            }
            IkonLevel(hasil.level, if (tierBaru) 100.dp else if (naik) 84.dp else 60.dp)
            Spacer(Modifier.height(10.dp))
            Text(
                if (tierBaru) "TIER BARU!" else if (naik) "NAIK LEVEL!" else "+${hasil.tambah} XP",
                color = warna,
                fontSize = 20.sp,
                fontWeight = FontWeight.Black,
            )
            Text(
                when {
                    tierBaru -> "${t.nama} · Level ${hasil.level}"
                    naik && hasil.dariGift ->
                        "Level ${hasil.level} · +${hasil.levelNaik} Level (+${com.kyora.app.data.formatAngka(hasil.tambah.toLong())} XP)"
                    naik -> "Level ${hasil.level} · +${hasil.tambah} XP"
                    else -> "Level ${hasil.level}"
                },
                color = KyoraForeground,
                fontSize = 12.sp,
            )
            Spacer(Modifier.height(12.dp))
            BarXp(hasil.total, warna)
            Spacer(Modifier.height(6.dp))
            Text(
                "${hasil.total % XpStore.XP_PER_LEVEL} / ${XpStore.XP_PER_LEVEL} XP",
                color = KyoraMutedForeground,
                fontSize = 11.sp,
            )
            if (adaKyrstal) {
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier
                        .graphicsLayer {
                            val m = kyrstalMuncul.value
                            alpha = m.coerceIn(0f, 1f)
                            scaleX = 0.7f + 0.3f * m
                            scaleY = 0.7f + 0.3f * m
                            translationY = (1f - m) * 18.dp.toPx()
                        }
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFF7052E8).copy(alpha = 0.18f))
                        .padding(start = 10.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IkonKyrstal(20.dp)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "+${(hasil.kyrstal * kyrstalHitung.value).toInt()}",
                        color = KyoraForeground,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black,
                    )
                }
            }
        }
    }
}
