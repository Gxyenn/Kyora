package com.kyora.app.ui.screens

import com.kyora.app.ui.components.latarGelembung
import android.content.pm.PackageManager
import android.os.Build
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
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
import com.kyora.app.ui.components.KyoraIdChip
import com.kyora.app.ui.components.SectionHeader
import com.kyora.app.ui.components.AdminBadge
import com.kyora.app.ui.components.DevBadge
import com.kyora.app.ui.components.DevRoleChip
import com.kyora.app.ui.components.TagDevBanner
import com.kyora.app.ui.components.UserAvatar
import com.kyora.app.ui.components.ProfileBackdrop
import com.kyora.app.ui.components.gayaTagDev
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraAccent
import com.kyora.app.ui.theme.KyoraAdminBadge
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraHairline
import com.kyora.app.ui.theme.KyoraHairlineSoft
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraRose
import com.kyora.app.ui.theme.kyoraFieldStyle
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.kyora.app.ui.components.kyoraClickable

/**
 * Tab **Profil**.
 *
 * Semua yang berhubungan dengan akun dan pengaturan aplikasi tinggal di sini — bukan lagi ikon
 * gerigi di header beranda. Isinya:
 *
 *  1. **Identitas**: foto profil, nama (bisa diubah), email, dan peran. Admin mendapat centang
 *     biru + label ADMIN; member biasa tidak mendapat tanda apa pun.
 *  2. Tombol **Pengaturan**: edit profil, notifikasi, kualitas default, dan gestur.
 *  4. **Penyimpanan**: bersihkan cache API.
 *  5. **Tentang Aplikasi** (membuka popup) dan **Keluar**.
 */
