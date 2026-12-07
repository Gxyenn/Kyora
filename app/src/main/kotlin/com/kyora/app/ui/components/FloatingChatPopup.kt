package com.kyora.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.KyoraApplication
import com.kyora.app.data.AccountConfig
import com.kyora.app.data.ChatDefaults
import com.kyora.app.data.ChatPartner
import com.kyora.app.data.GlobalMessage
import com.kyora.app.data.GlobalRoom
import com.kyora.app.data.InboxItem
import com.kyora.app.data.UserRole
import com.kyora.app.data.censorImageBody
import com.kyora.app.data.ringkasPesan
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraAccent
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraRose
import com.kyora.app.ui.theme.KyoraSecondary
import com.kyora.app.ui.theme.chatAksen
import com.kyora.app.ui.theme.kyoraFieldStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private enum class PopupChatTab { GLOBAL, PRIBADI, PENGUMUMAN }

/**
 * Popup chat kecil mengambang **khusus di dalam aplikasi**.
 *
 * - Diaktifkan melalui Pengaturan di Chat Manager (`repo.chatPopupAktif`).
 * - Otomatis menghilang saat pengguna berada di dalam layar Chat Manager, Chat Global, DM, dll.
 * - Menampilkan titik kecil + jumlah pesan belum dibaca untuk Chat Global, Chat Pribadi, dan Pengumuman.
 */
