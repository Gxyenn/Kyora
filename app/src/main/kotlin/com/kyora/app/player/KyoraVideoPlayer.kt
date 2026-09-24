package com.kyora.app.player

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.net.Uri
import android.os.Build
import android.util.Rational
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.kyora.app.data.ApiConfig
import com.kyora.app.data.Episode
import com.kyora.app.data.Stream
import com.kyora.app.ui.icons.KyoraIcons
import kotlin.math.abs
import kotlinx.coroutines.delay
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/** Mode penskalaan video yang bisa dipilih pengguna. */
enum class AspectMode(val label: String, val resizeMode: Int) {
    FIT("Fit", AspectRatioFrameLayout.RESIZE_MODE_FIT),
    FILL("Crop", AspectRatioFrameLayout.RESIZE_MODE_ZOOM),
    STRETCH("Stretch", AspectRatioFrameLayout.RESIZE_MODE_FILL),
}

val SPEED_OPTIONS = listOf(0.25f, 0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f)

/** Cari Activity dari Context (dipakai untuk PiP, orientasi, dan kecerahan layar). */
tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Pemutar video Kyora.
 *
 * Berbeda dari web (yang memakai iframe/embed player), versi Android memutar langsung
 * URL MP4 dari endpoint `episode` memakai ExoPlayer, lengkap dengan header Referer
 * dan User-Agent Kuramanime yang dikirim di setiap permintaan segmen video.
 *
 * Kontrolnya dirender sendiri di atas PlayerView (controller bawaan dimatikan) supaya
 * tampilannya bisa dibuat kaca transparan + blur, halus, dan punya fitur penuh:
 * kecepatan, kualitas, rasio aspek, subtitle, kunci layar, PiP, serta ganti episode.
 */
