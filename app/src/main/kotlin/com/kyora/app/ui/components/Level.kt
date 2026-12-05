package com.kyora.app.ui.components

import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.runtime.State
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.data.HasilXp
import com.kyora.app.data.XpStore
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay

/**
 * Level 1–50 masing-masing punya ikon sendiri: warna berganti tiap 5 level, jumlah sudut naik di
 * dalam kelompok itu, dan ornamennya bertumpuk (cahaya → cincin → bintang kedua → satelit →
 * sayap → mahkota → pancaran → pelangi). Di atas 50 memakai tampilan puncak.
 */
private class Tingkat(val nama: String, val warna: Color)

private val TINGKAT = listOf(
    Tingkat("Perunggu", Color(0xFFCD7F32)),
    Tingkat("Besi", Color(0xFF9AA5B1)),
    Tingkat("Perak", Color(0xFFD5DEEC)),
    Tingkat("Emas", Color(0xFFFFC53D)),
    Tingkat("Zamrud", Color(0xFF2FD27A)),
    Tingkat("Platinum", Color(0xFF3DE0D0)),
    Tingkat("Safir", Color(0xFF4C8DFF)),
    Tingkat("Ametis", Color(0xFFB076FF)),
    Tingkat("Rubi", Color(0xFFFF4D6D)),
    Tingkat("Mitos", Color(0xFFFFD76A)),
)

private const val LEVEL_PUNCAK = 50

private fun kelompok(level: Int) = (level.coerceIn(1, LEVEL_PUNCAK) - 1) / 5
private fun tingkat(level: Int) = TINGKAT[kelompok(level)]

