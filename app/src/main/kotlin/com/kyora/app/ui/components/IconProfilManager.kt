package com.kyora.app.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kyora.app.KyoraApplication
import com.kyora.app.data.AvatarIcon
import com.kyora.app.data.ImageUpload
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraRose
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import com.kyora.app.ui.theme.kacaCair

/**
 * Pengelola **ikon profil pilihan** untuk Developer.
 *
 * Ikon dipilih pengguna dari deretan di halaman pengaturan profil. Di sini Developer bisa
 * mengunggah ikon baru atau menghapus yang ada.
 *
 * Unggahan langsung ke server Kyora sendiri (`POST /media`, jenis `ikon`) — berkas diperkecil dulu
 * supaya ringan. Ikon yang dihapus otomatis dibersihkan di server bila tidak lagi dipakai.
 */
@Composable
fun IconProfilManager() {
    val repo = KyoraApplication.repo
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val ikon = remember { mutableStateListOf<AvatarIcon>() }
    var sibuk by remember { mutableStateOf(false) }
    var progres by remember { mutableFloatStateOf(0f) }
    var pesan by remember { mutableStateOf<String?>(null) }
    var galat by remember { mutableStateOf(false) }

    // Selalu ikut daftar terbaru dari pengaturan. Setelah penyimpanan, server mengembalikan
    // daftar yang sudah lewat proksi, jadi gambar di sini memakai tautan aman.
    LaunchedEffect(repo.remoteConfig.avatarIcons) {
        ikon.clear()
        ikon.addAll(repo.remoteConfig.avatarIcons)
    }

    fun simpan(pesanSukses: String, urlBaruJikaGagal: String? = null) {
        scope.launch {
            val arr = JSONArray()
            ikon.forEach { item ->
                arr.put(JSONObject().put("id", item.id).put("url", item.url).put("label", item.label))
            }
            sibuk = true
            repo.simpanIkonProfil(arr)
                .onSuccess {
                    galat = false
                    pesan = pesanSukses
                }
                .onFailure {
                    if (urlBaruJikaGagal != null) {
                        ikon.removeAll { it.url == urlBaruJikaGagal }
                        ImageUpload.hapusDiLatar(repo.cloud, urlBaruJikaGagal)
                    }
                    galat = true
                    pesan = it.message ?: "Gagal menyimpan ikon"
                }
            sibuk = false
        }
    }

    val pilihGambar = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            sibuk = true
            galat = false
            progres = 0f
            pesan = "Mengunggah ikon…"
            ImageUpload.upload(context, uri, repo.cloud, jenis = "ikon") { progres = it }
                .onSuccess { url ->
                    ikon.add(AvatarIcon(id = "ic-${System.currentTimeMillis()}", url = url))
                    simpan("Ikon ditambahkan.", urlBaruJikaGagal = url)
                }
                .onFailure {
                    galat = true
                    pesan = it.message ?: "Unggahan gagal"
                    sibuk = false
                }
        }
    }

    Column(Modifier.fillMaxWidth()) {
        Text(
            "Ikon pilihan",
            color = KyoraForeground,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(3.dp))
        Text(
            "Ikon ini muncul sebagai deretan pilihan di halaman pengaturan profil pengguna.",
            color = KyoraMutedForeground,
            fontSize = 10.5.sp,
            lineHeight = 15.sp,
        )
        Spacer(Modifier.height(12.dp))

        if (ikon.isEmpty()) {
            Text(
                "Belum ada ikon. Tambahkan minimal satu supaya pengguna punya pilihan.",
                color = KyoraMutedForeground,
                fontSize = 10.5.sp,
            )
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(ikon, key = { it.id }) { item ->
                    Box(Modifier.size(54.dp)) {
                        Box(
                            Modifier
                                .size(54.dp)
                                .kacaCair(RoundedCornerShape(16.dp), elevasi = 14.dp),
                        ) {
                            AsyncImage(
                                model = item.url,
                                contentDescription = item.label.ifBlank { "Ikon profil" },
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        // Tombol hapus kecil di sudut: sekali tekan, ikon langsung dibuang.
                        Box(
                            Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 5.dp, y = (-5).dp)
                                .size(19.dp)
                                .clip(CircleShape)
                                .background(KyoraRose)
                                .border(1.5.dp, KyoraCard, CircleShape)
                                .clickable(enabled = !sibuk) {
                                    ikon.remove(item)
                                    simpan("Ikon dihapus.")
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                KyoraIcons.Close,
                                contentDescription = "Hapus ikon",
                                tint = Color.White,
                                modifier = Modifier.size(11.dp),
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Button(
            onClick = { pilihGambar.launch("image/*") },
            enabled = !sibuk,
            colors = ButtonDefaults.buttonColors(containerColor = com.kyora.app.ui.theme.KyoraAksiIsi),
            shape = RoundedCornerShape(12.dp),
        ) {
            Icon(KyoraIcons.Plus, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(8.dp))
            Text("Unggah ikon", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }

        if (sibuk && progres < 1f) {
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { progres.coerceIn(0f, 1f) },
                color = KyoraPrimary,
                modifier = Modifier.fillMaxWidth().height(3.dp),
            )
        }
        pesan?.let {
            Spacer(Modifier.height(8.dp))
            Text(
                it,
                color = if (galat) KyoraRose else KyoraMutedForeground,
                fontSize = 10.5.sp,
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Ikon disimpan otomatis di server Kyora. Ikon yang dihapus dari daftar akan dibersihkan " +
                "otomatis bila tidak lagi dipakai pengguna.",
            color = KyoraMutedForeground.copy(alpha = 0.85f),
            fontSize = 9.5.sp,
            lineHeight = 14.sp,
        )
    }
}
