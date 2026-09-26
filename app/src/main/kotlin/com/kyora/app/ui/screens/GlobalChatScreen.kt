package com.kyora.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.KyoraApplication
import com.kyora.app.data.AccountConfig
import com.kyora.app.data.GlobalMessage
import com.kyora.app.data.GlobalRoom
import com.kyora.app.ui.components.AdminBadge
import com.kyora.app.ui.components.KyoraTopBar
import com.kyora.app.ui.components.UserAvatar
import com.kyora.app.ui.components.kyoraBackdropBrush
import com.kyora.app.ui.components.waktuRingkas
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraAccent
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraInput
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraChatAccent
import com.kyora.app.ui.theme.KyoraChatFrom
import com.kyora.app.ui.theme.KyoraChatTo
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraRose
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Chat Global.
 *
 * Satu layar untuk semua room: deretan chip di atas untuk berpindah room, daftar pesan di
 * tengah, dan kolom tulis di bawah. Aturan mainnya ditegakkan server:
 *
 *  • **Channel pengumuman** (`kind = announcement`) read-only bagi pengguna — kolom tulisnya
 *    diganti keterangan, bukan hanya tombol yang disembunyikan.
 *  • **Jeda per pesan** (slow mode) berlaku per room, dengan hitung mundur di antarmuka supaya
 *    pengguna tahu kenapa tombol kirimnya belum bisa ditekan.
 *  • **Moderasi**: penulis bisa menghapus pesannya sendiri; Developer bisa menghapus pesan siapa pun.
 *
 * Pesan diperbarui berkala (setiap 6 detik) selama layar terbuka — cukup untuk terasa hidup
 * tanpa membebani server.
 */