@Composable
fun ProfileScreen(
    reloadKey: Int,
    onRequireLogin: () -> Unit,
    onSignedOut: () -> Unit,
    onOpenOwnerPanel: () -> Unit = {},
    onOpenPanelTransaksi: () -> Unit = {},
    /** Membuka Panel Admin — khusus admin (tanpa akses Developer), isinya pengguna saja. */
    onOpenAdminPanel: () -> Unit = {},
    /** Membuka halaman Pengaturan. */
    onOpenProfileSettings: () -> Unit = {},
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
    var cacheCleared by remember { mutableStateOf(false) }
    var showAppInfo by remember { mutableStateOf(false) }
    // Konfirmasi keluar akun: keluar itu tindakan yang tidak bisa dibatalkan (harus login ulang),
    // jadi wajar ditanya sekali.
    var showSignOut by remember { mutableStateOf(false) }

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
        // Profil sendiri juga mengisi catatan lencana bersama — sumber lain (chat, komentar,
        // leaderboard) bisa datang tanpa kolom peran/gaya, jadi data dari sini yang terlengkap.
        user?.let { u ->
            com.kyora.app.data.ProfilLencana.catat(
                u.id,
                com.kyora.app.data.ProfilLencana.Info(
                    developer = u.isDeveloper || com.kyora.app.data.AccountConfig.isOwner(u.email),
                    role = u.role,
                    tag = u.tag,
                    devTagStyle = u.devTagStyle,
                    adminTagStyle = u.adminTagStyle,
                    bingkai = u.avatarFrame,
                    levelRank = u.levelRank,
                    donorRank = u.donorRank,
                    giveawayRank = u.giveawayRank,
                    premium = u.premiumUntil > System.currentTimeMillis(),
                    premiumStyle = u.premiumTagStyle,
                ),
            )
        }
    }

    Box(
        Modifier
            .fillMaxSize()
    ) {
        LazyColumn(
            Modifier.fillMaxSize(),
            // Padding horizontal ditangani per-item: kartu sampul profil harus full-bleed,
            // dari tepi kiri/kanan sampai ke paling atas layar.
            contentPadding = PaddingValues(top = 0.dp, bottom = 120.dp + com.kyora.app.ui.components.RuangBawah.mini),
            // 20 dp antar blok, 12 dp di dalam panel: jarak antar kelompok selalu lebih besar
            // daripada jarak di dalamnya, jadi tiap blok terbaca sebagai satu kesatuan.
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            if (user == null) {
                item {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Profil",
                            color = KyoraForeground,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.2).sp,
                        )
                    }
                }
                item {
                    Box(Modifier.padding(horizontal = 16.dp)) { SignedOutCard(onLogin = onRequireLogin) }
                }
            } else {
                item {
                    // Catatan lencana bersama menang atas kolom `user` yang mungkin belum lengkap
                    // (mis. hasil sinkron lama tanpa peran/gaya). Bila belum ada, pakai data user.
                    val catatan = user?.let { com.kyora.app.data.ProfilLencana[it.id] }
                    IdentityCard(
                        userId = user!!.id,
                        name = user!!.displayName,
                        email = user!!.email,
                        avatarUrl = user!!.avatarUrl,
                        avatarFrame = catatan?.bingkai ?: user!!.avatarFrame,
                        role = catatan?.role ?: user!!.role,
                        tag = catatan?.tag ?: user!!.tag,
                        isDeveloper = catatan?.developer ?: user!!.isDeveloper,
                        devTagStyle = catatan?.devTagStyle ?: user!!.devTagStyle,
                        adminTagStyle = catatan?.adminTagStyle ?: user!!.adminTagStyle,
                        publicId = user!!.publicId,
                        levelRank = catatan?.levelRank ?: user!!.levelRank,
                        donorRank = catatan?.donorRank ?: user!!.donorRank,
                        giveawayRank = catatan?.giveawayRank ?: user!!.giveawayRank,
                        backgroundUrl = user!!.backgroundUrl,
                        backgroundBlur = user!!.backgroundBlur,
                        backgroundType = user!!.backgroundType,
                        backgroundScale = user!!.backgroundScale,
                        backgroundShiftX = user!!.backgroundShiftX,
                        backgroundShiftY = user!!.backgroundShiftY,
                        bookmarkCount = bookmarkCount,
                        historyCount = historyCount,
                        onOpenSettings = onOpenProfileSettings,
                    )
                }
                item {
                    com.kyora.app.ui.components.KartuLevel(repo.myId, Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                }
            }

            item {
                // SATU panel menu, bukan beberapa kelompok terpisah: semua pintasan duduk di
                // dalam satu permukaan kaca dan dipisahkan garis tipis, jadi blok ini terbaca
                // sebagai satu kesatuan — mulai dari unduhan sampai keluar.
                val pemilikDev = com.kyora.app.data.AccountConfig.isOwner(user?.email) || user?.isDeveloper == true
                val menu = buildList {
                    // Saat belum masuk tidak ada kartu identitas, jadi pintunya ada di sini.
                    if (user == null) {
                        add(BentoTile(KyoraIcons.Settings, "Pengaturan",
                            "Notifikasi, kualitas video, gestur",
                            AksenMenu.Biru, onClick = onOpenProfileSettings))
                    }
                    add(BentoTile(KyoraIcons.Download, "Unduhan",
                        if (unduhanSiap > 0) "$unduhanSiap episode siap offline" else "Simpan episode untuk offline",
                        AksenMenu.Pink,
                        // Satu-satunya baris yang menyala: hanya saat benar-benar ada unduhan.
                        sorot = unduhanSiap > 0,
                        onClick = onOpenDownloads,
                    ))
                    add(BentoTile(KyoraIcons.History, "Sinkron akun",
                        if (repo.cloud.configured) "Tarik ulang koleksi & riwayat" else "Data tersimpan di perangkat",
                        AksenMenu.Biru,
                        onClick = {
                            if (repo.cloud.configured) {
                                scope.launch {
                                    repo.pullFromCloud()
                                    bookmarkCount = repo.favourites().size
                                    historyCount = repo.history().size
                                }
                            }
                        },
                    ))
                    add(BentoTile(KyoraIcons.DeleteSweep, if (cacheCleared) "Cache bersih" else "Bersihkan cache",
                        "Kosongkan cache gambar & data",
                        AksenMenu.Amber,
                        onClick = { repo.api.clearCache(); cacheCleared = true },
                    ))
                    // Panel Transaksi: khusus Developer Utama, diletakkan tepat di ATAS Panel
                    // developer. Verifikasi & monitoring Premium tidak lagi ada di Pengaturan.
                    if (com.kyora.app.data.AccountConfig.isOwner(user?.email)) {
                        add(BentoTile(KyoraIcons.Verified, "Panel Transaksi",
                            "Verifikasi & monitoring Premium",
                            AksenMenu.Indigo, onClick = onOpenPanelTransaksi))
                    }
                    if (pemilikDev) {
                        // Developer Utama memakai Panel Developer (filter kata Chat Global ada
                        // di tab Ringkasan di sana) — TIDAK diberi baris Panel Admin juga,
                        // supaya panelnya tidak ganda.
                        add(BentoTile(KyoraIcons.AdminPanelSettings, "Panel developer",
                            "Admin, pengumuman, dan rilis",
                            AksenMenu.Merah, onClick = onOpenOwnerPanel))
                    } else if (user?.role == UserRole.ADMIN) {
                        add(BentoTile(KyoraIcons.AdminPanelSettings, "Panel admin",
                            "Pengguna, blokir, filter chat",
                            AksenMenu.Merah, onClick = onOpenAdminPanel))
                    }
                    add(BentoTile(KyoraIcons.Send, "Kirim masukan",
                        "Lapor bug atau saran fitur",
                        AksenMenu.Indigo, onClick = { tampilFeedback = true }))
                    add(BentoTile(KyoraIcons.Lock, "Kebijakan privasi",
                        "Cara Kyora menjaga datamu",
                        AksenMenu.Hijau, onClick = onOpenPrivacy))
                    add(BentoTile(KyoraIcons.Info, "Tentang aplikasi",
                        "Versi dan info Kyora",
                        AksenMenu.Abu, onClick = { showAppInfo = true }))
                    if (user != null) {
                        add(BentoTile(KyoraIcons.Logout, "Keluar",
                            "Keluar dari akun Google ini",
                            com.kyora.app.ui.theme.KyoraRose,
                            onClick = { showSignOut = true }))
                    }
                }
                MenuProfil(menu)
            }
        }
    }

    if (showSignOut) {
        com.kyora.app.ui.components.KyoraAlertDialog(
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
            bahaya = true,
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
                    Text("Keluar", color = Color.White, fontWeight = FontWeight.Bold)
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

    // Popup masukan mengambang. FeedbackScreen memang berupa ModalBottomSheet, jadi
    // memasukkannya di sini membuat formulir muncul di atas Profil tanpa berpindah halaman.
    if (tampilFeedback) {
        FeedbackScreen(onBack = { tampilFeedback = false })
    }
}

/* --------------------------------------------------------------------------------- kartu akun ---- */


@Composable
private fun GlassPill(label: String?, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            // Chip di atas sampul memakai hitam 45%, sama seperti tombol kembali & lencana
            // status di halaman profil orang lain: terbaca di atas foto apa pun.
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable { onClick() }
            .padding(horizontal = if (label != null) 14.dp else 11.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = label ?: "Pengaturan", tint = KyoraForeground, modifier = Modifier.size(18.dp))
        if (label != null) {
            Spacer(Modifier.width(8.dp))
            Text(label, color = KyoraForeground, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun IdentityCard(
    /** Id akun — dipakai membaca catatan lencana yang sudah disamakan antar layar. */
    userId: String = "",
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
    /** Peringkat Leaderboard Level (1..3) milik akun ini. */
    levelRank: Int = 0,
    /** Peringkat Leaderboard Donatur (1..3) milik akun ini. */
    donorRank: Int = 0,
    giveawayRank: Int = 0,
    backgroundUrl: String = "",
    backgroundBlur: Boolean = false,
    backgroundType: String = "image",
    backgroundScale: Float = 1f,
    backgroundShiftX: Float = 0f,
    backgroundShiftY: Float = 0f,
    bookmarkCount: Int,
    historyCount: Int,
    onOpenSettings: () -> Unit,
) {
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    val sebagaiDeveloper = isDeveloper ||
        com.kyora.app.data.AccountConfig.isOwner(email) ||
        (role == UserRole.ADMIN && tag.equals("developer", true))
    // Developer Utama = pemilik asli. Hanya akun ini yang mendapat bingkai aurora besar dan
    // badge spesial — Developer tambahan/admin tetap memakai lencana peran biasa.
    val pemilikUtama = com.kyora.app.data.AccountConfig.isOwner(email)
    // Sentence case: label pendek tanpa kapital penuh dan tanpa tracking lebar.
    val pangkat = when {
        sebagaiDeveloper -> "Developer"
        role == UserRole.ADMIN -> "Admin"
        tag.isNotBlank() -> tag.replaceFirstChar { it.uppercase() }
        else -> "Member"
    }

    Column(Modifier.fillMaxWidth()) {
        // ── Sampul penuh, SAMA seperti saat melihat profil orang lain ───
        // Sampul menutupi lebar layar sampai status bar, memudar ke warna latar di bagian bawah,
        // lalu foto profil menimpa tepi bawahnya. Judul dan pil Pengaturan mengambang di atasnya.
        Box(Modifier.fillMaxWidth()) {
            ProfileBackdrop(
                url = backgroundUrl,
                blur = backgroundBlur,
                modifier = Modifier.fillMaxWidth().height(200.dp),
                radius = 0.dp,
                type = backgroundType,
                scale = backgroundScale,
                shiftX = backgroundShiftX,
                shiftY = backgroundShiftY,
                pudarBawah = 120.dp,
            )
            // Scrim atas supaya judul & pil terbaca di atas sampul terang.
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(110.dp)
                    .background(
                        Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.40f), Color.Transparent)),
                    ),
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 18.dp, end = 14.dp, top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    // Sama persis dengan judul ringkas di layar lain: 26 sp ExtraBold, -0.6.
                    "Profil",
                    color = Color.White,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.6).sp,
                    modifier = Modifier.weight(1f),
                )
                GlassPill("Pengaturan", KyoraIcons.Settings, onOpenSettings)
            }
            // Kotak foto memuat bingkai (±1,44× foto) tanpa clip, menimpa tepi bawah sampul.
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = 56.dp)
                    .size(116.dp),
                contentAlignment = Alignment.Center,
            ) {
                UserAvatar(
                    avatarUrl,
                    name,
                    size = 80.dp,
                    userId = userId,
                    // Bingkai peringkat menang atas bingkai pilihan sendiri selama di top 3.
                    frameStyle = com.kyora.app.ui.components.kodeBingkaiUntuk(
                        userId,
                        avatarFrame,
                    ),
                )
            }
        }
        Spacer(Modifier.height(64.dp))

        // ── Nama ───
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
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
            } else if (role == UserRole.ADMIN && (tag.isNotBlank() || adminTagStyle.isNotBlank())) {
                // Admin tanpa label/gaya pita tidak diberi badge — dulu selalu muncul badge ADMIN.
                Spacer(Modifier.width(6.dp))
                AdminBadge(size = 18.dp)
            } else if (com.kyora.app.ui.components.adalahTagPremium(tag)) {
                // Premium: centang di samping nama dengan warna pilihannya.
                com.kyora.app.ui.components.warnaCentang(false, role, tag, devTagStyle, adminTagStyle, userId)?.let { warna ->
                    Spacer(Modifier.width(6.dp))
                    androidx.compose.material3.Icon(
                        com.kyora.app.ui.icons.KyoraIcons.Verified,
                        contentDescription = "Premium",
                        tint = warna,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        // ── Email ───
        Spacer(Modifier.height(2.dp))
        Text(
            email,
            color = KyoraMutedForeground,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )

        // ── Peran & peringkat (maks. dua baris, rata tengah) ───
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth().padding(horizontal = 24.dp), contentAlignment = Alignment.Center) {
            if (sebagaiDeveloper || com.kyora.app.ui.components.adalahTagPremium(tag) ||
                (role == UserRole.ADMIN && (tag.isNotBlank() || adminTagStyle.isNotBlank()))
            ) {
                com.kyora.app.ui.components.LencanaPeran(
                    isOwner = sebagaiDeveloper,
                    role = role,
                    tag = tag,
                    devTagStyle = devTagStyle,
                    adminTagStyle = adminTagStyle,
                    fontSize = 10f,
                    denganMedali = false,
                    userId = userId,
                    jarakAwal = 0.dp,
                    levelRank = levelRank,
                    donorRank = donorRank,
                    giveawayRank = giveawayRank,
                    rataTengah = true,
                )
            } else if (com.kyora.app.ui.components.daftarTagPeringkat(levelRank, giveawayRank).isNotEmpty()) {
                // Member biasa yang memegang top 1–3 Leaderboard: tag peringkatnya tetap tampil.
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    com.kyora.app.ui.components.daftarTagPeringkat(levelRank, giveawayRank).forEach { (papan, rank) ->
                        com.kyora.app.ui.components.TagPeringkat(papan = papan, rank = rank, fontSize = 10f)
                    }
                }
            } else {
                Text(
                    pangkat,
                    color = KyoraMutedForeground,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }

        // ── ID publik + level (baris tersendiri agar badge di atasnya tidak berdesakan) ───
        Spacer(Modifier.height(6.dp))
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (publicId.isNotBlank()) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable {
                            clipboard.setText(androidx.compose.ui.text.AnnotatedString(publicId))
                        }
                        .padding(horizontal = 2.dp, vertical = 2.dp),
                ) {
                    KyoraIdChip(publicId, fontSize = 10f)
                }
            }
            com.kyora.app.ui.components.LevelChip(com.kyora.app.KyoraApplication.repo.myId, fontSize = 10f)
        }

        // ── Statistik: komponen [AngkaRingkas] yang sama dengan halaman profil orang lain,
        //    tetapi tanpa bobot lebar — dua angka kecil di tengah, bukan panel selebar layar. ───
        Spacer(Modifier.height(20.dp))
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(40.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            com.kyora.app.ui.components.AngkaRingkas(bookmarkCount.toString(), "bookmark")
            com.kyora.app.ui.components.AngkaRingkas(historyCount.toString(), "riwayat")
        }
    }
}

