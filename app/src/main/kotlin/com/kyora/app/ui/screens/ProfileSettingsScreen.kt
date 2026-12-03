package com.kyora.app.ui.screens

import androidx.compose.foundation.layout.offset
import androidx.activity.compose.rememberLauncherForActivityResult
import android.net.Uri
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.SolidColor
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
import com.kyora.app.ui.components.kyoraAmbientGlow
import com.kyora.app.ui.components.BENTUK_TAG_DEV
import com.kyora.app.ui.components.BingkaiAvatar
import com.kyora.app.ui.components.GayaBingkaiAvatar
import com.kyora.app.ui.components.BentukTag
import com.kyora.app.ui.components.BentukTagDev
import com.kyora.app.ui.components.GayaTagDev
import com.kyora.app.ui.components.IKON_TAG_DEV
import com.kyora.app.ui.components.IkonTagDev
import androidx.compose.foundation.layout.statusBarsPadding
import com.kyora.app.ui.components.KyoraTopBar
import com.kyora.app.ui.components.KyoraSheet
import com.kyora.app.ui.components.SheetHeader
import com.kyora.app.ui.components.DevBadge
import com.kyora.app.ui.components.BingkaiTagDev
import com.kyora.app.ui.components.TemaTagDev
import com.kyora.app.ui.components.TEMA_TAG_DEV
import com.kyora.app.ui.components.TEMA_TAG_DEV_UTAMA
import com.kyora.app.ui.components.TagDevBanner
import com.kyora.app.ui.components.UserAvatar
import com.kyora.app.ui.components.ProfileBackdrop
import com.kyora.app.ui.components.WARNA_TAG_DEV
import com.kyora.app.ui.components.WarnaTagDev
import com.kyora.app.ui.components.gayaTagDev
import com.kyora.app.ui.components.isianTag
import com.kyora.app.ui.components.kyoraBackdropBrush
import com.kyora.app.ui.components.tepiTag
import com.kyora.app.ui.components.warnaTeksTag
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraRose
import com.kyora.app.ui.theme.kyoraFieldStyle
import kotlinx.coroutines.launch
import com.kyora.app.ui.theme.kacaCair

/** Batas karakter nama tampilan. Harus sama dengan batas di server. */
private const val MAKS_NAMA = 24

/**
 * **Pengaturan Profil** — satu halaman khusus untuk mengatur identitas.
 *
 * Hal penting di halaman ini: **semua perubahan ditahan dulu**. Memilih ikon atau mengunggah foto
 * hanya mengubah pratinjau; yang benar-benar tersimpan saat tombol **Simpan** ditekan. Jadi tidak
 * ada lagi perubahan yang "terlanjur" tersimpan hanya karena salah ketuk.
 *
 * Isinya:
 *  • **Foto profil** — unggah dari galeri, pilih dari ikon yang disediakan, atau hapus (kembali ke
 *    foto bawaan akun Google).
 *  • **Nama tampilan** — dibatasi [MAKS_NAMA] karakter dan sekali per jam (aturan server).
 *
 * Unggahan foto memakai layanan gambar (seperti lampiran chat). Tautannya tidak pernah ditampilkan
 * mentah; aplikasi hanya memakai tautan aman dari server.
 */
