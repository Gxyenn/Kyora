package com.kyora.app.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import com.kyora.app.ui.components.Button
import androidx.compose.material3.ButtonDefaults
import com.kyora.app.ui.components.Icon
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraBackground
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt

/**
 * **Layar atur foto profil** — layar penuh untuk memposisikan & memperbesar foto sebelum dipakai.
 *
 * Muncul otomatis setelah memilih foto dari galeri. Pengguna bisa mencubit untuk zoom dan menggeser
 * untuk memposisikan; lingkaran pratinjau di tengah menunjukkan bagian yang akan dipakai. Tombol
 * **ceklis** memotong bagian di dalam lingkaran dan mengembalikannya lewat `onSelesai(File)`.
 */
@Composable
fun AvatarCropScreen(
    sumber: Uri,
    onBatal: () -> Unit,
    onSelesai: (File) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Bitmap sumber dimuat sekali (di-sampel ke ukuran wajar supaya tidak boros memori).
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(sumber) {
        withContext(Dispatchers.IO) {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(sumber)?.use { BitmapFactory.decodeStream(it, null, opts) }
            var sampel = 1
            while (maxOf(opts.outWidth, opts.outHeight) / sampel > 2048) sampel *= 2
            val o = BitmapFactory.Options().apply { inSampleSize = sampel }
            context.contentResolver.openInputStream(sumber)?.use { bitmap = com.kyora.app.data.ImageUpload.sesuaikanOrientasi(context, sumber, BitmapFactory.decodeStream(it, null, o)) }
        }
    }

    // Transformasi pengguna: skala (cubit) + geser.
    var skala by remember { mutableStateOf(1f) }
    var geser by remember { mutableStateOf(Offset.Zero) }
    var kanvas by remember { mutableStateOf(IntSize.Zero) }
    val state = rememberTransformableState { zoom, pan, _ ->
        skala = (skala * zoom).coerceIn(1f, 6f)
        geser += pan
    }

    var sibuk by remember { mutableStateOf(false) }

    fun radiusLingkaran(): Float = minOf(kanvas.width, kanvas.height) * 0.34f

    fun potongDanSelesai() {
        val bmp = bitmap ?: return
        sibuk = true
        scope.launch {
            val hasil = withContext(Dispatchers.IO) {
                // Hitung rect sumber yang tampil di dalam lingkaran:
                // gambar digambar "center-crop" (ContentScale.Crop) lalu diskalakan `skala`
                // dan digeser `geser` (dalam px layar). Bagian sumber di bawah lingkaran =
                // kebalikan dari transformasi itu.
                val layarW = kanvas.width.toFloat().coerceAtLeast(1f)
                val layarH = kanvas.height.toFloat().coerceAtLeast(1f)
                val r = radiusLingkaran()

                // Skala dasar pratinjau sama seperti yang digambar: lingkaran (2r) adalah "dasar"
                // gambar — lebar/tinggi tampilan = dasar * rasio, sehingga px layar per px sumber:
                val dasar = r * 2f
                val rasio = bmp.width.toFloat() / bmp.height.toFloat()
                val lebarTampil = if (rasio >= 1f) dasar * rasio else dasar
                val tinggiTampil = if (rasio >= 1f) dasar else dasar / rasio
                val skalaDasar = maxOf(lebarTampil / bmp.width, tinggiTampil / bmp.height)
                val totalSkala = skalaDasar * skala

                // Tengah gambar tampil di tengah kanvas + geser.
                val cx = layarW / 2f + geser.x
                val cy = layarH / 2f + geser.y

                val sisiLayar = r * 2f
                val sisiSrc = sisiLayar / totalSkala
                val srcCx = bmp.width / 2f + (layarW / 2f - cx) / totalSkala
                val srcCy = bmp.height / 2f + (layarH / 2f - cy) / totalSkala

                val left = (srcCx - sisiSrc / 2f).coerceIn(0f, (bmp.width - sisiSrc).coerceAtLeast(0f))
                val top = (srcCy - sisiSrc / 2f).coerceIn(0f, (bmp.height - sisiSrc).coerceAtLeast(0f))
                val w = sisiSrc.coerceAtMost(bmp.width - left).roundToInt().coerceAtLeast(1)
                val h = sisiSrc.coerceAtMost(bmp.height - top).roundToInt().coerceAtLeast(1)

                val potongan = Bitmap.createBitmap(bmp, left.roundToInt(), top.roundToInt(), w, h)
                // Output persegi 512px — cukup untuk avatar, hemat kuota unggahan.
                val keluar = Bitmap.createScaledBitmap(potongan, 512, 512, true)
                val file = File(context.cacheDir, "avatar_edit_${System.currentTimeMillis()}.jpg")
                FileOutputStream(file).use { keluar.compress(Bitmap.CompressFormat.JPEG, 90, it) }
                file
            }
            sibuk = false
            onSelesai(hasil)
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(com.kyora.app.ui.theme.KyoraBackground)
            .statusBarsPadding(),
    ) {
        Column(Modifier.fillMaxSize()) {
            // Topbar
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBatal) {
                    Icon(KyoraIcons.ArrowBack, contentDescription = "Kembali", tint = KyoraForeground)
                }
                Column {
                    Text("Atur Foto", color = KyoraForeground, fontSize = 15.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                    Text("Cubit untuk memperbesar, geser untuk memposisikan", color = KyoraMutedForeground, fontSize = 10.sp)
                }
            }

            // Kanvas pratinjau
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .onSizeChanged { kanvas = it }
                    .transformable(state),
            ) {
                bitmap?.let { bmp ->
                    // Gambar digambar dengan skala dasar yang MEMUATI lingkaran (bukan memuati
                    // seluruh layar) — supaya hasil potongan = apa yang terlihat di lingkaran,
                    // tanpa zoom tambahan tak perlu.
                    val dasar = radiusLingkaran() * 2f
                    val rasio = bmp.width.toFloat() / bmp.height.toFloat()
                    val lebarDasar = if (rasio >= 1f) dasar * rasio else dasar
                    val tinggiDasar = if (rasio >= 1f) dasar else dasar / rasio
                    AsyncImage(
                        model = bmp,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .width(with(LocalDensity.current) { lebarDasar.toDp() })
                            .height(with(LocalDensity.current) { tinggiDasar.toDp() })
                            .graphicsLayerCompat(skala, geser),
                    )
                }
                // Topeng gelap + lingkaran pratinjau.
                Canvas(Modifier.fillMaxSize()) {
                    val r = radiusLingkaran()
                    val c = Offset(size.width / 2f, size.height / 2f)
                    // Empat persegi gelap di sekeliling lingkaran.
                    val luar = Path().apply {
                        addRect(Rect(Offset.Zero, size))
                        addOval(Rect(c - Offset(r, r), Size(r * 2, r * 2)))
                        fillType = androidx.compose.ui.graphics.PathFillType.EvenOdd
                    }
                    drawPath(luar, Color(0xB3000000))
                    drawCircle(Color.White.copy(alpha = 0.9f), r, c, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
                }
            }

            // Bawah: tombol batal & ceklis
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onBatal, enabled = !sibuk) {
                    Text("Batal", color = KyoraMutedForeground, fontSize = 13.sp)
                }
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = { potongDanSelesai() },
                    enabled = bitmap != null && !sibuk,
                    colors = ButtonDefaults.buttonColors(containerColor = com.kyora.app.ui.theme.KyoraAksiIsi),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    if (sibuk) {
                        Text("Memotong…", color = Color.White, fontSize = 12.5.sp)
                    } else {
                        Icon(KyoraIcons.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Gunakan Foto", color = Color.White, fontSize = 12.5.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/** Helper kecil: graphicsLayer dengan skala + translasi. */
private fun Modifier.graphicsLayerCompat(skala: Float, geser: Offset): Modifier =
    this.graphicsLayer {
        scaleX = skala
        scaleY = skala
        translationX = geser.x
        translationY = geser.y
    }
