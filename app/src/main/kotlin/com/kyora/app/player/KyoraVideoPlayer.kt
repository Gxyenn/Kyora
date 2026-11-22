package com.kyora.app.player

import android.app.Activity
import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.BroadcastReceiver
import android.content.Context
import android.media.AudioManager
import android.content.ContextWrapper
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.util.Rational
import android.view.TextureView
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.core.app.PictureInPictureModeChangedInfo
import androidx.core.content.ContextCompat
import androidx.core.util.Consumer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.VideoSize
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.kyora.app.data.Episode
import com.kyora.app.data.SkipTimes
import com.kyora.app.data.Stream
import com.kyora.app.ui.components.kyoraClickableTight
import com.kyora.app.ui.components.KyoraFaceLoadingRing
import com.kyora.app.ui.icons.KyoraIcons
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.filterNotNull
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

/**
 * Cara video dipaskan ke kotak pemutarnya.
 *
 * Dua mode, keduanya benar-benar bekerja:
 *  - [FIT]  — gambar utuh mengikuti bentuk video; sisa ruangnya bilah hitam (aman, default).
 *  - [FILL] — video **diregangkan** memenuhi seluruh kotak (RESIZE_MODE_FILL): bilah hitam
 *    hilang di semua arah dan **seluruh konten video tetap terlihat** — tidak ada yang
 *    terpotong. Bedanya dengan zoom: zoom menjaga rasio lalu MEMOTONG sisi berlebih;
 *    Fill menjaga seluruh gambar dengan penyesuaian rasio tampilan.
 *
 * Penaikan resolusi saat masuk layar penuh ditangani terpisah, bukan oleh mode ini.
 */
enum class AspectMode(val label: String, val hint: String, val resizeMode: Int) {
    FIT("Fit", "Gambar utuh, mengikuti bentuk video", AspectRatioFrameLayout.RESIZE_MODE_FIT),
    FILL("Fill", "Penuhi layar, tanpa memotong gambar", AspectRatioFrameLayout.RESIZE_MODE_FILL),
}

/**
 * Faktor pembesaran kotak video pada mode Fill (potret). Kotak dibuat **9,5% lebih tinggi** dari
 * bentuk aslinya: rasio dibagi 1,095 (16:9 → ±1,62:1).
 */
private const val FILL_PEMBESAR = 1f / 1.095f

private val SPEED_OPTIONS = listOf(0.25f, 0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f)

private const val TICK_MS = 200L
private const val AUTO_HIDE_MS = 4200L

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Pemutar video Kyora.
 *
 * Memutar URL MP4 langsung dari endpoint episode memakai ExoPlayer, dengan header Referer dan
 * User-Agent yang diminta server sumber.
 *
 * **Penting — soal ukuran.** Komposable ini TIDAK boleh ditaruh di dalam item daftar yang bisa
 * di-scroll. Daftar memberi tinggi tak terbatas, sehingga `fillMaxHeight()` diabaikan dan kotak
 * pemutarnya ambruk jadi strip sempit di tengah layar. Karena itu pemanggilnya menaruh komposable
 * ini sebagai anak langsung sebuah `Column`, dan memberi `Modifier.weight(1f)` saat layar penuh.
 *
 * Susunan lapisan di dalam kotak video, dari bawah ke atas:
 *   1. PlayerView       — gambar video
 *   2. lapisan gestur   — tap, ketuk-dua-kali, geser. Sengaja lapisan sendiri karena AndroidView
 *                         menelan sentuhan langsung ke Compose.
 *   3. status pemutaran — spinner saat memuat, panel galat saat gagal
 *   4. kontrol          — pill judul, transport, bar waktu
 */
