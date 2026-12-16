package com.kyora.app.ui.screens

import com.kyora.app.ui.components.latarUtama
import android.widget.Toast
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
import com.kyora.app.ui.components.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalContext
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
import com.kyora.app.ui.components.UserAvatar
import com.kyora.app.ui.components.waktuRingkas
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraAccent
import com.kyora.app.ui.theme.KyoraBackground
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraInput
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraRose
import com.kyora.app.ui.theme.kyoraFieldStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import com.kyora.app.data.FriendEntry
import com.kyora.app.data.FriendState
import com.kyora.app.ui.components.KyoraAlertDialog
import com.kyora.app.ui.components.kodeBingkaiUntuk
import com.kyora.app.ui.theme.kacaCair

private const val TAB_CHAT = 0
private const val TAB_TEMAN = 1

/**
 * Chat Manager — daftar percakapan, pencarian orang, dan pintu masuk Chat Global.
 *
 * Bisa dibuka **semua pengguna**, bukan hanya Developer: di sinilah percakapan pribadi
 * (dengan teman) dan room global berkumpul. Ikonnya menggantikan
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
    onOpenProfile: ((String) -> Unit)? = null,
    /** Membuka layar Premium — dipakai baris yang terkunci untuk pengguna tanpa hak Premium. */
    onOpenPremium: () -> Unit = {},
    /**
     * `true` saat layar ini disematkan di dalam popup chat mengambang. Di dalam popup tidak ada
     * fitur Pengaturan (tombol gigi & dialog popup chat dihilangkan) — pengaturannya hanya bisa
     * diubah dari layar Chat Manager penuh.
     */
    dalamPopup: Boolean = false,
) {
    val repo = KyoraApplication.repo
    val context = LocalContext.current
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
    // Chat Clan muncul otomatis di bawah Chat Global bila pengguna sudah bergabung ke clan.
    var clanSaya by remember { mutableStateOf<com.kyora.app.data.ClanMeData?>(null) }
    var bukaChatClan by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(aku?.id) {
        if (aku != null) com.kyora.app.data.ClanApi(repo.cloud).getMyClan().onSuccess { clanSaya = it }
    }
    // Kontak Developer selalu ada di paling atas, meski percakapannya belum pernah dimulai.
    var developer by remember { mutableStateOf(repo.cloud.cacheKontakDeveloper) }
    // Developer/admin melihat semua masukan di percakapan System, bukan sebagai DM.
    val staf = AccountConfig.isOwner(aku?.email) || aku?.isDeveloper == true ||
        aku?.role == UserRole.ADMIN
    var systemUnread by remember { mutableStateOf(0) }

    // Pertemanan (tambah teman, terima/tolak permintaan) ikut dikelola di sini, bukan di layar terpisah.
    val scope = rememberCoroutineScope()
    var tabAktif by remember { mutableStateOf(TAB_CHAT) }
    var dataTeman by remember { mutableStateOf(FriendState()) }
    var sibukTeman by remember { mutableStateOf("") }
    var hapusTarget by remember { mutableStateOf<FriendEntry?>(null) }

    fun aksiTeman(id: String, sukses: String, jalankan: suspend () -> Result<Unit>) {
        if (sibukTeman.isNotBlank()) return
        sibukTeman = id.ifBlank { "aksi" }
        scope.launch {
            jalankan()
                .onSuccess { Toast.makeText(context, sukses, Toast.LENGTH_SHORT).show() }
                .onFailure { Toast.makeText(context, it.message ?: "Aksi pertemanan gagal", Toast.LENGTH_LONG).show() }
            repo.cloud.friendState().onSuccess { dataTeman = it }
            repo.catatPermintaanMasuk(emptyList(), dataTeman.incoming)
            sibukTeman = ""
        }
    }

    val sudahDicek = remember { mutableSetOf<String>() }

    suspend fun muat() {
        if (aku != null) repo.cloud.friendState().onSuccess { dataTeman = it }
        // Permintaan teman yang masuk ikut dicatat ke lonceng beranda (sekali per permintaan).
        repo.catatPermintaanMasuk(emptyList(), dataTeman.incoming)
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

    val dataClan = clanSaya
    if (bukaChatClan && dataClan?.clan != null) {
        ClanChatLayar(data = dataClan, onBack = { bukaChatClan = false }, onOpenProfile = { onOpenProfile?.invoke(it) })
        return
    }

    Column(
        Modifier
            .fillMaxSize()
            // Latar tema, sama seperti layar lain. Sebelumnya layar ini datar.
            .latarUtama(),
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
                                    .background(com.kyora.app.ui.theme.KyoraPrimaryBrush)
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
                        "Cari nama atau ID teman…",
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

        // ------------------------------------------------------------------ tab Chat / Teman ----
        if (kueriCari.isBlank() && aku != null) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ChipTabChat("Chat", null, tabAktif == TAB_CHAT, Modifier.weight(1f)) { tabAktif = TAB_CHAT }
                ChipTabChat("Teman", dataTeman.incoming.size, tabAktif == TAB_TEMAN, Modifier.weight(1f)) { tabAktif = TAB_TEMAN }
            }
            Spacer(Modifier.height(6.dp))
        }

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
                    val teman = u.isFriend || dataTeman.friends.any { it.userId == u.id }
                    val masukDari = dataTeman.incoming.firstOrNull { it.userId == u.id }
                    val keluarKe = dataTeman.outgoing.firstOrNull { it.userId == u.id }
                    val diriSendiri = u.id == aku?.id
                    val aksiBaris: (@Composable () -> Unit)? = if (aku == null || diriSendiri || teman) {
                        null
                    } else if (masukDari != null) {
                        {
                            PilAksi("Terima", KyoraPrimary, Color.White, sibukTeman.isBlank()) {
                                aksiTeman(masukDari.id, "Sekarang kalian berteman") { repo.cloud.decideFriend(masukDari.id, true) }
                            }
                            PilAksi("Tolak", KyoraRose.copy(alpha = 0.14f), KyoraRose, sibukTeman.isBlank()) {
                                aksiTeman(masukDari.id, "Permintaan ditolak") { repo.cloud.decideFriend(masukDari.id, false) }
                            }
                        }
                    } else if (keluarKe != null) {
                        {
                            PilAksi("Batalkan", KyoraMutedForeground.copy(alpha = 0.16f), KyoraForeground, sibukTeman.isBlank()) {
                                aksiTeman(keluarKe.id, "Permintaan dibatalkan") { repo.cloud.cancelFriend(keluarKe.id) }
                            }
                        }
                    } else {
                        {
                            PilAksi("Tambah", KyoraPrimary, Color.White, sibukTeman.isBlank()) {
                                aksiTeman(u.id, "Permintaan teman terkirim") { repo.cloud.requestFriend(u.id) }
                            }
                        }
                    }
                    BarisOrang(
                        aksi = aksiBaris,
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
                        onClick = {
                            if (u.isFriend) onOpenChat(u.id, u.displayName, u.avatarUrl)
                            else if (onOpenProfile != null) onOpenProfile(u.id)
                            else Toast.makeText(context, "Berteman dulu melalui profil sebelum memulai chat.", Toast.LENGTH_SHORT).show()
                        },
                    )
                }
            }
        } else if (tabAktif == TAB_TEMAN && aku != null) {
            // ------------------------------------------------------------- tab Teman ----
            val bebas = sibukTeman.isBlank()
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            ) {
                if (dataTeman.incoming.isNotEmpty()) {
                    item { SectionLabel("Minta Berteman · ${dataTeman.incoming.size}") }
                    items(dataTeman.incoming, key = { "masuk-${it.id}" }) { e ->
                        BarisTeman(
                            entry = e,
                            keterangan = "Mau berteman sama kamu",
                            onClick = { onOpenProfile?.invoke(e.userId) },
                        ) {
                            PilAksi("Terima", KyoraPrimary, Color.White, bebas) {
                                aksiTeman(e.id, "Sekarang kalian berteman") { repo.cloud.decideFriend(e.id, true) }
                            }
                            PilAksi("Tolak", KyoraRose.copy(alpha = 0.14f), KyoraRose, bebas) {
                                aksiTeman(e.id, "Permintaan ditolak") { repo.cloud.decideFriend(e.id, false) }
                            }
                        }
                    }
                    item { Spacer(Modifier.height(14.dp)) }
                }
                if (dataTeman.outgoing.isNotEmpty()) {
                    item { SectionLabel("Menunggu Dijawab · ${dataTeman.outgoing.size}") }
                    items(dataTeman.outgoing, key = { "keluar-${it.id}" }) { e ->
                        BarisTeman(
                            entry = e,
                            keterangan = "Belum dijawab",
                            onClick = { onOpenProfile?.invoke(e.userId) },
                        ) {
                            PilAksi("Batalkan", KyoraMutedForeground.copy(alpha = 0.16f), KyoraForeground, bebas) {
                                aksiTeman(e.id, "Permintaan dibatalkan") { repo.cloud.cancelFriend(e.id) }
                            }
                        }
                    }
                    item { Spacer(Modifier.height(14.dp)) }
                }
                item { SectionLabel("Teman · ${dataTeman.friends.size}") }
                if (dataTeman.friends.isEmpty()) {
                    item {
                        Text(
                            "Belum punya teman. Cari di atas, lalu ketuk Tambah.",
                            color = KyoraMutedForeground,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(vertical = 10.dp),
                        )
                    }
                }
                items(dataTeman.friends, key = { "teman-${it.id}" }) { e ->
                    BarisTeman(
                        entry = e,
                        keterangan = "Ketuk untuk chat",
                        onClick = { onOpenChat(e.userId, e.name, e.avatarUrl) },
                    ) {
                        PilAksi("Hapus", KyoraRose.copy(alpha = 0.14f), KyoraRose, bebas) { hapusTarget = e }
                    }
                }
            }
        } else {
            // ------------------------------------------------------- global + percakapan ----
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            ) {
                if (dataTeman.incoming.isNotEmpty()) {
                    item {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(KyoraPrimary.copy(alpha = 0.14f))
                                .clickable { tabAktif = TAB_TEMAN }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(KyoraIcons.Groups, contentDescription = null, tint = KyoraPrimary, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(
                                "${dataTeman.incoming.size} orang mau berteman sama kamu",
                                color = KyoraForeground,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(KyoraIcons.ChevronRight, contentDescription = null, tint = KyoraMutedForeground, modifier = Modifier.size(15.dp))
                        }
                    }
                }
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
                clanSaya?.clan?.let { clan ->
                    item(key = "chat-clan") { BarisChatClan(clan) { bukaChatClan = true } }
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
                                if (developer!!.isFriend) onOpenChat(developer!!.id, developer!!.displayName, developer!!.avatarUrl)
                                else if (onOpenProfile != null) onOpenProfile(developer!!.id)
                                else Toast.makeText(context, "Berteman dulu melalui profil sebelum memulai chat.", Toast.LENGTH_SHORT).show()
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

    hapusTarget?.let { target ->
        KyoraAlertDialog(
            onDismissRequest = { hapusTarget = null },
            title = { Text("Hapus teman?") },
            text = { Text("${target.name} akan dihapus dari daftar temanmu. Chat pribadi dan permintaan Afinitas hanya tersedia di antara teman.") },
            confirmButton = {
                TextButton(onClick = {
                    hapusTarget = null
                    aksiTeman(target.id, "Pertemanan dihapus") { repo.cloud.removeFriend(target.id) }
                }) { Text("Hapus", color = KyoraRose) }
            },
            dismissButton = { TextButton(onClick = { hapusTarget = null }) { Text("Batal") } },
            bahaya = true,
        )
    }

    if (tampilPengaturan && !dalamPopup) {
        val bolehPremium = repo.punyaAksesPremium()
        val popupAktif = repo.chatPopupAktif
        // Akun tanpa hak Premium melihat [BarisTerkunciPremium] — permukaan kartu normal,
        // gembok emas, pil "PREMIUM", dan ajakan "Buka Premium" di kanan. Dulu baris ini memakai
        // `KyoraCard.copy(alpha = 0.55f)` (alpha menggantikan alpha kaca putih tipis → blok abu-abu
        // pucat) plus sakelar mati yang terlihat rusak.
        val bukaPremium = {
            tampilPengaturan = false
            onOpenPremium()
        }
        com.kyora.app.ui.components.KyoraAlertDialog(
            onDismissRequest = { tampilPengaturan = false },
            title = { Text("Pengaturan Chat") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!bolehPremium) {
                        com.kyora.app.ui.components.BarisTerkunciPremium(
                            judul = "Popup chat kecil",
                            deskripsi = "Popup chat + angka pesan baru.",
                            onClick = bukaPremium,
                        )
                    } else {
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
                                    modifier = Modifier.size(17.dp),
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
                                    "Popup chat + angka pesan baru.",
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
private fun BarisChatClan(clan: com.kyora.app.data.ClanSummary, onClick: () -> Unit) {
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
        EmblemClan(clan.logoUrl, clan.tag, warnaClan(clan.id), 50.dp)
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(clan.name, color = KyoraForeground, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Text("Chat Clan · ${clan.memberCount} anggota", color = KyoraMutedForeground, fontSize = 10.5.sp)
        }
        Icon(KyoraIcons.ChevronRight, contentDescription = null, tint = KyoraMutedForeground, modifier = Modifier.size(15.dp))
    }
}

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
    /** Tombol aksi di sisi kanan (mis. Tambah / Terima / Batalkan), tersusun ke bawah bila lebih dari satu. */
    aksi: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            // Perbaikan #1: kartu percakapan ini memuat foto berbingkai (50dp), jadi latarnya
            // digambar bersudut tanpa memotong isi — bingkai besar tidak terpangkas lagi.
            .background(KyoraCard, RoundedCornerShape(24.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            UserAvatar(
                avatar,
                nama,
                size = 50.dp,
                frameStyle = com.kyora.app.ui.components.kodeBingkaiUntuk(id, frameStyle),
            )
            TitikStatusAvatar(id)
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            // Baris 1: nama + centang biru · baris 2: #id · baris 3: level & badge.
            com.kyora.app.ui.components.NamaBercentang(
                name = nama,
                centang = com.kyora.app.ui.components.warnaCentang(
                    pemilik,
                    if (admin) com.kyora.app.data.UserRole.ADMIN else com.kyora.app.data.UserRole.MEMBER,
                    label, devTagStyle, adminTagStyle, id,
                ),
                fontSize = 14f,
            )
            com.kyora.app.ui.components.BarisBadge(
                publicId = idPublik,
                level = { com.kyora.app.ui.components.LevelChip(id, fontSize = 8f) },
                lencana = {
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
                },
            )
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
        if (aksi != null) {
            Spacer(Modifier.width(8.dp))
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) { aksi() }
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

/** Tab kecil di atas daftar (Chat / Teman); [jumlah] > 0 tampil sebagai angka. */
@Composable
private fun ChipTabChat(label: String, jumlah: Int?, aktif: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier
            .height(40.dp)
            .clip(RoundedCornerShape(50))
            .background(if (aktif) com.kyora.app.ui.theme.KyoraPrimaryBrush else androidx.compose.ui.graphics.SolidColor(KyoraCard))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Text(
            label,
            color = if (aktif) Color.White else KyoraForeground,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
        )
        if (jumlah != null && jumlah > 0) {
            Spacer(Modifier.width(6.dp))
            Text(
                if (jumlah > 99) "99+" else "$jumlah",
                color = if (aktif) KyoraPrimary else Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (aktif) Color.White else com.kyora.app.ui.theme.KyoraAksiIsi)
                    .padding(horizontal = 7.dp, vertical = 2.dp),
            )
        }
    }
}

/** Tombol pil untuk aksi di dalam baris orang. */
@Composable
private fun PilAksi(label: String, latar: Color, teks: Color, enabled: Boolean, onClick: () -> Unit) {
    Text(
        label,
        color = teks,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        softWrap = false,
        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(latar.copy(alpha = if (enabled) latar.alpha else latar.alpha * 0.5f))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    )
}

/** Satu baris teman / permintaan teman, selaras dengan baris percakapan di daftar Chat. */
@Composable
private fun BarisTeman(
    entry: FriendEntry,
    keterangan: String,
    onClick: () -> Unit,
    aksi: @Composable () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .background(KyoraCard, RoundedCornerShape(24.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            UserAvatar(
                entry.avatarUrl,
                entry.name,
                size = 50.dp,
                frameStyle = kodeBingkaiUntuk(entry.userId, entry.avatarFrame.ifBlank { null }),
            )
            TitikStatusAvatar(entry.userId)
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(
                entry.name,
                color = KyoraForeground,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (entry.publicId.isNotBlank()) {
                Spacer(Modifier.height(3.dp))
                com.kyora.app.ui.components.KyoraIdChip(entry.publicId, fontSize = 8f)
            }
            Spacer(Modifier.height(2.dp))
            Text(
                keterangan,
                color = KyoraMutedForeground,
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) { aksi() }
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
