package com.kyora.app.push

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.ui.graphics.toArgb
import com.kyora.app.ui.components.bingkaiAvatarAktif
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Foto pengirim untuk notifikasi: bundar, bercincin sesuai bingkainya, dan berlencana sesuai
 * perannya (Developer = mahkota emas, admin = bintang biru).
 */
object FotoNotif {
    private const val SISI = 192

    fun gambar(foto: Bitmap?, nama: String, bingkai: String, peran: String): Bitmap {
        val hasil = Bitmap.createBitmap(SISI, SISI, Bitmap.Config.ARGB_8888)
        val kanvas = Canvas(hasil)
        val tengah = SISI / 2f
        val radius = SISI * 0.38f
        val cat = Paint(Paint.ANTI_ALIAS_FLAG)

        if (foto != null) {
            val shader = BitmapShader(foto, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            val skala = radius * 2f / min(foto.width, foto.height)
            val matriks = android.graphics.Matrix()
            matriks.setScale(skala, skala)
            matriks.postTranslate(tengah - foto.width * skala / 2f, tengah - foto.height * skala / 2f)
            shader.setLocalMatrix(matriks)
            cat.shader = shader
            kanvas.drawCircle(tengah, tengah, radius, cat)
            cat.shader = null
        } else {
            cat.color = 0xFF2563EB.toInt()
            kanvas.drawCircle(tengah, tengah, radius, cat)
            cat.color = -1
            cat.textSize = radius
            cat.textAlign = Paint.Align.CENTER
            cat.typeface = Typeface.DEFAULT_BOLD
            val huruf = nama.trim().firstOrNull()?.uppercase() ?: "?"
            kanvas.drawText(huruf, tengah, tengah - (cat.ascent() + cat.descent()) / 2f, cat)
        }

        // Cincin: potongan warna polos dari bingkai pilihan pengirim.
        val warna = bingkaiAvatarAktif(bingkai)?.warna?.map { it.toArgb() }
        val garis = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = SISI * 0.055f
            strokeCap = Paint.Cap.ROUND
        }
        val jari = radius + SISI * 0.055f
        val kotak = RectF(tengah - jari, tengah - jari, tengah + jari, tengah + jari)
        if (warna == null) {
            garis.color = 0xFF3B82F6.toInt()
            kanvas.drawOval(kotak, garis)
        } else {
            repeat(6) { i ->
                garis.color = warna[i % warna.size]
                kanvas.drawArc(kotak, i * 60f, 46f, false, garis)
            }
        }

        if (peran == "developer" || peran == "admin") {
            val x = SISI * 0.79f
            val y = SISI * 0.79f
            val r = SISI * 0.17f
            cat.color = 0xFF0E1523.toInt()
            kanvas.drawCircle(x, y, r * 1.18f, cat)
            cat.color = if (peran == "developer") 0xFFF59E0B.toInt() else 0xFF1D9BF0.toInt()
            kanvas.drawCircle(x, y, r, cat)
            cat.color = -1
            val ikon = Path()
            if (peran == "developer") {
                val titik = listOf(
                    -0.6f to 0.42f, -0.68f to -0.38f, -0.28f to -0.02f, 0f to -0.55f,
                    0.28f to -0.02f, 0.68f to -0.38f, 0.6f to 0.42f,
                )
                titik.forEachIndexed { i, (a, b) ->
                    if (i == 0) ikon.moveTo(x + a * r, y + b * r) else ikon.lineTo(x + a * r, y + b * r)
                }
            } else {
                repeat(10) { i ->
                    val sudut = -PI / 2 + i * PI / 5
                    val d = if (i % 2 == 0) r * 0.68f else r * 0.3f
                    val px = x + (cos(sudut) * d).toFloat()
                    val py = y + (sin(sudut) * d).toFloat()
                    if (i == 0) ikon.moveTo(px, py) else ikon.lineTo(px, py)
                }
            }
            ikon.close()
            kanvas.drawPath(ikon, cat)
        }
        return hasil
    }
}
