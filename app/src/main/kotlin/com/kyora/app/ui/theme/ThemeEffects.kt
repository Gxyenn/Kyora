package com.kyora.app.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Latar obrolan bertema.
 *
 * Semua efek digambar dengan `Canvas` — **tidak ada** berkas gambar, GIF, atau video yang
 * dibundel. Itu disengaja: ukuran APK tetap kecil, tidak ada aset pihak lain yang ikut terbawa,
 * dan tema baru cukup menambah satu cabang gambar.
 *
 * Cara kerjanya:
 *   1. [Box] menggambar gradasi dasar dari warna tema (selalu ada, walau animasi dimatikan).
 *   2. [Canvas] di atasnya memainkan partikel sesuai [TemaChat.efek].
 *   3. Satu penghitung waktu (`withFrameNanos`) dipakai bersama semua partikel, jadi biayanya
 *      tidak bertambah walau efeknya banyak.
 *
 * Animasi otomatis berhenti saat [aktif] bernilai `false` (mis. saat layar tidak terlihat) supaya
 * tidak membuang baterai.
 */
@Composable
fun ThemeBackdrop(
    tema: TemaChat,
    modifier: Modifier = Modifier,
    aktif: Boolean = true,
) {
    // Waktu berjalan dalam detik, dihitung dari satu sumber untuk semua efek.
    val waktu = waktuAnimasi(tema.id, aktif)

    // Partikel disiapkan sekali per tema; nilainya deterministik supaya tidak "melompat"
    // setiap kali layar digambar ulang.
    val bintang = remember(tema.id) { Bintang(seed = tema.id.hashCode().toLong()) }

    Box(
        modifier
            .fillMaxSize()
            .drawBehind { gambarLatarTema(tema, waktu, bintang) },
    )
}

/** Warna dasar latar obrolan — tetap gelap pekat supaya teks selalu terbaca. */
internal val AmbientBawah = Color(0xFF000000)

/**
 * Menggambar latar bertema penuh: gradasi dasar lalu animasi sesuai [tema].
 *
 * Dipakai dua tempat — [ThemeBackdrop] (kotak pratinjau) dan [latarTema] (latar layar penuh) —
 * supaya keduanya tidak pernah berbeda hasilnya.
 */
private fun DrawScope.gambarLatarTema(tema: TemaChat, t: Float, b: Bintang) {
    drawRect(
        brush = Brush.verticalGradient(
            listOf(
                tema.dari.copy(alpha = 0.07f).compositeOver(AmbientBawah),
                AmbientBawah,
                tema.ke.copy(alpha = 0.04f).compositeOver(AmbientBawah),
            ),
        ),
    )
    gambarEfek(tema, t, b, this)
}

/** Waktu berjalan (detik) yang di-update tiap frame — dipakai bersama oleh semua efek. */
@Composable
private fun waktuAnimasi(kunci: Any?, aktif: Boolean): Float {
    var waktu by remember(kunci) { mutableFloatStateOf(0f) }
    LaunchedEffect(kunci, aktif) {
        if (!aktif) return@LaunchedEffect
        val mulai = withFrameNanos { it }
        while (true) {
            withFrameNanos { sekarang -> waktu = (sekarang - mulai) / 1_000_000_000f }
        }
    }
    return waktu
}

/* ================================================================================== partikel == */

/**
 * Kumpulan angka acak yang sudah jadi.
 *
 * Dibuat sekali per tema lalu dipakai ulang setiap gambar. Karena tidak ada alokasi di dalam
 * `Canvas`, animasinya tetap ringan walau efeknya banyak.
 */
private class Bintang(seed: Long) {
    val acak = Random(seed)
    val n = 90
    val x = FloatArray(n)
    val y = FloatArray(n)
    val r = FloatArray(n)
    val fase = FloatArray(n)
    val kecepatan = FloatArray(n)
    val sudut = FloatArray(n)
    val putaran = FloatArray(n)
    val ukuran = FloatArray(n)