private class BentoTile(
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val title: String,
    val subtitle: String,
    /** Warna ikon baris ini. Hanya ikon yang berwarna; kotaknya permukaan aksen lembut. */
    val aksen: Color,
    /**
     * Satu-satunya baris yang boleh "menyala". Dipakai untuk Unduhan saat ada episode offline:
     * satu sorotan per layar — kalau semua menyala, tidak ada yang menonjol.
     */
    val sorot: Boolean = false,
    val onClick: () -> Unit,
)

/**
 * Warna ikon menu.
 *
 * Tetap beragam supaya tiap pintasan cepat dikenali, tapi dipakai **hanya pada ikonnya**:
 * kotaknya aksen 12% dengan garis 20%, bukan blok menyala. Pendar hanya untuk baris "sorot".
 */
private object AksenMenu {
    // Profile memakai satu aksen Kyora; warna status hanya dipakai bila memang membawa arti.
    val Biru = KyoraPrimary
    val Pink = KyoraMutedForeground
    val Amber = KyoraMutedForeground
    val Merah = KyoraRose
    val Indigo = KyoraMutedForeground
    val Hijau = KyoraMutedForeground
    val Abu = KyoraMutedForeground
}

/**
 * Seluruh menu profil dalam **satu panel kaca**.
 *
 * Dulu menu dipecah jadi beberapa kelompok berlabel; sekarang semuanya duduk di satu permukaan
 * (kaca [KyoraCard], sudut 24 dp, hairline tipis) dan hanya dipisahkan garis rambut antar baris.
 * Hasilnya blok menu menyatu dengan kartu identitas di atas — satu halaman, satu bahasa.
 */