@UnstableApi
@Composable
fun KyoraVideoPlayer(
    streamUrl: String,
    streams: List<Stream>,
    /**
     * Header HTTP yang diminta API untuk episode ini (`stream_headers`).
     *
     * Diteruskan apa adanya ke [PlayerHub.applyStreamHeaders] — nilai seperti `Referer` dan
     * `User-Agent` tidak pernah ditulis di kode, jadi tidak ikut tertanam di APK.
     */
    streamHeaders: Map<String, String> = emptyMap(),
    /**
     * Ambil ulang data episode dari API (URL stream membawa token yang bisa kedaluwarsa).
     * Dipanggil otomatis sekali saat server video menolak (403) dan oleh tombol "Coba Lagi".
     */
    onMuatUlangStream: suspend () -> Unit = {},
    title: String,
    episodeLabel: String?,
    /**
     * Judul anime ini, dan slug anime/episode-nya.
     *
     * Dibutuhkan bukan untuk memutar, melainkan supaya permintaan unduhan dari pemutar bisa
     * masuk ke catatan unduhan yang sama dengan tombol unduh di halaman detail — jadi satu episode
     * hanya punya satu catatan unduhan, dan progresnya ikut terlihat di halaman Unduhan.
     */
    animeSlug: String? = null,
    animeTitle: String? = null,
    poster: String? = null,
    currentEpisodeNumber: String? = null,
    /**
     * Nama episode yang sedang dituju saat pengguna menekan episode berikutnya/sebelumnya.
     *
     * Kalau tidak kosong, lapisan "sedang memuat" langsung ditampilkan menutupi video. Ini yang
     * membuat perpindahan episode terasa jelas — terutama di layar penuh, karena tidak ada daftar
     * episode yang bisa dilihat untuk memastikan yang mana sedang dibuka.
     */
    switchingLabel: String? = null,
    startPositionMs: Long,
    mediaId: String = "",
    episodes: List<Episode>,
    currentEpisodeSlug: String?,
    hasNext: Boolean,
    hasPrev: Boolean,
    isFullscreen: Boolean,
    onFullscreenChange: (Boolean) -> Unit,
    onPipChange: (Boolean) -> Unit = {},
    onSelectQuality: (Stream) -> Unit,
    onSelectEpisode: (Episode) -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onBack: () -> Unit,
    onProgress: (positionMs: Long, durationMs: Long) -> Unit,
    onEnded: () -> Unit,
    /** Jendela intro/outro episode ini. Kosong = belum ada datanya (umum pada donghua). */
    skipTimes: SkipTimes = SkipTimes(),
    /** Tombol Lewati Intro/Outro aktif atau tidak (diatur dari Pengaturan pemutar). */
    skipAktif: Boolean = true,
    /** Dipanggil saat pengguna mengubah aktif/matinya tombol Lewati Intro. */
    onToggleSkip: (Boolean) -> Unit = {},
    /** Dipanggil saat pengguna melompat maju di awal episode; bahan belajar backend. */
    onSeekSample: (dari: Float, ke: Float) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val view = LocalView.current

    /* --------------------------------------------- mini popup (Picture-in-Picture) ---- */

    var inPip by remember { mutableStateOf(activity?.isInPictureInPictureMode == true) }
    var showPipCoach by remember { mutableStateOf(false) }
    var pipPending by remember { mutableStateOf(false) }
    // Ditampilkan saat perangkat benar-benar tidak mendukung PiP, atau sistem menolak masuk.
    var pipFallback by remember { mutableStateOf(false) }
    val pipDidukung = activity != null &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
        runCatching {
            activity.packageManager.hasSystemFeature(
                android.content.pm.PackageManager.FEATURE_PICTURE_IN_PICTURE,
            )
        }.getOrDefault(false)

    // Alternatif untuk HP yang tidak mendukung popup: serahkan video ke aplikasi pemutar lain
    // lewat "Open with". Beberapa server meminta header khusus, jadi ini cadangan, bukan
    // pengganti pemutar bawaan.
    val bukaDiAplikasiLain: () -> Unit = {
        if (streamUrl.isBlank()) {
            Toast.makeText(context, "Alamat video belum siap", Toast.LENGTH_SHORT).show()
        } else {
            try {
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(Uri.parse(streamUrl), "video/*")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(
                    Intent.createChooser(intent, "Putar di aplikasi lain")
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            } catch (_: Throwable) {
                Toast.makeText(
                    context,
                    "Tidak ada aplikasi pemutar lain yang bisa membuka video ini",
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    val enterPipNow: () -> Unit = {
        val act = activity
        if (act != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            // Coba dengan aksi kustom (next/prev) dulu. Kalau sistem menolaknya (mis. aksi
            // tidak valid), jatuh ke mode popup polos supaya fiturnya tetap jalan.
            var entered = false
            try {
                val actions = buildList<RemoteAction> {
                    if (hasPrev) add(
                        pipAction(context, PIP_ACTION_PREV, android.R.drawable.ic_media_previous, "Sebelumnya")
                    )
                    if (hasNext) add(
                        pipAction(context, PIP_ACTION_NEXT, android.R.drawable.ic_media_next, "Berikutnya")
                    )
                }
                val params = PictureInPictureParams.Builder()
                    .setAspectRatio(Rational(16, 9))
                    .apply { if (actions.isNotEmpty()) setActions(actions) }
                    .apply {
                        // Android 12+: jendela bisa diubah ukuran dengan mulus.
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            setSeamlessResizeEnabled(true)
                        }
                        // Android 13+: izinkan sistem masuk popup otomatis saat aplikasi
                        // ditinggalkan (mis. menekan Home) tanpa memanggil manual.
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            setAutoEnterEnabled(true)
                        }
                    }
                    .build()
                entered = act.enterPictureInPictureMode(params)
            } catch (_: Throwable) {
                entered = false
            }

            if (!entered) {
                // Fallback memakai versi ber-parameter juga (tanpa aksi kustom).
                try {
                    val plain = PictureInPictureParams.Builder()
                        .setAspectRatio(Rational(16, 9))
                        .build()
                    entered = act.enterPictureInPictureMode(plain)
                } catch (_: Throwable) {
                    entered = false
                }
            }

            if (!entered) {
                // Jangan hanya memberi pesan buntu: tawarkan jalan lain (buka di app lain).
                pipFallback = true
            }
        }
    }

    // Permintaan PiP ditunda satu frame (dan setelah dialog tertutup) — kalau dipanggil dari
    // dalam klik dialog, jendela dialog masih menghalangi sehingga PiP gagal senyap.
    LaunchedEffect(pipPending) {
        if (pipPending) {
            delay(220)
            enterPipNow()
            pipPending = false
        }
    }

    // Sekali pertama, jelaskan dulu apa yang akan terjadi sebelum masuk mode popup.
    val onPipClick: () -> Unit = {
        val repo = com.kyora.app.KyoraApplication.repo
        if (!pipDidukung) {
            // HP tanpa dukungan PiP langsung diarahkan ke opsi "buka di aplikasi lain".
            pipFallback = true
        } else if (repo.pipCoachSeen) {
            pipPending = true
        } else {
            showPipCoach = true
        }
    }

    // Aksi "Sebelumnya/Berikutnya" dari jendela popup dikirim lewat broadcast.
    // rememberUpdatedState supaya receiver selalu memanggil callback versi terbaru.
    val currentOnNext by rememberUpdatedState(onNext)
    val currentOnPrev by rememberUpdatedState(onPrev)
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, i: Intent?) {
                when (i?.action) {
                    PIP_ACTION_NEXT -> currentOnNext()
                    PIP_ACTION_PREV -> currentOnPrev()
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(PIP_ACTION_NEXT)
            addAction(PIP_ACTION_PREV)
        }
        ContextCompat.registerReceiver(
            context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED
        )
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }

    DisposableEffect(activity) {
        val comp = activity as? androidx.activity.ComponentActivity
        val listener = Consumer<PictureInPictureModeChangedInfo> { info ->
            inPip = info.isInPictureInPictureMode
            onPipChange(inPip)
        }
        comp?.addOnPictureInPictureModeChangedListener(listener)
        onDispose { comp?.removeOnPictureInPictureModeChangedListener(listener) }
    }

    /* ------------------------------------------------------------------ player ---- */

    // Pemutar bersama seluruh aplikasi (lihat [PlayerHub]). Sengaja TIDAK dibuat di sini,
    // supaya instance-nya tidak ikut hancur saat pengguna meninggalkan layar Tonton — video
    // lanjut berjalan di Mini Player tanpa memuat ulang dari awal.
    val player = remember(context) { PlayerHub.player(context) }

    /* -------------------------------------------------------------------- state ---- */

    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var buffered by remember { mutableLongStateOf(0L) }
    var isPlaying by remember { mutableStateOf(false) }

    // Saat pindah episode, video lama dihentikan supaya tidak terus berjalan diam-diam di balik
    // lapisan pemuatan.
    LaunchedEffect(switchingLabel) {
        if (switchingLabel != null) {
            runCatching { if (player.isPlaying) player.pause() }
        }
    }
    var isBuffering by remember { mutableStateOf(true) }
    var playbackState by remember { mutableIntStateOf(Player.STATE_IDLE) }
    var playerError by remember { mutableStateOf<String?>(null) }
    var retryToken by remember { mutableIntStateOf(0) }
    val resolusiDicoba = remember(mediaId) { mutableSetOf<String>() }
    var diagnosa by remember { mutableStateOf<String?>(null) }
    var sudahMuatUlang by remember(mediaId) { mutableStateOf(false) }
    val scopeMuat = rememberCoroutineScope()
    val muatUlangSegar: () -> Unit = {
        scopeMuat.launch {
            runCatching { onMuatUlangStream() }
            PlayerHub.invalidateLoadedMedia()
            retryToken++
        }
    }
    // Sekali per media: kalau pemutaran gagal saat melanjutkan dari posisi tersimpan, berkas
    // dimuat ulang dari awal. Ini pemulihan untuk galat "posisi baca di luar rentang", yang
    // terjadi ketika posisi tersimpan berasal dari berkas/berkas-kualitas lain yang durasinya
    // berbeda. Tanpa pemulihan, pengguna hanya melihat layar galat padahal berkasnya sehat.
    var pemulihanLanjutan by remember { mutableStateOf(false) }
    // Pemberitahuan singkat bahwa lanjutan dibuang dan video mulai dari awal.
    var catatanPemulihan by remember { mutableStateOf<String?>(null) }
    var pendingResumeAt by remember { mutableStateOf<Long?>(null) }
    var lastSavedAt by remember { mutableLongStateOf(0L) }
    var lastMediaId by remember { mutableStateOf<String?>(null) }

    var controlsVisible by remember { mutableStateOf(true) }
    var locked by remember { mutableStateOf(false) }
    var speed by remember {
        mutableFloatStateOf(
            com.kyora.app.KyoraApplication.repo.playbackSpeed.takeIf { it > 0f } ?: 1f
        )
    }
    // Bawaan sekarang **Zoom**: video mengisi kotaknya sendiri (atas/bawah atau kiri/kanan
    // dipangkas seperlunya) sehingga tidak ada bilah hitam — baik di mode biasa maupun layar penuh.
    var aspect by remember { mutableStateOf(AspectMode.FIT) }

    /**
     * Aspect ratio video yang sebenarnya (lebar / tinggi), diperbarui pemutar.
     *
     * Dipakai di mode biasa untuk menghitung tinggi kotak video: kotak mengikuti bentuk video,
     * jadi video tampil sebesar mungkin untuk lebar layar yang tersedia tanpa dibikin gepeng.
     */
    var videoAspect by remember { mutableFloatStateOf(16f / 9f) }

    /** Keterangan singkat saat mode ukuran berganti, mis. "Penuhi layar — sisi video terpotong". */
    var aspectBadge by remember { mutableStateOf<String?>(null) }

    val cycleAspect: () -> Unit = {
        val next = AspectMode.entries[(aspect.ordinal + 1) % AspectMode.entries.size]
        aspect = next
        aspectBadge = "${next.label} · ${next.hint}"
    }

    var showSettings by remember { mutableStateOf(false) }
    // Panel unduhan dibuka dari satu baris "Download" di dalam panel pengaturan, supaya panel itu
    // tidak dipenuhi daftar kualitas dan server.
    var showDownloadSheet by remember { mutableStateOf(false) }
    var showEpisodes by remember { mutableStateOf(false) }
    var subtitlesOn by remember { mutableStateOf(false) }
    var textTracks by remember { mutableStateOf<List<TrackChoice>>(emptyList()) }
    var selectedTrackIndex by remember { mutableStateOf<Int?>(null) }

    var gestureHud by remember { mutableStateOf<GestureHud?>(null) }
    var doubleTapSeek by remember { mutableStateOf<DoubleTapSeek?>(null) }
    var brightness by remember { mutableFloatStateOf(0.5f) }
    var volume by remember { mutableFloatStateOf(1f) }
    // Volume sistem (0–1): gestur kanan mengubah STREAM_MUSIC sungguhan, bukan volume pemutar saja.
    var volumeSystem by remember { mutableFloatStateOf(1f) }
    val audioManager = remember {
        context.getSystemService(Context.AUDIO_SERVICE) as? android.media.AudioManager
    }
    var dragSession by remember { mutableStateOf<DragSession?>(null) }
    val gestureFlags = remember { GestureFlags() }

    // Saat layar penuh, tombol kembali (sistem maupun tombol di pemutar) mengembalikan ke
    // kondisi sebelum layar penuh — bukan langsung keluar dari layar tonton.
    BackHandler(enabled = isFullscreen) { onFullscreenChange(false) }

    /* ----------------------------------------------------------- stream lifecycle ---- */

    // Memuat media baru setiap kali URL berubah, atau saat tombol "Coba Lagi" ditekan.
    //
    // Posisi lanjut-tonton TIDAK di-seek di sini: durasi belum diketahui, dan seek ke posisi di
    // luar durasi membuat pemutaran gagal total (layar hitam, durasi kosong).
    //
    // `mediaId` (slug episode) membedakan dua sebab perubahan URL:
    //  - media sama (ganti kualitas / coba lagi) → lanjutkan dari posisi sekarang;
    //  - media beda (pindah episode)            → mulai dari `startPositionMs` episode baru,
    //    BUKAN dari posisi episode lama. Tanpa ini, pindah episode akan melompat ke detik yang
    //    sama di episode sebelumnya.
    LaunchedEffect(streamUrl, retryToken, streamHeaders) {
        playerError = null
        isBuffering = true
        // Header harus terpasang SEBELUM media dimuat, karena ExoPlayer membacanya saat
        // membuka koneksi ke berkas video.
        val headersChanged = PlayerHub.applyStreamHeaders(streamHeaders)
        // Kalau media yang sama sudah termuat (mis. kembali dari Mini Player ke layar Tonton),
        // jangan muat ulang — cukup lanjutkan pemutaran yang sedang berjalan. Kecuali headernya
        // baru berubah: saat itu media memang harus diambil ulang dengan header yang benar.
        // Pemutar yang IDLE / berstatus galat (mis. gagal saat pengguna meninggalkan layar) TIDAK
        // dianggap termuat: dulu kembali ke layar ini meninggalkan video beku di 00:00 tanpa pesan.
        val alreadyLoaded = !headersChanged &&
            PlayerHub.loadedUrl == streamUrl &&
            PlayerHub.loadedMediaId == mediaId &&
            player.mediaItemCount > 0 &&
            player.playbackState != Player.STATE_IDLE &&
            player.playerError == null
        if (alreadyLoaded) {
            lastMediaId = mediaId
            // Pemutar sudah berjalan; jangan tinggalkan penanda "memuat", karena tidak akan ada
            // perubahan status baru yang membersihkannya — inilah penyebab spinner muncul lagi
            // saat kembali dari Mini Player.
            isBuffering = player.playbackState == Player.STATE_BUFFERING
            return@LaunchedEffect
        }
        val sameMedia = lastMediaId == mediaId
        // Header paksa hanya berlaku untuk episode yang sedang bermasalah. Dulu ia menempel ke
        // semua episode berikutnya dan menimpa header dari API — video lain jadi ikut macet.
        if (!sameMedia) PlayerHub.lepasHeaderPaksa()
        pendingResumeAt = if (sameMedia && position > 0) position else startPositionMs
        pemulihanLanjutan = false
        lastMediaId = mediaId
        PlayerHub.loadedUrl = streamUrl
        PlayerHub.loadedMediaId = mediaId
        player.setMediaItem(MediaItem.fromUri(Uri.parse(streamUrl)))
        player.setPlaybackSpeed(speed)
        player.prepare()
        player.playWhenReady = true
    }

    // Nilai TERBARU untuk dipakai listener. Listener dibuat sekali (DisposableEffect(player)),
    // jadi tanpa ini ia terus membaca `streamUrl`/`streams` milik komposisi pertama. Itulah
    // penyebab alur "coba resolusi lain" macet diam-diam: ia memilih resolusi yang sama berulang
    // kali, dan pemilihan itu diabaikan karena URL-nya sudah terpilih.
    val streamUrlNow by rememberUpdatedState(streamUrl)
    val streamsNow by rememberUpdatedState(streams)
    val onSelectQualityNow by rememberUpdatedState(onSelectQuality)

    // Pemulihan bertahap saat sumber bermasalah: (2) ambil data episode segar sekali, lalu
    // (3) coba resolusi lain satu per satu. Mengembalikan false kalau tidak ada lagi yang bisa
    // dicoba. Dicatat per NAMA resolusi karena URL berubah setiap data segar diambil.
    val cobaPulihkan: () -> Boolean = {
        if (!sudahMuatUlang) {
            sudahMuatUlang = true
            playerError = null
            muatUlangSegar()
            true
        } else {
            val sekarang = streamsNow.firstOrNull { it.url == streamUrlNow }
            resolusiDicoba.add(sekarang?.quality ?: streamUrlNow)
            val lain = streamsNow.firstOrNull {
                it.quality !in resolusiDicoba && it.url != streamUrlNow
            }
            if (lain != null) {
                playerError = null
                onSelectQualityNow(lain)
                true
            } else false
        }
    }
    val cobaPulihkanNow by rememberUpdatedState(cobaPulihkan)

    // Pengaman: jangan diam selamanya. Kalau 40 dtk berlalu TANPA kemajuan sama sekali (belum
    // ada satu byte pun yang terbuffer), jalankan pemulihan yang sama dengan galat 403; baru
    // menyerah kalau semuanya sudah dicoba.
    LaunchedEffect(streamUrl, retryToken) {
        if (streamUrl.isBlank()) return@LaunchedEffect
        delay(40_000)
        if (playerError == null && player.playbackState != Player.STATE_READY &&
            !player.isPlaying && player.bufferedPosition <= 0L
        ) {
            if (!cobaPulihkanNow()) {
                playerError = "Server video tidak merespons. Coba lagi atau ganti resolusi."
            }
        }
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false

                // Posisi lanjutan di luar rentang berkas → coba sekali lagi dari awal.
                val posisiDiLuarRentang =
                    error.errorCode == PlaybackException.ERROR_CODE_IO_READ_POSITION_OUT_OF_RANGE
                if (posisiDiLuarRentang && (pendingResumeAt ?: 0L) > 0L && !pemulihanLanjutan) {
                    pemulihanLanjutan = true
                    catatanPemulihan = "Lanjutan tadi tidak cocok dengan berkas ini — mulai dari awal"
                    pendingResumeAt = 0L
                    position = 0L
                    playerError = null
                    PlayerHub.invalidateLoadedMedia()
                    retryToken++
                    return
                }

                // Server video menolak (mis. 403 karena Referer): coba SEKALI dengan header
                // cadangan, lalu tampilkan galatnya apa adanya (lengkap dengan diagnosis).
                if (error.errorCode == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS &&
                    !PlayerHub.headerPaksa
                ) {
                    PlayerHub.paksaHeaderCadangan()
                    playerError = null
                    PlayerHub.invalidateLoadedMedia()
                    retryToken++
                    return
                }
                if (error.errorCode == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS &&
                    cobaPulihkanNow()
                ) return

                diagnosa = if (error.errorCode == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS)
                    buatDiagnosa(error, streamUrlNow) else null
                val badan = (error.cause as? androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException)
                    ?.responseBody?.let { String(it) }.orEmpty()
                playerError = if (badan.contains("Expired", ignoreCase = true))
                    "Link video dari sumber sudah kedaluwarsa (ExpiredRequest) — link itu sudah mati sebelum sampai ke aplikasi."
                else describePlayerError(error)
            }

            // Bentuk video yang sebenarnya. Dipakai untuk menentukan tinggi kotak di mode biasa
            // supaya video tampil maksimal dengan aspect ratio aslinya.
            override fun onVideoSizeChanged(videoSize: VideoSize) {
                val lebar = videoSize.width * videoSize.pixelWidthHeightRatio
                val tinggi = videoSize.height
                if (lebar > 0f && tinggi > 0f) videoAspect = lebar / tinggi
            }

            override fun onTracksChanged(tracks: Tracks) {
                val found = mutableListOf<TrackChoice>()
                var autoIndex = 0
                tracks.groups.forEachIndexed { groupIndex, group ->
                    if (group.type == C.TRACK_TYPE_TEXT) {
                        for (i in 0 until group.length) {
                            val format = group.getTrackFormat(i)
                            found += TrackChoice(
                                index = autoIndex++,
                                groupIndex = groupIndex,
                                trackIndex = i,
                                label = format.label ?: format.language ?: "Track ${i + 1}",
                                language = format.language,
                            )
                        }
                    }
                }
                textTracks = found
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
        }
    }

    // Semua nilai yang ditampilkan dibaca dari satu ticker, bukan dari callback.
    //
    // Kalau hanya bersandar pada callback, status yang berubah sebelum listener terpasang (mis.
    // masuk BUFFERING tepat setelah prepare()) tidak pernah tercatat — indikator memuat tidak
    // muncul dan tombol putar menampilkan ikon yang salah.
    // Ticker sengaja hanya menulis state kalau nilainya benar-benar berubah, dan posisi/waktu
    // buffer hanya diperbarui saat kontrol tampil. Tanpa ini, seluruh pemutar ikut dikomposisi
    // ulang tiap 250 ms walau kontrol tertutup — sumber frame drop saat menggulir halaman.
    LaunchedEffect(player) {
        while (true) {
            val state = player.playbackState
            if (playbackState != state) playbackState = state
            val playing = player.isPlaying
            if (isPlaying != playing) isPlaying = playing
            val buffering = state == Player.STATE_BUFFERING
            if (isBuffering != buffering) isBuffering = buffering
            val dur = player.duration.coerceAtLeast(0L)
            if (duration != dur) duration = dur

            if (controlsVisible) {
                val pos = player.currentPosition.coerceAtLeast(0L)
                if (position != pos) position = pos
                val buf = player.bufferedPosition.coerceAtLeast(0L)
                if (buffered != buf) buffered = buf
            }

            if (playing && dur > 0) {
                val now = player.currentPosition
                if (now - lastSavedAt > 5000) {
                    lastSavedAt = now
                    onProgress(now, dur)
                }
            }
            delay(TICK_MS)
        }
    }

    LaunchedEffect(playbackState, duration) {
        if (playbackState != Player.STATE_READY || duration <= 0) return@LaunchedEffect
        pendingResumeAt?.let { target ->
            val clamped = target.coerceIn(0L, (duration - 1_000L).coerceAtLeast(0L))
            if (clamped > 1_000L) player.seekTo(clamped)
            pendingResumeAt = null
        }
    }

    LaunchedEffect(speed) { player.setPlaybackSpeed(speed) }

    /* ------------------------------------------------- belajar jendela intro ---- */

    // Lompatan maju di awal episode dicatat sebagai bahan belajar backend — inilah satu-satunya
    // cara menutup donghua, karena AniSkip tidak punya datanya sama sekali.
    // Posisi diperiksa berkala, jadi lompatan wajar (1-2 detik) tidak pernah melewati ambang 20
    // detik di bawah; hanya seek sungguhan yang tercatat.
    var posisiTerakhir by remember(mediaId) { mutableStateOf(0f) }
    // Seek yang dipicu tombol "Lewati" sengaja TIDAK dicatat: itu data turunan dari jendela yang
    // sudah ada, bukan perilaku pengguna. Kalau ikut dicatat, jendela yang salah akan menguatkan
    // dirinya sendiri.
    var lewatiBarusan by remember(mediaId) { mutableStateOf(false) }
    LaunchedEffect(position) {
        val sekarang = position / 1000f
        val loncat = sekarang - posisiTerakhir
        if (lewatiBarusan) {
            lewatiBarusan = false
        } else if (loncat > 20f && posisiTerakhir <= 240f && sekarang <= 300f) {
            onSeekSample(posisiTerakhir, sekarang)
        }
        posisiTerakhir = sekarang
    }

    LaunchedEffect(controlsVisible, isPlaying, locked, showSettings, showEpisodes) {
        if (controlsVisible && isPlaying && !locked && !showSettings && !showEpisodes) {
            delay(AUTO_HIDE_MS)
            controlsVisible = false
        }
    }

    // Saat masuk/keluar layar penuh: tampilkan kontrol lagi (mode Fit/Fill TIDAK di-reset —
    // pilihan pengguna dipertahankan antara mode biasa dan layar penuh), dan naikkan resolusi
    // ke yang tertinggi saat masuk layar penuh supaya gambar tetap tajam.
    LaunchedEffect(isFullscreen) {
        controlsVisible = true
        if (!isFullscreen) return@LaunchedEffect
        val currentRank = qualityRank(streams.firstOrNull { it.url == streamUrl }?.quality)
        val best = streams.maxByOrNull { qualityRank(it.quality) } ?: return@LaunchedEffect
        if (best.url != streamUrl && qualityRank(best.quality) > currentRank) {
            pendingResumeAt = position
            onSelectQuality(best)
        }
    }

    LaunchedEffect(gestureHud) {
        if (gestureHud != null) {
            delay(800)
            gestureHud = null
        }
    }

    LaunchedEffect(doubleTapSeek) {
        if (doubleTapSeek != null) {
            delay(560)
            doubleTapSeek = null
        }
    }

    LaunchedEffect(aspectBadge) {
        if (aspectBadge != null) {
            delay(1600)
            aspectBadge = null
        }
    }

    // Layar penuh: orientasi mendatar dan system bar disembunyikan, jadi video benar-benar penuh.
    LaunchedEffect(isFullscreen) {
        activity?.requestedOrientation = if (isFullscreen) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
        val window = activity?.window ?: return@LaunchedEffect
        val controller = WindowCompat.getInsetsController(window, view)
        if (isFullscreen) {
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                if (duration > 0) onProgress(player.currentPosition, duration)
            }
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            activity?.window?.let { window ->
                WindowCompat.getInsetsController(window, view)
                    .show(WindowInsetsCompat.Type.systemBars())
            }
            activity?.window?.clearFlags(
                android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
            // Pemutar TIDAK di-release di sini: ia milik PlayerHub dan lanjut dipakai Mini Player.
        }
    }

    DisposableEffect(isPlaying) {
        activity?.window?.let { w ->
            if (isPlaying) {
                w.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            } else {
                w.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
        onDispose { }
    }

    /* ------------------------------------------------------------------- render ---- */

    // Di mode normal video diturunkan ke bawah status bar supaya jam dan indikator baterai tidak
    // menumpuk di atas gambar. Di mode layar penuh kotaknya memenuhi seluruh ruang yang diberikan
    // induknya (lihat catatan di atas komposable ini).
    // Dibaca di scope composable, BUKAN di dalam lambda `update` milik AndroidView.
    //
    // Lambda `update` berjalan di fase tata letak, jadi pembacaan state di dalamnya tidak dilacak
    // Compose: AndroidView tidak pernah dikomposisi ulang saat mode ukuran berubah dan resizeMode
    // tidak pernah diperbarui. Itulah sebabnya Fit / Penuhi layar / Regangkan sebelumnya tidak
    // berpengaruh sama sekali.
    // Fit/Fill berlaku di SEMUA mode — layar penuh, landscape, maupun mode biasa di Watch.
    // Dulu mode biasa dipaksa Fit, sehingga tombolnya mati rasa di sana.
    val resizeMode = aspect.resizeMode

    // Kotak mengikuti bentuk asli video (dengan batas aman untuk nilai aneh).
    val kotakAspect = videoAspect.coerceIn(0.75f, 2.6f)

    // Saat HP melandscape, kotak "mengikuti bentuk video" tidak cukup tinggi/lebar untuk layar:
    // video 16:9 di layar yang lebih lebar menyisakan bilah hitam, dan Fill tidak punya ruang
    // untuk meregangkan gambar karena kotaknya sendiri sudah sebesar video. Jadi pada Fill +
    // landscape (belum layar penuh), kotak memenuhi SELURUH layar — tanpa padding status bar —
    // dan gambar diregangkan mengisinya. Di Fit, kotak tetap mengikuti bentuk video.
    val orientasiLanskap = androidx.compose.ui.platform.LocalConfiguration.current.orientation ==
        android.content.res.Configuration.ORIENTATION_LANDSCAPE

    // Fill di mode biasa (potret): kotak video DIBESARKAN — lebih tinggi dari bentuk aslinya —
    // dan gambar diregangkan mengisinya, sehingga video terlihat lebih besar seperti pada
    // pemutar referensi (16:9 → ±1,62:1, tinggi naik 9,5%). Perubahan dianimasikan supaya terasa.
    // Di Fit, kotak kembali mengikuti bentuk asli video.
    val aspekKotakTarget =
        if (aspect == AspectMode.FILL) (kotakAspect * FILL_PEMBESAR).coerceAtLeast(1f)
        else kotakAspect
    val aspekKotak by androidx.compose.animation.core.animateFloatAsState(
        targetValue = aspekKotakTarget,
        animationSpec = androidx.compose.animation.core.tween(260),
        label = "aspekKotak",
    )

    val frameModifier = when {
        isFullscreen || inPip -> Modifier.fillMaxSize()
        aspect == AspectMode.FILL && orientasiLanskap -> Modifier.fillMaxSize()
        else ->
            Modifier
                .statusBarsPadding()
                .fillMaxWidth()
                .aspectRatio(aspekKotak)
    }

    val showLoading = playerError == null &&
        playbackState != Player.STATE_READY &&
        playbackState != Player.STATE_ENDED

    Box(
        modifier
            .then(frameModifier)
            .background(Color.Black)
    ) {
        /* ---------------------------------------------------------- gambar video ---- */

        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                    keepScreenOn = true
                    this.player = player
                }
            },
            update = { it.resizeMode = resizeMode },
            onRelease = { it.player = null },
            modifier = Modifier.fillMaxSize(),
        )

        /* --------------------------------------------------------- lapisan gestur ---- */

        // Lapisan terpisah, bukan modifier pada Box induk. AndroidView menelan sentuhan langsung
        // ke Compose, sehingga gestur yang dipasang di induknya tidak pernah diterima.
        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(locked) {
                    if (locked || inPip) return@pointerInput
                    detectTapGestures(
                        onTap = {
                            if (System.currentTimeMillis() - gestureFlags.lastDragEndAt > 250) {
                                controlsVisible = !controlsVisible
                            }
                        },
                        onDoubleTap = { offset ->
                            if (offset.x < size.width / 2f) {
                                player.seekTo((player.currentPosition - 10_000).coerceAtLeast(0L))
                                doubleTapSeek = DoubleTapSeek(forward = false, seconds = 10)
                            } else {
                                val max = if (duration > 0) duration else player.currentPosition
                                player.seekTo((player.currentPosition + 10_000).coerceAtMost(max))
                                doubleTapSeek = DoubleTapSeek(forward = true, seconds = 10)
                            }
                        },
                    )
                }
                .pointerInput(locked) {
                    if (locked || inPip) return@pointerInput
                    detectDragGestures(
                        onDragStart = { offset ->
                            dragSession = DragSession(
                                isLeft = offset.x < size.width / 2f,
                                width = size.width.toFloat().coerceAtLeast(1f),
                                height = size.height.toFloat().coerceAtLeast(1f),
                                startBrightness = brightness,
                                startVolume = volume,
                                startPosition = player.currentPosition,
                                startVolumeSystem = audioManager?.let { am ->
                                    val maks = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                    am.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maks
                                } ?: 1f,
                            )
                        },
                        onDragEnd = {
                            dragSession = null
                            gestureFlags.lastDragEndAt = System.currentTimeMillis()
                        },
                        onDragCancel = {
                            dragSession = null
                            gestureFlags.lastDragEndAt = System.currentTimeMillis()
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            val session = dragSession ?: return@detectDragGestures
                            // Geser ke kanan/kiri untuk melompati waktu SUDAH DIHAPUS — sebelumnya
                            // gerakan itu tanpa sengaja menggeser posisi video. Yang tersisa hanya
                            // geser vertikal: kiri layar = kecerahan, kanan layar = volume.
                            if (kotlin.math.abs(dragAmount.y) >= kotlin.math.abs(dragAmount.x)) {
                                session.accumulatedY += dragAmount.y
                                // Faktor 0.55: harus menggeser ~1,8× tinggi layar untuk dari nol ke
                                // penuh — sebelumnya satu gesekan pendek langsung mengubah besar.
                                val delta = -session.accumulatedY / session.height * 0.55f
                                if (session.isLeft) {
                                    brightness = (session.startBrightness + delta)
                                        .coerceIn(0.02f, 1f)
                                    applyBrightness(activity, brightness)
                                    gestureHud = GestureHud(GestureKind.Brightness, brightness)
                                } else {
                                    // Volume gestur mengikuti **volume sistem**: geser mengubah
                                    // STREAM_MUSIC sungguhan, jadi HUD dan tombol volume fisik
                                    // selalu menunjukkan angka yang sama.
                                    val audio = audioManager
                                    if (audio != null) {
                                        val maks = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                                            .coerceAtLeast(1)
                                        val target = ((session.startVolumeSystem +
                                            delta) * maks).roundToInt().coerceIn(0, maks)
                                        // FLAG_SHOW_UI: HUD volume sistem tampil, sama seperti tombol fisik.
                                        audio.setStreamVolume(AudioManager.STREAM_MUSIC, target, AudioManager.FLAG_SHOW_UI)
                                        volumeSystem = target.toFloat() / maks
                                        gestureHud = GestureHud(GestureKind.Volume, volumeSystem)
                                    } else {
                                        volume = (session.startVolume + delta).coerceIn(0f, 1f)
                                        player.volume = volume
                                        gestureHud = GestureHud(GestureKind.Volume, volume)
                                    }
                                }
                            }
                        },
                    )
                }
        )

        /* ------------------------------------------------------- status pemutaran ---- */

        // Indikator memuat besar hanya dipakai saat kontrol sedang tidak tampil. Kalau kontrol
        // tampil, indikatornya menyatu di tombol putar (lihat PlayButton) supaya tidak menimpa
        // tombolnya.
        // Pemberitahuan pemulihan: kapsul kecil di bawah pemutar, hilang sendiri setelah beberapa
        // detik. Diberitahukan supaya pengguna tahu mengapa video mulai dari awal.
        catatanPemulihan?.let { pesan ->
            LaunchedEffect(pesan) {
                delay(4500)
                catatanPemulihan = null
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(bottom = 96.dp),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Row(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.62f))
                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(50))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        KyoraIcons.Info,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(13.dp),
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        pesan,
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 10.5.sp,
                    )
                }
            }
        }

        if (showLoading && (!controlsVisible || locked)) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    // Penanda yang sama dengan halaman detail: potret bulat dengan cincin kemajuan
                    // di sisinya. Ukurannya disesuaikan supaya tetap ringkas di atas video.
                    KyoraFaceLoadingRing(size = 76.dp)
                    Spacer(Modifier.height(12.dp))
                    val percent = if (duration > 0) {
                        ((buffered.toFloat() / duration) * 100).toInt().coerceIn(0, 100)
                    } else -1
                    Text(
                        if (percent > 0) "Memuat $percent%" else "Memuat video…",
                        color = Color.White.copy(alpha = 0.75f),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }

        playerError?.let { message ->
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.82f)),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 30.dp),
                ) {
                    Icon(
                        imageVector = KyoraIcons.CloudOff,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.size(30.dp),
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Video tidak bisa diputar",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        message,
                        color = Color.White.copy(alpha = 0.65f),
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        textAlign = TextAlign.Center,
                    )
                    // Saran cadangan: sumber kadang hanya bermasalah pada satu resolusi.
                    // Mengganti kualitas sering menyelesaikannya tanpa perlu menunggu.
                    if (streams.size > 1) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "Kalau tetap gagal, coba ganti resolusi — biasanya sumber pada " +
                                "resolusi lain masih sehat.",
                            color = Color.White.copy(alpha = 0.55f),
                            fontSize = 10.5.sp,
                            lineHeight = 15.sp,
                            textAlign = TextAlign.Center,
                        )
                    }
                    diagnosa?.let { d ->
                        Spacer(Modifier.height(10.dp))
                        Text(
                            d,
                            color = Color.White.copy(alpha = 0.45f),
                            fontSize = 9.sp,
                            lineHeight = 12.sp,
                            textAlign = TextAlign.Center,
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PillButton(label = "Coba Lagi") {
                            // Ambil data episode segar dulu (token URL bisa sudah kedaluwarsa).
                            muatUlangSegar()
                        }
                        // Hanya muncul kalau memang ada pilihan lain.
                        if (streams.size > 1) {
                            PillButton(label = "Ganti Resolusi") { showSettings = true }
                        }
                    }
                }
            }
        }

        /* -------------------------------------------------------- petunjuk gestur ---- */

        gestureHud?.let { hud ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                HudPill(
                    label = if (hud.kind == GestureKind.Brightness) "Kecerahan" else "Volume",
                    fraction = hud.fraction,
                    icon = if (hud.kind == GestureKind.Brightness) {
                        KyoraIcons.Brightness6
                    } else {
                        volumeIcon(hud.fraction)
                    },
                )
            }
        }

        doubleTapSeek?.let { seek ->
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = 30.dp),
                contentAlignment = if (seek.forward) Alignment.CenterEnd else Alignment.CenterStart,
            ) {
                Row(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.5f))
                        .padding(horizontal = 15.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = if (seek.forward) KyoraIcons.Forward10
                        else KyoraIcons.Replay10,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("${seek.seconds}s", color = Color.White, fontSize = 11.5.sp)
                }
            }
        }

        aspectBadge?.let { text ->
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(top = 60.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                Text(
                    text,
                    color = Color.White,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.62f))
                        .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(50))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
        }

        /* -------------------------------------------------------------- kontrol ---- */

        AnimatedVisibility(
            visible = controlsVisible && !locked && !inPip,
            // Kontrol muncul/hilang **seketika** — tanpa animasi sama sekali. Permintaan
            // pengguna: setiap tunda terasa mengganggu saat menyentuh pemutar.
            enter = fadeIn(tween(0)),
            exit = fadeOut(tween(0)),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(Modifier.fillMaxSize()) {
                // Scrim lembut di atas dan bawah supaya kontrol tetap terbaca tanpa terlihat berat.
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent)
                            )
                        )
                )
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f))
                            )
                        )
                )

                // Susunan kolom: baris atas, transport di ruang sisa, bar waktu di bawah. Dipakai
                // kolom — bukan align terpisah — supaya ketiganya tidak mungkin bertumpuk.
                Column(
                    Modifier
                        .fillMaxSize()
                        .then(if (isFullscreen) Modifier.navigationBarsPadding() else Modifier)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    TopControls(
                        title = title,
                        episodeLabel = episodeLabel,
                        isFullscreen = isFullscreen,
                        locked = locked,
                        hasEpisodes = episodes.isNotEmpty(),
                        onBack = onBack,
                        onToggleLock = { locked = !locked },
                        onEpisodes = { showEpisodes = true },
                        onSettings = { showSettings = true },
                        onCycleAspect = cycleAspect,
                        onFullscreen = { onFullscreenChange(!isFullscreen) },
                        aspect = aspect,
                    )

                    Box(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        TransportRow(
                            isPlaying = isPlaying,
                            hasPrev = hasPrev,
                            hasNext = hasNext,
                            onPrev = onPrev,
                            onNext = onNext,
                            isBuffering = isBuffering && playerError == null,
                            onTogglePlay = {
                                if (player.isPlaying) player.pause() else player.play()
                                controlsVisible = true
                            },
                        )
                    }

                    TimeBar(
                        position = position,
                        duration = duration,
                        buffered = buffered,
                        onSeek = { fraction ->
                            if (duration > 0) player.seekTo((duration * fraction).toLong())
                        },
                    )
                }

            }
        }

        /* ----------------------------------------------------------- lewati intro ---- */

        // Lapisan MANDIRI — sengaja tidak ikut `controlsVisible`. Kalau tombolnya ditaruh di
        // dalam kontrol, dia akan tersembunyi setelah beberapa detik padahal intro masih jalan
        // dan tombolnya justru masih dibutuhkan.
        TombolLewati(
            player = player,
            skipTimes = skipTimes,
            // PiP tidak menghalangi: tombol tetap muncul di jendela kecil sekalipun. Dimatikan
            // lewat Pengaturan pemutar berarti tombolnya tidak pernah muncul sama sekali.
            terhalang = locked || switchingLabel != null || !skipAktif,
            onLewati = { selesai ->
                lewatiBarusan = true
                player.seekTo((selesai * 1000f).toLong())
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .then(if (isFullscreen) Modifier.navigationBarsPadding() else Modifier),
        )

        // Terkunci: hanya tombol buka kunci yang tampil, dan lapisan gestur ikut dimatikan.
        // Sebelumnya kontrol lain tetap tampil dan tetap bisa ditekan, sehingga tombol kunci
        // terasa tidak berfungsi sama sekali.
        if (locked) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                Box(Modifier.padding(16.dp)) {
                    CircleIconButton(
                        icon = KyoraIcons.LockOpen,
                        label = "Buka kunci",
                        size = 40,
                        onClick = { locked = false; controlsVisible = true },
                    )
                }
            }
        }

        /* ------------------------------------------------------- pindah episode ---- */

        // Ditampilkan menutupi seluruh area video (termasuk kontrol) selama episode baru dimuat,
        // jadi jelas bahwa perpindahan sedang berjalan, bukan aplikasi yang berhenti merespons.
        switchingLabel?.let { label ->
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.74f)),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    KyoraFaceLoadingRing(size = 72.dp)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Memuat $label",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Sebentar ya, episode barunya sedang disiapkan…",
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 11.sp,
                    )
                }
            }
        }
    }

    /* ------------------------------------------------ panel pengaturan (popup) ---- */

    if (showSettings) {
        SettingsPopup(
            isFullscreen = isFullscreen,
            speed = speed,
            onSpeed = { speed = it },
            streams = streams,
            currentStreamUrl = streamUrl,
            onQuality = { stream ->
                if (stream.url != streamUrl) {
                    pendingResumeAt = position
                    onSelectQuality(stream)
                }
            },
            aspect = aspect,
            onAspect = { aspect = it },
            subtitlesOn = subtitlesOn,
            textTracks = textTracks,
            selectedTrackIndex = selectedTrackIndex,
            onSubtitlesOff = {
                subtitlesOn = false
                selectedTrackIndex = null
                player.trackSelectionParameters = player.trackSelectionParameters
                    .buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                    .build()
            },
            onSubtitleTrack = { track ->
                subtitlesOn = true
                selectedTrackIndex = track.index
                val group = player.currentTracks.groups.getOrNull(track.groupIndex)
                if (group != null) {
                    player.trackSelectionParameters = player.trackSelectionParameters
                        .buildUpon()
                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                        .setOverrideForType(
                            TrackSelectionOverride(group.mediaTrackGroup, track.trackIndex)
                        )
                        .build()
                }
            },
            skipAktif = skipAktif,
            onToggleSkip = onToggleSkip,
            onDismiss = { showSettings = false },
        )
    }

    // Unduhan dari dalam pemutar.
    //
    // Sebelumnya berkas diambil lewat `DownloadManager` ke folder Downloads publik, sehingga Kyora
    // sama sekali tidak bisa mengelolanya: tidak ada status, tidak bisa dilanjutkan, tidak bisa
    // diputar kembali di aplikasi, dan satu episode bisa terunduh berkali-kali. Sekarang
    // permintaannya masuk ke [com.kyora.app.data.KyoraDownloads] — mesin yang sama dengan tombol
    // unduh di halaman detail — jadi hasilnya bisa dikelola, dilanjutkan, dan diputar offline.
    if (showDownloadSheet) {
        val pilih = streams.filter { it.url.isNotBlank() }
        if (pilih.isEmpty() || animeSlug.isNullOrBlank()) {
            // Tanpa slug anime, permintaan tidak bisa dikelompokkan per judul di halaman Unduhan.
            // Daripada membuat catatan yang salah tempat, panelnya ditutup.
            showDownloadSheet = false
        } else {
            com.kyora.app.ui.components.DownloadEpisodeSheet(
                episode = Episode(
                    slug = currentEpisodeSlug.orEmpty(),
                    number = currentEpisodeNumber ?: episodeLabel?.filter { it.isDigit() },
                    title = episodeLabel ?: "Episode",
                ),
                animeSlug = animeSlug.orEmpty(),
                animeTitle = animeTitle ?: title,
                poster = poster,
                streams = pilih,
                onConfirm = { kualitas ->
                    val masuk = com.kyora.app.data.KyoraDownloads.antrekan(
                        listOf(
                            com.kyora.app.data.UnduhanPermintaan(
                                animeSlug = animeSlug.orEmpty(),
                                animeTitle = animeTitle ?: title,
                                poster = poster,
                                episode = Episode(
                                    slug = currentEpisodeSlug.orEmpty(),
                                    number = currentEpisodeNumber ?: episodeLabel?.filter { it.isDigit() },
                                    title = episodeLabel ?: "Episode",
                                ),
                                streams = emptyList(),
                                headers = streamHeaders,
                                preferensi = kualitas,
                            )
                        )
                    )
                    Toast.makeText(
                        context,
                        if (masuk > 0) "Mengunduh $kualitas" else "Episode itu sudah ada di perangkat",
                        Toast.LENGTH_SHORT,
                    ).show()
                    showDownloadSheet = false
                },
                onDismiss = { showDownloadSheet = false },
            )
        }
    }

    if (showEpisodes) {
        EpisodeSheet(
            episodes = episodes,
            onDownload = {
                showEpisodes = false
                showDownloadSheet = true
            },
            currentSlug = currentEpisodeSlug,
            onSelect = { showEpisodes = false; onSelectEpisode(it) },
            onDismiss = { showEpisodes = false },
        )
    }

    LaunchedEffect(speed) { com.kyora.app.KyoraApplication.repo.playbackSpeed = speed }
}

