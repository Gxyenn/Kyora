package com.kyora.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.kyora.app.ui.components.kyoraAmbientGlow
import com.kyora.app.KyoraApplication
import com.kyora.app.data.AccountConfig
import com.kyora.app.data.ChatDefaults
import com.kyora.app.data.GlobalMessage
import com.kyora.app.data.ImageUpload
import com.kyora.app.data.InboxItem
import com.kyora.app.data.ringkasPesan
import com.kyora.app.data.UserRole
import com.kyora.app.data.censorImageBody
import com.kyora.app.ui.components.AdminBadge
import com.kyora.app.ui.components.DevBadge
import com.kyora.app.ui.components.DevRoleChip
import com.kyora.app.ui.components.ChatBubble
import com.kyora.app.ui.components.KyoraTopBar
import com.kyora.app.ui.components.Lampiran
import com.kyora.app.ui.components.LampiranPreview
import com.kyora.app.ui.components.UserAvatar
import com.kyora.app.ui.components.kyoraBackdropBrush
import com.kyora.app.ui.components.waktuRingkas
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraAccent
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraChatAccent
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraInput
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraRose
import com.kyora.app.ui.theme.kyoraFieldStyle
import com.kyora.app.ui.theme.latarTema
import com.kyora.app.data.ThemeStore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * **Chat Global** — room bersama semua pengguna.
 *
 * Perilakunya sama dengan chat pribadi, karena keduanya memakai komponen yang sama
 * ([ChatBubble]): pesan sendiri di kanan, lawan di kiri, **geser** untuk membalas, **tekan lama**
 * untuk daftar aksi, kutipan yang bisa diketuk untuk melompat ke pesan aslinya, dan foto yang
 * bisa digeser (dua foto tetap satu pesan).
 *
 * Dua jenis room, dan bedanya dijaga server — bukan hanya disembunyikan di antarmuka:
 *  • **Global Chat** — semua boleh menulis. Jeda antar pesan **10 detik**; khusus foto, setelah
 *    mengirim 2 foto harus menunggu **1 menit**.
 *  • **Pengumuman** — hanya Developer dan admin yang bisa menulis; pengguna lain hanya membaca.
 *    Pesannya digambar sebagai kartu di tengah, karena pengumuman itu satu arah.
 */
