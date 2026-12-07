package com.kyora.app.ui.screens

import com.kyora.app.ui.components.latarGelembung
import com.kyora.app.data.ProfilLencana
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.lifecycle.Lifecycle
import com.kyora.app.push.ChatAktif
import com.kyora.app.ui.components.ChatTopBar
import com.kyora.app.ui.components.TitikStatusAvatar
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.kyora.app.ui.components.AdminBadge
import com.kyora.app.ui.components.KyoraTopBar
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
    /**
     * `true` saat layar ini disematkan di dalam popup chat mengambang. Di dalam popup tidak ada
     * fitur Pengaturan (tombol gigi & dialog popup chat dihilangkan) — pengaturannya hanya bisa
     * diubah dari layar Chat Manager penuh.
     */
    dalamPopup: Boolean = false,
) {
    val repo = KyoraApplication.repo
    val aku = repo.currentUser

    // Mulai dari salinan terakhir supaya layar ini tidak menampilkan keadaan memuat setiap kali
    // dibuka kembali dari beranda. Server tetap disegarkan di belakang.
    var threads by remember { mutableStateOf(repo.cloud.cacheDaftarChat() ?: emptyList()) }
    // Room langsung dari salinan terakhir atau room bawaan aplikasi — daftar tidak pernah kosong
    // dan tidak menampilkan keadaan memuat; server menyegarkannya di belakang.
    var rooms by remember { mutableStateOf(repo.cloud.cacheDaftarRoom() ?: ChatDefaults.rooms) }
    // `query` = isi kolom; `kueriCari` = kata yang sudah dikirim (Enter/tombol cari).
    // Pencarian hanya berjalan setelah pengguna menekan Enter, jadi mengetik "1" tidak lagi
    // memunculkan SEMUA pengguna yang namanya mengandung "1" di tengah pengetikan.
    var query by remember { mutableStateOf("") }
    var kueriCari by remember { mutableStateOf("") }
    var mencari by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<AppUser>>(emptyList()) }
    var sibuk by remember { mutableStateOf(threads.isEmpty()) }
    var galat by remember { mutableStateOf<String?>(null) }
    var tampilPengaturan by remember { mutableStateOf(false) }
    // Kontak Developer selalu ada di paling atas, meski percakapannya belum pernah dimulai.
    var developer by remember { mutableStateOf(repo.cloud.cacheKontakDeveloper) }
    // Developer/admin melihat semua masukan di percakapan System, bukan sebagai DM.
    val staf = AccountConfig.isOwner(aku?.email) || aku?.isDeveloper == true ||
        aku?.role == UserRole.ADMIN
    var systemUnread by remember { mutableStateOf(0) }

    val sudahDicek = remember { mutableSetOf<String>() }

    suspend fun muat() {
        repo.cloud.chatThreads()
            .onSuccess { daftar ->
                galat = null
                // Masukan tidak pernah tampil sebagai percakapan, termasuk bagi pengirimnya.
                // Developer/admin membacanya di System.
                threads = daftar.filterNot { it.isFeedback }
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
            repo.cloud.searchPeople(emailDev).onSuccess {
                developer = it.firstOrNull()
                repo.cloud.cacheKontakDeveloper = developer
            }
        }
        sibuk = false
        // Lengkapi bingkai & lencana lawan bicara yang belum diketahui (sekali per orang).
        (threads.map { it.id } + listOfNotNull(developer?.id))
            .filter { ProfilLencana[it]?.bingkai.isNullOrBlank() && it !in sudahDicek }
            .take(30)
            .forEach { id -> repo.chatPeer(id).onSuccess { sudahDicek.add(id) } }
    }

    // Daftar disegarkan selama layar terbuka (dan seketika saat ada push), jadi pesan baru
    // muncul tanpa keluar-masuk layar.
    val siklusHidup = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(aku?.id, ChatAktif.sinyal) {
        muat()
        while (true) {
            delay(5_000)
            if (siklusHidup.currentState.isAtLeast(Lifecycle.State.RESUMED)) muat()
        }
    }

    // Pencarian hanya dijalankan saat Enter ditekan (atau ikon cari diketuk) — bukan tiap
    // ketukan. Dengan begitu pencarian id/username menampilkan yang benar-benar cocok, bukan
    // seluruh daftar yang kebetulan mengandung potongan huruf.
    LaunchedEffect(kueriCari) {
        val q = kueriCari.trim()
        if (q.isBlank()) {
            results = emptyList()
            mencari = false
            return@LaunchedEffect
        }
        mencari = true
        repo.cloud.searchPeople(q)
            .onSuccess { results = it }
            .onFailure { galat = it.message }
        mencari = false
    }
    val papanKetik = LocalSoftwareKeyboardController.current
    fun cariSekarang() {
        kueriCari = query.trim()
        papanKetik?.hide()
    }

    Column(
        Modifier
            .fillMaxSize()
            // Latar tema, sama seperti layar lain. Sebelumnya layar ini datar.
            .background(com.kyora.app.ui.components.LatarKyora)
            .latarGelembung(),
    ) {
        ChatTopBar(
            judul = "Chat",
            onBack = onBack,
            aksi = {
                // Di dalam popup chat, fitur Pengaturan sengaja tidak ditampilkan.
                if (!dalamPopup) {
                    Box {
                        com.kyora.app.ui.components.ChatIconButton(
                            ikon = KyoraIcons.Settings,
                            keterangan = "Pengaturan chat",
                            onClick = { tampilPengaturan = true },
                            ukuran = 36.dp,
                        )
                        if (repo.chatPopupAktif) {
                            Box(
                                Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(2.dp)
                                    .size(8.dp)
                                    .clip(androidx.compose.foundation.shape.CircleShape)
                                    .background(KyoraPrimary)
                                    .border(1.5.dp, KyoraCard, androidx.compose.foundation.shape.CircleShape),
                            )
                        }
                    }
                }
            },
        )
        Spacer(Modifier.height(12.dp))

        // ---------------------------------------------------------------- kolom pencarian ----
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(50))
                .background(KyoraInput)
                .padding(horizontal = 18.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                KyoraIcons.Search,
                contentDescription = "Cari",
                tint = KyoraPrimary,
                modifier = Modifier
                    .size(24.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable { cariSekarang() }
                    .padding(3.dp),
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
                    onValueChange = {
                        query = it
                        if (it.isBlank()) {
                            kueriCari = ""
                            results = emptyList()
                        }
                    },
                    textStyle = kyoraFieldStyle(KyoraForeground, 12.5.sp),
                    cursorBrush = SolidColor(KyoraPrimary),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { cariSekarang() }),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (query.isNotBlank()) {
                Box(
                    Modifier
                        .size(22.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable { query = ""; kueriCari = ""; results = emptyList() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(KyoraIcons.Close, contentDescription = "Hapus pencarian", tint = KyoraMutedForeground, modifier = Modifier.size(14.dp))
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        if (kueriCari.isNotBlank()) {
            // ------------------------------------------------------------- hasil pencarian ----
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            ) {
                item {
                    SectionLabel(
                        when {
                            mencari -> "Mencari…"
                            results.isEmpty() -> "Tidak ada yang cocok untuk \"$kueriCari\""
                            else -> "Hasil pencarian"
                        },
                    )
                }
                items(results, key = { it.id }) { u ->
                    BarisOrang(
                        id = u.id,
                        nama = u.displayName,
                        avatar = u.avatarUrl,
                        unggulan = u.isDeveloper,
                        pemilik = u.isOwner || com.kyora.app.data.AccountConfig.isOwner(u.email),
                        devTagStyle = u.devTagStyle,
                        adminTagStyle = u.adminTagStyle,
                        label = u.tag,
                        admin = u.role.wire == "admin",
                        idPublik = u.publicId,
                        pesan = if (u.publicId.isNotBlank()) "ID ${u.publicId}" else null,
                        frameStyle = u.avatarFrame.ifBlank { null },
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
                            label = "",
                            pemilik = true,
                            devTagStyle = developer!!.devTagStyle,
                            admin = true,
                            idPublik = developer!!.publicId,
                            frameStyle = developer!!.avatarFrame.ifBlank { null },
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
                    BarisOrang(
                        id = t.id,
                        nama = t.displayName,
                        avatar = t.avatarUrl,
                        unggulan = t.isAdmin,
                        label = t.tag,
                        pemilik = com.kyora.app.data.AccountConfig.isOwner(t.email),
                        devTagStyle = t.devTagStyle,
                        adminTagStyle = t.adminTagStyle,
                        admin = t.isAdmin,
                        idPublik = t.publicId,
                        frameStyle = t.avatarFrame.ifBlank { null },
                        // Pesan bergambar **tidak pernah** menampilkan URL-nya di daftar —
                        // cukup penanda "Foto" (atau jumlahnya). URL mentah di daftar percakapan
                        // bukan hanya jelek, tetapi juga membocorkan alamat penyimpanan.
                        pesan = ringkasPesan(t.last),
                        waktu = waktuRingkas(t.lastAt),
                        unread = t.unread,
                        onClick = { onOpenChat(t.id, t.displayName, t.avatarUrl) },
                    )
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

    if (tampilPengaturan && !dalamPopup) {
        val popupAktif = repo.chatPopupAktif
        com.kyora.app.ui.components.KyoraAlertDialog(
            onDismissRequest = { tampilPengaturan = false },
            title = { Text("Pengaturan Chat") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(KyoraCard)
                            .clickable { repo.chatPopupAktif = !popupAktif }
                            .padding(horizontal = 13.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(KyoraPrimary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                KyoraIcons.ChatBubble,
                                contentDescription = null,
                                tint = KyoraPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                "Popup chat kecil",
                                color = KyoraForeground,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "Muncul di dalam app saat di luar layar chat, dengan titik & angka pesan baru (Global, Pribadi, Pengumuman).",
                                color = KyoraMutedForeground,
                                fontSize = 11.sp,
                                lineHeight = 15.sp,
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Switch(
                            checked = popupAktif,
                            onCheckedChange = { repo.chatPopupAktif = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = KyoraPrimary,
                                uncheckedThumbColor = KyoraMutedForeground,
                                uncheckedTrackColor = KyoraBorder,
                            ),
                        )
                    }
                    // Ikon popup bisa disembunyikan (tekan lama ikonnya); di sini ia bisa dimunculkan lagi.
                    if (popupAktif) {
                        val ikonTampil = !repo.chatIkonDisembunyikan
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(KyoraCard)
                                .clickable { repo.chatIkonDisembunyikan = ikonTampil }
                                .padding(horizontal = 13.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "Tampilkan ikon popup",
                                    color = KyoraForeground,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    "Matikan untuk menyembunyikan ikon. Tab kecil di tepi layar tetap ada untuk memunculkannya lagi.",
                                    color = KyoraMutedForeground,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp,
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Switch(
                                checked = ikonTampil,
                                onCheckedChange = { repo.chatIkonDisembunyikan = !it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = KyoraPrimary,
                                    uncheckedThumbColor = KyoraMutedForeground,
                                    uncheckedTrackColor = KyoraBorder,
                                ),
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { tampilPengaturan = false }) {
                    Text("Selesai", color = Color.White)
                }
            },
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        color = KyoraForeground,
        fontSize = 14.sp,
        fontWeight = FontWeight.ExtraBold,
        modifier = Modifier.padding(start = 4.dp, top = 10.dp, bottom = 6.dp),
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
            .clip(RoundedCornerShape(24.dp))
            .background(KyoraCard)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(18.dp))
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
                    fontSize = 14.sp,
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

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun BarisOrang(
    id: String,
    nama: String,
    avatar: String?,
    unggulan: Boolean,
    label: String,
    admin: Boolean,
    idPublik: String = "",
    pesan: String? = null,
    waktu: String = "",
    unread: Int = 0,
    pemilik: Boolean = false,
    devTagStyle: String = "",
    adminTagStyle: String = "",
    frameStyle: String? = null,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(KyoraCard)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            UserAvatar(
                avatar,
                nama,
                size = 50.dp,
                frameStyle = ProfilLencana[id]?.bingkai?.ifBlank { null } ?: frameStyle,
            )
            TitikStatusAvatar(id)
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(
                nama,
                color = KyoraForeground,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            androidx.compose.foundation.layout.FlowRow(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (idPublik.isNotBlank()) {
                    com.kyora.app.ui.components.KyoraIdChip(idPublik, fontSize = 8f)
                }
                com.kyora.app.ui.components.LevelChip(id, fontSize = 8f)
                com.kyora.app.ui.components.LencanaPeran(
                    isOwner = pemilik,
                    role = if (admin) com.kyora.app.data.UserRole.ADMIN
                    else com.kyora.app.data.UserRole.MEMBER,
                    tag = label,
                    devTagStyle = devTagStyle,
                    adminTagStyle = adminTagStyle,
                    fontSize = 7f,
                    userId = id,
                    jarakAwal = 0.dp,
                )
            }
            if (pesan != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    pesan,
                    color = KyoraMutedForeground,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (waktu.isNotBlank() || unread > 0) {
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                if (waktu.isNotBlank()) {
                    Text(
                        waktu,
                        color = if (unread > 0) KyoraPrimary else KyoraMutedForeground,
                        fontSize = 10.sp,
                    )
                }
                if (unread > 0) {
                    Spacer(Modifier.height(5.dp))
                    LencanaBelumDibaca(unread)
                }
            }
        }
    }
}

/** Angka pesan yang belum dibaca. */
@Composable
private fun LencanaBelumDibaca(jumlah: Int) {
    Box(
        Modifier
            .size(22.dp)
            .clip(RoundedCornerShape(50))
            .background(com.kyora.app.ui.theme.KyoraPrimaryBrush),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            if (jumlah > 9) "9+" else "$jumlah",
            color = Color.White,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
        )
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
            .clip(RoundedCornerShape(24.dp))
            .background(KyoraCard)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(com.kyora.app.ui.theme.KyoraPrimaryBrush),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                ikon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(23.dp),
            )
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    room.name,
                    color = KyoraForeground,
                    fontSize = 14.sp,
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
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (room.unread > 0) {
            Spacer(Modifier.width(8.dp))
            LencanaBelumDibaca(room.unread)
        }
    }
}