/* ------------------------------------------------------------------ kontrol ---- */

@Composable
private fun TopControls(
    title: String,
    episodeLabel: String?,
    isFullscreen: Boolean,
    locked: Boolean,
    hasEpisodes: Boolean,
    onBack: () -> Unit,
    onToggleLock: () -> Unit,
    onEpisodes: () -> Unit,
    onSettings: () -> Unit,
    onCycleAspect: () -> Unit,
    onFullscreen: () -> Unit,
    aspect: AspectMode,
) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Pill judul sekaligus tombol kembali. Lebarnya dibatasi eksplisit; memakai weight
        // bersamaan dengan Spacer berweight membuat ruangnya terbagi dua dan judul terpotong.
        Row(
            Modifier
                // Dibuat lebih pendek supaya deretan ikon (popup, pengaturan, layar penuh)
                // tidak terpotong di perangkat berlayar sempit.
                .widthIn(max = 152.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.Black.copy(alpha = 0.55f))
                .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(50))
                .clickable { if (isFullscreen) onFullscreen() else onBack() }
                .padding(start = 5.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(24.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = KyoraIcons.ArrowBack,
                    contentDescription = "Kembali",
                    tint = Color.White,
                    modifier = Modifier.size(14.dp),
                )
            }
            Spacer(Modifier.width(9.dp))
            Text(
                text = episodeLabel?.let { "$it · $title" } ?: title,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(Modifier.weight(1f))

        Row(
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isFullscreen) {
                CircleIconButton(
                    icon = if (locked) KyoraIcons.LockOpen else KyoraIcons.Lock,
                    label = if (locked) "Buka kunci" else "Kunci layar",
                    onClick = onToggleLock,
                )
                if (hasEpisodes) {
                    CircleIconButton(
                        icon = KyoraIcons.PlaylistPlay,
                        label = "Daftar episode",
                        onClick = onEpisodes,
                    )
                }
            }
            // Fit/Fill: tampil di semua mode sebagai pil teks yang jelas (bukan hanya ikon),
            // supaya pengguna langsung tahu mode yang aktif — termasuk di Watch mode biasa.
            Row(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.45f))
                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(50))
                        .clickable { onCycleAspect() }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        KyoraIcons.AspectRatio,
                        contentDescription = "Ukuran layar",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        aspect.label.uppercase(),
                        color = Color.White,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.4.sp,
                    )
                }
            CircleIconButton(
                icon = KyoraIcons.Settings,
                label = "Pengaturan streaming",
                onClick = onSettings,
            )
            CircleIconButton(
                icon = if (isFullscreen) KyoraIcons.FullscreenExit else KyoraIcons.Fullscreen,
                label = "Layar penuh",
                onClick = onFullscreen,
            )
        }
    }
}

