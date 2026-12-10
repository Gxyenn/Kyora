package com.kyora.app.ui.screens

import com.kyora.app.ui.components.latarGelembung
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.runtime.DisposableEffect
import com.kyora.app.ui.theme.KyoraBackground
import com.kyora.app.ui.components.ulangiUnggah
import com.kyora.app.ui.components.UnggahOtomatis
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import com.kyora.app.push.ChatAktif
import com.kyora.app.ui.components.gradienChat
import com.kyora.app.ui.components.ChatKolomTulis
import com.kyora.app.ui.components.ChatBalasBar
import com.kyora.app.ui.components.ChatKosong
import com.kyora.app.ui.components.ChatIconButton
import com.kyora.app.ui.components.ChatTopBar
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import com.kyora.app.ui.components.insetChatBawah
import com.kyora.app.ui.components.ukurKolomTulis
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
import androidx.compose.runtime.derivedStateOf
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
import com.kyora.app.data.kunciBandingPesan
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
import com.kyora.app.ui.theme.kacaCair

/**
 * **Chat Global** — room bersama semua pengguna.
 *
 * Perilakunya sama dengan chat pribadi, karena keduanya memakai komponen yang sama
 * ([ChatBubble]): pesan sendiri di kanan, lawan di kiri, **geser** untuk membalas, **tekan lama**
 * untuk daftar aksi, kutipan yang bisa diketuk untuk melompat ke pesan aslinya, dan foto yang
 * bisa digeser (dua foto tetap satu pesan).
 *
 * Dua jenis room, dan bedanya dijaga server — bukan hanya disembunyikan di antarmuka:
 *  • **Global Chat** — semua boleh menulis. Jeda antar pesan **5 detik**; khusus foto, setelah
 *    mengirim 2 foto harus menunggu **1 menit**.
 *  • **Pengumuman** — hanya Developer dan admin yang bisa menulis; pengguna lain hanya membaca.
 *    Pesannya digambar sebagai kartu di tengah, karena pengumuman itu satu arah.
 */
