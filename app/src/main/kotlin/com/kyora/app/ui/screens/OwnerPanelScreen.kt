package com.kyora.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.AlertDialog
import kotlinx.coroutines.delay
import com.kyora.app.BuildConfig
import com.kyora.app.KyoraApplication
import com.kyora.app.data.AccountConfig
import com.kyora.app.data.AdminEntry
import com.kyora.app.ui.components.FilterKataPanel
import com.kyora.app.ui.components.IconProfilManager
import com.kyora.app.data.AppUpdate
import com.kyora.app.data.AppUser
import com.kyora.app.data.BanEntry
import com.kyora.app.data.BroadcastPopup
import com.kyora.app.data.MaintenanceState
import com.kyora.app.data.SocialLink
import com.kyora.app.data.StaffRequest
import com.kyora.app.data.UserRole
import com.kyora.app.data.censorImageBody
import com.kyora.app.ui.components.KyoraFaceAvatar
import com.kyora.app.ui.components.KyoraTopBar
import com.kyora.app.ui.components.UserAvatar
import com.kyora.app.ui.components.UserPickerSheet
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
import com.kyora.app.ui.theme.KyoraSuccess
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import com.kyora.app.ui.theme.kacaCair

/** Pilihan label cepat saat mengangkat admin. */
private val TAG_ADMIN = listOf("Moderator", "Admin", "Kurator", "Editor", "Panel", "Developer")

/**
 * **Panel Developer** — terbuka untuk pemilik asli dan semua admin. Admin otomatis punya akses
 * panelnya sendiri begitu diangkat; bagian yang sensitif (mode perawatan, hapus semua data,
 * komentar & ikon profil khusus) tetap hanya tampil untuk Developer.
 *
 * Susunannya dibagi empat tab supaya tidak menjadi satu gulungan panjang yang sulit dicari:
 *
 *  • **Ringkasan** — identitas, keadaan aplikasi sekilas, dan tindakan yang sering dipakai.
 *  • **Pengguna** — mengangkat admin (dengan label) dan memblokir akun.
 *  • **Chat** — melihat & membuka **Chat Global** (room-nya dibuat otomatis oleh backend).
 *  • **Konten** — tautan sosial dan popup pengumuman.
 *  • **Sistem** — mode perawatan (khusus Dev) dan rilis aplikasi.
 *
 * Pemilihan akun dilakukan lewat **sheet pencarian** ([UserPickerSheet]) yang bisa dimuat bertahap,
 * karena daftar akun bisa panjang dan mencarinya di dalam panel sangat melelahkan.
 */
private enum class PanelTab(val label: String, val icon: ImageVector) {
    Ringkasan("Ringkasan", KyoraIcons.Info),
    Pengguna("Pengguna", KyoraIcons.Person),
    Konten("Konten", KyoraIcons.NewReleases),
    Sistem("Sistem", KyoraIcons.Settings),
}