/** Ikon level yang digambar langsung. [bergerak] = false untuk daftar koleksi supaya ringan. */
@Composable
fun IkonLevel(level: Int, ukuran: Dp, modifier: Modifier = Modifier, bergerak: Boolean = true) {
    val lv = level.coerceIn(1, LEVEL_PUNCAK)
    val g = kelompok(level)
    val puncak = level >= LEVEL_PUNCAK
    val dasar = TINGKAT[g].warna
    var putar: State<Float>? = null
    var napas: State<Float>? = null
    if (bergerak && g >= 1) {
        val transisi = rememberInfiniteTransition(label = "level")
        putar = transisi.animateFloat(
            0f, 1f, infiniteRepeatable(tween(if (puncak) 7_000 else 9_000, easing = LinearEasing)), label = "levelPutar",
        )
        napas = transisi.animateFloat(
            0f, 1f, infiniteRepeatable(tween(1_800), RepeatMode.Reverse), label = "levelNapas",
        )
    }
    Canvas(modifier.size(ukuran)) {
        val p = putar?.value ?: 0f
        val n = napas?.value ?: 0.5f
        val r = size.minDimension / 2f
        val tau = 6.2832f
        val warna = if (puncak) lerp(dasar, Color(0xFFFF7AD9), n) else dasar
        fun titik(jari: Float, sudut: Float) = Offset(center.x + jari * cos(sudut), center.y + jari * sin(sudut))
        fun bintang(jari: Float, ujung: Int, dalam: Float, geser: Float) = Path().apply {
            repeat(ujung * 2) { i ->
                val o = titik(if (i % 2 == 0) jari else jari * dalam, (i / (ujung * 2f) + geser) * tau - 1.5708f)
                if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y)
            }
            close()
        }

        if (g >= 1) {
            drawCircle(Brush.radialGradient(listOf(warna.copy(alpha = 0.25f + 0.25f * n), Color.Transparent), radius = r), radius = r)
        }
        if (g >= 6) {
            repeat(12) { i ->
                val a = (i / 12f + p) * tau
                drawLine(warna.copy(alpha = 0.55f), titik(r * 0.7f, a), titik(r * (if (i % 2 == 0) 1f else 0.86f), a), r * 0.035f)
            }
        }
        if (g >= 4) {
            // Sayap: tiga helai di tiap sisi.
            listOf(-1f, 1f).forEach { sisi ->
                repeat(3) { k ->
                    val y = center.y - r * 0.28f + k * r * 0.22f
                    val helai = Path().apply {
                        moveTo(center.x + sisi * r * 0.35f, y)
                        lineTo(center.x + sisi * r * (0.98f - k * 0.1f), y - r * (0.24f - k * 0.05f) - r * 0.04f * n)
                        lineTo(center.x + sisi * r * 0.42f, y + r * 0.16f)
                        close()
                    }
                    drawPath(helai, warna.copy(alpha = 0.85f - k * 0.18f))
                }
            }
        }
        if (g >= 2) drawCircle(warna.copy(alpha = 0.7f), radius = r * 0.7f, style = Stroke(r * 0.045f))

        // Lambang utama: bentuk berbeda untuk tiap level dalam satu kelompok.
        val urut = (lv - 1) % 5
        val badan = bintang(r * 0.6f, 3 + urut, if (urut < 2) 0.55f else 0.72f, 0f)
        if (g >= 3) drawPath(bintang(r * 0.66f, 3 + urut, 0.62f, 0.5f / (3 + urut) + p), warna.copy(alpha = 0.45f))
        drawPath(badan, Brush.linearGradient(listOf(Color.White, warna, lerp(warna, Color.Black, 0.45f))))
        drawPath(badan, Color.White.copy(alpha = 0.55f), style = Stroke(r * 0.025f))
        drawPath(bintang(r * 0.2f, 2, 0.35f, 0f), Color.White.copy(alpha = 0.7f + 0.3f * n))

        if (g >= 5) {
            val mahkota = Path().apply {
                val y = center.y - r * 0.62f
                moveTo(center.x - r * 0.3f, y)
                lineTo(center.x - r * 0.34f, y - r * 0.3f)
                lineTo(center.x - r * 0.13f, y - r * 0.16f)
                lineTo(center.x, y - r * 0.37f)
                lineTo(center.x + r * 0.13f, y - r * 0.16f)
                lineTo(center.x + r * 0.34f, y - r * 0.3f)
                lineTo(center.x + r * 0.3f, y)
                close()
            }
            drawPath(mahkota, Brush.verticalGradient(listOf(Color(0xFFFFF3C4), Color(0xFFFFB300))))
        }
        if (g >= 3) {
            val jumlah = if (puncak) 6 else if (g >= 7) 4 else 2
            repeat(jumlah) { k ->
                drawCircle(Color.White, radius = r * 0.055f, center = titik(r * 0.88f, (-p * 2f + k / jumlah.toFloat()) * tau))
            }
        }
        if (puncak) {
            // Puncak: busur pelangi berputar mengelilingi lambang.
            rotate(p * 360f) {
                drawCircle(
                    Brush.sweepGradient(
                        listOf(Color(0xFFFF5CA8), Color(0xFFFFD76A), Color(0xFF3DE0D0), Color(0xFF7C8CFF), Color(0xFFFF5CA8)),
                    ),
                    radius = r * 0.96f,
                    style = Stroke(r * 0.06f),
                )
            }
        }
    }
}

/** Koleksi ikon level 1–50; yang belum terbuka diredupkan. */
@Composable
fun KoleksiLevel(userId: String) {
    val level = XpStore[userId]?.let { XpStore.level(it) } ?: return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        (1..LEVEL_PUNCAK).chunked(5).forEach { baris ->
            Text(tingkat(baris.first()).nama, color = tingkat(baris.first()).warna, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                baris.forEach { n ->
                    Column(
                        Modifier.graphicsLayer { alpha = if (level >= n) 1f else 0.28f },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        IkonLevel(n, 42.dp, bergerak = false)
                        Text("$n", color = KyoraMutedForeground, fontSize = 9.sp)
                    }
                }
            }
        }
    }
}