@Composable
fun GlobalChatScreen(
    initialRoomId: String?,
    onBack: () -> Unit,
    onOpenProfile: (String) -> Unit,
) {
    val repo = KyoraApplication.repo
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val aku = repo.currentUser
    // Id menurut server: inilah patokan "pesan ini milikku". Kalau hanya memakai salinan lokal,
    // pesan sendiri bisa tampil di sisi kiri ketika salinan itu sudah tidak cocok lagi.
    val akuId = repo.myId

    // Siapa yang boleh menulis di channel Pengumuman: Developer, dan admin yang sudah diangkat.
    val istimewa = AccountConfig.isOwner(aku?.email) || aku?.isDeveloper == true ||
        aku?.role == com.kyora.app.data.UserRole.ADMIN

    // Daftar room langsung dari salinan terakhir (atau room bawaan aplikasi) — tidak pernah
    // kosong dan tidak menampilkan "Memuat room…". Server menyegarkannya di belakang.
    var rooms by remember { mutableStateOf(repo.cloud.cacheDaftarRoom() ?: ChatDefaults.rooms) }
    var roomId by remember {
        mutableStateOf(
            initialRoomId?.takeIf { it.isNotBlank() }
                ?: (rooms.firstOrNull { !it.isAnnouncement }?.id ?: rooms.firstOrNull()?.id.orEmpty()),
        )
    }
    var pesan by remember { mutableStateOf<List<GlobalMessage>>(emptyList()) }
    var draft by remember { mutableStateOf("") }
    var mengirim by remember { mutableStateOf(false) }
    var galat by remember { mutableStateOf<String?>(null) }
    var balas by remember { mutableStateOf<GlobalMessage?>(null) }
    var hapus by remember { mutableStateOf<GlobalMessage?>(null) }
    var lihatPenuh by remember { mutableStateOf<String?>(null) }
    var sorotId by remember { mutableStateOf<String?>(null) }
    // Hitung mundur jeda: pesan (sesuai room) dan foto (setelah kirim 2 foto).
    var cooldown by remember { mutableIntStateOf(0) }
    var fotoCooldown by remember { mutableIntStateOf(0) }

    val lampiran = remember { mutableStateListOf<Lampiran>() }
    // Cocokkan lewat id asli, atau lewat slug selama id asli belum diketahui.
    val room = rooms.firstOrNull { it.id == roomId } ?: rooms.firstOrNull { it.slug == roomId }
    val adaLampiran = lampiran.isNotEmpty()
    val bisaKirim = !mengirim && cooldown <= 0 && (draft.isNotBlank() || adaLampiran)

    suspend fun muatPesan(id: String) {
        if (id.isBlank()) return
        // Selama id yang dipilih masih berupa slug bawaan (room asli dari server belum diketahui),
        // jangan panggil server — cukup tunggu sekejap sampai id aslinya tiba, daripada memunculkan
        // galat yang tidak perlu.
        if (!ChatDefaults.isUuid(id)) return
        // Tampilkan dulu salinan cache bila ada — layar tidak pernah "kosong/memuat" hanya
        // karena data sudah pernah diambil. Setelah itu hasil terbaru menggantikannya.
        if (pesan.isEmpty()) repo.cloud.cachePesanGlobal(id)?.let { pesan = it }
        repo.cloud.globalMessages(id)
            .onSuccess {
                pesan = it
                repo.cloud.simpanCachePesanGlobal(id, it)
            }
            .onFailure { galat = it.message }
    }

    LaunchedEffect(Unit) {
        repo.cloud.globalRooms().onSuccess { daftar ->
            // Gabungkan dengan room bawaan supaya daftar tidak pernah kosong, lalu simpan salinan
            // terakhirnya agar pembukaan berikutnya langsung tampil.
            val gabung = ChatDefaults.gabung(daftar)
            repo.cloud.simpanCacheDaftarRoom(gabung)
            rooms = gabung
            if (roomId.isBlank()) {
                // Bawaannya **room percakapan**, bukan channel Pengumuman: pengumuman itu satu arah
                // dan digambar di tengah, jadi kalau jadi bawaan orang akan mengira chat-nya rusak.
                roomId = gabung.firstOrNull { !it.isAnnouncement }?.id
                    ?: gabung.firstOrNull()?.id.orEmpty()
            } else {
                // Bila room yang dipilih tadi masih memakai slug bawaan, ganti ke id aslinya supaya
                // pesannya bisa dimuat.
                val sekarang = gabung.firstOrNull { it.id == roomId || it.slug == roomId }
                if (sekarang != null && sekarang.id != roomId) roomId = sekarang.id
            }
        }
    }

    // Pastikan id kita sudah sama dengan server sebelum pesan digambar — kalau tidak, arah
    // kiri/kanan bisa salah untuk sesi yang salinannya sudah usang.
    LaunchedEffect(Unit) { repo.sinkronkanIdentitas() }

    // Pesan disegarkan berkala selama layar terbuka, jadi percakapan terasa hidup.
    LaunchedEffect(roomId) {
        if (roomId.isBlank()) return@LaunchedEffect
        muatPesan(roomId)
        repo.cloud.markGlobalRead(roomId)
        repo.refreshUnread()
        while (true) {
            delay(6_000)
            muatPesan(roomId)
            repo.cloud.markGlobalRead(roomId)
        }
    }

    // Selalu turun ke pesan terbaru. Pemuatan pertama memakai scroll langsung (bukan animasi)
    // supaya layar tidak sempat menampilkan pesan paling lama.
    var sudahKeBawah by remember(roomId) { mutableStateOf(false) }
    LaunchedEffect(pesan.size, lampiran.size, roomId) {
        if (pesan.isEmpty()) return@LaunchedEffect
        if (!sudahKeBawah) {
            listState.scrollToItem(pesan.lastIndex)
            sudahKeBawah = true
        } else {
            listState.animateScrollToItem(pesan.lastIndex)
        }
    }

    LaunchedEffect(cooldown) {
        while (cooldown > 0) {
            delay(1_000)
            cooldown -= 1
        }
    }
    LaunchedEffect(fotoCooldown) {
        while (fotoCooldown > 0) {
            delay(1_000)
            fotoCooldown -= 1
        }
    }

    /** Lompat ke pesan yang dibalas, lalu sorot sebentar supaya jelas. */
    fun bukaKutipan(id: String) {
        val posisi = pesan.indexOfFirst { it.id == id }
        if (posisi < 0) {
            galat = "Pesan yang dibalas tidak ada di room ini."
            return
        }
        scope.launch {
            listState.animateScrollToItem(posisi)
            sorotId = id
            delay(1_800)
            if (sorotId == id) sorotId = null
        }
    }

    suspend fun unggahLampiran(): List<String> {
        val url = mutableListOf<String>()
        lampiran.toList().forEach { item ->
            val idx = lampiran.indexOfFirst { it.uri == item.uri }
            ImageUpload.upload(context, item.uri, repo.cloud) { progres ->
                if (idx >= 0) lampiran[idx] = lampiran[idx].copy(progres = progres)
            }.onSuccess { u ->
                url.add(u)
                if (idx >= 0) lampiran[idx] = lampiran[idx].copy(progres = 1f, selesai = true)
            }.onFailure { err ->
                if (idx >= 0) lampiran[idx] = lampiran[idx].copy(error = err.message)
            }
        }
        return url
    }

    fun kirim() {
        if (!bisaKirim) return
        val teks = draft.trim()
        val kutipan = balas
        val akanKirim = lampiran.toList()
        draft = ""
        balas = null
        mengirim = true
        galat = null
        scope.launch {
            val url = unggahLampiran()
            val gagalUnggah = lampiran.any { it.error != null }
            lampiran.removeAll { it.selesai }
            if (gagalUnggah) {
                galat = "Sebagian gambar gagal diunggah. Coba kirim lagi."
                mengirim = false
                return@launch
            }

            // Satu pesan: gambar di baris pertama, keterangan menempel di bawahnya.
            val isi = when {
                url.isNotEmpty() -> {
                    val kepala = InboxItem.ImagesMark + url.joinToString("|")
                    if (teks.isNotBlank()) "$kepala\n$teks" else kepala
                }
                else -> teks
            }
            if (isi.isBlank()) {
                mengirim = false
                return@launch
            }

            repo.cloud.sendGlobalMessage(roomId, isi, kutipan?.id)
                .onSuccess {
                    // Jeda dihitung dari room ini; khusus foto, 2 foto memicu jeda 1 menit.
                    cooldown = room?.slowSeconds ?: 10
                    if (url.size >= 2) fotoCooldown = 60
                    if (url.isNotEmpty()) lampiran.clear()
                    muatPesan(roomId)
                }
                .onFailure { galat = it.message }
            mengirim = false
        }
    }

    // Pemilih gambar: maksimal 2, dan ukurannya dibatasi sebelum diunggah.
    val pilihGambar = rememberLauncherForActivityResult(
        ActivityResultContracts.GetMultipleContents(),
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        val sisaSlot = (ImageUpload.MAKS_GAMBAR - lampiran.size).coerceAtLeast(0)
        if (sisaSlot == 0) {
            galat = "Maksimal ${ImageUpload.MAKS_GAMBAR} gambar dalam satu pesan."
            return@rememberLauncherForActivityResult
        }
        uris.take(sisaSlot).forEach { uri ->
            val ukuran = ImageUpload.sizeOf(context, uri)
            if (ukuran > ImageUpload.MAKS_BYTE) {
                val mb = ImageUpload.MAKS_BYTE / (1024 * 1024)
                galat = "Ada gambar yang lebih besar dari $mb MB, jadi tidak dilampirkan."
            } else {
                lampiran.add(Lampiran(uri = uri, ukuran = ukuran))
            }
        }
        if (uris.size > sisaSlot) {
            galat = "Hanya ${ImageUpload.MAKS_GAMBAR} gambar pertama yang dilampirkan."
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            // Latar percakapan: hitam pekat + animasi tema yang dipilih pengguna.
            .kyoraAmbientGlow(),
    ) {
        KyoraTopBar(
            title = room?.name ?: "Chat Global",
            subtitle = when {
                room == null -> "Memuat room…"
                room.isAnnouncement -> "Channel Pengumuman — dilihat semua pengguna"
                else -> "Jeda ${room.slowSeconds}s per pesan · foto ${60}s setelah 2 foto"
            },
            onBack = onBack,
        )

        // Pemilih room (kalau ada lebih dari satu).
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
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (aktif) KyoraChatAccent.copy(alpha = 0.20f) else com.kyora.app.ui.theme.KacaIsi)
                            .border(
                                1.dp,
                                if (aktif) KyoraChatAccent.copy(alpha = 0.55f) else com.kyora.app.ui.theme.KacaGaris,
                                RoundedCornerShape(11.dp),
                            )
                            .clickable {
                                if (r.id != roomId) {
                                    roomId = r.id
                                    balas = null
                                    lampiran.clear()
                                    cooldown = 0
                                }
                            }
                            .padding(horizontal = 13.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            if (r.isAnnouncement) KyoraIcons.Campaign else KyoraIcons.ChatBubble,
                            contentDescription = null,
                            tint = if (aktif) KyoraChatAccent else KyoraMutedForeground,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            r.name,
                            color = if (aktif) KyoraChatAccent else KyoraMutedForeground,
                            fontSize = 11.sp,
                            fontWeight = if (aktif) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1,
                        )
                        if (r.unread > 0) {
                            Spacer(Modifier.width(6.dp))
                            Box(
                                Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(KyoraRose)
                                    .padding(horizontal = 5.dp, vertical = 1.dp),
                            ) {
                                Text(
                                    if (r.unread > 9) "9+" else "${r.unread}",
                                    color = Color.White,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Black,
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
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
                val dariAku = m.userId.isNotBlank() && m.userId == akuId
                // Hanya pesan sendiri yang bisa dihapus — Developer sekalipun tidak bisa
                // menghapus obrolan orang lain (kesepakatan privasi, server juga menolak).
                val bolehHapus = !m.deleted && dariAku

                if (room?.isAnnouncement == true) {
                    // Pengumuman = satu arah, jadi digambar sebagai kartu di tengah — bukan
                    // gelembung kiri/kanan seperti percakapan biasa.
                    PengumumanItem(
                        pesan = m,
                        bolehHapus = bolehHapus,
                        onOpenProfile = { if (m.userId.isNotBlank()) onOpenProfile(m.userId) },
                        onDelete = { hapus = m },
                    )
                } else {
                    val indeksPesan = pesan.indexOf(m)
                    val sebelum = pesan.getOrNull(indeksPesan - 1)
                    val kutipan = m.replyId.takeIf { it.isNotBlank() }
                        ?.let { rid -> pesan.firstOrNull { it.id == rid } }
                    ChatBubble(
                        pesanId = m.id,
                        authorId = m.userId,
                        authorName = m.author.displayName,
                        authorAvatar = m.author.avatarUrl,
                        authorRole = m.author.role,
                        authorTag = m.author.tag,
                        authorIsDeveloper = m.author.isDeveloper,
                        authorIsOwner = m.author.isOwner,
                        authorDevTagStyle = m.author.devTagStyle,
                        authorAdminTagStyle = m.author.adminTagStyle,
                        authorFrameStyle = m.author.avatarFrame,
                        tema = ThemeStore.aktif.value,
                        images = if (m.deleted) emptyList() else m.images,
                        caption = if (m.deleted) "" else m.caption,
                        deleted = m.deleted,
                        createdAt = m.createdAt,
                        dariAku = dariAku,
                        tampilkanIdentitas = sebelum?.userId != m.userId,
                        replyId = if (m.deleted) "" else m.replyId,
                        replyPreview = kutipan?.let { cuplikanGlobal(it) } ?: "Pesan",
                        replyIsFoto = kutipan?.images?.isNotEmpty() == true,
                        tersorot = sorotId == m.id,
                        onReply = { balas = m },
                        onOpenImage = { url -> lihatPenuh = url },
                        onOpenAuthor = { if (m.userId.isNotBlank()) onOpenProfile(m.userId) },
                        onOpenQuoted = { id -> bukaKutipan(id) },
                        onDelete = if (bolehHapus) ({ hapus = m }) else null,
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

        /* -------------------------------------------------------------------- kolom tulis ---- */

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
                        .background(com.kyora.app.ui.theme.KacaBrush)
                        .border(1.dp, com.kyora.app.ui.theme.KacaGarisBrush, RoundedCornerShape(13.dp))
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
                return@Column
            }

            // Lampiran menunggu dikirim.
            if (adaLampiran) {
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    lampiran.forEach { item ->
                        LampiranPreview(item = item, onRemove = { lampiran.remove(item) })
                    }
                }
            }

            // Kutipan pesan yang dibalas.
            balas?.let { target ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(KyoraChatAccent.copy(alpha = 0.10f))
                        .border(1.dp, KyoraChatAccent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                        .padding(start = 10.dp, end = 4.dp, top = 7.dp, bottom = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .width(3.dp)
                            .height(28.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(KyoraChatAccent),
                    )
                    Spacer(Modifier.width(9.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Membalas ${target.author.displayName}",
                            color = KyoraChatAccent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // Kalau yang dibalas foto, tampilkan ikonnya — bukan gambarnya.
                            if (target.images.isNotEmpty()) {
                                Icon(
                                    KyoraIcons.BrokenImage,
                                    contentDescription = null,
                                    tint = KyoraChatAccent,
                                    modifier = Modifier.size(12.dp),
                                )
                                Spacer(Modifier.width(5.dp))
                            }
                            Text(
                                cuplikanGlobal(target),
                                color = KyoraMutedForeground,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Box(
                        Modifier
                            .size(26.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { balas = null },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            KyoraIcons.Close,
                            contentDescription = "Batalkan balasan",
                            tint = KyoraMutedForeground,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.Bottom) {
                // Lampirkan gambar. Dinonaktifkan selama jeda foto berjalan.
                Box(
                    Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(if (fotoCooldown > 0) KyoraCard else KyoraInput)
                        .border(1.dp, com.kyora.app.ui.theme.KacaGarisBrush, RoundedCornerShape(15.dp))
                        .clickable(enabled = fotoCooldown <= 0) { pilihGambar.launch("image/*") },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        KyoraIcons.Plus,
                        contentDescription = "Lampirkan gambar",
                        tint = if (fotoCooldown > 0) KyoraMutedForeground else KyoraForeground,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(Modifier.width(8.dp))

                Row(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(KyoraInput)
                        .border(1.dp, com.kyora.app.ui.theme.KacaGarisBrush, RoundedCornerShape(16.dp))
                        .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Box(Modifier.weight(1f).padding(vertical = 11.dp)) {
                        if (draft.isBlank()) {
                            Text(
                                when {
                                    cooldown > 0 -> "Tunggu ${cooldown}s…"
                                    room?.isAnnouncement == true -> "Tulis pengumuman…"
                                    else -> "Tulis pesan…"
                                },
                                color = KyoraMutedForeground,
                                fontSize = 13.sp,
                            )
                        }
                        BasicTextField(
                            value = draft,
                            onValueChange = { if (it.length <= 1000) draft = it },
                            textStyle = kyoraFieldStyle(KyoraForeground, 13.sp),
                            cursorBrush = SolidColor(KyoraChatAccent),
                            maxLines = 5,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Box(
                        Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (bisaKirim) KyoraChatAccent else com.kyora.app.ui.theme.KacaIsi)
                            .border(1.dp, if (bisaKirim) KyoraChatAccent else com.kyora.app.ui.theme.KacaGaris, RoundedCornerShape(12.dp))
                            .clickable(enabled = bisaKirim) { kirim() },
                        contentAlignment = Alignment.Center,
                    ) {
                        // Saat room sedang jeda, sisa waktunya tampil di tombol kirim supaya
                        // jelas berapa detik lagi harus menunggu.
                        if (cooldown > 0) {
                            Text(
                                "$cooldown",
                                color = KyoraMutedForeground,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                            )
                        } else {
                            Icon(
                                KyoraIcons.Send,
                                contentDescription = "Kirim",
                                tint = if (bisaKirim) Color.White else KyoraMutedForeground,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    }
                }
            }

            // Keterangan batas & jeda, singkat saja supaya tidak menutupi percakapan.
            Spacer(Modifier.height(6.dp))
            Text(
                when {
                    fotoCooldown > 0 -> "Setelah kirim 2 foto, tunggu ${fotoCooldown}s sebelum kirim foto lagi."
                    cooldown > 0 -> "Jeda room ini ${room?.slowSeconds ?: 10}s — tunggu $cooldown detik lagi."
                    else -> "Maks ${ImageUpload.MAKS_GAMBAR} gambar — diperkecil otomatis saat dikirim"
                },
                color = KyoraMutedForeground.copy(alpha = 0.85f),
                fontSize = 9.5.sp,
            )
        }
    }

    // Tampilan penuh gambar.
    lihatPenuh?.let { url ->
        Dialog(
            onDismissRequest = { lihatPenuh = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.94f))
                    .clickable { lihatPenuh = null },
                contentAlignment = Alignment.Center,
            ) {
                AsyncImage(
                    model = url,
                    contentDescription = "Gambar",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                        .clip(RoundedCornerShape(16.dp)),
                )
            }
        }
    }

    // Konfirmasi hapus pesan.
    hapus?.let { target ->
        AlertDialog(
            onDismissRequest = { hapus = null },
            containerColor = com.kyora.app.ui.theme.KacaDialog,
            shape = RoundedCornerShape(28.dp),
            title = { Text("Hapus pesan ini?", color = KyoraForeground, fontSize = 15.sp, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Pesannya hilang untuk semua orang di room ini. Balasan yang menunjuk ke pesan ini " +
                        "tetap ada, tetapi isinya tidak ditampilkan lagi.",
                    color = KyoraMutedForeground,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val id = target.id
                    hapus = null
                    scope.launch {
                        repo.cloud.deleteGlobalMessage(id)
                            .onSuccess { muatPesan(roomId) }
                            .onFailure { galat = it.message }
                    }
                }) { Text("Hapus", color = KyoraRose, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { hapus = null }) {
                    Text("Batal", color = KyoraMutedForeground)
                }
            },
        )
    }
}

/** Cuplikan ringkas sebuah pesan global, untuk kutipan balasan dan daftar. */
private fun cuplikanGlobal(m: GlobalMessage): String = when {
    m.deleted -> "Pesan dihapus"
    m.images.size > 1 -> "${m.images.size} foto" + if (m.caption.isNotBlank()) " · ${m.caption.take(60)}" else ""
    m.images.size == 1 -> "Foto" + if (m.caption.isNotBlank()) " · ${m.caption.take(60)}" else ""
    else -> ringkasPesan(m.body)
}

/**
 * Satu pengumuman di channel Pengumuman.
 *
 * Sengaja **bukan** gelembung kiri/kanan: pengumuman itu satu arah, jadi digambar sebagai kartu
 * di tengah layar — seperti pemberitahuan resmi. Nama pengumum tetap ditampilkan supaya jelas
 * siapa yang mengumumkan.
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
                .background(com.kyora.app.ui.theme.KacaBrush)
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
                // Isi pengumuman TIDAK boleh memakai `body` mentah: untuk pesan bergambar, `body`
                // berisi penanda + URL unggahan. Kalau tidak ada keterangan, teksnya dikosongkan
                // saja — gambarnya sudah berbicara sendiri.
                val isi = pesan.caption.ifBlank {
                    if (pesan.images.isNotEmpty()) "" else censorImageBody(pesan.body)
                }
                if (isi.isNotBlank()) {
                    Text(
                        isi,
                        color = KyoraForeground,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        textAlign = TextAlign.Center,
                    )
                }
                if (pesan.images.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    AsyncImage(
                        model = pesan.images.first(),
                        contentDescription = "Lampiran pengumuman",
                        modifier = Modifier
                            .heightIn(max = 220.dp)
                            .clip(RoundedCornerShape(12.dp)),
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.clickable { onOpenProfile() }) {
                    UserAvatar(
                        pesan.author.avatarUrl,
                        pesan.author.displayName,
                        size = 20.dp,
                        frameStyle = pesan.author.avatarFrame.ifBlank { null },
                    )
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    pesan.author.displayName,
                    color = KyoraMutedForeground,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable { onOpenProfile() },
                )
                if (pesan.author.isOwner) {
                    Spacer(Modifier.width(3.dp))
                    DevBadge(size = 11.dp)
                    Spacer(Modifier.width(5.dp))
                    DevRoleChip(fontSize = 7f, gaya = pesan.author.devTagStyle, denganLencana = false)
                } else if (pesan.author.role == UserRole.ADMIN) {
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
                            KyoraIcons.DeleteSweep,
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
