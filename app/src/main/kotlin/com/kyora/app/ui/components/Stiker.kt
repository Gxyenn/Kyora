@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.kyora.app.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import android.view.TextureView
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import com.kyora.app.data.ImageUpload
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraRose
import com.kyora.app.ui.theme.chatAksen
import com.kyora.app.ui.theme.kyoraFieldStyle
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream

/** Koleksi stiker tersimpan di perangkat, terpisah per akun. Yang disimpan hanya alamatnya. */
object StikerStore {
    private const val MAKS = 60

    private fun prefs(context: Context) = context.getSharedPreferences("kyora_stiker", Context.MODE_PRIVATE)
    private fun kunci() = "daftar_" + com.kyora.app.KyoraApplication.repo.myId

    fun daftar(context: Context): List<String> =
        prefs(context).getString(kunci(), "").orEmpty().split("\n").filter { it.isNotBlank() }

    private fun tulis(context: Context, isi: List<String>) {
        prefs(context).edit().putString(kunci(), isi.take(MAKS).joinToString("\n")).apply()
    }

    /** Alamat asli di balik tautan proksi server (`…/img?u=<base64url>`). */
    fun asli(url: String): String {
        val u = url.substringAfter("/kyora/img?u=", "")
        if (u.isEmpty()) return url
        return runCatching {
            String(android.util.Base64.decode(u.substringBefore('&'), android.util.Base64.URL_SAFE))
        }.getOrDefault(url)
    }

    fun sudahAda(context: Context, url: String): Boolean = daftar(context).any { asli(it) == asli(url) }

    fun simpan(context: Context, url: String) {
        if (!sudahAda(context, url)) tulis(context, listOf(url) + daftar(context))
    }

    fun hapus(context: Context, url: String) = tulis(context, daftar(context).filterNot { it == url })
}

