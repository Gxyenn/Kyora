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
                        onEditName = onOpenProfileSettings,
                    )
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

            // Unduhan: pintu masuk ke episode yang sudah tersimpan di perangkat. Ditaruh
            // sebelum Penyimpanan karena ini yang paling sering dicari orang.
            item {
                SettingsGroup("Unduhan") {
                    ActionRow(
                        label = "Unduhan saya",
                        icon = KyoraIcons.Download,
                        trailing = if (unduhanSiap > 0) "$unduhanSiap episode" else "Belum ada",
                        onClick = onOpenDownloads,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Episode yang sudah tersimpan bisa ditonton tanpa internet — termasuk saat " +
                            "aplikasi dibuka dalam keadaan koneksi putus.",
                        color = KyoraMutedForeground,
                        fontSize = 10.5.sp,
                        lineHeight = 15.sp,
                    )
                }
            }

            // Tema: warna, latar, dan animasi untuk SELURUH aplikasi — satu tempat.
            //
            // Dulu terpisah jadi "Gaya Aplikasi" dan "Tema Obrolan", sehingga pengguna harus
            // menebak mana yang mengubah apa, dan dua-duanya bisa saling menimpa. Sekarang satu
            // baris, satu layar.
            item {
                SettingsGroup("Tema") {
                    ActionRow(
                        label = "Warna, latar & animasi",
                        icon = KyoraIcons.Whatshot,
                        trailing = com.kyora.app.ui.theme.StyleStore.aktif.value.aksen.nama,
                        onClick = onOpenThemePicker,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Mengubah warna aksen, latar belakang, dan animasi untuk seluruh aplikasi, " +
                            "termasuk obrolan. Perubahan baru berlaku setelah ditekan Simpan.",
                        color = KyoraMutedForeground,
                        fontSize = 10.5.sp,
                        lineHeight = 15.sp,
                    )
                }
            }

            item {
                SettingsGroup("Penyimpanan") {
                    ActionRow(
                        label = if (cacheCleared) "Cache dibersihkan" else "Bersihkan cache",
                        icon = KyoraIcons.DeleteSweep,
                        trailing = if (cacheCleared) "Selesai" else null,
                        onClick = {
                            repo.api.clearCache()
                            cacheCleared = true
                        },
                    )
                    Spacer(Modifier.height(8.dp))
                    ActionRow(
                        label = "Sinkronkan ulang data akun",
                        icon = KyoraIcons.History,
                        // Tidak menyebut nama layanan tempat data disimpan — cukup keadaannya.
                        trailing = if (repo.cloud.configured) "Tersinkron" else "Lokal",
                        onClick = {
                            // Hanya berguna kalau backend sudah disiapkan; kalau belum,
                            // tarikan akan gagal diam-diam dan itu membingungkan.
                            if (repo.cloud.configured) {
                                scope.launch {
                                    repo.pullFromCloud()
                                    bookmarkCount = repo.favourites().size
                                    historyCount = repo.history().size
                                }
                            }
                        },
                    )
                }
            }

            // DUA panel terpisah: Panel Developer (hanya Developer/pemilik) dan Panel Admin
            // (hanya admin biasa — isinya pengguna saja). Masing-masing tidak bisa dibuka dari
            // menu yang bukan haknya.
            val pemilikDev = com.kyora.app.data.AccountConfig.isOwner(user?.email) || user?.isDeveloper == true
            if (pemilikDev) {
                item {
                    SettingsGroup("Developer") {
                        ActionRow(
                            label = "Panel Developer",
                            icon = KyoraIcons.AdminPanelSettings,
                            trailing = "Kelola",
                            onClick = onOpenOwnerPanel,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Kelola admin, pemblokiran, popup pengumuman, tautan sosial, mode perawatan, dan rilis.",
                            color = KyoraMutedForeground,
                            fontSize = 10.5.sp,
                            lineHeight = 15.sp,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                    }
                }
            } else if (user?.role == com.kyora.app.data.UserRole.ADMIN) {
                item {
                    SettingsGroup("Admin") {
                        ActionRow(
                            label = "Panel Admin",
                            icon = KyoraIcons.AdminPanelSettings,
                            trailing = "Buka",
                            onClick = onOpenAdminPanel,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Lihat daftar pengguna Kyora.",
                            color = KyoraMutedForeground,
                            fontSize = 10.5.sp,
                            lineHeight = 15.sp,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                    }
                }
            }

            item {
                SettingsGroup("Lainnya") {
                    ActionRow(
                        label = "Tentang Aplikasi",
                        icon = KyoraIcons.Info,
                        onClick = { showAppInfo = true },
                    )
                    if (user != null) {
                        Spacer(Modifier.height(8.dp))
                        ActionRow(
                            label = "Keluar dari akun",
                            icon = KyoraIcons.Logout,
                            danger = true,
                            onClick = { showSignOut = true },
                        )
                    }
                    // Kebijakan privasi — dipindah ke sini dari layar Settings foto.
                    Spacer(Modifier.height(10.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(KyoraCard)
                            .border(1.dp, KyoraBorder.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                            .clickable { onOpenPrivacy() }
                            .padding(horizontal = 15.dp, vertical = 13.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                KyoraIcons.Info,
                                contentDescription = null,
                                tint = KyoraMutedForeground,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                "Kebijakan Privasi",
                                color = KyoraForeground,
                                fontSize = 12.sp,
                                modifier = Modifier.weight(1f),
                            )
                            Text("Buka", color = KyoraMutedForeground, fontSize = 10.5.sp)
                        }
                    }

                    // Feedback: paling bawah, terpisah visual - SELURUH KARTU CLICKABLE
                    Spacer(Modifier.height(16.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(KyoraPrimary.copy(alpha = 0.12f))
                            .border(1.dp, KyoraPrimary.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                            // `clickable` dipasang **sebelum** `padding` supaya seluruh kartu benar-benar
                            // bisa ditekan. Sebelumnya urutannya terbalik, jadi area 15dp di tepi kartu
                            // (termasuk sebagian teksnya) tidak merespons sentuhan.
                            .clickable { tampilFeedback = true }
                            .padding(15.dp),
                    ) {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "Kirim Masukan",
                                    color = KyoraPrimary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    "Lapor bug, saran fitur, atau keluhan. Dikirim rahasia ke Developer.",
                                    color = KyoraMutedForeground,
                                    fontSize = 10.5.sp,
                                    lineHeight = 14.sp,
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Box(
                                Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(KyoraPrimary),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    KyoraIcons.Send,
                                    contentDescription = "Kirim feedback",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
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
            containerColor = KyoraCard,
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
            containerColor = KyoraCard,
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
            containerColor = KyoraCard,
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
) {
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    val sebagaiDeveloper = isDeveloper ||
        com.kyora.app.data.AccountConfig.isOwner(email) ||
        (role == UserRole.ADMIN && tag.equals("developer", true))
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(KyoraCard)
            .border(1.dp, KyoraBorder.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            UserAvatar(avatarUrl, name, 58.dp, frameStyle = avatarFrame.ifBlank { null })
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                // Nama + satu lencana saja. Pita tag dipindah ke baris chip di bawah email
                // supaya baris nama tetap lega dan tidak bertumpuk.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        name,
                        color = KyoraForeground,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (sebagaiDeveloper) {
                        Spacer(Modifier.width(5.dp))
                        DevBadge(size = 15.dp, gayaBingkai = gayaTagDev(devTagStyle).bingkai)
                    } else if (role == UserRole.ADMIN) {
                        Spacer(Modifier.width(5.dp))
                        AdminBadge(size = 15.dp)
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    email,
                    color = KyoraMutedForeground,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Pita tag (jika ada) — hanya satu, tidak dobel dengan lencana di atas.
                    if (sebagaiDeveloper) {
                        DevRoleChip(
                            fontSize = 8.5f,
                            gaya = devTagStyle,
                            denganLencana = false,
                        )
                    } else if (role == UserRole.ADMIN && adminTagStyle.isNotBlank()) {
                        TagDevBanner(
                            style = gayaTagDev(adminTagStyle),
                            teks = tag.ifBlank { "ADMIN" }.uppercase(),
                            fontSize = 8.5f,
                        )
                    } else if (tag.isNotBlank()) {
                        Text(
                            tag.uppercase(),
                            color = KyoraAccent,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(KyoraAccent.copy(alpha = 0.14f))
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }
                    // ID publik: nomor 1–9 digit milik akun ini. Ketuk untuk menyalin.
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(KyoraBorder.copy(alpha = 0.35f))
                            .clickable {
                                if (publicId.isNotBlank()) {
                                    clipboard.setText(
                                        androidx.compose.ui.text.AnnotatedString(publicId),
                                    )
                                }
                            }
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            if (publicId.isBlank()) "ID belum dibuat" else "ID $publicId",
                            color = KyoraMutedForeground,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.3.sp,
                        )
                        if (publicId.isNotBlank()) {
                            Spacer(Modifier.width(5.dp))
                            Icon(
                                KyoraIcons.ContentCopy,
                                contentDescription = "Salin ID",
                                tint = KyoraMutedForeground.copy(alpha = 0.7f),
                                modifier = Modifier.size(9.dp),
                            )
                        }
                    }
                }
            }
            Box(
                Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(KyoraBorder.copy(alpha = 0.5f))
                    .clickable { onEditName() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    KyoraIcons.Settings,
                    contentDescription = "Ubah nama",
                    tint = KyoraForeground,
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth()) {
            MiniStat("Bookmark", bookmarkCount.toString(), Modifier.weight(1f))
            Box(
                Modifier
                    .width(1.dp)
                    .height(30.dp)
                    .background(KyoraBorder)
            )
            MiniStat("Riwayat", historyCount.toString(), Modifier.weight(1f))
        }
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
            .background(KyoraCard)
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
                .background(KyoraPrimary)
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
            .clip(RoundedCornerShape(16.dp))
            .background(KyoraCard)
            .border(1.dp, KyoraBorder.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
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
        containerColor = KyoraCard,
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
