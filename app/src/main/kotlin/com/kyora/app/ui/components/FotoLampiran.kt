package com.kyora.app.ui.components

import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.imageLoader
import coil.request.ImageRequest
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.chatAksen
import java.io.File
import kotlin.math.roundToInt

/** Sisi terkecil kotak potong, sebagai pecahan sisi foto. */
private const val MIN_POTONG = 0.15f

/**
 * Pratinjau layar penuh sebuah lampiran, dengan mode potong.
 * [onCrop] menerima berkas hasil potongan; `null` = lampiran belum boleh dipotong.
 */
@Composable
fun PratinjauFoto(uri: Uri, onTutup: () -> Unit, onCrop: ((Uri) -> Unit)?) {
    val context = LocalContext.current
    var foto by remember(uri) { mutableStateOf<Bitmap?>(null) }
    var gagal by remember(uri) { mutableStateOf(false) }
    var memotong by remember { mutableStateOf(false) }
    // Kotak potong dalam pecahan 0..1 terhadap foto.
    var kotak by remember { mutableStateOf(Rect(0f, 0f, 1f, 1f)) }

    LaunchedEffect(uri) {
        val hasil = context.imageLoader.execute(
            ImageRequest.Builder(context).data(uri).allowHardware(false).size(2048).build(),
        )
        foto = (hasil.drawable as? BitmapDrawable)?.bitmap
        gagal = foto == null
    }

    Dialog(onDismissRequest = onTutup, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(Color.Black).systemBarsPadding().padding(16.dp)) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                val gambar = foto
                if (gambar == null) {
                    if (gagal) Text("Foto tidak bisa dibaca", color = Color.White, fontSize = 13.sp)
                    else KyoraFaceLoadingRing(size = 40.dp)
                } else {
                    Box(Modifier.aspectRatio(gambar.width.toFloat() / gambar.height)) {
                        Image(
                            gambar.asImageBitmap(),
                            contentDescription = "Pratinjau foto",
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier.fillMaxSize(),
                        )
                        if (memotong) {
                            Canvas(
                                Modifier
                                    .fillMaxSize()
                                    .pointerInput(Unit) {
                                        // 0..3 = sudut yang ditarik, 4 = geser seluruh kotak.
                                        var pegang = 4
                                        detectDragGestures(onDragStart = { p ->
                                            val sudut = listOf(
                                                Offset(kotak.left, kotak.top),
                                                Offset(kotak.right, kotak.top),
                                                Offset(kotak.left, kotak.bottom),
                                                Offset(kotak.right, kotak.bottom),
                                            ).map { Offset(it.x * size.width, it.y * size.height) }
                                            val dekat = sudut.indices.minByOrNull { (sudut[it] - p).getDistance() } ?: 0
                                            pegang = if ((sudut[dekat] - p).getDistance() <= 40.dp.toPx()) dekat else 4
                                        }) { perubahan, geser ->
                                            perubahan.consume()
                                            val dx = geser.x / size.width
                                            val dy = geser.y / size.height
                                            val k = kotak
                                            kotak = if (pegang == 4) {
                                                k.translate(
                                                    dx.coerceIn(-k.left, 1f - k.right),
                                                    dy.coerceIn(-k.top, 1f - k.bottom),
                                                )
                                            } else {
                                                val kiri = pegang == 0 || pegang == 2
                                                val atas = pegang < 2
                                                Rect(
                                                    if (kiri) (k.left + dx).coerceIn(0f, k.right - MIN_POTONG) else k.left,
                                                    if (atas) (k.top + dy).coerceIn(0f, k.bottom - MIN_POTONG) else k.top,
                                                    if (kiri) k.right else (k.right + dx).coerceIn(k.left + MIN_POTONG, 1f),
                                                    if (atas) k.bottom else (k.bottom + dy).coerceIn(k.top + MIN_POTONG, 1f),
                                                )
                                            }
                                        }
                                    },
                            ) {
                                val l = kotak.left * size.width
                                val t = kotak.top * size.height
                                val r = kotak.right * size.width
                                val b = kotak.bottom * size.height
                                val redup = Color.Black.copy(alpha = 0.6f)
                                drawRect(redup, size = Size(size.width, t))
                                drawRect(redup, Offset(0f, b), Size(size.width, size.height - b))
                                drawRect(redup, Offset(0f, t), Size(l, b - t))
                                drawRect(redup, Offset(r, t), Size(size.width - r, b - t))
                                drawRect(Color.White, Offset(l, t), Size(r - l, b - t), style = Stroke(2.dp.toPx()))
                                listOf(Offset(l, t), Offset(r, t), Offset(l, b), Offset(r, b)).forEach {
                                    drawCircle(Color.White, 8.dp.toPx(), it)
                                }
                            }
                        }
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(top = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TombolFoto(if (memotong) "Batal" else "Tutup", KyoraCard, Modifier.weight(1f)) {
                    if (memotong) {
                        memotong = false
                        kotak = Rect(0f, 0f, 1f, 1f)
                    } else {
                        onTutup()
                    }
                }
                val gambar = foto
                if (onCrop != null && gambar != null) {
                    TombolFoto(if (memotong) "Pakai potongan" else "Potong", chatAksen(), Modifier.weight(1f)) {
                        if (!memotong) {
                            memotong = true
                        } else {
                            val x = (kotak.left * gambar.width).roundToInt().coerceIn(0, gambar.width - 1)
                            val y = (kotak.top * gambar.height).roundToInt().coerceIn(0, gambar.height - 1)
                            val w = (kotak.width * gambar.width).roundToInt().coerceIn(1, gambar.width - x)
                            val h = (kotak.height * gambar.height).roundToInt().coerceIn(1, gambar.height - y)
                            val berkas = File(context.cacheDir, "kyora_potong_${System.currentTimeMillis()}.jpg")
                            berkas.outputStream().use {
                                Bitmap.createBitmap(gambar, x, y, w, h).compress(Bitmap.CompressFormat.JPEG, 92, it)
                            }
                            onCrop(Uri.fromFile(berkas))
                            onTutup()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TombolFoto(label: String, latar: Color, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .background(latar)
            .clickable(onClick = onClick)
            .padding(vertical = 13.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}