@UnstableApi
@Composable
fun KyoraVideoPlayer(
    streamUrl: String,
    streams: List<Stream>,
    title: String,
    episodeLabel: String?,
    startPositionMs: Long,
    episodes: List<Episode>,
    currentEpisodeSlug: String?,
    hasNext: Boolean,
    hasPrev: Boolean,
    onSelectQuality: (Stream) -> Unit,
    onSelectEpisode: (Episode) -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onBack: () -> Unit,
    onProgress: (positionMs: Long, durationMs: Long) -> Unit,
    onEnded: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }

    /* ------------------------------------------------------------------ player ---- */

    val dataSourceFactory = remember {
        val client = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
        OkHttpDataSource.Factory(client)
            .setDefaultRequestProperties(
                mapOf(
                    "Referer" to ApiConfig.STREAM_REFERER,
                    "User-Agent" to ApiConfig.STREAM_USER_AGENT,
                    "Accept" to "*/*",
                )
            )
    }

    val player = remember {
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(
                androidx.media3.exoplayer.source.DefaultMediaSourceFactory(dataSourceFactory)
            )
            .build()
            .apply {
                playWhenReady = true
            }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                onProgress(player.currentPosition, player.duration.coerceAtLeast(0L))
            }
            player.release()
        }
    }

    /* -------------------------------------------------------------------- state ---- */

    var isPlaying by remember { mutableStateOf(true) }
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var buffered by remember { mutableLongStateOf(0L) }
    var controlsVisible by remember { mutableStateOf(true) }
    var locked by remember { mutableStateOf(false) }
    var speed by remember { mutableFloatStateOf(1f) }
    var aspect by remember { mutableStateOf(AspectMode.FIT) }
    var isFullscreen by remember { mutableStateOf(false) }
    var showSpeedSheet by remember { mutableStateOf(false) }
    var showQualitySheet by remember { mutableStateOf(false) }
    var showAspectSheet by remember { mutableStateOf(false) }
    var showEpisodeSheet by remember { mutableStateOf(false) }
    var showSubtitleSheet by remember { mutableStateOf(false) }
    var textTracks by remember { mutableStateOf<List<TrackChoice>>(emptyList()) }
    var selectedTextTrack by remember { mutableStateOf<Int?>(null) }
    var subtitlesOn by remember { mutableStateOf(false) }

    /** Status pemutaran: dipakai untuk indikator buffering dan panel galat. */
    var isBuffering by remember { mutableStateOf(false) }
    var playerError by remember { mutableStateOf<String?>(null) }
    var retryToken by remember { mutableIntStateOf(0) }

    /** Posisi lanjut-tonton yang menunggu player siap sebelum diterapkan. */
    var pendingResumeAt by remember { mutableStateOf<Long?>(null) }

    var seekPreviewFraction by remember { mutableFloatStateOf(-1f) }
    var gestureHud by remember { mutableStateOf<GestureHud?>(null) }
    var doubleTapSeek by remember { mutableStateOf<DoubleTapSeek?>(null) }
    var brightness by remember { mutableFloatStateOf(0.5f) }
    var volume by remember { mutableFloatStateOf(1f) }

    var dragSession by remember { mutableStateOf<DragSession?>(null) }
    var pendingSeek by remember { mutableStateOf<Long?>(null) }
    val gestureFlags = remember { GestureFlags() }

    val currentQuality = streams.firstOrNull { it.url == streamUrl }?.quality

    /* ----------------------------------------------------------- stream lifecycle ---- */

    // Ganti URL stream (atau tekan "Coba Lagi") = muat media baru.
    //
    // Posisi lanjut-tonton TIDAK di-seek di sini. Pada titik ini durasi media belum diketahui, dan
    // seek ke posisi di luar durasi membuat pemutaran gagal total — layar hitam dengan durasi
    // 00:00. Nilainya ditahan dulu, lalu diterapkan setelah player benar-benar siap.
    LaunchedEffect(streamUrl, retryToken) {
        playerError = null
        pendingResumeAt = if (position > 0 && streamUrl.isNotEmpty()) position else startPositionMs
        player.setMediaItem(MediaItem.fromUri(Uri.parse(streamUrl)))
        player.setPlaybackSpeed(speed)
        player.prepare()
        player.playWhenReady = true
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                duration = player.duration.coerceAtLeast(0L)

                if (playbackState == Player.STATE_READY) {
                    playerError = null
                    // Baru sekarang posisi lanjut-tonton bisa diterapkan dengan aman: durasi sudah
                    // diketahui, dan nilainya dipangkas satu detik dari akhir supaya tidak langsung
                    // memicu "selesai" dan melompat ke episode berikutnya.
                    pendingResumeAt?.let { target ->
                        val total = player.duration
                        if (total > 0) {
                            val clamped = target.coerceIn(0L, (total - 1_000L).coerceAtLeast(0L))
                            if (clamped > 1_000L) player.seekTo(clamped)
                        }
                        pendingResumeAt = null
                    }
                }

                if (playbackState == Player.STATE_ENDED) onEnded()
            }

            override fun onPlayerError(error: PlaybackException) {
                // Tanpa ini, kegagalan pemutaran hanya tampak sebagai layar hitam tanpa penjelasan.
                isBuffering = false
                playerError = describePlayerError(error)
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
                                label = format.label
                                    ?: format.language
                                    ?: "Track ${i + 1}",
                                language = format.language,
                            )
                        }
                    }
                }
                textTracks = found
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }

    // Sinkronisasi progres ke UI + simpan berkala. Interval 250 ms supaya slider mengalir
    // mulus, bukan melompat tiap setengah detik.
    LaunchedEffect(player) {
        while (true) {
            position = player.currentPosition.coerceAtLeast(0L)
            duration = player.duration.coerceAtLeast(0L)
            buffered = player.bufferedPosition.coerceAtLeast(0L)
            if (controllerVisibleTicker(controlsVisible, isPlaying, position, duration)) {
                onProgress(position, duration)
            }
            delay(250)
        }
    }

    // Auto-sembunyikan kontrol.
    LaunchedEffect(controlsVisible, isPlaying, locked) {
        if (controlsVisible && isPlaying && !locked) {
            delay(4200)
            controlsVisible = false
        }
    }

    // Terapkan kecepatan ke player.
    LaunchedEffect(speed) { player.setPlaybackSpeed(speed) }

    // Layar penuh = benar-benar penuh: system bar disembunyikan supaya jam dan indikator baterai
    // tidak menumpuk di atas video. Saat keluar dari layar penuh, bar-nya dikembalikan.
    val view = LocalView.current
    LaunchedEffect(isFullscreen) {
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
            activity?.window?.let { window ->
                WindowCompat.getInsetsController(window, view)
                    .show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    // Jaga layar tetap menyala selama video berjalan.
    DisposableEffect(isPlaying) {
        activity?.window?.let { w ->
            if (isPlaying) w.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            else w.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            activity?.window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Sembunyikan HUD gesture setelah sebentar.
    LaunchedEffect(gestureHud) {
        if (gestureHud != null) {
            delay(750)
            gestureHud = null
        }
    }
    LaunchedEffect(doubleTapSeek) {
        if (doubleTapSeek != null) {
            delay(520)
            doubleTapSeek = null
        }
    }

    /* ------------------------------------------------------------------- render ---- */

    // Di mode normal video diturunkan ke bawah status bar supaya jam dan indikator baterai tidak
    // menumpuk di atas gambar. Di mode layar penuh system bar disembunyikan, jadi video benar
    // benar penuh layar tanpa ada yang bertabrakan.
    val videoBox = Modifier
        .let {
            if (isFullscreen) {
                it.fillMaxSize()
            } else {
                it.statusBarsPadding().fillMaxWidth().aspectRatio(16f / 9f)
            }
        }
        .background(Color.Black)

    Box(
        modifier
            .then(videoBox)
            .pointerInput(locked) {
                if (locked) return@pointerInput
                detectTapGestures(
                    onTap = {
                        // Abaikan tap yang sebenarnya adalah akhir dari sebuah drag.
                        if (System.currentTimeMillis() - gestureFlags.lastDragEndAt > 250) {
                            controlsVisible = !controlsVisible
                        }
                    },
                    onDoubleTap = { offset ->
                        if (offset.x < size.width / 2f) {
                            player.seekTo((player.currentPosition - 10_000).coerceAtLeast(0L))
                            doubleTapSeek = DoubleTapSeek(false, 10)
                        } else {
                            player.seekTo(
                                (player.currentPosition + 10_000)
                                    .coerceAtMost(duration.coerceAtLeast(0L))
                            )
                            doubleTapSeek = DoubleTapSeek(true, 10)
                        }
                    },
                )
            }
            .pointerInput(locked) {
                if (locked) return@pointerInput
                detectDragGestures(
                    onDragStart = { offset ->
                        dragSession = DragSession(
                            isLeft = offset.x < size.width / 2f,
                            width = size.width.toFloat().coerceAtLeast(1f),
                            height = size.height.toFloat().coerceAtLeast(1f),
                            startBrightness = brightness,
                            startVolume = volume,
                            startPosition = player.currentPosition,
                        )
                    },
                    onDragEnd = {
                        pendingSeek?.let { player.seekTo(it) }
                        pendingSeek = null
                        seekPreviewFraction = -1f
                        dragSession = null
                        gestureFlags.lastDragEndAt = System.currentTimeMillis()
                    },
                    onDragCancel = {
                        pendingSeek = null
                        seekPreviewFraction = -1f
                        dragSession = null
                        gestureFlags.lastDragEndAt = System.currentTimeMillis()
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val session = dragSession ?: return@detectDragGestures
                        if (abs(dragAmount.x) > abs(dragAmount.y)) {
                            // Geser horizontal: cari posisi (akumulasi dari posisi awal).
                            session.accumulatedX += dragAmount.x
                            val total = duration.coerceAtLeast(1L)
                            val delta = session.accumulatedX / session.width * total
                            val target = (session.startPosition + delta.toLong())
                                .coerceIn(0L, duration.coerceAtLeast(0L))
                            pendingSeek = target
                            seekPreviewFraction =
                                if (duration > 0) target.toFloat() / duration else 0f
                        } else {
                            // Geser vertikal: kiri = kecerahan, kanan = volume.
                            session.accumulatedY += dragAmount.y
                            val delta = -session.accumulatedY / session.height
                            if (session.isLeft) {
                                brightness = (session.startBrightness + delta).coerceIn(0.02f, 1f)
                                applyBrightness(activity, brightness)
                                gestureHud = GestureHud(GestureKind.Brightness, brightness)
                            } else {
                                volume = (session.startVolume + delta).coerceIn(0f, 1f)
                                player.volume = volume
                                gestureHud = GestureHud(GestureKind.Volume, volume)
                            }
                        }
                    },
                )
            }
            .clickable(enabled = locked) { controlsVisible = !controlsVisible }
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                    keepScreenOn = true
                    this.player = player
                }
            },
            update = { view ->
                view.resizeMode = aspect.resizeMode
            },
            modifier = Modifier.fillMaxSize(),
        )

        /* ----------------------------------------------------- status pemutaran video ---- */

        // Indikator buffering di tengah. Tanpa ini, kotak hitam tanpa penjelasan terlihat
        // seperti aplikasi yang rusak.
        if (isBuffering && playerError == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    color = Color.White,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(34.dp),
                )
            }
        }

        // Panel galat: muncul kalau pemutaran benar-benar gagal, lengkap dengan tombol coba lagi,
        // supaya penyebabnya kelihatan dan tidak berakhir sebagai layar hitam tanpa keterangan.
        playerError?.let { message ->
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.78f)),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 28.dp),
                ) {
                    Icon(
                        imageVector = KyoraIcons.CloudOff,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.size(30.dp),
                    )
                    Spacer(Modifier.height(11.dp))
                    Text(
                        "Video tidak bisa diputar",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(5.dp))
                    Text(
                        message,
                        color = Color.White.copy(alpha = 0.65f),
                        fontSize = 11.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                    Spacer(Modifier.height(16.dp))
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(11.dp))
                            .background(Color.White.copy(alpha = 0.16f))
                            .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(11.dp))
                            .clickable { retryToken++ }
                            .padding(horizontal = 20.dp, vertical = 10.dp)
                    ) {
                        Text(
                            "Coba Lagi",
                            color = Color.White,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        /* ------------------------------------------------------- gesture indicators ---- */

        gestureHud?.let { hud ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                HudPill(
                    label = if (hud.kind == GestureKind.Brightness) "Kecerahan" else "Volume",
                    fraction = hud.fraction,
                    icon = if (hud.kind == GestureKind.Brightness)
                        KyoraIcons.Brightness6 else volumeIcon(hud.fraction),
                )
            }
        }

        doubleTapSeek?.let { seek ->
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = 28.dp),
                contentAlignment = if (seek.forward) Alignment.CenterEnd else Alignment.CenterStart,
            ) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.45f))
                        .padding(horizontal = 14.dp, vertical = 9.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (seek.forward) KyoraIcons.Forward10
                            else KyoraIcons.Replay10,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text("${seek.seconds}s", color = Color.White, fontSize = 11.sp)
                    }
                }
            }
        }

        seekPreviewFraction.takeIf { it >= 0f }?.let { fraction ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    "${formatTime((duration * fraction).toLong())}  +  " +
                        formatTime((duration * fraction).toLong() - position),
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black.copy(alpha = 0.5f))
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                )
            }
        }

        /* ---------------------------------------------------------------- controls ---- */

        // Hanya fade, tanpa slide: memindahkan seluruh lapisan kontrol sekaligus terasa meloncat,
        // sedangkan fade terasa lebih halus.
        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(160)),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(Modifier.fillMaxSize()) {
                // Scrim atas & bawah supaya teks/kontrol selalu terbaca.
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(96.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.62f), Color.Transparent)
                            )
                        )
                )
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.75f))
                            )
                        )
                )

                // Bar atas: satu pill judul (sekaligus tombol kembali) dan aksi bulat di kanan.
                // statusBarsPadding menjaga semuanya tidak tertutup jam/notifikasi — targetSdk 36
                // memaksa edge-to-edge, jadi inset harus diurus manual.
                // Tanpa statusBarsPadding lagi: wadah videonya sendiri sudah diturunkan ke bawah
                // status bar, jadi inset tambahan di sini hanya akan mendorong kontrol turun.
                Row(
                    Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        Modifier
                            // Lebar maksimum ditetapkan eksplisit. Sebelumnya pill ini memakai
                            // weight bersamaan dengan Spacer berweight, sehingga ruangnya terbagi
                            // dua dan judul terpotong jadi "Ep 12 · ...".
                            .widthIn(max = 230.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.Black.copy(alpha = 0.42f))
                            .border(
                                1.dp,
                                Color.White.copy(alpha = 0.12f),
                                RoundedCornerShape(50),
                            )
                            .clickable { onBack() }
                            .padding(start = 5.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier
                                .size(26.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.13f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = KyoraIcons.ArrowBack,
                                contentDescription = "Kembali",
                                tint = Color.White,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                        Spacer(Modifier.width(9.dp))
                        Text(
                            text = episodeLabel?.let { "$it · $title" } ?: title,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Spacer(Modifier.weight(1f))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        GlassRoundButton(
                            icon = if (locked) KyoraIcons.LockOpen else KyoraIcons.Lock,
                            label = if (locked) "Buka kunci" else "Kunci",
                            onClick = { locked = !locked },
                        )
                        GlassRoundButton(
                            icon = KyoraIcons.PictureInPictureAlt,
                            label = "Picture-in-Picture",
                            onClick = { enterPip(activity) },
                        )
                        GlassRoundButton(
                            icon = if (isFullscreen) KyoraIcons.FullscreenExit
                            else KyoraIcons.Fullscreen,
                            label = "Layar penuh",
                            onClick = { isFullscreen = toggleFullscreen(activity, isFullscreen) },
                        )
                    }
                }

                // Transport tengah: tiga tombol saja, jadi tidak berdesakan seperti sebelumnya.
                // Lompat ±10 detik tetap tersedia lewat ketuk-dua-kali di sisi kiri/kanan layar.
                Row(
                    Modifier.align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    CenterSideButton(
                        icon = KyoraIcons.SkipPrevious,
                        label = "Episode sebelumnya",
                        enabled = hasPrev,
                        onClick = onPrev,
                    )
                    CenterPlayButton(isPlaying) {
                        if (player.isPlaying) player.pause() else player.play()
                        controlsVisible = true
                    }
                    CenterSideButton(
                        icon = KyoraIcons.SkipNext,
                        label = "Episode berikutnya",
                        enabled = hasNext,
                        onClick = onNext,
                    )
                }

                // Bar bawah. navigationBarsPadding menjaga kontrol tidak tertutup gesture/nav bar.
                // navigationBarsPadding hanya perlu saat layar penuh. Di mode normal wadah video
                // ada di bagian atas layar, jadi padding itu cuma menggeser kontrol ke atas.
                Column(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .then(if (isFullscreen) Modifier.navigationBarsPadding() else Modifier)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    // Baris chip pengaturan pemutaran.
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PlayerIconButton(
                            icon = KyoraIcons.Speed,
                            label = "Kecepatan",
                            onClick = { showSpeedSheet = true },
                            size = 26,
                            showLabel = formatSpeedLabel(speed),
                        )
                        PlayerIconButton(
                            icon = KyoraIcons.HighQuality,
                            label = "Kualitas",
                            onClick = { showQualitySheet = true },
                            size = 26,
                            showLabel = currentQuality,
                        )
                        PlayerIconButton(
                            icon = KyoraIcons.AspectRatio,
                            label = "Rasio layar",
                            onClick = { showAspectSheet = true },
                            size = 26,
                        )
                        PlayerIconButton(
                            icon = KyoraIcons.Subtitles,
                            label = "Subtitle",
                            onClick = { showSubtitleSheet = true },
                            size = 26,
                            active = subtitlesOn,
                        )
                        PlayerIconButton(
                            icon = KyoraIcons.PlaylistPlay,
                            label = "Daftar episode",
                            onClick = { showEpisodeSheet = true },
                            size = 26,
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    // Bar waktu: satu panel kaca berisi posisi, slider, dan durasi.
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.Black.copy(alpha = 0.42f))
                            .border(
                                1.dp,
                                Color.White.copy(alpha = 0.10f),
                                RoundedCornerShape(18.dp),
                            )
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            formatTime(position),
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                        )
                        Spacer(Modifier.width(10.dp))
                        Box(Modifier.weight(1f)) {
                            SeekBar(
                                position = position,
                                duration = duration,
                                buffered = buffered,
                                enabled = duration > 0,
                                onSeek = { fraction ->
                                    duration.takeIf { it > 0 }
                                        ?.let { player.seekTo((it * fraction).toLong()) }
                                },
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            // Durasi bisa belum diketahui saat media masih dibaca. "--:--" lebih
                            // jujur daripada "00:00" yang terlihat seperti video rusak.
                            if (duration > 0) formatTime(duration) else "--:--",
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }

                // Layar terkunci: hanya tombol buka kunci.
                if (locked) {
                    Box(
                        Modifier
                            .align(Alignment.CenterStart)
                            .padding(12.dp)
                    ) {
                        PlayerIconButton(
                            KyoraIcons.LockOpen,
                            "Buka kunci",
                            onClick = { locked = false },
                        )
                    }
                }
            }
        }
    }

    /* --------------------------------------------------------------------- sheets ---- */

    if (showSpeedSheet) {
        KyoraPlayerSheet("Kecepatan Putar", onDismiss = { showSpeedSheet = false }) {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                SPEED_OPTIONS.forEach { option ->
                    SheetRow(
                        label = if (option == 1f) "Normal (1x)" else "${formatSpeed(option)}x",
                        selected = option == speed,
                        onClick = { speed = option; showSpeedSheet = false },
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    "Tahan lama untuk mempercepat sementara (2x)",
                    color = Color.White.copy(alpha = 0.45f),
                    fontSize = 10.sp,
                )
            }
        }
    }

    if (showQualitySheet) {
        KyoraPlayerSheet("Kualitas Video", onDismiss = { showQualitySheet = false }) {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                if (streams.isEmpty()) {
                    Text(
                        "Hanya satu kualitas tersedia",
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 11.5.sp,
                    )
                }
                streams.forEach { stream ->
                    SheetRow(
                        label = stream.quality,
                        trailing = stream.type.uppercase(),
                        selected = stream.url == streamUrl,
                        onClick = { onSelectQuality(stream); showQualitySheet = false },
                    )
                }
            }
        }
    }

    if (showAspectSheet) {
        KyoraPlayerSheet("Rasio Layar", onDismiss = { showAspectSheet = false }) {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                AspectMode.entries.forEach { mode ->
                    SheetRow(
                        label = when (mode) {
                            AspectMode.FIT -> "Fit — sesuai rasio asli"
                            AspectMode.FILL -> "Crop — penuhi layar"
                            AspectMode.STRETCH -> "Stretch — regangkan"
                        },
                        selected = mode == aspect,
                        onClick = { aspect = mode; showAspectSheet = false },
                    )
                }
            }
        }
    }

    if (showSubtitleSheet) {
        KyoraPlayerSheet("Subtitle", onDismiss = { showSubtitleSheet = false }) {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                if (textTracks.isEmpty()) {
                    Text(
                        "Video ini tidak menyertakan track subtitle terpisah " +
                            "(sub Indo sudah menyatu di dalam file video).",
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                    )
                } else {
                    SheetRow(
                        label = "Nonaktif",
                        selected = !subtitlesOn,
                        onClick = {
                            subtitlesOn = false
                            player.trackSelectionParameters = player.trackSelectionParameters
                                .buildUpon()
                                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                                .build()
                            showSubtitleSheet = false
                        },
                    )
                    textTracks.forEach { track ->
                        SheetRow(
                            label = track.label,
                            trailing = track.language?.uppercase(),
                            selected = subtitlesOn && selectedTextTrack == track.index,
                            onClick = {
                                subtitlesOn = true
                                selectedTextTrack = track.index
                                val group = player.currentTracks.groups.getOrNull(track.groupIndex)
                                if (group != null) {
                                    player.trackSelectionParameters = player.trackSelectionParameters
                                        .buildUpon()
                                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                        .setOverrideForType(
                                            TrackSelectionOverride(
                                                group.mediaTrackGroup,
                                                track.trackIndex,
                                            )
                                        )
                                        .build()
                                }
                                showSubtitleSheet = false
                            },
                        )
                    }
                }
            }
        }
    }

    if (showEpisodeSheet) {
        KyoraPlayerSheet("Daftar Episode", onDismiss = { showEpisodeSheet = false }) {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                episodes.chunked(4).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        row.forEach { ep ->
                            val selected = ep.slug == currentEpisodeSlug
                            Box(
                                Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(
                                        if (selected) Color.White.copy(alpha = 0.18f)
                                        else Color.White.copy(alpha = 0.07f)
                                    )
                                    .border(
                                        1.dp,
                                        if (selected) Color.White.copy(alpha = 0.35f)
                                        else Color.White.copy(alpha = 0.10f),
                                        RoundedCornerShape(11.dp),
                                    )
                                    .clickable {
                                        showEpisodeSheet = false
                                        onSelectEpisode(ep)
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    ep.number ?: "?",
                                    color = Color.White,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                        repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }

    // Simpan kecepatan pilihan pengguna sebagai preferensi.
    LaunchedEffect(speed) {
        com.kyora.app.KyoraApplication.repo.playbackSpeed = speed
    }
}

/* ------------------------------------------------------------------ helpers ---- */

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
) {
    var accumulatedX: Float = 0f
    var accumulatedY: Float = 0f
}

/** Penanda non-reaktif untuk membedakan tap biasa dari akhir sebuah drag. */
private class GestureFlags {
    var lastDragEndAt: Long = 0L
}

private enum class GestureKind { Brightness, Volume }

private data class GestureHud(val kind: GestureKind, val fraction: Float)
private data class DoubleTapSeek(val forward: Boolean, val seconds: Int)

/** Ticker: simpan progres tiap ~5 detik, bukan tiap 500 ms. */
private fun controllerVisibleTicker(
    controlsVisible: Boolean,
    isPlaying: Boolean,
    position: Long,
    duration: Long,
): Boolean = isPlaying && duration > 0 && position > 0 && (position % 5000) < 600

private fun applyBrightness(activity: Activity?, value: Float) {
    activity?.window?.let { w ->
        val lp = w.attributes
        lp.screenBrightness = value
        w.attributes = lp
    }
}

private fun volumeIcon(fraction: Float) =
    if (fraction <= 0.01f) KyoraIcons.VolumeOff else KyoraIcons.VolumeUp

private fun toggleFullscreen(activity: Activity?, current: Boolean): Boolean {
    val next = !current
    activity?.requestedOrientation = if (next) {
        ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
    } else {
        ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    }
    return next
}

private fun enterPip(activity: Activity?) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && activity != null) {
        runCatching {
            activity.enterPictureInPictureMode(
                PictureInPictureParams.Builder()
                    .setAspectRatio(Rational(16, 9))
                    .build()
            )
        }
    }
}

