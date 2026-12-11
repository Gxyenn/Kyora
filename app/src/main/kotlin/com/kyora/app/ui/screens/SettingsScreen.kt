package com.kyora.app.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.KyoraApplication
import com.kyora.app.data.UserRole
import com.kyora.app.ui.components.KyoraTopBar
import com.kyora.app.ui.components.UserAvatar
import com.kyora.app.ui.components.kyoraAmbientGlow
import com.kyora.app.ui.components.kyoraClickable
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraPrimaryBrush
import com.kyora.app.ui.theme.KyoraRose
import com.kyora.app.ui.theme.KyoraSecondary
import kotlinx.coroutines.launch

/** Halaman **Pengaturan**: profil, kualitas default, gestur Kyora, dan notifikasi. */
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onEditProfile: () -> Unit,
) {
    val repo = KyoraApplication.repo
    val scope = rememberCoroutineScope()
    val user = repo.currentUser

    var quality by remember { mutableStateOf(repo.preferQuality) }
    var server by remember { mutableStateOf(repo.serverUtama) }
    var autoplay by remember { mutableStateOf(repo.autoplayNext) }
    var gestures by remember { mutableStateOf(repo.gestures) }
    // SATU sakelar untuk semua kabar Kyora: episode baru, balasan komentar, dan pesan pribadi.
    var notif by remember { mutableStateOf(repo.notif) }
    var izinDiberikan by remember { mutableStateOf(repo.izinNotifikasiDiberikan()) }
    var ujiSedang by remember { mutableStateOf(false) }
    var ujiHasil by remember { mutableStateOf<String?>(null) }
    // Android 13+ meminta izin notifikasi. Diminta tepat saat sakelar dinyalakan; kalau ditolak,
    // sakelar dikembalikan mati supaya tidak tampak aktif padahal tidak.
    val mintaIzin = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { diberikan ->
        izinDiberikan = diberikan
        notif = diberikan
        scope.launch { repo.aturNotifikasi(diberikan) }
    }

    Column(
        Modifier
            .fillMaxSize()
            .kyoraAmbientGlow(),
    ) {
        KyoraTopBar(title = "Pengaturan", subtitle = "Akun dan preferensi Kyora", onBack = onBack)

        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (user != null) {
                item {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .kyoraClickable(onClick = onEditProfile)
                            // Perbaikan #1: kartu profil memuat foto berbingkai — tidak dipotong.
                            .background(KyoraPrimaryBrush, RoundedCornerShape(24.dp))
                            .padding(15.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        UserAvatar(user, size = 56.dp)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                user.displayName,
                                color = Color.White,
                                fontSize = 17.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                "Edit profil: foto, nama, dan hiasan",
                                color = Color.White.copy(alpha = 0.88f),
                                fontSize = 12.5.sp,
                            )
                        }
                        Icon(
                            KyoraIcons.ChevronRight,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }

            item {
                KartuBagian(KyoraIcons.HighQuality, "Kualitas default", "Dipakai saat video mulai diputar") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("360p", "480p", "720p", "1080p").forEach { q ->
                            val terpilih = q == quality
                            val bentuk = RoundedCornerShape(16.dp)
                            Box(
                                Modifier
                                    .weight(1f)
                                    .clip(bentuk)
                                    .then(
                                        if (terpilih) Modifier.background(KyoraPrimaryBrush)
                                        else Modifier.background(com.kyora.app.ui.theme.PanelIsi)
                                    )
                                    .kyoraClickable { quality = q; repo.preferQuality = q }
                                    .heightIn(min = 52.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    q,
                                    color = if (terpilih) Color.White else KyoraForeground.copy(alpha = 0.78f),
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }

            item {
                KartuBagian(KyoraIcons.PlayCircle, "Server video", "Server yang dicoba lebih dulu") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1, 2, 3).forEach { n ->
                            val terpilih = n == server
                            val bentuk = RoundedCornerShape(16.dp)
                            Column(
                                Modifier
                                    .weight(1f)
                                    .clip(bentuk)
                                    .then(
                                        if (terpilih) Modifier.background(KyoraPrimaryBrush)
                                        else Modifier.background(com.kyora.app.ui.theme.PanelIsi)
                                    )
                                    .kyoraClickable { server = n; repo.serverUtama = n }
                                    .heightIn(min = 52.dp)
                                    .padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Text(
                                    "Server $n",
                                    color = if (terpilih) Color.White else KyoraForeground.copy(alpha = 0.78f),
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }

            item {
                KartuBagian(KyoraIcons.PlayCircle, "Gestur Kyora", "Kendali saat menonton") {
                    BarisSakelar(
                        icon = KyoraIcons.Brightness6,
                        judul = "Gestur layar",
                        keterangan = "Geser untuk kecerahan & volume, ketuk dua kali untuk lompat 10 detik",
                        aktif = gestures,
                    ) { gestures = it; repo.gestures = it }
                    Spacer(Modifier.height(8.dp))
                    BarisSakelar(
                        icon = KyoraIcons.SkipNext,
                        judul = "Putar episode berikutnya",
                        keterangan = "Lanjut otomatis saat video habis",
                        aktif = autoplay,
                    ) { autoplay = it; repo.autoplayNext = it }
                    Spacer(Modifier.height(8.dp))
                    BarisSakelar(
                        icon = KyoraIcons.Verified,
                        judul = "Judul English",
                        keterangan = "Tampilkan judul anime dalam bahasa Inggris bila tersedia",
                        aktif = com.kyora.app.data.JudulEnglish.aktif,
                    ) { com.kyora.app.data.JudulEnglish.setAktif(it) }
                }
            }

            item {
                var bukaPremium by remember { mutableStateOf(false) }
                val sampai = repo.currentUser?.premiumUntil ?: 0L
                val aktif = sampai > System.currentTimeMillis()
                KartuBagian(
                    KyoraIcons.Verified,
                    "Kyora Premium",
                    if (aktif) "Aktif — 3× XP, badge & centang custom" else "Rp5.000 / bulan · 3× XP, badge & centang custom",
                ) {
                    com.kyora.app.ui.components.ActionRow(
                        label = if (aktif) "Lihat / perpanjang Premium" else "Beli Premium",
                        icon = KyoraIcons.Verified,
                        onClick = { bukaPremium = true },
                    )
                }
                if (bukaPremium) {
                    com.kyora.app.ui.components.PremiumSheet { bukaPremium = false }
                }
            }

            // Panel khusus Developer utama: tempat approve Premium.
            if (com.kyora.app.data.AccountConfig.isOwner(repo.currentUser?.email)) item {
                var bukaPusat by remember { mutableStateOf(false) }
                KartuBagian(KyoraIcons.Verified, "Pusat Premium", "Khusus Developer utama — approve transaksi Premium") {
                    com.kyora.app.ui.components.ActionRow(
                        label = "Buka Pusat Premium",
                        icon = KyoraIcons.Verified,
                        onClick = { bukaPusat = true },
                    )
                }
                if (bukaPusat) com.kyora.app.ui.components.PusatPremiumScreen { bukaPusat = false }
            }

            item {
                KartuBagian(KyoraIcons.Verified, "Level & XP", "100 XP per menit menonton, 1.000 XP per level") {
                    var popXp by remember { mutableStateOf(repo.popupXp) }
                    var popLevel by remember { mutableStateOf(repo.popupLevel) }
                    com.kyora.app.ui.components.KartuLevel(repo.myId)
                    Spacer(Modifier.height(10.dp))
                    var lihatTier by remember { mutableStateOf(false) }
                    com.kyora.app.ui.components.ActionRow(
                        label = "Lihat tier & progres level",
                        icon = KyoraIcons.Verified,
                        onClick = { lihatTier = true },
                    )
                    if (lihatTier) {
                        com.kyora.app.ui.components.DialogLevel(repo.myId) { lihatTier = false }
                    }
                    Spacer(Modifier.height(8.dp))
                    BarisSakelar(
                        icon = KyoraIcons.Notif,
                        judul = "Popup XP",
                        keterangan = "Tampilkan XP yang didapat setelah keluar dari pemutar",
                        aktif = popXp,
                    ) { popXp = it; repo.popupXp = it }
                    Spacer(Modifier.height(8.dp))
                    BarisSakelar(
                        icon = KyoraIcons.Verified,
                        judul = "Animasi naik level",
                        keterangan = "Perayaan saat levelmu naik",
                        aktif = popLevel,
                    ) { popLevel = it; repo.popupLevel = it }
                }
            }

            if (user != null) {
                item {
                    KartuBagian(KyoraIcons.Lock, "Privasi", "Atur yang bisa dilihat orang lain di profilmu") {
                        // null = status dari server belum diketahui; sakelar baru tampil setelahnya.
                        var publik by remember { mutableStateOf<Boolean?>(null) }
                        var pesan by remember { mutableStateOf<String?>(null) }
                        var menyimpan by remember { mutableStateOf(false) }
                        var muatUlang by remember { mutableStateOf(0) }
                        LaunchedEffect(user.id, muatUlang) {
                            pesan = null
                            publik = repo.cloud.aktivitasProfil(user.id).getOrNull()?.isPublic
                            if (publik == null) pesan = "Gagal memuat pengaturan privasi."
                        }
                        val nilai = publik
                        if (nilai != null) {
                            BarisSakelar(
                                icon = if (nilai) KyoraIcons.LockOpen else KyoraIcons.Lock,
                                judul = "Aktivitas publik",
                                keterangan = if (nilai) "Orang lain bisa melihat komentar dan riwayat tontonanmu"
                                else "Hanya kamu yang bisa melihat komentar dan riwayat tontonanmu",
                                aktif = nilai,
                            ) { baru ->
                                if (!menyimpan) {
                                    menyimpan = true
                                    pesan = null
                                    publik = baru
                                    scope.launch {
                                        repo.cloud.setAktivitasPublik(baru).onFailure {
                                            publik = !baru
                                            pesan = "Gagal menyimpan. Coba lagi."
                                        }
                                        menyimpan = false
                                    }
                                }
                            }
                        } else if (pesan == null) {
                            Text("Memuat…", color = KyoraMutedForeground, fontSize = 12.sp)
                        } else {
                            com.kyora.app.ui.components.ActionRow(
                                label = "Coba lagi",
                                icon = KyoraIcons.Lock,
                                onClick = { muatUlang++ },
                            )
                        }
                        pesan?.let {
                            Spacer(Modifier.height(6.dp))
                            Text(it, color = KyoraRose, fontSize = 11.sp)
                        }
                    }
                }
            }

            item {
                KartuBagian(KyoraIcons.Notif, "Notifikasi", "Kabar Kyora di panel notifikasi HP") {
                    BarisSakelar(
                        icon = KyoraIcons.Campaign,
                        judul = "Notifikasi",
                        keterangan = "Episode baru, balasan komentar, dan pesan pribadi. " +
                            "Chat Global tidak termasuk",
                        aktif = notif,
                    ) { aktif ->
                        notif = aktif
                        if (aktif && !izinDiberikan) {
                            mintaIzin.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            scope.launch { repo.aturNotifikasi(aktif) }
                        }
                    }
                    if (!izinDiberikan) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Izin notifikasi belum diberikan. Nyalakan sakelar untuk memintanya.",
                            color = KyoraRose,
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                        )
                    }
                    // Alat pemeriksaan internal: hanya admin dan Developer.
                    val bolehUji = user?.role == UserRole.ADMIN || user?.isDeveloper == true
                    if (bolehUji && izinDiberikan) {
                        Spacer(Modifier.height(10.dp))
                        com.kyora.app.ui.components.ActionRow(
                            label = "Kirim notifikasi uji",
                            icon = KyoraIcons.Notif,
                            trailing = if (ujiSedang) "Mengirim…" else null,
                            onClick = {
                                ujiSedang = true
                                scope.launch {
                                    val jumlah = repo.ujiNotifikasi()
                                    ujiHasil = when {
                                        jumlah == null -> "Gagal menghubungi server. Coba lagi nanti."
                                        jumlah > 0 -> "Terkirim — cek panel notifikasi HP-mu."
                                        else -> "Belum terkirim. Buka ulang aplikasi lalu coba lagi."
                                    }
                                    ujiSedang = false
                                }
                            },
                        )
                        ujiHasil?.let {
                            Spacer(Modifier.height(6.dp))
                            Text(it, color = KyoraMutedForeground, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

/** Kartu satu bagian pengaturan: kepala berikon, lalu isinya. Dipakai juga di Edit Profil. */
@Composable
internal fun KartuBagian(
    icon: ImageVector,
    judul: String,
    keterangan: String,
    isi: @Composable ColumnScope.() -> Unit,
) {
    // Panel pekat (bukan kaca tembus): pengaturan dibaca sambil mengatur, jadi kontrolnya harus
    // menonjol jelas di atas latar. Ikonya kotak aksen 44 dp — sepadan dengan judul 16,5 sp.
    val bentuk = RoundedCornerShape(24.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(bentuk)
            .background(com.kyora.app.ui.theme.PanelGelap)
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(KyoraPrimaryBrush),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(23.dp))
            }
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                Text(judul, color = KyoraForeground, fontSize = 16.5.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(1.dp))
                Text(keterangan, color = KyoraMutedForeground, fontSize = 12.sp, lineHeight = 16.sp)
            }
        }
        Spacer(Modifier.height(14.dp))
        isi()
    }
}

/** Baris sakelar berikon; seluruh baris bisa diketuk. */
@Composable
private fun BarisSakelar(
    icon: ImageVector,
    judul: String,
    keterangan: String,
    aktif: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(com.kyora.app.ui.theme.PanelIsi)
            .kyoraClickable(scaleTo = 0.98f) { onChange(!aktif) }
            .padding(horizontal = 13.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (aktif) KyoraPrimary else KyoraMutedForeground,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f)) {
            Text(judul, color = KyoraForeground, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(2.dp))
            Text(keterangan, color = KyoraMutedForeground, fontSize = 12.sp, lineHeight = 16.sp)
        }
        Spacer(Modifier.width(10.dp))
        Switch(
            checked = aktif,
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