@Composable
fun ProfileSettingsScreen(
    onBack: () -> Unit,
    onOpenFeedback: () -> Unit = {},
    onOpenPrivacy: () -> Unit = {},
) {
    val repo = KyoraApplication.repo
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val user = repo.currentUser

    // Nilai yang benar-benar tersimpan (jadi pembanding "sudah berubah atau belum").
    var avatarTersimpan by remember(user?.id) { mutableStateOf(user?.avatarUrl) }
    var namaTersimpan by remember(user?.id) { mutableStateOf(user?.displayName.orEmpty()) }

    // Nilai yang sedang dipilih pengguna — belum tersimpan sampai tombol Simpan ditekan.
    var avatarDipilih by remember(user?.id) { mutableStateOf(user?.avatarUrl) }
    var namaBaru by remember(user?.id) { mutableStateOf(user?.displayName.orEmpty()) }

    var sibuk by remember { mutableStateOf(false) }
    var progres by remember { mutableFloatStateOf(0f) }
    var pesan by remember { mutableStateOf<String?>(null) }
    var galat by remember { mutableStateOf(false) }

    val ikonPilihan = repo.avatarIcons
    val sisaGantiNama = user?.renameCooldownLeft() ?: 0L

    // Tag Developer - hanya pemilik asli. Perubahannya ikut ditahan seperti foto/nama: baru
    // dikirim ke server saat Simpan ditekan.
    val pemilik = com.kyora.app.data.AccountConfig.isOwner(user?.email)
    // Kartu gaya tag: Developer (pemilik) DAN admin — keduanya boleh mengatur gaya pitanya.
    val bolehAturTag = pemilik || user?.role == com.kyora.app.data.UserRole.ADMIN
    var tagTersimpan by remember(user?.id) { mutableStateOf(gayaTagDev(user?.devTagStyle).kode) }
    var tagDipilih by remember(user?.id) { mutableStateOf(gayaTagDev(user?.devTagStyle)) }
    // Bingkai foto — khusus Developer & admin. Banyak bingkai bisa dipakai sekaligus.
    var bingkaiTersimpan by remember(user?.id) { mutableStateOf(user?.avatarFrame.orEmpty()) }
    var bingkaiDipilih by remember(user?.id) { mutableStateOf(user?.avatarFrame.orEmpty()) }

    // Background profil — tersedia untuk SEMUA pengguna (bukan hanya Developer/admin).
    var backgroundTersimpan by remember(user?.id) { mutableStateOf(user?.backgroundUrl.orEmpty()) }
    var blurTersimpan by remember(user?.id) { mutableStateOf(user?.backgroundBlur == true) }
    var backgroundDipilih by remember(user?.id) { mutableStateOf(user?.backgroundUrl.orEmpty()) }
    var blurDipilih by remember(user?.id) { mutableStateOf(user?.backgroundBlur == true) }
    var tipeTersimpan by remember(user?.id) { mutableStateOf(user?.backgroundType ?: "image") }
    var tipeDipilih by remember(user?.id) { mutableStateOf(user?.backgroundType ?: "image") }
    var skalaTersimpan by remember(user?.id) { mutableStateOf(user?.backgroundScale ?: 1f) }
    var skalaDipilih by remember(user?.id) { mutableStateOf(user?.backgroundScale ?: 1f) }
    var geserXTersimpan by remember(user?.id) { mutableStateOf(user?.backgroundShiftX ?: 0f) }
    var geserXDipilih by remember(user?.id) { mutableStateOf(user?.backgroundShiftX ?: 0f) }
    var geserYTersimpan by remember(user?.id) { mutableStateOf(user?.backgroundShiftY ?: 0f) }
    var geserYDipilih by remember(user?.id) { mutableStateOf(user?.backgroundShiftY ?: 0f) }
    // GIF/MP4: setelah terunggah, pengguna mengatur ukuran/posisinya dulu sebelum diterapkan.
    var aturBackgroundUrl by remember { mutableStateOf("") }
    var aturBackgroundType by remember { mutableStateOf("image") }
    // Gambar statis diarahkan dulu ke layar atur ukuran; GIF/MP4 langsung diunggah apa adanya.
    var uriBackgroundCrop by remember { mutableStateOf<Uri?>(null) }
    // Popup aksi: banner & foto profil. Tombolnya cukup ikon di kartu profil.
    var sheetBanner by remember { mutableStateOf(false) }
    var sheetFoto by remember { mutableStateOf(false) }

    // Tab di Edit Profil: bagian foto/banner dan identitas/tag dipisah supaya tidak menumpuk.
    var editTab by remember { mutableStateOf(0) }

    val adaPerubahan = avatarDipilih != avatarTersimpan ||
        (namaBaru.trim().isNotEmpty() && namaBaru.trim() != namaTersimpan) ||
        (bolehAturTag && tagDipilih.kode != tagTersimpan) ||
        ((pemilik || user?.role == com.kyora.app.data.UserRole.ADMIN) && bingkaiDipilih != bingkaiTersimpan) ||
        backgroundDipilih != backgroundTersimpan || blurDipilih != blurTersimpan ||
        tipeDipilih != tipeTersimpan || skalaDipilih != skalaTersimpan ||
        geserXDipilih != geserXTersimpan || geserYDipilih != geserYTersimpan
    val bolehSimpan = adaPerubahan && !sibuk && namaBaru.trim().isNotEmpty()

    // Foto yang baru dipilih dan sedang menunggu penyesuaian di layar atur foto (full screen).
    var uriAturFoto by remember { mutableStateOf<Uri?>(null) }

    val pilihGambar = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        // Jangan langsung unggah — arahkan dulu ke layar atur foto (zoom + posisi + ceklis).
        uriAturFoto = uri
    }

    /**
     * Background bisa berupa gambar, GIF, atau MP4 (maksimal di bawah 10 MB).
     *
     * Gambar statis dibuka di layar **Atur Background** (pilih 16:9 / 4:3 / 1:1, zoom, geser).
     * GIF & MP4 langsung diunggah tanpa dipotong supaya animasinya tidak hilang.
     */
    fun jenisMediaBackground(nama: String, mime: String): String {
        val n = nama.lowercase()
        val m = mime.lowercase()
        return when {
            m == "image/gif" || n.endsWith(".gif") -> "gif"
            m.startsWith("video/") || n.endsWith(".mp4") -> "video"
            else -> "image"
        }
    }

    val pilihBackground = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val nama = ImageUpload.displayName(context, uri)
        val mime = context.contentResolver.getType(uri).orEmpty()
        val jenis = jenisMediaBackground(nama, mime)
        val ukuran = ImageUpload.sizeOf(context, uri)
        if (ukuran >= ImageUpload.MAKS_BACKGROUND_BYTE) {
            galat = true
            pesan = "Ukuran background harus di bawah 10 MB."
            return@rememberLauncherForActivityResult
        }
        if (jenis == "image") {
            // Atur ukuran/posisi dulu; hasil potongan baru diunggah.
            uriBackgroundCrop = uri
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            sibuk = true
            galat = false
            progres = 0f
            pesan = if (jenis == "video") "Mengunggah video…" else "Mengunggah GIF…"
            ImageUpload.uploadMedia(context, uri, jenis) { progres = it }
                .onSuccess { url ->
                    // Wajib atur ukuran/posisi dulu supaya GIF/MP4 tampil tepat di kartu.
                    aturBackgroundUrl = url
                    aturBackgroundType = jenis
                    pesan = if (jenis == "video")
                        "Video terunggah. Atur ukuran & posisinya dulu."
                    else "GIF terunggah. Atur ukuran & posisinya dulu."
                }
                .onFailure {
                    galat = true
                    pesan = it.message ?: "Unggahan background gagal"
                }
            sibuk = false
        }
    }

    // Setelah ceklis di layar atur foto: unggah hasil potongan ke Imgur, jadikan pratinjau avatar.
    fun unggahHasilPotong(file: java.io.File) {
        scope.launch {
            sibuk = true
            galat = false
            progres = 0f
            pesan = "Mengunggah foto…"
            ImageUpload.uploadFile(file) { progres = it }
                .onSuccess { url ->
                    avatarDipilih = url
                    pesan = "Foto dipilih. Tekan Simpan untuk menerapkannya."
                }
                .onFailure {
                    galat = true
                    pesan = it.message ?: "Unggahan gagal"
                }
            sibuk = false
        }
    }

    fun simpan() {
        if (!bolehSimpan) return
        scope.launch {
            sibuk = true
            galat = false
            pesan = "Menyimpan…"
            var gagalPesan: String? = null

            // Foto lebih dulu, baru nama — supaya pesan galat menunjuk bagian yang salah.
            if (avatarDipilih != avatarTersimpan && !avatarDipilih.isNullOrBlank()) {
                repo.gantiAvatar(avatarDipilih!!)
                    .onFailure { gagalPesan = it.message ?: "Gagal menyimpan foto" }
            }
            if (gagalPesan == null && namaBaru.trim() != namaTersimpan && namaBaru.trim().isNotEmpty()) {
                repo.updateUsername(namaBaru.trim())
                    .onFailure { gagalPesan = it.message ?: "Gagal menyimpan nama" }
            }
            if (gagalPesan == null && bolehAturTag && tagDipilih.kode != tagTersimpan) {
                repo.simpanGayaTagDev(tagDipilih.kode)
                    .onFailure { gagalPesan = it.message ?: "Gagal menyimpan tag" }
            }
            if (gagalPesan == null && (pemilik || user?.role == com.kyora.app.data.UserRole.ADMIN) &&
                bingkaiDipilih != bingkaiTersimpan
            ) {
                repo.simpanBingkaiFoto(bingkaiDipilih)
                    .onFailure { gagalPesan = it.message ?: "Gagal menyimpan bingkai" }
            }
            if (gagalPesan == null && (backgroundDipilih != backgroundTersimpan ||
                    blurDipilih != blurTersimpan || tipeDipilih != tipeTersimpan ||
                    skalaDipilih != skalaTersimpan || geserXDipilih != geserXTersimpan ||
                    geserYDipilih != geserYTersimpan)
            ) {
                repo.simpanBackground(
                    url = backgroundDipilih,
                    blur = blurDipilih,
                    type = tipeDipilih,
                    scale = skalaDipilih,
                    shiftX = geserXDipilih,
                    shiftY = geserYDipilih,
                ).onFailure { gagalPesan = it.message ?: "Gagal menyimpan background" }
            }

            val terbaru = repo.currentUser
            avatarTersimpan = terbaru?.avatarUrl
            avatarDipilih = avatarTersimpan
            namaTersimpan = terbaru?.displayName.orEmpty()
            namaBaru = namaTersimpan
            tagTersimpan = gayaTagDev(terbaru?.devTagStyle).kode
            tagDipilih = gayaTagDev(terbaru?.devTagStyle)
            bingkaiTersimpan = terbaru?.avatarFrame.orEmpty()
            bingkaiDipilih = bingkaiTersimpan
            backgroundTersimpan = terbaru?.backgroundUrl.orEmpty()
            backgroundDipilih = backgroundTersimpan
            blurTersimpan = terbaru?.backgroundBlur == true
            blurDipilih = blurTersimpan
            tipeTersimpan = terbaru?.backgroundType ?: "image"
            tipeDipilih = tipeTersimpan
            skalaTersimpan = terbaru?.backgroundScale ?: 1f
            skalaDipilih = skalaTersimpan
            geserXTersimpan = terbaru?.backgroundShiftX ?: 0f
            geserXDipilih = geserXTersimpan
            geserYTersimpan = terbaru?.backgroundShiftY ?: 0f
            geserYDipilih = geserYTersimpan

            if (gagalPesan == null) {
                galat = false
                pesan = "Perubahan disimpan."
            } else {
                galat = true
                pesan = gagalPesan
            }
            sibuk = false
        }
    }

    fun hapusFoto() {
        // Kembali ke foto bawaan akun Google; kalau tidak ada, ke ikon pilihan pertama.
        val bawaan = user?.googleAvatar?.takeIf { it.isNotBlank() }
            ?: ikonPilihan.firstOrNull()?.url
        if (bawaan == null) {
            galat = true
            pesan = "Tidak ada foto bawaan untuk dikembalikan."
            return
        }
        avatarDipilih = bawaan
        galat = false
        pesan = "Foto akan dikembalikan ke bawaan saat Simpan ditekan."
    }

    Column(
        Modifier
            .fillMaxSize()
            .kyoraAmbientGlow()
            // Tanpa ini judul "Edit Profil" tergambar di bawah jam status bar.
            .statusBarsPadding()
            .padding(horizontal = 16.dp),
    ) {
        // Tombol Simpan dipasang di bar atas supaya selalu terlihat.
        // Sebelumnya hanya ada di paling bawah daftar, jadi pengguna harus menggulir
        // sampai habis setiap kali ingin menyimpan perubahan.
        KyoraTopBar(
            title = "Edit Profil",
            onBack = onBack,
            actions = {
                if (adaPerubahan) {
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .then(
                                if (bolehSimpan) Modifier.background(com.kyora.app.ui.theme.KyoraPrimaryBrush)
                                else Modifier.background(KyoraBorder.copy(alpha = .5f))
                            )
                            .clickable(enabled = bolehSimpan) { simpan() }
                            .padding(horizontal = 18.dp, vertical = 11.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            if (sibuk) "Menyimpan…" else "Simpan",
                            color = Color.White,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            },
        )

        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                val bentukKartu = RoundedCornerShape(26.dp)
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(bentukKartu)
                        .background(KyoraCard)
                        .border(1.dp, KyoraPrimary.copy(alpha = 0.22f), bentukKartu)
                        .padding(bottom = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Sampul = banner profil. Foto profil menindih tepi bawahnya, dan tombol
                    // ganti banner ada langsung di sini (bukan di kartu terpisah).
                    Box(Modifier.fillMaxWidth().height(176.dp)) {
                        ProfileBackdrop(
                            url = backgroundDipilih.takeIf { it.isNotBlank() },
                            blur = blurDipilih,
                            modifier = Modifier.fillMaxSize(),
                            radius = 0.dp,
                            type = tipeDipilih,
                            scale = skalaDipilih,
                            shiftX = geserXDipilih,
                            shiftY = geserYDipilih,
                        )

                        if (backgroundDipilih.isBlank()) {
                            Text(
                                "Belum ada banner",
                                color = Color.White.copy(alpha = 0.75f),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.align(Alignment.Center),
                            )
                        }

                        // Ikon saja; ketuk untuk membuka popup unggah/pengaturan banner.
                        Box(
                            Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.42f))
                                .border(1.dp, Color.White.copy(alpha = 0.30f), CircleShape)
                                .clickable(enabled = !sibuk) { sheetBanner = true },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                if (backgroundDipilih.isBlank()) KyoraIcons.Image else KyoraIcons.Edit,
                                contentDescription = "Banner",
                                tint = Color.White,
                                modifier = Modifier.size(17.dp),
                            )
                        }

                        // Foto profil: bingkai butuh ruang 1,44x, jadi kotaknya lebih besar.
                        Box(
                            Modifier
                                .align(Alignment.BottomCenter)
                                .offset(y = 46.dp)
                                .size(128.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                Modifier.size(96.dp).background(KyoraCard, CircleShape),
                            )
                            UserAvatar(
                                avatarDipilih,
                                user?.displayName ?: "",
                                size = 88.dp,
                                frameStyle = bingkaiDipilih.ifBlank { null },
                            )
                            Box(
                                Modifier
                                    .align(Alignment.BottomEnd)
                                    .offset(x = (-14).dp)
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(com.kyora.app.ui.theme.KyoraPrimaryBrush)
                                    .border(3.dp, KyoraCard, CircleShape)
                                    .clickable(enabled = !sibuk) { sheetFoto = true },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(KyoraIcons.Edit, contentDescription = "Ganti foto", tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(52.dp))
                    Text(
                        user?.displayName ?: "Pengguna",
                        color = KyoraForeground,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        user?.email.orEmpty(),
                        color = KyoraMutedForeground,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!user?.publicId.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
                        Row(
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .background(KyoraPrimary.copy(alpha = 0.14f))
                                .border(1.dp, KyoraPrimary.copy(alpha = 0.32f), RoundedCornerShape(50))
                                .clickable {
                                    clipboard.setText(
                                        androidx.compose.ui.text.AnnotatedString(user?.publicId.orEmpty()),
                                    )
                                }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "ID ${user?.publicId}",
                                color = KyoraPrimary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.4.sp,
                            )
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                KyoraIcons.ContentCopy,
                                contentDescription = "Salin ID",
                                tint = KyoraPrimary.copy(alpha = 0.7f),
                                modifier = Modifier.size(11.dp),
                            )
                        }
                    }
                    if (sibuk && progres in 0.01f..0.99f) {
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { progres.coerceIn(0f, 1f) },
                            color = KyoraPrimary,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(4.dp),
                        )
                    }
                }
            }

            item {
                EditProfilTabs(pilihan = editTab, onPilih = { editTab = it })
            }

            if (editTab == 0) {
            if (ikonPilihan.isNotEmpty()) {
                item {
                    KartuBagian(KyoraIcons.AccountCircle, "Pilihan ikon", "Ketuk salah satu, lalu tekan Simpan.") {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(ikonPilihan, key = { it.id }) { ikon ->
                                IkonPilihan(
                                    ikon = ikon,
                                    terpilih = avatarDipilih == ikon.url,
                                    aktif = !sibuk,
                                    onClick = {
                                        avatarDipilih = ikon.url
                                        galat = false
                                        pesan = "Ikon dipilih. Tekan Simpan untuk menerapkannya."
                                    },
                                )
                            }
                        }
                    }
                }
            }

            }

            if (editTab == 1) {
            item {
                KartuBagian(
                    KyoraIcons.Edit,
                    "Nama tampilan",
                    if (sisaGantiNama > 0L) "Bisa diubah lagi dalam ${menitTersisa(sisaGantiNama)} menit."
                    else "Sekali per jam, maksimal $MAKS_NAMA karakter.",
                ) {
                    Text(
                        "${namaBaru.length}/$MAKS_NAMA",
                        color = KyoraMutedForeground,
                        fontSize = 11.sp,
                        textAlign = TextAlign.End,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                    )
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(com.kyora.app.ui.theme.KyoraSecondary)
                            .border(1.5.dp, KyoraPrimary.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                            .padding(horizontal = 14.dp, vertical = 15.dp),
                    ) {
                        if (namaBaru.isEmpty()) {
                            Text("Nama tampilan", color = KyoraMutedForeground, fontSize = 13.sp)
                        }
                        BasicTextField(
                            value = namaBaru,
                            onValueChange = { teks -> namaBaru = teks.take(MAKS_NAMA) },
                            singleLine = true,
                            textStyle = kyoraFieldStyle(KyoraForeground, 13.sp),
                            cursorBrush = SolidColor(KyoraPrimary),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (sisaGantiNama > 0L) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Nama sedang dalam jeda. Kamu tetap bisa mengubah foto/ikon sekarang.",
                            color = KyoraMutedForeground,
                            fontSize = 10.sp,
                        )
                    }
                }
            }

            // Tag Developer - khusus Developer & admin, sejajar dengan ganti foto dan nama.
            if (bolehAturTag) {
                item {
                    KartuBagian(KyoraIcons.Verified, "Tag Developer", "Warna, gradien, bentuk, dan ikon pita namamu.") {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            TagDevBanner(style = tagDipilih, fontSize = 10f)
                        }
                        Spacer(Modifier.height(16.dp))

                        Text("Warna", color = KyoraForeground, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(9.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            items(WARNA_TAG_DEV, key = { it.id }) { w ->
                                PilihanWarna(w, terpilih = tagDipilih.warna.id == w.id) {
                                    tagDipilih = tagDipilih.copy(warna = w)
                                }
                            }
                        }

                        Spacer(Modifier.height(16.dp))
                        Text("Bentuk ujung", color = KyoraForeground, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(9.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(BENTUK_TAG_DEV, key = { it.id }) { b ->
                                PilihanBentuk(b, tagDipilih.warna.warna, tagDipilih.bentuk == b) {
                                    tagDipilih = tagDipilih.copy(bentuk = b)
                                }
                            }
                        }

                        Spacer(Modifier.height(16.dp))
                        Text("Gradien", color = KyoraForeground, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(9.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(TEMA_TAG_DEV, key = { it.id }) { t ->
                                val terpilih = (tagDipilih.tema?.id ?: "klasik") == t.id
                                val bentukChip = RoundedCornerShape(12.dp)
                                Text(
                                    if (t.id == "klasik") "Otomatis" else t.nama,
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .clip(bentukChip)
                                        .background(isianTag(tagDipilih.warna.warna, t))
                                        .border(
                                            if (terpilih) 2.dp else 1.dp,
                                            if (terpilih) Color.White else Color.White.copy(alpha = 0.18f),
                                            bentukChip,
                                        )
                                        .clickable {
                                            tagDipilih = tagDipilih.copy(tema = t.takeIf { it.id != "klasik" })
                                        }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                )
                            }
                        }

                        // Gradien eksklusif — hanya Developer Utama yang melihat & memilih.
                        if (pemilik) {
                            Spacer(Modifier.height(12.dp))
                            Text(
                                "Gradien Developer Utama",
                                color = com.kyora.app.ui.theme.KyoraGold,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                            )
                            Spacer(Modifier.height(9.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(TEMA_TAG_DEV_UTAMA, key = { it.id }) { t ->
                                    val terpilih = tagDipilih.tema?.id == t.id
                                    val bentukChip = RoundedCornerShape(12.dp)
                                    Text(
                                        t.nama,
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .clip(bentukChip)
                                            .background(isianTag(tagDipilih.warna.warna, t))
                                            .border(
                                                if (terpilih) 2.dp else 1.dp,
                                                if (terpilih) com.kyora.app.ui.theme.KyoraGold
                                                else com.kyora.app.ui.theme.KyoraGold.copy(alpha = 0.4f),
                                                bentukChip,
                                            )
                                            .clickable {
                                                tagDipilih = tagDipilih.copy(tema = t)
                                            }
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(16.dp))
                        Text("Ikon", color = KyoraForeground, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(9.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            items(IKON_TAG_DEV, key = { it.id }) { i ->
                                PilihanIkon(i, tagDipilih.warna.warna, tagDipilih.ikon.id == i.id) {
                                    tagDipilih = tagDipilih.copy(ikon = i)
                                }
                            }
                        }

                        // Bingkai di sekeliling medali centang Developer — dua gaya terakhir
                        // (Aurora & Kaisar) khusus Developer Utama.
                        Spacer(Modifier.height(16.dp))
                        Text("Bingkai medali", color = KyoraForeground, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(9.dp))
                        val daftarBingkaiTag =
                            if (pemilik) BingkaiTagDev.entries
                            else BingkaiTagDev.entries.filter {
                                it != BingkaiTagDev.AURORA && it != BingkaiTagDev.KAISAR
                            }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            DevBadge(size = 26.dp, gaya = tagDipilih.kode)
                            Spacer(Modifier.width(12.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(daftarBingkaiTag, key = { it.id }) { b ->
                                    val terpilih = (tagDipilih.bingkai?.id ?: "bawaan") == b.id
                                    val bentukChip = RoundedCornerShape(12.dp)
                                    Text(
                                        b.nama,
                                        color = if (terpilih) KyoraForeground else KyoraMutedForeground,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .clip(bentukChip)
                                            .background(
                                                if (terpilih) KyoraPrimary.copy(alpha = 0.22f)
                                                else Color.White.copy(alpha = 0.05f)
                                            )
                                            .border(
                                                if (terpilih) 2.dp else 1.dp,
                                                if (terpilih) KyoraPrimary else Color.White.copy(alpha = 0.18f),
                                                bentukChip,
                                            )
                                            .clickable {
                                                tagDipilih = tagDipilih.copy(bingkai = b.takeIf { it != BingkaiTagDev.BAWAAN })
                                            }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                    )
                                }
                            }
                        }

                    }
                }
            }

            // Bingkai foto - khusus Developer & admin. Banyak bingkai bisa dipakai sekaligus.
            if (bolehAturTag) {
                item {
                    KartuBagian(KyoraIcons.Image, "Bingkai Foto", "Pilih satu gaya bingkai untuk foto profilmu.") {
                        // Pratinjau: foto sendiri dengan bingkai yang sedang dipilih.
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            UserAvatar(
                                user?.avatarUrl,
                                user?.displayName ?: "Kamu",
                                size = 96.dp,
                                frameStyle = bingkaiDipilih.ifBlank { null },
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                        val aktif = com.kyora.app.ui.components.bingkaiAvatarAktif(bingkaiDipilih)
                        // `null` = tanpa bingkai.
                        (listOf<GayaBingkaiAvatar?>(null) + GayaBingkaiAvatar.entries)
                            .chunked(4)
                            .forEach { baris ->
                                Row(
                                    Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    baris.forEach { b ->
                                        val terpilih = b == aktif
                                        val bentukKotak = RoundedCornerShape(16.dp)
                                        Column(
                                            Modifier
                                                .weight(1f)
                                                .clip(bentukKotak)
                                                .background(
                                                    if (terpilih) KyoraPrimary.copy(alpha = 0.22f)
                                                    else Color.White.copy(alpha = 0.05f)
                                                )
                                                .border(
                                                    if (terpilih) 2.dp else 1.dp,
                                                    if (terpilih) KyoraPrimary else Color.White.copy(alpha = 0.10f),
                                                    bentukKotak,
                                                )
                                                .clickable { bingkaiDipilih = b?.id.orEmpty() }
                                                .padding(vertical = 9.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
                                            Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                                                BingkaiAvatar(
                                                    frameStyle = b?.id,
                                                    size = 36.dp,
                                                    animasi = terpilih,
                                                ) {
                                                    Box(
                                                        Modifier
                                                            .size(36.dp)
                                                            .clip(CircleShape)
                                                            .background(KyoraForeground.copy(alpha = 0.16f)),
                                                    )
                                                }
                                            }
                                            Spacer(Modifier.height(5.dp))
                                            Text(
                                                b?.nama ?: "Tanpa",
                                                color = if (terpilih) KyoraForeground else KyoraMutedForeground,
                                                fontSize = 10.sp,
                                                fontWeight = if (terpilih) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                    repeat(4 - baris.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                    }
                }
            }

            }

            item {
                Column(Modifier.fillMaxWidth()) {
                    if (adaPerubahan) {
                        Text(
                            "Ada perubahan yang belum disimpan.",
                            color = KyoraPrimary,
                            fontSize = 10.5.sp,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                    }
                    pesan?.let {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            it,
                            color = if (galat) KyoraRose else KyoraMutedForeground,
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }

    if (sheetBanner) {
        KyoraSheet(onDismiss = { sheetBanner = false }) {
            SheetHeader(
                title = "Banner profil",
                subtitle = "Gambar, GIF, atau MP4 di bawah 10 MB",
                icon = KyoraIcons.Image,
            )
            AksiSheet(
                ikon = KyoraIcons.Image,
                judul = if (backgroundDipilih.isBlank()) "Unggah banner" else "Ganti banner",
                ket = "Pilih dari galeri",
            ) {
                sheetBanner = false
                pilihBackground.launch(arrayOf("image/*", "video/mp4"))
            }
            if (backgroundDipilih.isNotBlank()) {
                if (tipeDipilih != "image") {
                    AksiSheet(
                        ikon = KyoraIcons.Edit,
                        judul = "Atur ukuran & posisi",
                        ket = if (tipeDipilih == "video") "Video tanpa suara, berulang" else "GIF beranimasi",
                    ) {
                        sheetBanner = false
                        aturBackgroundUrl = backgroundDipilih
                        aturBackgroundType = tipeDipilih
                    }
                }
                AksiSheet(
                    ikon = KyoraIcons.Settings,
                    judul = "Efek blur",
                    ket = if (tipeDipilih == "video") "Tidak tersedia untuk video"
                    else if (blurDipilih) "Aktif — ketuk untuk mematikan" else "Mati — ketuk untuk mengaktifkan",
                ) {
                    if (tipeDipilih != "video") blurDipilih = !blurDipilih
                }
                AksiSheet(
                    ikon = KyoraIcons.DeleteSweep,
                    judul = "Hapus banner",
                    ket = "Kembali ke latar tema",
                    bahaya = true,
                ) {
                    sheetBanner = false
                    backgroundDipilih = ""
                    blurDipilih = false
                    tipeDipilih = "image"
                    skalaDipilih = 1f
                    geserXDipilih = 0f
                    geserYDipilih = 0f
                }
            }
        }
    }

    if (sheetFoto) {
        KyoraSheet(onDismiss = { sheetFoto = false }) {
            SheetHeader(
                title = "Foto profil",
                subtitle = "Unggah foto atau pilih ikon",
                icon = KyoraIcons.AccountCircle,
            )
            AksiSheet(
                ikon = KyoraIcons.Image,
                judul = "Unggah foto",
                ket = "Pilih dari galeri lalu atur posisinya",
            ) {
                sheetFoto = false
                pilihGambar.launch("image/*")
            }
            AksiSheet(
                ikon = KyoraIcons.AccountCircle,
                judul = "Pilih ikon profil",
                ket = "Gunakan ikon bawaan aplikasi",
            ) {
                sheetFoto = false
                editTab = 0
            }
            AksiSheet(
                ikon = KyoraIcons.DeleteSweep,
                judul = "Hapus foto",
                ket = "Kembali ke foto bawaan akun",
                bahaya = true,
            ) {
                sheetFoto = false
                hapusFoto()
            }
        }
    }

    // GIF/MP4: atur ukuran & posisi setelah terunggah.
    if (aturBackgroundUrl.isNotBlank()) {
        BackgroundAdjustScreen(
            url = aturBackgroundUrl,
            type = aturBackgroundType,
            skalaAwal = skalaDipilih,
            geserXAwal = geserXDipilih,
            geserYAwal = geserYDipilih,
            onBatal = {
                aturBackgroundUrl = ""
                aturBackgroundType = "image"
            },
            onSelesai = { skala, sx, sy ->
                backgroundDipilih = aturBackgroundUrl
                tipeDipilih = aturBackgroundType
                skalaDipilih = skala
                geserXDipilih = sx
                geserYDipilih = sy
                if (tipeDipilih == "video") blurDipilih = false
                aturBackgroundUrl = ""
                pesan = "Background diatur. Tekan Simpan untuk menerapkannya."
            },
        )
    }

    // Layar atur background (rasio 16:9/4:3/1:1, zoom + geser) — hanya untuk gambar statis.
    uriBackgroundCrop?.let { uri ->
        BackgroundCropScreen(
            sumber = uri,
            onBatal = { uriBackgroundCrop = null },
            onSelesai = { file ->
                uriBackgroundCrop = null
                scope.launch {
                    sibuk = true
                    galat = false
                    progres = 0f
                    pesan = "Mengunggah background…"
                    ImageUpload.uploadFile(file) { progres = it }
                        .onSuccess { url ->
                            backgroundDipilih = url
                            tipeDipilih = "image"
                            skalaDipilih = 1f
                            geserXDipilih = 0f
                            geserYDipilih = 0f
                            pesan = "Background dipilih. Tekan Simpan untuk menerapkannya."
                        }
                        .onFailure {
                            galat = true
                            pesan = it.message ?: "Unggahan background gagal"
                        }
                    sibuk = false
                }
            },
        )
    }

    // Layar atur foto penuh (zoom + posisi + ceklis) — muncul setelah memilih foto dari galeri.
    uriAturFoto?.let { uri ->
        AvatarCropScreen(
            sumber = uri,
            onBatal = { uriAturFoto = null },
            onSelesai = { file ->
                uriAturFoto = null
                unggahHasilPotong(file)
            },
        )
    }
}


/** Tombol opsi banner (atur/blur) — lebar, tidak berdesakan seperti pil kecil. */
@Composable
private fun BannerOption(
    label: String,
    ikon: androidx.compose.ui.graphics.vector.ImageVector,
    aktif: Boolean,
    modifier: Modifier = Modifier,
    terpilih: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        modifier
            .clip(RoundedCornerShape(13.dp))
            .background(
                if (terpilih) KyoraPrimary.copy(alpha = 0.18f)
                else Color.White.copy(alpha = 0.06f)
            )
            .border(
                1.dp,
                if (terpilih) KyoraPrimary.copy(alpha = 0.55f) else KyoraBorder.copy(alpha = 0.55f),
                RoundedCornerShape(13.dp),
            )
            .clickable(enabled = aktif) { onClick() }
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            ikon, null,
            tint = if (!aktif) KyoraMutedForeground.copy(alpha = 0.4f)
            else if (terpilih) KyoraPrimary else KyoraMutedForeground,
            modifier = Modifier.size(13.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            label,
            color = if (!aktif) KyoraMutedForeground.copy(alpha = 0.4f)
            else if (terpilih) KyoraPrimary else KyoraForeground,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

/** Satu baris aksi di popup banner/foto. */
@Composable
private fun AksiSheet(
    ikon: androidx.compose.ui.graphics.vector.ImageVector,
    judul: String,
    ket: String,
    bahaya: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (bahaya) KyoraRose.copy(alpha = 0.09f) else com.kyora.app.ui.theme.KyoraSecondary)
            .border(
                1.dp,
                if (bahaya) KyoraRose.copy(alpha = 0.35f) else KyoraBorder.copy(alpha = 0.45f),
                RoundedCornerShape(16.dp),
            )
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    if (bahaya) KyoraRose.copy(alpha = 0.16f) else KyoraPrimary.copy(alpha = 0.14f)
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                ikon, null,
                tint = if (bahaya) KyoraRose else KyoraPrimary,
                modifier = Modifier.size(17.dp),
            )
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(
                judul,
                color = if (bahaya) KyoraRose else KyoraForeground,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(ket, color = KyoraMutedForeground, fontSize = 10.sp, maxLines = 2)
        }
        Icon(
            KyoraIcons.ChevronRight, null,
            tint = KyoraMutedForeground.copy(alpha = 0.7f),
            modifier = Modifier.size(16.dp),
        )
    }
}

/** Tab navigasi Edit Profil: pisahkan foto/banner dari identitas & tag. */
@Composable
private fun EditProfilTabs(pilihan: Int, onPilih: (Int) -> Unit) {
    val label = listOf("Foto & Ikon", "Identitas & Tag")
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(KyoraCard)
            .border(1.dp, KyoraBorder.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
            .padding(5.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        label.forEachIndexed { i, teks ->
            val aktif = i == pilihan
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .then(
                        if (aktif) Modifier.background(com.kyora.app.ui.theme.KyoraPrimaryBrush)
                        else Modifier
                    )
                    .clickable { onPilih(i) }
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    teks,
                    color = if (aktif) Color.White else KyoraMutedForeground,
                    fontSize = 12.sp,
                    fontWeight = if (aktif) FontWeight.Bold else FontWeight.Medium,
                )
            }
        }
    }
}

/** Tombol aksi foto: [utama] terisi gradien, selain itu bergaris merah. */
@Composable
private fun TombolFoto(
    label: String,
    ikon: androidx.compose.ui.graphics.vector.ImageVector,
    utama: Boolean,
    aktif: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val bentuk = RoundedCornerShape(16.dp)
    val warna = if (utama) Color.White else KyoraRose
    Row(
        modifier
            .clip(bentuk)
            .then(
                if (utama) Modifier.background(com.kyora.app.ui.theme.KyoraPrimaryBrush)
                else Modifier
                    .background(KyoraRose.copy(alpha = 0.10f))
                    .border(1.dp, KyoraRose.copy(alpha = 0.40f), bentuk)
            )
            .clickable(enabled = aktif, onClick = onClick)
            .padding(vertical = 13.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(ikon, contentDescription = null, tint = warna, modifier = Modifier.size(17.dp))
        Spacer(Modifier.width(7.dp))
        Text(label, color = warna, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
    }
}

/** Satu bulatan warna pada deretan pilihan warna tag. */
@Composable
private fun PilihanWarna(
    warna: WarnaTagDev,
    terpilih: Boolean,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(if (terpilih) warna.warna.copy(alpha = 0.22f) else Color.Transparent)
            .border(
                width = if (terpilih) 2.dp else 1.dp,
                color = if (terpilih) warna.warna.copy(alpha = 0.9f) else com.kyora.app.ui.theme.KacaGaris,
                shape = CircleShape,
            )
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(16.dp)
                .clip(CircleShape)
                .background(warna.warna.copy(alpha = 0.85f)),
        )
    }
}

/** Pratinjau satu bentuk ujung, digambar persis seperti pitanya nanti. */
@Composable
private fun PilihanBentuk(
    bentuk: BentukTagDev,
    warna: Color,
    terpilih: Boolean,
    onClick: () -> Unit,
) {
    val bentukTag = remember(bentuk) { BentukTag(bentuk) }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable { onClick() },
    ) {
        Box(
            Modifier
                .size(width = 54.dp, height = 24.dp)
                .clip(bentukTag)
                .background(isianTag(warna))
                .border(1.dp, if (terpilih) warna.copy(alpha = 0.85f) else tepiTag(warna), bentukTag),
        )
        Spacer(Modifier.height(5.dp))
        Text(
            bentuk.nama,
            color = if (terpilih) KyoraForeground else KyoraMutedForeground,
            fontSize = 9.5.sp,
            fontWeight = if (terpilih) FontWeight.Bold else FontWeight.Medium,
        )
    }
}

/** Satu pilihan ikon tag. "Tanpa ikon" digambar sebagai tanda pisah. */
@Composable
private fun PilihanIkon(
    ikon: IkonTagDev,
    warna: Color,
    terpilih: Boolean,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(if (terpilih) warna.copy(alpha = 0.22f) else KyoraBorder.copy(alpha = 0.22f))
            .border(
                width = if (terpilih) 1.5.dp else 1.dp,
                color = if (terpilih) warna.copy(alpha = 0.85f) else com.kyora.app.ui.theme.KacaGaris,
                shape = RoundedCornerShape(11.dp),
            )
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        val vektor = ikon.ikon
        if (vektor == null) {
            Text(
                "—",
                color = if (terpilih) KyoraForeground else KyoraMutedForeground,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            )
        } else {
            Icon(
                imageVector = vektor,
                contentDescription = ikon.nama,
                tint = if (terpilih) warnaTeksTag(warna) else KyoraMutedForeground,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/** Satu pilihan ikon pada deretan horizontal. */
@Composable
private fun IkonPilihan(
    ikon: AvatarIcon,
    terpilih: Boolean,
    aktif: Boolean,
    onClick: () -> Unit,
) {
    Box(Modifier.size(58.dp)) {
        Box(
            Modifier
                .size(58.dp)
                .clip(CircleShape)
                .background(KyoraBorder.copy(alpha = 0.4f))
                .border(
                    if (terpilih) 2.5.dp else 1.dp,
                    if (terpilih) KyoraPrimary else com.kyora.app.ui.theme.KacaGaris,
                    CircleShape,
                )
                .clickable(enabled = aktif) { onClick() },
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
                    .background(com.kyora.app.ui.theme.KyoraPrimaryBrush)
                    .border(2.dp, KyoraCard, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(KyoraIcons.CheckCircle, contentDescription = "Dipilih", tint = Color.White, modifier = Modifier.size(12.dp))
            }
        }
    }
}

/** Sisa waktu ganti nama dalam menit (dibulatkan ke atas, minimal 1). */
private fun menitTersisa(ms: Long): Long = ((ms + 59_999L) / 60_000L).coerceAtLeast(1L)
