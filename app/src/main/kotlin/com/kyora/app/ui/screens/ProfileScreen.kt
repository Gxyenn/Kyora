package com.kyora.app.ui.screens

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
import androidx.compose.ui.graphics.Brush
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
import com.kyora.app.ui.components.KyoraIdChip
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
import com.kyora.app.ui.theme.KyoraHairline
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
import com.kyora.app.ui.components.KyoraTopBar
import com.kyora.app.ui.theme.KyoraPrimaryBrush
import com.kyora.app.ui.theme.PanelGaris
import com.kyora.app.ui.theme.PanelGelap
import com.kyora.app.ui.theme.PanelIsi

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
    /** Membuka halaman Edit Profil — dipakai panah pada kartu akun. */
    onOpenEditProfile: () -> Unit = onOpenProfileSettings,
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
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(com.kyora.app.ui.components.kyoraBackdropBrush()),
    ) {
        // Kepala halaman memakai bilah judul yang sama dengan Pengaturan: judul + keterangan
        // kecil di kiri, satu tombol persegi di kanan. Jadi pindah dari Profil ke Pengaturan
        // terasa seperti masih di halaman yang sama.
        KyoraTopBar(
            title = "Profil",
            subtitle = "Akun dan koleksimu",
            actions = { TombolBulat(KyoraIcons.Settings, "Pengaturan", onOpenProfileSettings) },
        )

        LazyColumn(
            Modifier.fillMaxSize(),
            // Gutter 16 dp sama dengan Pengaturan; tiap kartu punya sudut 24 dp.
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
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
                        bookmarkCount = bookmarkCount,
                        historyCount = historyCount,
                        onEditProfile = onOpenEditProfile,
                    )
                }
            }

            item {
                // SATU panel menu, bukan beberapa kelompok berlabel: semua pintasan duduk di
                // dalam satu panel pekat (gaya Pengaturan) sebagai baris-baris yang lebih
                // terang, jadi blok ini terbaca sebagai satu kesatuan — dari unduhan sampai keluar.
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

            item {
                Text(
                    "Kyora · dibuat oleh Gxyenn",
                    color = KyoraMutedForeground.copy(alpha = 0.6f),
                    fontSize = 11.sp,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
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

/** Tombol persegi di kanan bilah judul — bentuk yang sama dengan tombol kembali di Pengaturan. */
@Composable
private fun TombolBulat(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .size(42.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(com.kyora.app.ui.theme.KacaBrush)
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = label, tint = KyoraForeground, modifier = Modifier.size(19.dp))
    }
}

/**
 * Kartu akun: satu bidang aksen penuh, seperti kartu akun di halaman Pengaturan.
 *
 * Susunannya empat baris yang sama dengan sana — foto, nama, keterangan kecil, panah — lalu satu
 * baris chip angka. Semua teks di atasnya putih, jadi tidak perlu warna tambahan apa pun.
 */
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
    bookmarkCount: Int,
    historyCount: Int,
    onEditProfile: () -> Unit,
) {
    val sebagaiDeveloper = isDeveloper ||
        com.kyora.app.data.AccountConfig.isOwner(email) ||
        (role == UserRole.ADMIN && tag.equals("developer", true))
    val bentuk = RoundedCornerShape(24.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(bentuk)
            .background(KyoraPrimaryBrush)
            .kyoraClickable(onClick = onEditProfile)
            .padding(15.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Bingkai avatar lebih lebar dari fotonya, jadi kotaknya sengaja tidak di-clip.
            Box(Modifier.size(66.dp), contentAlignment = Alignment.Center) {
                UserAvatar(
                    avatarUrl,
                    name,
                    size = 56.dp,
                    frameStyle = avatarFrame.ifBlank { null },
                )
            }
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        name,
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (sebagaiDeveloper) {
                        Spacer(Modifier.width(6.dp))
                        DevBadge(size = 16.dp, gaya = devTagStyle)
                    } else if (role == UserRole.ADMIN) {
                        Spacer(Modifier.width(6.dp))
                        AdminBadge(size = 16.dp)
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    email.ifBlank { "Ketuk untuk edit profil" },
                    color = Color.White.copy(alpha = 0.86f),
                    fontSize = 12.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                KyoraIcons.ChevronRight,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(22.dp),
            )
        }

        Spacer(Modifier.height(14.dp))

        // Dua chip angka selebar kolom — bentuk yang sama dengan chip kualitas di Pengaturan.
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ChipAngka(bookmarkCount, "Bookmark", Modifier.weight(1f))
            ChipAngka(historyCount, "Riwayat", Modifier.weight(1f))
        }
    }
}

