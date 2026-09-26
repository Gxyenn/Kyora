// `combinedClickable` (tekan lama) dan `HorizontalPager` (geser gambar) masih ditandai
// eksperimental di Compose Foundation. Opt-in ini disengaja: keduanya stabil dipakai dan tidak
// ada penggantinya untuk kebutuhan "tekan lama" dan "geser antar gambar".
@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.kyora.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import androidx.compose.material3.AlertDialog
import com.kyora.app.data.ChatPeer
import com.kyora.app.KyoraApplication
import com.kyora.app.data.ImageUpload
import com.kyora.app.data.InboxItem
import com.kyora.app.data.UserRole
import com.kyora.app.ui.components.AdminBadge
import com.kyora.app.ui.components.KyoraTopBar
import com.kyora.app.ui.components.UserAvatar
import com.kyora.app.ui.components.kyoraBackdropBrush
import com.kyora.app.ui.components.waktuRingkas
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraAccent
import com.kyora.app.ui.theme.KyoraChatAccent
import com.kyora.app.ui.theme.KyoraChatFrom
import com.kyora.app.ui.theme.KyoraChatTo
import com.kyora.app.ui.theme.KyoraBackground
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraInput
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraRose
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Percakapan pribadi antara pengguna dan pemilik aplikasi.
 *
 * Aturan yang berlaku (dijaga server, bukan hanya tampilan):
 *
 *  • Pengguna biasa hanya bisa mengirim **ke pemilik** — tidak ada jalur pengguna ke pengguna.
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
) {
    val repo = KyoraApplication.repo
    // Admin/Developer boleh menghapus pesan siapa pun; aturan yang sama ditegakkan server.
    val isAdmin = repo.currentUser?.role == com.kyora.app.data.UserRole.ADMIN
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var pesan by remember { mutableStateOf<List<InboxItem>>(emptyList()) }
    var draft by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var balas by remember { mutableStateOf<InboxItem?>(null) }
    var lihatPenuh by remember { mutableStateOf<String?>(null) }
    // Profil lawan bicara diambil dari server: nama, foto, email. Tanpa ini header bisa
    // menampilkan id mentah atau "Pengguna" saat percakapan dibuka dari notifikasi.
    var lawan by remember { mutableStateOf<ChatPeer?>(null) }
    var hapusPesan by remember { mutableStateOf<InboxItem?>(null) }
    var hapusPercakapan by remember { mutableStateOf(false) }

    // Lampiran yang belum dikirim. Ditampilkan di atas kolom tulis; berkasnya baru diunggah
    // ketika kamu menekan kirim.
    val lampiran = remember { mutableStateListOf<Lampiran>() }

    suspend fun muat() {
        repo.cloud.chatThread(peerId)
            .onSuccess { daftar ->
                // Selalu urutkan dari terlama ke terbaru, apa pun urutan dari server — supaya
                // pesan terbaru pasti berada di paling bawah.
                pesan = daftar.sortedBy { it.createdAt }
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
            uris.take(sisaSlot).forEach { uri ->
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

    LaunchedEffect(peerId) {
        muat()
        runCatching { repo.markInboxRead() }
        while (true) {
            delay(8_000)
            muat()
        }
    }

    // Selalu turun ke pesan terbaru saat daftar bertambah.
    LaunchedEffect(pesan.size, lampiran.size) {
        if (pesan.isNotEmpty()) listState.animateScrollToItem(pesan.lastIndex)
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
    val bisaKirim = !sending && cooldown <= 0 && (draft.isNotBlank() || adaLampiran)

    fun kirim() {
        if (!bisaKirim) return
        val teks = draft.trim()
        val kutipan: InboxItem? = balas
        val akanDikirim = lampiran.toList()
        draft = ""
        balas = null
        sending = true
        error = null
        scope.launch {
            var gagal = false
            // 1) Unggah semua lampiran lebih dulu. Yang berhasil dikumpulkan URL-nya.
            val urlTerkumpul = mutableListOf<String>()
            akanDikirim.forEach { item ->
                val idx = lampiran.indexOfFirst { it.uri == item.uri }
                ImageUpload.upload(context, item.uri) { progres ->
                    if (idx >= 0) lampiran[idx] = lampiran[idx].copy(progres = progres)
                }
                    .onSuccess { url ->
                        urlTerkumpul.add(url)
                        if (idx >= 0) lampiran[idx] = lampiran[idx].copy(progres = 1f, selesai = true)
                    }
                    .onFailure { err ->
                        gagal = true
                        if (idx >= 0) lampiran[idx] = lampiran[idx].copy(error = err.message)
                    }
            }

            // Hapus yang sudah berhasil dari daftar lampiran.
            lampiran.removeAll { it.selesai }
            // Sisakan yang gagal supaya bisa dicoba lagi.
            if (gagal) {
                error = "Sebagian gambar gagal diunggah. Coba kirim lagi."
                sending = false
                return@launch
            }

            // 2) Kirim sebagai SATU pesan.
            //
            // Semua gambar masuk ke baris pertama (`#imgs url|url`), dan keterangan teksnya
            // menempel di baris berikutnya. Jadi mengirim dua foto + tulisan menghasilkan satu
            // gelembung berisi gambar yang bisa digeser dan satu keterangan di bawahnya — bukan
            // tiga pesan terpisah yang berjatuhan.
            val isi = when {
                urlTerkumpul.isNotEmpty() -> {
                    val kepala = InboxItem.ImagesMark + urlTerkumpul.joinToString("|")
                    if (teks.isNotBlank()) "$kepala\n$teks" else kepala
                }
                else -> teks
            }

            if (isi.isNotBlank()) {
                repo.sendChat(
                    body = isi,
                    // Tujuan selalu lawan bicara: chat antar-pengguna dibuka sejak Kyora v2,
                    // dan "Chat Developer" hanyalah percakapan dengan akun Developer.
                    to = peerId,
                    replyId = kutipan?.id,
                    replyPreview = kutipan?.let { cuplikan(it) },
                ).onFailure { error = it.message }
            }

            sending = false
            muat()
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(kyoraBackdropBrush()),
    ) {
        val namaLawan = lawan?.name ?: peerName
        val emailLawan = lawan?.email.orEmpty()

        KyoraTopBar(
            title = namaLawan,
            // Subjudul memakai email (bukan id mentah), dan hanya kalau memang ada. Email hanya
            // dikirim server untuk Developer atau akun sendiri — untuk pengguna biasa kosong.
            subtitle = when {
                emailLawan.isNotBlank() -> emailLawan
                lawan?.role == com.kyora.app.data.UserRole.ADMIN -> "Admin Kyora"
                else -> "Percakapan pribadi"
            },
            onBack = onBack,
            // Jalan pintas ke kartu profil: sama seperti saat nama di komentar ditekan.
            actions = {
                Box(
                    Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(KyoraCard)
                        .clickable { onOpenProfile(peerId) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        KyoraIcons.Person,
                        contentDescription = "Profil $namaLawan",
                        tint = KyoraForeground,
                        modifier = Modifier.size(16.dp),
                    )
                }
            },
        )

        // Baris identitas lawan bicara.
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable { onOpenProfile(peerId) },
            ) {
                UserAvatar(lawan?.avatarUrl ?: peerAvatar, namaLawan, size = 26.dp)
            }
            Spacer(Modifier.width(8.dp))
            Text(
                "Percakapan dengan $namaLawan",
                color = KyoraMutedForeground,
                fontSize = 10.5.sp,
            )
            if (lawan?.role == com.kyora.app.data.UserRole.ADMIN) {
                Spacer(Modifier.width(6.dp))
                AdminBadge(size = 13.dp)
            }
            lawan?.tag?.takeIf { it.isNotBlank() }?.let { label ->
                Spacer(Modifier.width(6.dp))
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(KyoraAccent.copy(alpha = 0.16f))
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                ) {
                    Text(
                        label.uppercase(),
                        color = KyoraAccent,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Black,
                    )
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (pesan.isEmpty()) {
                item {
                    Box(
                        Modifier.fillMaxWidth().padding(top = 60.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "Belum ada pesan. Mulai percakapan dengan $namaLawan di bawah.",
                            color = KyoraMutedForeground,
                            fontSize = 11.5.sp,
                        )
                    }
                }
            }
            items(pesan, key = { it.id }) { item ->
                // Arah ditentukan dari lawan bicara: percakapan ini hanya berisi dua orang, jadi
                // pesan yang BUKAN dari lawan bicara berarti pesan kita. Cara ini tahan terhadap
                // perbedaan id (mis. baris pengguna yang pernah berpindah id karena email sama),
                // sehingga pesan kita tidak pernah salah tampil di sisi kiri.
                val dariAku = if (item.fromId.isNotBlank()) item.fromId != peerId
                else item.fromId == aku?.id
                Bubble(
                    item = item,
                    dariAku = dariAku,
                    onReply = { balas = item },
                    onOpenImage = { url -> lihatPenuh = url },
                    onOpenAuthor = { onOpenProfile(item.fromId) },
                    // Setiap orang boleh menghapus pesannya sendiri; Developer boleh menghapus
                    // pesan siapa pun. Server menegakkan aturan yang sama, jadi tampilan ini
                    // hanya menyembunyikan tombol yang memang tidak akan berhasil.
                    onDelete = if (isAdmin || dariAku) ({ hapusPesan = item }) else null,
                )
            }
        }

        error?.let {
            Text(
                it,
                color = KyoraRose,
                fontSize = 10.5.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
            )
        }

        /* ------------------------------------------------------------ lampiran & kolom tulis ---- */

        Column(
            Modifier
                .fillMaxWidth()
                // SATU sumber inset untuk keyboard dan navbar. Sebelumnya dua padding dipasang
                // sekaligus — `imePadding()` di kolom induk DAN `navigationBarsPadding()` di sini.
                // Saat keyboard muncul, tinggi keyboard sudah mencakup navbar, jadi ruangnya
                // terhitung dua kali dan tata letak chat berantakan. `union` mengambil yang
                // terbesar: keyboard saat terbuka, navbar saat tertutup.
                .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            // Lampiran menunggu dikirim — berada DI ATAS kolom tulis, dan belum terkirim.
            if (adaLampiran) {
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    lampiran.forEach { item ->
                        LampiranPreview(
                            item = item,
                            onRemove = { lampiran.remove(item) },
                        )
                    }
                }
            }

            // Kutipan pesan yang dibalas, dengan tombol batal.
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
                            "Membalas ${target.fromName}",
                            color = KyoraChatAccent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            cuplikan(target),
                            color = KyoraMutedForeground,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Box(
                        Modifier
                            .size(26.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { balas = null },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(KyoraIcons.Close, contentDescription = "Batal membalas", tint = KyoraRose, modifier = Modifier.size(14.dp))
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                // Tombol lampiran: tanda plus, bukan ikon film.
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(KyoraCard)
                        .border(1.dp, KyoraBorder, RoundedCornerShape(15.dp))
                        .clickable(enabled = !sending && lampiran.size < ImageUpload.MAKS_GAMBAR) {
                            pilihGambar.launch("image/*")
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        KyoraIcons.Plus,
                        contentDescription = "Lampirkan gambar",
                        tint = if (lampiran.size < ImageUpload.MAKS_GAMBAR) KyoraForeground else KyoraMutedForeground,
                        modifier = Modifier.size(19.dp),
                    )
                }
                Spacer(Modifier.width(8.dp))

                Box(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(KyoraInput)
                        .border(1.dp, KyoraBorder, RoundedCornerShape(16.dp))
                        .padding(horizontal = 13.dp, vertical = 11.dp),
                ) {
                    if (draft.isBlank()) {
                        Text(
                            when {
                                cooldown > 0 -> "Tunggu $cooldown detik…"
                                balas != null -> "Tulis balasan…"
                                adaLampiran -> "Tambahkan keterangan (opsional)…"
                                else -> "Tulis pesan…"
                            },
                            color = KyoraMutedForeground, fontSize = 12.sp,
                        )
                    }
                    BasicTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        textStyle = TextStyle(color = KyoraForeground, fontSize = 12.5.sp),
                        cursorBrush = SolidColor(KyoraChatAccent),
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Spacer(Modifier.width(9.dp))

                Box(
                    Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(if (bisaKirim) KyoraChatAccent else KyoraCard)
                        .border(1.dp, if (bisaKirim) KyoraChatAccent else KyoraBorder, RoundedCornerShape(15.dp))
                        .clickable(enabled = bisaKirim) { kirim() },
                    contentAlignment = Alignment.Center,
                ) {
                    if (sending) {
                        com.kyora.app.ui.components.KyoraFaceLoadingRing(size = 32.dp)
                    } else if (cooldown > 0) {
                        Text("$cooldown", color = KyoraMutedForeground, fontSize = 12.sp, fontWeight = FontWeight.Black)
                    } else {
                        Icon(
                            KyoraIcons.Send,
                            contentDescription = "Kirim",
                            tint = if (bisaKirim) KyoraForeground else KyoraMutedForeground,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            // Keterangan batas: memberi tahu aturannya sebelum pengguna memilih gambar.
            Text(
                "Lampiran: maksimal ${ImageUpload.MAKS_GAMBAR} gambar — otomatis diperkecil " +
                    "ke ${ImageUpload.MAKS_DIMENSI}px saat dikirim" +
                    if (adaLampiran) " · ${lampiran.size}/${ImageUpload.MAKS_GAMBAR} dipilih" else "",
                color = KyoraMutedForeground.copy(alpha = 0.85f),
                fontSize = 9.5.sp,
                modifier = Modifier.padding(top = 7.dp),
            )
        }
    }

    // Konfirmasi hapus pesan.
    hapusPesan?.let { target ->
        AlertDialog(
            onDismissRequest = { hapusPesan = null },
            containerColor = KyoraCard,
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
            confirmButton = {
                TextButton(onClick = {
                    val id = target.id
                    hapusPesan = null
                    scope.launch {
                        repo.deleteInbox(id).onSuccess { muat() }
                    }
                }) {
                    Text("Hapus", color = KyoraRose, fontWeight = FontWeight.Bold)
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
        AlertDialog(
            onDismissRequest = { hapusPercakapan = false },
            containerColor = KyoraCard,
            title = { Text("Hapus seluruh percakapan?", color = KyoraForeground, fontSize = 15.sp, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Semua pesan dengan ${lawan?.name ?: peerName} akan dihapus untuk kedua pihak, " +
                        "termasuk dari daftar notifikasi. Ini tidak bisa dibatalkan.",
                    color = KyoraMutedForeground,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    hapusPercakapan = false
                    scope.launch {
                        repo.deleteChatThread(peerId)
                            .onSuccess { muat() }
                            .onFailure { error = it.message }
                    }
                }) {
                    Text("Hapus semua", color = KyoraRose, fontWeight = FontWeight.Bold)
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

/* ------------------------------------------------------------------------------ lampiran ---- */

/** Satu lampiran yang menunggu dikirim. */
private data class Lampiran(
    val uri: Uri,
    val ukuran: Long,
    val progres: Float = 0f,
    val selesai: Boolean = false,
    val error: String? = null,
)

/**
 * Pratinjau lampiran di atas kolom tulis: gambar kecil, ukuran berkas, progres unggah, dan tombol
 * buang. Karena berada di daftar ini (bukan langsung terkirim), kamu masih bisa menambah pesan.
 */
@Composable
private fun LampiranPreview(item: Lampiran, onRemove: () -> Unit) {
    Box(
        Modifier
            .size(72.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(KyoraCard)
            .border(
                1.dp,
                when {
                    item.error != null -> KyoraRose.copy(alpha = 0.7f)
                    item.progres > 0f -> KyoraPrimary.copy(alpha = 0.6f)
                    else -> KyoraBorder
                },
                RoundedCornerShape(14.dp),
            ),
    ) {
        AsyncImage(
            model = item.uri,
            contentDescription = "Lampiran",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        if (item.progres > 0f && !item.selesai) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center,
            ) {
                com.kyora.app.ui.components.KyoraFaceLoadingRing(size = 34.dp)
            }
        }

        if (item.error != null) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .padding(4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "Gagal",
                    color = KyoraRose,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        // Tombol buang, selalu terlihat supaya tidak ada yang "terjebak" terkirim.
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .padding(3.dp)
                .size(20.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.Black.copy(alpha = 0.62f))
                .clickable(enabled = !item.selesai) { onRemove() },
            contentAlignment = Alignment.Center,
        ) {
            Icon(KyoraIcons.Close, contentDescription = "Buang lampiran", tint = Color.White, modifier = Modifier.size(12.dp))
        }

        // Ukuran berkas, supaya jelas berapa yang akan diunggah.
        Box(
            Modifier
                .align(Alignment.BottomStart)
                .padding(3.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.Black.copy(alpha = 0.62f))
                .padding(horizontal = 5.dp, vertical = 1.dp),
        ) {
            Text(
                if (item.ukuran > 0) "${item.ukuran / (1024 * 1024)} MB" else "? MB",
                color = Color.White,
                fontSize = 8.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

/* -------------------------------------------------------------------------------- gelembung ---- */

/** Cuplikan singkat sebuah pesan untuk kutipan balasan. */
private fun cuplikan(item: InboxItem): String =
    when {
        item.imageUrl != null -> "Gambar"
        item.body.isBlank() -> "Pesan"
        item.body.length <= 90 -> item.body
        else -> item.body.take(90) + "…"
    }

/**
 * Satu gelembung pesan.
 *
 * Arah dibedakan oleh tiga hal sekaligus supaya tidak ambigu: posisi (kanan/kiri), warna (aksen
 * lembut untuk pesan sendiri, permukaan netral untuk lawan), dan bentuk sudut. Isinya bisa teks,
 * gambar, dan/atau kutipan pesan yang dibalas.
 */
@Composable
private fun Bubble(
    item: InboxItem,
    dariAku: Boolean,
    onReply: () -> Unit,
    onOpenImage: (String) -> Unit,
    /** Membuka kartu profil pengirim (ketuk nama atau fotonya). */
    onOpenAuthor: () -> Unit = {},
    onDelete: (() -> Unit)? = null,
) {
    val bentuk = RoundedCornerShape(
        topStart = 18.dp,
        topEnd = 18.dp,
        bottomStart = if (dariAku) 18.dp else 6.dp,
        bottomEnd = if (dariAku) 6.dp else 18.dp,
    )
    val gambarList = item.images
    val teks = item.displayText
    val adaGambar = gambarList.isNotEmpty()

    // Geser kiri/kanan untuk membalas, tekan lama untuk menu aksi.
    var geser by remember { mutableFloatStateOf(0f) }
    var menu by remember { mutableStateOf(false) }
    val batasGeser = with(LocalDensity.current) { 92.dp.toPx() }
    val papanKlip = LocalClipboardManager.current

    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = if (dariAku) Arrangement.End else Arrangement.Start,
    ) {
        if (!dariAku) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable { onOpenAuthor() },
            ) {
                UserAvatar(item.fromAvatar, item.fromName, size = 28.dp)
            }
            Spacer(Modifier.width(8.dp))
        }

        Column(
            Modifier.fillMaxWidth(0.82f),
            horizontalAlignment = if (dariAku) Alignment.End else Alignment.Start,
        ) {
            // Nama pengirim + centang biru (bila dia admin) hanya di sisi lawan.
            if (!dariAku) {
                Row(
                    // Nama pengirim bisa diketuk: membuka kartu profilnya — sama seperti di
                    // komentar, jadi tidak ada dua cara berbeda untuk hal yang sama.
                    Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onOpenAuthor() },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        item.fromName,
                        color = KyoraMutedForeground,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    // Centang biru mengikuti PERAN ASLI pengirim (disimpan saat pesan dibuat),
                    // jadi admin mana pun tampil dengan centang — bukan hanya pemilik.
                    if (item.fromRole == UserRole.ADMIN.wire) {
                        Spacer(Modifier.width(4.dp))
                        AdminBadge(size = 13.dp)
                    }
                    if (item.fromTag.isNotBlank()) {
                        Spacer(Modifier.width(5.dp))
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .background(KyoraAccent.copy(alpha = 0.16f))
                                .padding(horizontal = 6.dp, vertical = 1.dp),
                        ) {
                            Text(
                                item.fromTag.uppercase(),
                                color = KyoraAccent,
                                fontSize = 7.5.sp,
                                fontWeight = FontWeight.Black,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
            }

            // Pembungkus gestur: geser ke kiri/kanan untuk membalas pesan ini (berlaku juga
            // untuk pesan sendiri), dan ikon balas muncul mengikuti besar geseran.
            Box(
                Modifier
                    .graphicsLayer { translationX = geser * 0.32f }
                    .pointerInput(item.id) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                if (kotlin.math.abs(geser) > batasGeser * 0.45f) onReply()
                                geser = 0f
                            },
                            onDragCancel = { geser = 0f },
                        ) { _, delta ->
                            geser = (geser + delta).coerceIn(-batasGeser, batasGeser)
                        }
                    },
            ) {
                val alfaBalas = (kotlin.math.abs(geser) / batasGeser).coerceIn(0f, 1f)
                if (alfaBalas > 0.04f) {
                    Icon(
                        KyoraIcons.Reply,
                        contentDescription = null,
                        tint = KyoraChatAccent.copy(alpha = alfaBalas),
                        modifier = Modifier
                            .align(if (geser > 0) Alignment.CenterStart else Alignment.CenterEnd)
                            .size(18.dp),
                    )
                }

                Box(
                    Modifier
                        .clip(bentuk)
                        // Tekan lama pada pesan memunculkan daftar aksi (balas, salin, hapus) —
                        // bukan tombol kecil yang selalu menempel di tiap pesan.
                        .combinedClickable(
                            onClick = { },
                            onLongClick = { menu = true },
                        )
                        .background(
                            if (dariAku) {
                                // Warna percakapan: biru → ungu, senada VelyStream.
                                Brush.linearGradient(
                                    listOf(
                                        KyoraChatFrom.copy(alpha = 0.34f),
                                        KyoraChatTo.copy(alpha = 0.22f),
                                    ),
                                )
                            } else {
                                Brush.linearGradient(listOf(KyoraCard, KyoraCard))
                            },
                        )
                        .border(
                            1.dp,
                            if (dariAku) KyoraChatAccent.copy(alpha = 0.45f) else KyoraBorder,
                            bentuk,
                        )
                        .padding(if (adaGambar) 5.dp else 12.dp),
                ) {
                    Column {
                    // Kutipan pesan yang dibalas.
                    if (item.isReplying) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(bottom = if (adaGambar) 6.dp else 8.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(Color.Black.copy(alpha = 0.22f))
                                .padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier
                                    .width(3.dp)
                                    .height(22.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(KyoraChatAccent),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                item.replyPreview.ifBlank { "Pesan" },
                                color = KyoraMutedForeground,
                                fontSize = 10.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    if (gambarList.size == 1) {
                        val satu = gambarList.first()
                        AsyncImage(
                            model = satu,
                            contentDescription = "Gambar dari ${item.fromName}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 260.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .combinedClickable(
                                    onClick = { onOpenImage(satu) },
                                    onLongClick = { menu = true },
                                ),
                        )
                    } else if (gambarList.size > 1) {
                        // Lebih dari satu gambar = satu carousel yang digeser, bukan beberapa
                        // pesan terpisah. Ada penanda "1/2" supaya jelas masih ada gambar lain.
                        val pager = rememberPagerState(pageCount = { gambarList.size })
                        Box(Modifier.fillMaxWidth()) {
                            HorizontalPager(state = pager, modifier = Modifier.fillMaxWidth()) { halaman ->
                                AsyncImage(
                                    model = gambarList[halaman],
                                    contentDescription = "Gambar ${halaman + 1} dari ${gambarList.size}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 260.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .combinedClickable(
                                            onClick = { onOpenImage(gambarList[halaman]) },
                                            onLongClick = { menu = true },
                                        ),
                                )
                            }
                            Box(
                                Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(8.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.Black.copy(alpha = 0.55f))
                                    .padding(horizontal = 7.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    "${pager.currentPage + 1}/${gambarList.size}",
                                    color = Color.White,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }

                    if (teks.isNotBlank()) {
                        Text(
                            teks,
                            color = KyoraForeground,
                            fontSize = 12.5.sp,
                            lineHeight = 18.sp,
                            // Keterangan menyatu dengan gambarnya: masih di dalam gelembung yang
                            // sama, hanya diberi sedikit jarak.
                            modifier = if (adaGambar) Modifier.padding(start = 7.dp, end = 7.dp, top = 7.dp, bottom = 4.dp) else Modifier,
                        )
                    }

                    // Daftar aksi tekan-lama.
                    DropdownMenu(
                        expanded = menu,
                        onDismissRequest = { menu = false },
                        containerColor = KyoraCard,
                    ) {
                        DropdownMenuItem(
                            text = { Text("Balas", color = KyoraForeground, fontSize = 12.5.sp) },
                            leadingIcon = {
                                Icon(KyoraIcons.Reply, contentDescription = null, tint = KyoraChatAccent, modifier = Modifier.size(16.dp))
                            },
                            onClick = {
                                menu = false
                                onReply()
                            },
                        )
                        if (teks.isNotBlank()) {
                            DropdownMenuItem(
                                text = { Text("Salin teks", color = KyoraForeground, fontSize = 12.5.sp) },
                                leadingIcon = {
                                    Icon(KyoraIcons.ContentCopy, contentDescription = null, tint = KyoraMutedForeground, modifier = Modifier.size(16.dp))
                                },
                                onClick = {
                                    menu = false
                                    papanKlip.setText(AnnotatedString(teks))
                                },
                            )
                        }
                        if (onDelete != null) {
                            DropdownMenuItem(
                                text = { Text("Hapus", color = KyoraRose, fontSize = 12.5.sp) },
                                leadingIcon = {
                                    Icon(KyoraIcons.DeleteSweep, contentDescription = null, tint = KyoraRose, modifier = Modifier.size(16.dp))
                                },
                                onClick = {
                                    menu = false
                                    onDelete()
                                },
                            )
                        }
                    }
                }
            }
            }

            Spacer(Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (gambarList.size > 1) {
                    Text("${gambarList.size} gambar · ", color = KyoraMutedForeground.copy(alpha = 0.85f), fontSize = 9.sp)
                } else if (adaGambar) {
                    Text("Gambar · ", color = KyoraMutedForeground.copy(alpha = 0.85f), fontSize = 9.sp)
                }
                Text(
                    (if (dariAku) "Kamu · " else "") + waktuRingkas(item.createdAt),
                    color = KyoraMutedForeground.copy(alpha = 0.85f),
                    fontSize = 9.sp,
                )
                // Aksi tidak lagi berupa tombol kecil di tiap pesan: geser pesan untuk membalas,
                // atau tekan lama untuk daftar aksi (Balas / Salin / Hapus).
                Spacer(Modifier.width(5.dp))
                Icon(
                    KyoraIcons.Reply,
                    contentDescription = null,
                    tint = KyoraChatAccent.copy(alpha = 0.55f),
                    modifier = Modifier.size(10.dp),
                )
                Spacer(Modifier.width(3.dp))
                Text(
                    "geser untuk balas",
                    color = KyoraMutedForeground.copy(alpha = 0.7f),
                    fontSize = 8.5.sp,
                )
            }
        }
    }
}