    init {
        for (i in 0 until n) {
            x[i] = acak.nextFloat()
            y[i] = acak.nextFloat()
            r[i] = 0.6f + acak.nextFloat() * 2.4f
            fase[i] = acak.nextFloat() * 6.28f
            kecepatan[i] = 0.4f + acak.nextFloat() * 1.8f
            sudut[i] = acak.nextFloat() * 6.28f
            putaran[i] = (acak.nextFloat() - 0.5f) * 2.4f
            ukuran[i] = 3f + acak.nextFloat() * 7f
        }
    }

    /** Nilai pecahan 0..1 yang stabil untuk indeks ke-i (tanpa alokasi). */
    fun f(i: Int): Float = x[i]
}

/** Titik yang berdenyut seperti bintang. */
private fun DrawScope.bintangBerkelip(t: Float, warna: Color, intensitas: Float = 1f) {
    val n = 60
    for (i in 0 until n) {
        val px = ((i * 37) % 100) / 100f
        val py = ((i * 53) % 100) / 100f
        val denyut = (sin(t * (0.6f + (i % 5) * 0.21f) + i) + 1f) / 2f
        val alfa = (0.10f + 0.55f * denyut) * intensitas
        val rr = (0.8f + (i % 4) * 0.7f)
        drawCircle(
            color = warna.copy(alpha = alfa.coerceIn(0f, 1f)),
            radius = rr,
            center = Offset(px * size.width, py * size.height),
        )
    }
}

/* ==================================================================================== efek == */

/**
 * Menggambar animasi sesuai [tema] pada [scope].
 *
 * Tipe balikan ditulis eksplisit (`Unit`) — tanpa itu, cabang [EfekChat.CAMPUR] yang memanggil
 * fungsi ini lagi membuat penyimpul tipe Kotlin berputar-putar ("recursive problem").
 */
