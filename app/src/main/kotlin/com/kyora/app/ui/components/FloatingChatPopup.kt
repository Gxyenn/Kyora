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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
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
import com.kyora.app.ui.theme.KyoraRose
import com.kyora.app.ui.theme.chatAksen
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
 * - Isi popup **memakai layar chat yang sudah ada** (Chat Manager → Global / Pribadi) dengan ukuran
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

    // Posisi gelembung yang bisa digeser di dalam layar.
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .imePadding(),
    ) {
        val density = LocalDensity.current
        val bubblePx = with(density) { 54.dp.toPx() }
        val maxW = with(density) { maxWidth.toPx() }
        val maxH = with(density) { maxHeight.toPx() }
        val minOffsetX = -(maxW - bubblePx - with(density) { 28.dp.toPx() }).coerceAtLeast(0f)
        val minOffsetY = -(maxH - bubblePx - with(density) { (bottomClearance + 24.dp).toPx() }).coerceAtLeast(0f)

        // Tinggi jendela: ±78% layar, tetapi tidak melewati ruang yang tersisa di atas bilah bawah.
        val tinggiJendela = (maxHeight * 0.78f)
            .coerceAtMost(maxHeight - bottomClearance - 48.dp)
            .coerceAtLeast(320.dp)

        // Gelembung kecil mengambang saat popup sedang tertutup.
        AnimatedVisibility(
            visible = !terbuka,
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
                    .pointerInput(minOffsetX, minOffsetY) {
                        detectDragGestures { change, drag ->
                            change.consume()
                            offsetX = (offsetX + drag.x).coerceIn(minOffsetX, 0f)
                            offsetY = (offsetY + drag.y).coerceIn(minOffsetY, 0f)
                        }
                    },
                onClick = { terbuka = true },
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
                    .background(Color.Black.copy(alpha = 0.46f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { terbuka = false },
            ) {
                Box(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .padding(start = 12.dp, end = 12.dp, bottom = bottomClearance + 10.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { /* cegah ketuk tembus */ },
                ) {
                    PopupChatHost(
                        tinggi = tinggiJendela,
                        onTutup = { terbuka = false },
                        onOpenProfile = { id -> terbuka = false; onOpenProfile(id) },
                        onOpenFeedback = { terbuka = false; onOpenFeedback() },
                        onOpenSystem = { terbuka = false; onOpenSystem() },
                    )
                }
            }
        }
    }
}

/**
 * Gelembung popup: kotak membulat bergaya kaca dengan gradien aksen chat, kilau tipis di tepi atas,
 * dan cahaya lembut berwarna aksen. Saat ada pesan baru, sebuah cincin halus memancar dari
 * gelembung dan lencana angka muncul di pojok kanan atas.
 */
@Composable
private fun FloatingChatBubbleButton(
    totalUnread: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val ada = totalUnread > 0
    val aksen = chatAksen()
    val bentuk = RoundedCornerShape(20.dp)
    val gelombang by rememberInfiniteTransition(label = "popupBubble").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1700), RepeatMode.Restart),
        label = "popupBubbleRing",
    )
    Box(modifier.size(70.dp)) {
        if (ada) {
            // Cincin yang memancar keluar lalu memudar.
            Box(
                Modifier
                    .align(Alignment.Center)
                    .size(54.dp)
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
                .size(54.dp)
                .shadow(
                    elevation = 16.dp,
                    shape = bentuk,
                    ambientColor = aksen.copy(alpha = 0.55f),
                    spotColor = aksen,
                )
                .clip(bentuk)
                .background(
                    Brush.linearGradient(
                        listOf(
                            lerp(aksen, Color.White, 0.22f),
                            aksen,
                            lerp(aksen, Color(0xFF0B1020), 0.38f),
                        ),
                    ),
                )
                .border(
                    1.dp,
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0.06f)),
                    ),
                    bentuk,
                )
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            // Kilau lembut di separuh atas supaya terkesan kaca.
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(24.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.20f), Color.Transparent),
                        ),
                    ),
            )
            Icon(
                KyoraIcons.ChatBubble,
                contentDescription = "Buka popup chat",
                tint = Color.White,
                modifier = Modifier.size(25.dp),
            )
        }
        if (ada) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 2.dp, end = 2.dp)
                    .heightIn(min = 21.dp)
                    .widthIn(min = 21.dp)
                    .shadow(4.dp, RoundedCornerShape(50))
                    .clip(RoundedCornerShape(50))
                    .background(KyoraRose)
                    .border(2.dp, Color(0xFF12172A), RoundedCornerShape(50))
                    .padding(horizontal = 5.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (totalUnread > 99) "99+" else "$totalUnread",
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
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
    tinggi: Dp,
    onTutup: () -> Unit,
    onOpenProfile: (String) -> Unit,
    onOpenFeedback: () -> Unit,
    onOpenSystem: () -> Unit,
) {
    var layar by remember { mutableStateOf<LayarPopup>(LayarPopup.Manager) }
    val bentuk = RoundedCornerShape(26.dp)

    BackHandler {
        if (layar is LayarPopup.Manager) onTutup() else layar = LayarPopup.Manager
    }

    Box(
        Modifier
            .widthIn(max = 420.dp)
            .fillMaxWidth()
            .height(tinggi)
            .shadow(24.dp, bentuk, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(bentuk)
            .background(LatarKyora)
            .border(1.dp, Color.White.copy(alpha = 0.14f), bentuk)
            .consumeWindowInsets(WindowInsets.systemBars),
    ) {
        CompositionLocalProvider(LocalChatDalamPopup provides true) {
            Crossfade(targetState = layar, animationSpec = tween(160), label = "layarPopup") { l ->
                when (l) {
                    is LayarPopup.Manager -> ChatManagerScreen(
                        onBack = onTutup,
                        onOpenChat = { peer, nama, avatar -> layar = LayarPopup.Pribadi(peer, nama, avatar) },
                        onOpenGlobal = { roomId -> layar = LayarPopup.Global(roomId) },
                        onOpenFeedback = onOpenFeedback,
                        onOpenSystem = onOpenSystem,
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
