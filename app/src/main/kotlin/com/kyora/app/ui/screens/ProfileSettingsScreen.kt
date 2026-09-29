package com.kyora.app.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kyora.app.KyoraApplication
import com.kyora.app.data.AvatarIcon
import com.kyora.app.data.ImageUpload
import com.kyora.app.ui.components.KyoraTopBar
import com.kyora.app.ui.components.UserAvatar
import com.kyora.app.ui.components.kyoraBackdropBrush
import com.kyora.app.ui.components.kyoraFieldStyle
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraRose
import kotlinx.coroutines.launch

/**
 * **Pengaturan Profil** — satu halaman khusus untuk mengatur identitas.
 *
 * Dibuka dari tombol pengaturan di kartu identitas (dulu tombol itu langsung membuka dialog ganti
 * nama). Sekarang isinya lebih lengkap:
 *
 *  • **Foto profil** — unggah dari galeri, atau pilih dari deretan ikon yang disediakan Developer.
 *  • **Nama tampilan** — tetap dibatasi sekali per jam seperti sebelumnya.
 *
 * Unggahan foto memakai layanan gambar (seperti lampiran chat). Tautannya tidak pernah ditampilkan
 * mentah; aplikasi hanya memakai tautan aman dari server.
 */
@Composable
fun ProfileSettingsScreen(onBack: () -> Unit) {
    val repo = KyoraApplication.repo
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var user by remember { mutableStateOf(repo.currentUser) }
    var nama by remember { mutableStateOf(repo.currentUser?.displayName.orEmpty()) }
    var sibuk by remember { mutableStateOf(false) }
    var progres by remember { mutableFloatStateOf(0f) }
    var pesan by remember { mutableStateOf<String?>(null) }
    var galat by remember { mutableStateOf(false) }

    // Cooldown nama ditampilkan supaya pengguna tahu sebelum mengetik.
    val sisaGantiNama = user?.renameCooldownLeft() ?: 0L

    val pilihGambar = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            sibuk = true
            galat = false
            progres = 0f
            pesan = "Mengunggah foto…"
            ImageUpload.upload(context, uri) { progres = it }
                .onSuccess { url ->
                    repo.gantiAvatar(url)
                        .onSuccess {
                            user = repo.currentUser
                            pesan = "Foto profil diperbarui."
                        }
                        .onFailure {
                            galat = true
                            pesan = it.message ?: "Gagal menyimpan foto"
                        }
                }
                .onFailure {
                    galat = true
                    pesan = it.message ?: "Unggahan gagal"
                }
            sibuk = false
        }
    }

    fun pilihIkon(ikon: AvatarIcon) {
        if (sibuk) return
        scope.launch {
            sibuk = true
            galat = false
            pesan = "Menyimpan pilihan…"
            repo.gantiAvatar(ikon.url)
                .onSuccess {
                    user = repo.currentUser
                    pesan = "Ikon profil diperbarui."
                }
                .onFailure {
                    galat = true
                    pesan = it.message ?: "Gagal menyimpan ikon"
                }
            sibuk = false
        }
    }

    fun simpanNama() {
        val baru = nama.trim()
        if (baru.isBlank() || sibuk) return
        scope.launch {
            sibuk = true
            galat = false
            pesan = "Menyimpan nama…"
            repo.updateUsername(baru)
                .onSuccess {
                    user = repo.currentUser
                    pesan = "Nama tampilan diperbarui."
                }
                .onFailure {
                    galat = true
                    pesan = it.message ?: "Gagal mengubah nama"
                }
            sibuk = false
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(kyoraBackdropBrush())
            .padding(horizontal = 16.dp),
    ) {
        KyoraTopBar(title = "Pengaturan Profil", onBack = onBack)

        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(KyoraCard)
                        .border(1.dp, KyoraBorder.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    UserAvatar(user?.avatarUrl, user?.displayName ?: "", size = 96.dp)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        user?.displayName ?: "Pengguna",
                        color = KyoraForeground,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        user?.email.orEmpty(),
                        color = KyoraForeground.copy(alpha = 0.55f),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = { pilihGambar.launch("image/*") },
                        enabled = !sibuk,
                        colors = ButtonDefaults.buttonColors(containerColor = KyoraPrimary),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(KyoraIcons.Image, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Unggah foto", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    if (sibuk && progres < 1f && progres > 0f) {
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { progres.coerceIn(0f, 1f) },
                            color = KyoraPrimary,
                            modifier = Modifier.fillMaxWidth().height(3.dp),
                        )
                    }
                }
            }

            val ikonPilihan = repo.avatarIcons
            if (ikonPilihan.isNotEmpty()) {
                item {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(KyoraCard)
                            .border(1.dp, KyoraBorder.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
                            .padding(14.dp),
                    ) {
                        Text(
                            "Pilihan ikon",
                            color = KyoraForeground,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "Ketuk salah satu untuk memakainya sebagai foto profil.",
                            color = KyoraForeground.copy(alpha = 0.5f),
                            fontSize = 10.5.sp,
                        )
                        Spacer(Modifier.height(12.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(ikonPilihan, key = { it.id }) { ikon ->
                                val terpilih = user?.avatarUrl != null && user?.avatarUrl == ikon.url
                                Box(Modifier.size(58.dp)) {
                                    Box(
                                        Modifier
                                            .size(58.dp)
                                            .clip(CircleShape)
                                            .background(KyoraBorder.copy(alpha = 0.4f))
                                            .border(
                                                if (terpilih) 2.5.dp else 1.dp,
                                                if (terpilih) KyoraPrimary else KyoraBorder,
                                                CircleShape,
                                            )
                                            .clickable(enabled = !sibuk) { pilihIkon(ikon) },
                                    ) {
                                        AsyncImage(
                                            model = ikon.url,
                                            contentDescription = ikon.label.ifBlank { "Ikon profil" },
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    }
                                    if (terpilih) {
                                        Box(
                                            Modifier
                                                .align(Alignment.BottomEnd)
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(KyoraPrimary)
                                                .border(2.dp, KyoraCard, CircleShape),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                KyoraIcons.CheckCircle,
                                                contentDescription = "Dipakai",
                                                tint = Color.White,
                                                modifier = Modifier.size(12.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(KyoraCard)
                        .border(1.dp, KyoraBorder.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
                        .padding(14.dp),
                ) {
                    Text(
                        "Nama tampilan",
                        color = KyoraForeground,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        if (sisaGantiNama > 0L) {
                            "Bisa diubah lagi dalam ${menitTersisa(sisaGantiNama)} menit."
                        } else {
                            "Nama hanya bisa diubah sekali per jam."
                        },
                        color = if (sisaGantiNama > 0L) KyoraRose else KyoraForeground.copy(alpha = 0.5f),
                        fontSize = 10.5.sp,
                    )
                    Spacer(Modifier.height(10.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(KyoraBorder.copy(alpha = 0.25f))
                            .border(1.dp, KyoraBorder, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                    ) {
                        if (nama.isEmpty()) {
                            Text("Nama tampilan", color = KyoraForeground.copy(alpha = 0.4f), fontSize = 13.sp)
                        }
                        androidx.compose.foundation.text.BasicTextField(
                            value = nama,
                            onValueChange = { nama = it.take(24) },
                            singleLine = true,
                            textStyle = kyoraFieldStyle(KyoraForeground, 13.sp),
                            cursorBrush = androidx.compose.ui.graphics.SolidColor(KyoraPrimary),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { simpanNama() },
                        enabled = !sibuk && sisaGantiNama <= 0L && nama.trim().isNotBlank() &&
                            nama.trim() != user?.displayName,
                        colors = ButtonDefaults.buttonColors(containerColor = KyoraPrimary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Simpan nama", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            pesan?.let {
                item {
                    Text(
                        it,
                        color = if (galat) KyoraRose else KyoraPrimary,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

/** Sisa waktu ganti nama dalam menit (dibulatkan ke atas, minimal 1). */
private fun menitTersisa(ms: Long): Long = ((ms + 59_999L) / 60_000L).coerceAtLeast(1L)