@Composable
private fun TransportRow(
    isPlaying: Boolean,
    isBuffering: Boolean,
    hasPrev: Boolean,
    hasNext: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onTogglePlay: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(30.dp),
    ) {
        SideButton(
            icon = KyoraIcons.SkipPrevious,
            label = "Episode sebelumnya",
            enabled = hasPrev,
            onClick = onPrev,
        )
        PlayButton(isPlaying = isPlaying, isBuffering = isBuffering, onClick = onTogglePlay)
        SideButton(
            icon = KyoraIcons.SkipNext,
            label = "Episode berikutnya",
            enabled = hasNext,
            onClick = onNext,
        )
    }
}

/**
 * Tombol putar/jeda di tengah.
 *
 * Saat video sedang memuat, ikonnya berganti jadi indikator putar **di dalam tombol yang sama** —
 * bukan lingkaran terpisah yang menimpa tombolnya. Jadi tidak ada dua elemen yang saling
 * bertumpuk, dan posisinya tetap satu tempat.
 */
@Composable
private fun PlayButton(isPlaying: Boolean, isBuffering: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(60.dp)
            .clip(RoundedCornerShape(50))
            .background(SolidColor(Color.Black.copy(alpha = 0.45f)))
            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(50))
            .kyoraClickableTight(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (isBuffering) {
            // Cincin potret juga di sini, ukuran kecil supaya pas di dalam tombol 56 dp.
            KyoraFaceLoadingRing(size = 42.dp)
        } else {
            Icon(
                imageVector = if (isPlaying) KyoraIcons.Pause else KyoraIcons.PlayArrow,
                contentDescription = if (isPlaying) "Jeda" else "Putar",
                tint = Color.White,
                modifier = Modifier.size(30.dp),
            )
        }
    }
}