@Composable
private fun MenuProfil(tiles: List<BentoTile>) {
    // Panel gaya Pengaturan: permukaan pekat + garis halus, sudut 24 dp.
    val bentuk = RoundedCornerShape(24.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(bentuk)
            .background(com.kyora.app.ui.theme.PanelGelap)
            .padding(10.dp),
        // Baris-baris terpisah seperti di Pengaturan, bukan satu daftar bergaris pemisah.
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        tiles.forEach { tile -> BarisMenu(tile) }
    }
}

/**
 * Satu baris menu: kotak ikon + judul + keterangan + panah.
 *
 * Tinggi minimum 68 dp dikunci supaya semua baris sama tinggi walau keterangannya satu atau dua
 * baris — daftar yang tinggi barisnya goyang adalah tanda paling kelihatan "hasil generate".
 */
@Composable
private fun BarisMenu(tile: BentoTile) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(com.kyora.app.ui.theme.PanelIsi)
            .kyoraClickable(onClick = tile.onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KotakIkon(tile.icon, tile.aksen, tile.sorot)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                tile.title,
                color = KyoraForeground,
                fontSize = 15.sp,
                lineHeight = 19.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                tile.subtitle,
                color = KyoraMutedForeground,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(12.dp))
        Icon(
            KyoraIcons.ChevronRight,
            contentDescription = null,
            tint = KyoraMutedForeground.copy(alpha = 0.45f),
            modifier = Modifier.size(16.dp),
        )
    }
}

