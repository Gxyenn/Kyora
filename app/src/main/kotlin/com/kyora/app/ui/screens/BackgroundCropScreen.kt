package com.kyora.app.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt

/** Pilihan bentuk/ukuran hasil background. */
private data class RasioBackground(val label: String, val rasio: Float) {
    companion object {
        val SEMUA = listOf(
            RasioBackground("16:9", 16f / 9f),
            RasioBackground("4:3", 4f / 3f),
            RasioBackground("1:1", 1f),
        )
    }
}

/**
 * **Atur background** — mirip layar atur foto, tetapi bingkainya persegi panjang.
 *
 * Pengguna bisa memilih rasio (16:9, 4:3, 1:1), mencubit untuk memperbesar, dan menggeser
 * untuk memposisikan. Hasilnya dipotong sesuai bingkai lalu diunggah sebagai gambar.
 * GIF/MP4 tidak melewati layar ini karena memotongnya akan menghilangkan animasinya.
 */
@Composable
fun BackgroundCropScreen(
    sumber: Uri,
    onBatal: () -> Unit,
    onSelesai: (File) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var rasio by remember { mutableStateOf(RasioBackground.SEMUA.first()) }

    LaunchedEffect(sumber) {
        withContext(Dispatchers.IO) {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(sumber)?.use { BitmapFactory.decodeStream(it, null, opts) }
            var sampel = 1
            while (maxOf(opts.outWidth, opts.outHeight) / sampel > 2560) sampel *= 2
            val o = BitmapFactory.Options().apply { inSampleSize = sampel }
            context.contentResolver.openInputStream(sumber)?.use { bitmap = BitmapFactory.decodeStream(it, null, o) }
        }
    }

    var skala by remember { mutableStateOf(1f) }
    var geser by remember { mutableStateOf(Offset.Zero) }
    var kanvas by remember { mutableStateOf(IntSize.Zero) }
    val state = rememberTransformableState { zoom, pan, _ ->
        skala = (skala * zoom).coerceIn(1f, 6f)
        geser += pan
    }
    var sibuk by remember { mutableStateOf(false) }

    fun frameSize(): Pair<Float, Float> {
        val w = kanvas.width.toFloat().coerceAtLeast(1f)
        val h = kanvas.height.toFloat().coerceAtLeast(1f)
        var fw = w * 0.92f
        var fh = fw / rasio.rasio
        val maxH = h * 0.72f
        if (fh > maxH) {
            fh = maxH
            fw = fh * rasio.rasio
        }
        return fw to fh
    }

    fun potong() {
        val bmp = bitmap ?: return
        sibuk = true
        scope.launch {
            val hasil = withContext(Dispatchers.IO) {
                val w = kanvas.width.toFloat().coerceAtLeast(1f)
                val h = kanvas.height.toFloat().coerceAtLeast(1f)
                val (fw, fh) = frameSize()

                // Ukuran gambar dasar: "cover" bingkai, lalu dikali skala pengguna.
                val r = bmp.width.toFloat() / bmp.height.toFloat()
                val baseW = if (r >= rasio.rasio) fh * r else fw
                val baseH = if (r >= rasio.rasio) fh else fw / r
                val totalSkala = (baseW / bmp.width) * skala

                val srcW = fw / totalSkala
                val srcH = fh / totalSkala
                // Geser layar → kebalikannya di koordinat sumber.
                val srcCx = bmp.width / 2f - geser.x / totalSkala
                val srcCy = bmp.height / 2f - geser.y / totalSkala

                val left = (srcCx - srcW / 2f).coerceIn(0f, (bmp.width - srcW).coerceAtLeast(0f))
                val top = (srcCy - srcH / 2f).coerceIn(0f, (bmp.height - srcH).coerceAtLeast(0f))
                val cw = srcW.coerceAtMost(bmp.width - left).roundToInt().coerceAtLeast(1)
                val ch = srcH.coerceAtMost(bmp.height - top).roundToInt().coerceAtLeast(1)

                val potongan = Bitmap.createBitmap(bmp, left.roundToInt(), top.roundToInt(), cw, ch)
                // Simpan maksimal 1600px lebar — tajam di HP, tetap hemat kuota.
                val outW = minOf(1600, cw)
                val outH = (outW / rasio.rasio).roundToInt().coerceAtLeast(1)
                val keluar = Bitmap.createScaledBitmap(potongan, outW, outH, true)
                val file = File(context.cacheDir, "background_${System.currentTimeMillis()}.jpg")
                FileOutputStream(file).use { keluar.compress(Bitmap.CompressFormat.JPEG, 88, it) }
                file
            }
            sibuk = false
            onSelesai(hasil)
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xFF0B0913))
            .statusBarsPadding(),
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBatal) {
                    Icon(KyoraIcons.ArrowBack, contentDescription = "Kembali", tint = KyoraForeground)
                }
                Column {
                    Text("Atur Background", color = KyoraForeground, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text("Cubit untuk memperbesar, geser untuk memposisikan", color = KyoraMutedForeground, fontSize = 10.sp)
                }
            }

            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .onSizeChanged { kanvas = it }
                    .transformable(state),
            ) {
                bitmap?.let { bmp ->
                    val (fw, fh) = frameSize()
                    val r = bmp.width.toFloat() / bmp.height.toFloat()
                    val baseW = if (r >= rasio.rasio) fh * r else fw
                    val baseH = if (r >= rasio.rasio) fh else fw / r
                    AsyncImage(
                        model = bmp,
                        contentDescription = null,
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .width(with(LocalDensity.current) { baseW.toDp() })
                            .height(with(LocalDensity.current) { baseH.toDp() })
                            .graphicsLayer {
                                scaleX = skala
                                scaleY = skala
                                translationX = geser.x
                                translationY = geser.y
                            },
                    )
                }

                Canvas(Modifier.fillMaxSize()) {
                    val (fw, fh) = frameSize()
                    val kiri = (size.width - fw) / 2f
                    val atas = (size.height - fh) / 2f
                    val bingkai = Rect(Offset(kiri, atas), androidx.compose.ui.geometry.Size(fw, fh))
                    val luar = Path().apply {
                        addRect(Rect(Offset.Zero, size))
                        addRect(bingkai)
                        fillType = PathFillType.EvenOdd
                    }
                    drawPath(luar, Color(0xB3000000))
                    drawRect(
                        Color.White.copy(alpha = 0.9f),
                        topLeft = bingkai.topLeft,
                        size = bingkai.size,
                        style = Stroke(2.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
            }

            // Ukuran/rasio hasil — di bawah pratinjau, seperti kontrol di layar atur foto.
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Ukuran", color = KyoraMutedForeground, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                RasioBackground.SEMUA.forEach { opsi ->
                    val aktif = opsi == rasio
                    Text(
                        opsi.label,
                        color = if (aktif) Color.White else KyoraMutedForeground,
                        fontSize = 11.sp,
                        fontWeight = if (aktif) FontWeight.Bold else FontWeight.Medium,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (aktif) KyoraPrimary else Color.White.copy(alpha = 0.07f))
                            .border(
                                1.dp,
                                if (aktif) KyoraPrimary else Color.White.copy(alpha = 0.14f),
                                RoundedCornerShape(50),
                            )
                            .clickable { rasio = opsi }
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                    )
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onBatal, enabled = !sibuk) {
                    Text("Batal", color = KyoraMutedForeground, fontSize = 13.sp)
                }
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = { potong() },
                    enabled = bitmap != null && !sibuk,
                    colors = ButtonDefaults.buttonColors(containerColor = KyoraPrimary),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    if (sibuk) {
                        Text("Memotong…", color = Color.White, fontSize = 12.5.sp)
                    } else {
                        Icon(KyoraIcons.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Gunakan Background", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