@Composable
private fun SideButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val alpha by animateFloatAsState(
        targetValue = if (enabled) 1f else 0.22f,
        label = "sideAlpha",
    )
    Box(
        Modifier
            .size(46.dp)
            .alpha(alpha)
            .clip(RoundedCornerShape(50))
            .background(Color.Black.copy(alpha = 0.40f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(50))
            .kyoraClickableTight(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = Color.White,
            modifier = Modifier.size(24.dp),
        )
    }
}

@Composable
private fun CircleIconButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    size: Int = 34,
) {
    Box(
        Modifier
            .size(size.dp)
            .clip(RoundedCornerShape(50))
            .background(Color.Black.copy(alpha = 0.55f))
            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(50))
            .kyoraClickableTight(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = Color.White,
            modifier = Modifier.size((size * 0.48f).dp),
        )
    }
}

/** Lebar gelembung waktu yang mengikuti jari saat menggeser. */
private val LEBAR_WAKTU = 68.dp

/**
 * Tombol **Lewati Intro / Lewati Outro**.
 *
 * Visibilitasnya **murni hasil hitungan posisi video**, bukan timer. Konsekuensinya persis seperti
 * yang diinginkan: tombol muncul begitu posisi masuk jendela intro, dan hilang sendiri tepat saat
 * jendela itu berakhir — jadi kalau tidak diketuk, tombolnya memang bertahan sampai intro selesai.
 *
 * Setelah diketuk, tombol disembunyikan sampai posisi keluar dari jendela itu. Tanpa itu, tombol
 * akan berkedip kembali selama proses seek berjalan.
 */