/**
 * Kotak ikon 44 dp, sudut 14 dp (angka yang dipakai kotak ikon di Pengaturan).
 *
 * Kotaknya aksen **lembut** (12%) dengan garis 20% — cukup untuk menyatakan warna, jauh dari
 * garis neon. Pendar hanya muncul pada baris bertanda [sorot]: satu-satunya "moment" di layar.
 */
@Composable
private fun KotakIkon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    aksen: Color,
    sorot: Boolean,
) {
    val bahaya = aksen == com.kyora.app.ui.theme.KyoraRose
    Box(
        Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .then(
                if (bahaya) Modifier.background(aksen.copy(alpha = 0.18f).compositeOver(com.kyora.app.ui.theme.PanelIsi))
                else Modifier.background(com.kyora.app.ui.theme.KyoraPrimaryBrush),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (bahaya) aksen else Color.White,
            modifier = Modifier.size(23.dp),
        )
    }
}

@Composable
private fun SignedOutCard(onLogin: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(com.kyora.app.ui.theme.KyoraCard)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(KyoraIcons.AccountCircle, contentDescription = null, tint = KyoraPrimary, modifier = Modifier.size(44.dp))
        Spacer(Modifier.height(12.dp))
        Text("Belum masuk", color = KyoraForeground, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(5.dp))
        Text(
            "Masuk dengan Google untuk menyimpan bookmark, riwayat, dan berkomentar.",
            color = KyoraMutedForeground,
            fontSize = 12.5.sp,
            lineHeight = 17.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        Row(
            Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(com.kyora.app.ui.theme.KyoraPrimaryBrush)
                .clickable { onLogin() }
                .padding(horizontal = 22.dp, vertical = 12.dp),
        ) {
            Text("Masuk dengan Google", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}


