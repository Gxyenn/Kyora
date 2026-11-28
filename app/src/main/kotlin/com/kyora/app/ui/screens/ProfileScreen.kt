package com.kyora.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.kyora.app.KyoraApplication
import com.kyora.app.data.UserRole
import com.kyora.app.ui.components.ActionRow
import com.kyora.app.ui.components.AppInfoSheet
import com.kyora.app.data.KyoraDownloads
import com.kyora.app.ui.components.GenreChip
import com.kyora.app.ui.components.SectionHeader
import com.kyora.app.ui.components.AdminBadge
import com.kyora.app.ui.components.DevBadge
import com.kyora.app.ui.components.DevRoleChip
import com.kyora.app.ui.components.TagDevBanner
import com.kyora.app.ui.components.UserAvatar
import com.kyora.app.ui.components.gayaTagDev
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraAccent
import com.kyora.app.ui.theme.KyoraAdminBadge
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraRose
import com.kyora.app.ui.theme.kyoraFieldStyle
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.kyora.app.ui.theme.kacaCair
import com.kyora.app.ui.components.kyoraClickable

/**
 * Tab **Profil**.
 *
 * Semua yang berhubungan dengan akun dan pengaturan aplikasi tinggal di sini — bukan lagi ikon
 * gerigi di header beranda. Isinya:
 *
 *  1. **Identitas**: foto profil, nama (bisa diubah), email, dan peran. Admin mendapat centang
 *     biru + label ADMIN; member biasa tidak mendapat tanda apa pun.
 *  2. **Pengaturan tontonan**: kualitas default, autoplay, gestur.
 *  3. **Komentar**: notifikasi balasan.
 *  4. **Penyimpanan**: bersihkan cache API.
 *  5. **Tentang Aplikasi** (membuka popup) dan **Keluar**.
 */
