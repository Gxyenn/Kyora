package com.kyora.app.ui.screens

import android.net.Uri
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kyora.app.KyoraApplication
import com.kyora.app.data.ImageUpload
import com.kyora.app.ui.components.KyoraTopBar
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraRose
import kotlinx.coroutines.launch

private val KATEGORI = listOf("Masalah", "Saran", "Lainnya")

@Composable
fun FeedbackScreen(onBack: () -> Unit) {
    val repo = KyoraApplication.repo
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var kategori by remember { mutableStateOf(KATEGORI.first()) }
    var isi by remember { mutableStateOf("") }
    val gambar = remember { mutableStateListOf<String>() }
    var sibuk by remember { mutableStateOf(false) }
    var pesan by remember { mutableStateOf<String?>(null) }
    var galat by remember { mutableStateOf(false) }

    val pilihGambar = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        val pilihan = uris.take((ImageUpload.MAKS_GAMBAR - gambar.size).coerceAtLeast(0))
        if (uris.size > pilihan.size) pesan = "Maksimal ${ImageUpload.MAKS_GAMBAR} foto yang bisa dilampirkan."
        pilihan.forEach { uri ->
            scope.launch {
                val hasil = ImageUpload.upload(context, uri, repo.cloud)
                hasil.onSuccess { gambar.add(it) }
                    .onFailure { galat = true; pesan = it.message ?: "Gagal mengunggah foto" }
            }
        }
    }

    fun kirim() {
        val teks = isi.trim()
        if (teks.length < 5) {
            galat = true
            pesan = "Tulis masukan minimal 5 karakter."
            return
        }
        scope.launch {
            sibuk = true
            galat = false
            pesan = "Mengirim masukan ke Developer…"
            val user = repo.currentUser
            val lampiran = if (gambar.isEmpty()) "" else "#imgs ${gambar.joinToString("|")}\n"
            val deviceInfo = "Device: ${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE})\n" +
                "App: ${com.kyora.app.BuildConfig.VERSION_NAME} (${com.kyora.app.BuildConfig.VERSION_CODE})"
            val body = """[FEEDBACK SISTEM]
Kategori: $kategori
Dari: ${user?.displayName.orEmpty()} (${user?.email.orEmpty()}) - ID: ${user?.id.orEmpty()}
$deviceInfo

$lampiran$teks""".trimIndent()
            repo.cloud.sendFeedback(body, gambar)
                .onSuccess {
                    isi = ""
                    gambar.clear()
                    pesan = "Masukan terkirim ke Developer. Terima kasih!"
                }
                .onFailure {
                    galat = true
                    pesan = it.message ?: "Masukan gagal dikirim. Coba lagi."
                }
            sibuk = false
        }
    }

    Column(
        Modifier.fillMaxSize().padding(horizontal = 16.dp),
    ) {
        KyoraTopBar(title = "Kirim Masukan", onBack = onBack)
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(KyoraCard)
                    .border(1.dp, KyoraBorder.copy(alpha = .7f), RoundedCornerShape(18.dp)).padding(16.dp),
            ) {
                Text("Kirim masukan ke Developer", color = KyoraForeground, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(5.dp))
                Text("Dikirim sebagai pesan sistem rahasia — tidak muncul di chat biasa.", color = KyoraMutedForeground, fontSize = 11.sp)
                Spacer(Modifier.height(16.dp))
                Text("Jenis masukan", color = KyoraForeground, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KATEGORI.forEach { item ->
                        Box(
                            Modifier.clip(RoundedCornerShape(10.dp)).background(if (item == kategori) KyoraPrimary else KyoraBorder.copy(alpha = .35f))
                                .clickable(enabled = !sibuk) { kategori = item }.padding(horizontal = 12.dp, vertical = 9.dp),
                        ) { Text(item, color = if (item == kategori) Color.White else KyoraMutedForeground, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                    }
                }
                Spacer(Modifier.height(14.dp))
                androidx.compose.foundation.text.BasicTextField(
                    value = isi,
                    onValueChange = { isi = it.take(3000) },
                    enabled = !sibuk,
                    modifier = Modifier.fillMaxWidth().height(150.dp),
                    textStyle = androidx.compose.ui.text.TextStyle(color = KyoraForeground, fontSize = 12.sp, lineHeight = 18.sp),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(KyoraPrimary),
                    decorationBox = { inner ->
                        Box(Modifier.padding(13.dp)) {
                            if (isi.isEmpty()) Text("Ceritakan masalah, saran, atau keluhanmu…", color = KyoraMutedForeground, fontSize = 12.sp)
                            inner()
                        }
                    },
                )
                Spacer(Modifier.height(12.dp))
                Text("Lampiran foto (opsional, maksimal ${ImageUpload.MAKS_GAMBAR})", color = KyoraMutedForeground, fontSize = 10.5.sp)
                Spacer(Modifier.height(8.dp))
                if (gambar.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(gambar) { url ->
                            AsyncImage(model = url, contentDescription = "Lampiran masukan", contentScale = ContentScale.Crop, modifier = Modifier.size(72.dp).clip(RoundedCornerShape(10.dp)))
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                Button(
                    onClick = { pilihGambar.launch("image/*") }, enabled = !sibuk && gambar.size < ImageUpload.MAKS_GAMBAR,
                    colors = ButtonDefaults.buttonColors(containerColor = KyoraBorder.copy(alpha = .45f)), shape = RoundedCornerShape(11.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Icon(KyoraIcons.Image, contentDescription = null, tint = KyoraForeground, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(7.dp)); Text("Tambah foto", color = KyoraForeground, fontSize = 11.sp)
                }
            }
            Button(
                onClick = { kirim() }, enabled = !sibuk,
                colors = ButtonDefaults.buttonColors(containerColor = KyoraPrimary), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth(),
            ) {
                if (sibuk) CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                else Icon(KyoraIcons.Send, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp)); Text(if (sibuk) "Mengirim…" else "Kirim masukan", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
            pesan?.let { Text(it, color = if (galat) KyoraRose else KyoraMutedForeground, fontSize = 11.sp, modifier = Modifier.fillMaxWidth()) }
        }
    }
}