/** Chip angka di dalam kartu akun: angka tebal, label redup, keduanya putih. */
@Composable
private fun ChipAngka(nilai: Int, label: String, modifier: Modifier = Modifier) {
    val bentuk = RoundedCornerShape(14.dp)
    Row(
        modifier
            .clip(bentuk)
            .background(Color.White.copy(alpha = 0.16f))
            .heightIn(min = 44.dp)
            .padding(horizontal = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            nilai.toString(),
            style = TextStyle(
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                // Angka tabular: lebarnya tetap, jadi chip tidak bergeser saat angka berubah.
                fontFeatureSettings = "tnum",
            ),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            label,
            color = Color.White.copy(alpha = 0.78f),
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private class BentoTile(
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val title: String,
    val subtitle: String,
    /** Warna ikon baris ini. */
    val aksen: Color,
    /**
     * Garis tepi aksen tipis untuk baris yang sedang "hidup" (Unduhan saat ada episode offline).
     * Satu sorotan per layar — kalau semua menyala, tidak ada yang menonjol.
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
    val Biru = Color(0xFF7DA8FF)
    val Pink = Color(0xFFFF7EB6)
    val Amber = Color(0xFFFFC661)
    val Merah = Color(0xFFFF7B72)
    val Indigo = Color(0xFF9B8CFF)
    val Hijau = Color(0xFF5BE9A6)
    val Abu = Color(0xFFB6C2D9)
}

/**
 * Seluruh menu profil dalam **satu panel kaca**.
 *
 * Dulu menu dipecah jadi beberapa kelompok berlabel; sekarang semuanya duduk di satu permukaan
 * (sudut 22 dp, hairline tipis) dan hanya dipisahkan garis rambut antar baris. Hasilnya blok
 * menu menyatu dengan kartu identitas di atas — satu halaman, satu bahasa.
 */
@Composable
private fun MenuProfil(tiles: List<BentoTile>) {
    // Persis pola panel di Pengaturan: satu panel pekat bergaris tipis (sudut 24 dp, isi 14 dp),
    // lalu tiap pintasan jadi baris dalam yang lebih terang (sudut 18 dp) dengan jarak 8 dp.
    // Semua pintasan tetap di satu panel — tidak dipecah jadi beberapa kelompok berlabel.
    val bentuk = RoundedCornerShape(24.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(bentuk)
            .background(PanelGelap)
            .border(1.dp, PanelGaris, bentuk)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        tiles.forEach { BarisMenu(it) }
    }
}

/**
 * Satu baris menu: kotak ikon berwarna + judul + keterangan + panah.
 *
 * Bentuknya baris dalam milik panel Pengaturan (isi lebih terang, sudut 18 dp, padding 13 dp).
 */
@Composable
private fun BarisMenu(tile: BentoTile) {
    val bentuk = RoundedCornerShape(18.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(bentuk)
            .background(PanelIsi)
            .then(
                if (tile.sorot) Modifier.border(1.dp, tile.aksen.copy(alpha = 0.35f), bentuk)
                else Modifier,
            )
            .kyoraClickable(scaleTo = 0.98f, onClick = tile.onClick)
            .padding(horizontal = 13.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Kotak ikon 40 dp: warnanya tetap milik tiap pintasan (seperti sebelumnya), hanya
        // isinya dibuat lembut 16% supaya tidak jadi blok menyala di panel pekat.
        Box(
            Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(tile.aksen.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(tile.icon, contentDescription = null, tint = tile.aksen, modifier = Modifier.size(21.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                tile.title,
                color = KyoraForeground,
                fontSize = 15.sp,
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
        Spacer(Modifier.width(10.dp))
        Icon(
            KyoraIcons.ChevronRight,
            contentDescription = null,
            tint = KyoraMutedForeground.copy(alpha = 0.5f),
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun SignedOutCard(onLogin: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .border(1.dp, KyoraHairline, RoundedCornerShape(24.dp))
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
