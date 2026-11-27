package com.kyora.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.KyoraApplication
import com.kyora.app.data.AccountConfig
import com.kyora.app.data.UserRole
import com.kyora.app.data.AppUser
import com.kyora.app.data.ChatDefaults
import com.kyora.app.data.ChatPartner
import com.kyora.app.data.ringkasPesan
import com.kyora.app.data.GlobalRoom
import com.kyora.app.ui.components.KyoraTopBar
import com.kyora.app.ui.components.LencanaPeran
import com.kyora.app.ui.components.UserAvatar
import com.kyora.app.ui.components.waktuRingkas
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraAccent
import com.kyora.app.ui.theme.KyoraBackground
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraGold
import com.kyora.app.ui.theme.KyoraInput
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraRose
import com.kyora.app.ui.theme.kyoraFieldStyle
import kotlinx.coroutines.delay
import com.kyora.app.ui.theme.kacaCair

/**
 * Chat Manager — daftar percakapan, pencarian orang, dan pintu masuk Chat Global.
 *
 * Bisa dibuka **semua pengguna**, bukan hanya Developer: di sinilah percakapan pribadi
 * (dengan siapa pun, termasuk dengan Developer) dan room global berkumpul. Ikonnya menggantikan
 * ikon "Tentang aplikasi" di beranda, karena chat jauh lebih sering dibuka daripada info aplikasi.
 *
 * Susunannya dari atas ke bawah:
 *  1. **Kolom pencarian** — cari orang dengan nama, username, atau id. Hasil muncul di tempat
 *     daftar percakapan, jadi layar tidak pernah menumpuk dua daftar sekaligus.
 *  2. **Chat Global** — room yang dikelola Developer; angka kecil menandakan pesan yang belum
 *     dibaca.
 *  3. **Percakapan** — riwayat pesan pribadi, terbaru di atas.
 */