/** Lencana kecil "Lv.N" di samping ID. Tidak digambar selama datanya belum ada. */
@Composable
fun LevelChip(userId: String, modifier: Modifier = Modifier, fontSize: Float = 9f) {
    LaunchedEffect(userId) { XpStore.minta(userId) }
    val xp = XpStore[userId] ?: return
    val level = XpStore.level(xp)
    val warna = tingkat(level).warna
    Row(
        modifier
            .clip(RoundedCornerShape(50))
            .background(warna.copy(alpha = 0.16f))
            .padding(start = 2.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IkonLevel(level, (fontSize + 6f).dp)
        Spacer(Modifier.width(2.dp))
        Text("Lv.$level", color = warna, fontSize = fontSize.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun BarXp(xp: Long, warna: Color) {
    val isi = (xp % XpStore.XP_PER_LEVEL).toFloat() / XpStore.XP_PER_LEVEL
    val gerak = remember { Animatable(0f) }
    LaunchedEffect(isi) { gerak.animateTo(isi, tween(900)) }
    Box(Modifier.fillMaxWidth().height(5.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.1f))) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(gerak.value).clip(CircleShape).background(warna))
    }
}

/** Pratinjau ringkas level & XP untuk halaman profil dan pengaturan. */
@Composable
fun KartuLevel(userId: String, modifier: Modifier = Modifier) {
    LaunchedEffect(userId) { XpStore.minta(userId) }
    val xp = XpStore[userId] ?: return
    val level = XpStore.level(xp)
    val t = tingkat(level)
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(KyoraCard)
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
    val warna = tingkat(hasil.level).warna
    val masuk = remember(hasil) { Animatable(0f) }
    val pancar = remember(hasil) { Animatable(0f) }
    LaunchedEffect(hasil) {
        masuk.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 260f))
        if (naik) pancar.animateTo(1f, tween(1_100))
        delay(if (naik) 3_200 else 3_000)
        onTutup()
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = if (naik) 0.7f else 0.45f))
            .clickable { onTutup() },
        contentAlignment = Alignment.Center,
    ) {
        if (naik) {
            Canvas(Modifier.fillMaxSize()) {
                val q = pancar.value
                if (q > 0f && q < 1f) {
                    repeat(24) { i ->
                        val a = i / 24f * 6.2832f
                        val jauh = size.minDimension * (0.15f + 0.45f * q) * if (i % 2 == 0) 1f else 0.75f
                        drawCircle(
                            warna.copy(alpha = 1f - q),
                            radius = 4.dp.toPx(),
                            center = Offset(center.x + jauh * cos(a), center.y + jauh * sin(a)),
                        )
                    }
                }
            }
        }
        Column(
            Modifier
                .padding(horizontal = 40.dp)
                .graphicsLayer {
                    scaleX = 0.6f + 0.4f * masuk.value
                    scaleY = 0.6f + 0.4f * masuk.value
                    alpha = masuk.value.coerceIn(0f, 1f)
                }
                .clip(RoundedCornerShape(28.dp))
                .background(KyoraCard)
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            IkonLevel(hasil.level, if (naik) 112.dp else 72.dp)
            Spacer(Modifier.height(10.dp))
            Text(
                if (naik) "NAIK LEVEL!" else "+${hasil.tambah} XP",
                color = warna,
                fontSize = 24.sp,
                fontWeight = FontWeight.Black,
            )
            Text(
                if (naik) "Level ${hasil.level} · +${hasil.tambah} XP" else "Level ${hasil.level}",
                color = KyoraForeground,
                fontSize = 13.sp,
            )
            Spacer(Modifier.height(14.dp))
            BarXp(hasil.total, warna)
            Spacer(Modifier.height(6.dp))
            Text(
                "${hasil.total % XpStore.XP_PER_LEVEL} / ${XpStore.XP_PER_LEVEL} XP",
                color = KyoraMutedForeground,
                fontSize = 11.sp,
            )
        }
    }
}
