package com.kyora.app.ui.screens

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.gestures.scrollBy
import com.kyora.app.ui.components.latarUtama
import com.kyora.app.ui.components.latarGelembung
import com.kyora.app.data.AccountConfig

import com.kyora.app.ui.theme.KyoraBackground
import com.kyora.app.ui.components.ulangiUnggah
import com.kyora.app.ui.components.UnggahOtomatis
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.Lifecycle
import com.kyora.app.push.ChatAktif
import com.kyora.app.ui.components.ChatKolomTulis
import com.kyora.app.ui.components.ChatBalasBar
import com.kyora.app.ui.components.ChatKosong
import com.kyora.app.ui.components.ChatTopBar
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import com.kyora.app.ui.components.insetChatBawah
import com.kyora.app.ui.components.ukurKolomTulis
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import com.kyora.app.ui.theme.safeAreaHorizontal
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import com.kyora.app.ui.components.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.data.ChatPeer
import com.kyora.app.ui.components.kyoraAmbientGlow
import com.kyora.app.KyoraApplication
import com.kyora.app.data.ImageUpload
import com.kyora.app.data.InboxItem
import com.kyora.app.data.kunciBandingPesan
import com.kyora.app.data.ringkasPesan
import com.kyora.app.data.UserRole
import com.kyora.app.ui.components.ChatBubble
import com.kyora.app.ui.components.Lampiran
import com.kyora.app.ui.components.LampiranPreview
import com.kyora.app.ui.components.KyoraTopBar
import com.kyora.app.ui.components.UserAvatar
import com.kyora.app.ui.components.kyoraBackdropBrush
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraAccent
import com.kyora.app.ui.theme.KyoraChatAccent
import com.kyora.app.ui.theme.KyoraInput
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraRose
import com.kyora.app.ui.theme.kyoraFieldStyle
import com.kyora.app.ui.theme.latarTema
import com.kyora.app.data.ThemeStore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.kyora.app.ui.theme.kacaCair

/**
 * Percakapan pribadi antara pengguna dan pemilik aplikasi.
 *
 * Aturan yang berlaku (dijaga server, bukan hanya tampilan):
 *
 *  • Chat pribadi hanya tersedia antara pengguna yang sudah berteman.
 *  • Pemilik bisa membalas siapa pun.
 *  • Jeda 2 detik antar pesan, ditambah hitung mundur di antarmuka, supaya tidak jadi sarana spam.
 *
 * Susunan layarnya:
 *
 *  • **Pesan terlama di atas, terbaru di paling bawah** — seperti percakapan pada umumnya, dan
 *    tampilan otomatis bergulir ke pesan terbaru.
 *  • **Dua arah dibedakan jelas**: pesan sendiri di kanan (aksen lembut), pesan lawan di kiri
 *    dengan avatar, nama, dan centang biru bila ia admin.
 *  • **Lampiran gambar tampil di atas kolom tulis** dan **belum terkirim** sampai kamu menekan
 *    kirim — jadi masih bisa ditambah pesan, atau dibuang.
 *  • **URL gambar tidak pernah ditampilkan.** Pesan bergambar dikenali dari penanda, dan yang
 *    terlihat hanya gambarnya; menekannya membuka tampilan penuh.
 *  • **Balas pesan**: tekan ikon balas pada sebuah pesan, lalu kutipannya muncul di atas kolom
 *    tulis dan bisa dibatalkan.
 */