@Composable
fun ChatManagerScreen(
    onBack: () -> Unit,
    onOpenChat: (peerId: String, peerName: String, peerAvatar: String?) -> Unit,
    onOpenGlobal: (roomId: String?) -> Unit,
    /** Membuka formulir masukan — dipakai entri tetap "Feedback User" di daftar. */
    onOpenFeedback: () -> Unit,
    /** Membuka percakapan **System** (daftar masukan) — khusus Developer/admin. */
    onOpenSystem: () -> Unit = {},
) {
    val repo = KyoraApplication.repo
    val aku = repo.currentUser

    // Mulai dari salinan terakhir supaya layar ini tidak menampilkan keadaan memuat setiap kali
    // dibuka kembali dari beranda. Server tetap disegarkan di belakang.
    var threads by remember { mutableStateOf(repo.cloud.cacheDaftarChat() ?: emptyList()) }
    // Room langsung dari salinan terakhir atau room bawaan aplikasi — daftar tidak pernah kosong
    // dan tidak menampilkan keadaan memuat; server menyegarkannya di belakang.
    var rooms by remember { mutableStateOf(repo.cloud.cacheDaftarRoom() ?: ChatDefaults.rooms) }
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<AppUser>>(emptyList()) }
    var sibuk by remember { mutableStateOf(threads.isEmpty()) }
    var galat by remember { mutableStateOf<String?>(null) }
    // Kontak Developer selalu ada di paling atas, meski percakapannya belum pernah dimulai.
    var developer by remember { mutableStateOf<AppUser?>(null) }
    // Developer/admin melihat semua masukan di percakapan System, bukan sebagai DM.
    val staf = AccountConfig.isOwner(aku?.email) || aku?.isDeveloper == true ||
        aku?.role == UserRole.ADMIN
    var systemUnread by remember { mutableStateOf(0) }

    suspend fun muat() {
        // Room bawaan selalu ada, jadi keadaan "memuat" hanya bergantung pada daftar percakapan.
        sibuk = threads.isEmpty()
        galat = null
        repo.cloud.chatThreads()
            .onSuccess { daftar ->
                // Di sisi staf, masukan dipindah ke System supaya daftar percakapan tetap bersih.
                threads = if (staf) daftar.filterNot { it.isFeedback } else daftar
            }
            .onFailure { galat = it.message }
        if (staf) {
            repo.cloud.systemFeedback().onSuccess { systemUnread = it.count { item -> !item.isRead } }
        }
        repo.cloud.globalRooms()
            .onSuccess {
                val gabung = ChatDefaults.gabung(it)
                repo.cloud.simpanCacheDaftarRoom(gabung)
                rooms = gabung
            }
        // Developer dicari lewat email pemilik yang sudah tertanam di konfigurasi akun — tidak
        // perlu endpoint khusus, dan hasilnya tetap disaring server.
        val emailDev = AccountConfig.OWNER_EMAILS.firstOrNull()
        if (emailDev != null && developer == null) {
            repo.cloud.searchPeople(emailDev).onSuccess { developer = it.firstOrNull() }
        }
        sibuk = false
    }

    LaunchedEffect(aku?.id) { muat() }

    // Pencarian ditunda sebentar (300 ms) supaya tidak ada satu permintaan per ketukan tombol.
    LaunchedEffect(query) {
        val q = query.trim()
        if (q.isBlank()) {
            results = emptyList()
            return@LaunchedEffect
        }
        delay(300)
        repo.cloud.searchPeople(q).onSuccess { results = it }
    }

    Column(
        Modifier
            .fillMaxSize()
            // Latar tema, sama seperti layar lain. Sebelumnya layar ini datar.
            .background(KyoraBackground),
    ) {
        KyoraTopBar(
            title = "Chat",
            subtitle = "Percakapan pribadi & Chat Global",
            onBack = onBack,
        )

        // ---------------------------------------------------------------- kolom pencarian ----
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(KyoraInput)
                .border(1.dp, com.kyora.app.ui.theme.KacaGarisBrush, RoundedCornerShape(14.dp))
                .padding(horizontal = 13.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                KyoraIcons.Search,
                contentDescription = null,
                tint = KyoraMutedForeground,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f)) {
                if (query.isBlank()) {
                    Text(
                        "Cari nama, username, atau id pengguna…",
                        color = KyoraMutedForeground,
                        fontSize = 12.sp,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    textStyle = kyoraFieldStyle(KyoraForeground, 12.5.sp),
                    cursorBrush = SolidColor(KyoraPrimary),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (query.isNotBlank()) {
                Box(
                    Modifier
                        .size(22.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable { query = "" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(KyoraIcons.Close, contentDescription = "Hapus pencarian", tint = KyoraMutedForeground, modifier = Modifier.size(14.dp))
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        if (query.isNotBlank()) {
            // ------------------------------------------------------------- hasil pencarian ----
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            ) {
                item { SectionLabel(if (results.isEmpty()) "Tidak ada yang cocok" else "Hasil pencarian") }
                items(results, key = { it.id }) { u ->
                    BarisOrang(
                        id = u.id,
                        nama = u.displayName,
                        avatar = u.avatarUrl,
                        unggulan = u.isDeveloper,
                        label = u.tag.ifBlank { if (u.role.wire == "admin") "ADMIN" else "" },
                        admin = u.role.wire == "admin",
                        pesan = if (u.publicId.isNotBlank()) "ID ${u.publicId}" else null,
                        frameStyle = u.avatarFrame.ifBlank { null },
                        pemilik = u.isOwner,
                        devTagStyle = u.devTagStyle,
                        adminTagStyle = u.adminTagStyle,
                        onClick = { onOpenChat(u.id, u.displayName, u.avatarUrl) },
                    )
                }
            }
        } else {
            // ------------------------------------------------------- global + percakapan ----
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            ) {
                if (staf) {
                    item { SectionLabel("System") }
                    item {
                        BarisSystem(
                            unread = systemUnread,
                            onClick = onOpenSystem,
                        )
                    }
                    item { Spacer(Modifier.height(14.dp)) }
                }

                item { SectionLabel("Chat Global") }
                if (rooms.isEmpty()) {
                    item {
                        Text(
                            "Belum ada room. Developer dapat membuatnya dari panel.",
                            color = KyoraMutedForeground,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(vertical = 6.dp),
                        )
                    }
                }
                items(rooms, key = { it.id }) { room ->
                    BarisRoom(room = room, onClick = { onOpenGlobal(room.id) })
                }

                item { Spacer(Modifier.height(14.dp)) }

                item { SectionLabel("Percakapan") }

                val sudahAdaDev = threads.any { it.id == developer?.id }
                if (developer != null && !sudahAdaDev) {
                    item {
                        BarisOrang(
                            id = developer!!.id,
                            nama = developer!!.displayName,
                            avatar = developer!!.avatarUrl,
                            unggulan = true,
                            label = "DEVELOPER",
                            admin = true,
                            frameStyle = developer!!.avatarFrame.ifBlank { null },
                            pemilik = true,
                            devTagStyle = developer!!.devTagStyle,
                            adminTagStyle = developer!!.adminTagStyle,
                            onClick = {
                                onOpenChat(developer!!.id, developer!!.displayName, developer!!.avatarUrl)
                            },
                        )
                    }
                }

                if (threads.isEmpty() && developer == null) {
                    item {
                        Text(
                            if (sibuk) "Memuat percakapan…" else "Belum ada percakapan. Cari seseorang di atas untuk memulai.",
                            color = KyoraMutedForeground,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(vertical = 10.dp),
                        )
                    }
                }

                items(threads, key = { it.id }) { t ->
                    if (t.isFeedback) {
                        // Feedback: tampilkan khusus dengan style sistem
                        FeedbackRow(
                            nama = t.displayName,
                            avatar = t.avatarUrl,
                            pesan = ringkasPesan(t.last),
                            waktu = waktuRingkas(t.lastAt),
                            unread = t.unread,
                            onClick = { onOpenChat(t.id, t.displayName, t.avatarUrl) },
                        )
                    } else {
                        BarisOrang(
                            id = t.id,
                            nama = t.displayName,
                            avatar = t.avatarUrl,
                            unggulan = t.isAdmin,
                            label = t.tag.ifBlank { if (t.isAdmin) "ADMIN" else "" },
                            admin = t.isAdmin,
                            frameStyle = t.avatarFrame.ifBlank { null },
                            pemilik = t.isOwner,
                            devTagStyle = t.devTagStyle,
                            adminTagStyle = t.adminTagStyle,
                            // Pesan bergambar **tidak pernah** menampilkan URL-nya di daftar —
                            // cukup penanda "Foto" (atau jumlahnya). URL mentah di daftar percakapan
                            // bukan hanya jelek, tetapi juga membocorkan alamat penyimpanan.
                            pesan = ringkasPesan(t.last),
                            waktu = waktuRingkas(t.lastAt),
                            unread = t.unread,
                            onClick = { onOpenChat(t.id, t.displayName, t.avatarUrl) },
                        )
                    }
                }

                galat?.let {
                    item {
                        Text(
                            it,
                            color = KyoraRose,
                            fontSize = 10.5.sp,
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                    }
                }
            }
        }

        Spacer(Modifier.windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars)))
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text.uppercase(),
        color = KyoraMutedForeground,
        fontSize = 9.5.sp,
        fontWeight = FontWeight.Black,
        letterSpacing = 0.8.sp,
        modifier = Modifier.padding(top = 10.dp, bottom = 8.dp),
    )
}

/** Satu baris orang: avatar, nama (dengan centang admin), label, dan cuplikan pesan terakhir. */
/** Baris tetap **System** di Chat Manager — pintu masuk daftar masukan pengguna. */
@Composable
private fun BarisSystem(unread: Int, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(com.kyora.app.ui.theme.KacaBrush)
            .border(1.dp, KyoraPrimary.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(50))
                .background(KyoraPrimary.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                KyoraIcons.Campaign,
                contentDescription = null,
                tint = KyoraPrimary,
                modifier = Modifier.size(19.dp),
            )
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "System",
                    color = KyoraForeground,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    "FEEDBACK",
                    color = KyoraPrimary,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(KyoraPrimary.copy(alpha = 0.14f))
                        .padding(horizontal = 6.dp, vertical = 1.dp),
                )
            }
            Text(
                "Daftar masukan pengguna",
                color = KyoraMutedForeground,
                fontSize = 10.5.sp,
            )
        }
        if (unread > 0) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(com.kyora.app.ui.theme.KyoraPrimaryBrush)
                    .padding(horizontal = 7.dp, vertical = 2.dp),
            ) {
                Text(
                    if (unread > 99) "99+" else unread.toString(),
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Spacer(Modifier.width(6.dp))
        Icon(
            KyoraIcons.ChevronRight,
            contentDescription = null,
            tint = KyoraMutedForeground,
            modifier = Modifier.size(15.dp),
        )
    }
}