@Composable
fun FloatingChatPopupOverlay(
    visible: Boolean,
    bottomClearance: Dp,
    onOpenChatManager: () -> Unit,
    onOpenGlobalRoom: (String?) -> Unit,
    onOpenPrivateChat: (peerId: String, name: String, avatar: String?) -> Unit,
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

        // Gelembung kecil mengambang saat popup sedang tertutup.
        AnimatedVisibility(
            visible = !terbuka,
            enter = fadeIn(tween(180)) + scaleIn(tween(200), initialScale = 0.8f),
            exit = fadeOut(tween(140)) + scaleOut(tween(140), targetScale = 0.8f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 14.dp, bottom = bottomClearance + 12.dp),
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

        // Latar gelap tipis + jendela popup chat kecil saat terbuka.
        AnimatedVisibility(
            visible = terbuka,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(150)),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.42f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { terbuka = false },
            ) {
                Box(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .padding(start = 14.dp, end = 14.dp, bottom = bottomClearance + 10.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { /* cegah ketuk tembus */ },
                ) {
                    FloatingChatWindow(
                        onMinimize = { terbuka = false },
                        onOpenFull = { tab, roomId, peer ->
                            terbuka = false
                            when {
                                tab == PopupChatTab.PRIBADI && peer != null ->
                                    onOpenPrivateChat(peer.id, peer.displayName, peer.avatarUrl)
                                tab == PopupChatTab.GLOBAL || tab == PopupChatTab.PENGUMUMAN ->
                                    onOpenGlobalRoom(roomId)
                                else -> onOpenChatManager()
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun FloatingChatBubbleButton(
    totalUnread: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val ada = totalUnread > 0
    val pulse by rememberInfiniteTransition(label = "popupDot").animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "popupDotAlpha",
    )
    Box(modifier.size(62.dp)) {
        Box(
            Modifier
                .align(Alignment.Center)
                .size(52.dp)
                .shadow(14.dp, CircleShape, ambientColor = Color.Black, spotColor = Color.Black)
                .clip(CircleShape)
                .background(gradienChat())
                .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                KyoraIcons.ChatBubble,
                contentDescription = "Buka popup chat",
                tint = Color.White,
                modifier = Modifier.size(23.dp),
            )
        }
        if (ada) {
            // Titik kecil berdenyut di sudut kiri atas.
            Box(
                Modifier
                    .align(Alignment.TopStart)
                    .padding(3.dp)
                    .size(11.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF22C55E).copy(alpha = pulse))
                    .border(1.5.dp, KyoraCard, CircleShape),
            )
            // Angka jumlah pesan yang belum dibaca di sudut kanan atas.
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .heightIn(min = 19.dp)
                    .widthIn(min = 19.dp)
                    .clip(RoundedCornerShape(50))
                    .background(KyoraRose)
                    .border(1.5.dp, KyoraCard, RoundedCornerShape(50))
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (totalUnread > 99) "99+" else "$totalUnread",
                    color = Color.White,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Black,
                )
            }
        }
    }
}

@Composable
private fun FloatingChatWindow(
    onMinimize: () -> Unit,
    onOpenFull: (PopupChatTab, roomId: String?, peer: ChatPartner?) -> Unit,
) {
    val repo = KyoraApplication.repo
    val aku = repo.currentUser
    val akuId = repo.myId
    val akuOwner = AccountConfig.isOwner(aku?.email)
    val istimewa = akuOwner || aku?.isDeveloper == true || aku?.role == UserRole.ADMIN
    val scope = rememberCoroutineScope()

    val unread = repo.unread
    var tab by remember {
        mutableStateOf(
            when {
                unread.dm > 0 && unread.globalChat == 0 && unread.global == 0 -> PopupChatTab.PRIBADI
                unread.global > 0 && unread.globalChat == 0 && unread.dm == 0 -> PopupChatTab.PENGUMUMAN
                else -> PopupChatTab.GLOBAL
            },
        )
    }

    // Room daftar + pesan Global / Pengumuman.
    var rooms by remember { mutableStateOf(repo.cloud.cacheDaftarRoom() ?: ChatDefaults.rooms) }
    var globalMessages by remember { mutableStateOf<List<GlobalMessage>>(emptyList()) }
    var pengumumanMessages by remember { mutableStateOf<List<GlobalMessage>>(emptyList()) }
    var loadingGlobal by remember { mutableStateOf(false) }

    // DM threads + thread terpilih.
    var threads by remember { mutableStateOf(repo.cloud.cacheDaftarChat() ?: emptyList()) }
    var developer by remember { mutableStateOf(repo.cloud.cacheKontakDeveloper) }
    var selectedPeer by remember { mutableStateOf<ChatPartner?>(null) }
    var dmMessages by remember { mutableStateOf<List<InboxItem>>(emptyList()) }
    var loadingDm by remember { mutableStateOf(false) }

    // Tulis & balas.
    var draft by remember { mutableStateOf("") }
    var balasGlobal by remember { mutableStateOf<GlobalMessage?>(null) }
    var balasDm by remember { mutableStateOf<InboxItem?>(null) }
    var mengirim by remember { mutableStateOf(false) }
    var galat by remember { mutableStateOf<String?>(null) }
    var cooldown by remember { mutableIntStateOf(0) }

    // Sorotan kutipan.
    var sorotId by remember { mutableStateOf<String?>(null) }
    var sorotToken by remember { mutableIntStateOf(0) }

    val activeGlobalRoom = remember(rooms, tab) {
        if (tab == PopupChatTab.PENGUMUMAN) {
            rooms.firstOrNull { it.isAnnouncement }
        } else {
            rooms.firstOrNull { !it.isAnnouncement }
        }
    }

    suspend fun muatRoomDanPesan() {
        repo.cloud.globalRooms().onSuccess { serverRooms ->
            val gabung = ChatDefaults.gabung(serverRooms)
            repo.cloud.simpanCacheDaftarRoom(gabung)
            rooms = gabung
        }
        val room = if (tab == PopupChatTab.PENGUMUMAN) {
            rooms.firstOrNull { it.isAnnouncement }
        } else {
            rooms.firstOrNull { !it.isAnnouncement }
        }
        val id = room?.id.orEmpty()
        if (ChatDefaults.isUuid(id)) {
            if ((tab == PopupChatTab.GLOBAL && globalMessages.isEmpty()) ||
                (tab == PopupChatTab.PENGUMUMAN && pengumumanMessages.isEmpty())
            ) {
                loadingGlobal = true
            }
            repo.cloud.globalMessages(id, limit = 40)
                .onSuccess { list ->
                    if (tab == PopupChatTab.PENGUMUMAN) pengumumanMessages = list
                    else globalMessages = list
                    repo.cloud.markGlobalRead(id)
                    repo.refreshUnread()
                    galat = null
                }
                .onFailure { galat = it.message }
            loadingGlobal = false
        }
    }

    suspend fun muatDm() {
        repo.cloud.chatThreads().onSuccess { list ->
            threads = list.filterNot { it.isFeedback }
        }
        if (developer == null) {
            AccountConfig.OWNER_EMAILS.firstOrNull()?.let { emailDev ->
                repo.cloud.searchPeople(emailDev).onSuccess {
                    developer = it.firstOrNull()
                    repo.cloud.cacheKontakDeveloper = developer
                }
            }
        }
        val peer = selectedPeer
        if (peer != null) {
            if (dmMessages.isEmpty()) loadingDm = true
            repo.cloud.chatThread(peer.id)
                .onSuccess { list ->
                    val urut = list.filterNot { it.kind == "feedback" }.sortedBy { it.createdAt }
                    dmMessages = urut
                    val belum = urut.filter { !it.isRead && it.fromId == peer.id }.map { it.id }
                    if (belum.isNotEmpty()) {
                        repo.cloud.markInboxRead(all = false, ids = belum)
                        repo.refreshUnread()
                    }
                    galat = null
                }
                .onFailure { galat = it.message }
            loadingDm = false
        }
    }

    LaunchedEffect(tab, selectedPeer?.id) {
        balasGlobal = null
        balasDm = null
        galat = null
        while (true) {
            when (tab) {
                PopupChatTab.GLOBAL, PopupChatTab.PENGUMUMAN -> muatRoomDanPesan()
                PopupChatTab.PRIBADI -> muatDm()
            }
            delay(4_000)
        }
    }

    LaunchedEffect(cooldown) {
        while (cooldown > 0) {
            delay(1_000)
            cooldown -= 1
        }
    }

    val dmReadOnly = false
    val globalReadOnly = tab == PopupChatTab.PENGUMUMAN && !istimewa
    val bolehTulis = when (tab) {
        PopupChatTab.GLOBAL -> true
        PopupChatTab.PENGUMUMAN -> !globalReadOnly
        PopupChatTab.PRIBADI -> selectedPeer != null && !dmReadOnly
    }
    val bisaKirim = bolehTulis && !mengirim && cooldown <= 0 && draft.isNotBlank()

    fun kirimSekarang() {
        if (!bisaKirim) return
        val teks = draft.trim()
        draft = ""
        mengirim = true
        galat = null
        scope.launch {
            when (tab) {
                PopupChatTab.GLOBAL, PopupChatTab.PENGUMUMAN -> {
                    val targetRoom = activeGlobalRoom
                    val id = targetRoom?.id.orEmpty()
                    if (!ChatDefaults.isUuid(id)) {
                        galat = "Room belum siap, coba sebentar lagi."
                        draft = teks
                        mengirim = false
                        return@launch
                    }
                    val kutipan = balasGlobal
                    balasGlobal = null
                    repo.cloud.sendGlobalMessage(id, teks, kutipan?.id)
                        .onSuccess {
                            cooldown = targetRoom?.slowSeconds ?: 5
                            muatRoomDanPesan()
                        }
                        .onFailure {
                            galat = it.message
                            if (draft.isBlank()) draft = teks
                            balasGlobal = kutipan
                        }
                }

                PopupChatTab.PRIBADI -> {
                    val peer = selectedPeer
                    if (peer == null) {
                        mengirim = false
                        return@launch
                    }
                    val kutipan = balasDm
                    balasDm = null
                    val cuplikan = kutipan?.let {
                        if (it.images.isNotEmpty()) "Foto" else ringkasPesan(it.body)
                    }
                    repo.sendChat(
                        body = teks,
                        to = peer.id,
                        replyId = kutipan?.id,
                        replyPreview = cuplikan,
                    )
                        .onSuccess {
                            cooldown = 5
                            muatDm()
                        }
                        .onFailure {
                            galat = it.message
                            if (draft.isBlank()) draft = teks
                            balasDm = kutipan
                        }
                }
            }
            mengirim = false
        }
    }

    Column(
        Modifier
            .widthIn(max = 356.dp)
            .fillMaxWidth()
            .heightIn(min = 340.dp, max = 448.dp)
            .shadow(22.dp, RoundedCornerShape(24.dp), ambientColor = Color.Black, spotColor = Color.Black)
            .clip(RoundedCornerShape(24.dp))
            .background(com.kyora.app.ui.theme.KacaDialog)
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(24.dp))
            .padding(12.dp),
    ) {
        // ── Header popup ─────────────────────────────────────────────────────────────
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (tab == PopupChatTab.PRIBADI && selectedPeer != null) {
                ChatIconButton(
                    ikon = KyoraIcons.ArrowBack,
                    keterangan = "Kembali ke daftar",
                    onClick = {
                        selectedPeer = null
                        dmMessages = emptyList()
                        balasDm = null
                    },
                    ukuran = 30.dp,
                )
                Spacer(Modifier.width(8.dp))
            } else {
                Box(
                    Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(gradienChat()),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        KyoraIcons.ChatBubble,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(15.dp),
                    )
                }
                Spacer(Modifier.width(8.dp))
            }

            Column(Modifier.weight(1f)) {
                Text(
                    text = if (tab == PopupChatTab.PRIBADI && selectedPeer != null) {
                        selectedPeer?.displayName ?: "Pribadi"
                    } else {
                        "Popup Chat"
                    },
                    color = KyoraForeground,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = when {
                        tab == PopupChatTab.PRIBADI && selectedPeer != null -> "Chat pribadi"
                        tab == PopupChatTab.GLOBAL -> activeGlobalRoom?.name ?: "Obrolan Global"
                        tab == PopupChatTab.PENGUMUMAN -> "Info & pengumuman"
                        else -> "Pilih percakapan"
                    },
                    color = KyoraMutedForeground,
                    fontSize = 10.sp,
                    maxLines = 1,
                )
            }

            Box(
                Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(KyoraPrimary.copy(alpha = 0.16f))
                    .clickable { onOpenFull(tab, activeGlobalRoom?.id, selectedPeer) }
                    .padding(horizontal = 9.dp, vertical = 6.dp),
            ) {
                Text(
                    "Buka Penuh",
                    color = KyoraPrimary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.width(6.dp))
            ChatIconButton(
                ikon = KyoraIcons.Close,
                keterangan = "Perkecil popup",
                onClick = onMinimize,
                ukuran = 30.dp,
            )
        }

        Spacer(Modifier.height(9.dp))

        // ── Tab kategori (Global, Pribadi, Pengumuman) + titik & angka belum dibaca ──
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(KyoraCard)
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            PopupTabChip(
                label = "Global",
                unread = unread.globalChat,
                selected = tab == PopupChatTab.GLOBAL,
                onClick = { tab = PopupChatTab.GLOBAL },
                modifier = Modifier.weight(1f),
            )
            PopupTabChip(
                label = "Pribadi",
                unread = unread.dm,
                selected = tab == PopupChatTab.PRIBADI,
                onClick = { tab = PopupChatTab.PRIBADI },
                modifier = Modifier.weight(1f),
            )
            PopupTabChip(
                label = "Info",
                unread = unread.global,
                selected = tab == PopupChatTab.PENGUMUMAN,
                onClick = { tab = PopupChatTab.PENGUMUMAN },
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(Modifier.height(8.dp))

        // ── Isi popup ────────────────────────────────────────────────────────────────
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color.Black.copy(alpha = 0.22f)),
        ) {
            when (tab) {
                PopupChatTab.GLOBAL, PopupChatTab.PENGUMUMAN -> {
                    val itemsList = if (tab == PopupChatTab.PENGUMUMAN) pengumumanMessages else globalMessages
                    val listState = rememberLazyListState()
                    val diBawah by remember(itemsList) {
                        derivedStateOf {
                            if (itemsList.isEmpty()) true
                            else {
                                val info = listState.layoutInfo
                                val lastIdx = info.visibleItemsInfo.lastOrNull()?.index ?: 0
                                lastIdx >= info.totalItemsCount - 2
                            }
                        }
                    }
                    LaunchedEffect(itemsList.lastOrNull()?.id, tab) {
                        if (itemsList.isNotEmpty()) {
                            listState.scrollToItem(itemsList.lastIndex)
                        }
                    }

                    if (loadingGlobal && itemsList.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            KyoraFaceLoading(size = 28.dp)
                        }
                    } else if (itemsList.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                if (tab == PopupChatTab.PENGUMUMAN) "Belum ada pengumuman." else "Belum ada pesan global.",
                                color = KyoraMutedForeground,
                                fontSize = 11.5.sp,
                            )
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            items(itemsList, key = { it.stableKey }) { m ->
                                val dariAku = m.userId.isNotBlank() && m.userId == akuId
                                val kutipan = m.replyId.takeIf { it.isNotBlank() }
                                    ?.let { rid -> itemsList.firstOrNull { it.id == rid } }
                                val preview = when {
                                    kutipan == null -> m.replyPreview.ifBlank { "Pesan" }
                                    kutipan.deleted -> "Pesan dihapus"
                                    kutipan.images.isNotEmpty() -> "Foto"
                                    else -> ringkasPesan(kutipan.body)
                                }
                                PopupMessageItem(
                                    authorName = if (dariAku && aku != null) aku.displayName else m.author.displayName,
                                    body = if (m.deleted) "Pesan dihapus" else when {
                                        m.images.isNotEmpty() && m.caption.isNotBlank() -> "[Foto] ${m.caption}"
                                        m.images.isNotEmpty() -> "[Foto]"
                                        else -> m.caption
                                    },
                                    createdAt = m.createdAt,
                                    dariAku = dariAku,
                                    deleted = m.deleted,
                                    replyId = if (m.deleted) "" else m.replyId,
                                    replyPreview = preview,
                                    highlighted = sorotId == m.id,
                                    onReply = if (!m.deleted && tab == PopupChatTab.GLOBAL) ({ balasGlobal = m }) else null,
                                    onTapQuote = { rid ->
                                        val idx = itemsList.indexOfFirst { it.id == rid }
                                        if (idx >= 0) {
                                            scope.launch {
                                                val offset = -(listState.layoutInfo.viewportSize.height / 4)
                                                listState.animateScrollToItem(idx, offset)
                                                val token = ++sorotToken
                                                sorotId = null
                                                delay(16)
                                                sorotId = rid
                                                delay(2_400)
                                                if (sorotToken == token) sorotId = null
                                            }
                                        }
                                    },
                                )
                            }
                        }

                        androidx.compose.animation.AnimatedVisibility(
                            visible = !diBawah,
                            enter = fadeIn(tween(150)) + scaleIn(tween(150)),
                            exit = fadeOut(tween(120)) + scaleOut(tween(120)),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(8.dp),
                        ) {
                            PopupScrollBottomButton {
                                scope.launch {
                                    if (itemsList.isNotEmpty()) listState.animateScrollToItem(itemsList.lastIndex)
                                }
                            }
                        }
                    }
                }

                PopupChatTab.PRIBADI -> {
                    val peer = selectedPeer
                    if (peer == null) {
                        val daftar = remember(threads, developer) {
                            val list = threads.toMutableList()
                            val dev = developer
                            if (dev != null && dev.id != akuId && list.none { it.id == dev.id }) {
                                list.add(
                                    0,
                                    ChatPartner(
                                        id = dev.id,
                                        name = dev.displayName,
                                        avatarUrl = dev.avatarUrl,
                                        last = "Hubungi Developer",
                                        lastAt = 0L,
                                        unread = 0,
                                        email = dev.email,
                                        role = dev.role,
                                        tag = dev.tag,
                                        username = dev.username,
                                        publicId = dev.publicId,
                                        avatarFrame = dev.avatarFrame,
                                        devTagStyle = dev.devTagStyle,
                                        adminTagStyle = dev.adminTagStyle,
                                    ),
                                )
                            }
                            list
                        }
                        if (daftar.isEmpty()) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(
                                    "Belum ada percakapan pribadi.",
                                    color = KyoraMutedForeground,
                                    fontSize = 11.5.sp,
                                )
                            }
                        } else {
                            LazyColumn(
                                Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                items(daftar, key = { it.id }) { p ->
                                    Row(
                                        Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(KyoraCard)
                                            .clickable {
                                                dmMessages = emptyList()
                                                selectedPeer = p
                                            }
                                            .padding(horizontal = 10.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box {
                                            UserAvatar(
                                                p.avatarUrl,
                                                p.displayName,
                                                size = 36.dp,
                                                frameStyle = p.avatarFrame.ifBlank { null },
                                            )
                                            TitikStatusAvatar(p.id, ukuran = 8.dp)
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                p.displayName,
                                                color = KyoraForeground,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                ringkasPesan(p.last).ifBlank { "Ketuk untuk mengobrol" },
                                                color = KyoraMutedForeground,
                                                fontSize = 10.5.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        if (p.unread > 0) {
                                            Spacer(Modifier.width(6.dp))
                                            Box(
                                                Modifier
                                                    .size(6.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(0xFF22C55E)),
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Box(
                                                Modifier
                                                    .heightIn(min = 18.dp)
                                                    .widthIn(min = 18.dp)
                                                    .clip(RoundedCornerShape(50))
                                                    .background(KyoraRose)
                                                    .padding(horizontal = 5.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    if (p.unread > 99) "99+" else "${p.unread}",
                                                    color = Color.White,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        val listState = rememberLazyListState()
                        val diBawah by remember(dmMessages) {
                            derivedStateOf {
                                if (dmMessages.isEmpty()) true
                                else {
                                    val info = listState.layoutInfo
                                    val lastIdx = info.visibleItemsInfo.lastOrNull()?.index ?: 0
                                    lastIdx >= info.totalItemsCount - 2
                                }
                            }
                        }
                        LaunchedEffect(dmMessages.lastOrNull()?.id, peer.id) {
                            if (dmMessages.isNotEmpty()) {
                                listState.scrollToItem(dmMessages.lastIndex)
                            }
                        }

                        if (loadingDm && dmMessages.isEmpty()) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                KyoraFaceLoading(size = 28.dp)
                            }
                        } else if (dmMessages.isEmpty()) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(
                                    "Mulai obrolan dengan ${peer.displayName}",
                                    color = KyoraMutedForeground,
                                    fontSize = 11.5.sp,
                                )
                            }
                        } else {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                items(dmMessages, key = { it.id }) { m ->
                                    val dariAku = if (m.fromId.isNotBlank()) m.fromId != peer.id else m.fromId == akuId
                                    val kutipan = m.replyId.takeIf { it.isNotBlank() }
                                        ?.let { rid -> dmMessages.firstOrNull { it.id == rid } }
                                    val preview = kutipan?.let {
                                        if (it.images.isNotEmpty()) "Foto" else ringkasPesan(it.body)
                                    } ?: m.replyPreview
                                    PopupMessageItem(
                                        authorName = if (dariAku && aku != null) aku.displayName else m.fromName.ifBlank { peer.displayName },
                                        body = when {
                                            m.images.isNotEmpty() && m.caption.isNotBlank() -> "[Foto] ${m.caption}"
                                            m.images.isNotEmpty() -> "[Foto]"
                                            else -> censorImageBody(m.caption)
                                        },
                                        createdAt = m.createdAt,
                                        dariAku = dariAku,
                                        deleted = false,
                                        replyId = m.replyId,
                                        replyPreview = preview,
                                        highlighted = sorotId == m.id,
                                        onReply = { balasDm = m },
                                        onTapQuote = { rid ->
                                            val idx = dmMessages.indexOfFirst { it.id == rid }
                                            if (idx >= 0) {
                                                scope.launch {
                                                    val offset = -(listState.layoutInfo.viewportSize.height / 4)
                                                    listState.animateScrollToItem(idx, offset)
                                                    val token = ++sorotToken
                                                    sorotId = null
                                                    delay(16)
                                                    sorotId = rid
                                                    delay(2_400)
                                                    if (sorotToken == token) sorotId = null
                                                }
                                            }
                                        },
                                    )
                                }
                            }

                            androidx.compose.animation.AnimatedVisibility(
                                visible = !diBawah,
                                enter = fadeIn(tween(150)) + scaleIn(tween(150)),
                                exit = fadeOut(tween(120)) + scaleOut(tween(120)),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(8.dp),
                            ) {
                                PopupScrollBottomButton {
                                    scope.launch {
                                        if (dmMessages.isNotEmpty()) listState.animateScrollToItem(dmMessages.lastIndex)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        galat?.let {
            Spacer(Modifier.height(4.dp))
            Text(it, color = KyoraRose, fontSize = 10.sp, maxLines = 2)
        }

        Spacer(Modifier.height(8.dp))

        // ── Kolom balas & tulis di popup ─────────────────────────────────────────────
        if (tab == PopupChatTab.GLOBAL) {
            balasGlobal?.let { b ->
                ChatBalasBar(
                    nama = b.author.displayName,
                    cuplikan = if (b.images.isNotEmpty()) "Foto" else ringkasPesan(b.body),
                    adaFoto = b.images.isNotEmpty(),
                    onBatal = { balasGlobal = null },
                )
            }
        } else if (tab == PopupChatTab.PRIBADI && selectedPeer != null) {
            balasDm?.let { b ->
                val nama = if (b.fromId != selectedPeer?.id) (aku?.displayName ?: "Aku") else (selectedPeer?.displayName ?: b.fromName)
                ChatBalasBar(
                    nama = nama,
                    cuplikan = if (b.images.isNotEmpty()) "Foto" else ringkasPesan(b.body),
                    adaFoto = b.images.isNotEmpty(),
                    onBatal = { balasDm = null },
                )
            }
        }

        if (globalReadOnly) {
            Text(
                "Hanya Developer dan admin yang bisa menulis pengumuman.",
                color = KyoraMutedForeground,
                fontSize = 10.5.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(KyoraCard)
                    .padding(horizontal = 10.dp, vertical = 9.dp),
            )
        } else if (tab != PopupChatTab.PRIBADI || selectedPeer != null) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(KyoraSecondary)
                    .padding(start = 12.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f).padding(vertical = 4.dp)) {
                    if (draft.isBlank()) {
                        Text(
                            if (tab == PopupChatTab.PENGUMUMAN) "Tulis pengumuman…" else "Tulis pesan…",
                            color = KyoraMutedForeground,
                            fontSize = 12.sp,
                        )
                    }
                    BasicTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        textStyle = kyoraFieldStyle(KyoraForeground, 12.sp),
                        cursorBrush = SolidColor(chatAksen()),
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Spacer(Modifier.width(6.dp))
                Box(
                    Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (bisaKirim) chatAksen() else KyoraCard)
                        .clickable(enabled = bisaKirim, onClick = ::kirimSekarang),
                    contentAlignment = Alignment.Center,
                ) {
                    when {
                        mengirim -> KyoraFaceLoadingRing(size = 22.dp)
                        cooldown > 0 -> Text(
                            "$cooldown",
                            color = KyoraMutedForeground,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        else -> Icon(
                            KyoraIcons.Send,
                            contentDescription = "Kirim",
                            tint = if (bisaKirim) Color.White else KyoraMutedForeground,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PopupTabChip(
    label: String,
    unread: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .clip(RoundedCornerShape(11.dp))
            .background(if (selected) gradienChat() else SolidColor(Color.Transparent))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (unread > 0) {
            Box(
                Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(if (selected) Color.White else Color(0xFF22C55E)),
            )
            Spacer(Modifier.width(4.dp))
        }
        Text(
            label,
            color = if (selected) Color.White else KyoraMutedForeground,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            maxLines = 1,
        )
        if (unread > 0) {
            Spacer(Modifier.width(4.dp))
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (selected) Color.Black.copy(alpha = 0.25f) else KyoraRose)
                    .padding(horizontal = 4.dp, vertical = 0.5.dp),
            ) {
                Text(
                    if (unread > 99) "99+" else "$unread",
                    color = Color.White,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Black,
                )
            }
        }
    }
}

@Composable
private fun PopupMessageItem(
    authorName: String,
    body: String,
    createdAt: Long,
    dariAku: Boolean,
    deleted: Boolean,
    replyId: String,
    replyPreview: String,
    highlighted: Boolean,
    onReply: (() -> Unit)?,
    onTapQuote: (String) -> Unit,
) {
    val scale by animateFloatAsState(
        targetValue = if (highlighted) 1.03f else 1f,
        animationSpec = tween(180),
        label = "popupMsgHighlight",
    )
    Column(
        Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        horizontalAlignment = if (dariAku) Alignment.End else Alignment.Start,
    ) {
        Column(
            Modifier
                .widthIn(max = 260.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    if (highlighted) chatAksen().copy(alpha = 0.28f)
                    else if (dariAku) chatAksen().copy(alpha = 0.18f)
                    else KyoraCard,
                )
                .then(
                    if (highlighted) Modifier.border(1.5.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(14.dp))
                    else Modifier,
                )
                .clickable(enabled = onReply != null) { onReply?.invoke() }
                .padding(horizontal = 10.dp, vertical = 7.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    authorName,
                    color = if (dariAku) KyoraPrimary else KyoraAccent,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (createdAt > 0) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        waktuRingkas(createdAt),
                        color = KyoraMutedForeground.copy(alpha = 0.7f),
                        fontSize = 8.5.sp,
                    )
                }
            }
            if (replyId.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Row(
                    Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(KyoraSecondary)
                        .clickable { onTapQuote(replyId) }
                        .padding(horizontal = 7.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .width(2.dp)
                            .height(14.dp)
                            .background(Color.White.copy(alpha = 0.6f)),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        censorImageBody(replyPreview).ifBlank { "Pesan" },
                        color = KyoraMutedForeground,
                        fontSize = 9.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.height(3.dp))
            Text(
                body,
                color = if (deleted) KyoraMutedForeground else KyoraForeground,
                fontSize = 11.5.sp,
                lineHeight = 15.sp,
            )
        }
    }
}

@Composable
private fun PopupScrollBottomButton(onClick: () -> Unit) {
    Box(
        Modifier
            .size(32.dp)
            .shadow(8.dp, CircleShape, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(CircleShape)
            .background(KyoraCard)
            .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            KyoraIcons.KeyboardArrowDown,
            contentDescription = "Ke bawah",
            tint = KyoraForeground,
            modifier = Modifier.size(18.dp),
        )
    }
}