fun formatTime(ms: Long): String {
    if (ms <= 0) return "00:00"
    val totalSeconds = ms / 1000
    val h = totalSeconds / 3600
    val m = (totalSeconds % 3600) / 60
    val s = totalSeconds % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}

fun formatSpeed(speed: Float): String =
    if (speed == speed.toInt().toFloat()) "${speed.toInt()}" else "%.2f".format(speed).trimEnd('0').trimEnd('.')

/** Label kecepatan untuk chip pemutar, mis. "1.0x" / "1.5x". */
fun formatSpeedLabel(speed: Float): String = "%.1fx".format(speed)

/** Terjemahkan galat ExoPlayer jadi kalimat yang bisa dimengerti pengguna. */
private fun describePlayerError(error: PlaybackException): String = when (error.errorCode) {
    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
    PlaybackException.ERROR_CODE_IO_UNSPECIFIED,
    -> "Koneksi ke server video terputus atau terlalu lambat."

    PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS,
    PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND,
    PlaybackException.ERROR_CODE_IO_INVALID_HTTP_CONTENT_TYPE,
    -> "Server video menolak permintaan berkas ini."

    PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
    PlaybackException.ERROR_CODE_DECODING_FAILED,
    PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
    PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES,
    -> "Format video ini tidak didukung oleh perangkat."

    PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
    PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
    -> "Berkas video rusak atau formatnya tidak dikenal."

    else -> "Terjadi kesalahan saat memutar video (${error.errorCodeName})."
}

