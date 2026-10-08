package com.kyora.app.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import kotlin.random.Random

/**
 * Data satu partikel: posisi relatif (0–1), ukuran, kecepatan jatuh/naik, dan goyangan samping.
 * Disimpan **relatif** supaya Canvas ukuran apa pun tetap benar.
 */
private data class Partikel(
    val x: Float,
    val y: Float,
    val radius: Float,
    val kecepatan: Float,
    val goyang: Float,
    val fase: Float,
    val alpha: Float,
)

/** Buat populasi partikel dengan benih tetap — deterministik, tidak berubah tiap rekomposisi. */
private fun populasi(jumlah: Int, benih: Int): List<Partikel> {
    val acak = Random(benih)
    return List(jumlah) {
        Partikel(
            x = acak.nextFloat(),
            y = acak.nextFloat(),
            radius = 1f + acak.nextFloat() * 2.2f,
            kecepatan = 0.02f + acak.nextFloat() * 0.05f,
            goyang = acak.nextFloat() * 0.012f,
            fase = acak.nextFloat() * 6.283f,
            alpha = 0.25f + acak.nextFloat() * 0.5f,
        )
    }
}

/**
 * **Efek partikel latar** — digambar DI ATAS latar (di bawah konten) dengan opasitas rendah.
 *
 * Efek dipilih dari [KATALOG_EFEK]; "mati" tidak menggambar apa pun. Semua gerakan memakai satu
 * waktu animasi bersama sehingga ongkosnya sangat kecil: hanya satu Canvas yang menggambar ulang.
 *
 * Pemakaian: letakkan sebagai anak pertama `Box` latar halaman — `EfekLatarHalaman(...)` dengan
 * `Modifier.fillMaxSize()`.
 */
@Composable
fun EfekLatarHalaman(efek: EfekLatar, aksen: Aksen, modifier: Modifier = Modifier) {
    if (efek.id == "mati") return

    val waktu = rememberInfiniteTransition(label = "efekLatar").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(14000, easing = LinearEasing)),
        label = "waktu",
    ).value

    // Satu populasi per jenis — benih berbeda supaya tiap efek terasa punya karakter.
    val partikel = remember(efek.id) {
        when (efek.id) {
            "bintang" -> populasi(46, 11)
            "gelembung" -> populasi(22, 22)
            "salju" -> populasi(40, 33)
            "debu" -> populasi(30, 44)
            "hujan" -> populasi(34, 55)
            else -> populasi(30, 66)
        }
    }

    val warna = when (efek.id) {
        "salju" -> Color(0xFFDDE7FF)
        "hujan" -> Color(0xFF8BE9FD)
        else -> Color(aksen.primary)
    }

    Canvas(modifier) {
        val t = waktu
        val g = size.height
        val w = size.width
        partikel.forEach { p ->
            val y = when (efek.id) {
                // Naik pelan (gelembung, debu)…
                "gelembung", "debu" -> ((p.y - t * p.kecepatan) % 1f + 1f) % 1f
                // …atau turun (salju, hujan).
                "salju", "hujan" -> (p.y + t * p.kecepatan * (if (efek.id == "hujan") 3.2f else 1f)) % 1f
                // Bintang diam — hanya berkedip.
                else -> p.y
            }
            val goy = when (efek.id) {
                "salju", "gelembung" -> kotlin.math.sin(t * 6.283f + p.fase) * p.goyang
                else -> 0f
            }
            val kelip = when (efek.id) {
                "bintang" -> 0.35f + 0.65f * (0.5f + 0.5f * kotlin.math.sin(t * 12.566f + p.fase * 3f))
                else -> 1f
            }
            val alphaAkhir = p.alpha * kelip * 0.32f // seluruh efek tetap sangat tipis
            val cx = ((p.x + goy) % 1f + 1f) % 1f * w
            val cy = y * g
            if (efek.id == "hujan") {
                // Garis pendek vertikal — kesan hujan digital.
                drawLine(
                    color = warna.copy(alpha = alphaAkhir),
                    start = Offset(cx, cy),
                    end = Offset(cx, cy + g * 0.018f),
                    strokeWidth = p.radius,
                )
            } else {
                drawCircle(
                    color = warna.copy(alpha = alphaAkhir),
                    radius = p.radius * (if (efek.id == "gelembung") 2.4f else 1f),
                    center = Offset(cx, cy),
                )
            }
        }
    }
}
