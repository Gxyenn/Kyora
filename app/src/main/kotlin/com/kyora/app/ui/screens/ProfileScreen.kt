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
import com.kyora.app.ui.components.ProfileBackdrop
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

    Box(
        Modifier
            .fillMaxSize()
            .background(com.kyora.app.ui.components.kyoraBackdropBrush())
    ) {
        LazyColumn(
            Modifier.fillMaxSize(),
            // Padding horizontal ditangani per-item: kartu sampul profil harus full-bleed,
            // dari tepi kiri/kanan sampai ke paling atas layar.
            contentPadding = PaddingValues(top = 0.dp, bottom = 128.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (user == null) {
                item {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 4.dp),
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
                item {
                    Box(Modifier.padding(horizontal = 16.dp)) { SignedOutCard(onLogin = onRequireLogin) }
                }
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
                            "Notifikasi, kualitas video, dan gestur",
                            AksenMenu.Biru, onOpenProfileSettings))
                    }
                    add(BentoTile(KyoraIcons.Download, "Unduhan",
                        if (unduhanSiap > 0) "$unduhanSiap episode siap ditonton tanpa internet" else "Simpan episode untuk ditonton offline",
                        AksenMenu.Pink, onOpenDownloads))
                    add(BentoTile(KyoraIcons.History, "Sinkron Akun",
                        if (repo.cloud.configured) "Tarik ulang koleksi & riwayat dari akun" else "Data tersimpan di perangkat ini",
                        AksenMenu.Biru) {
                        if (repo.cloud.configured) {
                            scope.launch {
                                repo.pullFromCloud()
                                bookmarkCount = repo.favourites().size
                                historyCount = repo.history().size
                            }
                        }
                    })
                    add(BentoTile(KyoraIcons.DeleteSweep, if (cacheCleared) "Cache Bersih" else "Bersihkan Cache",
                        "Hapus cache API untuk melegakan penyimpanan",
                        AksenMenu.Amber) {
                        repo.api.clearCache(); cacheCleared = true
                    })
                    if (pemilikDev) {
                        // Developer Utama memakai Panel Developer (filter kata Chat Global ada
                        // di tab Ringkasan di sana) — TIDAK diberi baris Panel Admin juga,
                        // supaya panelnya tidak ganda.
                        add(BentoTile(KyoraIcons.AdminPanelSettings, "Panel Developer",
                            "Admin, pengumuman, perawatan, dan rilis",
                            AksenMenu.Merah, onOpenOwnerPanel))
                    } else if (user?.role == UserRole.ADMIN) {
                        add(BentoTile(KyoraIcons.AdminPanelSettings, "Panel Admin",
                            "Pengguna, blokir, dan filter kata Chat Global",
                            AksenMenu.Merah, onOpenAdminPanel))
                    }
                    add(BentoTile(KyoraIcons.Send, "Kirim Masukan",
                        "Lapor bug atau saran fitur, rahasia ke Developer",
                        AksenMenu.Indigo) { tampilFeedback = true })
                    add(BentoTile(KyoraIcons.Lock, "Kebijakan Privasi",
                        "Cara Kyora menjaga datamu",
                        AksenMenu.Hijau, onOpenPrivacy))
                    add(BentoTile(KyoraIcons.Info, "Tentang Aplikasi",
                        "Versi dan info Kyora",
                        AksenMenu.Abu) { showAppInfo = true })
                    if (user != null) {
                        add(BentoTile(KyoraIcons.Logout, "Keluar",
                            "Keluar dari akun Google ini",
                            AksenMenu.Merah) { showSignOut = true })
                    }
                }
                MenuProfil(menu)
            }

            item {
                Text(
                    "Kyora · dibuat oleh Gxyenn",
                    color = KyoraMutedForeground.copy(alpha = 0.7f),
                    fontSize = 10.sp,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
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
            .padding(horizontal = if (label != null) 16.dp else 11.dp, vertical = 10.dp),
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
    val pangkat = when {
        sebagaiDeveloper -> "DEVELOPER"
        role == UserRole.ADMIN -> "ADMIN"
        tag.isNotBlank() -> tag.uppercase()
        else -> "MEMBER"
    }

    Column(Modifier.fillMaxWidth()) {
        // ── Sampul berbentuk KARTU, sama seperti banner di Beranda ───
        // Dulu sampul menutupi seluruh tepi layar sampai status bar (full-bleed, sudut tajam).
        // Sekarang ia jadi kartu membulat dengan jarak 16 dp di kiri/kanan — persis bahasa banner
        // Beranda — sehingga foto sampul terbaca sebagai satu objek di halaman, bukan latar.
        // Judul dan pil Pengaturan tetap mengambang di atasnya; foto profil menimpa tepi bawah.
        Box(Modifier.fillMaxWidth()) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .height(206.dp)
                    .clip(RoundedCornerShape(24.dp)),
            ) {
                ProfileBackdrop(
                    url = backgroundUrl,
                    blur = backgroundBlur,
                    modifier = Modifier.fillMaxSize(),
                    radius = 0.dp,
                    type = backgroundType,
                    scale = backgroundScale,
                    shiftX = backgroundShiftX,
                    shiftY = backgroundShiftY,
                )
                // Scrim atas supaya judul & pil terbaca di atas sampul terang.
                Box(
                    Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(110.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.40f), Color.Transparent),
                            ),
                        ),
                )
                // Kaki kartu digelapkan tipis: tempat foto profil bertumpuk, jadi tetap terbaca.
                Box(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(104.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f)),
                            ),
                        ),
                )
            }
            // Judul + Pengaturan mengambang di atas kartu sampul.
            Row(
                Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 30.dp, end = 30.dp, top = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Profil",
                    color = Color.White,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.4).sp,
                    modifier = Modifier.weight(1f),
                )
                GlassPill("Pengaturan", KyoraIcons.Settings, onOpenSettings)
            }
            // Foto profil menimpa tepi bawah kartu sampul.
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = 44.dp)
                    .size(116.dp),
                contentAlignment = Alignment.Center,
            ) {
                UserAvatar(avatarUrl, name, size = 80.dp, frameStyle = avatarFrame.ifBlank { null })
            }
        }
        Spacer(Modifier.height(60.dp))

        // ── Identitas (rata tengah, seperti foto ke-2) ───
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
            } else if (role == UserRole.ADMIN) {
                Spacer(Modifier.width(6.dp))
                AdminBadge(size = 18.dp)
            }
        }
        // ID publik: ketuk untuk menyalin.
        if (publicId.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                Box(Modifier.clip(RoundedCornerShape(50)).clickable {
                    clipboard.setText(androidx.compose.ui.text.AnnotatedString(publicId))
                }) {
                    KyoraIdChip(publicId, fontSize = 9f)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        if (sebagaiDeveloper || role == UserRole.ADMIN) {
            val akun = com.kyora.app.KyoraApplication.repo.currentUser
            // Pita yang sama seperti di chat; medalinya sudah ada di samping nama.
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                com.kyora.app.ui.components.LencanaPeran(
                    isOwner = sebagaiDeveloper,
                    role = role,
                    tag = akun?.tag.orEmpty(),
                    devTagStyle = devTagStyle,
                    adminTagStyle = akun?.adminTagStyle.orEmpty(),
                    fontSize = 9f,
                    denganMedali = false,
                    jarakAwal = 0.dp,
                )
            }
        } else {
            // Label peran outline: kaca putih tipis dengan garis hairline — netral, senada
            // chat global. Dulu pil aksen penuh yang berat dipandang.
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                Text(
                    pangkat,
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.8.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                )
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(
            email,
            color = KyoraMutedForeground,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )

        // ── Statistik ringkas: dua pil kecil yang lebarnya mengikuti isinya ───
        // Dulu berupa satu panel kaca selebar layar dengan angka besar; karena isinya cuma dua
        // angka, panel itu terasa kosong dan "memaksa" lebar. Sekarang cukup dua pil mungil di
        // tengah, sejajar dengan nama dan email di atasnya.
        Spacer(Modifier.height(13.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MiniStat(icon = KyoraIcons.Bookmark, label = "Bookmark", value = bookmarkCount, aksen = AksenMenu.Amber)
            MiniStat(icon = KyoraIcons.History, label = "Riwayat", value = historyCount, aksen = AksenMenu.Biru)
        }
        Spacer(Modifier.height(2.dp))
    }
}

private class BentoTile(
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val title: String,
    val subtitle: String,
    /** Warna neon kartu ini: dipakai untuk kotak ikon, garis tepi, dan halo tipisnya. */
    val aksen: Color,
    val onClick: () -> Unit,
)

/**
 * Warna neon untuk ikon menu.
 *
 * Semuanya di rentang terang (bukan warna pekat) supaya di atas permukaan gelap terlihat
 * "menyala" seperti lampu kecil — bukan seperti blok warna datar.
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
    // Permukaan panel mengikuti pil statistik di kartu identitas (putih 6% + hairline), bukan
    // gradien kaca gelap. Jadi blok menu benar-benar terlihat sebagai bagian dari halaman ini:
    // latar tembus, satu keluarga dengan pil Bookmark/Riwayat di atasnya.
    val bentuk = RoundedCornerShape(24.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(bentuk)
            .background(Color.White.copy(alpha = 0.06f))
            .border(1.dp, KyoraHairline, bentuk),
    ) {
        tiles.forEachIndexed { i, tile ->
            BarisMenu(tile)
            if (i != tiles.lastIndex) {
                // Garis pemisah mulai dari tepi kanan ikon, bukan dari tepi panel: baris-baris
                // tetap terasa satu daftar, bukan tabel.
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 84.dp, end = 18.dp)
                        .height(1.dp)
                        .background(Color.White.copy(alpha = 0.07f)),
                )
            }
        }
    }
}

/**
 * Satu baris menu: kotak ikon neon + judul + keterangan + panah.
 *
 * Ukuran ikon dinaikkan (kotak 40 dp, ikon 22 dp, halo 50 dp) supaya sepadan dengan ukuran
 * teks dan kartu di halaman ini — ikon 18 dp di kartu besar terlihat kekecilan.
 */
@Composable
private fun BarisMenu(tile: BentoTile) {
    Row(
        Modifier
            .fillMaxWidth()
            .kyoraClickable(onClick = tile.onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KotakIkonNeon(tile.icon, tile.aksen)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                tile.title,
                color = KyoraForeground,
                fontSize = 15.5.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(3.dp))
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
            tint = KyoraMutedForeground.copy(alpha = 0.55f),
            modifier = Modifier.size(19.dp),
        )
    }
}