/**
 * Tombol bulat kaca untuk aksi di dalam pemutar (kunci, PiP, layar penuh).
 */
@Composable
private fun GlassRoundButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    size: Int = 34,
) {
    Box(
        Modifier
            .size(size.dp)
            .clip(RoundedCornerShape(50))
            .background(Color.Black.copy(alpha = 0.42f))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(50))
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = Color.White,
            modifier = Modifier.size((size - 14).dp),
        )
    }
}

/**
 * Tombol episode sebelumnya / berikutnya di sisi tombol putar.
 * Saat tidak ada episode tujuan, tombolnya diredupkan dan tidak bisa ditekan.
 */
@Composable
private fun CenterSideButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val alpha by animateFloatAsState(
        targetValue = if (enabled) 1f else 0.25f,
        label = "sideAlpha",
    )
    // Tanpa latar bulat: hanya ikon, seperti pemutar pada umumnya. Sebelumnya ketiga tombol
    // sama-sama punya lingkaran sehingga terlihat saling menumpuk di layar sempit.
    Box(
        Modifier
            .size(56.dp)
            .alpha(alpha)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = Color.White,
            modifier = Modifier.size(30.dp),
        )
    }
}

@Composable
private fun CenterPlayButton(isPlaying: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(58.dp)
            .clip(RoundedCornerShape(50))
            .background(
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.22f),
                        Color.White.copy(alpha = 0.10f),
                    )
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(50))
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (isPlaying) KyoraIcons.Pause else KyoraIcons.PlayArrow,
            contentDescription = if (isPlaying) "Jeda" else "Putar",
            tint = Color.White,
            modifier = Modifier.size(28.dp),
        )
    }
}