@Composable
private fun TombolLewati(
    player: Player,
    skipTimes: SkipTimes,
    terhalang: Boolean,
    onLewati: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Ticker sendiri. `position` milik layar induk sengaja hanya diperbarui saat kontrol tampil
    // (hemat komposisi), jadi tombol ini TIDAK boleh bergantung padanya: kalau kontrol sudah
    // tersembunyi saat intro mulai, posisinya beku dan tombolnya tidak pernah muncul. Ticker ini
    // hanya mengomposisi ulang tombol kecil ini, bukan seluruh pemutar.
    var posisiMs by remember { mutableLongStateOf(0L) }
    LaunchedEffect(player, skipTimes) {
        if (!skipTimes.ada) return@LaunchedEffect
        while (true) {
            val p = player.currentPosition.coerceAtLeast(0L)
            if (p != posisiMs) posisiMs = p
            delay(200)
        }
    }
    val detik = posisiMs / 1000f
    // Muncul TEPAT saat posisi menyentuh awal intro — bukan 1,5 detik lebih dulu — supaya tombol
    // tidak pernah muncul sebelum intro terlihat. Selama tidak ditekan, tombol bertahan sampai
    // jendela berakhir.
    val diIntro = skipTimes.op?.let { detik >= it.mulai && detik < it.selesai } == true
    val diOutro = !diIntro && skipTimes.ed?.let { detik >= it.mulai && detik < it.selesai } == true

    val jendela = when {
        diIntro -> skipTimes.op to "Lewati Intro"
        diOutro -> skipTimes.ed to "Lewati Outro"
        else -> null
    }
    // Waktu akhir jendela yang sudah pernah dilewati. Selama posisi belum melewatinya, tombol
    // tidak boleh muncul lagi — tanpa ini, seek yang mendarat sedikit sebelum akhir intro membuat
    // tombol berkedip dan melompat berkali-kali (video ikut ter-skip). Di-reset saat posisi kembali
    // ke sebelum jendela (putar ulang), supaya tombol muncul lagi dari awal.
    var lewatiHingga by remember(skipTimes) { mutableFloatStateOf(-1f) }
    val awalJendela = jendela?.first?.mulai ?: -1f
    LaunchedEffect(awalJendela, detik < awalJendela) {
        if (awalJendela >= 0f && detik < awalJendela) lewatiHingga = -1f
    }

    val tampil = jendela != null && detik > lewatiHingga && !terhalang
    AnimatedVisibility(
        visible = tampil,
        enter = fadeIn(tween(200)) + slideInHorizontally(tween(220)) { it / 3 },
        exit = fadeOut(tween(160)),
        modifier = modifier,
    ) {
        val rentang = jendela?.first ?: return@AnimatedVisibility
        val label = jendela?.second.orEmpty()
        // Sisa jendela: memberi tahu berapa lama tombol ini masih berguna.
        val panjang = (rentang.selesai - rentang.mulai).coerceAtLeast(1f)
        val progres = ((detik - rentang.mulai) / panjang).coerceIn(0f, 1f)

        Row(
            Modifier
                // Duduk tepat di atas bar waktu: tinggi bar waktu + jarak tepi kolom kontrol.
                .padding(end = 14.dp, bottom = 46.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(Color.Black.copy(alpha = 0.68f))
                .border(1.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(11.dp))
                .clickable {
                    lewatiHingga = rentang.selesai
                    onLewati(rentang.selesai)
                }
                .padding(horizontal = 13.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = KyoraIcons.SkipNext,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(17.dp),
            )
            Spacer(Modifier.width(8.dp))
            Column {
                Text(
                    label,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(4.dp))
                Box(
                    Modifier
                        .width(76.dp)
                        .height(2.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.22f)),
                ) {
                    Box(
                        Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progres)
                            .background(Color.White.copy(alpha = 0.85f)),
                    )
                }
            }
        }
    }
}

@Composable
private fun TimeBar(
    position: Long,
    duration: Long,
    buffered: Long,
    onSeek: (Float) -> Unit,
) {
    // Fraksi yang sedang digeser (`null` = tidak sedang menggeser).
    var geser by remember { mutableStateOf<Float?>(null) }
    // Gelembung tetap ada selama animasi keluar, jadi dipisah dari `geser`.
    var tampil by remember { mutableStateOf(false) }
    // Geometri bar di dalam TimeBar, supaya gelembung tepat di atas posisi jari.
    var offsetBar by remember { mutableFloatStateOf(0f) }
    var lebarBar by remember { mutableFloatStateOf(1f) }
    var lebarTimeBar by remember { mutableIntStateOf(1) }
    // Waktu tujuan yang sedang ditunjuk jari.
    var waktuPratinjau by remember { mutableLongStateOf(0L) }
    // Gelembung sengaja bertahan sesaat setelah jari diangkat supaya waktu tujuannya sempat
    // terbaca; percobaan sembunyi yang tertunda dibatalkan bila jari menempel lagi.
    val scope = rememberCoroutineScope()
    var tundaSembunyi by remember { mutableStateOf<Job?>(null) }

    Box(
        Modifier
            .fillMaxWidth()
            .onGloballyPositioned { lebarTimeBar = it.size.width.coerceAtLeast(1) },
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color.Black.copy(alpha = 0.55f))
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
                .padding(horizontal = 14.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                formatTime(position),
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.width(11.dp))
            Box(
                Modifier
                    .weight(1f)
                    .onGloballyPositioned {
                        offsetBar = it.positionInParent().x
                        lebarBar = it.size.width.toFloat().coerceAtLeast(1f)
                    },
            ) {
                SeekBar(
                    position = position,
                    duration = duration,
                    buffered = buffered,
                    enabled = duration > 0,
                    onSeek = onSeek,
                    onPreview = { f ->
                        tundaSembunyi?.cancel()
                        tundaSembunyi = null
                        geser = f
                        tampil = true
                        if (duration > 0) waktuPratinjau = (duration * f).toLong()
                    },
                    onPreviewEnd = {
                        tundaSembunyi = scope.launch {
                            delay(1200)
                            tampil = false
                        }
                    },
                )
            }
            Spacer(Modifier.width(11.dp))
            Text(
                if (duration > 0) formatTime(duration) else "--:--",
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Medium,
            )
        }

        // Gelembung waktu: mengikuti jari, dan dijepit supaya tidak keluar layar.
        val f = geser
        if (f != null) {
            with(LocalDensity.current) {
                val lebarKotakPx = LEBAR_WAKTU.toPx()
                val xDiinginkan = offsetBar + f * lebarBar - lebarKotakPx / 2f
                val xJepit = xDiinginkan.coerceIn(
                    0f,
                    (lebarTimeBar - lebarKotakPx).coerceAtLeast(0f),
                )
                GelembungWaktu(
                    visible = tampil,
                    waktu = waktuPratinjau,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset {
                            IntOffset(
                                xJepit.roundToInt(),
                                -(42.dp.toPx()).roundToInt(),
                            )
                        },
                )
            }
        }
    }
}