@Composable
fun ProfileScreen(
    reloadKey: Int,
    onRequireLogin: () -> Unit,
    onSignedOut: () -> Unit,
    onOpenOwnerPanel: () -> Unit = {},
    /** Membuka Panel Admin — khusus admin (tanpa akses Developer), isinya pengguna saja. */
    onOpenAdminPanel: () -> Unit = {},
    /** Membuka halaman pengaturan profil (ganti foto/ikon & nama). */
    onOpenProfileSettings: () -> Unit = {},
    /** Membuka katalog tema obrolan. */
    onOpenThemePicker: () -> Unit = {},
    onOpenStylePicker: () -> Unit = {},
    /** Membuka halaman Unduhan (episode yang tersimpan di perangkat). */
    onOpenDownloads: () -> Unit = {},
    /** Membuka halaman Feedback. */
    onOpenFeedback: () -> Unit = {},
    /** Membuka kebijakan privasi (dipindah dari Settings foto ke sini). */
    onOpenPrivacy: () -> Unit = {},
) {
    val repo = KyoraApplication.repo
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Formulir masukan tampil sebagai popup mengambang di atas Profil — bukan pindah halaman.
    var tampilFeedback by remember { mutableStateOf(false) }

    var user by remember { mutableStateOf(repo.currentUser) }
    var quality by remember { mutableStateOf(repo.preferQuality) }
    var autoplay by remember { mutableStateOf(repo.autoplayNext) }
    var gestures by remember { mutableStateOf(repo.gestures) }
    // SATU sakelar untuk semua kabar Kyora: episode/rilis baru, balasan komentar, dan balasan
    // percakapan pribadi. Dulu ada dua sakelar terpisah; sekarang disatukan.
    var notif by remember { mutableStateOf(repo.notif) }
    // Izin notifikasi disimpan sebagai state supaya keterangan di bawah sakelar ikut berubah
    // begitu izinnya diberikan atau ditolak.
    var izinNotifDiberikan by remember { mutableStateOf(repo.izinNotifikasiDiberikan()) }
    var ujiNotifSedang by remember { mutableStateOf(false) }
    var ujiNotifHasil by remember { mutableStateOf<String?>(null) }
    // Android 13+ meminta izin notifikasi. Diminta tepat saat sakelar dinyalakan.
    val izinNotifikasi = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { diberikan ->
        izinNotifDiberikan = diberikan
        if (diberikan) {
            notif = true
            scope.launch { repo.aturNotifikasi(true) }
        } else {
            // Izin ditolak: sakelar dikembalikan mati supaya tidak tampak aktif padahal tidak.
            notif = false
            scope.launch { repo.aturNotifikasi(false) }
        }
    }
    var cacheCleared by remember { mutableStateOf(false) }
    var editingName by remember { mutableStateOf(false) }
    var showAppInfo by remember { mutableStateOf(false) }
    // Konfirmasi keluar akun: keluar itu tindakan yang tidak bisa dibatalkan (harus login ulang),
    // jadi wajar ditanya sekali.
    var showSignOut by remember { mutableStateOf(false) }

    // Sisa jeda ganti nama (ms) yang perlu diberitahukan; > 0 berarti pemberitahuan tampil.
    var renameNotice by remember { mutableStateOf(0L) }
    var renameError by remember { mutableStateOf<String?>(null) }

    var bookmarkCount by remember { mutableStateOf(repo.favourites().size) }
    var historyCount by remember { mutableStateOf(repo.history().size) }

    // Jumlah episode yang siap diputar tanpa internet. Dibaca langsung dari state unduhan, jadi
    // barisnya ikut berubah begitu ada unduhan baru selesai — tanpa perlu keluar-masuk halaman.
    val unduhanSiap = if (KyoraDownloads.siap) KyoraDownloads.store.ringkasan().first else 0

    LaunchedEffect(reloadKey) {
        user = repo.currentUser
        bookmarkCount = repo.favourites().size
        historyCount = repo.history().size
    }

    // Ikuti perubahan identitas secara langsung: `repo.currentUser` adalah state Compose, jadi
    // begitu Developer memberi akses panel (atau identitas berubah), barisnya muncul tanpa perlu
    // keluar-masuk aplikasi.
    LaunchedEffect(repo.currentUser) {
        user = repo.currentUser
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(com.kyora.app.ui.components.kyoraBackdropBrush())
    ) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 0.dp, bottom = 128.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(top = 14.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Profil",
                        color = KyoraForeground,
                        fontSize = 25.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.4).sp,
                    )
                }
            }

            if (user == null) {
                item { SignedOutCard(onLogin = onRequireLogin) }
            } else {
                item {
                    IdentityCard(
                        name = user!!.displayName,
                        email = user!!.email,
                        avatarUrl = user!!.avatarUrl,
                        avatarFrame = user!!.avatarFrame,
                        role = user!!.role,
                        tag = user!!.tag,
                        isDeveloper = user!!.isDeveloper,
                        devTagStyle = user!!.devTagStyle,
                        adminTagStyle = user!!.adminTagStyle,
                        publicId = user!!.publicId,
                        bookmarkCount = bookmarkCount,
                        historyCount = historyCount,
                        // Tombol gerigi di kartu identitas membuka **halaman pengaturan profil**
                        // (foto/ikon + nama), bukan lagi langsung dialog ganti nama.
                        onEditName = { editingName = true },
                        onOpenSettings = onOpenProfileSettings,
                    )
                }
            }

            run {
                val pemilikDev = com.kyora.app.data.AccountConfig.isOwner(user?.email) || user?.isDeveloper == true
                val tiles = buildList {
                    add(BentoTile(KyoraIcons.Download, "Unduhan",
                        if (unduhanSiap > 0) "$unduhanSiap episode siap ditonton tanpa internet" else "Simpan episode untuk ditonton offline",
                        listOf(Color(0xFFFF7EB6), Color(0xFFE5389B)), onOpenDownloads))
                    add(BentoTile(KyoraIcons.ChatBubble, "Tema Obrolan",
                        "Ganti tampilan percakapan pribadimu",
                        listOf(Color(0xFF5EE7F0), Color(0xFF2B8CF0)), onOpenThemePicker))
                    add(BentoTile(KyoraIcons.Star, "Gaya Aplikasi",
                        "Warna aksen dan gaya tampilan Kyora",
                        listOf(Color(0xFF5DE2C0), Color(0xFF14A38B)), onOpenStylePicker))
                    add(BentoTile(KyoraIcons.DeleteSweep, if (cacheCleared) "Cache Bersih" else "Bersihkan Cache",
                        "Hapus cache API untuk melegakan penyimpanan",
                        listOf(Color(0xFFFFB86B), Color(0xFFF2761E))) {
                        repo.api.clearCache(); cacheCleared = true
                    })
                    add(BentoTile(KyoraIcons.History, "Sinkron Akun",
                        if (repo.cloud.configured) "Tarik ulang koleksi & riwayat dari akun" else "Data tersimpan di perangkat ini",
                        listOf(Color(0xFF93C5FD), Color(0xFF1D4ED8))) {
                        if (repo.cloud.configured) {
                            scope.launch {
                                repo.pullFromCloud()
                                bookmarkCount = repo.favourites().size
                                historyCount = repo.history().size
                            }
                        }
                    })
                    if (pemilikDev) {
                        add(BentoTile(KyoraIcons.AdminPanelSettings, "Panel Developer",
                            "Admin, pengumuman, perawatan, dan rilis",
                            listOf(Color(0xFFFF8A8A), Color(0xFFE5484D)), onOpenOwnerPanel))
                    } else if (user?.role == UserRole.ADMIN) {
                        add(BentoTile(KyoraIcons.AdminPanelSettings, "Panel Admin",
                            "Lihat daftar pengguna Kyora",
                            listOf(Color(0xFFFF8A8A), Color(0xFFE5484D)), onOpenAdminPanel))
                    }
                    add(BentoTile(KyoraIcons.Send, "Kirim Masukan",
                        "Lapor bug atau saran fitur, rahasia ke Developer",
                        listOf(Color(0xFF7FA8FF), Color(0xFF3B5BDB))) { tampilFeedback = true })
                    add(BentoTile(KyoraIcons.Lock, "Kebijakan Privasi",
                        "Cara Kyora menjaga datamu",
                        listOf(Color(0xFF8BE28B), Color(0xFF2EA043)), onOpenPrivacy))
                    add(BentoTile(KyoraIcons.Info, "Tentang Aplikasi",
                        "Versi dan info Kyora",
                        listOf(Color(0xFF93C5FD), Color(0xFF2563EB))) { showAppInfo = true })
                    if (user != null) {
                        add(BentoTile(KyoraIcons.Logout, "Keluar",
                            "Keluar dari akun Google ini",
                            listOf(Color(0xFFFF6B6B), Color(0xFFC92A2A))) { showSignOut = true })
                    }
                }
                val baris = tiles.chunked(2)
                items(baris.size) { i ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        baris[i].forEach { BentoCard(it, Modifier.weight(1f)) }
                        if (baris[i].size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }

            item {
                SettingsGroup("Kualitas Default") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf("360p", "480p", "720p", "1080p")) { q ->
                            GenreChip(
                                label = q,
                                selected = q == quality,
                                onClick = { quality = q; repo.preferQuality = q },
                            )
                        }
                    }
                }
            }

            item {
                SettingsGroup("Streaming") {
                    ToggleRow(
                        title = "Putar episode berikutnya otomatis",
                        subtitle = "Lanjut ke episode selanjutnya saat video habis",
                        checked = autoplay,
                        onChange = { autoplay = it; repo.autoplayNext = it },
                    )
                    Spacer(Modifier.height(12.dp))
                    ToggleRow(
                        title = "Gestur layar",
                        subtitle = "Geser untuk kecerahan & volume, ketuk dua kali untuk lompat 10 detik",
                        checked = gestures,
                        onChange = { gestures = it; repo.gestures = it },
                    )
                }
            }

            item {
                SettingsGroup("Notifikasi") {
                    ToggleRow(
                        title = "Notifikasi",
                        subtitle = "Beri tahu saat ada episode/anime baru, komentarmu dibalas, atau " +
                            "ada balasan di obrolan pribadimu. Chat Global tidak termasuk",
                        checked = notif,
                        onChange = { aktif ->
                            notif = aktif
                            val perluIzin = aktif && !izinNotifDiberikan
                            if (perluIzin) {
                                izinNotifikasi.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                scope.launch { repo.aturNotifikasi(aktif) }
                            }
                        },
                    )
                    // Kalau izin Android-nya belum diberikan, jelaskan supaya tidak bingung kenapa
                    // tidak ada notifikasi yang masuk.
                    if (!izinNotifDiberikan) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Izin notifikasi belum diberikan. Nyalakan sakelar di atas untuk " +
                                "memintanya — tanpa izin itu, kabar episode baru tidak bisa masuk.",
                            color = KyoraRose,
                            fontSize = 10.5.sp,
                            lineHeight = 15.sp,
                        )
                    }

                    // Uji notifikasi hanya untuk admin dan Developer — alat pemeriksaan internal.
                    val bolehUjiNotif = user?.role == UserRole.ADMIN || user?.isDeveloper == true
                    if (bolehUjiNotif && izinNotifDiberikan) {
                        Spacer(Modifier.height(12.dp))
                        ActionRow(
                            label = "Kirim notifikasi uji",
                            icon = KyoraIcons.Notif,
                            trailing = if (ujiNotifSedang) "Mengirim…" else null,
                            onClick = {
                                ujiNotifSedang = true
                                scope.launch {
                                    val jumlah = repo.ujiNotifikasi()
                                    ujiNotifHasil = when {
                                        jumlah == null -> "Gagal menghubungi server. Coba lagi nanti."
                                        jumlah > 0 -> "Terkirim — cek panel notifikasi HP-mu."
                                        else -> "Belum terkirim. Buka ulang aplikasi (biar perangkat terdaftar) lalu coba lagi."
                                    }
                                    ujiNotifSedang = false
                                }
                            },
                        )
                        ujiNotifHasil?.let {
                            Spacer(Modifier.height(6.dp))
                            Text(it, color = KyoraMutedForeground, fontSize = 10.5.sp)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Semua kabar Kyora muncul di panel notifikasi HP, bukan hanya di lonceng " +
                            "dalam aplikasi. Mengetuknya langsung membuka episode, komentar, atau " +
                            "percakapan yang dimaksud.",
                        color = KyoraMutedForeground,
                        fontSize = 10.5.sp,
                        lineHeight = 15.sp,
                    )
                }
            }


            item {
                Text(
                    "Kyora · dibuat oleh Gxyenn",
                    color = KyoraMutedForeground.copy(alpha = 0.7f),
                    fontSize = 10.sp,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
    }

    if (showSignOut) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showSignOut = false },
            containerColor = com.kyora.app.ui.theme.KacaDialog,
            shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
            title = {
                Text(
                    "Keluar dari akun?",
                    color = KyoraForeground,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Column {
                    Text(
                        "Koleksi dan riwayatmu tetap tersimpan di akun, jadi tidak ada yang hilang. " +
                            "Untuk kembali, kamu perlu masuk lagi dengan Google.",
                        color = KyoraMutedForeground,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSignOut = false
                        scope.launch {
                            // Keluar dari akun = kembali seperti baru dipasang: seluruh state lokal
                            // dibersihkan (preferensi, cache, penanda onboarding), kecuali berkas
                            // episode yang sudah diunduh yang tetap dipertahankan.
                            repo.bersihkanUntukKeluar(context)
                            user = null
                            onSignedOut()
                        }
                    },
                ) {
                    Text("Keluar", color = KyoraRose, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOut = false }) {
                    Text("Batal", color = KyoraMutedForeground)
                }
            },
        )
    }

    if (showAppInfo) {
        AppInfoSheet(
            appVersion = com.kyora.app.BuildConfig.VERSION_NAME,
            onDismiss = { showAppInfo = false },
        )
    }

    if (renameNotice > 0L) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { renameNotice = 0L },
            containerColor = com.kyora.app.ui.theme.KacaDialog,
            shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
            title = {
                Text("Nama belum bisa diubah", color = KyoraForeground, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    "Nama tampilan hanya bisa diubah sekali per jam. Coba lagi dalam " +
                        sisaWaktu(renameNotice) + ".",
                    color = KyoraMutedForeground,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                )
            },
            confirmButton = {
                TextButton(onClick = { renameNotice = 0L }) {
                    Text("Mengerti", color = KyoraPrimary, fontWeight = FontWeight.Bold)
                }
            },
        )
    }

    renameError?.let { pesan ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { renameError = null },
            containerColor = com.kyora.app.ui.theme.KacaDialog,
            shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
            title = { Text("Gagal menyimpan nama", color = KyoraForeground, fontSize = 15.sp, fontWeight = FontWeight.Bold) },
            text = { Text(pesan, color = KyoraMutedForeground, fontSize = 12.sp, lineHeight = 18.sp) },
            confirmButton = {
                TextButton(onClick = { renameError = null }) {
                    Text("Tutup", color = KyoraPrimary, fontWeight = FontWeight.Bold)
                }
            },
        )
    }

    if (editingName) {
        UsernameDialog(
            initial = user?.displayName.orEmpty(),
            onDismiss = { editingName = false },
            onConfirm = { nama ->
                scope.launch {
                    repo.updateUsername(nama)
                        .onSuccess {
                            user = repo.currentUser
                            editingName = false
                        }
                        .onFailure { err ->
                            editingName = false
                            renameError = err.message ?: "Tidak bisa menyimpan nama sekarang."
                        }
                }
            },
        )
    }
    // Popup masukan mengambang. FeedbackScreen memang berupa ModalBottomSheet, jadi
    // memasukkannya di sini membuat formulir muncul di atas Profil tanpa berpindah halaman.
    if (tampilFeedback) {
        FeedbackScreen(onBack = { tampilFeedback = false })
    }
}

