package com.kyora.app.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.semantics.onClick as semanticsOnClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.coerceAtMost
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.KyoraApplication
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.screens.ChatManagerScreen
import com.kyora.app.ui.screens.ChatScreen
import com.kyora.app.ui.screens.GlobalChatScreen
import com.kyora.app.ui.theme.GlassSurface
import com.kyora.app.ui.theme.KacaCairIsi
import com.kyora.app.ui.theme.KyoraRose
import com.kyora.app.ui.theme.chatAksen
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/** Layar yang sedang tampil di dalam popup: daftar (Chat Manager), room global, atau chat pribadi. */
private sealed interface LayarPopup {
    object Manager : LayarPopup
    data class Global(val roomId: String?) : LayarPopup
    data class Pribadi(val peerId: String, val nama: String, val avatar: String?) : LayarPopup
}

/**
 * Popup chat kecil mengambang **khusus di dalam aplikasi**.
 *
 * - Diaktifkan melalui Pengaturan di Chat Manager (`repo.chatPopupAktif`).
 * - Otomatis menghilang saat pengguna berada di dalam layar Chat Manager, Chat Global, DM, dll.
 * - Gelembungnya menampilkan jumlah pesan belum dibaca (Global, Pribadi, Pengumuman).
 * - Gelembung bisa digeser; **tekan lama** untuk menyembunyikannya. Yang tersisa hanya tab tipis di
 *   tepi kanan layar — ketuk untuk memunculkannya lagi.
 * - **Otomatis**: ikon menyembunyikan diri setelah beberapa detik tidak disentuh, dan jendela
 *   popup menutup sendiri setelah lama tidak ada sentuhan (atau saat mengetuk area gelap di
 *   luarnya). Tidak perlu pengaturan manual apa pun.
 * - Isi popup **memakai layar chat yang sudah ada** (Chat Manager → Global / Pribadi), seluruh UI-nya
 *   disesuaikan — bukan tab buatan sendiri, dan tidak membuka layar baru di navigasi aplikasi.
 *   Fitur Pengaturan sengaja dihilangkan di dalam popup.
 */