@Composable
fun GlobalChatScreen(
    initialRoomId: String?,
    onBack: () -> Unit,
    onOpenProfile: (String) -> Unit,
) {
    val repo = KyoraApplication.repo
    val scope = rememberCoroutineScope()
    val aku = repo.currentUser
    // Siapa yang boleh menulis di channel Pengumuman: Developer, dan admin yang sudah diangkat.
    // Server menegakkan aturan yang sama, jadi ini hanya menyembunyikan kolom yang memang akan
    // ditolak.
    val istimewa = AccountConfig.isOwner(aku?.email) || aku?.isDeveloper == true ||
        aku?.role == com.kyora.app.data.UserRole.ADMIN

    var rooms by remember { mutableStateOf<List<GlobalRoom>>(emptyList()) }
    var roomId by remember { mutableStateOf(initialRoomId.orEmpty()) }
    var pesan by remember { mutableStateOf<List<GlobalMessage>>(emptyList()) }
    var draft by remember { mutableStateOf("") }
    var mengirim by remember { mutableStateOf(false) }
    var galat by remember { mutableStateOf<String?>(null) }
    var hapus by remember { mutableStateOf<GlobalMessage?>(null) }
    var cooldown by remember { mutableStateOf(0) }
    val listState = rememberLazyListState()

    val room = rooms.firstOrNull { it.id == roomId }

    suspend fun muatRooms() {
        repo.cloud.globalRooms().onSuccess { daftar ->
            rooms = daftar
            if (roomId.isBlank()) roomId = daftar.firstOrNull()?.id.orEmpty()
        }
    }

    suspend fun muatPesan(id: String, keBawah: Boolean = false) {
        if (id.isBlank()) return
        repo.cloud.globalMessages(id)
            .onSuccess { pesan = it }
            .onFailure { galat = it.message }
        if (keBawah && pesan.isNotEmpty()) {
            listState.animateScrollToItem(pesan.lastIndex)
        }
    }

    LaunchedEffect(Unit) { muatRooms() }

    // Perpindahan room: muat pesan, tandai dibaca, lalu segarkan badge.
    LaunchedEffect(roomId) {
        if (roomId.isBlank()) return@LaunchedEffect
        galat = null
        muatPesan(roomId, keBawah = true)
        repo.cloud.markGlobalRead(roomId)
        repo.refreshUnread()
        while (true) {
            delay(6_000)
            muatPesan(roomId)
            repo.cloud.markGlobalRead(roomId)
        }
    }

    // Saat pesan baru datang, gulir ke bawah kalau pengguna memang sedang di ujung bawah.
    LaunchedEffect(pesan.size) {
        if (pesan.isNotEmpty()) listState.animateScrollToItem(pesan.lastIndex)
    }

    // Hitung mundur jeda per pesan.
    LaunchedEffect(cooldown) {
        if (cooldown > 0) {
            delay(1000)
            cooldown -= 1
        }
    }

    fun kirim() {
        val teks = draft.trim()
        if (teks.isBlank() || mengirim || roomId.isBlank()) return
        scope.launch {
            mengirim = true
            galat = null
            repo.cloud.sendGlobalMessage(roomId, teks)
                .onSuccess {
                    draft = ""
                    cooldown = room?.slowSeconds ?: 3
                    muatPesan(roomId, keBawah = true)
                }
                .onFailure { galat = it.message }
            mengirim = false
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(kyoraBackdropBrush()),
    ) {
        KyoraTopBar(
            title = room?.name ?: "Chat Global",
            subtitle = when {
                room == null -> "Memuat room…"
                room.isAnnouncement -> "Channel Pengumuman — dilihat semua pengguna"
                else -> room.description.ifBlank { "Ruang ngobrol bersama" }
            },
            onBack = onBack,
        )

        // ------------------------------------------------------------------ pemilih room ----
        if (rooms.size > 1) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                rooms.forEach { r ->
                    val aktif = r.id == roomId
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (aktif) KyoraChatAccent.copy(alpha = 0.20f) else KyoraCard)
                            .border(
                                1.dp,
                                if (aktif) KyoraChatAccent.copy(alpha = 0.55f) else KyoraBorder,
                                RoundedCornerShape(50),
                            )
                            .clickable { if (!aktif) roomId = r.id }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            if (r.isAnnouncement) KyoraIcons.Campaign else KyoraIcons.ChatBubble,
                            contentDescription = null,
                            tint = if (aktif) KyoraChatAccent else KyoraMutedForeground,
                            modifier = Modifier.size(13.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            r.name,
                            color = if (aktif) KyoraForeground else KyoraMutedForeground,
                            fontSize = 11.sp,
                            fontWeight = if (aktif) FontWeight.Bold else FontWeight.Medium,
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        // -------------------------------------------------------------------- daftar pesan ----
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            if (pesan.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(top = 60.dp), contentAlignment = Alignment.Center) {
                        Text(
                            if (room?.isAnnouncement == true) "Belum ada pengumuman."
                            else "Belum ada pesan. Mulai percakapan!",
                            color = KyoraMutedForeground,
                            fontSize = 11.5.sp,
                        )
                    }
                }
            }

            items(pesan, key = { it.stableKey }) { m ->
                val dariAku = m.userId == aku?.id
                val bolehHapus = !m.deleted && (dariAku || istimewa)
                // Channel Pengumuman memakai tampilan sendiri: pengumuman bukan percakapan dua
                // arah, jadi tidak pantas digambar sebagai gelembung kiri/kanan.
                if (room?.isAnnouncement == true) {
                    PengumumanItem(
                        pesan = m,
                        bolehHapus = bolehHapus,
                        onOpenProfile = { if (m.userId.isNotBlank()) onOpenProfile(m.userId) },
                        onDelete = { hapus = m },
                    )
                } else {
                    PesanGlobal(
                        pesan = m,
                        dariAku = dariAku,
                        bolehHapus = bolehHapus,
                        onOpenProfile = { if (m.userId.isNotBlank()) onOpenProfile(m.userId) },
                        onDelete = { hapus = m },
                    )
                }
            }
        }

        galat?.let {
            Text(
                it,
                color = KyoraRose,
                fontSize = 10.5.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
            )
        }

        // ---------------------------------------------------------------------- kolom tulis ----
        Column(
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            if (room?.isAnnouncement == true && !istimewa) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(13.dp))
                        .background(KyoraCard)
                        .border(1.dp, KyoraBorder, RoundedCornerShape(13.dp))
                        .padding(horizontal = 13.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(KyoraIcons.Notif, contentDescription = null, tint = KyoraAccent, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(9.dp))
                    Text(
                        "Channel Pengumuman — hanya Developer dan admin yang bisa menulis.",
                        color = KyoraMutedForeground,
                        fontSize = 11.sp,
                    )
                }
            } else {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(KyoraInput)
                        .border(1.dp, KyoraBorder, RoundedCornerShape(16.dp))
                        .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Box(Modifier.weight(1f).padding(vertical = 10.dp)) {
                        if (draft.isBlank()) {
                            Text(
                                if (cooldown > 0) {
                                    "Tunggu ${cooldown}s…"
                                } else if (room?.isAnnouncement == true) {
                                    "Tulis pengumuman…"
                                } else {
                                    "Tulis pesan…"
                                },
                                color = KyoraMutedForeground,
                                fontSize = 12.5.sp,
                            )
                        }
                        BasicTextField(
                            value = draft,
                            onValueChange = { if (it.length <= 1000) draft = it },
                            textStyle = TextStyle(color = KyoraForeground, fontSize = 12.5.sp),
                            cursorBrush = SolidColor(KyoraChatAccent),
                            maxLines = 5,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Box(
                        Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (draft.isBlank() || mengirim) KyoraBorder
                                else KyoraChatAccent
                            )
                            .clickable(enabled = draft.isNotBlank() && !mengirim) { kirim() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            KyoraIcons.Send,
                            contentDescription = "Kirim",
                            tint = if (draft.isBlank() || mengirim) KyoraMutedForeground else Color.White,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                }
                if (cooldown > 0) {
                    Spacer(Modifier.height(5.dp))
                    Text(
                        "Jeda room ini ${room?.slowSeconds ?: 3}s — tunggu $cooldown detik lagi.",
                        color = KyoraMutedForeground,
                        fontSize = 9.5.sp,
                    )
                }
            }
        }
    }

    hapus?.let { target ->
        AlertDialog(
            onDismissRequest = { hapus = null },
            containerColor = KyoraCard,
            title = { Text("Hapus pesan?", color = KyoraForeground, fontSize = 15.sp, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    if (target.userId == aku?.id) "Pesanmu akan dihapus dari room ini."
                    else "Pesan pengguna lain akan dihapus sebagai tindakan moderasi.",
                    color = KyoraMutedForeground,
                    fontSize = 11.5.sp,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val m = target
                    hapus = null
                    scope.launch {
                        repo.cloud.deleteGlobalMessage(m.id).onSuccess { muatPesan(roomId) }
                    }
                }) { Text("Hapus", color = KyoraRose, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { hapus = null }) { Text("Batal", color = KyoraMutedForeground) }
            },
        )
    }
}