/**
 * Gelembung kecil di atas progress bar yang menampilkan **waktu tujuan** saat menggeser.
 *
 * Sengaja tanpa bingkai video: ringan, tidak butuh jaringan, dan penggeseran tetap presisi.
 */
@Composable
private fun GelembungWaktu(
    visible: Boolean,
    waktu: Long,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(130)) + scaleIn(tween(150), initialScale = 0.9f),
        exit = fadeOut(tween(150)) + scaleOut(tween(150), targetScale = 0.94f),
        modifier = modifier,
    ) {
        Box(
            Modifier
                .width(LEBAR_WAKTU)
                .clip(RoundedCornerShape(50))
                .background(Color.Black.copy(alpha = 0.80f))
                .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(50))
                .padding(vertical = 5.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                formatTime(waktu),
                color = Color.White,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun SeekBar(
    position: Long,
    duration: Long,
    buffered: Long,
    enabled: Boolean,
    onSeek: (Float) -> Unit,
    /** Dipanggil terus-menerus selama menggeser, membawa fraksi posisi saat ini. */
    onPreview: (Float) -> Unit = {},
    /** Dipanggil saat geseran selesai/dibatalkan, supaya pratinjau bisa menghilang. */
    onPreviewEnd: () -> Unit = {},
) {
    var dragFraction by remember { mutableFloatStateOf(-1f) }

    val progress = when {
        dragFraction >= 0f -> dragFraction
        duration > 0 -> (position.toFloat() / duration).coerceIn(0f, 1f)
        else -> 0f
    }
    val bufferedFraction = if (duration > 0) {
        (buffered.toFloat() / duration).coerceIn(0f, 1f)
    } else 0f

    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = TICK_MS.toInt(), easing = LinearEasing),
        label = "seekProgress",
    )
    val shown = if (dragFraction >= 0f) dragFraction else animatedProgress

    Box(
        Modifier
            .fillMaxWidth()
            .height(26.dp)
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    onSeek((offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f))
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        dragFraction =
                            (offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                        onPreview(dragFraction)
                    },
                    onDragEnd = {
                        if (dragFraction >= 0f) onSeek(dragFraction)
                        dragFraction = -1f
                        onPreviewEnd()
                    },
                    onDragCancel = {
                        dragFraction = -1f
                        onPreviewEnd()
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        dragFraction = (dragFraction + dragAmount / size.width.toFloat()
                            .coerceAtLeast(1f)).coerceIn(0f, 1f)
                        onPreview(dragFraction)
                    },
                )
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        val aksenPlayer = com.kyora.app.ui.theme.warnaAksen()
        val tebal = if (dragFraction >= 0f) 8.dp else 5.dp
        Box(
            Modifier
                .fillMaxWidth()
                .height(tebal)
                .clip(RoundedCornerShape(3.dp))
                .background(Color.White.copy(alpha = 0.24f))
        )
        Box(
            Modifier
                .fillMaxWidth(bufferedFraction)
                .height(tebal)
                .clip(RoundedCornerShape(3.dp))
                .background(Color.White.copy(alpha = 0.38f))
        )
        Box(
            Modifier
                .fillMaxWidth(shown)
                .height(tebal)
                .clip(RoundedCornerShape(3.dp))
                .background(
                    androidx.compose.ui.graphics.SolidColor(aksenPlayer),
                ),
        )
        Box(
            Modifier.fillMaxWidth(shown),
            contentAlignment = Alignment.CenterEnd,
        ) {
            // Thumb membesar saat digeser + pendar aksen — terasa lebih responsif.
            val ukuranThumb by animateDpAsState(if (dragFraction >= 0f) 18.dp else 13.dp, label = "thumb")
            Box(
                Modifier
                    .size(ukuranThumb + 10.dp)
                    .background(aksenPlayer.copy(alpha = 0.22f), RoundedCornerShape(50)),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .size(ukuranThumb)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White),
                )
            }
        }
    }
}

@Composable
private fun PillButton(label: String, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.16f))
            .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(12.dp))
            .kyoraClickableTight(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 10.dp)
    ) {
        Text(label, color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun HudPill(label: String, fraction: Float, icon: ImageVector) {
    Column(
        Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.Black.copy(alpha = 0.52f))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(18.dp))
        Spacer(Modifier.height(7.dp))
        Text(label, color = Color.White, fontSize = 10.sp)
        Spacer(Modifier.height(6.dp))
        Box(
            Modifier
                .width(80.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color.White.copy(alpha = 0.22f))
        ) {
            Box(
                Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .height(4.dp)
                    .background(Color.White)
            )
        }
    }
}

/* -------------------------------------------------- panel pengaturan (popup) ---- */

/**
 * Panel pengaturan bergaya popup.
 *
 * Bukan bottom sheet: panelnya berupa kartu kaca melayang di atas scrim, seperti menu pengaturan
 * pemutar pada umumnya. Memakai jendela `Dialog` supaya kartunya tidak terbatas pada tinggi kotak
 * video — di mode portrait kotak 16:9 hanya setinggi ~200 dp, tidak cukup untuk panel ini.
 *
 * Isinya sengaja menampung resolusi, subtitle, dan download sekaligus, sehingga deretan chip di
 * bawah pemutar tidak lagi diperlukan.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun SettingsPopup(
    isFullscreen: Boolean,
    speed: Float,
    onSpeed: (Float) -> Unit,
    streams: List<Stream>,
    currentStreamUrl: String,
    onQuality: (Stream) -> Unit,
    aspect: AspectMode,
    onAspect: (AspectMode) -> Unit,
    subtitlesOn: Boolean,
    textTracks: List<TrackChoice>,
    selectedTrackIndex: Int?,
    onSubtitlesOff: () -> Unit,
    onSubtitleTrack: (TrackChoice) -> Unit,
    /** Tombol Lewati Intro/Outro aktif atau tidak. */
    skipAktif: Boolean = true,
    onToggleSkip: (Boolean) -> Unit = {},
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = com.kyora.app.ui.theme.KyoraSheetSurface,
        scrimColor = Color.Black.copy(alpha = 0.6f),
        dragHandle = {
            Box(
                Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .size(width = 38.dp, height = 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White.copy(alpha = 0.22f))
            )
        },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 28.dp)
        ) {
                // Header: judul + subjudul kecil, bukan hanya satu kata — memberi konteks
                // tanpa perlu membaca seluruh isi sheet.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Pengaturan Pemutar",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "Resolusi · kecepatan · ukuran layar · subtitle",
                            color = Color.White.copy(alpha = 0.5f),
                            fontSize = 10.5.sp,
                        )
                    }
                    CircleIconButton(
                        icon = KyoraIcons.Close,
                        label = "Tutup",
                        size = 30,
                        onClick = onDismiss,
                    )
                }

                PopupSection("Resolusi") {
                    if (streams.isEmpty()) {
                        PopupNote("Episode ini tidak menyediakan pilihan resolusi.")
                    } else {
                        // Urut kualitas tertinggi → terendah. Daftar dari server bisa acak,
                        // dan itu yang membuat pilihan resolusi terasa "ngaco".
                        val urut = streams.sortedByDescending { angkaKualitas(it.quality) }
                        ChipWrap(
                            options = urut.map { it.quality },
                            selectedIndex = urut.indexOfFirst { it.url == currentStreamUrl },
                            onSelect = { onQuality(urut[it]) },
                        )
                    }
                }

                PopupSection("Kecepatan") {
                    ChipWrap(
                        options = SPEED_OPTIONS.map { formatSpeedLabel(it) },
                        selectedIndex = SPEED_OPTIONS.indexOfFirst { it == speed },
                        onSelect = { onSpeed(SPEED_OPTIONS[it]) },
                    )
                }

                // Ukuran layar (Fit/Fill) berlaku di semua mode sekarang, jadi seksi ini
                // selalu tampil — bukan hanya di layar penuh.
                PopupSection("Ukuran layar") {
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        AspectMode.entries.forEach { mode ->
                            PopupRow(
                                label = mode.label,
                                trailing = mode.hint,
                                selected = mode == aspect,
                                onClick = { onAspect(mode) },
                            )
                        }
                    }
                }

                PopupSection("Subtitle") {
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        if (textTracks.isEmpty()) {
                            PopupNote(
                                "Video ini tidak menyertakan track subtitle terpisah. Sub Indo pada " +
                                    "umumnya sudah menyatu di dalam berkas videonya."
                            )
                        } else {
                            PopupRow(
                                label = "Nonaktif",
                                selected = !subtitlesOn,
                                onClick = onSubtitlesOff,
                            )
                            textTracks.forEach { track ->
                                PopupRow(
                                    label = track.label,
                                    trailing = track.language?.uppercase(),
                                    selected = subtitlesOn && selectedTrackIndex == track.index,
                                    onClick = { onSubtitleTrack(track) },
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))
        }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun EpisodeSheet(
    episodes: List<Episode>,
    currentSlug: String?,
    onSelect: (Episode) -> Unit,
    onDismiss: () -> Unit,
    /** Buka sheet unduhan — tombol selalu tampil, tidak ikut kegeser daftar. */
    onDownload: (() -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = com.kyora.app.ui.theme.KyoraSheetSurface,
        scrimColor = Color.Black.copy(alpha = 0.6f),
        dragHandle = {
            Box(
                Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .size(width = 38.dp, height = 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White.copy(alpha = 0.22f))
            )
        },
    ) {
        Column(
            Modifier
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onDownload != null) {
                    // Tombol unduh: tetap di header, selalu terlihat meski daftar digeser.
                    Box(
                        Modifier
                            .size(width = 46.dp, height = 41.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(com.kyora.app.ui.theme.warnaAksen().copy(alpha = 0.20f))
                            .border(
                                1.dp,
                                com.kyora.app.ui.theme.warnaAksen().copy(alpha = 0.55f),
                                RoundedCornerShape(13.dp),
                            )
                            .clickable { onDownload() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = KyoraIcons.Download,
                            contentDescription = "Unduh episode ini",
                            tint = Color.White,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        "Daftar Episode",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "Ketuk nomor untuk berpindah episode",
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 10.5.sp,
                    )
                }
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(com.kyora.app.ui.theme.warnaAksen().copy(alpha = 0.18f))
                        .border(
                            1.dp,
                            com.kyora.app.ui.theme.warnaAksen().copy(alpha = 0.45f),
                            RoundedCornerShape(50),
                        )
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                ) {
                    Text(
                        "${episodes.size} EPS",
                        color = com.kyora.app.ui.theme.warnaAksen(),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color.White.copy(alpha = 0.09f)),
            )
            Spacer(Modifier.height(12.dp))
            episodes.chunked(4).forEach { row ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    row.forEach { ep ->
                        val selected = ep.slug == currentSlug
                        Box(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    when {
                                        // Episode aktif: gradien aksi penuh — paling menonjol,
                                        // sama dengan tombol utama aplikasi.
                                        selected -> com.kyora.app.ui.theme.aksiGradien()
                                        else -> Brush.verticalGradient(
                                            listOf(
                                                Color.White.copy(alpha = 0.07f),
                                                Color.White.copy(alpha = 0.04f),
                                            )
                                        )
                                    }
                                )
                                .border(
                                    1.dp,
                                    if (selected) Color.Transparent
                                    else Color.White.copy(alpha = 0.10f),
                                    RoundedCornerShape(14.dp),
                                )
                                .clickable { onSelect(ep) }
                                .padding(vertical = 13.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                ep.number ?: "?",
                                color = if (selected) Color.White else Color.White.copy(alpha = 0.85f),
                                fontSize = 12.5.sp,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold,
                            )
                        }
                    }
                    repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            Spacer(Modifier.height(30.dp))
        }
    }
}

@Composable
private fun PopupSection(title: String, content: @Composable () -> Unit) {
    Spacer(Modifier.height(14.dp))
    // Setiap seksi dibungkus kartu berpermukaan lembut: judul diberi garis aksen kecil di kiri,
    // isi diberi napas lebih banyak. Dulu judul hanya teks abu polos menggantung — seksi saling
    // menempel dan sulit dibedakan satu dari yang lain.
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.045f))
            .border(1.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(width = 3.dp, height = 13.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(com.kyora.app.ui.theme.warnaAksen()),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                title.uppercase(),
                color = Color.White.copy(alpha = 0.62f),
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
            )
        }
        Spacer(Modifier.height(11.dp))
        content()
    }
}