@Composable
fun FloatingChatPopupOverlay(
    visible: Boolean,
    bottomClearance: Dp,
    onOpenProfile: (String) -> Unit,
    onOpenFeedback: () -> Unit,
    onOpenSystem: () -> Unit,
    /** Membuka layar Premium dari baris yang terkunci di Pengaturan Chat. */
    onOpenPremium: () -> Unit = {},
) {
    val repo = KyoraApplication.repo
    var terbuka by remember { mutableStateOf(false) }

    // Begitu masuk layar chat/tersembunyi, tutup jendela popup supaya bersih.
    LaunchedEffect(visible) {
        if (!visible) terbuka = false
    }

    if (!visible) return

    val unread = repo.unread
    val totalUnread = unread.dm + unread.global + unread.globalChat
    val disembunyi = repo.chatIkonDisembunyikan

    // Setiap sentuhan (ketuk/seret) di area popup mengulang hitungan idle, jadi auto-hide hanya
    // bekerja saat pengguna memang tidak sedang memakai popup.
    var sentuhan by remember { mutableIntStateOf(0) }
    val kepadatan = LocalDensity.current
    // Selama keyboard terbuka, pengguna sedang menulis — jendela tidak boleh menutup sendiri.
    val imeTerbuka = WindowInsets.ime.getBottom(kepadatan) > 0

    // Ikon menyingkir sendiri setelah tidak dipakai; popup yang terbuka juga menutup sendiri.
    // Tab tipis di tepi kanan (dan ketukan pada tab itu) tetap jadi jalan kembali.
    LaunchedEffect(terbuka, disembunyi, sentuhan, imeTerbuka) {
        if (disembunyi) return@LaunchedEffect
        if (terbuka) {
            if (imeTerbuka) return@LaunchedEffect
            delay(JEDA_POPUP_OTOMATIS_MS)
            terbuka = false
            delay(JEDA_IKON_OTOMATIS_MS)
            repo.chatIkonDisembunyikan = true
        } else {
            delay(JEDA_IKON_OTOMATIS_MS)
            repo.chatIkonDisembunyikan = true
        }
    }

    // Posisi gelembung yang bisa digeser di dalam layar.
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    // Posisi jendela popup yang bisa diseret lewat gagang di bagian atasnya (diingat selama
    // aplikasi hidup, jadi jendela terbuka lagi di tempat terakhir).
    var jendelaX by remember { mutableFloatStateOf(0f) }
    var jendelaY by remember { mutableFloatStateOf(0f) }

    // Dipasang hanya pada gelembung, tab, dan jendela popup. JANGAN pada lapisan selayar: di Compose,
    // lapisan teratas yang punya pointerInput menahan semua sentuhan ke aplikasi di bawahnya.
    val catatSentuhan = Modifier.pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val e = awaitPointerEvent(PointerEventPass.Initial)
                if (e.type == PointerEventType.Press) sentuhan++
            }
        }
    }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .imePadding(),
    ) {
        val density = LocalDensity.current
        val bubblePx = with(density) { 44.dp.toPx() }
        val maxW = with(density) { maxWidth.toPx() }
        val maxH = with(density) { maxHeight.toPx() }
        val minOffsetX = -(maxW - bubblePx - with(density) { 28.dp.toPx() }).coerceAtLeast(0f)
        val minOffsetY = -(maxH - bubblePx - with(density) { (bottomClearance + 24.dp).toPx() }).coerceAtLeast(0f)

        // Jendela dibuat sangat ringkas: ±44% tinggi layar (maks. 330dp) dan lebar maks. 252dp,
        // serta tidak melewati ruang yang tersisa di atas bilah bawah.
        val tinggiJendela = (maxHeight * 0.44f)
            .coerceAtMost(330.dp)
            .coerceAtMost(maxHeight - bottomClearance - 48.dp)
            .coerceAtLeast(220.dp)
        val lebarJendela = (maxWidth - 24.dp).coerceAtMost(252.dp)

        // Batas seret jendela: tetap di dalam layar (jangkar jendela = kanan-bawah).
        val minJendelaX = (-(maxW - with(density) { lebarJendela.toPx() } - with(density) { 24.dp.toPx() })).coerceAtMost(0f)
        val minJendelaY = (-(maxH - with(density) { tinggiJendela.toPx() } -
            with(density) { (bottomClearance + 10.dp + 40.dp).toPx() })).coerceAtMost(0f)

        // Gelembung kecil mengambang saat popup sedang tertutup.
        AnimatedVisibility(
            visible = !terbuka && !disembunyi,
            enter = fadeIn(tween(180)) + scaleIn(tween(220), initialScale = 0.7f),
            exit = fadeOut(tween(140)) + scaleOut(tween(140), targetScale = 0.7f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = bottomClearance + 10.dp),
        ) {
            FloatingChatBubbleButton(
                totalUnread = totalUnread,
                modifier = Modifier
                    .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                    .then(catatSentuhan)
                    .pointerInput(minOffsetX, minOffsetY) {
                        detectDragGestures { change, drag ->
                            change.consume()
                            offsetX = (offsetX + drag.x).coerceIn(minOffsetX, 0f)
                            offsetY = (offsetY + drag.y).coerceIn(minOffsetY, 0f)
                        }
                    },
                onClick = { terbuka = true },
                onLongPress = { repo.chatIkonDisembunyikan = true },
            )
        }

        // Saat ikon disembunyikan: tab tipis di tepi kanan, sejajar tinggi gelembung terakhir.
        AnimatedVisibility(
            visible = !terbuka && disembunyi,
            enter = fadeIn(tween(180)) + slideInHorizontally(tween(220)) { it },
            exit = fadeOut(tween(140)) + slideOutHorizontally(tween(140)) { it },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = bottomClearance + 10.dp + 7.dp),
        ) {
            TabMunculkanIkon(
                adaPesan = totalUnread > 0,
                modifier = Modifier.offset { IntOffset(0, offsetY.roundToInt()) }.then(catatSentuhan),
                onClick = { repo.chatIkonDisembunyikan = false },
            )
        }

        // Latar gelap tipis + jendela popup saat terbuka.
        AnimatedVisibility(
            visible = terbuka,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(150)),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .then(catatSentuhan)
                    .background(Color.Black.copy(alpha = 0.16f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { terbuka = false },
            ) {
                Box(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(start = 12.dp, end = 12.dp, bottom = bottomClearance + 10.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { /* cegah ketuk tembus */ },
                ) {
                    PopupChatHost(
                        lebar = lebarJendela,
                        tinggi = tinggiJendela,
                        modifier = Modifier.offset { IntOffset(jendelaX.roundToInt(), jendelaY.roundToInt()) },
                        onSeret = { dx, dy ->
                            jendelaX = (jendelaX + dx).coerceIn(minJendelaX, 0f)
                            jendelaY = (jendelaY + dy).coerceIn(minJendelaY, 0f)
                        },
                        onTutup = { terbuka = false },
                        onOpenProfile = { id -> terbuka = false; onOpenProfile(id) },
                        onOpenFeedback = { terbuka = false; onOpenFeedback() },
                        onOpenSystem = { terbuka = false; onOpenSystem() },
                        onOpenPremium = { terbuka = false; onOpenPremium() },
                    )
                }
            }
        }
    }
}