private fun gambarEfek(tema: TemaChat, t: Float, b: Bintang, scope: DrawScope): Unit = with(scope) {
    when (tema.efek) {
        EfekChat.HALUS -> Unit

        EfekChat.BINTANG -> {
            bintangBerkelip(t, tema.aksen, 1.1f)
            // Bokeh jauh: lingkaran besar dengan alfa sangat kecil.
            for (i in 0 until 7) {
                val px = (((i * 29) % 97) / 97f) * size.width
                val py = (((i * 61) % 89) / 89f) * size.height
                drawCircle(
                    color = tema.aksen.copy(alpha = 0.05f),
                    radius = 26f + (i % 3) * 16f,
                    center = Offset(px, py),
                )
            }
        }

        EfekChat.AURORA -> {
            val warna = listOf(
                tema.aksen.copy(alpha = 0.20f),
                tema.ke.copy(alpha = 0.16f),
                tema.dari.copy(alpha = 0.20f),
            )
            for (pita in 0 until 3) {
                val dasar = size.height * (0.18f + pita * 0.24f)
                val path = Path()
                path.moveTo(0f, dasar)
                val langkah = size.width / 6f
                for (i in 0..6) {
                    val px = i * langkah
                    val py = dasar + sin(t * 0.55f + i * 0.9f + pita * 1.7f) * size.height * 0.06f
                    path.lineTo(px, py)
                }
                for (i in 6 downTo 0) {
                    val px = i * langkah
                    val py = dasar + size.height * 0.16f +
                        sin(t * 0.45f + i * 0.8f + pita * 1.2f) * size.height * 0.05f
                    path.lineTo(px, py)
                }
                path.close()
                drawPath(path, warna[pita])
            }
        }

        EfekChat.SAKURA -> {
            val jumlah = 26
            for (i in 0 until jumlah) {
                val kecepatan = 0.05f + (i % 6) * 0.012f
                val turun = ((t * kecepatan + b.x[i]) % 1f)
                val py = turun * size.height
                val px = ((b.y[i] + sin(t * 0.7f + i) * 0.045f) % 1f) * size.width
                val putar = t * b.putaran[i] + b.sudut[i]
                rotate(degrees = putar * 57.3f, pivot = Offset(px, py)) {
                    drawOval(
                        color = tema.aksen.copy(alpha = 0.55f),
                        topLeft = Offset(px - 5f, py - 3f),
                        size = Size(10f, 6f),
                    )
                }
            }
        }

        EfekChat.KOMET -> {
            val jumlah = 6
            for (i in 0 until jumlah) {
                val maju = ((t * (0.22f + i * 0.05f) + b.x[i]) % 1.4f) - 0.2f
                val px = maju * size.width
                val py = (b.y[i] * 0.5f + 0.08f * i) * size.height
                val panjang = 70f + i * 12f
                drawLine(
                    brush = Brush.linearGradient(
                        listOf(Color.Transparent, tema.aksen.copy(alpha = 0.85f)),
                        start = Offset(px - panjang, py - panjang * 0.35f),
                        end = Offset(px, py),
                    ),
                    start = Offset(px - panjang, py - panjang * 0.35f),
                    end = Offset(px, py),
                    strokeWidth = 2.2f,
                )
                drawCircle(tema.aksen.copy(alpha = 0.9f), radius = 2.4f, center = Offset(px, py))
            }
            bintangBerkelip(t, tema.aksen, 0.7f)
        }

        EfekChat.MATRIX -> {
            val kolom = 22
            val lebar = size.width / kolom
            for (i in 0 until kolom) {
                val kecepatan = 0.12f + (i % 5) * 0.035f
                val kepala = ((t * kecepatan + b.x[i]) % 1f) * size.height
                val ekor = 16
                for (j in 0 until ekor) {
                    val py = kepala - j * (size.height * 0.022f)
                    if (py < -10f || py > size.height + 10f) continue
                    val alfa = (1f - j / ekor.toFloat()) * 0.5f
                    val tinggi = size.height * 0.018f
                    drawRect(
                        color = tema.aksen.copy(alpha = alfa),
                        topLeft = Offset(i * lebar + lebar * 0.25f, py),
                        size = Size(lebar * 0.5f, tinggi),
                    )
                }
            }
            // Garis pindai tipis agar terasa "layar".
            var y = 0f
            while (y < size.height) {
                drawRect(
                    color = Color.White.copy(alpha = 0.02f),
                    topLeft = Offset(0f, y),
                    size = Size(size.width, 1f),
                )
                y += 4f
            }
        }

        EfekChat.KILAU -> {
            val jumlah = 22
            for (i in 0 until jumlah) {
                val daur = (t * (0.5f + (i % 5) * 0.18f) + b.x[i] * 7f) % 2f
                val alfa = if (daur < 1f) daur else 2f - daur
                val px = b.y[i] * size.width
                val py = b.fase[i] / 6.28f * size.height
                val s = 4f + (i % 4) * 3f
                val warna = tema.aksen.copy(alpha = (alfa * 0.85f).coerceIn(0f, 1f))
                // Bintang empat sudut: dua garis tipis bersilang.
                drawLine(warna, Offset(px - s, py), Offset(px + s, py), strokeWidth = 1.4f)
                drawLine(warna, Offset(px, py - s), Offset(px, py + s), strokeWidth = 1.4f)
                drawCircle(warna, radius = 1.1f, center = Offset(px, py))
            }
        }

        EfekChat.KONFETI -> {
            val jumlah = 34
            val warna = listOf(
                tema.aksen, tema.ke, tema.dari,
                Color(0xFFFFE066), Color(0xFF7BF1FF), Color(0xFFFF8BC4),
            )
            for (i in 0 until jumlah) {
                val kecepatan = 0.10f + (i % 7) * 0.022f
                val py = ((t * kecepatan + b.x[i]) % 1f) * size.height
                val px = ((b.y[i] + sin(t * 1.1f + i * 0.9f) * 0.03f) % 1f) * size.width
                val putar = (t * 2.2f * b.putaran[i]) * 57.3f
                rotate(degrees = putar, pivot = Offset(px, py)) {
                    drawRect(
                        color = warna[i % warna.size].copy(alpha = 0.75f),
                        topLeft = Offset(px - 4f, py - 2f),
                        size = Size(8f, 4f),
                    )
                }
            }
        }

        EfekChat.KEMBANG_API -> {
            val ledakan = 4
            for (l in 0 until ledakan) {
                val daur = ((t * 0.35f + l * 0.25f + b.x[l]) % 1f)
                if (daur > 0.62f) continue
                val pusat = Offset(
                    size.width * (0.15f + b.y[l] * 0.7f),
                    size.height * (0.12f + (b.fase[l] / 6.28f) * 0.42f),
                )
                val alfa = (1f - daur / 0.62f).coerceIn(0f, 1f)
                val jari = 12f + daur * size.minDimension * 0.22f
                val sinar = 14
                for (j in 0 until sinar) {
                    val a = (j / sinar.toFloat()) * 2f * PI.toFloat()
                    val akhir = Offset(pusat.x + cos(a) * jari, pusat.y + sin(a) * jari)
                    drawLine(
                        color = tema.aksen.copy(alpha = alfa * 0.8f),
                        start = pusat,
                        end = akhir,
                        strokeWidth = 1.6f,
                    )
                }
                drawCircle(
                    color = tema.aksen.copy(alpha = alfa * 0.35f),
                    radius = jari * 0.45f,
                    center = pusat,
                )
            }
        }

        EfekChat.SALJU -> {
            val jumlah = 40
            for (i in 0 until jumlah) {
                val kecepatan = 0.035f + (i % 6) * 0.010f
                val py = ((t * kecepatan + b.x[i]) % 1f) * size.height
                val px = ((b.y[i] + sin(t * 0.5f + i * 0.6f) * 0.03f) % 1f) * size.width
                val r = 1.2f + (i % 5) * 0.9f
                drawCircle(
                    color = tema.aksen.copy(alpha = 0.55f),
                    radius = r,
                    center = Offset(px, py),
                )
            }
        }

        EfekChat.KRISTAL -> {
            val jumlah = 12
            for (i in 0 until jumlah) {
                val daur = ((t * 0.16f + b.x[i]) % 1f)
                val tumbuh = if (daur < 0.5f) daur * 2f else (1f - daur) * 2f
                val pusat = Offset(b.y[i] * size.width, (b.fase[i] / 6.28f) * size.height)
                val r = 6f + tumbuh * 22f
                val alfa = tumbuh * 0.5f
                val path = Path()
                for (j in 0 until 6) {
                    val a = (j / 6f) * 2f * PI.toFloat() - PI.toFloat() / 2f
                    val px = pusat.x + cos(a) * r
                    val py = pusat.y + sin(a) * r
                    if (j == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                path.close()
                drawPath(path, tema.aksen.copy(alpha = alfa), style = Stroke(width = 1.4f))
            }
            val jumlahSalju = 18
            for (i in 0 until jumlahSalju) {
                val py = ((t * 0.04f + b.x[i]) % 1f) * size.height
                val px = b.y[i] * size.width
                drawCircle(tema.aksen.copy(alpha = 0.35f), 1.6f, Offset(px, py))
            }
        }

        EfekChat.ROKET -> {
            val jumlah = 5
            for (i in 0 until jumlah) {
                val daur = ((t * 0.20f + i * 0.2f + b.x[i]) % 1.2f)
                if (daur > 1f) continue
                val px = size.width * (0.12f + b.y[i] * 0.76f)
                val py = size.height * (1.05f - daur)
                val panjang = 90f
                drawLine(
                    brush = Brush.linearGradient(
                        listOf(Color.Transparent, tema.aksen.copy(alpha = 0.7f)),
                        start = Offset(px, py + panjang),
                        end = Offset(px, py),
                    ),
                    start = Offset(px, py + panjang),
                    end = Offset(px, py),
                    strokeWidth = 2.6f,
                )
                drawCircle(tema.aksen.copy(alpha = 0.9f), 3f, Offset(px, py))
                // Asap: lingkaran besar memudar di belakang.
                for (s in 1..4) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.05f),
                        radius = 8f + s * 6f,
                        center = Offset(px + sin(t * 2f + s) * 5f, py + panjang * (0.25f * s)),
                    )
                }
            }
        }

        EfekChat.PLASMA -> {
            val jumlah = 8
            for (i in 0 until jumlah) {
                val px = size.width * (0.5f + 0.42f * sin(t * 0.35f + i * 1.3f))
                val py = size.height * (0.5f + 0.42f * cos(t * 0.28f + i * 0.9f))
                val r = size.minDimension * (0.06f + (i % 4) * 0.035f)
                drawCircle(
                    color = tema.aksen.copy(alpha = 0.16f),
                    radius = r,
                    center = Offset(px, py),
                )
                drawCircle(
                    color = tema.ke.copy(alpha = 0.10f),
                    radius = r * 1.6f,
                    center = Offset(px, py),
                )
            }
            // Busur: garis tipis dari pusat ke tepi.
            val pusat = Offset(size.width / 2f, size.height / 2f)
            for (i in 0 until 6) {
                val a = t * 0.6f + i * 1.05f
                drawLine(
                    color = tema.aksen.copy(alpha = 0.18f),
                    start = pusat,
                    end = Offset(
                        pusat.x + cos(a) * size.minDimension * 0.55f,
                        pusat.y + sin(a) * size.minDimension * 0.55f,
                    ),
                    strokeWidth = 1.2f,
                )
            }
        }

        EfekChat.PUSARAN -> {
            val pusat = Offset(size.width / 2f, size.height * 0.45f)
            val jumlah = 30
            for (i in 0 until jumlah) {
                val daur = ((t * 0.18f + b.x[i]) % 1f)
                val jarak = size.minDimension * 0.65f * (1f - daur)
                val a = t * (1.1f + (i % 4) * 0.3f) + i * 0.5f
                val px = pusat.x + cos(a) * jarak
                val py = pusat.y + sin(a) * jarak * 0.62f
                drawCircle(
                    color = tema.aksen.copy(alpha = (daur * 0.7f).coerceIn(0f, 1f)),
                    radius = 1.6f + daur * 2f,
                    center = Offset(px, py),
                )
            }
        }

        EfekChat.PELANGI -> {
            for (pita in 0 until 5) {
                val warna = Color.hsv(((t * 24f + pita * 62f) % 360f), 0.55f, 0.95f)
                val dasar = size.height * (0.12f + pita * 0.17f)
                val path = Path()
                path.moveTo(0f, dasar)
                val langkah = size.width / 5f
                for (i in 0..5) {
                    val px = i * langkah
                    val py = dasar + sin(t * 0.4f + i * 0.8f + pita) * size.height * 0.05f
                    path.lineTo(px, py)
                }
                for (i in 5 downTo 0) {
                    val px = i * langkah
                    val py = dasar + size.height * 0.10f +
                        sin(t * 0.35f + i * 0.7f + pita) * size.height * 0.04f
                    path.lineTo(px, py)
                }
                path.close()
                drawPath(path, warna.copy(alpha = 0.18f))
            }
        }

        EfekChat.GELEMBUNG -> {
            val jumlah = 26
            for (i in 0 until jumlah) {
                val kecepatan = 0.05f + (i % 6) * 0.014f
                val daur = ((t * kecepatan + b.x[i]) % 1f)
                val py = size.height * (1.05f - daur)
                val px = ((b.y[i] + sin(t * 0.9f + i) * 0.03f) % 1f) * size.width
                val r = 3f + (i % 5) * 2.4f
                drawCircle(
                    color = tema.aksen.copy(alpha = 0.30f),
                    radius = r,
                    center = Offset(px, py),
                    style = Stroke(width = 1.2f),
                )
            }
            // Gelombang beraksen di kaki layar.
            val path = Path()
            path.moveTo(0f, size.height)
            val langkah = size.width / 4f
            for (i in 0..4) {
                path.lineTo(
                    i * langkah,
                    size.height * 0.86f + sin(t * 0.8f + i * 1.2f) * 14f,
                )
            }
            path.lineTo(size.width, size.height)
            path.close()
            drawPath(path, tema.ke.copy(alpha = 0.14f))
        }

        EfekChat.NOT -> {
            val jumlah = 12
            for (i in 0 until jumlah) {
                val daur = ((t * 0.13f + b.x[i]) % 1f)
                val py = size.height * (1.05f - daur)
                val px = ((b.y[i] + sin(t * 0.5f + i) * 0.05f) % 1f) * size.width
                val alfa = (1f - daur).coerceIn(0f, 1f) * 0.65f
                val warna = tema.aksen.copy(alpha = alfa)
                // Not: kepala bulat + tiang + bendera.
                drawCircle(warna, radius = 4f, center = Offset(px, py))
                drawLine(warna, Offset(px + 3.6f, py), Offset(px + 3.6f, py - 16f), strokeWidth = 1.6f)
                drawLine(warna, Offset(px + 3.6f, py - 16f), Offset(px + 8f, py - 13f), strokeWidth = 1.6f)
            }
        }

        EfekChat.LAMPU -> {
            // Tali melengkung dengan titik lampu berkedip.
            val jumlah = 14
            val path = Path()
            path.moveTo(0f, size.height * 0.08f)
            val langkah = size.width / (jumlah - 1)
            for (i in 0 until jumlah) {
                val px = i * langkah
                val py = size.height * 0.08f + sin(i * 0.8f) * size.height * 0.04f
                path.lineTo(px, py)
            }
            drawPath(path, Color.White.copy(alpha = 0.12f), style = Stroke(width = 1f))
            for (i in 0 until jumlah) {
                val px = i * langkah
                val py = size.height * 0.08f + sin(i * 0.8f) * size.height * 0.04f + 6f
                val denyut = (sin(t * 2.4f + i * 0.9f) + 1f) / 2f
                val warna = if (i % 3 == 0) tema.aksen else if (i % 3 == 1) tema.ke else Color(0xFFFFE066)
                drawCircle(warna.copy(alpha = 0.20f + 0.5f * denyut), radius = 9f, center = Offset(px, py))
                drawCircle(warna.copy(alpha = 0.9f), radius = 3f, center = Offset(px, py))
            }
        }

        EfekChat.HATI -> {
            val jumlah = 10
            for (i in 0 until jumlah) {
                val daur = ((t * 0.14f + b.x[i]) % 1f)
                val py = size.height * (1.05f - daur)
                val px = ((b.y[i] + sin(t * 0.6f + i) * 0.04f) % 1f) * size.width
                val denyut = 0.75f + 0.25f * sin(t * 3f + i)
                val s = (5f + (i % 4) * 2.6f) * denyut
                val alfa = (1f - daur).coerceIn(0f, 1f) * 0.7f
                drawHati(Offset(px, py), s, tema.aksen.copy(alpha = alfa))
            }
        }

        EfekChat.PETIR -> {
            // Kilatan muncul sesaat setiap ~2,4 detik.
            val daur = (t % 2.4f)
            if (daur < 0.28f) {
                val alfa = (1f - daur / 0.28f)
                drawRect(
                    color = tema.aksen.copy(alpha = alfa * 0.16f),
                    topLeft = Offset.Zero,
                    size = size,
                )
                val path = Path()
                var px = size.width * (0.25f + b.x[0] * 0.5f)
                var py = 0f
                path.moveTo(px, py)
                var i = 0
                while (py < size.height * 0.8f) {
                    px += (b.y[i % b.n] - 0.5f) * size.width * 0.10f
                    py += size.height * 0.09f
                    path.lineTo(px, py)
                    i++
                }
                drawPath(path, tema.aksen.copy(alpha = alfa), style = Stroke(width = 2.2f))
            }
        }

        EfekChat.BARA -> {
            // Cahaya hangat di kaki layar.
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color.Transparent, tema.aksen.copy(alpha = 0.13f)),
                    startY = size.height * 0.55f,
                    endY = size.height,
                ),
            )
            val jumlah = 34
            for (i in 0 until jumlah) {
                val kecepatan = 0.10f + (i % 7) * 0.020f
                val daur = ((t * kecepatan + b.x[i]) % 1f)
                val py = size.height * (1.02f - daur)
                val px = ((b.y[i] + sin(t * 1.4f + i * 0.7f) * 0.035f) % 1f) * size.width
                val kelip = 0.6f + 0.4f * sin(t * 6f + i * 2f)
                val r = (1.2f + (i % 4) * 1.1f) * kelip
                drawCircle(
                    color = tema.aksen.copy(alpha = (daur * 0.85f).coerceIn(0f, 1f)),
                    radius = r,
                    center = Offset(px, py),
                )
            }
        }

        EfekChat.GLITCH -> {
            bintangBerkelip(t, tema.aksen, 0.5f)
            // Pita pindai yang bergeser mendatar.
            val pita = 9
            for (i in 0 until pita) {
                val y = ((t * (0.06f + (i % 4) * 0.02f) + b.x[i]) % 1f) * size.height
                val tinggi = 2f + (i % 3) * 2f
                val geser = sin(t * 3f + i * 1.7f) * 14f
                drawRect(
                    color = tema.aksen.copy(alpha = 0.16f),
                    topLeft = Offset(geser, y),
                    size = Size(size.width, tinggi),
                )
                if (i % 3 == 0) {
                    drawRect(
                        color = tema.ke.copy(alpha = 0.10f),
                        topLeft = Offset(-geser, y + tinggi * 3f),
                        size = Size(size.width * 0.6f, tinggi),
                    )
                }
            }
            // Sapuan laser diagonal tipis.
            for (i in 0 until 4) {
                val a = t * 0.5f + i * 1.3f
                drawLine(
                    color = tema.aksen.copy(alpha = 0.13f),
                    start = Offset(0f, size.height * (0.2f + i * 0.2f)),
                    end = Offset(size.width, size.height * (0.2f + i * 0.2f) + sin(a) * 90f),
                    strokeWidth = 1.2f,
                )
            }
        }

        EfekChat.RUNE -> {
            val pusat = Offset(size.width / 2f, size.height * 0.42f)
            bintangBerkelip(t, tema.aksen, 0.6f)
            // Dua cincin berputar berlawanan arah.
            for (cincin in 0 until 2) {
                val r = size.minDimension * (0.22f + cincin * 0.13f)
                val jumlahRune = 10 + cincin * 4
                val arah = if (cincin == 0) 1f else -1f
                for (i in 0 until jumlahRune) {
                    val a = arah * t * 0.4f + (i / jumlahRune.toFloat()) * 2f * PI.toFloat()
                    val px = pusat.x + cos(a) * r
                    val py = pusat.y + sin(a) * r * 0.75f
                    val putar = a * 57.3f
                    rotate(degrees = putar, pivot = Offset(px, py)) {
                        drawRect(
                            color = tema.aksen.copy(alpha = 0.35f),
                            topLeft = Offset(px - 3f, py - 3f),
                            size = Size(6f, 6f),
                        )
                    }
                }
                drawCircle(
                    color = tema.ke.copy(alpha = 0.10f),
                    radius = r,
                    center = pusat,
                    style = Stroke(width = 1f),
                )
            }
            drawCircle(tema.aksen.copy(alpha = 0.10f), size.minDimension * 0.13f, pusat)
        }

        EfekChat.KILAP -> {
            // Sapuan kilau yang berputar — meniru pantulan logam.
            val pusat = Offset(size.width / 2f, size.height * 0.35f)
            val radius = size.minDimension * 0.85f
            for (i in 0 until 3) {
                val a = t * 0.5f + i * 2.1f
                val ujung = Offset(pusat.x + cos(a) * radius, pusat.y + sin(a) * radius * 0.6f)
                drawLine(
                    brush = Brush.linearGradient(
                        listOf(Color.Transparent, tema.aksen.copy(alpha = 0.22f), Color.Transparent),
                        start = pusat,
                        end = ujung,
                    ),
                    start = pusat,
                    end = ujung,
                    strokeWidth = 26f,
                )
            }
            bintangBerkelip(t, tema.aksen, 0.5f)
        }

        EfekChat.TINTA -> {
            // Sapuan kuas: pita gelap yang melintas diagonal.
            for (i in 0 until 4) {
                val dasar = size.height * (0.15f + i * 0.22f)
                val geser = sin(t * 0.30f + i * 1.1f) * size.width * 0.10f
                val path = Path()
                path.moveTo(-40f + geser, dasar)
                path.cubicTo(
                    size.width * 0.3f + geser, dasar - 34f,
                    size.width * 0.7f + geser, dasar + 34f,
                    size.width + 40f + geser, dasar,
                )
                path.cubicTo(
                    size.width * 0.7f + geser, dasar + 10f,
                    size.width * 0.3f + geser, dasar - 10f,
                    -40f + geser, dasar,
                )
                drawPath(
                    path,
                    if (i % 2 == 0) Color.Black.copy(alpha = 0.35f)
                    else tema.aksen.copy(alpha = 0.12f),
                )
            }
        }

        EfekChat.CAMPUR -> {
            bintangBerkelip(t, tema.aksen, 0.9f)
            gambarEfek(tema.copy(efek = EfekChat.KOMET), t, b, this)
            gambarEfek(tema.copy(efek = EfekChat.KILAU), t, b, this)
            gambarEfek(tema.copy(efek = EfekChat.GELEMBUNG), t * 1.3f, b, this)
            gambarEfek(tema.copy(efek = EfekChat.PETIR), t * 1.7f, b, this)
        }
    }
}