@Composable
fun OwnerPanelScreen(
    onBack: () -> Unit,
    onOpenUpdate: (AppUpdate) -> Unit,
) {
    val repo = KyoraApplication.repo
    val scope = rememberCoroutineScope()
    val config = repo.remoteConfig
    val aku = repo.currentUser
    val ownerAsli = AccountConfig.isOwner(aku?.email)
    // Developer juga berhak atas seluruh tab & fitur spesial panel — berbeda dari admin biasa.
    // Developer penuh: pemilik asli, is_developer dari server, ATAU berlabel "Developer"
    // (jaring pengaman kalau kolom is_developer belum ter-set di database).
    val devPenuh = ownerAsli || aku?.isDeveloper == true || aku?.tag?.trim().equals("Developer", ignoreCase = true) == true

    // Status identitas selalu segar: tarik dari server saat layar dibuka, untuk SIAPA PUN.
    // Ini krusial — cache lokal bisa belum membawa is_developer / email tepat saat aplikasi
    // baru dibuka, dan tanpa ini panel salah menolak Developer asli.
    LaunchedEffect(Unit) {
        repo.sinkronkanIdentitas()
    }

    // Gerbang: panel ini hanya untuk Developer. Admin biasa diarahkan ke Panel Admin terpisah.
    // Penting: kalau identitas BELUM ter-load (aku == null), TAMPILKAN MEMUAT — jangan menolak.
    // Dulu keadaan "belum ter-load" ikut jatuh ke layar penolakan, itulah yang membuat
    // Developer asli sempat melihat "hanya khusus Developer" padahal akunnya benar.
    if (aku == null) {
        Column(
            Modifier
                .fillMaxSize()
                .background(KyoraBackground)
                .statusBarsPadding(),
        ) {
            KyoraTopBar(title = "Panel Developer", onBack = onBack)
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = KyoraPrimary, strokeWidth = 2.dp)
                    Spacer(Modifier.height(10.dp))
                    Text("Memuat identitas…", color = KyoraMutedForeground, fontSize = 11.sp)
                }
            }
        }
        return
    }
    if (!devPenuh) {
        Column(
            Modifier
                .fillMaxSize()
                .background(KyoraBackground)
                .statusBarsPadding(),
        ) {
            KyoraTopBar(title = "Panel Developer", onBack = onBack)
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
                    Icon(
                        KyoraIcons.AdminPanelSettings,
                        contentDescription = null,
                        tint = KyoraMutedForeground,
                        modifier = Modifier.size(40.dp),
                    )
                    Spacer(Modifier.height(12.dp))
                    Text("Khusus Developer", color = KyoraForeground, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Panel ini hanya bisa dibuka Developer. Sebagai admin, kamu punya Panel Admin terpisah di halaman Profil.",
                        color = KyoraMutedForeground,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
            }
        }
        return
    }

    var tab by remember { mutableStateOf(PanelTab.Ringkasan) }
    var note by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    /* ------------------------------------------------------------------------- admin ---- */
    val admins = remember { mutableStateListOf<AdminEntry>() }
    var adminsLoading by remember { mutableStateOf(true) }
    var pilihAdmin by remember { mutableStateOf(false) }
    var kandidatAdmin by remember { mutableStateOf<AppUser?>(null) }
    /** Admin yang sedang diatur gaya badge-nya (khusus pemilik asli). */
    var badgeStyleTarget by remember { mutableStateOf<AdminEntry?>(null) }
    /** Gaya badge yang sedang dipilih di sheet (kode `warna.bentuk.ikon`). */
    var badgeStyleDipilih by remember { mutableStateOf("") }
    var tagAdmin by remember { mutableStateOf(TAG_ADMIN.first()) }
    var tagCustom by remember { mutableStateOf("") }

    suspend fun loadAdmins() {
        adminsLoading = true
        repo.admins()
            .onSuccess { list -> admins.clear(); admins.addAll(list) }
            .onFailure { note = it.message }
        adminsLoading = false
    }

    /* ------------------------------------------------------------------- pemblokiran ---- */
    val daftarBan = remember { mutableStateListOf<BanEntry>() }
    var pilihBan by remember { mutableStateOf(false) }
    var banUntuk by remember { mutableStateOf<AppUser?>(null) }
    var alasanBan by remember { mutableStateOf("") }
    var durasiBan by remember { mutableStateOf(BAN_DURATIONS[2].label) }
    // Tap pada baris daftar blokir membuka DETAIL, bukan langsung mencabut. Sebelumnya tap di
    // baris langsung mencabut blokir — tindakan yang tidak bisa dibatalkan dan mudah tersentuh.
    var detailBan by remember { mutableStateOf<BanEntry?>(null) }
    var cabutBan by remember { mutableStateOf<BanEntry?>(null) }

    // Cabut admin: dijalankan dari DIALOG Ya/Tidak, bukan langsung saat baris ditekan.
    //
    // Sebelumnya mengetuk "Cabut" langsung mencabut status admin — tanpa tanya-tanya, dan
    // tanpa jalan pintas untuk membatalkan. Mencabut akses orang lain tidak boleh terjadi
    // terjadi diam-diam, jadi pencabutan selalu ditanyakan lebih dulu.
    var cabutAdmin by remember { mutableStateOf<AdminEntry?>(null) }

    suspend fun loadBans() {
        repo.bans().onSuccess { list -> daftarBan.clear(); daftarBan.addAll(list) }
    }

    /* ------------------------------------------------- persetujuan admin (antrean) ---- */
    // Admin biasa tidak langsung mengangkat admin / memblokir. Permintaannya mengantre di sini
    // dan baru berlaku setelah Developer menekan Setujui.
    val permintaan = remember { mutableStateListOf<StaffRequest>() }
    var permintaanLoading by remember { mutableStateOf(true) }

    suspend fun loadPermintaan() {
        permintaanLoading = true
        repo.staffRequests("pending")
            .onSuccess { list -> permintaan.clear(); permintaan.addAll(list) }
            .onFailure { note = it.message }
        permintaanLoading = false
    }


    /* -------------------------------------------------------------------- pengguna ---- */
    // Daftar akun dipakai untuk statistik "Akun terdaftar" di tab Ringkasan. Bagian chat pribadi
    // sudah dihapus karena percakapan sekarang ditangani Chat Manager.
    val pengguna = remember { mutableStateListOf<AppUser>() }

    /* --------------------------------------------------------------- hapus semua data ---- */
    var hapusDialog by remember { mutableStateOf(false) }
    var konfirmasiHapus by remember { mutableStateOf("") }

    /* ----------------------------------------------------------------------- sosial ---- */
    // Tautan sosial kini daftar bebas: pemilik mengisi judul + alamatnya sendiri, berapa pun
    // jumlahnya. Baris kosong pertama disediakan supaya bisa langsung mengetik.
    var sosialLinks by remember { mutableStateOf<List<SocialLink>>(emptyList()) }
    var sosialTersimpan by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(config.social) {
        val soc = config.social
        sosialLinks = soc.links.ifEmpty { listOf(SocialLink()) }
        sosialTersimpan = if (soc.isEmpty) null else soc.entries.joinToString(" · ") { it.first }
    }

    /* ------------------------------------------------- komentar developer (khusus Dev) ---- */
    // Komentar yang disematkan di semua episode. Disimpan bersama objek `broadcast`.
    var devKomentarAktif by remember { mutableStateOf(config.devComment.enabled) }
    var devKomentarTeks by remember { mutableStateOf(config.devComment.text) }
    LaunchedEffect(config.devComment) {
        devKomentarAktif = config.devComment.enabled
        devKomentarTeks = config.devComment.text
    }

    /* ------------------------------------------------------------------------- popup ---- */
    var popup by remember { mutableStateOf(config.broadcast) }
    LaunchedEffect(config.broadcast) { popup = config.broadcast }

    /* --------------------------------------------------------------------- perawatan ---- */
    var maintenance by remember { mutableStateOf(config.maintenance) }
    LaunchedEffect(config.maintenance) { maintenance = config.maintenance }
    var durationMinutes by remember { mutableStateOf(0) }

    /* ------------------------------------------------------------------------- rilis ---- */
    var checkingUpdate by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        loadAdmins()
        loadBans()
        loadPermintaan()
        repo.users().onSuccess { list -> pengguna.clear(); pengguna.addAll(list) }
    }

    // Pembaruan berkala: daftar admin, blokir, dan akun ikut berubah tanpa perlu keluar-masuk
    // panel — termasuk saat pengguna baru mendaftar atau Developer mengubah peran dari perangkat lain.
    LaunchedEffect(Unit) {
        while (true) {
            delay(15_000)
            loadAdmins()
            loadBans()
            loadPermintaan()
            repo.users().onSuccess { list -> pengguna.clear(); pengguna.addAll(list) }
        }
    }

    fun save(key: String, value: JSONObject, okMessage: String) {
        scope.launch {
            busy = true
            note = null
            repo.saveSetting(key, value)
                .onSuccess { note = okMessage }
                .onFailure { note = it.message ?: "Gagal menyimpan" }
            busy = false
        }
    }

    /**
     * Menyimpan objek pengaturan `broadcast` **secara utuh** — popup pengumuman sekaligus komentar
     * developer. Keduanya berbagi satu objek, jadi satu tombol Simpan tidak boleh menghapus isi
     * yang lain.
     */
    fun saveBroadcastFull(okMessage: String) {
        save(
            "broadcast",
            JSONObject()
                .put("enabled", popup.enabled)
                .put("id", popup.id.ifBlank { "bc-" + System.currentTimeMillis() })
                .put("title", popup.title)
                .put("message", popup.message)
                .put("link", popup.link)
                .put("link_label", popup.linkLabel)
                .put("icon", popup.icon)
                .put("image_url", popup.imageUrl)
                .put("delay_seconds", popup.delaySeconds)
                .put("show_once", popup.showOnce)
                .put("dev_comment_enabled", devKomentarAktif)
                .put("dev_comment_text", devKomentarTeks),
            okMessage,
        )
    }

    // Isi komentar Developer disimpan **otomatis** (tidak ada tombol Simpan khusus). Diberi jeda
    // singkat supaya tidak menyimpan pada setiap ketukan huruf.
    LaunchedEffect(devKomentarTeks) {
        if (devKomentarTeks == config.devComment.text) return@LaunchedEffect
        delay(900)
        if (devKomentarTeks != config.devComment.text) {
            saveBroadcastFull("Komentar developer disimpan.")
        }
    }

    // Sheet pemilih akun — satu komponen untuk mengangkat admin maupun memblokir.
    if (pilihAdmin) {
        UserPickerSheet(
            title = "Pilih akun",
            subtitle = "Cari dengan nama atau Gmail. Yang sudah admin tidak muncul di sini.",
            excludeEmails = admins.map { it.email }.toSet(),
            onDismiss = { pilihAdmin = false },
            onPick = { u -> kandidatAdmin = u; pilihAdmin = false },
        )
    }
    // Pemilih gaya badge admin — hanya pemilik asli.
    badgeStyleTarget?.let { target ->
        com.kyora.app.ui.components.KyoraBadgeStyleSheet(
            gayaAwal = target.adminTagStyle,
            onDismiss = { badgeStyleTarget = null },
            onSimpan = { kode ->
                scope.launch {
                    busy = true
                    repo.cloud.setAdminTagStyle(target.id, kode)
                        .onSuccess {
                            note = "Gaya badge ${target.email} diperbarui."
                            badgeStyleTarget = null
                            loadAdmins()
                        }
                        .onFailure { note = it.message }
                    busy = false
                }
            },
        )
    }
    if (pilihBan) {
        UserPickerSheet(
            title = "Pilih akun untuk diblokir",
            subtitle = "Cari dengan nama atau Gmail, lalu ketuk untuk memilih.",
            onDismiss = { pilihBan = false },
            onPick = { u -> banUntuk = u; alasanBan = ""; pilihBan = false },
        )
    }

    // Detail pemblokiran: alasan lengkap + waktu, dan pencabutan dilakukan dari sini.
    detailBan?.let { entry ->
        com.kyora.app.ui.components.KyoraAlertDialog(
            onDismissRequest = { detailBan = null },
            containerColor = com.kyora.app.ui.theme.KacaDialog,
            shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
            title = {
                Text(
                    entry.name,
                    color = KyoraForeground,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Column {
                    Text(entry.email, color = KyoraMutedForeground, fontSize = 11.sp)
                    Spacer(Modifier.height(10.dp))
                    Text("ALASAN", color = KyoraRose, fontSize = 9.5.sp, fontWeight = FontWeight.Black, letterSpacing = 0.5.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        entry.reason.ifBlank { "Tidak ada alasan yang dituliskan." },
                        color = KyoraForeground,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        if (entry.permanent) "Lama: permanen (sampai dicabut)"
                        else if (entry.active) "Lama: berakhir dalam " + sisaWaktuBan(entry.untilMs - System.currentTimeMillis())
                        else "Lama: sudah berakhir",
                        color = KyoraMutedForeground,
                        fontSize = 11.sp,
                    )
                    if (entry.bannedBy.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text("Diblokir oleh ${entry.bannedBy}", color = KyoraMutedForeground, fontSize = 10.5.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { cabutBan = entry; detailBan = null }) {
                    Text("Cabut blokir", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { detailBan = null }) {
                    Text("Tutup", color = KyoraMutedForeground)
                }
            },
        )
    }

    // Konfirmasi sebelum mencabut: tindakan ini membuka akses akun, jadi pantas ditanya dulu.
    cabutBan?.let { entry ->
        com.kyora.app.ui.components.KyoraAlertDialog(
            onDismissRequest = { cabutBan = null },
            containerColor = com.kyora.app.ui.theme.KacaDialog,
            shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
            title = { Text("Cabut blokir ${entry.name}?", color = KyoraForeground, fontSize = 15.sp, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Akun ini bisa masuk, berkomentar, dan mengirim pesan lagi.",
                    color = KyoraMutedForeground,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    cabutBan = null
                    scope.launch {
                        repo.unbanUser(entry.userId)
                            .onSuccess { note = "${entry.email} tidak lagi diblokir."; loadBans() }
                            .onFailure { note = it.message }
                    }
                }) {
                    Text("Cabut", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { cabutBan = null }) {
                    Text("Batal", color = KyoraMutedForeground)
                }
            },
        )
    }

    // Konfirmasi sebelum mencabut status admin.
    //
    // Mengurangi akses orang lain adalah tindakan yang tidak bisa dibatalkan dengan sekali
    // ketuk, jadi selalu ditanyakan dulu: "Ya, cabut" atau "Tidak".
    cabutAdmin?.let { entry ->
        com.kyora.app.ui.components.KyoraAlertDialog(
            onDismissRequest = { cabutAdmin = null },
            containerColor = com.kyora.app.ui.theme.KacaDialog,
            shape = RoundedCornerShape(28.dp),
            title = {
                Text(
                    "Cabut admin ${entry.name}?",
                    color = KyoraForeground,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Text(
                    "${entry.email} tidak akan bisa memakai panel admin lagi. " +
                        "Akun dan datanya tetap ada.",
                    color = KyoraMutedForeground,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                )
            },
            bahaya = true,
            confirmButton = {
                TextButton(
                    onClick = {
                        cabutAdmin = null
                        scope.launch {
                            busy = true
                            repo.removeAdmin(entry.email)
                                .onSuccess { note = "${entry.email} bukan admin lagi."; loadAdmins() }
                                .onFailure { note = it.message }
                            busy = false
                        }
                    },
                ) {
                    Text("Ya, cabut", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { cabutAdmin = null }) {
                    Text("Tidak", color = KyoraMutedForeground)
                }
            },
        )
    }



    // Konfirmasi hapus semua data. Dua pengaman: peringatan yang harus dibaca, dan frasa yang
    // harus **diketik** — jadi tidak mungkin terhapus karena salah tekan.
    if (hapusDialog) {
        val frasaBenar = konfirmasiHapus.trim().uppercase() == "HAPUS DATA"
        com.kyora.app.ui.components.KyoraAlertDialog(
            onDismissRequest = { hapusDialog = false },
            containerColor = com.kyora.app.ui.theme.KacaDialog,
            shape = RoundedCornerShape(28.dp),
            title = {
                Text(
                    "Hapus semua data?",
                    color = KyoraForeground,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Column(Modifier.fillMaxWidth().imePadding()) {
                    Text(
                        "Yang dihapus: bookmark, riwayat tontonan, seluruh komentar, kotak masuk, " +
                            "pesan & room Chat Global, penanda baca, dan daftar pemblokiran — milik semua " +
                            "pengguna.\n\nYang disimpan: akun yang pernah login, dan pengaturan aplikasi.\n\n" +
                            "Tindakan ini permanen.",
                        color = KyoraMutedForeground,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                    )
                    Spacer(Modifier.height(14.dp))
                    PanelField(
                        label = "Ketik HAPUS DATA untuk melanjutkan",
                        value = konfirmasiHapus,
                        hint = "HAPUS DATA",
                        onValueChange = { konfirmasiHapus = it },
                    )
                }
            },
            bahaya = true,
            confirmButton = {
                TextButton(
                    enabled = frasaBenar && !busy,
                    onClick = {
                        val frasa = konfirmasiHapus
                        hapusDialog = false
                        konfirmasiHapus = ""
                        scope.launch {
                            busy = true
                            repo.cloud.purgeAllData(frasa)
                                .onSuccess {
                                    // Salinan di perangkat ikut dibersihkan, supaya koleksi tidak
                                    // terlihat masih terisi padahal server sudah kosong.
                                    repo.wipeLocalCollections()
                                    note = "Semua data dihapus. Akun pengguna tetap utuh."
                                    loadAdmins()
                                    loadBans()
                                    repo.refreshRemoteConfig()
                                }
                                .onFailure { note = it.message }
                            busy = false
                        }
                    },
                ) {
                    Text(
                        if (busy) "Menghapus…" else "Ya, hapus semua",
                        color = Color.White.copy(alpha = if (frasaBenar) 1f else 0.5f),
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { hapusDialog = false; konfirmasiHapus = "" }) {
                    Text("Batal", color = KyoraMutedForeground)
                }
            },
        )
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(KyoraBackground)
            // Saat keyboard muncul, isi panel naik — kolom yang sedang diisi (di bagian bawah
            // tab) tetap terlihat, bukan tertutup keyboard.
            .imePadding(),
    ) {
        KyoraTopBar(
            title = "Panel Developer",
            subtitle = "Hanya ${AccountConfig.OWNER_EMAILS.firstOrNull() ?: "Developer"}",
            onBack = onBack,
        )

        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                IdentityCard(
                    avatarUrl = aku?.avatarUrl,
                    nama = aku?.displayName ?: "Developer",
                    email = aku?.email ?: "",
                    tag = aku?.tag.orEmpty(),
                    perawatanAktif = config.maintenance.blocksNow(),
                    aksesPanel = aku?.isDeveloper == true || ownerAsli,
                    frameStyle = aku?.avatarFrame?.ifBlank { null },
                )
            }

            item {
                TabBar(
                    selected = tab,
                    onSelect = { tab = it },
                    penuh = devPenuh,
                    permintaanCount = permintaan.size,
                )
            }

            note?.let { pesan -> item { PanelNote(pesan) } }

            // Panel ini KHUSUS Developer. Admin biasa memakai Panel Admin yang terpisah.
            //
            // PENTING: pengaman "Khusus Developer" HARUS berupa `if` di luar `when`, bukan cabang
            // di dalamnya. Kalau ditulis sebagai `PanelTab.Konten, PanelTab.Sistem ->`
            // di dalam `when`, cabang itu MENELAN kedua tab tersebut sehingga cabang aslinya
            // (yang ada di bawah) menjadi kode mati dan tab tampil KOSONG untuk Developer.
            val tabDiizinkan = devPenuh
            if (!tabDiizinkan && (tab == PanelTab.Konten || tab == PanelTab.Sistem)) {
                item { PanelSection(KyoraIcons.Info, "Khusus Developer", "Bagian ini hanya bisa dibuka Developer.") {} }
            } else when (tab) {
                /* ------------------------------------------------------------- RINGKASAN ---- */
                PanelTab.Ringkasan -> {
                    item {
                        PanelSection(
                            icon = KyoraIcons.Info,
                            title = "Keadaan aplikasi",
                            subtitle = "Gambaran singkat; tindakan cepat ada di bawahnya.",
                        ) {
                            StatRow("Admin", "${admins.size}")
                            StatRow("Akun terdaftar", "${pengguna.size}")
                            StatRow("Diblokir", "${daftarBan.count { it.active }}")
                            StatRow("Perawatan", if (config.maintenance.blocksNow()) "Aktif" else "Mati")
                            StatRow("Popup", if (config.broadcast.hasContent) "Ada" else "Belum ada")
                            StatRow("Versi terpasang", BuildConfig.VERSION_NAME)
                            StatRow("Rilis terbaru", config.update?.version ?: "belum diketahui")
                        }
                    }
                    item {
                        PanelSection(
                            icon = KyoraIcons.Settings,
                            title = "Tindakan cepat",
                            subtitle = "Yang paling sering dipakai saat mengurus aplikasi.",
                        ) {
                            if (devPenuh) {
                                QuickAction(
                                    icon = KyoraIcons.Notif,
                                label = if (config.maintenance.blocksNow()) "Matikan mode perawatan" else "Nyalakan mode perawatan",
                                desc = "Mengunci aplikasi untuk semua orang kecuali Developer",
                                onClick = {
                                    val baru = !maintenance.enabled
                                    maintenance = maintenance.copy(enabled = baru)
                                    save(
                                        "maintenance",
                                        JSONObject()
                                            .put("enabled", baru)
                                            .put("title", maintenance.title.ifBlank { MaintenanceState().title })
                                            .put("message", maintenance.message.ifBlank { MaintenanceState().message })
                                            .put("until_ms", 0L),
                                        if (baru) "Mode perawatan dinyalakan." else "Mode perawatan dimatikan.",
                                    )
                                },
                            )
                            }
                            QuickAction(
                                icon = KyoraIcons.NewReleases,
                                label = "Segarkan info rilis",
                                desc = "Membaca rilis terbaru dari GitHub Release",
                                busy = checkingUpdate,
                                onClick = {
                                    scope.launch {
                                        checkingUpdate = true
                                        repo.refreshUpdateInfo()
                                            .onSuccess { u ->
                                                note = u?.let { "Rilis terbaru: ${it.version}" }
                                                    ?: "Belum ada rilis APK di GitHub."
                                            }
                                            .onFailure { note = it.message }
                                        checkingUpdate = false
                                    }
                                },
                            )
                            QuickAction(
                                icon = KyoraIcons.Lock,
                                label = "Blokir pengguna",
                                desc = "Tentukan alasan dan lama pemblokiran",
                                onClick = { tab = PanelTab.Pengguna; pilihBan = true },
                            )
                        }
                    }

                    item {
                        PanelSection(
                            icon = KyoraIcons.DeleteSweep,
                            title = "Filter Kata Chat Global",
                            subtitle = "Kata kasar ditolak sebelum terkirim. Admin bisa mengatur hal yang sama " +
                                "lewat Panel Admin — pengaturannya disimpan di satu tempat.",
                        ) {
                            FilterKataPanel()
                        }
                    }
                }

                /* -------------------------------------------------------------- PENGGUNA ---- */
                PanelTab.Pengguna -> {
                    item {
                        PanelSection(
                            icon = KyoraIcons.Notif,
                            title = "Persetujuan admin",
                            subtitle = "Permintaan dari admin lain yang menunggu keputusanmu. " +
                                "Selama belum disetujui, tindakannya belum berlaku.",
                        ) {
                            if (permintaanLoading) {
                                CircularProgressIndicator(color = KyoraPrimary, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            } else if (permintaan.isEmpty()) {
                                InfoLine("Tidak ada permintaan yang menunggu.")
                            } else {
                                permintaan.forEach { r ->
                                    Column(
                                        Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(KyoraInput)
                                            .padding(10.dp),
                                    ) {
                                        Text(
                                            r.targetName.ifBlank { "Pengguna" },
                                            color = KyoraForeground, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            buildString {
                                                append(r.ringkas)
                                                if (r.targetPublicId.isNotBlank()) append(" · ID ${r.targetPublicId}")
                                                if (r.requestedByName.isNotBlank()) append(" · oleh ${r.requestedByName}")
                                            },
                                            color = KyoraMutedForeground, fontSize = 9.5.sp, lineHeight = 13.sp,
                                        )
                                        if (r.reason.isNotBlank()) {
                                            Text(
                                                "Alasan: ${r.reason}",
                                                color = KyoraMutedForeground, fontSize = 9.5.sp,
                                                maxLines = 2, overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Spacer(Modifier.height(7.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(
                                                "Setujui",
                                                color = Color.White,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(50))
                                                    .background(KyoraPrimary)
                                                    .clickable(enabled = !busy) {
                                                        scope.launch {
                                                            busy = true
                                                            repo.decideStaffRequest(r.id, approve = true)
                                                                .onSuccess {
                                                                    note = "Disetujui: ${r.ringkas} untuk ${r.targetName}."
                                                                    loadPermintaan(); loadAdmins(); loadBans()
                                                                }
                                                                .onFailure { note = it.message }
                                                            busy = false
                                                        }
                                                    }
                                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                            )
                                            Text(
                                                "Tolak",
                                                color = KyoraRose,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(50))
                                                    .background(KyoraRose.copy(alpha = 0.12f))
                                                    .border(1.dp, KyoraRose.copy(alpha = 0.4f), RoundedCornerShape(50))
                                                    .clickable(enabled = !busy) {
                                                        scope.launch {
                                                            busy = true
                                                            repo.decideStaffRequest(r.id, approve = false)
                                                                .onSuccess {
                                                                    note = "Ditolak: ${r.ringkas} untuk ${r.targetName}."
                                                                    loadPermintaan()
                                                                }
                                                                .onFailure { note = it.message }
                                                            busy = false
                                                        }
                                                    }
                                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        PanelSection(
                            icon = KyoraIcons.AdminPanelSettings,
                            title = "Admin",
                            subtitle = "Pemilik asli bisa memberi label dan akses panel Developer. Admin yang " +
                                "diangkat tidak bisa mengangkat admin lain.",
                        ) {
                            if (adminsLoading) {
                                CircularProgressIndicator(color = KyoraPrimary, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            } else {
                                admins.forEach { entry ->
                                    ListRow(
                                        avatarUrl = entry.avatarUrl,
                                        title = entry.name,
                                        subtitle = entry.email,
                                        frameStyle = entry.avatarFrame.ifBlank { null },
                                        badge = when {
                                            entry.isOwner -> "DEVELOPER"
                                            entry.tag.isNotBlank() -> entry.tag.uppercase()
                                            entry.isDeveloper -> "PANEL"
                                            else -> "ADMIN"
                                        },
                                        trailingLabel = if (entry.isOwner) null else "Cabut",
                                        trailingDanger = true,
                                        enabled = !busy,
                                        onClick = {
                                            // Membuka dialog Ya/Tidak; pencabutan dijalankan dari sana.
                                            if (!entry.isOwner) cabutAdmin = entry
                                        },
                                    )
                                    if (ownerAsli) {
                                        Row(
                                            Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                "Gaya badge: " + if (entry.adminTagStyle.isBlank()) "bawaan" else entry.adminTagStyle,
                                                color = KyoraMutedForeground,
                                                fontSize = 10.sp,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Text(
                                                "Atur",
                                                color = com.kyora.app.ui.theme.warnaAksen(),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable { badgeStyleTarget = entry }
                                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                            )
                                        }
                                    }
                                }
                                if (admins.none { !it.isOwner }) {
                                    InfoLine("Belum ada admin tambahan.")
                                }
                            }

                            Spacer(Modifier.height(12.dp))

                            if (kandidatAdmin == null) {
                                Button(
                                    onClick = { pilihAdmin = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = KyoraPrimary),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(KyoraIcons.Plus, contentDescription = null, tint = KyoraBackground, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Pilih akun untuk dijadikan admin", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                Spacer(Modifier.height(6.dp))
                                InfoLine("Akun dicari lewat nama atau Gmail, dari daftar akun yang pernah masuk ke Kyora.")
                            } else {
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(KyoraPrimary.copy(alpha = 0.10f))
                                        .border(1.dp, KyoraPrimary.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                        .padding(11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    UserAvatar(kandidatAdmin?.avatarUrl, kandidatAdmin?.name ?: "", size = 32.dp, frameStyle = kandidatAdmin?.avatarFrame?.ifBlank { null })
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(kandidatAdmin?.name ?: "", color = KyoraForeground, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        Text(kandidatAdmin?.email ?: "", color = KyoraMutedForeground, fontSize = 10.sp)
                                    }
                                    Box(
                                        Modifier
                                            .size(26.dp)
                                            .clip(RoundedCornerShape(50))
                                            .clickable { kandidatAdmin = null },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(KyoraIcons.Close, contentDescription = "Batal", tint = KyoraRose, modifier = Modifier.size(14.dp))
                                    }
                                }

                                Spacer(Modifier.height(8.dp))
                                PanelChips(
                                    label = "Label (tag) di sebelah namanya",
                                    options = TAG_ADMIN.map { it to it },
                                    selected = tagAdmin,
                                    onSelect = { tagAdmin = it },
                                )
                                PanelField(
                                    label = "Atau tulis label sendiri",
                                    value = tagCustom,
                                    hint = "mis. Moderator, Kurator, Editor",
                                    onValueChange = { tagCustom = it },
                                )
                                if (ownerAsli) {
                                    InfoLine(
                                        "Admin baru hanya mendapat Panel Admin (daftar pengguna). " +
                                            "Akses panel Developer hanya diberikan pemilik secara manual."
                                    )
                                } else {
                                    InfoLine("Hanya pemilik asli yang bisa mengangkat admin.")
                                }

                                Spacer(Modifier.height(10.dp))
                                Button(
                                    onClick = {
                                        val target = kandidatAdmin
                                        if (target != null) {
                                            val label = tagCustom.trim().ifBlank { tagAdmin }.take(24)
                                            scope.launch {
                                                // Admin BIASA: TANPA akses panel Developer.
                                                // Akses panel hanya diberikan pemilik secara manual.
                                                repo.addAdmin(
                                                    email = target.email,
                                                    tag = label,
                                                    isDeveloper = false,
                                                )
                                                    .onSuccess {
                                                        note = "${target.email} sekarang admin" +
                                                            (if (label.isNotBlank()) " dengan label $label" else "") + "."
                                                        kandidatAdmin = null
                                                        tagCustom = ""
                                                        loadAdmins()
                                                    }
                                                    .onFailure { note = it.message ?: "Gagal menambah admin" }
                                            }
                                        }
                                    },
                                    enabled = kandidatAdmin != null,
                                    colors = ButtonDefaults.buttonColors(containerColor = KyoraPrimary),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text("Simpan sebagai admin", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    item {
                        PanelSection(
                            icon = KyoraIcons.Lock,
                            title = "Pemblokiran",
                            subtitle = "Yang diblokir tidak bisa berkomentar, menyinkronkan koleksi, atau mengirim " +
                                "pesan. Saat masuk, aplikasinya menampilkan layar yang tidak bisa ditutup berisi alasan ini.",
                        ) {
                            if (daftarBan.isEmpty()) {
                                InfoLine("Tidak ada akun yang diblokir.")
                            } else {
                                daftarBan.forEach { entry ->
                                    ListRow(
                                        avatarUrl = null,
                                        title = entry.name,
                                        subtitle = buildString {
                                            append(entry.reason.ifBlank { "tanpa alasan" })
                                            append(" · ")
                                            append(if (entry.permanent) "permanen" else sisaWaktuBan(entry.untilMs - System.currentTimeMillis()))
                                            if (!entry.active) append(" · sudah lewat")
                                        },
                                        badge = if (entry.active) "DIBLOKIR" else null,
                                        trailingLabel = "Detail",
                                        trailingDanger = false,
                                        // Tap membuka detail; pencabutan dilakukan dari sana.
                                        onClick = { detailBan = entry },
                                    )
                                }
                            }

                            Spacer(Modifier.height(12.dp))

                            if (banUntuk == null) {
                                Button(
                                    onClick = { pilihBan = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = KyoraRose),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(KyoraIcons.Lock, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Cari akun untuk diblokir", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            } else {
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(KyoraRose.copy(alpha = 0.10f))
                                        .border(1.dp, KyoraRose.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                        .padding(11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    UserAvatar(banUntuk?.avatarUrl, banUntuk?.name ?: "", size = 30.dp, frameStyle = banUntuk?.avatarFrame?.ifBlank { null })
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text("Memblokir ${banUntuk?.name}", color = KyoraRose, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        Text(banUntuk?.email ?: "", color = KyoraMutedForeground, fontSize = 10.sp)
                                    }
                                    Box(
                                        Modifier
                                            .size(26.dp)
                                            .clip(RoundedCornerShape(50))
                                            .clickable { banUntuk = null; alasanBan = "" },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(KyoraIcons.Close, contentDescription = "Batal", tint = KyoraRose, modifier = Modifier.size(14.dp))
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                PanelField(
                                    label = "Alasan pemblokiran (wajib)",
                                    value = alasanBan,
                                    hint = "mis. menyebar tautan spam di komentar",
                                    onValueChange = { alasanBan = it },
                                )
                                PanelChips(
                                    label = "Lama pemblokiran",
                                    options = BAN_DURATIONS.map { it.label to it.label },
                                    selected = durasiBan,
                                    onSelect = { durasiBan = it },
                                )
                                Spacer(Modifier.height(10.dp))
                                Button(
                                    onClick = {
                                        val target = banUntuk
                                        if (target != null) {
                                            val jam = BAN_DURATIONS.firstOrNull { it.label == durasiBan }?.hours ?: 24L
                                            val until = if (jam == 0L) 0L else System.currentTimeMillis() + jam * 3_600_000L
                                            scope.launch {
                                                repo.banUser(target.id, alasanBan.trim(), until)
                                                    .onSuccess {
                                                        note = "${target.email} diblokir."
                                                        banUntuk = null
                                                        alasanBan = ""
                                                        loadBans()
                                                    }
                                                    .onFailure { note = it.message }
                                            }
                                        }
                                    },
                                    enabled = alasanBan.isNotBlank() && banUntuk != null,
                                    colors = ButtonDefaults.buttonColors(containerColor = KyoraRose),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text("Blokir pengguna", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                /* ---------------------------------------------------------------- KONTEN ---- */
                PanelTab.Konten -> {
                    item {
                        PanelSection(
                            icon = KyoraIcons.Person,
                            title = "Pengaturan Sosial",
                            subtitle = "Tautan yang diisi muncul di popup \"Tentang Kyora\" (ikon info di beranda). " +
                                "Yang dikosongkan tidak ditampilkan.",
                        ) {
                            Text(
                                "Tautan",
                                color = KyoraForeground,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                "Isi judul dan alamatnya sendiri — bebas mau Instagram, WhatsApp, Discord, " +
                                    "toko, atau apa pun. Tambah sebanyak yang kamu mau; yang kosong tidak tampil.",
                                color = KyoraMutedForeground,
                                fontSize = 10.sp,
                                lineHeight = 15.sp,
                            )

                            sosialLinks.forEachIndexed { index, link ->
                                Column(
                                    Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(KyoraInput.copy(alpha = 0.5f))
                                        .border(1.dp, com.kyora.app.ui.theme.KacaGarisBrush, RoundedCornerShape(14.dp))
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            "Tautan ${index + 1}",
                                            color = KyoraMutedForeground,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Box(
                                            Modifier
                                                .size(26.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    sosialLinks = sosialLinks
                                                        .filterIndexed { i, _ -> i != index }
                                                        .ifEmpty { listOf(SocialLink()) }
                                                },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                KyoraIcons.Close,
                                                contentDescription = "Hapus tautan",
                                                tint = KyoraRose,
                                                modifier = Modifier.size(15.dp),
                                            )
                                        }
                                    }
                                    PanelField(
                                        label = "Judul",
                                        value = link.title,
                                        hint = "mis. Instagram, WhatsApp, Discord",
                                        onValueChange = { teks ->
                                            sosialLinks = sosialLinks.toMutableList().also {
                                                it[index] = link.copy(title = teks)
                                            }
                                        },
                                    )
                                    PanelField(
                                        label = "Link",
                                        value = link.url,
                                        hint = "https://…",
                                        keyboardType = KeyboardType.Uri,
                                        onValueChange = { teks ->
                                            sosialLinks = sosialLinks.toMutableList().also {
                                                it[index] = link.copy(url = teks)
                                            }
                                        },
                                    )
                                }
                            }

                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(KyoraPrimary.copy(alpha = 0.12f))
                                    .border(1.dp, KyoraPrimary.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                    .clickable { sosialLinks = sosialLinks + SocialLink() }
                                    .padding(vertical = 11.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    KyoraIcons.Plus,
                                    contentDescription = null,
                                    tint = KyoraPrimary,
                                    modifier = Modifier.size(15.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "Tambah tautan",
                                    color = KyoraPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }

                            Spacer(Modifier.height(4.dp))
                            InfoLine(
                                sosialTersimpan?.let { "Tersimpan: $it" } ?: "Belum ada tautan yang tersimpan.",
                                success = sosialTersimpan != null,
                            )

                            Spacer(Modifier.height(10.dp))
                            SaveButton(busy) {
                                val daftar = JSONArray()
                                sosialLinks.forEach { l ->
                                    if (l.title.isNotBlank() || l.url.isNotBlank()) {
                                        daftar.put(
                                            JSONObject()
                                                .put("title", l.title.trim())
                                                .put("url", l.url.trim())
                                        )
                                    }
                                }
                                save(
                                    "social",
                                    JSONObject().put("links", daftar),
                                    "Pengaturan sosial disimpan.",
                                )
                            }
                        }
                    }

                    item {
                        PanelSection(
                            icon = KyoraIcons.NewReleases,
                            title = "Popup Pengumuman",
                            subtitle = "Muncul saat aplikasi dibuka, setelah jeda yang kamu tentukan. Bisa memuat " +
                                "foto dan tautan berikon.",
                        ) {
                            // Toggle langsung berlaku: tidak perlu menekan Simpan dulu.
                            PanelSwitch("Aktifkan popup", popup.enabled, busy = busy) { aktif ->
                                popup = popup.copy(enabled = aktif)
                                saveBroadcastFull(if (aktif) "Popup diaktifkan." else "Popup dimatikan.")
                            }
                            PanelField("Judul", popup.title, hint = "Ada yang baru di Kyora") { popup = popup.copy(title = it) }
                            PanelField("Pesan", popup.message, hint = "Tulis pengumuman singkat…", singleLine = false) { popup = popup.copy(message = it) }
                            PanelField("Tautan (opsional)", popup.link, hint = "https://instagram.com/namamu", keyboardType = KeyboardType.Uri) { popup = popup.copy(link = it) }
                            PanelField("Tulisan tombol tautan", popup.linkLabel, hint = "Ikuti Instagram Gxyenn") { popup = popup.copy(linkLabel = it) }
                            PanelField("URL foto/ikon (opsional)", popup.imageUrl, hint = "kosong = ikon Kyora", keyboardType = KeyboardType.Uri) { popup = popup.copy(imageUrl = it) }
                            PanelChips(
                                label = "Ikon",
                                options = listOf(
                                    "kyora" to "Kyora",
                                    "info" to "Info",
                                    "link" to "Tautan",
                                    "update" to "Rilis",
                                    "gift" to "Spesial",
                                ),
                                selected = popup.icon,
                                onSelect = { popup = popup.copy(icon = it) },
                            )
                            PanelChips(
                                label = "Muncul setelah",
                                options = listOf("0" to "Langsung", "2" to "2 detik", "5" to "5 detik", "10" to "10 detik"),
                                selected = popup.delaySeconds.toString(),
                                onSelect = { popup = popup.copy(delaySeconds = it.toIntOrNull() ?: 2) },
                            )
                            PanelSwitch("Hanya sekali per pengumuman", popup.showOnce) { popup = popup.copy(showOnce = it) }
                            Spacer(Modifier.height(10.dp))
                            SaveButton(busy) { saveBroadcastFull("Popup disimpan.") }
                        }
                    }

                    if (devPenuh) {
                        item {
                            PanelSection(
                                icon = KyoraIcons.AdminPanelSettings,
                                title = "Komentar Developer (khusus Dev)",
                                subtitle = "Muncul disematkan di paling atas kolom komentar SELURUH episode, " +
                                    "dengan nama Gxyenn. Bisa diubah isinya dan dimatikan kapan saja.",
                            ) {
                                PanelSwitch(
                                    "Tampilkan komentar developer",
                                    devKomentarAktif,
                                    busy = busy,
                                ) { aktif ->
                                    devKomentarAktif = aktif
                                    saveBroadcastFull(
                                        if (aktif) "Komentar developer diaktifkan."
                                        else "Komentar developer dimatikan."
                                    )
                                }
                                PanelField(
                                    label = "Isi komentar",
                                    value = devKomentarTeks,
                                    hint = "mis. Terima kasih sudah menonton di Kyora! Laporkan masalah lewat chat.",
                                    singleLine = false,
                                    onValueChange = { devKomentarTeks = it },
                                )
                                // Tidak ada tombol Simpan di sini: sakelar di atas sudah berlaku
                                // langsung, dan isi teks tersimpan otomatis sesaat setelah berhenti
                                // mengetik.
                                Spacer(Modifier.height(8.dp))
                                InfoLine("Perubahan tersimpan otomatis.")
                            }
                        }
                    }

                    if (devPenuh) {
                        item {
                            PanelSection(
                                icon = KyoraIcons.Image,
                                title = "Ikon Profil (khusus Dev)",
                                subtitle = "Ikon yang bisa dipilih pengguna di halaman pengaturan profil. " +
                                    "Diunggah otomatis ke layanan gambar, dan tautannya tidak ditampilkan.",
                            ) {
                                IconProfilManager()
                            }
                        }
                    }
                }

                /* ---------------------------------------------------------------- SISTEM ---- */
                PanelTab.Sistem -> {
                    if (devPenuh) {
                        item {
                            PanelSection(
                                icon = KyoraIcons.Settings,
                                title = "Mode Perawatan",
                                subtitle = "Selama aktif, aplikasi terkunci untuk semua orang kecuali Developer.",
                            ) {
                                // Toggle langsung berlaku: menyalakan/mematikan perawatan tidak perlu
                                // menekan Simpan dulu — persis seperti sakelar on/off.
                                PanelSwitch("Aktifkan mode perawatan", maintenance.enabled, busy = busy) { aktif ->
                                    maintenance = maintenance.copy(enabled = aktif)
                                    val until = when {
                                        !aktif -> 0L
                                        durationMinutes > 0 -> System.currentTimeMillis() + durationMinutes * 60_000L
                                        else -> maintenance.untilMs
                                    }
                                    save(
                                        "maintenance",
                                        JSONObject()
                                            .put("enabled", aktif)
                                            .put("title", maintenance.title.ifBlank { MaintenanceState().title })
                                            .put("message", maintenance.message.ifBlank { MaintenanceState().message })
                                            .put("until_ms", until),
                                        if (aktif) "Mode perawatan diaktifkan." else "Perawatan dimatikan.",
                                    )
                                }
                                PanelField("Judul", maintenance.title, hint = MaintenanceState().title) { maintenance = maintenance.copy(title = it) }
                                PanelField("Pesan", maintenance.message, hint = MaintenanceState().message, singleLine = false) { maintenance = maintenance.copy(message = it) }
                                PanelChips(
                                    label = "Berakhir",
                                    options = listOf(
                                        "0" to "Sampai dimatikan",
                                        "30" to "30 menit",
                                        "60" to "1 jam",
                                        "360" to "6 jam",
                                        "1440" to "1 hari",
                                    ),
                                    selected = durationMinutes.toString(),
                                    onSelect = { durationMinutes = it.toIntOrNull() ?: 0 },
                                )
                                Spacer(Modifier.height(10.dp))
                                SaveButton(busy) {
                                    val until = if (durationMinutes > 0) {
                                        System.currentTimeMillis() + durationMinutes * 60_000L
                                    } else {
                                        0L
                                    }
                                    save(
                                        "maintenance",
                                        JSONObject()
                                            .put("enabled", maintenance.enabled)
                                            .put("title", maintenance.title.ifBlank { MaintenanceState().title })
                                            .put("message", maintenance.message.ifBlank { MaintenanceState().message })
                                            .put("until_ms", until),
                                        if (maintenance.enabled) "Mode perawatan disimpan." else "Perawatan dimatikan.",
                                    )
                                }
                            }
                        }
                    }

                    item {
                        PanelSection(
                            icon = KyoraIcons.NewReleases,
                            title = "Rilis & Pembaruan",
                            subtitle = "Info rilis dibaca langsung dari GitHub Release repo publik, jadi tidak ada " +
                                "versi yang bisa dikarang.",
                        ) {
                            UpdateStatusCard(
                                installedVersion = BuildConfig.VERSION_NAME,
                                latest = config.update,
                                checking = checkingUpdate,
                                onCheck = {
                                    scope.launch {
                                        checkingUpdate = true
                                        repo.refreshUpdateInfo()
                                            .onSuccess { u ->
                                                note = u?.let { "Rilis terbaru: ${it.version}" }
                                                    ?: "Belum ada rilis APK di GitHub."
                                            }
                                            .onFailure { note = it.message }
                                        checkingUpdate = false
                                    }
                                },
                            )
                            val latest = config.update
                            if (latest != null && latest.isNewerThan(BuildConfig.VERSION_CODE)) {
                                Spacer(Modifier.height(10.dp))
                                Button(
                                    onClick = { onOpenUpdate(latest) },
                                    colors = ButtonDefaults.buttonColors(containerColor = KyoraAccent),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(KyoraIcons.Download, contentDescription = null, tint = KyoraBackground, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(9.dp))
                                    Text("Unduh & pasang ${latest.version}", color = KyoraBackground, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                }
                            }
                        }
                    }

                    item {
                        PanelSection(
                            icon = KyoraIcons.Info,
                            title = "Keterangan",
                            subtitle = "Bukan pengaturan — hanya penanda keadaan untukmu.",
                        ) {
                            StatRow("Versi terpasang", BuildConfig.VERSION_NAME)
                            StatRow("versionCode", "${BuildConfig.VERSION_CODE}")
                            StatRow("Penyimpanan akun", if (repo.cloud.configured) "Aktif" else "Tidak aktif")
                            StatRow("Email Developer", AccountConfig.OWNER_EMAILS.joinToString(", "))
                            StatRow("Label akunmu", aku?.tag?.ifBlank { "—" } ?: "—")
                            StatRow("Akses panel", if (ownerAsli) "Pemilik asli" else if (aku?.isDeveloper == true) "Diberikan" else "Tidak")
                        }
                    }

                    if (devPenuh) {
                        item {
                            PanelSection(
                                icon = KyoraIcons.DeleteSweep,
                                title = "Hapus Semua Data",
                                subtitle = "Mengosongkan bookmark, riwayat tontonan, komentar, pesan, penanda baca, dan " +
                                    "daftar pemblokiran milik SEMUA pengguna. Akun (dan pengaturan aplikasi) tetap " +
                                    "disimpan, jadi tidak ada yang perlu login ulang.",
                            ) {
                                InfoLine("Tindakan ini permanen dan tidak bisa dibatalkan.")
                                Spacer(Modifier.height(10.dp))
                                Button(
                                    onClick = {
                                        konfirmasiHapus = ""
                                        hapusDialog = true
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = KyoraRose),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(
                                        KyoraIcons.DeleteSweep,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(9.dp))
                                    Text(
                                        "Hapus semua data",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    Modifier.fillMaxWidth().padding(top = 6.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    KyoraFaceAvatar(size = 24.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Panel ini hanya untuk Developer Kyora", color = KyoraMutedForeground, fontSize = 10.sp)
                }
            }
        }
    }
}

/* ---------------------------------------------------------------------------------- bagian ---- */

@Composable
private fun IdentityCard(
    avatarUrl: String?,
    nama: String,
    email: String,
    tag: String,
    perawatanAktif: Boolean,
    aksesPanel: Boolean,
    frameStyle: String? = null,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(com.kyora.app.ui.theme.KyoraPrimaryBrush)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        UserAvatar(avatarUrl, nama, size = 60.dp, frameStyle = frameStyle)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(nama, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(email, color = Color.White.copy(alpha = 0.82f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(7.dp))
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.18f))
                    .padding(horizontal = 10.dp, vertical = 3.dp),
            ) {
                Text(
                    if (aksesPanel && tag.isBlank()) "DEVELOPER" else tag.uppercase().ifBlank { "DEVELOPER" },
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.8.sp,
                )
            }
            if (perawatanAktif) {
                Spacer(Modifier.height(7.dp))
                Text(
                    "Mode perawatan sedang aktif",
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(KyoraRose)
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                )
            }
        }
    }
}

/** Bilah tab: satu pilihan aktif, jelas, dan tidak menghabiskan ruang. */
@Composable
private fun TabBar(
    selected: PanelTab,
    onSelect: (PanelTab) -> Unit,
    penuh: Boolean,
    permintaanCount: Int = 0,
) {
    // Digulir horizontal, bukan dibagi rata: dengan lima tab, `weight(1f)` membuat label
    // berdesakan sampai terpotong di layar sempit.
    //
    // Tiap tab punya **jarak dalam sendiri** (`padding horizontal 16.dp`) — inilah yang membuat
    // deretannya terasa lega, bukan berdempetan seperti deretan chip yang saling menempel. Karena
    // totalnya bisa lebih lebar dari layar, isinya digeser; tepi kanan diberi isyarat pudar supaya
    // jelas masih ada tab lain di sana.
    Box(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PanelTab.entries.filter { penuh }.forEach { t ->
                val aktif = t == selected
                Row(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .then(
                            if (aktif) Modifier.background(com.kyora.app.ui.theme.KyoraPrimaryBrush)
                            else Modifier.background(KyoraCard)
                        )
                        .border(
                            1.dp,
                            KyoraPrimary.copy(alpha = if (aktif) 0.7f else 0.18f),
                            RoundedCornerShape(50),
                        )
                        .clickable { onSelect(t) }
                        .padding(horizontal = 18.dp, vertical = 13.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        t.icon,
                        contentDescription = null,
                        tint = if (aktif) Color.White else KyoraMutedForeground,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        t.label,
                        color = if (aktif) Color.White else KyoraMutedForeground,
                        fontSize = 12.sp,
                        fontWeight = if (aktif) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1,
                    )
                    if (t == PanelTab.Pengguna && permintaanCount > 0) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (permintaanCount > 99) "99+" else "$permintaanCount",
                            color = if (aktif) Color.White else KyoraRose,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (aktif) Color.White.copy(alpha = 0.22f)
                                    else KyoraRose.copy(alpha = 0.16f)
                                )
                                .padding(horizontal = 5.dp, vertical = 1.dp),
                        )
                    }
                }
            }
        }
    }
}

/** Kartu bagian dengan judul, keterangan, lalu isinya. */
@Composable
private fun PanelSection(
    icon: ImageVector,
    title: String,
    subtitle: String,
    content: @Composable () -> Unit,
) {
    val bentuk = RoundedCornerShape(22.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(bentuk)
            .background(KyoraCard)
            .border(1.dp, KyoraPrimary.copy(alpha = 0.18f), bentuk)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Row(Modifier.padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(com.kyora.app.ui.theme.KyoraPrimaryBrush),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = KyoraForeground, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                Text(subtitle, color = KyoraMutedForeground, fontSize = 11.sp, lineHeight = 15.sp)
            }
        }
        content()
    }
}

/** Baris daftar yang seragam untuk semua daftar di panel. */
@Composable
private fun ListRow(
    avatarUrl: String?,
    title: String,
    subtitle: String,
    trailingLabel: String? = null,
    trailingDanger: Boolean = false,
    badge: String? = null,
    enabled: Boolean = true,
    frameStyle: String? = null,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(com.kyora.app.ui.theme.KyoraSecondary)
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 11.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        UserAvatar(avatarUrl, title, size = 42.dp, frameStyle = frameStyle)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                color = KyoraForeground,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                // Nama mengambil lebar yang tersedia, tetapi label **tidak lagi bersebelahan**:
                // nama panjang dulu menghimpit label sampai teksnya tersusun vertikal.
                modifier = Modifier.fillMaxWidth(),
            )
            badge?.let {
                Spacer(Modifier.height(3.dp))
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (it == "DIBLOKIR") KyoraRose.copy(alpha = 0.16f) else KyoraAccent.copy(alpha = 0.16f))
                        .padding(horizontal = 6.dp, vertical = 1.dp),
                ) {
                    Text(
                        it,
                        color = if (it == "DIBLOKIR") KyoraRose else KyoraAccent,
                        fontSize = 7.5.sp,
                        fontWeight = FontWeight.Black,
                    )
                }
            }
            Spacer(Modifier.height(3.dp))
            Text(subtitle, color = KyoraMutedForeground, fontSize = 10.5.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        if (trailingLabel != null) {
            Spacer(Modifier.width(8.dp))
            Row(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (trailingDanger) KyoraRose.copy(alpha = 0.14f) else KyoraPrimary.copy(alpha = 0.16f))
                    .border(
                        1.dp,
                        if (trailingDanger) KyoraRose.copy(alpha = 0.5f) else KyoraPrimary.copy(alpha = 0.45f),
                        RoundedCornerShape(50),
                    )
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            ) {
                Text(
                    trailingLabel,
                    color = if (trailingDanger) KyoraRose else KyoraPrimary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(com.kyora.app.ui.theme.KyoraSecondary)
            .padding(horizontal = 13.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = KyoraMutedForeground, fontSize = 11.5.sp, modifier = Modifier.weight(1f))
        Text(value, color = KyoraForeground, fontSize = 14.sp, fontWeight = FontWeight.Black)
    }
}

@Composable
private fun InfoLine(text: String, success: Boolean = false) {
    Text(
        text,
        color = if (success) KyoraSuccess else KyoraMutedForeground,
        fontSize = 10.sp,
        lineHeight = 15.sp,
    )
}

@Composable
private fun QuickAction(
    icon: ImageVector,
    label: String,
    desc: String,
    busy: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(com.kyora.app.ui.theme.KyoraSecondary)
            .clickable(enabled = !busy) { onClick() }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(KyoraPrimary.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = KyoraPrimary, modifier = Modifier.size(19.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(label, color = KyoraForeground, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(2.dp))
            Text(desc, color = KyoraMutedForeground, fontSize = 10.sp)
        }
        if (busy) {
            CircularProgressIndicator(color = KyoraPrimary, strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
        } else {
            Icon(KyoraIcons.ChevronRight, contentDescription = null, tint = KyoraMutedForeground, modifier = Modifier.size(15.dp))
        }
    }
}

@Composable
private fun PanelField(
    label: String,
    value: String,
    hint: String = "",
    singleLine: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    modifier: Modifier = Modifier,
    onValueChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label, fontSize = 11.sp) },
        placeholder = {
            if (hint.isNotBlank()) {
                Text(hint, fontSize = 11.sp, color = KyoraMutedForeground.copy(alpha = 0.7f))
            }
        },
        singleLine = singleLine,
        minLines = if (singleLine) 1 else 3,
        textStyle = androidx.compose.ui.text.TextStyle(
            fontSize = 12.sp,
            fontFamily = com.kyora.app.ui.theme.KyoraFont,
        ),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = KyoraForeground,
            unfocusedTextColor = KyoraForeground,
            focusedContainerColor = KyoraInput,
            unfocusedContainerColor = KyoraInput,
            focusedBorderColor = KyoraPrimary,
            unfocusedBorderColor = KyoraBorder,
            cursorColor = KyoraPrimary,
            focusedLabelColor = KyoraPrimary,
            unfocusedLabelColor = KyoraMutedForeground,
        ),
    )
}

@Composable
private fun PanelSwitch(
    label: String,
    checked: Boolean,
    busy: Boolean = false,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = KyoraForeground, fontSize = 12.sp, modifier = Modifier.weight(1f))
        // Saat sakelar langsung menyimpan (tanpa tombol Simpan), progresnya tampil kecil di
        // samping supaya terlihat aplikasi memang sedang bekerja.
        if (busy) {
            CircularProgressIndicator(
                color = KyoraPrimary,
                strokeWidth = 2.dp,
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(8.dp))
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = KyoraBackground,
                checkedTrackColor = KyoraAccent,
                uncheckedThumbColor = KyoraMutedForeground,
                uncheckedTrackColor = KyoraInput,
            ),
        )
    }
}

@Composable
private fun PanelChips(
    label: String,
    options: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        Text(label, color = KyoraMutedForeground, fontSize = 10.5.sp)
        Spacer(Modifier.height(6.dp))
        // Digeser ke samping, bukan dipaksa muat satu baris. Sebelumnya tiap pilihan memakai
        // `weight(1f)` sehingga teks panjang terpotong/terbawa ke bawah; sekarang tiap chip
        // selebar isinya, tetap sejajar, dan tinggal digeser kalau melebihi layar.
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            options.forEach { (key, text) ->
                val active = key == selected
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .then(
                            if (active) Modifier.background(com.kyora.app.ui.theme.KyoraPrimaryBrush)
                            else Modifier.background(com.kyora.app.ui.theme.KyoraSecondary)
                        )
                        .clickable { onSelect(key) }
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text,
                        color = if (active) Color.White else KyoraMutedForeground,
                        fontSize = 11.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun SaveButton(busy: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = !busy,
        colors = ButtonDefaults.buttonColors(containerColor = KyoraPrimary),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().height(48.dp),
    ) {
        if (busy) {
            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text("Simpan", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
    }
}

/**
 * Catatan hasil aksi di panel.
 *
 * Warnanya mengikuti jenis pesannya: kegagalan (mis. sesi login tidak dikenali server) tampil
 * MERAH, bukan hijau. Sebelumnya semuanya hijau — sehingga "Login Google diperlukan" terbaca
 * seperti berhasil, padahal itu justru kegagalan.
 */
@Composable
private fun PanelNote(text: String) {
    val hurufKecil = text.lowercase()
    val galat = listOf("login google", "diperlukan", "gagal", "tidak", "sabar", "error").any { hurufKecil.contains(it) }
    val warna = if (galat) KyoraRose else KyoraSuccess
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(com.kyora.app.ui.theme.KacaBrush)
            .border(1.dp, warna.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Column {
            Text(
                if (galat) "ADA YANG GAGAL" else "BERHASIL",
                color = warna,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.5.sp,
            )
            Spacer(Modifier.height(3.dp))
            Text(text, color = warna, fontSize = 11.sp, lineHeight = 16.sp)
            if (galat && hurufKecil.contains("login google")) {
                Spacer(Modifier.height(6.dp))
                Text(
                    "Sesi login tidak dikenali server. Tutup panel, lalu buka Profil → Keluar, " +
                        "dan masuk lagi dengan Google.",
                    color = KyoraMutedForeground,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                )
            }
        }
    }
}