/**
 * Gelembung popup: kartu membulat bergaya kaca putih transparan seperti kartu lain di aplikasi,
 * tetapi khusus ikon ini dibuat "beku" (berlapis dasar gelap pekat-tipis) supaya tidak terlalu
 * tembus pandang di atas konten. Tanpa bayangan/garis, sama seperti kartu kaca lainnya.
 * Saat ada pesan baru, cincin halus memancar dari gelembung dan lencana angka muncul di pojok
 * kanan atas. Ketuk = buka, tekan lama = sembunyikan.
 */
@Composable
private fun FloatingChatBubbleButton(
    totalUnread: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
) {
    val ada = totalUnread > 0
    val aksen = chatAksen()
    val bentuk = RoundedCornerShape(16.dp)
    val klikTerbaru by rememberUpdatedState(onClick)
    val tahanTerbaru by rememberUpdatedState(onLongPress)
    val gelombang by rememberInfiniteTransition(label = "popupBubble").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1700), RepeatMode.Restart),
        label = "popupBubbleRing",
    )
    Box(modifier.size(58.dp)) {
        if (ada) {
            // Cincin yang memancar keluar lalu memudar.
            Box(
                Modifier
                    .align(Alignment.Center)
                    .size(44.dp)
                    .graphicsLayer {
                        val skala = 1f + gelombang * 0.38f
                        scaleX = skala
                        scaleY = skala
                        alpha = (1f - gelombang) * 0.5f
                    }
                    .border(2.dp, aksen, bentuk),
            )
        }
        Box(
            Modifier
                .align(Alignment.Center)
                .size(44.dp)
                .clip(bentuk)
                // Dasar beku: membuat kaca tidak terlalu transparan di atas daftar/poster.
                .background(GlassSurface.copy(alpha = 0.62f))
                // Putih transparan khas kartu kaca Kyora.
                .background(KacaCairIsi)
                .semantics { semanticsOnClick(label = "Buka popup chat") { klikTerbaru(); true } }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { klikTerbaru() },
                        onLongPress = { tahanTerbaru() },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                KyoraIcons.ChatBubble,
                contentDescription = "Buka popup chat",
                tint = Color.White.copy(alpha = 0.94f),
                modifier = Modifier.size(21.dp),
            )
        }
        if (ada) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 3.dp, end = 3.dp)
                    .heightIn(min = 18.dp)
                    .widthIn(min = 18.dp)
                    .clip(RoundedCornerShape(50))
                    .background(KyoraRose)
                    .border(1.5.dp, Color(0xFF12172A), RoundedCornerShape(50))
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (totalUnread > 99) "99+" else "$totalUnread",
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                )
            }
        }
    }
}

/**
 * Tab tipis di tepi kanan layar saat ikon disembunyikan. Sengaja kecil dan samar supaya tidak
 * mengganggu, tetapi tetap mudah diketuk (area sentuh lebih tinggi dari tampilannya). Titik kecil
 * muncul bila ada pesan belum dibaca.
 */
@Composable
private fun TabMunculkanIkon(
    adaPesan: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val bentuk = RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp)
    Box(
        modifier
            .height(56.dp)
            .width(26.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClickLabel = "Munculkan ikon chat",
                onClick = onClick,
            ),
        contentAlignment = Alignment.CenterEnd,
    ) {
        Box(
            Modifier
                .height(40.dp)
                .width(16.dp)
                .clip(bentuk)
                .background(GlassSurface.copy(alpha = 0.62f))
                .background(KacaCairIsi),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                KyoraIcons.ChevronRight,
                contentDescription = "Munculkan ikon chat",
                tint = Color.White.copy(alpha = 0.85f),
                modifier = Modifier
                    .size(14.dp)
                    .graphicsLayer { rotationZ = 180f },
            )
            if (adaPesan) {
                Box(
                    Modifier
                        .align(Alignment.TopStart)
                        .padding(top = 4.dp, start = 3.dp)
                        .size(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(KyoraRose),
                )
            }
        }
    }
}