/**
 * Kotak ikon dengan pendar neon.
 *
 * Tiga lapis: **halo** radial (aksen 26% → transparan) yang membuat ikon terasa menyala pelan,
 * **kotak** aksen 16% dengan garis 38%, lalu **ikon** berwarna aksen penuh. Pendarnya tipis —
 * cukup untuk kesan neon, tidak sampai mengaburkan teks di sebelahnya.
 */
@Composable
private fun KotakIkonNeon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    aksen: Color,
) {
    Box(Modifier.size(58.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(58.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(aksen.copy(alpha = 0.30f), Color.Transparent),
                    ),
                ),
        )
        Box(
            Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(aksen.copy(alpha = 0.18f))
                .border(1.dp, aksen.copy(alpha = 0.40f), RoundedCornerShape(15.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = aksen,
                modifier = Modifier.size(26.dp),
            )
        }
    }
}

/**
 * Pil statistik mini di kartu identitas: `ikon · angka · label`.
 *
 * Ikonnya memakai bahasa yang sama dengan menu di bawah — aksen neon tipis di dalam kotak kecil —
 * jadi halaman ini terbaca sebagai satu sistem: warna kecil yang menyala, teks yang tenang.
 */
@Composable
private fun MiniStat(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: Int,
    aksen: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.07f))
            .border(1.dp, KyoraHairline, RoundedCornerShape(50))
            .padding(start = 9.dp, end = 13.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(25.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(aksen.copy(alpha = 0.18f))
                .border(1.dp, aksen.copy(alpha = 0.34f), RoundedCornerShape(13.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = aksen,
                modifier = Modifier.size(15.dp),
            )
        }
        Spacer(Modifier.width(7.dp))
        Text(
            value.toString(),
            color = KyoraForeground,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.ExtraBold,
        )
        Spacer(Modifier.width(5.dp))
        Text(label, color = KyoraMutedForeground, fontSize = 11.5.sp)
    }
}

@Composable
private fun SignedOutCard(onLogin: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(com.kyora.app.ui.theme.KacaBrush)
            .border(1.dp, com.kyora.app.ui.theme.KyoraHairline, RoundedCornerShape(18.dp))
            .padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(KyoraIcons.AccountCircle, contentDescription = null, tint = KyoraPrimary, modifier = Modifier.size(44.dp))
        Spacer(Modifier.height(12.dp))
        Text("Belum masuk", color = KyoraForeground, fontSize = 16.sp, fontWeight = FontWeight.Bold)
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
            Text("Masuk dengan Google", color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
        }
    }
}