/** Panel koleksi stiker pengganti keyboard: ketuk untuk kirim, tahan untuk menghapus. */
@Composable
fun StikerPanel(tinggi: Dp, onKirim: (String) -> Unit) {
    val context = LocalContext.current
    var daftar by remember { mutableStateOf(StikerStore.daftar(context)) }
    var foto by remember { mutableStateOf<Uri?>(null) }
    var hapus by remember { mutableStateOf<String?>(null) }
    var bergerak by remember { mutableStateOf<Uri?>(null) }
    val pilih = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val tipe = context.contentResolver.getType(uri).orEmpty()
            if (tipe == "image/gif" || tipe.startsWith("video/")) bergerak = uri else foto = uri
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(68.dp),
        modifier = Modifier.fillMaxWidth().height(tinggi).padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        item {
            Column(
                Modifier
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(chatAksen().copy(alpha = 0.18f))
                    .clickable { pilih.launch(arrayOf("image/*", "video/mp4")) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(KyoraIcons.Image, null, tint = KyoraForeground, modifier = Modifier.size(22.dp))
                Text("+ Buat", color = KyoraForeground, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
        items(daftar, key = { it }) { url ->
            AsyncImage(
                model = url,
                contentDescription = "Stiker",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(KyoraCard)
                    .combinedClickable(onClick = { onKirim(url) }, onLongClick = { hapus = url }),
            )
        }
    }

    foto?.let { uri ->
        StikerEditor(
            uri = uri,
            onTutup = { foto = null },
            onJadi = { url ->
                StikerStore.simpan(context, url)
                daftar = StikerStore.daftar(context)
                foto = null
            },
        )
    }

    bergerak?.let { uri ->
        StikerBergerakDialog(
            uri = uri,
            onTutup = { bergerak = null },
            onJadi = { url ->
                StikerStore.simpan(context, url)
                daftar = StikerStore.daftar(context)
                bergerak = null
            },
        )
    }

    hapus?.let { url ->
        KyoraAlertDialog(
            onDismissRequest = { hapus = null },
            title = { Text("Hapus stiker ini?", color = KyoraForeground, fontSize = 15.sp, fontWeight = FontWeight.Bold) },
            text = { Text("Hanya hilang dari koleksimu.", color = KyoraMutedForeground, fontSize = 12.sp) },
            bahaya = true,
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    StikerStore.hapus(context, url)
                    daftar = StikerStore.daftar(context)
                    hapus = null
                }) { Text("Hapus", color = Color.White, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { hapus = null }) {
                    Text("Batal", color = KyoraMutedForeground)
                }
            },
        )
    }
}

/** Satu teks di atas stiker. Posisi dan ukuran berupa pecahan sisi kanvas. */
private data class TeksStiker(val teks: String, val x: Float = 0.5f, val y: Float = 0.5f, val skala: Float = 0.13f)

private fun catTeks(sisi: Float, skala: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    textSize = sisi * skala
    textAlign = Paint.Align.CENTER
    typeface = Typeface.DEFAULT_BOLD
    strokeJoin = Paint.Join.ROUND
}

/** Satu fungsi gambar untuk pratinjau dan hasil akhir, jadi keduanya selalu sama persis. */
private fun gambarStiker(
    kanvas: android.graphics.Canvas,
    sisi: Float,
    foto: Bitmap,
    zoom: Float,
    geser: Offset,
    teks: List<TeksStiker>,
) {
    val skala = sisi / minOf(foto.width, foto.height) * zoom
    val w = foto.width * skala
    val h = foto.height * skala
    val kiri = (sisi - w) / 2f + geser.x * sisi
    val atas = (sisi - h) / 2f + geser.y * sisi
    kanvas.drawBitmap(foto, null, RectF(kiri, atas, kiri + w, atas + h), Paint(Paint.FILTER_BITMAP_FLAG))
    teks.forEach { t ->
        val cat = catTeks(sisi, t.skala)
        val x = t.x * sisi
        val y = t.y * sisi - (cat.ascent() + cat.descent()) / 2f
        cat.style = Paint.Style.STROKE
        cat.strokeWidth = cat.textSize * 0.16f
        cat.color = android.graphics.Color.BLACK
        kanvas.drawText(t.teks, x, y, cat)
        cat.style = Paint.Style.FILL
        cat.color = android.graphics.Color.WHITE
        kanvas.drawText(t.teks, x, y, cat)
    }
}

/**
 * Pembuat stiker: seret untuk memindahkan foto/teks, cubit untuk memperbesar yang disentuh.
 * Hasilnya PNG 512×512 yang diunggah ke server Kyora sendiri (`POST /media`, jenis `stiker`).
 */
@Composable
private fun StikerEditor(uri: Uri, onTutup: () -> Unit, onJadi: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var foto by remember { mutableStateOf<Bitmap?>(null) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var geser by remember { mutableStateOf(Offset.Zero) }
    val teks = remember { mutableStateListOf<TeksStiker>() }
    var terpilih by remember { mutableIntStateOf(-1) }
    var ketik by remember { mutableStateOf("") }
    var menyimpan by remember { mutableStateOf(false) }
    var galat by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(uri) {
        val hasil = context.imageLoader.execute(
            ImageRequest.Builder(context).data(uri).allowHardware(false).size(1024).build(),
        )
        foto = (hasil.drawable as? BitmapDrawable)?.bitmap
        if (foto == null) galat = "Foto tidak bisa dibaca."
    }

    fun tambah(isi: String) {
        if (isi.isBlank() || teks.size >= 8) return
        teks.add(TeksStiker(isi.trim()))
        terpilih = teks.lastIndex
    }

    Dialog(onDismissRequest = { if (!menyimpan) onTutup() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .permukaanPopup()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            Text("Buat stiker", color = KyoraForeground, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(
                "Seret untuk memindahkan, cubit untuk mengubah ukuran.",
                color = KyoraMutedForeground,
                fontSize = 11.sp,
            )
            Spacer(Modifier.height(10.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.Black),
                contentAlignment = Alignment.Center,
            ) {
                val gambar = foto
                if (gambar == null) {
                    if (galat == null) KyoraFaceLoadingRing(size = 36.dp)
                } else {
                    Canvas(
                        Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    val awal = awaitFirstDown()
                                    awal.consume()
                                    val sisi = size.width.toFloat()
                                    // Sentuhan di atas teks memindahkan teks itu; selain itu fotonya.
                                    terpilih = teks.indexOfLast { t ->
                                        val cat = catTeks(sisi, t.skala)
                                        val setengahLebar = maxOf(cat.measureText(t.teks) / 2f, cat.textSize / 2f)
                                        kotlin.math.abs(awal.position.x - t.x * sisi) <= setengahLebar &&
                                            kotlin.math.abs(awal.position.y - t.y * sisi) <= cat.textSize * 0.75f
                                    }
                                    do {
                                        val kejadian = awaitPointerEvent()
                                        val pan = kejadian.calculatePan()
                                        val cubit = kejadian.calculateZoom()
                                        val i = terpilih
                                        if (i in teks.indices) {
                                            val t = teks[i]
                                            teks[i] = t.copy(
                                                x = (t.x + pan.x / sisi).coerceIn(0f, 1f),
                                                y = (t.y + pan.y / sisi).coerceIn(0f, 1f),
                                                skala = (t.skala * cubit).coerceIn(0.06f, 0.5f),
                                            )
                                        } else {
                                            geser += Offset(pan.x / sisi, pan.y / sisi)
                                            zoom = (zoom * cubit).coerceIn(0.5f, 4f)
                                        }
                                        kejadian.changes.forEach { if (it.positionChanged()) it.consume() }
                                    } while (kejadian.changes.any { it.pressed })
                                }
                            },
                    ) {
                        // Nilai state dibaca di sini supaya kanvas digambar ulang saat berubah.
                        val z = zoom
                        val g = geser
                        val daftarTeks = teks.toList()
                        drawIntoCanvas { gambarStiker(it.nativeCanvas, size.width, gambar, z, g, daftarTeks) }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .background(KyoraCard)
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                ) {
                    if (ketik.isEmpty()) Text("Tulis teks…", color = KyoraMutedForeground, fontSize = 13.sp)
                    BasicTextField(
                        value = ketik,
                        onValueChange = { if (it.length <= 30) ketik = it },
                        textStyle = kyoraFieldStyle(KyoraForeground, 13.sp),
                        cursorBrush = SolidColor(chatAksen()),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Spacer(Modifier.width(8.dp))
                TombolStiker("Tambah", chatAksen()) {
                    tambah(ketik)
                    ketik = ""
                }
            }
            if (terpilih in teks.indices) {
                Text(
                    "Hapus teks terpilih",
                    color = KyoraRose,
                    fontSize = 12.sp,
                    modifier = Modifier
                        .clickable {
                            teks.removeAt(terpilih)
                            terpilih = -1
                        }
                        .padding(vertical = 6.dp),
                )
            }
            galat?.let { Text(it, color = KyoraRose, fontSize = 11.sp) }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TombolStiker("Batal", KyoraCard, Modifier.weight(1f)) { if (!menyimpan) onTutup() }
                TombolStiker(if (menyimpan) "Mengunggah…" else "Simpan", chatAksen(), Modifier.weight(1f)) {
                    val gambar = foto
                    if (gambar != null && !menyimpan) {
                        menyimpan = true
                        galat = null
                        val hasil = Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888)
                        gambarStiker(android.graphics.Canvas(hasil), 512f, gambar, zoom, geser, teks.toList())
                        val keluaran = ByteArrayOutputStream()
                        hasil.compress(Bitmap.CompressFormat.PNG, 100, keluaran)
                        scope.launch {
                            ImageUpload.uploadStiker(keluaran.toByteArray(), com.kyora.app.KyoraApplication.repo.cloud)
                                .onSuccess(onJadi)
                                .onFailure {
                                    galat = it.message
                                    menyimpan = false
                                }
                        }
                    }
                }
            }
        }
    }
}

/** Pratinjau GIF/MP4 sebelum diunggah. MP4 dibatasi 15 detik. */
@Composable
private fun StikerBergerakDialog(uri: Uri, onTutup: () -> Unit, onJadi: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val video = remember(uri) { context.contentResolver.getType(uri).orEmpty().startsWith("video/") }
    val terlaluPanjang = remember(uri) {
        video && runCatching {
            val info = android.media.MediaMetadataRetriever()
            try {
                info.setDataSource(context, uri)
                val ms = info.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)
                (ms?.toLongOrNull() ?: 0L) > 15_500L
            } finally {
                info.release()
            }
        }.getOrDefault(false)
    }
    var menyimpan by remember { mutableStateOf(false) }
    var galat by remember {
        mutableStateOf(if (terlaluPanjang) "Video maksimal 15 detik." else null)
    }

    Dialog(onDismissRequest = { if (!menyimpan) onTutup() }) {
        Column(
            Modifier.fillMaxWidth().permukaanPopup().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Buat stiker", color = KyoraForeground, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            if (video) {
                VideoStiker(uri.toString(), Modifier.size(220.dp))
            } else {
                AsyncImage(model = uri, contentDescription = null, modifier = Modifier.size(220.dp))
            }
            galat?.let { Text(it, color = KyoraRose, fontSize = 11.sp) }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TombolStiker("Batal", KyoraCard, Modifier.weight(1f)) { if (!menyimpan) onTutup() }
                TombolStiker(if (menyimpan) "Mengunggah…" else "Simpan", chatAksen(), Modifier.weight(1f)) {
                    if (!menyimpan && !terlaluPanjang) {
                        menyimpan = true
                        galat = null
                        scope.launch {
                            ImageUpload.uploadStikerBergerak(context, uri, video, com.kyora.app.KyoraApplication.repo.cloud)
                                .onSuccess(onJadi)
                                .onFailure {
                                    galat = it.message
                                    menyimpan = false
                                }
                        }
                    }
                }
            }
        }
    }
}