/**
 * Isi popup: menyematkan layar chat yang **sudah ada** dengan ukuran jendela kecil.
 *
 * - Awal: [ChatManagerScreen] (dengan `dalamPopup = true` → tanpa tombol/dialog Pengaturan).
 * - Mengetuk room → [GlobalChatScreen]; mengetuk orang → [ChatScreen]. Keduanya tampil di dalam
 *   jendela yang sama, tidak membuka halaman baru di navigasi aplikasi.
 * - Tombol kembali: dari room/percakapan → kembali ke daftar; dari daftar → menutup popup.
 *
 * Inset sistem (status bar/navbar) dikonsumsi di sini karena jendela popup tidak menyentuh tepi
 * layar; jarak keyboard sudah ditangani oleh pembungkus overlay.
 */
@Composable
private fun PopupChatHost(
    lebar: Dp,
    tinggi: Dp,
    modifier: Modifier = Modifier,
    onSeret: (Float, Float) -> Unit,
    onTutup: () -> Unit,
    onOpenProfile: (String) -> Unit,
    onOpenFeedback: () -> Unit,
    onOpenSystem: () -> Unit,
    onOpenPremium: () -> Unit,
) {
    var layar by remember { mutableStateOf<LayarPopup>(LayarPopup.Manager) }
    val bentuk = RoundedCornerShape(20.dp)
    val seretTerbaru by rememberUpdatedState(onSeret)

    BackHandler {
        if (layar is LayarPopup.Manager) onTutup() else layar = LayarPopup.Manager
    }

    Column(
        modifier
            .width(lebar)
            .height(tinggi)
            .shadow(14.dp, bentuk, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(bentuk)
            // Permukaan yang sama dengan popup/sheet lain (kaca gelap bersemburat ungu), BUKAN
            // latar aplikasi — jadi popup chat & feedback terlihat sebagai kartu terpisah.
            .background(com.kyora.app.ui.theme.LatarAtas)
            .background(Color.White.copy(alpha = 0.06f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), bentuk)
            .consumeWindowInsets(WindowInsets.systemBars),
    ) {
        // Gagang seret: tahan lalu geser untuk memindahkan jendela popup.
        Box(
            Modifier
                .fillMaxWidth()
                .height(18.dp)
                .pointerInput(Unit) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        seretTerbaru(drag.x, drag.y)
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .width(34.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.32f)),
            )
        }

        // Seluruh UI di dalam popup ikut mengecil secara proporsional (ukuran, jarak, dan teks),
        // sehingga tata letak aslinya tetap utuh dan tidak terpotong di jendela yang lebih kecil.
        val d = LocalDensity.current
        val skala = SKALA_UI_POPUP
        CompositionLocalProvider(
            LocalDensity provides Density(d.density * skala, d.fontScale),
            LocalChatDalamPopup provides true,
        ) {
            Box(Modifier.fillMaxWidth().weight(1f)) {
                Crossfade(targetState = layar, animationSpec = tween(160), label = "layarPopup") { l ->
                    when (l) {
                        is LayarPopup.Manager -> ChatManagerScreen(
                            onBack = onTutup,
                            onOpenChat = { peer, nama, avatar -> layar = LayarPopup.Pribadi(peer, nama, avatar) },
                            onOpenGlobal = { roomId -> layar = LayarPopup.Global(roomId) },
                            onOpenFeedback = onOpenFeedback,
                            onOpenSystem = onOpenSystem,
                            onOpenPremium = onOpenPremium,
                            dalamPopup = true,
                        )

                        is LayarPopup.Global -> GlobalChatScreen(
                            initialRoomId = l.roomId,
                            onBack = { layar = LayarPopup.Manager },
                            onOpenProfile = onOpenProfile,
                        )

                        is LayarPopup.Pribadi -> ChatScreen(
                            peerId = l.peerId,
                            peerName = l.nama.ifBlank { "Pengguna" },
                            peerAvatar = l.avatar?.takeIf { it.isNotBlank() },
                            onBack = { layar = LayarPopup.Manager },
                            onOpenProfile = onOpenProfile,
                        )
                    }
                }
            }
        }
    }
}

/** Skala isi popup: 0.8 = seluruh UI chat di dalam popup tampil 80% dari ukuran normalnya. */
private const val SKALA_UI_POPUP = 0.8f

/** Lama ikon dibiarkan tampil tanpa disentuh sebelum menyembunyikan diri (ms). */
private const val JEDA_IKON_OTOMATIS_MS = 8_000L

/** Lama jendela popup dibiarkan terbuka tanpa sentuhan sebelum menutup sendiri (ms). */
private const val JEDA_POPUP_OTOMATIS_MS = 30_000L
