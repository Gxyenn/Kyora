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
                            .clip(RoundedCornerShape(22.dp))
                            .background(KyoraPrimaryBrush)
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        UserAvatar(user, size = 52.dp)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                user.displayName,
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                "Edit profil: foto, nama, dan hiasan",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 11.5.sp,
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
                            val bentuk = RoundedCornerShape(14.dp)
                            Box(
                                Modifier
                                    .weight(1f)
                                    .clip(bentuk)
                                    .then(
                                        if (terpilih) Modifier.background(KyoraPrimaryBrush)
                                        else Modifier.background(KyoraSecondary)
                                    )
                                    .kyoraClickable { quality = q; repo.preferQuality = q }
                                    .heightIn(min = 46.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    q,
                                    color = if (terpilih) Color.White else KyoraMutedForeground,
                                    fontSize = 12.5.sp,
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
    val bentuk = RoundedCornerShape(22.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(bentuk)
            .background(KyoraCard)
            .border(1.dp, com.kyora.app.ui.theme.KyoraHairline, bentuk)
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(KyoraPrimaryBrush),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(21.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(judul, color = KyoraForeground, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text(keterangan, color = KyoraMutedForeground, fontSize = 11.sp, lineHeight = 15.sp)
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
            .clip(RoundedCornerShape(16.dp))
            .background(KyoraSecondary)
            .kyoraClickable(scaleTo = 0.98f) { onChange(!aktif) }
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (aktif) KyoraPrimary else KyoraMutedForeground,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(judul, color = KyoraForeground, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(keterangan, color = KyoraMutedForeground, fontSize = 11.sp, lineHeight = 15.sp)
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