@Composable
fun GlobalChatScreen(
    initialRoomId: String?,
    onBack: () -> Unit,
    onOpenProfile: (String) -> Unit,
    /**
     * Perbaikan #4 — pesan yang harus dilihat begitu layar terbuka.
     *
     * Diisi saat layar ini dibuka dari notifikasi "pesanmu dibalas": pesan itu digulirkan ke
     * tengah layar dan berdenyut sebentar, jadi pengguna tidak perlu mencari sendiri.
     */
    initialFocusId: String? = null,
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

    // Developer **Utama** (pemilik aplikasi): satu-satunya yang boleh menghapus pesan orang
    // lain dan membersihkan seluruh room. Aturannya dijaga server, UI hanya mengikuti.
    val akuOwner = AccountConfig.isOwner(aku?.email)

    // Daftar room langsung dari salinan terakhir (atau room bawaan aplikasi) — tidak pernah
    // kosong dan tidak menampilkan "Memuat room…". Server menyegarkannya di belakang.
    var rooms by remember { mutableStateOf(repo.cloud.cacheDaftarRoom() ?: ChatDefaults.rooms) }
    var roomId by remember {
        mutableStateOf(
            initialRoomId?.takeIf { it.isNotBlank() }
                ?: (rooms.firstOrNull { !it.isAnnouncement }?.id ?: rooms.firstOrNull()?.id.orEmpty()),
        )
    }
    // Salinan cache room awal langsung tampil sejak bingkai pertama.
    var pesan by remember { mutableStateOf(repo.cloud.cachePesanGlobal(roomId).orEmpty()) }
    var draft by remember { mutableStateOf("") }
    var mengirim by remember { mutableStateOf(false) }
    var galat by remember { mutableStateOf<String?>(null) }
    // Pesan yang sedang dikirim / belum muncul dari server, supaya tidak "menghilang".
    val tertunda = remember { mutableListOf<Pair<GlobalMessage, Set<String>>>() }
    // Nomor pemuatan: jawaban lama yang datang terlambat tidak boleh menimpa yang lebih baru.
    val urutan = remember { IntArray(2) }
    var balas by remember { mutableStateOf<GlobalMessage?>(null) }
    var hapus by remember { mutableStateOf<GlobalMessage?>(null) }
    // Konfirmasi pembersihan seluruh room — hanya muncul untuk Developer Utama.
    var bersihkanRoom by remember { mutableStateOf(false) }
    var lihatPenuh by remember { mutableStateOf<String?>(null) }
    val panelStiker = com.kyora.app.ui.components.rememberPanelStiker()
    // Pesan yang sedang diubah; selama terisi, tombol kirim menyimpan perubahan.
    var edit by remember { mutableStateOf<GlobalMessage?>(null) }
    var sorotId by remember { mutableStateOf<String?>(null) }
    // Hitung mundur jeda: pesan (sesuai room) dan foto (setelah kirim 2 foto).
    var cooldown by remember { mutableIntStateOf(0) }
    var fotoCooldown by remember { mutableIntStateOf(0) }

    /**
     * Batas jumlah pesan yang dimuat di layar: **50 pesan terbaru**.
     * Salinan cache lama bisa lebih banyak dari itu (versi sebelumnya memuat 60), jadi semua
     * sumber (cache maupun server) dipotong ke batas ini sebelum dipasang ke daftar.
     */
    fun batasi(daftar: List<GlobalMessage>): List<GlobalMessage> =
        if (daftar.size <= 50) daftar else daftar.takeLast(50)

    val lampiran = remember { mutableStateListOf<Lampiran>() }
    // Cocokkan lewat id asli, atau lewat slug selama id asli belum diketahui.
    val room = rooms.firstOrNull { it.id == roomId } ?: rooms.firstOrNull { it.slug == roomId }
    val adaLampiran = lampiran.isNotEmpty()
    UnggahOtomatis(lampiran, repo.cloud)
    val semuaTerunggah = lampiran.all { it.url != null }
    val bisaKirim = if (edit != null) !mengirim && draft.isNotBlank()
    else !mengirim && cooldown <= 0 && semuaTerunggah && (draft.isNotBlank() || adaLampiran)

    suspend fun muatPesan(id: String, sampai: String? = null) {
        if (id.isBlank()) return
        // Selama id yang dipilih masih berupa slug bawaan (room asli dari server belum diketahui),
        // jangan panggil server — cukup tunggu sekejap sampai id aslinya tiba, daripada memunculkan
        // galat yang tidak perlu.
        if (!ChatDefaults.isUuid(id)) return
        // Tampilkan dulu salinan cache bila ada — layar tidak pernah "kosong/memuat" hanya
        // karena data sudah pernah diambil. Setelah itu hasil terbaru menggantikannya.
        if (pesan.isEmpty()) pesan = batasi(repo.cloud.cachePesanGlobal(id).orEmpty())
        val nomor = ++urutan[0]
        repo.cloud.globalMessages(id, sampai = sampai)
            .onSuccess { daftar ->
                // Room sudah diganti, atau ada jawaban yang lebih baru: abaikan.
                if (id != roomId || nomor < urutan[1]) return@onSuccess
                urutan[1] = nomor
                val terpakai = mutableSetOf<String>()
                tertunda.removeAll { (lokal, idLama) ->
                    // Yang tak kunjung cocok setelah 45 detik dibuang, supaya tidak menempel selamanya.
                    if (System.currentTimeMillis() - lokal.createdAt > 45_000) return@removeAll true
                    val cocok = daftar.firstOrNull {
                        lokal.roomId == id && it.userId == lokal.userId && it.id !in idLama &&
                            it.id !in terpakai &&
                            kunciBandingPesan(it.body) == kunciBandingPesan(lokal.body)
                    }
                    cocok?.let { terpakai.add(it.id) }
                    cocok != null
                }
                pesan = batasi(daftar + tertunda.map { it.first }.filter { it.roomId == id })
                repo.cloud.simpanCachePesanGlobal(id, pesan)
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
    val siklusHidup = LocalLifecycleOwner.current.lifecycle

    // Selama room ini di depan, balasan di dalamnya tidak perlu dinotifikasikan.
    DisposableEffect(roomId, siklusHidup) {
        val pengamat = LifecycleEventObserver { _, kejadian ->
            if (kejadian == Lifecycle.Event.ON_RESUME) ChatAktif.room = roomId
            if (kejadian == Lifecycle.Event.ON_PAUSE) ChatAktif.room = ""
        }
        siklusHidup.addObserver(pengamat)
        onDispose {
            siklusHidup.removeObserver(pengamat)
            ChatAktif.room = ""
        }
    }

    LaunchedEffect(roomId) {
        if (roomId.isBlank()) return@LaunchedEffect
        pesan = batasi(repo.cloud.cachePesanGlobal(roomId).orEmpty())
        muatPesan(roomId)
        repo.cloud.markGlobalRead(roomId)
        repo.refreshUnread()
        while (true) {
            delay(3_500)
            if (siklusHidup.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                muatPesan(roomId)
                repo.cloud.markGlobalRead(roomId)
            }
        }
    }
    // Push pengumuman: langsung muat ulang.
    LaunchedEffect(ChatAktif.sinyal) { muatPesan(roomId) }

    // Selalu turun ke pesan terbaru. Pemuatan pertama memakai scroll langsung (bukan animasi)
    // supaya layar tidak sempat menampilkan pesan paling lama. Setelah itu, pengguna yang sedang
    // membaca pesan lama tidak ditarik turun.
    var sudahKeBawah by remember(roomId) { mutableStateOf(false) }
    // Perbaikan #4: selama lompatan ke pesan tujuan berlangsung, auto-scroll ditekan dulu.
    // Tanpa ini, "selalu turun ke pesan terbaru" akan langsung menarik layar kembali ke bawah.
    var janganAutoTurun by remember(roomId) { mutableStateOf(initialFocusId != null) }
    LaunchedEffect(pesan.lastOrNull()?.id, lampiran.size, roomId) {
        if (pesan.isEmpty() || janganAutoTurun) return@LaunchedEffect
        val info = listState.layoutInfo
        val dekatBawah = (info.visibleItemsInfo.lastOrNull()?.index ?: 0) >= info.totalItemsCount - 4
        if (!sudahKeBawah) {
            listState.scrollToItem(pesan.lastIndex)
            sudahKeBawah = true
        } else if (dekatBawah || pesan.last().userId == akuId) {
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

    var sorotToken by remember { mutableIntStateOf(0) }

    /** Lompat ke pesan yang dibalas, lalu sorot sebentar supaya jelas. */
    fun bukaKutipan(id: String) {
        val posisi = pesan.indexOfFirst { it.id == id }
        if (posisi < 0) {
            galat = "Pesan yang dibalas tidak ada di room ini."
            return
        }
        scope.launch {
            val offset = -(listState.layoutInfo.viewportSize.height / 4)
            listState.animateScrollToItem(posisi, offset)
            val token = ++sorotToken
            sorotId = null
            delay(16)
            sorotId = id
            delay(2_600)
            if (sorotToken == token) sorotId = null
        }
    }

    // Perbaikan #4 — datang dari notifikasi: lompat ke pesan yang dibalas.
    // Kalau pesannya belum ada di jendela yang termuat, muat ulang sampai pesan itu ikut.
    var fokusSelesai by remember(initialFocusId) { mutableStateOf(false) }
    LaunchedEffect(initialFocusId, pesan) {
        val target = initialFocusId ?: return@LaunchedEffect
        if (fokusSelesai || pesan.isEmpty()) return@LaunchedEffect
        if (pesan.none { it.id == target }) {
            muatPesan(roomId, sampai = target)
            return@LaunchedEffect
        }
        fokusSelesai = true
        bukaKutipan(target)
        // Beri waktu gulir + denyut sorotan selesai sebelum auto-scroll diizinkan lagi.
        delay(4_000)
        janganAutoTurun = false
    }

    fun simpanEdit(target: GlobalMessage) {
        val teks = draft.trim()
        mengirim = true
        galat = null
        scope.launch {
            repo.cloud.editGlobalMessage(target.id, teks)
                .onSuccess {
                    edit = null
                    draft = ""
                    muatPesan(roomId)
                }
                .onFailure { galat = it.message }
            mengirim = false
        }
    }

    fun kirim(stiker: String? = null) {
        if (stiker == null) {
            if (!bisaKirim) return
            edit?.let { simpanEdit(it); return }
        } else if (mengirim || cooldown > 0) {
            return
        }
        // Stiker dikirim sendiri: draf teks dan lampiran yang belum terkirim tidak disentuh.
        val teks = if (stiker == null) draft.trim() else ""
        val kutipan = balas
        val akanKirim = if (stiker == null) lampiran.toList() else emptyList()
        val url = akanKirim.mapNotNull { it.url }
        if (stiker == null) draft = ""
        balas = null
        mengirim = true
        galat = null
        scope.launch {
            // Satu pesan: gambar di baris pertama, keterangan menempel di bawahnya.
            val isi = when {
                stiker != null -> InboxItem.StickerMark + stiker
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

            // Langsung tampil, sebelum server selesai menjawab.
            val tujuan = roomId
            val lokal = GlobalMessage(
                id = "lokal-${System.nanoTime()}",
                roomId = tujuan,
                userId = akuId,
                body = isi,
                replyId = kutipan?.id.orEmpty(),
                replyPreview = kutipan?.let { cuplikanGlobal(it) }.orEmpty(),
                replyIsFoto = kutipan?.images?.isNotEmpty() == true,
                createdAt = System.currentTimeMillis(),
                author = com.kyora.app.data.CommentAuthor(
                    id = akuId,
                    name = aku?.displayName.orEmpty(),
                    avatarUrl = aku?.avatarUrl,
                    avatarFrame = aku?.avatarFrame.orEmpty(),
                ),
            )
            val item = lokal to pesan.map { it.id }.toSet()
            tertunda.add(item)
            pesan = batasi(pesan + lokal)

            repo.cloud.sendGlobalMessage(tujuan, isi, kutipan?.id)
                .onSuccess {
                    // Jeda dihitung dari room ini; khusus foto, 2 foto memicu jeda 1 menit.
                    cooldown = if (room?.isAnnouncement == true) room.slowSeconds else JEDA_CHAT_DETIK
                    if (url.size >= 2) fotoCooldown = 60
                    lampiran.removeAll(akanKirim)
                    muatPesan(roomId)
                }
                .onFailure {
                    tertunda.remove(item)
                    pesan = pesan.filterNot { m -> m.id == lokal.id }
                    galat = it.message
                    if (draft.isBlank()) draft = teks
                    balas = kutipan
                }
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
        uris.distinct().filter { u -> lampiran.none { it.uri == u } }.take(sisaSlot).forEach { uri ->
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
            .background(com.kyora.app.ui.components.LatarKyora)
            .latarGelembung(),
    ) {
        run {
            ChatTopBar(
                judul = room?.name ?: "Chat Global",
                subjudul = when {
                    room == null -> "Memuat room…"
                    room.isAnnouncement -> "Channel pengumuman"
                    else -> "Obrolan bersama"
                },
                onBack = onBack,
                bisaSembunyi = true,
                avatar = {
                    Box(
                        Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(50))
                            .background(gradienChat()),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            if (room?.isAnnouncement == true) KyoraIcons.Campaign else KyoraIcons.Groups,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                },
                aksi = {
                    if (akuOwner && room != null && pesan.any { !it.deleted }) {
                        Box(
                            Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(KyoraRose.copy(alpha = 0.14f))
                                .clickable { bersihkanRoom = true },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                KyoraIcons.DeleteSweep,
                                contentDescription = "Hapus semua pesan room ini",
                                tint = KyoraRose,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                },
            )
        }

        // Pemilih room (kalau ada lebih dari satu).
        if (rooms.size > 1) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 2.dp)
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                rooms.forEach { r ->
                    val aktif = r.id == roomId
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .then(
                                if (aktif) Modifier.background(gradienChat())
                                else Modifier.background(KyoraCard),
                            )
                            .clickable {
                                if (r.id != roomId) {
                                    roomId = r.id
                                    balas = null
                                    if (edit != null) draft = ""
                                    edit = null
                                    panelStiker.tutup()
                                    lampiran.clear()
                                    cooldown = 0
                                }
                            }
                            .padding(horizontal = 15.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            if (r.isAnnouncement) KyoraIcons.Campaign else KyoraIcons.ChatBubble,
                            contentDescription = null,
                            tint = if (aktif) Color.White else KyoraMutedForeground,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            r.name,
                            color = if (aktif) Color.White else KyoraMutedForeground,
                            fontSize = 12.sp,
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

        val diBawah by remember(pesan.size) {
            derivedStateOf {
                if (pesan.isEmpty()) true
                else {
                    val info = listState.layoutInfo
                    val terakhir = info.visibleItemsInfo.lastOrNull()?.index ?: 0
                    terakhir >= info.totalItemsCount - 2
                }
            }
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (pesan.isEmpty()) {
                    item {
                        ChatKosong(
                            if (room?.isAnnouncement == true) "Belum ada pengumuman" else "Belum ada pesan",
                            if (room?.isAnnouncement == true) "Kabar terbaru akan muncul di sini."
                            else "Jadilah yang pertama menyapa.",
                        )
                    }
                }

                items(pesan, key = { it.stableKey }) { m ->
                    val dariAku = m.userId.isNotBlank() && m.userId == akuId
                    // Pesan sendiri selalu bisa dihapus. Pesan **orang lain** hanya bisa dihapus
                    // Developer Utama (moderasi) — server menegakkan aturan yang sama, jadi APK lama
                    // atau APK yang diubah tidak bisa melewatinya.
                    val bolehHapus = !m.deleted && (dariAku || akuOwner)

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
                            authorName = if (dariAku && aku != null) aku.displayName else m.author.displayName,
                            authorAvatar = if (dariAku && aku != null) aku.avatarUrl else m.author.avatarUrl,
                            authorRole = if (dariAku && aku != null) aku.role else m.author.role,
                            authorTag = if (dariAku && aku != null) aku.tag else m.author.tag,
                            authorIsDeveloper = if (dariAku && aku != null) aku.isDeveloper else m.author.isDeveloper,
                            authorIsOwner = if (dariAku && aku != null) akuOwner else m.author.isOwner,
                            authorDevTagStyle = if (dariAku && aku != null) aku.devTagStyle else m.author.devTagStyle,
                            authorAdminTagStyle = if (dariAku && aku != null) aku.adminTagStyle else m.author.adminTagStyle,
                            authorFrameStyle = if (dariAku && aku != null) aku.avatarFrame else m.author.avatarFrame,
                            authorPublicId = if (dariAku && aku != null) aku.publicId else m.author.publicId,
                            tema = ThemeStore.aktif.value,
                            sticker = m.sticker,
                            edited = m.edited,
                            onEdit = if (dariAku && !m.id.startsWith("lokal-") && m.caption.isNotBlank() && !m.deleted) {
                                {
                                    edit = m
                                    balas = null
                                    panelStiker.tutup()
                                    draft = m.caption
                                }
                            } else null,
                            images = if (m.deleted) emptyList() else m.images,
                            caption = if (m.deleted) "" else m.caption,
                            deleted = m.deleted,
                            createdAt = m.createdAt,
                            dariAku = dariAku,
                            tampilkanIdentitas = sebelum?.userId != m.userId,
                            replyId = if (m.deleted) "" else m.replyId,
                            replyPreview = kutipan?.let { cuplikanGlobal(it) } ?: m.replyPreview.ifBlank { "Pesan" },
                            replyIsFoto = (kutipan?.images?.isNotEmpty() == true) || (kutipan == null && m.replyIsFoto),
                            tersorot = sorotId == m.id,
                            sorotToken = sorotToken,
                            onReply = {
                            if (!m.id.startsWith("lokal-")) {
                                if (edit != null) {
                                    edit = null
                                    draft = ""
                                }
                                balas = m
                            }
                        },
                            onOpenImage = { url -> lihatPenuh = url },
                            onOpenAuthor = { if (m.userId.isNotBlank()) onOpenProfile(m.userId) },
                            onOpenQuoted = { id -> bukaKutipan(id) },
                            onDelete = if (bolehHapus && !m.id.startsWith("lokal-")) ({ hapus = m }) else null,
                        )
                    }
                }
            }

            com.kyora.app.ui.components.ChatScrollBottomButton(
                visible = pesan.isNotEmpty() && !diBawah,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 14.dp, bottom = 10.dp),
                onClick = {
                    scope.launch {
                        if (pesan.isNotEmpty()) listState.animateScrollToItem(pesan.lastIndex)
                    }
                },
            )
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
                .insetChatBawah(panelStiker.terbuka)
                .ukurKolomTulis()
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            if (room?.isAnnouncement == true && !istimewa) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .kacaCair(RoundedCornerShape(13.dp), elevasi = 14.dp)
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

            com.kyora.app.ui.components.ChatDock {
            // Lampiran menunggu dikirim.
            if (adaLampiran) {
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    lampiran.forEach { item ->
                        LampiranPreview(
                            item = item,
                            onRemove = { lampiran.remove(item) },
                            onUlang = { ulangiUnggah(lampiran, item) },
                            onCrop = { com.kyora.app.ui.components.gantiLampiran(lampiran, item, it) },
                        )
                    }
                }
            }

            edit?.let { target ->
                ChatBalasBar(
                    nama = "",
                    judul = "Mengedit pesan",
                    cuplikan = target.caption,
                    adaFoto = false,
                    onBatal = {
                        edit = null
                        draft = ""
                    },
                )
            }

            // Kutipan pesan yang dibalas.
            balas?.let { target ->
                ChatBalasBar(
                    nama = target.author.displayName,
                    cuplikan = cuplikanGlobal(target),
                    adaFoto = target.images.isNotEmpty(),
                    onBatal = { balas = null },
                )
            }

            ChatKolomTulis(
                nilai = draft,
                onUbah = { if (it.length <= 1000) draft = it },
                petunjuk = when {
                    cooldown > 0 -> "Tunggu ${cooldown}s…"
                    !semuaTerunggah -> "Mengunggah foto…"
                    room?.isAnnouncement == true -> "Tulis pengumuman…"
                    else -> "Tulis pesan…"
                },
                // Lampiran dinonaktifkan selama jeda foto berjalan.
                bisaLampir = edit == null && fotoCooldown <= 0,
                onLampir = { pilihGambar.launch("image/*") },
                bisaKirim = bisaKirim,
                mengirim = mengirim,
                jeda = if (edit != null) 0 else cooldown,
                onKirim = { kirim() },
                onStiker = if (edit == null && room?.isAnnouncement != true) panelStiker.alih else null,
                fokus = panelStiker.fokus,
                onFokusTeks = panelStiker.keKeyboard,
            )
            // Panel stiker duduk di bawah kolom tulis, menggantikan keyboard.
            if (panelStiker.terbuka && edit == null && room?.isAnnouncement != true) {
                com.kyora.app.ui.components.StikerPanel(panelStiker.tinggi) { url -> kirim(url) }
            }
            }

            // Keterangan hanya muncul saat relevan, supaya tidak menutupi percakapan.
            val keterangan = when {
                fotoCooldown > 0 -> "Setelah kirim 2 foto, tunggu ${fotoCooldown}s sebelum kirim foto lagi."
                cooldown > 0 -> "Jeda room ini ${JEDA_CHAT_DETIK}s — tunggu $cooldown detik lagi."
                adaLampiran -> if (semuaTerunggah) "Foto siap dikirim" else "Tunggu sampai foto selesai diunggah"
                else -> null
            }
            if (keterangan != null && !panelStiker.terbuka) {
                Text(
                    keterangan,
                    color = KyoraMutedForeground,
                    fontSize = 10.sp,
                    modifier = Modifier.padding(top = 6.dp, start = 8.dp),
                )
            }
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
        com.kyora.app.ui.components.KyoraAlertDialog(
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
            bahaya = true,
            confirmButton = {
                TextButton(onClick = {
                    val id = target.id
                    hapus = null
                    scope.launch {
                        repo.cloud.deleteGlobalMessage(id)
                            .onSuccess { muatPesan(roomId) }
                            .onFailure { galat = it.message }
                    }
                }) { Text("Hapus", color = Color.White, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { hapus = null }) {
                    Text("Batal", color = KyoraMutedForeground)
                }
            },
        )
    }

    // Konfirmasi pembersihan seluruh room — hanya ditawarkan ke Developer Utama.
    if (bersihkanRoom) {
        com.kyora.app.ui.components.KyoraAlertDialog(
            onDismissRequest = { bersihkanRoom = false },
            containerColor = com.kyora.app.ui.theme.KacaDialog,
            shape = RoundedCornerShape(28.dp),
            title = {
                Text(
                    "Hapus semua pesan di \"${room?.name ?: "room ini"}\"?",
                    color = KyoraForeground,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Text(
                    "Seluruh pesan (${pesan.count { !it.deleted }}) hilang untuk semua orang dan " +
                        "tidak bisa dikembalikan. Balasan yang menunjuk ke pesan lama tetap ada, " +
                        "tetapi isinya tidak ditampilkan lagi.",
                    color = KyoraMutedForeground,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                )
            },
            bahaya = true,
            confirmButton = {
                TextButton(onClick = {
                    bersihkanRoom = false
                    val target = roomId
                    scope.launch {
                        repo.cloud.purgeGlobalRoom(target)
                            .onSuccess { muatPesan(target) }
                            .onFailure { galat = it.message }
                    }
                }) { Text("Hapus semua", color = Color.White, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { bersihkanRoom = false }) {
                    Text("Batal", color = KyoraMutedForeground)
                }
            },
        )
    }
}

private const val JEDA_CHAT_DETIK = 5

/** Cuplikan ringkas sebuah pesan global, untuk kutipan balasan dan daftar. */
private fun cuplikanGlobal(m: GlobalMessage): String = when {
    m.deleted -> "Pesan dihapus"
    m.sticker.isNotEmpty() -> "Stiker"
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
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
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
                        frameStyle = com.kyora.app.ui.components.kodeBingkaiUntuk(
                            pesan.author.id,
                            pesan.author.avatarFrame,
                        ),
                    )
                }
                Spacer(Modifier.width(6.dp))
                Column(Modifier.weight(1f)) {
                    com.kyora.app.ui.components.NamaBercentang(
                        name = pesan.author.displayName,
                        centang = com.kyora.app.ui.components.punyaCentangBiru(
                            pesan.author.isOwner, pesan.author.role, pesan.author.tag,
                            pesan.author.adminTagStyle, pesan.author.id,
                        ),
                        color = KyoraMutedForeground,
                        fontSize = 10f,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable { onOpenProfile() },
                    )
                    com.kyora.app.ui.components.KyoraIdChip(pesan.author.publicId, fontSize = 6.5f)
                    androidx.compose.foundation.layout.FlowRow(
                        modifier = Modifier.padding(top = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        com.kyora.app.ui.components.LevelChip(pesan.author.id, fontSize = 8f)
                        com.kyora.app.ui.components.LencanaPeran(
                            isOwner = pesan.author.isOwner,
                            role = pesan.author.role,
                            tag = pesan.author.tag,
                            devTagStyle = pesan.author.devTagStyle,
                            adminTagStyle = pesan.author.adminTagStyle,
                            fontSize = 7f,
                            userId = pesan.author.id,
                            jarakAwal = 0.dp,
                        )
                    }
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