@Composable
private fun BarisOrang(
    id: String,
    nama: String,
    avatar: String?,
    unggulan: Boolean,
    label: String,
    admin: Boolean,
    pesan: String? = null,
    waktu: String = "",
    unread: Int = 0,
    frameStyle: String? = null,
    pemilik: Boolean = false,
    devTagStyle: String = "",
    adminTagStyle: String = "",
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(com.kyora.app.ui.theme.KacaBrush)
            .border(
                1.dp,
                if (unggulan) KyoraAccent.copy(alpha = 0.30f) else com.kyora.app.ui.theme.KacaGaris,
                RoundedCornerShape(14.dp),
            )
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        UserAvatar(avatar, nama, size = 40.dp, frameStyle = frameStyle)
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    nama,
                    color = KyoraForeground,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Spacer(Modifier.width(5.dp))
                LencanaPeran(
                    isOwner = pemilik,
                    role = if (admin) com.kyora.app.data.UserRole.ADMIN else com.kyora.app.data.UserRole.MEMBER,
                    tag = label,
                    devTagStyle = devTagStyle,
                    adminTagStyle = adminTagStyle,
                    fontSize = 7.5f,
                )
            }
            if (pesan != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    pesan,
                    color = KyoraMutedForeground,
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (waktu.isNotBlank()) {
            Text(waktu, color = KyoraMutedForeground, fontSize = 9.5.sp)
        }
        if (unread > 0) {
            Spacer(Modifier.width(7.dp))
            Box(
                Modifier
                    .size(19.dp)
                    .clip(RoundedCornerShape(50))
                    .background(KyoraRose),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (unread > 9) "9+" else "$unread",
                    color = androidx.compose.ui.graphics.Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

/** Baris khusus untuk Feedback (masukan sistem) — beda style dengan chat biasa. */
@Composable
private fun FeedbackRow(
    nama: String,
    avatar: String?,
    pesan: String?,
    waktu: String,
    unread: Int,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(KyoraPrimary.copy(alpha = 0.1f))
            .border(1.dp, KyoraPrimary.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Ikon feedback (bukan avatar user)
        Box(
            Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(KyoraPrimary.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                KyoraIcons.Forum,
                contentDescription = null,
                tint = KyoraPrimary,
                modifier = Modifier.size(19.dp),
            )
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    nama,
                    color = KyoraForeground,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    "MASUKAN",
                    color = KyoraPrimary,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(KyoraPrimary.copy(alpha = 0.14f))
                        .padding(horizontal = 5.dp, vertical = 1.dp),
                )
            }
            if (pesan != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    pesan,
                    color = KyoraMutedForeground,
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (waktu.isNotBlank()) {
            Text(waktu, color = KyoraMutedForeground, fontSize = 9.5.sp)
        }
        if (unread > 0) {
            Spacer(Modifier.width(7.dp))
            Box(
                Modifier
                    .size(19.dp)
                    .clip(RoundedCornerShape(50))
                    .background(KyoraRose),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (unread > 9) "9+" else "$unread",
                    color = androidx.compose.ui.graphics.Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

/** Satu baris room Chat Global. */
@Composable
private fun BarisRoom(room: GlobalRoom, onClick: () -> Unit) {
    val ikon = if (room.isAnnouncement) KyoraIcons.Campaign else KyoraIcons.ChatBubble
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .kacaCair(RoundedCornerShape(14.dp), elevasi = 14.dp)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    if (room.isAnnouncement) KyoraAccent.copy(alpha = 0.16f)
                    else KyoraPrimary.copy(alpha = 0.16f)
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                ikon,
                contentDescription = null,
                tint = if (room.isAnnouncement) KyoraAccent else KyoraPrimary,
                modifier = Modifier.size(19.dp),
            )
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    room.name,
                    color = KyoraForeground,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (room.isAnnouncement) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (room.isAnnouncement) "PENGUMUMAN" else "GLOBAL CHAT",
                        color = KyoraAccent,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(KyoraAccent.copy(alpha = 0.14f))
                            .padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                }
            }
            if (room.description.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    room.description,
                    color = KyoraMutedForeground,
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (room.unread > 0) {
            Box(
                Modifier
                    .size(19.dp)
                    .clip(RoundedCornerShape(50))
                    .background(KyoraRose),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (room.unread > 9) "9+" else "${room.unread}",
                    color = androidx.compose.ui.graphics.Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
