package com.kyora.app.ui.screens

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.gestures.scrollBy
import com.kyora.app.ui.components.latarUtama
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import com.kyora.app.ui.components.insetChatBawah
import com.kyora.app.ui.components.ukurKolomTulis
import com.kyora.app.ui.theme.LocalKyoraDimens
import com.kyora.app.ui.theme.safeAreaHorizontal
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import com.kyora.app.ui.components.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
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
    // Sekarang hanya Developer Utama yang boleh menulis di Pengumuman (server ikut menegakkan).
    val istimewa = AccountConfig.isOwner(aku?.email)

    // Developer **Utama** (pemilik aplikasi): satu-satunya yang boleh menghapus pesan orang
    // lain dan membersihkan seluruh room. Aturannya dijaga server, UI hanya mengikuti.
    val akuOwner = AccountConfig.isOwner(aku?.email)

    // Daftar room langsung dari salinan terakhir (atau room bawaan aplikasi) — tidak pernah
    // kosong dan tidak menampilkan "Memuat room…". Server menyegarkannya di belakang.
    var rooms by remember { mutableStateOf(repo.cloud.cacheDaftarRoom() ?: ChatDefaults.rooms) }
    // Tab Clan di sebelah room Global: hanya ada bila pengguna sudah masuk clan.
    var clanSaya by remember { mutableStateOf<com.kyora.app.data.ClanMeData?>(null) }
    var tabClanDipilih by rememberSaveable { mutableStateOf(false) }
    val tabClan = tabClanDipilih && clanSaya?.clan != null
    LaunchedEffect(Unit) {
        com.kyora.app.data.ClanApi(repo.cloud).getMyClan().onSuccess { clanSaya = it }
    }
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
    // Polling di Pengumuman: hasil per id pesan + dialog pembuatan.
    var hasilPoll by remember { mutableStateOf<Map<String, com.kyora.app.data.HasilPoll>>(emptyMap()) }
    var buatPoll by remember { mutableStateOf(false) }
    var buatGift by remember { mutableStateOf(false) }

    /**
     * Batas jumlah pesan yang dimuat di layar: **50 pesan terbaru**.
     * Salinan cache lama bisa lebih banyak dari itu (versi sebelumnya memuat 60), jadi semua
     * sumber (cache maupun server) dipotong ke batas ini sebelum dipasang ke daftar.
     */
    fun batasi(daftar: List<GlobalMessage>, pertahankanGift: Boolean = false): List<GlobalMessage> {
        if (daftar.size <= 50) return daftar
        val jendela = daftar.takeLast(50)
        if (!pertahankanGift) return jendela
        // Gift yang masih sisa dikirim server walau sudah lebih tua dari 50 pesan terbaru:
        // tetap ditampilkan (di urutan aslinya) sampai habis diklaim atau kedaluwarsa.
        val adaDiJendela = jendela.mapTo(HashSet()) { it.id }
        val giftLama = daftar.dropLast(50).filter {
            !it.deleted && com.kyora.app.data.idGift(it.body) != null && it.id !in adaDiJendela
        }
        return giftLama + jendela
    }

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
                pesan = batasi(daftar + tertunda.map { it.first }.filter { it.roomId == id }, pertahankanGift = true)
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
        // Room yang sepi diperiksa lebih jarang, dan "sudah dibaca" hanya dikirim bila ada pesan baru.
        var sepi = 0
        while (true) {
            delay(if (sepi < 10) 3_500L else 10_000L)
            if (siklusHidup.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                val terakhir = pesan.lastOrNull()?.id
                val sebelum = pesan
                muatPesan(roomId)
                sepi = if (pesan == sebelum) sepi + 1 else 0
                if (pesan.lastOrNull()?.id != terakhir) repo.cloud.markGlobalRead(roomId)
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
            pesan = batasi(pesan + lokal, pertahankanGift = true)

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
            .latarUtama(),
    ) {
        // Bagian atas hanya pilihan room (Pengumuman / Chat), tanpa judul dan avatar.
        val dalamPopup = com.kyora.app.ui.components.LocalChatDalamPopup.current
        val dimens = LocalKyoraDimens.current
        val padSamping = if (dalamPopup) 10.dp else dimens.chatPaddingH
        Box(
            Modifier
                .fillMaxWidth()
                .then(if (dalamPopup) Modifier else Modifier.statusBarsPadding().safeAreaHorizontal()),
            contentAlignment = Alignment.Center,
        ) {
        Row(
            Modifier
                .then(
                    if (dimens.lebarMaksChat != androidx.compose.ui.unit.Dp.Unspecified) Modifier.widthIn(max = dimens.lebarMaksChat)
                    else Modifier,
                )
                .fillMaxWidth()
                .padding(horizontal = padSamping, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Jendela popup tidak punya tombol kembali sistem yang jelas.
            if (dalamPopup) {
                com.kyora.app.ui.components.ChatIconButton(KyoraIcons.ArrowBack, "Kembali", onBack, ukuran = 34.dp)
            }
            Row(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(50))
                    .background(KyoraCard)
                    .padding(if (dimens.kompak) 3.dp else 4.dp),
                horizontalArrangement = Arrangement.spacedBy(if (dimens.kompak) 3.dp else 4.dp),
            ) {
                rooms.forEach { r ->
                    val aktif = r.id == roomId && !tabClan
                    Row(
                        Modifier
                            .weight(1f)
                            .heightIn(min = dimens.tabTinggiMin)
                            .clip(RoundedCornerShape(50))
                            .then(if (aktif) Modifier.background(gradienChat()) else Modifier)
                            .clickable {
                                if (tabClanDipilih) tabClanDipilih = false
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
                            .padding(horizontal = if (dimens.kompak) 6.dp else 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            r.name,
                            color = if (aktif) Color.White else KyoraMutedForeground,
                            fontSize = dimens.tabFontSp,
                            fontWeight = if (aktif) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (r.unread > 0) {
                            Spacer(Modifier.width(5.dp))
                            Box(
                                Modifier
                                    .heightIn(min = 16.dp)
                                    .widthIn(min = 16.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(KyoraRose)
                                    .padding(horizontal = 4.dp, vertical = 1.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    if (r.unread > 9) "9+" else "${r.unread}",
                                    color = Color.White,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
                clanSaya?.clan?.let {
                    Row(
                        Modifier
                            .weight(1f)
                            .heightIn(min = dimens.tabTinggiMin)
                            .clip(RoundedCornerShape(50))
                            .then(if (tabClan) Modifier.background(gradienChat()) else Modifier)
                            .clickable {
                                if (!tabClan) {
                                    tabClanDipilih = true
                                    balas = null
                                    edit = null
                                    draft = ""
                                    panelStiker.tutup()
                                    lampiran.clear()
                                }
                            }
                            .padding(horizontal = if (dimens.kompak) 6.dp else 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Clan",
                            color = if (tabClan) Color.White else KyoraMutedForeground,
                            fontSize = dimens.tabFontSp,
                            fontWeight = if (tabClan) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            // Khusus Developer Utama: bersihkan room.
            if (akuOwner && room != null && pesan.any { !it.deleted }) {
                com.kyora.app.ui.components.ChatIconButton(
                    KyoraIcons.DeleteSweep, "Hapus semua pesan room ini", { bersihkanRoom = true }, ukuran = 34.dp,
                )
            }
        }
        }

        // Tab Clan: isi chat clan menggantikan percakapan room di bawah pilihan tab.
        val dataClan = clanSaya
        if (tabClan && dataClan?.clan != null) {
            Box(Modifier.weight(1f)) {
                ClanChatTab(
                    api = remember { com.kyora.app.data.ClanApi(repo.cloud) },
                    clanId = dataClan.clan.id,
                    isMember = true,
                    canModerate = dataClan.permissions.contains("moderate_chat"),
                    onOpenProfile = { onOpenProfile(it) },
                )
            }
            // Inset keyboard/navbar diurus ClanChatTab sendiri (panel stiker menggantikan keyboard).
            return@Column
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

        // Pesan yang dihapus langsung hilang dari daftar — tanpa label "Pesan dihapus".
        val tampil = pesan.filter { !it.deleted }

        // Muat hasil polling yang terlihat, lalu segarkan berkala selama layar terbuka.
        val idPoll = tampil.filter { com.kyora.app.data.Polling.dari(it.body) != null }.map { it.id }
        LaunchedEffect(idPoll) {
            if (idPoll.isEmpty()) return@LaunchedEffect
            while (true) {
                repo.cloud.pollHasil(idPoll).onSuccess { hasilPoll = hasilPoll + it }
                kotlinx.coroutines.delay(15_000)
            }
        }

        // Status semua gift yang termuat, untuk popup dan menu hapus.
        val pesanGift = tampil.filter { com.kyora.app.data.idGift(it.body) != null }
        val idSemuaGift = pesanGift.mapNotNull { com.kyora.app.data.idGift(it.body) }
        LaunchedEffect(idSemuaGift) {
            while (true) {
                val belum = idSemuaGift.filter { com.kyora.app.data.StatusGiftCache.peta[it]?.selesai != true }
                if (belum.isEmpty()) break
                repo.cloud.statusGiftBanyak(belum.takeLast(50))
                kotlinx.coroutines.delay(8_000)
            }
        }

        // Tinggi kolom tulis yang mengambang; daftar pesan diberi ruang bawah sebesar ini.
        var tinggiDok by remember { mutableIntStateOf(0) }
        var geserDok by remember { mutableIntStateOf(0) }
        val ruangDok = with(LocalDensity.current) { tinggiDok.toDp() }
        // Keyboard/panel muncul: ikut geser supaya pesan terbawah tidak tertutup.
        LaunchedEffect(geserDok) { if (geserDok > 0) { listState.scrollBy(geserDok.toFloat()); geserDok = 0 } }

        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .then(if (dalamPopup) Modifier else Modifier.safeAreaHorizontal()),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .then(
                        if (dimens.lebarMaksChat != androidx.compose.ui.unit.Dp.Unspecified) Modifier.widthIn(max = dimens.lebarMaksChat)
                        else Modifier,
                    )
                    .fillMaxSize(),
                contentPadding = PaddingValues(start = padSamping, end = padSamping, top = 6.dp, bottom = 10.dp + ruangDok),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (tampil.isEmpty()) {
                    item {
                        ChatKosong(
                            if (room?.isAnnouncement == true) "Belum ada pengumuman" else "Belum ada pesan",
                            if (room?.isAnnouncement == true) "Kabar terbaru akan muncul di sini."
                            else "Jadilah yang pertama menyapa.",
                        )
                    }
                }

                items(tampil, key = { it.stableKey }) { m ->
                    val dariAku = m.userId.isNotBlank() && m.userId == akuId
                    // Pesan sendiri selalu bisa dihapus. Pesan **orang lain** hanya bisa dihapus
                    // Developer Utama (moderasi) — server menegakkan aturan yang sama, jadi APK lama
                    // atau APK yang diubah tidak bisa melewatinya.
                    // Gift baru boleh dihapus setelah habis diklaim atau berakhir.
                    val gift = com.kyora.app.data.idGift(m.body)
                    val bolehHapus = !m.deleted && (dariAku || akuOwner) &&
                        (gift == null || com.kyora.app.data.StatusGiftCache.peta[gift]?.selesai == true)

                    if (room?.isAnnouncement == true) {
                        // Pengumuman = satu arah, jadi digambar sebagai kartu di tengah — bukan
                        // gelembung kiri/kanan seperti percakapan biasa.
                        PengumumanItem(
                            pesan = m,
                            hasilPoll = hasilPoll[m.id],
                            onPilihPoll = { opsi ->
                                // Tampilkan langsung (optimis), lalu kirim ke server.
                                val lama = hasilPoll[m.id] ?: com.kyora.app.data.HasilPoll(List(6) { 0 })
                                val c = lama.counts.toMutableList().apply { while (size < 6) add(0) }
                                if (lama.mine in c.indices) c[lama.mine] = (c[lama.mine] - 1).coerceAtLeast(0)
                                c[opsi] = c[opsi] + 1
                                hasilPoll = hasilPoll + (m.id to com.kyora.app.data.HasilPoll(c, opsi))
                                scope.launch {
                                    repo.cloud.pollPilih(m.id, opsi)
                                        .onFailure { galat = it.message ?: "Gagal memilih" }
                                    repo.cloud.pollHasil(listOf(m.id)).onSuccess { hasilPoll = hasilPoll + it }
                                }
                            },
                            bolehHapus = bolehHapus,
                            onOpenProfile = { if (m.userId.isNotBlank()) onOpenProfile(m.userId) },
                            onDelete = { hapus = m },
                        )
                    } else {
                        val indeksPesan = tampil.indexOf(m)
                        val sebelum = tampil.getOrNull(indeksPesan - 1)
                        val kutipan = m.replyId.takeIf { it.isNotBlank() }
                            ?.let { rid -> pesan.firstOrNull { it.id == rid } }
                        ChatBubble(
                            pesanId = m.id,
                            authorId = m.userId,
                            authorName = if (dariAku && aku != null) aku.displayName else m.author.namaDenganClan,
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
                            onEdit = if (gift == null && dariAku && !m.id.startsWith("lokal-") && m.caption.isNotBlank() && !m.deleted) {
                                {
                                    edit = m
                                    balas = null
                                    panelStiker.tutup()
                                    draft = m.caption
                                }
                            } else null,
                            images = if (m.deleted) emptyList() else m.images,
                            caption = if (m.deleted || gift != null) "" else m.caption,
                            isiGift = if (gift != null) ({ com.kyora.app.ui.components.KartuGiveaway(gift) }) else null,
                            deleted = m.deleted,
                            createdAt = m.createdAt,
                            dariAku = dariAku,
                            tampilkanIdentitas = sebelum?.userId != m.userId,
                            replyId = if (m.deleted) "" else m.replyId,
                            replyName = kutipan?.author?.displayName.orEmpty(),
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

            // Gift aktif terbaru yang tidak sedang terlihat muncul sebagai popup di atas.
            val terlihat by remember {
                derivedStateOf { listState.layoutInfo.visibleItemsInfo.map { it.key } }
            }
            val sasaran = pesanGift.lastOrNull { p ->
                val st = com.kyora.app.data.StatusGiftCache.peta[com.kyora.app.data.idGift(p.body)]
                st != null && !st.selesai && !st.mine && p.stableKey !in terlihat
            }
            if (sasaran != null) {
                val st = com.kyora.app.data.StatusGiftCache.peta[com.kyora.app.data.idGift(sasaran.body)]!!
                com.kyora.app.ui.components.PopupGift(
                    pengirim = sasaran.author.displayName,
                    status = st,
                    keAtas = tampil.indexOf(sasaran) < listState.firstVisibleItemIndex,
                    modifier = Modifier.align(Alignment.TopCenter).padding(horizontal = padSamping, vertical = 6.dp),
                ) { bukaKutipan(sasaran.id) }
            }

            com.kyora.app.ui.components.ChatScrollBottomButton(
                visible = pesan.isNotEmpty() && !diBawah,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = padSamping, bottom = ruangDok + 6.dp),
                onClick = {
                    scope.launch {
                        if (pesan.isNotEmpty()) listState.animateScrollToItem(pesan.lastIndex)
                    }
                },
            )

        /* -------------------------------------------------------------------- kolom tulis ---- */

        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .then(
                    if (dimens.lebarMaksChat != androidx.compose.ui.unit.Dp.Unspecified) Modifier.widthIn(max = dimens.lebarMaksChat)
                    else Modifier,
                )
                .fillMaxWidth()
                .onSizeChanged {
                    geserDok = if (tinggiDok > 0) it.height - tinggiDok else 0
                    tinggiDok = it.height
                }
                .insetChatBawah(panelStiker.terbuka)
                .ukurKolomTulis()
                .padding(horizontal = if (dalamPopup) 8.dp else dimens.chatDokPaddingH, vertical = if (dalamPopup) 6.dp else dimens.chatDokPaddingV),
        ) {
        galat?.let {
            Text(
                it,
                color = KyoraRose,
                fontSize = 10.5.sp,
                modifier = Modifier
                    .padding(bottom = 4.dp)
                    .background(Color(0xE6131219), RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 3.dp),
            )
        }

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
                        "Channel Pengumuman — hanya Developer Utama yang bisa menulis.",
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

            if (room?.isAnnouncement == true && istimewa && edit == null) {
                Row(
                    Modifier
                        .padding(bottom = 8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(KyoraAccent.copy(alpha = 0.16f))
                        .clickable { buatPoll = true }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(KyoraIcons.Campaign, contentDescription = null, tint = KyoraAccent, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Buat Polling", color = KyoraAccent, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
            }
            if (buatPoll) {
                DialogBuatPolling(
                    onBatal = { buatPoll = false },
                    onKirim = { poll ->
                        buatPoll = false
                        val idRoom = room?.id ?: roomId
                        scope.launch {
                            repo.cloud.sendGlobalMessage(idRoom, poll.keBody())
                                .onSuccess { muatPesan(idRoom) }
                                .onFailure { galat = it.message ?: "Gagal membuat polling" }
                        }
                    },
                )
            }

            if (room?.isAnnouncement == false && edit == null) {
                com.kyora.app.ui.components.TombolGift("Giveaway Premium", Modifier.padding(bottom = 8.dp)) {
                    buatGift = true
                }
            }
            if (buatGift) {
                val idRoom = room?.id ?: roomId
                com.kyora.app.ui.components.DialogGift(
                    onTutup = { buatGift = false },
                    room = idRoom,
                    // Gift di Chat Global punya setelan limit sendiri di Panel.
                    konteks = com.kyora.app.data.KONTEKS_GIFT_CHAT,
                    onTerkirim = { scope.launch { muatPesan(idRoom) } },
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
                onLampir = {
                    if (repo.punyaAksesPremium()) pilihGambar.launch("image/*")
                    else galat = "Kirim foto dan stiker khusus Premium."
                },
                bisaKirim = bisaKirim,
                mengirim = mengirim,
                jeda = if (edit != null) 0 else cooldown,
                onKirim = { kirim() },
                onStiker = if (edit == null && room?.isAnnouncement != true) {
                    if (repo.punyaAksesPremium()) panelStiker.alih else ({ galat = "Kirim foto dan stiker khusus Premium." })
                } else null,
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
                    modifier = Modifier
                        .padding(top = 6.dp, start = 8.dp)
                        .background(Color(0xE6131219), RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                )
            }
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
 * Satu pengumuman di channel Pengumuman — kartu resmi yang bersih:
 * kepala berisi pengumum (foto, nama ✓, waktu), isi rata kiri, foto selebar kartu, lalu polling
 * bila ada. Garis aksen tipis di kiri menandai ini kabar resmi tanpa gradasi berlebihan.
 */
@Composable
private fun PengumumanItem(
    pesan: GlobalMessage,
    hasilPoll: com.kyora.app.data.HasilPoll?,
    onPilihPoll: (Int) -> Unit,
    bolehHapus: Boolean,
    onOpenProfile: () -> Unit,
    onDelete: () -> Unit,
) {
    val dimens = LocalKyoraDimens.current
    val bentuk = RoundedCornerShape(16.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .height(androidx.compose.foundation.layout.IntrinsicSize.Min)
            .clip(bentuk)
            .background(com.kyora.app.ui.theme.KyoraCard),
    ) {
        Box(
            Modifier
                .width(3.dp)
                .fillMaxHeight()
                .background(KyoraAccent),
        )
        Column(
            Modifier
                .weight(1f)
                .padding(
                    start = if (dimens.kompak) 11.dp else 13.dp,
                    end = if (dimens.kompak) 11.dp else 13.dp,
                    top = 12.dp,
                    bottom = 14.dp,
                ),
        ) {
            // ── Kepala: pengumum ──
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.clickable { onOpenProfile() }) {
                    UserAvatar(
                        pesan.author.avatarUrl,
                        pesan.author.displayName,
                        size = dimens.chatAvatar,
                        userId = pesan.author.id,
                        frameStyle = com.kyora.app.ui.components.kodeBingkaiUntuk(
                            pesan.author.id,
                            pesan.author.avatarFrame,
                        ),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f).clickable { onOpenProfile() }) {
                    com.kyora.app.ui.components.NamaBercentang(
                        name = pesan.author.displayName,
                        centang = com.kyora.app.ui.components.warnaCentang(
                            pesan.author.isOwner, pesan.author.role, pesan.author.tag,
                            pesan.author.devTagStyle, pesan.author.adminTagStyle, pesan.author.id,
                        ),
                        fontSize = dimens.chatUsernameSp,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(KyoraIcons.Campaign, contentDescription = null, tint = KyoraAccent, modifier = Modifier.size(11.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            buildString {
                                append("Pengumuman")
                                if (pesan.createdAt > 0) append(" · ").append(waktuRingkas(pesan.createdAt))
                            },
                            color = KyoraMutedForeground,
                            fontSize = dimens.chatWaktuSp,
                        )
                    }
                }
                if (bolehHapus) {
                    Box(
                        Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .clickable { onDelete() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            KyoraIcons.DeleteSweep,
                            contentDescription = "Hapus pengumuman",
                            tint = KyoraMutedForeground,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            val poll = com.kyora.app.data.Polling.dari(pesan.body)
            if (poll != null) {
                Spacer(Modifier.height(11.dp))
                KartuPolling(poll, hasilPoll, onPilihPoll)
            } else {
                // Isi TIDAK memakai `body` mentah: pesan bergambar berisi penanda + URL.
                val isi = pesan.caption.ifBlank {
                    if (pesan.images.isNotEmpty()) "" else censorImageBody(pesan.body)
                }
                if (isi.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(isi, color = KyoraForeground, fontSize = dimens.chatBodySp, lineHeight = dimens.chatBodyLineHeight)
                }
                if (pesan.images.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    AsyncImage(
                        model = pesan.images.first(),
                        contentDescription = "Lampiran pengumuman",
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = if (dimens.kompak) 200.dp else 240.dp)
                            .clip(RoundedCornerShape(12.dp)),
                    )
                }
            }
        }
    }
}

/** Isi polling: pertanyaan + pilihan yang bisa diketuk, dengan bilah persentase setelah memilih. */
@Composable
private fun KartuPolling(
    poll: com.kyora.app.data.Polling,
    hasil: com.kyora.app.data.HasilPoll?,
    onPilih: (Int) -> Unit,
) {
    val counts = poll.opsi.indices.map { hasil?.counts?.getOrNull(it) ?: 0 }
    val total = counts.sum()
    val mine = hasil?.mine ?: -1
    val sudah = mine >= 0
    Text(poll.pertanyaan, color = KyoraForeground, fontSize = 14.sp, fontWeight = FontWeight.Bold, lineHeight = 20.sp)
    Spacer(Modifier.height(10.dp))
    poll.opsi.forEachIndexed { i, opsi ->
        val porsi = if (total > 0) counts[i].toFloat() / total else 0f
        val dipilih = i == mine
        Box(
            Modifier
                .fillMaxWidth()
                .padding(bottom = 7.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(com.kyora.app.ui.theme.KyoraSecondary)
                .clickable { if (!dipilih) onPilih(i) },
        ) {
            if (sudah) {
                Box(Modifier.matchParentSize()) {
                    Box(
                        Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(porsi.coerceIn(0f, 1f))
                            .background(KyoraAccent.copy(alpha = if (dipilih) 0.38f else 0.16f)),
                    )
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(if (dipilih) KyoraAccent else Color.Transparent)
                        .border(1.5.dp, if (dipilih) KyoraAccent else KyoraMutedForeground, CircleShape),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    opsi,
                    color = KyoraForeground,
                    fontSize = 13.sp,
                    fontWeight = if (dipilih) FontWeight.Bold else FontWeight.Medium,
                    modifier = Modifier.weight(1f),
                )
                if (sudah) {
                    Text(
                        "${(porsi * 100).toInt()}%",
                        color = if (dipilih) KyoraForeground else KyoraMutedForeground,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
    Text(
        if (sudah) "$total suara · ketuk pilihan lain untuk mengganti" else "$total suara · pilih salah satu",
        color = KyoraMutedForeground,
        fontSize = 10.5.sp,
    )
}

/** Dialog Developer Utama untuk membuat polling: pertanyaan + 2–6 pilihan. */
@Composable
private fun DialogBuatPolling(
    onBatal: () -> Unit,
    onKirim: (com.kyora.app.data.Polling) -> Unit,
) {
    var pertanyaan by remember { mutableStateOf("") }
    val opsi = remember { mutableStateListOf("", "") }
    val valid = pertanyaan.isNotBlank() && opsi.count { it.isNotBlank() } >= 2
    com.kyora.app.ui.components.KyoraAlertDialog(
        onDismissRequest = onBatal,
        title = { Text("Buat Polling", color = KyoraForeground, fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                androidx.compose.material3.OutlinedTextField(
                    value = pertanyaan,
                    onValueChange = { pertanyaan = it.take(200) },
                    label = { Text("Pertanyaan") },
                    shape = RoundedCornerShape(16.dp),
                    colors = com.kyora.app.ui.components.warnaKolomPopup(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                opsi.forEachIndexed { i, nilai ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.material3.OutlinedTextField(
                            value = nilai,
                            onValueChange = { opsi[i] = it.take(80) },
                            label = { Text("Pilihan ${i + 1}") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = com.kyora.app.ui.components.warnaKolomPopup(),
                            modifier = Modifier.weight(1f).padding(bottom = 6.dp),
                        )
                        if (opsi.size > 2) {
                            androidx.compose.material3.TextButton(onClick = { opsi.removeAt(i) }) {
                                Text("✕", color = KyoraMutedForeground)
                            }
                        }
                    }
                }
                if (opsi.size < 6) {
                    androidx.compose.material3.TextButton(onClick = { opsi.add("") }) {
                        Text("+ Tambah pilihan", color = KyoraAccent)
                    }
                }
            }
        },
        confirmButton = {
            androidx.compose.material3.TextButton(
                enabled = valid,
                onClick = { onKirim(com.kyora.app.data.Polling(pertanyaan.trim(), opsi.filter { it.isNotBlank() })) },
            ) { Text("Kirim") }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(onClick = onBatal) { Text("Batal") }
        },
    )
}