@Composable
private fun PlayerIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    size: Int = 34,
    showLabel: String? = null,
    active: Boolean = false,
) {
    Row(
        Modifier
            .clip(RoundedCornerShape(11.dp))
            // Selalu ada latar tipis. Tanpa itu, ikon kontrol tampak melayang begitu saja di atas
            // video dan terlihat berantakan.
            .background(Color.White.copy(alpha = if (active) 0.22f else 0.10f))
            .clickable { onClick() }
            .padding(horizontal = if (showLabel != null) 8.dp else 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = Color.White,
            modifier = Modifier.size((size - 2).dp.coerceAtMost(30.dp)),
        )
        if (showLabel != null) {
            Spacer(Modifier.width(3.dp))
            Text(
                showLabel,
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun HudPill(
    label: String,
    fraction: Float,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
) {
    Column(
        Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.Black.copy(alpha = 0.5f))
            .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 11.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(18.dp))
        Spacer(Modifier.height(6.dp))
        Text(label, color = Color.White, fontSize = 10.sp)
        Spacer(Modifier.height(5.dp))
        Box(
            Modifier
                .width(78.dp)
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

/** Slider progres: bisa diklik & digeser untuk seek. */
@Composable
private fun SeekBar(
    position: Long,
    duration: Long,
    buffered: Long,
    enabled: Boolean,
    onSeek: (Float) -> Unit,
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

    // Linear selama satu interval pembaruan posisi, supaya slider mengalir terus-menerus alih-alih
    // melompat tiap tick. Saat pengguna menggeser, nilainya dipakai apa adanya agar responsif.
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 500, easing = LinearEasing),
        label = "seekProgress",
    )
    val shownProgress = if (dragFraction >= 0f) dragFraction else animatedProgress

    Box(
        Modifier
            .fillMaxWidth()
            .height(22.dp)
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
                    },
                    onDragEnd = {
                        if (dragFraction >= 0f) onSeek(dragFraction)
                        dragFraction = -1f
                    },
                    onDragCancel = { dragFraction = -1f },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        dragFraction = (dragFraction + dragAmount / size.width.toFloat()
                            .coerceAtLeast(1f)).coerceIn(0f, 1f)
                    },
                )
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(3.5.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color.White.copy(alpha = 0.22f))
        )
        Box(
            Modifier
                .fillMaxWidth(bufferedFraction)
                .height(3.5.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color.White.copy(alpha = 0.32f))
        )
        Box(
            Modifier
                .fillMaxWidth(shownProgress)
                .height(3.5.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(com.kyora.app.ui.theme.KyoraPrimary, com.kyora.app.ui.theme.KyoraAccent)
                    )
                )
        )
        Box(
            Modifier
                .fillMaxWidth(shownProgress),
            contentAlignment = Alignment.CenterEnd,
        ) {
            Box(
                Modifier
                    .size(12.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White)
            )
        }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun KyoraPlayerSheet(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = Color(0xF01A1D26),
        scrimColor = Color.Black.copy(alpha = 0.55f),
        dragHandle = {
            Box(
                Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .size(width = 38.dp, height = 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White.copy(alpha = 0.25f))
            )
        },
    ) {
        Column(Modifier.padding(horizontal = 18.dp)) {
            Text(
                title,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
            )
            Spacer(Modifier.height(12.dp))
            content()
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun SheetRow(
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
                if (selected) Color.White.copy(alpha = 0.16f)
                else Color.White.copy(alpha = 0.06f)
            )
            .border(
                1.dp,
                if (selected) Color.White.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.08f),
                RoundedCornerShape(12.dp),
            )
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            color = Color.White,
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.weight(1f),
        )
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