@Composable
fun ChatScreen(
    peerId: String,
    peerName: String,
    peerAvatar: String?,
    onBack: () -> Unit,
    /** Membuka kartu profil lawan bicara (peran, label, statistik, tombol chat). */
    onOpenProfile: (String) -> Unit = {},
    /**
     * Perbaikan #4 — pesan yang harus dilihat begitu percakapan terbuka.
     *
     * Dipakai saat notifikasi "pesanmu dibalas" diketuk: layar chat langsung menggulir ke pesan
     * itu dan menyorotnya sebentar, jadi pengguna tidak perlu mencarinya sendiri.
     */
    initialFocusId: String? = null,
) {
    val repo = KyoraApplication.repo
    // Admin/Developer boleh menghapus pesan siapa pun; aturan yang sama ditegakkan server.
    val isAdmin = repo.currentUser?.role == com.kyora.app.data.UserRole.ADMIN
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // Salinan cache langsung dipakai sejak bingkai pertama, sudah di posisi pesan terbaru.
    val tersimpanAwal = remember(peerId) {
        repo.cloud.cachePesanDm(peerId).orEmpty()
            .filterNot { it.kind == "feedback" }
            .sortedBy { it.createdAt }
    }
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = (tersimpanAwal.size - 1).coerceAtLeast(0),
    )

    var pesan by remember(peerId) { mutableStateOf(tersimpanAwal) }
    var draft by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var balas by remember { mutableStateOf<InboxItem?>(null) }
    var lihatPenuh by remember { mutableStateOf<String?>(null) }
    val panelStiker = com.kyora.app.ui.components.rememberPanelStiker()
    // Pesan yang sedang diubah; selama terisi, tombol kirim menyimpan perubahan.
    var edit by remember { mutableStateOf<InboxItem?>(null) }
    // Profil lawan bicara diambil dari server: nama, foto, email. Tanpa ini header bisa
    // menampilkan id mentah atau "Pengguna" saat percakapan dibuka dari notifikasi.
    var lawan by remember { mutableStateOf<ChatPeer?>(null) }
    var hapusPesan by remember { mutableStateOf<InboxItem?>(null) }
    var hapusPercakapan by remember { mutableStateOf(false) }
    // Pesan yang sedang disorot setelah kutipannya diketuk.
    var sorotId by remember { mutableStateOf<String?>(null) }
    var sorotToken by remember { mutableIntStateOf(0) }

    /**
     * Lompat ke pesan yang dibalas.
     *
     * Daftar digulir ke pesannya lalu pesan itu berdenyut sebentar — jadi jelas pesan mana yang
     * dimaksud, bukan hanya melompat tanpa penanda.
     */
    fun bukaKutipan(id: String) {
        val posisi = pesan.indexOfFirst { it.id == id }
        if (posisi < 0) {
            error = "Pesan yang dibalas tidak ada di percakapan ini."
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

    // Lampiran diunggah begitu dipilih; tombol kirim baru aktif setelah semuanya terunggah.
    val lampiran = remember { mutableStateListOf<Lampiran>() }
    UnggahOtomatis(lampiran, repo.cloud)

    // Pesan yang sedang dikirim / belum muncul dari server, supaya tidak "menghilang".
    val tertunda = remember(peerId) { mutableListOf<Pair<InboxItem, Set<String>>>() }
    // Nomor pemuatan: jawaban lama yang datang terlambat tidak boleh menimpa yang lebih baru.
    val urutan = remember(peerId) { IntArray(2) }

    suspend fun muat() {
        // Tampilkan dulu salinan cache bila ada — kembali ke percakapan yang sama tidak lagi
        // memunculkan keadaan "memuat". Hasil terbaru dari server menggantikannya setelah itu.
        if (pesan.isEmpty()) {
            repo.cloud.cachePesanDm(peerId)?.let { tersimpan ->
                pesan = tersimpan.filterNot { it.kind == "feedback" }.sortedBy { it.createdAt }
            }
        }
        val nomor = ++urutan[0]
        repo.cloud.chatThread(peerId)
            .onSuccess { daftar ->
                if (nomor < urutan[1]) return@onSuccess
                urutan[1] = nomor
                // Selalu urutkan dari terlama ke terbaru, apa pun urutan dari server — supaya
                // pesan terbaru pasti berada di paling bawah.
                // Masukan bukan bagian percakapan (server lama masih mengirimkannya).
                val urut = daftar.filterNot { it.kind == "feedback" }.sortedBy { it.createdAt }
                val terpakai = mutableSetOf<String>()
                tertunda.removeAll { (lokal, idLama) ->
                    // Yang tak kunjung cocok setelah 45 detik dibuang, supaya tidak menempel selamanya.
                    if (System.currentTimeMillis() - lokal.createdAt > 45_000) return@removeAll true
                    val cocok = urut.firstOrNull {
                        it.fromId != peerId && it.id !in idLama && it.id !in terpakai &&
                            kunciBandingPesan(it.body) == kunciBandingPesan(lokal.body)
                    }
                    cocok?.let { terpakai.add(it.id) }
                    cocok != null
                }
                pesan = urut + tertunda.map { it.first }
                repo.cloud.simpanCachePesanDm(peerId, pesan)
            }
            .onFailure { error = it.message }
    }

    // Pemilih gambar. Bisa pilih beberapa sekaligus, tetapi jumlah dan ukurannya dibatasi.
    val pilihGambar = rememberLauncherForActivityResult(
        ActivityResultContracts.GetMultipleContents(),
    ) { uris ->
        if (uris.isNotEmpty()) {
            val sisaSlot = (ImageUpload.MAKS_GAMBAR - lampiran.size).coerceAtLeast(0)
            if (sisaSlot == 0) {
                error = "Maksimal ${ImageUpload.MAKS_GAMBAR} gambar dalam satu pesan."
                return@rememberLauncherForActivityResult
            }
            uris.distinct().filter { u -> lampiran.none { it.uri == u } }.take(sisaSlot).forEach { uri ->
                val ukuran = ImageUpload.sizeOf(context, uri)
                when {
                    ukuran > ImageUpload.MAKS_BYTE -> {
                        val mb = ImageUpload.MAKS_BYTE / (1024 * 1024)
                        error = "Ada gambar yang lebih besar dari $mb MB, jadi tidak dilampirkan."
                    }
                    else -> lampiran.add(Lampiran(uri = uri, ukuran = ukuran))
                }
            }
            if (uris.size > sisaSlot) {
                error = "Hanya ${ImageUpload.MAKS_GAMBAR} gambar pertama yang dilampirkan."
            }
        }
    }

    // Ambil profil lawan bicara (sekali per percakapan, lalu disegarkan bersama pesan).
    LaunchedEffect(peerId) {
        repo.chatPeer(peerId).onSuccess { lawan = it }
    }
    // Status online lawan bicara — disegarkan tiap 15 detik selama layar terbuka.
    var lawanOnline by remember(peerId) { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(peerId) {
        while (true) {
            repo.cloud.publicProfile(peerId).onSuccess { lawanOnline = it?.online }
            delay(15_000)
        }
    }

    val siklusHidup = LocalLifecycleOwner.current

    // Selama percakapan ini di depan, notifikasinya tidak ditampilkan.
    DisposableEffect(peerId, siklusHidup) {
        val pengamat = LifecycleEventObserver { _, kejadian ->
            if (kejadian == Lifecycle.Event.ON_RESUME) ChatAktif.peer = peerId
            if (kejadian == Lifecycle.Event.ON_PAUSE) ChatAktif.peer = ""
        }
        siklusHidup.lifecycle.addObserver(pengamat)
        onDispose {
            siklusHidup.lifecycle.removeObserver(pengamat)
            ChatAktif.peer = ""
        }
    }

    // Pesan baru muncul sendiri: disegarkan berkala, dan seketika saat push masuk.
    LaunchedEffect(peerId, ChatAktif.sinyal) {
        // Pemuatan pertama langsung jalan (tidak menunggu animasi buka layar selesai).
        muat()
        // Percakapan yang sepi diperiksa lebih jarang; begitu ada perubahan, cepat lagi.
        var sepi = 0
        while (true) {
            delay(if (sepi < 10) 3_000L else 10_000L)
            if (siklusHidup.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                val sebelum = pesan
                muat()
                sepi = if (pesan == sebelum) sepi + 1 else 0
            }
        }
    }

    // Pesan masuk yang sudah tampil ditandai terbaca.
    LaunchedEffect(pesan.lastOrNull()?.id) {
        val belum = pesan.filter { !it.isRead && it.fromId == peerId }.map { it.id }
        if (belum.isNotEmpty()) {
            repo.cloud.markInboxRead(all = false, ids = belum)
            repo.refreshUnread()
        }
    }

    // Turun ke pesan terbaru, kecuali pengguna sedang membaca pesan lama.
    var sudahKeBawah by remember(peerId) { mutableStateOf(false) }
    // Perbaikan #4: selama lompatan ke pesan tujuan berlangsung, auto-scroll ditekan dulu.
    var janganAutoTurun by remember(peerId) { mutableStateOf(initialFocusId != null) }
    LaunchedEffect(pesan.lastOrNull()?.id, lampiran.size) {
        if (pesan.isEmpty() || janganAutoTurun) return@LaunchedEffect
        val info = listState.layoutInfo
        val dekatBawah = (info.visibleItemsInfo.lastOrNull()?.index ?: 0) >= info.totalItemsCount - 4
        val milikku = pesan.last().fromId != peerId
        if (!sudahKeBawah) {
            listState.scrollToItem(pesan.lastIndex)
            sudahKeBawah = true
        } else if (dekatBawah || milikku) {
            listState.animateScrollToItem(pesan.lastIndex)
        }
    }

    // Perbaikan #4 — datang dari notifikasi: lompat ke pesan yang dibalas, lalu sorot sebentar.
    // `pesan` ikut jadi kunci supaya percobaan diulang setelah daftar percakapan selesai dimuat.
    var fokusSelesai by remember(peerId) { mutableStateOf(false) }
    LaunchedEffect(initialFocusId, pesan) {
        val target = initialFocusId ?: return@LaunchedEffect
        if (fokusSelesai || pesan.isEmpty()) return@LaunchedEffect
        if (pesan.none { it.id == target }) return@LaunchedEffect
        fokusSelesai = true
        bukaKutipan(target)
        delay(3_000)
        janganAutoTurun = false
    }

    // Hitung mundur jeda kirim.
    var cooldown by remember { mutableStateOf(repo.chatCooldownRemaining()) }
    LaunchedEffect(cooldown, pesan.size) {
        while (true) {
            cooldown = repo.chatCooldownRemaining()
            if (cooldown <= 0) break
            delay(900)
        }
    }

    val aku = repo.currentUser
    val adaLampiran = lampiran.isNotEmpty()
    // Masukan (feedback) kini bisa dilanjutkan sebagai percakapan biasa dengan Developer,
    // jadi tidak ada lagi penguncian kolom tulis di sini.
    val semuaTerunggah = lampiran.all { it.url != null }
    val bisaKirim = if (edit != null) !sending && draft.isNotBlank()
    else !sending && cooldown <= 0 && semuaTerunggah && (draft.isNotBlank() || adaLampiran)

    fun simpanEdit(target: InboxItem) {
        val teks = draft.trim()
        sending = true
        error = null
        scope.launch {
            repo.cloud.editChat(target.id, teks)
                .onSuccess {
                    edit = null
                    draft = ""
                    muat()
                }
                .onFailure { error = it.message }
            sending = false
        }
    }

    fun kirim(stiker: String? = null) {
        if (stiker == null) {
            if (!bisaKirim) return
            edit?.let { simpanEdit(it); return }
        } else if (sending || cooldown > 0) {
            return
        }
        // Stiker dikirim sendiri: draf teks dan lampiran yang belum terkirim tidak disentuh.
        val teks = if (stiker == null) draft.trim() else ""
        val kutipan: InboxItem? = balas
        val akanDikirim = if (stiker == null) lampiran.toList() else emptyList()
        val urlTerkumpul = akanDikirim.mapNotNull { it.url }
        if (stiker == null) draft = ""
        balas = null
        sending = true
        error = null
        scope.launch {
            // Kirim sebagai SATU pesan.
            //
            // Semua gambar masuk ke baris pertama (`#imgs url|url`), dan keterangan teksnya
            // menempel di baris berikutnya. Jadi mengirim dua foto + tulisan menghasilkan satu
            // gelembung berisi gambar yang bisa digeser dan satu keterangan di bawahnya — bukan
            // tiga pesan terpisah yang berjatuhan.
            val isi = when {
                stiker != null -> InboxItem.StickerMark + stiker
                urlTerkumpul.isNotEmpty() -> {
                    val kepala = InboxItem.ImagesMark + urlTerkumpul.joinToString("|")
                    if (teks.isNotBlank()) "$kepala\n$teks" else kepala
                }
                else -> teks
            }

            if (isi.isNotBlank()) {
                // Langsung tampil, sebelum server selesai menjawab.
                val saya = repo.currentUser
                val lokal = InboxItem(
                    id = "lokal-${System.nanoTime()}",
                    kind = "chat",
                    title = "",
                    body = isi,
                    refId = "",
                    refSlug = "",
                    fromId = repo.myId,
                    fromName = saya?.displayName.orEmpty(),
                    fromAvatar = saya?.avatarUrl,
                    isRead = true,
                    createdAt = System.currentTimeMillis(),
                    replyId = kutipan?.id.orEmpty(),
                    replyPreview = kutipan?.let { cuplikan(it) }.orEmpty(),
                )
                val item = lokal to pesan.map { it.id }.toSet()
                tertunda.add(item)
                pesan = pesan + lokal

                repo.sendChat(
                    body = isi,
                    // Tujuan selalu lawan bicara: chat antar-pengguna dibuka sejak Kyora v2,
                    // dan "Chat Developer" hanyalah percakapan dengan akun Developer.
                    to = peerId,
                    replyId = kutipan?.id,
                    replyPreview = kutipan?.let { cuplikan(it) },
                )
                    .onSuccess { lampiran.removeAll(akanDikirim) }
                    .onFailure {
                        tertunda.remove(item)
                        pesan = pesan.filterNot { m -> m.id == lokal.id }
                        error = it.message
                        if (draft.isBlank()) draft = teks
                        balas = kutipan
                    }
            }

            sending = false
            muat()
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            // Latar percakapan: hitam pekat + animasi tema yang dipilih pengguna.
            .latarUtama(),
    ) {
        val namaLawan = lawan?.displayName ?: peerName

        run {
            ChatTopBar(
                judul = namaLawan,
                online = lawanOnline,
                // Profil lengkap (ID, lencana) dibuka dengan mengetuk nama/avatar.
                subjudul = when {
                    lawan?.role == com.kyora.app.data.UserRole.ADMIN -> "Admin Kyora"
                    else -> "Percakapan pribadi"
                },
                onBack = onBack,
                onIdentitas = { onOpenProfile(peerId) },
                avatar = {
                    UserAvatar(
                        lawan?.avatarUrl ?: peerAvatar,
                        namaLawan,
                        size = 34.dp,
                        userId = peerId,
                        frameStyle = com.kyora.app.ui.components.kodeBingkaiUntuk(
                            peerId,
                            lawan?.avatarFrame,
                        ),
                    )
                },
                bisaSembunyi = true,
            )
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

        // Tinggi kolom tulis yang mengambang; daftar pesan diberi ruang bawah sebesar ini.
        var tinggiDok by remember { mutableIntStateOf(0) }
        var geserDok by remember { mutableIntStateOf(0) }
        val ruangDok = with(LocalDensity.current) { tinggiDok.toDp() }
        // Keyboard/panel muncul: ikut geser supaya pesan terbawah tidak tertutup.
        LaunchedEffect(geserDok) { if (geserDok > 0) { listState.scrollBy(geserDok.toFloat()); geserDok = 0 } }

        val dimens = com.kyora.app.ui.theme.LocalKyoraDimens.current
        val dalamPopup = com.kyora.app.ui.components.LocalChatDalamPopup.current
        val padSamping = if (dalamPopup) 10.dp else dimens.chatPaddingH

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
                contentPadding = PaddingValues(start = padSamping, end = padSamping, top = 8.dp, bottom = 6.dp + ruangDok),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (pesan.isEmpty()) {
                    item {
                        ChatKosong(
                            "Belum ada pesan",
                            "Mulai percakapan dengan $namaLawan di bawah.",
                        )
                    }
                }
                items(pesan, key = { it.id }) { item ->
                    // Arah ditentukan dari lawan bicara: percakapan ini hanya berisi dua orang, jadi
                    // pesan yang BUKAN dari lawan bicara berarti pesan kita. Cara ini tahan terhadap
                    // perbedaan id (mis. baris pengguna yang pernah berpindah id karena email sama),
                    // sehingga pesan kita tidak pernah salah tampil di sisi kiri.
                    val dariAku = if (item.fromId.isNotBlank()) item.fromId != peerId
                    else item.fromId == aku?.id
                    // Pesan yang dibalas dicari di daftar supaya kutipannya akurat — termasuk
                    // menandai bahwa yang dibalas itu sebuah foto (agar kutipan menampilkan ikon).
                    val kutipan = item.replyId.takeIf { it.isNotBlank() }
                        ?.let { rid -> pesan.firstOrNull { it.id == rid } }
                    // Identitas hanya muncul pada pesan pertama dari rentetan yang sama.
                    val sebelumAku = pesan.getOrNull(pesan.indexOf(item) - 1)
                    ChatBubble(
                        pesanId = item.id,
                        tampilkanIdentitas = sebelumAku?.fromId != item.fromId,
                        authorId = item.fromId,
                        authorName = if (dariAku && aku != null) aku.displayName else item.fromName,
                        authorAvatar = if (dariAku && aku != null) aku.avatarUrl else item.fromAvatar,
                        authorRole = if (dariAku && aku != null) aku.role else UserRole.fromWire(item.fromRole),
                        authorTag = if (dariAku && aku != null) aku.tag else item.fromTag,
                        authorIsOwner = dariAku && AccountConfig.isOwner(aku?.email),
                        authorDevTagStyle = if (dariAku) aku?.devTagStyle.orEmpty() else lawan?.devTagStyle.orEmpty(),
                        authorAdminTagStyle = if (dariAku) aku?.adminTagStyle.orEmpty() else lawan?.adminTagStyle.orEmpty(),
                        authorFrameStyle = if (dariAku && aku != null) aku.avatarFrame else item.fromAvatarFrame,
                        authorPublicId = if (dariAku) aku?.publicId.orEmpty() else lawan?.publicId.orEmpty(),
                        tema = ThemeStore.aktif.value,
                        sticker = item.sticker,
                        edited = item.edited,
                        onEdit = if (dariAku && !item.id.startsWith("lokal-") && item.caption.isNotBlank()) {
                            {
                                edit = item
                                balas = null
                                panelStiker.tutup()
                                draft = item.caption
                            }
                        } else null,
                        images = item.images,
                        caption = item.caption,
                        createdAt = item.createdAt,
                        dariAku = dariAku,
                        replyId = item.replyId,
                        replyName = kutipan?.fromName.orEmpty(),
                        replyPreview = kutipan?.let { cuplikan(it) } ?: item.replyPreview,
                        replyIsFoto = kutipan?.images?.isNotEmpty() == true,
                        tersorot = sorotId == item.id,
                        sorotToken = sorotToken,
                        onReply = {
                            if (!item.id.startsWith("lokal-")) {
                                if (edit != null) {
                                    edit = null
                                    draft = ""
                                }
                                balas = item
                            }
                        },
                        onOpenImage = { url -> lihatPenuh = url },
                        onOpenAuthor = { onOpenProfile(item.fromId) },
                        onOpenQuoted = { id -> bukaKutipan(id) },
                        // Setiap orang boleh menghapus pesannya sendiri; Developer boleh menghapus
                        // pesan siapa pun. Server menegakkan aturan yang sama.
                        // Hanya pesan sendiri yang bisa dihapus (server juga menolak pesan orang lain).
                        onDelete = if (dariAku && !item.id.startsWith("lokal-")) ({ hapusPesan = item }) else null,
                    )
                }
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

        /* ------------------------------------------------------------ lampiran & kolom tulis ---- */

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
                // SATU sumber inset untuk keyboard dan navbar. Sebelumnya dua padding dipasang
                // sekaligus — `imePadding()` di kolom induk DAN `navigationBarsPadding()` di sini.
                // Saat keyboard muncul, tinggi keyboard sudah mencakup navbar, jadi ruangnya
                // terhitung dua kali dan tata letak chat berantakan. `union` mengambil yang
                // terbesar: keyboard saat terbuka, navbar saat tertutup.
                .insetChatBawah(panelStiker.terbuka)
                .ukurKolomTulis()
                .padding(horizontal = if (dalamPopup) 8.dp else dimens.chatDokPaddingH, vertical = if (dalamPopup) 6.dp else dimens.chatDokPaddingV),
        ) {
        error?.let {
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

            com.kyora.app.ui.components.ChatDock {
            // Lampiran menunggu dikirim — berada DI ATAS kolom tulis, dan belum terkirim.
            if (adaLampiran) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(bottom = 8.dp),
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

            // Kutipan pesan yang dibalas, dengan tombol batal.
            balas?.let { target ->
                ChatBalasBar(
                    nama = target.fromName,
                    cuplikan = cuplikan(target),
                    adaFoto = target.images.isNotEmpty(),
                    onBatal = { balas = null },
                )
            }

            // Kolom tulis selalu ada — termasuk pada percakapan yang berawal dari masukan.
            ChatKolomTulis(
                nilai = draft,
                onUbah = { draft = it.take(1000) },
                petunjuk = when {
                    cooldown > 0 -> "Tunggu $cooldown detik…"
                    balas != null -> "Tulis balasan…"
                    !semuaTerunggah -> "Mengunggah foto…"
                    adaLampiran -> "Tambahkan keterangan (opsional)…"
                    else -> "Tulis pesan…"
                },
                bisaLampir = edit == null && !sending && lampiran.size < ImageUpload.MAKS_GAMBAR,
                onLampir = {
                    if (repo.punyaAksesPremium()) pilihGambar.launch("image/*")
                    else error = "Kirim foto dan stiker khusus Premium."
                },
                bisaKirim = bisaKirim,
                mengirim = sending,
                jeda = if (edit != null) 0 else cooldown.toInt(),
                onKirim = { kirim() },
                onStiker = if (edit == null) {
                    if (repo.punyaAksesPremium()) panelStiker.alih else ({ error = "Kirim foto dan stiker khusus Premium." })
                } else null,
                fokus = panelStiker.fokus,
                onFokusTeks = panelStiker.keKeyboard,
            )
            // Panel stiker duduk di bawah kolom tulis, menggantikan keyboard.
            if (panelStiker.terbuka && edit == null) {
                com.kyora.app.ui.components.StikerPanel(panelStiker.tinggi) { url -> kirim(url) }
            }
            }

            if (adaLampiran) {
                Text(
                    if (semuaTerunggah) "Foto siap dikirim" else "Tunggu sampai foto selesai diunggah",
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

    // Konfirmasi hapus pesan.
    hapusPesan?.let { target ->
        com.kyora.app.ui.components.KyoraAlertDialog(
            onDismissRequest = { hapusPesan = null },
            containerColor = com.kyora.app.ui.theme.KacaDialog,
            shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
            title = { Text("Hapus pesan ini?", color = KyoraForeground, fontSize = 15.sp, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Pesan ini akan hilang untuk KAMU dan untuk lawan bicaramu, termasuk dari " +
                        "daftar notifikasinya.",
                    color = KyoraMutedForeground,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                )
            },
            bahaya = true,
            confirmButton = {
                TextButton(onClick = {
                    val id = target.id
                    hapusPesan = null
                    scope.launch {
                        repo.deleteInbox(id).onSuccess {
                            // Buang dari daftar di layar DAN dari salinan cache.
                            //
                            // Tanpa ini pesan yang sudah dihapus bisa muncul lagi: saat layar
                            // dibuka ulang, `muat()` menampilkan isi cache lebih dulu, dan kalau
                            // pengambilan dari server gagal (jaringan putus / lambat), pesan
                            // lama itu tetap terlihat seolah penghapusan tidak terjadi.
                            pesan = pesan.filterNot { it.id == id }
                            repo.cloud.simpanCachePesanDm(peerId, pesan)
                            muat()
                        }
                    }
                }) {
                    Text("Hapus", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { hapusPesan = null }) {
                    Text("Batal", color = KyoraMutedForeground)
                }
            },
        )
    }

    // Konfirmasi hapus seluruh percakapan.
    if (hapusPercakapan) {
        com.kyora.app.ui.components.KyoraAlertDialog(
            onDismissRequest = { hapusPercakapan = false },
            containerColor = com.kyora.app.ui.theme.KacaDialog,
            shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
            title = { Text("Hapus seluruh percakapan?", color = KyoraForeground, fontSize = 15.sp, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Semua pesan dengan ${lawan?.displayName ?: peerName} akan dihapus untuk kedua pihak, " +
                        "termasuk dari daftar notifikasi. Ini tidak bisa dibatalkan.",
                    color = KyoraMutedForeground,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                )
            },
            bahaya = true,
            confirmButton = {
                TextButton(onClick = {
                    hapusPercakapan = false
                    scope.launch {
                        repo.deleteChatThread(peerId)
                            .onSuccess {
                                // Buang salinan cache supaya percakapan yang sudah dihapus tidak
                                // sempat muncul lagi saat layar dibuka ulang.
                                repo.cloud.hapusCachePesanDm(peerId)
                                muat()
                            }
                            .onFailure { error = it.message }
                    }
                }) {
                    Text("Hapus semua", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { hapusPercakapan = false }) {
                    Text("Batal", color = KyoraMutedForeground)
                }
            },
        )
    }

    // Tampilan penuh gambar: menekan gambar membuka di sini, bukan ke peramban.
    lihatPenuh?.let { url ->
        Dialog(
            onDismissRequest = { lihatPenuh = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.96f))
                    .clickable { lihatPenuh = null },
                contentAlignment = Alignment.Center,
            ) {
                AsyncImage(
                    model = url,
                    contentDescription = "Gambar penuh",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                )
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(18.dp)
                        .size(38.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.14f))
                        .clickable { lihatPenuh = null },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(KyoraIcons.Close, contentDescription = "Tutup", tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

/* ---------------------------------------------------------------------------------- cuplikan ---- */

/** Cuplikan singkat sebuah pesan, dipakai sebagai kutipan balasan. */
private fun cuplikan(item: InboxItem): String =
    if (item.images.isNotEmpty()) {
        if (item.images.size > 1) "${item.images.size} foto" else "Foto"
    } else {
        // Lewat penyaring yang sama supaya alamat gambar tak pernah muncul sebagai teks.
        ringkasPesan(item.body)
    }
