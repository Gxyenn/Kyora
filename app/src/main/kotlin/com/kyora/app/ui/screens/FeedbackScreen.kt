package com.kyora.app.ui.screens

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import com.kyora.app.KyoraApplication
import com.kyora.app.data.ImageUpload
import com.kyora.app.ui.components.KyoraTopBar
import com.kyora.app.ui.components.kyoraAmbientGlow
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraBackground
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraRose
import com.kyora.app.ui.theme.kyoraFieldStyle
import kotlinx.coroutines.launch

/** Jenis masukan — dipakai server untuk memberi judul dan memilah laporan. */
private val KATEGORI = listOf("Masalah", "Saran", "Lainnya")

/**
 * **Kirim Masukan** ke Developer.
 *
 * Catatan penting soal bentuk pesannya:
 *  • Isi yang dikirim adalah **teks pengguna apa adanya**, dengan lampiran ditulis sebagai penanda
 *    `#imgs <url>|<url>` di baris pertama. Penanda ini yang dipahami `InboxItem`, jadi lampiran
 *    tampil sebagai gambar di sisi Developer — bukan sebagai alamat panjang.
 *  • Kategori, nama, email, ID akun, versi aplikasi, dan info perangkat **ditambahkan server**
 *    (lihat rute `POST /feedback` di Edge Function). Dulu aplikasi menulis blok `[FEEDBACK SISTEM]`
 *    sendiri di dalam badan pesan, sehingga yang dibaca Developer adalah teks header yang sama
 *    berulang di setiap masukan, bukan isi masukannya.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedbackScreen(onBack: () -> Unit) {
    val repo = KyoraApplication.repo
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var kategori by remember { mutableStateOf(KATEGORI.first()) }
    var isi by remember { mutableStateOf("") }
    val gambar = remember { mutableStateListOf<String>() }
    var mengunggah by remember { mutableStateOf(0) }
    var sibuk by remember { mutableStateOf(false) }
    var pesan by remember { mutableStateOf<String?>(null) }
    var galat by remember { mutableStateOf(false) }

    val pilihGambar = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        val sisaSlot = (ImageUpload.MAKS_GAMBAR - gambar.size).coerceAtLeast(0)
        val pilihan = uris.take(sisaSlot)
        if (uris.size > pilihan.size) {
            galat = true
            pesan = "Maksimal ${ImageUpload.MAKS_GAMBAR} foto yang bisa dilampirkan."
        }
        pilihan.forEach { uri ->
            mengunggah++
            scope.launch {
                val hasil = ImageUpload.upload(context, uri, repo.cloud)
                hasil.onSuccess { gambar.add(it) }
                    .onFailure {
                        galat = true
                        pesan = it.message ?: "Gagal mengunggah foto"
                    }
                mengunggah--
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
            // Lampiran ditulis sebagai penanda yang dipahami InboxItem (`#imgs url|url`),
            // lalu isi masukan pengguna di baris berikutnya.
            val lampiran = if (gambar.isEmpty()) "" else "#imgs ${gambar.joinToString("|")}\n"
            val body = "$lampiran$teks"
            repo.cloud.sendFeedback(
                body = body,
                images = gambar.toList(),
                kategori = kategori,
                device = "${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE})",
                appVersion = "${com.kyora.app.BuildConfig.VERSION_NAME} (${com.kyora.app.BuildConfig.VERSION_CODE})",
            )
                .onSuccess {
                    isi = ""
                    gambar.clear()
                    galat = false
                    pesan = "Masukan terkirim ke Developer. Terima kasih!"
                }
                .onFailure {
                    galat = true
                    pesan = it.message ?: "Masukan gagal dikirim. Coba lagi."
                }
            sibuk = false
        }
    }

    val terkirim = pesan == "Masukan terkirim ke Developer. Terima kasih!"
    val bisaKirim = !sibuk && mengunggah == 0 && isi.trim().length >= 5

    // Tampil sebagai **popup** (bottom sheet), bukan layar penuh: pengguna tidak berpindah
    // halaman hanya untuk mengirim masukan, dan bisa menutupnya dengan menggeser ke bawah.
    // Tinggi isi dibatasi `heightIn` — bukan `weight` — supaya sheet benar-benar setinggi
    // isinya, tidak memenuhi layar, dan tidak bergantung pada tinggi induk.
    ModalBottomSheet(
        onDismissRequest = onBack,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = KyoraBackground,
        dragHandle = null,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 16.dp),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    KyoraIcons.Send,
                    contentDescription = null,
                    tint = KyoraPrimary,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "Feedback User",
                        color = KyoraForeground,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        "Langsung ke Developer",
                        color = KyoraMutedForeground,
                        fontSize = 10.5.sp,
                    )
                }
                Box(
                    Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(KyoraBorder.copy(alpha = .3f))
                        .clickable { onBack() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        KyoraIcons.Close,
                        contentDescription = "Tutup",
                        tint = KyoraMutedForeground,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }

            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 430.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(com.kyora.app.ui.theme.KacaBrush)
                    .border(1.dp, com.kyora.app.ui.theme.KacaGarisBrush, RoundedCornerShape(18.dp))
                    .padding(16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(KyoraPrimary.copy(alpha = .16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            KyoraIcons.Send,
                            contentDescription = null,
                            tint = KyoraPrimary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Spacer(Modifier.width(11.dp))
                    Column {
                        Text(
                            "Kirim masukan ke Developer",
                            color = KyoraForeground,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Text(
                            "Dikirim sebagai pesan sistem rahasia — tidak muncul di chat biasa.",
                            color = KyoraMutedForeground,
                            fontSize = 10.5.sp,
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))
                Text("Jenis masukan", color = KyoraForeground, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KATEGORI.forEach { item ->
                        val aktif = item == kategori
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (aktif) KyoraPrimary else KyoraBorder.copy(alpha = .35f))
                                .border(
                                    1.dp,
                                    if (aktif) Color.Transparent else com.kyora.app.ui.theme.KacaGaris,
                                    RoundedCornerShape(10.dp),
                                )
                                .clickable(enabled = !sibuk) { kategori = item }
                                .padding(horizontal = 13.dp, vertical = 9.dp),
                        ) {
                            Text(
                                item,
                                color = if (aktif) Color.White else KyoraMutedForeground,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                Text("Isi masukan", color = KyoraForeground, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))

                // Kolom tulis dibingkai supaya batasnya terlihat — sebelumnya kolomnya menyatu
                // dengan latar kartu sehingga sulit tahu di mana area menulisnya.
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(KyoraBackground.copy(alpha = .55f))
                        .border(
                            1.dp,
                            if (isi.isNotBlank()) KyoraPrimary.copy(alpha = .45f) else com.kyora.app.ui.theme.KacaGaris,
                            RoundedCornerShape(14.dp),
                        )
                        .padding(13.dp),
                ) {
                    BasicTextField(
                        value = isi,
                        onValueChange = { isi = it.take(MAKS_ISI) },
                        enabled = !sibuk,
                        modifier = Modifier.fillMaxWidth().height(150.dp),
                        // Huruf Kyora dipakai lewat helper ini. Sebelumnya kolom ini memakai
                        // `TextStyle` polos tanpa `fontFamily`, sehingga teks yang diketik tampil
                        // dengan huruf bawaan HP — satu-satunya tempat di aplikasi yang begitu.
                        textStyle = kyoraFieldStyle(KyoraForeground, 12.5.sp, 19.sp),
                        cursorBrush = SolidColor(KyoraPrimary),
                        decorationBox = { inner ->
                            Box(Modifier.fillMaxSize()) {
                                if (isi.isEmpty()) {
                                    Text(
                                        "Ceritakan masalah, saran, atau keluhanmu…",
                                        color = KyoraMutedForeground,
                                        fontSize = 12.5.sp,
                                    )
                                }
                                inner()
                            }
                        },
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "${isi.length} / $MAKS_ISI",
                    color = KyoraMutedForeground.copy(alpha = .75f),
                    fontSize = 9.5.sp,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.End,
                )

                Spacer(Modifier.height(14.dp))
                Text(
                    "Lampiran foto (opsional, maksimal ${ImageUpload.MAKS_GAMBAR})",
                    color = KyoraMutedForeground,
                    fontSize = 10.5.sp,
                )
                Spacer(Modifier.height(8.dp))

                if (gambar.isNotEmpty() || mengunggah > 0) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(gambar) { url ->
                            Box(Modifier.size(72.dp)) {
                                AsyncImage(
                                    model = url,
                                    contentDescription = "Lampiran masukan",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(72.dp).clip(RoundedCornerShape(10.dp)),
                                )
                                // Tombol hapus: sebelumnya lampiran yang salah pilih tidak bisa
                                // dibuang, sehingga pengguna harus keluar dan mengulang.
                                Box(
                                    Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(3.dp)
                                        .size(20.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(KyoraBackground.copy(alpha = .82f))
                                        .clickable(enabled = !sibuk) { gambar.remove(url) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        KyoraIcons.Close,
                                        contentDescription = "Hapus lampiran",
                                        tint = KyoraForeground,
                                        modifier = Modifier.size(12.dp),
                                    )
                                }
                            }
                        }
                        if (mengunggah > 0) {
                            item {
                                Box(
                                    Modifier
                                        .size(72.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(KyoraBorder.copy(alpha = .3f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator(
                                        color = KyoraPrimary,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }

                Button(
                    onClick = { pilihGambar.launch("image/*") },
                    enabled = !sibuk && gambar.size < ImageUpload.MAKS_GAMBAR,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = KyoraBorder.copy(alpha = .45f),
                        disabledContainerColor = KyoraBorder.copy(alpha = .25f),
                    ),
                    shape = RoundedCornerShape(11.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Icon(KyoraIcons.Image, contentDescription = null, tint = KyoraForeground, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(7.dp))
                    Text("Tambah foto", color = KyoraForeground, fontSize = 11.sp)
                }
            }


            Text(
                "Masukan yang dikirim berisi nama, email, versi aplikasi, dan tipe perangkatmu, " +
                    "supaya masalahnya bisa ditelusuri. Tidak ada data lain yang ikut terkirim.",
                color = KyoraMutedForeground.copy(alpha = .8f),
                fontSize = 10.sp,
                lineHeight = 15.sp,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        // bar bawah: status + tombol kirim
        //
        // Dulu tombol ini ada di ujung daftar yang bergulir, jadi harus digulir jauh ke bawah
        // dan tertutup keyboard saat mengetik. Sekarang letaknya tetap di kaki layar sehingga
        // selalu terlihat dan selalu bisa ditekan.
        Column(
            Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            pesan?.let {
                Text(
                    it,
                    color = if (galat) KyoraRose else if (terkirim) KyoraPrimary else KyoraMutedForeground,
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Button(
                onClick = { kirim() },
                enabled = bisaKirim,
                colors = ButtonDefaults.buttonColors(
                    containerColor = KyoraPrimary,
                    disabledContainerColor = KyoraBorder.copy(alpha = .4f),
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (sibuk) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                } else {
                    Icon(
                        KyoraIcons.Send,
                        contentDescription = null,
                        tint = if (bisaKirim) Color.White else KyoraMutedForeground,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Spacer(Modifier.width(8.dp))
                // Teks tombol sekaligus menjelaskan alasan tombolnya mati.
                Text(
                    when {
                        sibuk -> "Mengirim\u2026"
                        isi.trim().length < 5 -> "Minimal 5 karakter"
                        else -> "Kirim masukan"
                    },
                    color = if (bisaKirim || sibuk) Color.White else KyoraMutedForeground,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                )
            }
        }
    }
    }
}

/** Batas panjang isi masukan — sejalan dengan batas yang ditegakkan server. */
private const val MAKS_ISI = 3000