/** Satu gelembung pesan Chat Global. */
/**
 * Satu pengumuman di channel Pengumuman.
 *
 * Sengaja **bukan** gelembung kiri/kanan seperti chat biasa: pengumuman itu satu arah, jadi
 * digambar sebagai kartu di tengah layar — seperti pemberitahuan resmi. Nama penulis tetap
 * ditampilkan supaya jelas siapa yang mengumumkan.
 */
@Composable
private fun PengumumanItem(
    pesan: GlobalMessage,
    bolehHapus: Boolean,
    onOpenProfile: () -> Unit,
    onDelete: () -> Unit,
) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(KyoraCard)
                .border(1.dp, KyoraAccent.copy(alpha = 0.30f), RoundedCornerShape(18.dp))
                .padding(horizontal = 15.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(KyoraAccent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        KyoraIcons.Campaign,
                        contentDescription = null,
                        tint = KyoraAccent,
                        modifier = Modifier.size(15.dp),
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    "PENGUMUMAN",
                    color = KyoraAccent,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.6.sp,
                )
            }

            Spacer(Modifier.height(10.dp))
            if (pesan.deleted) {
                Text(
                    "Pengumuman dihapus",
                    color = KyoraMutedForeground,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                )
            } else {
                Text(
                    pesan.body,
                    color = KyoraForeground,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.clip(RoundedCornerShape(50)).clickable { onOpenProfile() }) {
                    UserAvatar(pesan.author.avatarUrl, pesan.author.displayName, size = 20.dp)
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    pesan.author.displayName,
                    color = KyoraMutedForeground,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable { onOpenProfile() },
                )
                if (pesan.author.role.wire == "admin" || pesan.author.isDeveloper) {
                    Spacer(Modifier.width(3.dp))
                    AdminBadge(size = 11.dp)
                }
                if (pesan.createdAt > 0) {
                    Spacer(Modifier.width(7.dp))
                    Text(
                        waktuRingkas(pesan.createdAt),
                        color = KyoraMutedForeground.copy(alpha = 0.75f),
                        fontSize = 9.5.sp,
                    )
                }
                if (bolehHapus) {
                    Spacer(Modifier.width(8.dp))
                    Box(
                        Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .clickable { onDelete() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            com.kyora.app.ui.icons.KyoraIcons.DeleteSweep,
                            contentDescription = "Hapus pengumuman",
                            tint = KyoraRose,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PesanGlobal(
    pesan: GlobalMessage,
    dariAku: Boolean,
    bolehHapus: Boolean,
    onOpenProfile: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = if (dariAku) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom,
    ) {
        if (!dariAku) {
            Box(Modifier.clickable { onOpenProfile() }) {
                UserAvatar(pesan.author.avatarUrl, pesan.author.displayName, size = 30.dp)
            }
            Spacer(Modifier.width(8.dp))
        }

        Column(
            Modifier
                .weight(1f, fill = false)
                .clip(
                    RoundedCornerShape(
                        topStart = 14.dp,
                        topEnd = 14.dp,
                        bottomStart = if (dariAku) 14.dp else 4.dp,
                        bottomEnd = if (dariAku) 4.dp else 14.dp,
                    )
                )
                .background(if (dariAku) KyoraChatAccent.copy(alpha = 0.20f) else KyoraCard)
                .border(
                    1.dp,
                    if (dariAku) KyoraChatAccent.copy(alpha = 0.42f) else KyoraBorder,
                    RoundedCornerShape(
                        topStart = 14.dp,
                        topEnd = 14.dp,
                        bottomStart = if (dariAku) 14.dp else 4.dp,
                        bottomEnd = if (dariAku) 4.dp else 14.dp,
                    ),
                )
                .padding(horizontal = 12.dp, vertical = 9.dp),
        ) {
            if (!dariAku) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        pesan.author.displayName,
                        color = KyoraForeground,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clickable { onOpenProfile() },
                    )
                    if (pesan.author.role.wire == "admin" || pesan.author.isDeveloper) {
                        Spacer(Modifier.width(2.dp))
                        AdminBadge(size = 12.dp)
                    }
                    if (pesan.author.tag.isNotBlank()) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            pesan.author.tag.uppercase(),
                            color = KyoraAccent,
                            fontSize = 7.5.sp,
                            fontWeight = FontWeight.Black,
                        )
                    }
                }
                Spacer(Modifier.height(3.dp))
            }

            if (pesan.deleted) {
                Text(
                    "Pesan dihapus",
                    color = KyoraMutedForeground,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                )
            } else {
                Text(pesan.body, color = KyoraForeground, fontSize = 12.5.sp)
            }

            Spacer(Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(waktuRingkas(pesan.createdAt), color = KyoraMutedForeground, fontSize = 8.5.sp)
                if (bolehHapus) {
                    Spacer(Modifier.width(8.dp))
                    Box(
                        Modifier
                            .size(18.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { onDelete() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            KyoraIcons.DeleteSweep,
                            contentDescription = "Hapus pesan",
                            tint = KyoraMutedForeground,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                }
            }
        }
    }
}