/* --------------------------------------------------------------------------------- kartu akun ---- */

private val GlassFill = Color.White.copy(alpha = 0.06f)
private val GlassLine = Color.White.copy(alpha = 0.10f)

@Composable
private fun GlassPill(label: String?, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, GlassLine, RoundedCornerShape(50))
            .clickable { onClick() }
            .padding(horizontal = if (label != null) 14.dp else 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = label ?: "Pengaturan", tint = KyoraForeground, modifier = Modifier.size(16.dp))
        if (label != null) {
            Spacer(Modifier.width(7.dp))
            Text(label, color = KyoraForeground, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun IdentityCard(
    name: String,
    email: String,
    avatarUrl: String?,
    avatarFrame: String = "",
    role: UserRole,
    tag: String = "",
    isDeveloper: Boolean = false,
    devTagStyle: String = "",
    adminTagStyle: String = "",
    publicId: String = "",
    bookmarkCount: Int,
    historyCount: Int,
    onEditName: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    val sebagaiDeveloper = isDeveloper ||
        com.kyora.app.data.AccountConfig.isOwner(email) ||
        (role == UserRole.ADMIN && tag.equals("developer", true))
    val pangkat = when {
        sebagaiDeveloper -> "DEVELOPER"
        role == UserRole.ADMIN -> "ADMIN"
        tag.isNotBlank() -> tag.uppercase()
        else -> "MEMBER"
    }
    val bentukKartu = RoundedCornerShape(28.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .kacaCair(bentukKartu, elevasi = 14.dp)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            // Pil kiri: ID publik, ketuk untuk menyalin.
            GlassPill(
                label = if (publicId.isBlank()) "Profil" else "ID $publicId",
                icon = KyoraIcons.Person,
            ) {
                if (publicId.isNotBlank()) {
                    clipboard.setText(androidx.compose.ui.text.AnnotatedString(publicId))
                }
            }
            Spacer(Modifier.weight(1f))
            GlassPill("Edit", KyoraIcons.Edit, onEditName)
            Spacer(Modifier.width(8.dp))
            GlassPill(null, KyoraIcons.Settings, onOpenSettings)
        }

        Spacer(Modifier.height(18.dp))
        Box(contentAlignment = Alignment.BottomCenter) {
            Box(
                Modifier
                    .padding(bottom = 10.dp)
                    .border(2.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                    .padding(5.dp),
            ) {
                UserAvatar(avatarUrl, name, 104.dp, frameStyle = avatarFrame.ifBlank { null })
            }
            Text(
                pangkat,
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.8.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(
                        com.kyora.app.ui.theme.KyoraPrimaryBrush,
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(50))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            )
        }

        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                name,
                color = KyoraForeground,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (sebagaiDeveloper) {
                Spacer(Modifier.width(6.dp))
                DevBadge(size = 18.dp, gaya = devTagStyle)
            } else if (role == UserRole.ADMIN) {
                Spacer(Modifier.width(6.dp))
                AdminBadge(size = 18.dp)
            }
        }
        if (sebagaiDeveloper || role == UserRole.ADMIN) {
            Spacer(Modifier.height(6.dp))
            val akun = com.kyora.app.KyoraApplication.repo.currentUser
            // Pita yang sama seperti di chat; medalinya sudah ada di samping nama.
            com.kyora.app.ui.components.LencanaPeran(
                isOwner = sebagaiDeveloper,
                role = role,
                tag = akun?.tag.orEmpty(),
                devTagStyle = devTagStyle,
                adminTagStyle = akun?.adminTagStyle.orEmpty(),
                fontSize = 9f,
                denganMedali = false,
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(
            email,
            color = KyoraMutedForeground,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        Spacer(Modifier.height(14.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(GlassLine))
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth()) {
            MiniStat("Bookmark", bookmarkCount.toString(), Modifier.weight(1f))
            Box(Modifier.width(1.dp).height(30.dp).background(GlassLine))
            MiniStat("Riwayat", historyCount.toString(), Modifier.weight(1f))
        }
    }
}

private class BentoTile(
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val title: String,
    val subtitle: String,
    val gradient: List<Color>,
    val onClick: () -> Unit,
)

@Composable
private fun BentoCard(tile: BentoTile, modifier: Modifier = Modifier) {
    val bentuk = RoundedCornerShape(22.dp)
    Column(
        modifier
            .height(132.dp)
            .kacaCair(bentuk, elevasi = 14.dp)
            .kyoraClickable(onClick = tile.onClick)
            .padding(14.dp),
    ) {
        Box(
            Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(com.kyora.app.ui.theme.kilapBrush(tile.gradient)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(tile.icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.weight(1f))
        Text(
            tile.title,
            color = KyoraForeground,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            tile.subtitle,
            color = KyoraMutedForeground,
            fontSize = 10.5.sp,
            lineHeight = 14.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun MiniStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = KyoraForeground, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
        Text(label, color = KyoraMutedForeground, fontSize = 10.sp)
    }
}

@Composable
private fun SignedOutCard(onLogin: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(com.kyora.app.ui.theme.KacaBrush)
            .border(1.dp, KyoraPrimary.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            .padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(KyoraIcons.AccountCircle, contentDescription = null, tint = KyoraPrimary, modifier = Modifier.size(38.dp))
        Spacer(Modifier.height(10.dp))
        Text("Belum masuk", color = KyoraForeground, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(
            "Masuk dengan Google untuk menyimpan bookmark, riwayat, dan berkomentar.",
            color = KyoraMutedForeground,
            fontSize = 11.5.sp,
            lineHeight = 16.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        Spacer(Modifier.height(14.dp))
        Row(
            Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(com.kyora.app.ui.theme.KyoraPrimaryBrush)
                .clickable { onLogin() }
                .padding(horizontal = 20.dp, vertical = 10.dp),
        ) {
            Text("Masuk dengan Google", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/* ------------------------------------------------------------------------------- pengaturan ---- */

@Composable
private fun SettingsGroup(title: String, content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(com.kyora.app.ui.theme.KacaBrush)
            .border(1.dp, GlassLine, RoundedCornerShape(22.dp))
            .padding(15.dp),
    ) {
        // Judul polos tanpa garis aksen — sesuai permintaan pengguna.
        SectionHeader(title = title)
        content()
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (checked) KyoraPrimary.copy(alpha = 0.08f) else Color.Transparent,
            )
            .padding(horizontal = if (checked) 10.dp else 0.dp, vertical = if (checked) 8.dp else 0.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = KyoraForeground, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, color = KyoraMutedForeground, fontSize = 10.5.sp, lineHeight = 14.sp)
        }
        Spacer(Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = KyoraPrimary,
                uncheckedThumbColor = KyoraMutedForeground,
                uncheckedTrackColor = KyoraBorder,
            ),
        )
    }
}

/* ---------------------------------------------------------------------------------- dialog ---- */

@Composable
private fun UsernameDialog(
    initial: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var value by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = com.kyora.app.ui.theme.KacaDialog,
            shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
        title = {
            Text("Ubah nama tampilan", color = KyoraForeground, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        },
        text = {
            Column {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(KyoraBorder.copy(alpha = 0.4f))
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                ) {
                    if (value.isEmpty()) {
                        Text("Nama baru…", color = KyoraMutedForeground, fontSize = 12.5.sp)
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = { value = it.take(28) },
                        singleLine = true,
                        textStyle = kyoraFieldStyle(KyoraForeground, 12.5.sp),
                        cursorBrush = SolidColor(KyoraPrimary),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Nama ini tampil di komentar dan halaman profil.",
                    color = KyoraMutedForeground,
                    fontSize = 10.5.sp,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(value) }) {
                Text("Simpan", color = KyoraPrimary, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal", color = KyoraMutedForeground)
            }
        },
    )
}


/** Sisa waktu dalam bahasa manusia: "43 menit", "1 jam 5 menit". */
private fun sisaWaktu(ms: Long): String {
    val menit = (ms / 60_000L).coerceAtLeast(1L)
    return if (menit < 60) "$menit menit"
    else {
        val jam = menit / 60
        val sisa = menit % 60
        if (sisa == 0L) "$jam jam" else "$jam jam $sisa menit"
    }
}
