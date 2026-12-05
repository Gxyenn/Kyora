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
 * Tingkatan tampilan level. Makin tinggi: sudut ikon bertambah dan animasinya bertumpuk
 * (kilau napas → cincin → percikan mengorbit → warna pelangi).
 */
private class Tingkat(val mulai: Int, val nama: String, val warna: Color, val sudut: Int, val efek: Int)

private val TINGKAT = listOf(
    Tingkat(1, "Perunggu", Color(0xFFCD7F32), 3, 0),
    Tingkat(5, "Perak", Color(0xFFB8C4D6), 4, 1),
    Tingkat(10, "Emas", Color(0xFFFFC53D), 5, 2),
    Tingkat(20, "Platinum", Color(0xFF3DE0D0), 6, 3),
    Tingkat(35, "Berlian", Color(0xFF5AA9FF), 8, 4),
    Tingkat(50, "Mitos", Color(0xFFFF5CA8), 10, 5),
)

private fun tingkat(level: Int) = TINGKAT.last { level >= it.mulai }

/** Ikon level yang digambar langsung (tanpa berkas gambar). */
@Composable
fun IkonLevel(level: Int, ukuran: Dp, modifier: Modifier = Modifier) {
    val t = tingkat(level)
    val transisi = rememberInfiniteTransition(label = "level")
    val putar = transisi.animateFloat(
        0f, 1f, infiniteRepeatable(tween(3_600, easing = LinearEasing)), label = "levelPutar",
    )
    val napas = transisi.animateFloat(
        0f, 1f, infiniteRepeatable(tween(1_100), RepeatMode.Reverse), label = "levelNapas",
    )
    Canvas(modifier.size(ukuran)) {
        // Nilai animasi dibaca di fase gambar saja; tingkat dasar tidak membacanya sama sekali.
        val p = if (t.efek >= 2) putar.value else 0f
        val n = if (t.efek >= 1) napas.value else 0.5f
        val r = size.minDimension / 2f
        val warna = if (t.efek >= 5) Color.hsv(p * 360f, 0.65f, 1f) else t.warna

        fun bentuk(jari: Float, geser: Float) = Path().apply {
            // Bintang: titik luar & dalam bergantian.
            val titik = t.sudut * 2
            repeat(titik) { i ->
                val rr = if (i % 2 == 0) jari else jari * if (t.sudut < 5) 0.62f else 0.72f
                val a = (i.toFloat() / titik + geser) * 6.2832f - 1.5708f
                val x = center.x + rr * cos(a)
                val y = center.y + rr * sin(a)
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }

        if (t.efek >= 1) drawCircle(warna.copy(alpha = 0.12f + 0.22f * n), radius = r)
        if (t.efek >= 3) drawPath(bentuk(r * 0.96f, -p / t.sudut * 2f), warna.copy(alpha = 0.55f), style = Stroke(r * 0.07f))
        val skala = if (t.efek >= 2) 0.76f + 0.06f * n else 0.8f
        drawPath(bentuk(r * skala, 0f), Brush.verticalGradient(listOf(Color.White, warna, warna.copy(alpha = 0.7f))))
        drawCircle(warna, radius = r * 0.2f)
        if (t.efek >= 4) {
            repeat(if (t.efek >= 5) 5 else 3) { k ->
                val a = (p + k / if (t.efek >= 5) 5f else 3f) * 6.2832f
                drawCircle(Color.White, radius = r * 0.08f, center = Offset(center.x + r * 0.9f * cos(a), center.y + r * 0.9f * sin(a)))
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
    Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.1f))) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(gerak.value).clip(CircleShape).background(warna))
    }
}

/** Pratinjau level & XP untuk halaman profil dan pengaturan. */
@Composable
fun KartuLevel(userId: String, modifier: Modifier = Modifier) {
    LaunchedEffect(userId) { XpStore.minta(userId) }
    val xp = XpStore[userId] ?: return
    val level = XpStore.level(xp)
    val t = tingkat(level)
    val berikut = TINGKAT.firstOrNull { it.mulai > level }
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(KyoraCard)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IkonLevel(level, 56.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Level $level · ${t.nama}", color = KyoraForeground, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    "${xp % XpStore.XP_PER_LEVEL} / ${XpStore.XP_PER_LEVEL} XP · total $xp",
                    color = KyoraMutedForeground,
                    fontSize = 11.5.sp,
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        BarXp(xp, t.warna)
        Spacer(Modifier.height(12.dp))
        // Deretan tingkatan: yang belum terbuka diredupkan.
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TINGKAT.forEach { s ->
                Column(
                    Modifier.graphicsLayer { alpha = if (level >= s.mulai) 1f else 0.35f },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    IkonLevel(s.mulai, 32.dp)
                    Text("Lv.${s.mulai}", color = KyoraMutedForeground, fontSize = 9.sp)
                }
            }
        }
        if (berikut != null) {
            Spacer(Modifier.height(8.dp))
            Text("Tingkat ${berikut.nama} terbuka di Lv.${berikut.mulai}", color = KyoraMutedForeground, fontSize = 11.sp)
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