/** Hati kecil: dua lengkung + sudut bawah, digambar sebagai path. */
private fun DrawScope.drawHati(pusat: Offset, s: Float, warna: Color) {
    val path = Path()
    path.moveTo(pusat.x, pusat.y + s * 0.9f)
    path.cubicTo(
        pusat.x - s * 1.4f, pusat.y - s * 0.2f,
        pusat.x - s * 0.5f, pusat.y - s * 1.2f,
        pusat.x, pusat.y - s * 0.35f,
    )
    path.cubicTo(
        pusat.x + s * 0.5f, pusat.y - s * 1.2f,
        pusat.x + s * 1.4f, pusat.y - s * 0.2f,
        pusat.x, pusat.y + s * 0.9f,
    )
    path.close()
    drawPath(path, warna)
}

/** Utilitas kecil: menimpa warna tembus pandang ke dasar gelap agar hasilnya tetap pekat. */
private fun Color.compositeOver(bawah: Color): Color = Color(
    red = red * alpha + bawah.red * (1f - alpha),
    green = green * alpha + bawah.green * (1f - alpha),
    blue = blue * alpha + bawah.blue * (1f - alpha),
    alpha = 1f,
)

/** Dipakai oleh layar pemilihan tema untuk memamerkan efeknya dalam kotak kecil. */
@Composable
fun TemaPratinjau(tema: TemaChat, modifier: Modifier = Modifier, aktif: Boolean = true) {
    ThemeBackdrop(tema = tema, modifier = modifier, aktif = aktif)
}

/**
 * Modifier latar layar bertema — ganti langsung `.background(Color.Black)` di layar obrolan.
 *
 * Menggambar hitam pekat + gradasi + animasi tema **di belakang** konten tanpa menjadi anak layout,
 * jadi tidak menggeser maupun memakan ruang apa pun. Warna tetap gelap supaya teks selalu terbaca.
 */
@Composable
fun Modifier.latarTema(tema: TemaChat, aktif: Boolean = true): Modifier {
    val waktu = waktuAnimasi(tema.id, aktif)
    val bintang = remember(tema.id) { Bintang(seed = tema.id.hashCode().toLong()) }
    return this.then(Modifier.drawBehind { gambarLatarTema(tema, waktu, bintang) })
}

/** Benar bila tema punya animasi (dipakai untuk memberi label di daftar pilihan). */
fun TemaChat.beranimasi(): Boolean = efek != EfekChat.HALUS