@Composable
private fun PopupNote(text: String) {
    Text(
        text,
        color = Color.White.copy(alpha = 0.55f),
        fontSize = 11.sp,
        lineHeight = 16.sp,
    )
}

@Composable
private fun ChipWrap(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    // Pill horizontal yang bisa digeser — sheet tetap ramping meski opsinya banyak.
    androidx.compose.foundation.lazy.LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(options.size) { index ->
            val selected = index == selectedIndex
            val label = options[index]
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (selected) {
                            com.kyora.app.ui.theme.aksiGradien()
                        } else {
                            androidx.compose.ui.graphics.Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.055f),
                                    Color.White.copy(alpha = 0.035f),
                                )
                            )
                        }
                    )
                    .border(
                        1.dp,
                        if (selected) Color.Transparent
                        else Color.White.copy(alpha = 0.10f),
                        RoundedCornerShape(50),
                    )
                    .clickable { onSelect(index) }
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    color = if (selected) Color.White else Color.White.copy(alpha = 0.82f),
                    fontSize = 11.5.sp,
                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                )
            }
        }
    }
}
@Composable
private fun PopupRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    trailing: String? = null,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (selected) com.kyora.app.ui.theme.warnaAksen().copy(alpha = 0.20f)
                else Color.White.copy(alpha = 0.05f)
            )
            .border(
                1.dp,
                if (selected) com.kyora.app.ui.theme.warnaAksen().copy(alpha = 0.65f)
                else Color.White.copy(alpha = 0.09f),
                RoundedCornerShape(12.dp),
            )
            .clickable { onClick() }
            .padding(horizontal = 13.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            color = Color.White,
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Icon(
                imageVector = KyoraIcons.CheckCircle,
                contentDescription = null,
                tint = com.kyora.app.ui.theme.warnaAksen(),
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
        }
        trailing?.let {
            Text(
                it,
                color = Color.White.copy(alpha = 0.5f),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

/* ------------------------------------------------------------------- helper ---- */

private data class TrackChoice(
    val index: Int,
    val groupIndex: Int,
    val trackIndex: Int,
    val label: String,
    val language: String?,
)

private class DragSession(
    val isLeft: Boolean,
    val width: Float,
    val height: Float,
    val startBrightness: Float,
    val startVolume: Float,
    val startPosition: Long,
    /** Volume sistem saat geser dimulai (fraksi 0–1) — untuk gestur volume sungguhan. */
    val startVolumeSystem: Float = 1f,
) {
    var accumulatedX: Float = 0f
    var accumulatedY: Float = 0f
}

private class GestureFlags {
    var lastDragEndAt: Long = 0L
}

private enum class GestureKind { Brightness, Volume }

private data class GestureHud(val kind: GestureKind, val fraction: Float)

private data class DoubleTapSeek(val forward: Boolean, val seconds: Int)

fun formatTime(ms: Long): String {
    if (ms <= 0) return "00:00"
    val total = ms / 1000
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}

fun formatSpeed(speed: Float): String =
    if (speed == speed.toInt().toFloat()) "${speed.toInt()}"
    else "%.2f".format(speed).trimEnd('0').trimEnd('.')

fun formatSpeedLabel(speed: Float): String = "%.1fx".format(speed)

/** Ringkasan teknis penolakan server video (host, header terkirim, jawaban server). */
private fun buatDiagnosa(error: PlaybackException, url: String): String {
    val e = error.cause as? androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException
    val host = runCatching { Uri.parse(url).host }.getOrNull().orEmpty()
    val kirim = PlayerHub.headerAktif()
    val ref = kirim.entries.firstOrNull { it.key.equals("Referer", true) }?.value.orEmpty()
    val server = e?.headerFields?.entries
        ?.firstOrNull { it.key.equals("Server", true) }?.value?.firstOrNull().orEmpty()
    val badan = e?.responseBody?.let { String(it).replace(Regex("\\s+"), " ").take(60) }.orEmpty()
    // Umur link: untuk URL bertandatangan, bandingkan waktu pembuatan (X-Amz-Date) dengan sekarang.
    val umur = runCatching {
        val u = Uri.parse(url)
        val tgl = u.getQueryParameter("X-Amz-Date")
        val berlaku = u.getQueryParameter("X-Amz-Expires")?.toLongOrNull()
        if (tgl == null) "" else {
            val fmt = java.text.SimpleDateFormat("yyyyMMdd'T'HHmmss'Z'", java.util.Locale.US)
                .apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }
            val dibuat = fmt.parse(tgl)?.time ?: 0L
            val umurDtk = (System.currentTimeMillis() - dibuat) / 1000
            " · umur=${umurDtk}s/berlaku=${berlaku ?: "?"}s"
        }
    }.getOrDefault("")
    return "host=${host.take(14)}… · ref=$ref · server=$server$umur" + (if (badan.isNotBlank()) " · $badan" else "")
}

private fun describePlayerError(error: PlaybackException): String = when (error.errorCode) {
    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
    PlaybackException.ERROR_CODE_IO_UNSPECIFIED,
    -> "Koneksi ke server video terputus atau terlalu lambat."

    PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS,
    PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND,
    PlaybackException.ERROR_CODE_IO_INVALID_HTTP_CONTENT_TYPE,
    -> {
        val kode = (error.cause as? androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException)
            ?.responseCode
        "Server video menolak permintaan berkas ini" + (kode?.let { " (HTTP $it)." } ?: ".")
    }

    PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
    PlaybackException.ERROR_CODE_DECODING_FAILED,
    PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
    PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES,
    -> "Format video ini tidak didukung oleh perangkat."

    PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
    PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
    -> "Berkas video rusak atau formatnya tidak dikenal."

    else -> "Terjadi kesalahan saat memuat video (${error.errorCodeName})."
}

private const val PIP_ACTION_NEXT = "com.kyora.app.pip.NEXT"
private const val PIP_ACTION_PREV = "com.kyora.app.pip.PREV"

/** Aksi kustom yang muncul di jendela popup (Picture-in-Picture). */
private fun pipAction(
    context: Context,
    action: String,
    iconRes: Int,
    title: String,
): RemoteAction {
    val intent = Intent(action).setPackage(context.packageName)
    val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    val pending = PendingIntent.getBroadcast(context, action.hashCode(), intent, flags)
    val icon = Icon.createWithResource(context, iconRes)
    return RemoteAction(icon, title, title, pending)
}

/** Ambil angka dari label kualitas ("720p" -> 720) untuk membandingkan resolusi. */
private fun qualityRank(quality: String?): Int =
    quality?.filter { it.isDigit() }?.toIntOrNull() ?: 0

private fun applyBrightness(activity: Activity?, value: Float) {
    activity?.window?.let { w ->
        val lp = w.attributes
        lp.screenBrightness = value
        w.attributes = lp
    }
}

private fun volumeIcon(fraction: Float) =
    if (fraction <= 0.01f) KyoraIcons.VolumeOff else KyoraIcons.VolumeUp




/** Peringkat kualitas untuk mengurutkan pilihan resolusi (tertinggi lebih dulu). */
private fun angkaKualitas(q: String): Int = when {
    q.contains("2160") || q.contains("4k", true) -> 2160
    q.contains("1440") -> 1440
    q.contains("1080") -> 1080
    q.contains("720") -> 720
    q.contains("480") -> 480
    q.contains("360") -> 360
    else -> 0
}