/** Stiker yang berasal dari MP4 (alamat aslinya, di balik proksi, berakhiran `.mp4`). */
fun stikerVideo(url: String): Boolean =
    StikerStore.asli(url).substringBefore('?').endsWith(".mp4", ignoreCase = true)

/**
 * Stiker MP4: berputar tanpa suara seperti GIF. Suara hanya keluar bila logo speakernya
 * diketuk, diputar sekali dari awal lalu senyap lagi.
 */
@Composable
fun VideoStiker(url: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var bersuara by remember(url) { mutableStateOf(false) }
    val pemutar = remember(url) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(url))
            repeatMode = Player.REPEAT_MODE_ONE
            volume = 0f
            playWhenReady = true
            prepare()
        }
    }
    var rasio by remember(url) { mutableFloatStateOf(1f) }
    DisposableEffect(pemutar) {
        val pendengar = object : Player.Listener {
            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.height > 0) rasio = videoSize.width.toFloat() / videoSize.height
            }

            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int,
            ) {
                // Satu putaran selesai: kembali senyap.
                if (reason == Player.DISCONTINUITY_REASON_AUTO_TRANSITION) {
                    bersuara = false
                    pemutar.volume = 0f
                }
            }
        }
        pemutar.addListener(pendengar)
        onDispose {
            pemutar.removeListener(pendengar)
            pemutar.release()
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { pemutar.pause() }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { pemutar.play() }

    Box(modifier, contentAlignment = Alignment.Center) {
        AndroidView(
            factory = { TextureView(it) },
            update = { pemutar.setVideoTextureView(it) },
            modifier = Modifier.aspectRatio(rasio).clip(RoundedCornerShape(18.dp)),
        )
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .size(30.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.55f))
                .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                .clickable {
                    bersuara = !bersuara
                    if (bersuara) pemutar.seekTo(0)
                    pemutar.volume = if (bersuara) 1f else 0f
                    pemutar.play()
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (bersuara) KyoraIcons.VolumeUp else KyoraIcons.VolumeOff,
                contentDescription = if (bersuara) "Matikan suara" else "Nyalakan suara",
                tint = Color.White,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun TombolStiker(label: String, latar: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .background(latar)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
    }
}
