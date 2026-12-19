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
import com.kyora.app.ui.components.Button
import androidx.compose.material3.ButtonDefaults
import com.kyora.app.ui.components.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import kotlinx.coroutines.Job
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
    onOpenPremium: () -> Unit = {},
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
    // Jeda 24 jam per field juga dicatat di perangkat (per akun) supaya tombolnya bisa
    // dinonaktifkan sebelum server menolak. Server tetap penjaga terakhir (429).
    var sisaGantiFoto by remember(user?.id) { mutableStateOf(repo.sisaJedaGanti("foto")) }
    var sisaGantiBanner by remember(user?.id) { mutableStateOf(repo.sisaJedaGanti("background")) }
    LaunchedEffect(user?.id, sisaGantiFoto, sisaGantiBanner) {
        while (sisaGantiFoto > 0L || sisaGantiBanner > 0L) {
            kotlinx.coroutines.delay(15_000)
            sisaGantiFoto = repo.sisaJedaGanti("foto")
            sisaGantiBanner = repo.sisaJedaGanti("background")
        }
    }
    val fotoTerkunci = sisaGantiFoto > 0L
    val bannerTerkunci = sisaGantiBanner > 0L

    // Popup pemberitahuan jeda ganti 24 jam / aturan Premium: (judul, isi, tawarkan Premium).
    var infoJeda by remember { mutableStateOf<Triple<String, String, Boolean>?>(null) }

    // Tag Developer - hanya pemilik asli. Perubahannya ikut ditahan seperti foto/nama: baru
    // dikirim ke server saat Simpan ditekan.
    val pemilik = com.kyora.app.data.AccountConfig.isOwner(user?.email)
    // Kartu gaya tag: Developer (pemilik) DAN admin — keduanya boleh mengatur gaya pitanya.
    val adalahDev = pemilik || user?.isDeveloper == true ||
        user?.tag.orEmpty().trim().equals("developer", ignoreCase = true)
    val bolehAturTag = adalahDev || user?.role == com.kyora.app.data.UserRole.ADMIN
    // Premium aktif: boleh merakit badge & warna centang sendiri (tanpa bingkai/panel admin).
    val premiumAktif = (user?.premiumUntil ?: 0L) > System.currentTimeMillis()
    // Warna centang custom hanya untuk Developer & Moderator; Premium selalu centang biru.
    val bolehAturBadge = bolehAturTag
    // Developer menyimpan gayanya di devTagStyle; Admin di adminTagStyle (terpisah).
    val kodeAwalTag = if (adalahDev) user?.devTagStyle else user?.adminTagStyle?.ifBlank { null } ?: "azure.kapsul.perisai"
    var tagTersimpan by remember(user?.id) { mutableStateOf(gayaTagDev(kodeAwalTag).kode) }
    var tagDipilih by remember(user?.id) { mutableStateOf(gayaTagDev(kodeAwalTag)) }
    // Developer/Admin yang juga membeli Premium: badge PREMIUM-nya punya gaya sendiri (terpisah dari
    // badge peran). Di kartu "Gaya Badge" keduanya dipilih lewat tombol panah di preview.
    // Premium tidak punya badge lagi (hanya centang), jadi tidak ada halaman badge Premium.
    val punyaBadgePremium = false
    // Premium biasa (bukan Developer/Admin): hanya mengatur warna centang di samping nama.
    val soloCentang = !bolehAturTag
    val kodeAwalPremium = user?.premiumTagStyle?.ifBlank { null } ?: "amber.kapsul.none"
    var premiumTersimpan by remember(user?.id) { mutableStateOf(gayaTagDev(kodeAwalPremium).kode) }
    var premiumDipilih by remember(user?.id) { mutableStateOf(gayaTagDev(kodeAwalPremium)) }
    var halamanBadge by remember(user?.id) { mutableStateOf(0) } // 0 = badge peran, 1 = badge Premium
    // Bingkai foto — khusus Developer & admin. Banyak bingkai bisa dipakai sekaligus.
    var bingkaiTersimpan by remember(user?.id) { mutableStateOf(user?.avatarFrame.orEmpty()) }
    var bingkaiDipilih by remember(user?.id) { mutableStateOf(user?.avatarFrame.orEmpty()) }

    // Background profil — KHUSUS Premium/admin/Developer. Akun biasa melihat ikon gembok dan
    // ketukannya membuka layar Premium; server juga menolak (403) bila dilewati.
    val bolehBackground = repo.punyaAksesPremium()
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

    /**
     * Bingkai & paket lencana (title) berlaku **seketika**: begitu dipilih, langsung dikirim ke
     * server — tidak menunggu tombol Simpan. Pekerjaan terakhir disimpan di sini supaya ketukan
     * beruntun hanya menjalankan satu permintaan terakhir (yang paling baru dipilih).
     */
    var pekerjaanLencana by remember { mutableStateOf<Job?>(null) }

    /** Jalankan satu perubahan lencana; [sukses] dipanggil setelah server menerima. */
    fun terapkanLencana(
        kerja: suspend () -> Result<Unit>,
        sukses: () -> Unit,
        gagal: () -> Unit,
    ) {
        pekerjaanLencana?.cancel()
        pekerjaanLencana = scope.launch {
            galat = false
            pesan = "Menerapkan…"
            val hasil = kerja()
            if (hasil.isSuccess) {
                sukses()
                pesan = "Langsung diterapkan."
            } else {
                gagal()
                galat = true
                pesan = hasil.exceptionOrNull()?.message ?: "Gagal menerapkan"
            }
        }
    }

    fun pakaiBingkai(kode: String) {
        bingkaiDipilih = kode
        if (kode == bingkaiTersimpan) return
        terapkanLencana(
            kerja = { repo.simpanBingkaiFoto(kode) },
            sukses = { bingkaiTersimpan = kode },
            gagal = { bingkaiDipilih = bingkaiTersimpan },
        )
    }

    fun pakaiTag(gaya: com.kyora.app.ui.components.GayaTagDev) {
        val kode = gaya.kode
        tagDipilih = gaya
        if (kode == tagTersimpan) return
        terapkanLencana(
            kerja = { repo.simpanGayaTagDev(kode, adalahDev) },
            sukses = { tagTersimpan = kode },
            gagal = { tagDipilih = gayaTagDev(tagTersimpan) },
        )
    }

    fun pakaiPremium(gaya: com.kyora.app.ui.components.GayaTagDev) {
        val kode = gaya.kode
        premiumDipilih = gaya
        if (kode == premiumTersimpan) return
        terapkanLencana(
            kerja = { repo.simpanGayaPremium(kode) },
            sukses = { premiumTersimpan = kode },
            gagal = { premiumDipilih = gayaTagDev(premiumTersimpan) },
        )
    }

    // Bingkai & paket lencana TIDAK ikut di sini: keduanya tersimpan begitu dipilih (lihat
    // pakaiBingkai/pakaiTag), jadi tidak pernah ada perubahan lencana yang tertinggal.
    val adaPerubahan = avatarDipilih != avatarTersimpan ||
        (namaBaru.trim().isNotEmpty() && namaBaru.trim() != namaTersimpan) ||
        backgroundDipilih != backgroundTersimpan || blurDipilih != blurTersimpan ||
        tipeDipilih != tipeTersimpan || skalaDipilih != skalaTersimpan ||
        geserXDipilih != geserXTersimpan || geserYDipilih != geserYTersimpan
    val bolehSimpan = adaPerubahan && !sibuk && namaBaru.trim().isNotEmpty()

    // Foto yang baru dipilih dan sedang menunggu penyesuaian di layar atur foto (full screen).
    var uriAturFoto by remember { mutableStateOf<Uri?>(null) }

    // Daftar URL media server yang diunggah di sesi edit ini namun belum disimpan ke profil.
    // Bila pengguna mengganti lagi sebelum Simpan, membatalkan, atau keluar tanpa menyimpan,
    // berkas draf yang tidak jadi dipakai otomatis langsung dihapus dari server.
    val drafMedia = remember { mutableListOf<String>() }
    // Media yang sudah diatur (potong/geser) tetapi BELUM diunggah. Kuncinya alamat berkas lokal
    // yang dipakai sebagai pratinjau (avatarDipilih / backgroundDipilih). Unggahan ke server baru
    // terjadi saat Simpan ditekan, jadi membatalkan atau mengganti pilihan tidak menyentuh server.
    val tertunda = remember { mutableMapOf<String, MediaTertunda>() }
    fun lupakanTertunda(kunci: String?) {
        val t = tertunda.remove(kunci ?: return) ?: return
        runCatching { t.berkas.delete() }
    }
    fun bersihkanTertunda() {
        tertunda.values.forEach { runCatching { it.berkas.delete() } }
        tertunda.clear()
    }
    fun buangDraf(url: String?) {
        lupakanTertunda(url)
        val id = ImageUpload.ekstrakMediaId(url) ?: return
        val cocok = drafMedia.filter { ImageUpload.ekstrakMediaId(it) == id }
        if (cocok.isNotEmpty()) {
            drafMedia.removeAll(cocok)
            ImageUpload.hapusDiLatar(repo.cloud, url)
        }
    }
    fun gantiDraf(urlLama: String?, urlBaru: String) {
        if (urlLama != urlBaru) lupakanTertunda(urlLama)
        if (ImageUpload.ekstrakMediaId(urlLama) != ImageUpload.ekstrakMediaId(urlBaru)) {
            buangDraf(urlLama)
        }
        if (ImageUpload.isMediaServer(urlBaru) && drafMedia.none { ImageUpload.ekstrakMediaId(it) == ImageUpload.ekstrakMediaId(urlBaru) }) {
            drafMedia.add(urlBaru)
        }
    }
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose {
            bersihkanTertunda()
            if (drafMedia.isNotEmpty()) {
                ImageUpload.hapusSemuaDiLatar(repo.cloud, drafMedia.toList())
                drafMedia.clear()
            }
        }
    }

    val pilihGambar = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val gif = context.contentResolver.getType(uri).orEmpty().lowercase() == "image/gif" ||
            ImageUpload.displayName(context, uri).lowercase().endsWith(".gif")
        if (gif) {
            // GIF (termasuk GIF dari Google) khusus Premium; diunggah apa adanya supaya tetap bergerak.
            if (!repo.punyaAksesPremium()) {
                infoJeda = Triple(
                    "Khusus Premium",
                    "Foto profil GIF hanya untuk pengguna Premium. Buka Premium untuk memasang GIF sebagai foto profilmu.",
                    true,
                )
                return@rememberLauncherForActivityResult
            }
            if (ImageUpload.sizeOf(context, uri) >= ImageUpload.MAKS_BACKGROUND_BYTE) {
                galat = true
                pesan = "Ukuran GIF harus di bawah 10 MB."
                return@rememberLauncherForActivityResult
            }
            scope.launch {
                galat = false
                ImageUpload.salinKeCache(context, uri, "gif", ImageUpload.MAKS_BACKGROUND_BYTE, "Ukuran GIF harus di bawah 10 MB.")
                    .onSuccess { berkas ->
                        val kunci = android.net.Uri.fromFile(berkas).toString()
                        buangDraf(avatarDipilih)
                        tertunda[kunci] = MediaTertunda(berkas, "avatar")
                        avatarDipilih = kunci
                        pesan = "GIF dipilih. Tekan Simpan untuk mengunggah dan menerapkannya."
                    }
                    .onFailure {
                        galat = true
                        pesan = it.message ?: "GIF tidak bisa dibaca"
                    }
            }
            return@rememberLauncherForActivityResult
        }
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
            galat = false
            val ekstensi = if (jenis == "video") "mp4" else "gif"
            ImageUpload.salinKeCache(
                context, uri, ekstensi, ImageUpload.MAKS_BACKGROUND_BYTE,
                "Ukuran background harus di bawah 10 MB.",
            )
                .onSuccess { berkas ->
                    val kunci = android.net.Uri.fromFile(berkas).toString()
                    tertunda[kunci] = MediaTertunda(berkas, "background")
                    // Atur ukuran/posisi dulu (masih di perangkat); unggah baru saat Simpan.
                    aturBackgroundUrl = kunci
                    aturBackgroundType = jenis
                    pesan = if (jenis == "video") "Video dipilih. Atur ukuran & posisinya dulu."
                    else "GIF dipilih. Atur ukuran & posisinya dulu."
                }
                .onFailure {
                    galat = true
                    pesan = it.message ?: "Background tidak bisa dibaca"
                }
        }
    }

    // Setelah ceklis di layar atur foto: hasil potongan hanya dipakai sebagai pratinjau lokal.
    // Unggahan ke server Kyora (`POST /media`) baru dilakukan saat Simpan ditekan.
    fun pilihHasilPotong(file: java.io.File) {
        val kunci = android.net.Uri.fromFile(file).toString()
        buangDraf(avatarDipilih)
        tertunda[kunci] = MediaTertunda(file, "avatar")
        avatarDipilih = kunci
        galat = false
        pesan = "Foto dipilih. Tekan Simpan untuk mengunggah dan menerapkannya."
    }

    fun simpan(setelah: () -> Unit = {}) {
        if (!bolehSimpan) return
        scope.launch {
            sibuk = true
            galat = false
            pesan = "Menyimpan…"
            var gagalPesan: String? = null
            val fotoDiganti = avatarDipilih != avatarTersimpan && !avatarDipilih.isNullOrBlank()
            val bannerDiganti = backgroundDipilih != backgroundTersimpan

            // Unggah dulu media yang tadi hanya diatur di perangkat (foto profil / banner).
            var avatarKirim = avatarDipilih
            var backgroundKirim = backgroundDipilih
            avatarKirim?.let { tertunda[it] }?.let { t ->
                progres = 0f
                pesan = "Mengunggah foto…"
                ImageUpload.uploadMediaBerkas(t.berkas, t.kategori, repo.cloud) { progres = it }
                    .onSuccess { url -> drafMedia.add(url); avatarKirim = url }
                    .onFailure { gagalPesan = it.message ?: "Unggahan foto gagal" }
            }
            if (gagalPesan == null) {
                backgroundKirim.takeIf { it.isNotBlank() }?.let { tertunda[it] }?.let { t ->
                    progres = 0f
                    pesan = "Mengunggah banner…"
                    ImageUpload.uploadMediaBerkas(t.berkas, t.kategori, repo.cloud) { progres = it }
                        .onSuccess { url -> drafMedia.add(url); backgroundKirim = url }
                        .onFailure { gagalPesan = it.message ?: "Unggahan banner gagal" }
                }
            }
            if (gagalPesan != null) {
                // Unggahan gagal: pilihan tetap ada di perangkat supaya bisa dicoba lagi.
                if (drafMedia.isNotEmpty()) {
                    ImageUpload.hapusSemuaDiLatar(repo.cloud, drafMedia.toList())
                    drafMedia.clear()
                }
                galat = true
                pesan = gagalPesan
                sibuk = false
                return@launch
            }

            // Foto lebih dulu, baru nama — supaya pesan galat menunjuk bagian yang salah.
            if (avatarKirim != avatarTersimpan && !avatarKirim.isNullOrBlank()) {
                repo.gantiAvatar(avatarKirim!!)
                    .onFailure { gagalPesan = it.message ?: "Gagal menyimpan foto" }
            }
            if (gagalPesan == null && namaBaru.trim() != namaTersimpan && namaBaru.trim().isNotEmpty()) {
                repo.updateUsername(namaBaru.trim())
                    .onFailure { gagalPesan = it.message ?: "Gagal menyimpan nama" }
            }
            if (gagalPesan == null && bolehAturBadge && tagDipilih.kode != tagTersimpan) {
                repo.simpanGayaTagDev(tagDipilih.kode, adalahDev)
                    .onFailure { gagalPesan = it.message ?: "Gagal menyimpan tag" }
            }
            if (gagalPesan == null && punyaBadgePremium && premiumDipilih.kode != premiumTersimpan) {
                repo.simpanGayaPremium(premiumDipilih.kode)
                    .onFailure { gagalPesan = it.message ?: "Gagal menyimpan badge Premium" }
            }
            if (gagalPesan == null && (pemilik || user?.role == com.kyora.app.data.UserRole.ADMIN) &&
                bingkaiDipilih != bingkaiTersimpan
            ) {
                repo.simpanBingkaiFoto(bingkaiDipilih)
                    .onFailure { gagalPesan = it.message ?: "Gagal menyimpan bingkai" }
            }
            if (gagalPesan == null && (backgroundKirim != backgroundTersimpan ||
                    blurDipilih != blurTersimpan || tipeDipilih != tipeTersimpan ||
                    skalaDipilih != skalaTersimpan || geserXDipilih != geserXTersimpan ||
                    geserYDipilih != geserYTersimpan)
            ) {
                repo.simpanBackground(
                    url = backgroundKirim,
                    blur = blurDipilih,
                    type = tipeDipilih,
                    scale = skalaDipilih,
                    shiftX = geserXDipilih,
                    shiftY = geserYDipilih,
                ).onFailure { gagalPesan = it.message ?: "Gagal menyimpan background" }
            }

            val terbaru = repo.currentUser
            // Media yang sudah resmi tersimpan dilepas dari daftar draf; draf sisa yang gagal/tak dipakai dihapus.
            val idTersimpan = setOfNotNull(
                ImageUpload.ekstrakMediaId(terbaru?.avatarUrl),
                ImageUpload.ekstrakMediaId(terbaru?.backgroundUrl),
            )
            val sisaDraf = drafMedia.filter { ImageUpload.ekstrakMediaId(it) !in idTersimpan }
            drafMedia.clear()
            if (sisaDraf.isNotEmpty()) ImageUpload.hapusSemuaDiLatar(repo.cloud, sisaDraf)

            // Pilihan lokal sudah diunggah (atau dibatalkan): berkas sementara tidak diperlukan lagi.
            bersihkanTertunda()
            avatarTersimpan = terbaru?.avatarUrl
            avatarDipilih = avatarTersimpan
            namaTersimpan = terbaru?.displayName.orEmpty()
            namaBaru = namaTersimpan
            val kodeTerbaru = if (adalahDev) terbaru?.devTagStyle
            else terbaru?.adminTagStyle?.ifBlank { null } ?: "azure.kapsul.perisai"
            tagTersimpan = gayaTagDev(kodeTerbaru).kode
            tagDipilih = gayaTagDev(kodeTerbaru)
            val kodePremiumTerbaru = terbaru?.premiumTagStyle?.ifBlank { null } ?: "amber.kapsul.none"
            premiumTersimpan = gayaTagDev(kodePremiumTerbaru).kode
            premiumDipilih = gayaTagDev(kodePremiumTerbaru)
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

            // Segarkan sisa jeda supaya tombol foto/banner langsung terkunci & hitung mundur jalan.
            sisaGantiFoto = repo.sisaJedaGanti("foto")
            sisaGantiBanner = repo.sisaJedaGanti("background")

            if (gagalPesan == null) {
                galat = false
                pesan = "Perubahan disimpan."
                // Foto/banner yang baru diganti langsung kena jeda 24 jam — beri tahu lewat popup.
                val terkunciBaru = buildList {
                    if (fotoDiganti && sisaGantiFoto > 0L) {
                        add("Foto profil bisa diganti lagi dalam ${teksSisaProfil(sisaGantiFoto)}.")
                    }
                    if (bannerDiganti && sisaGantiBanner > 0L) {
                        add("Banner bisa diganti lagi dalam ${teksSisaProfil(sisaGantiBanner)}.")
                    }
                }
                if (terkunciBaru.isNotEmpty()) {
                    infoJeda = Triple(
                        "Perubahan disimpan",
                        terkunciBaru.joinToString("\n") + "\n\nFoto profil dan banner hanya bisa diganti 1× per 24 jam.",
                        false,
                    )
                }
            } else {
                galat = true
                pesan = gagalPesan
                // Ditolak karena jeda 24 jam atau karena khusus Premium: jelaskan lewat popup.
                val g = gagalPesan.orEmpty()
                if (g.contains("24 jam")) {
                    infoJeda = Triple("Belum bisa diganti", g, false)
                } else if (g.contains("khusus Premium")) {
                    infoJeda = Triple("Khusus Premium", g, true)
                }
            }
            sibuk = false
            if (gagalPesan == null) setelah()
        }
    }

    // Keluar dari Edit Profil: bila ada perubahan yang belum disimpan, tanya dulu.
    var tanyaKeluar by remember { mutableStateOf(false) }
    val coba_keluar: () -> Unit = {
        if (adaPerubahan && !sibuk) tanyaKeluar = true else onBack()
    }
    androidx.activity.compose.BackHandler(enabled = adaPerubahan && !sibuk) { tanyaKeluar = true }
    if (tanyaKeluar) {
        // Sama seperti popup "Keluar dari akun?": judul terang, isi redup, dua tombol saja.
        // Ketuk di luar popup = tetap mengedit.
        com.kyora.app.ui.components.KyoraAlertDialog(
            onDismissRequest = { tanyaKeluar = false },
            title = { Text("Simpan perubahan?") },
            text = {
                Text("Pilih Simpan untuk menyimpan perubahanmu, atau Batal untuk membuangnya.")
            },
            confirmButton = {
                TextButton(onClick = {
                    tanyaKeluar = false
                    simpan(setelah = onBack)
                }) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = {
                    tanyaKeluar = false
                    onBack()
                }) { Text("Batal") }
            },
        )
    }

    infoJeda?.let { (judul, isi, tawarPremium) ->
        com.kyora.app.ui.components.KyoraAlertDialog(
            onDismissRequest = { infoJeda = null },
            title = { Text(judul) },
            text = { Text(isi) },
            dismissButton = if (tawarPremium) {
                { TextButton(onClick = { infoJeda = null }) { Text("Tutup") } }
            } else null,
            confirmButton = {
                TextButton(onClick = {
                    infoJeda = null
                    if (tawarPremium) onOpenPremium()
                }) { Text(if (tawarPremium) "Buka Premium" else "Mengerti") }
            },
        )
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
        buangDraf(avatarDipilih)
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
            onBack = coba_keluar,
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
                        .padding(bottom = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Sampul = banner profil. Foto profil menindih tepi bawahnya, dan tombol
                    // ganti banner ada langsung di sini (bukan di kartu terpisah).
                    Box(Modifier.fillMaxWidth().height(160.dp)) {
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
                                if (bolehBackground) "Belum ada banner" else "Background profil khusus Premium",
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
                                .clickable(enabled = !sibuk) {
                                    when {
                                        !bolehBackground -> infoJeda = Triple(
                                            "Khusus Premium",
                                            "Background profil hanya untuk pengguna Premium. Buka Premium untuk memasang banner gambar, GIF, atau video di profilmu.",
                                            true,
                                        )
                                        bannerTerkunci -> infoJeda = Triple(
                                            "Banner belum bisa diganti",
                                            "Banner profil baru saja diganti. Kamu bisa menggantinya lagi dalam ${teksSisaProfil(sisaGantiBanner)}.\n\nBanner hanya bisa diganti 1× per 24 jam.",
                                            false,
                                        )
                                        else -> sheetBanner = true
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                when {
                                    !bolehBackground -> KyoraIcons.Lock
                                    backgroundDipilih.isBlank() -> KyoraIcons.Image
                                    else -> KyoraIcons.Edit
                                },
                                contentDescription = if (bolehBackground) "Banner" else "Banner khusus Premium",
                                tint = if (bolehBackground) Color.White else com.kyora.app.ui.theme.KyoraGold,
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
                                    .clickable(enabled = !sibuk) {
                                        if (fotoTerkunci) {
                                            infoJeda = Triple(
                                                "Foto belum bisa diganti",
                                                "Foto profil baru saja diganti. Kamu bisa menggantinya lagi dalam ${teksSisaProfil(sisaGantiFoto)}.\n\nFoto profil hanya bisa diganti 1× per 24 jam.",
                                                false,
                                            )
                                        } else sheetFoto = true
                                    },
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
                    if (fotoTerkunci || (bannerTerkunci && bolehBackground)) {
                        Spacer(Modifier.height(8.dp))
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            if (fotoTerkunci) {
                                Text(
                                    "Foto bisa diganti lagi dalam ${teksSisaProfil(sisaGantiFoto)}",
                                    color = KyoraMutedForeground,
                                    fontSize = 10.sp,
                                    textAlign = TextAlign.Center,
                                )
                            }
                            if (bannerTerkunci && bolehBackground) {
                                Text(
                                    "Banner bisa diganti lagi dalam ${teksSisaProfil(sisaGantiBanner)}",
                                    color = KyoraMutedForeground,
                                    fontSize = 10.sp,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                    if (!user?.publicId.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
                        Row(
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .background(com.kyora.app.ui.theme.KyoraSecondary)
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

            // Semua bagian tersusun berderet ke bawah dalam satu halaman (tanpa tab):
            // Pilihan ikon → Nama tampilan → Gaya Badge → Bingkai Foto.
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
                                        buangDraf(avatarDipilih)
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

            item {
                KartuBagian(
                    KyoraIcons.Edit,
                    "Nama tampilan",
                    when {
                        pemilik -> "Developer utama bebas jeda ganti, maksimal $MAKS_NAMA karakter."
                        sisaGantiNama > 0L -> "Bisa diubah lagi dalam ${teksSisaProfil(sisaGantiNama)}."
                        else -> "Sekali per 24 jam, maksimal $MAKS_NAMA karakter."
                    },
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
                            "Nama sedang dalam jeda 24 jam. Foto dan banner punya jeda sendiri.",
                            color = KyoraMutedForeground,
                            fontSize = 10.sp,
                        )
                    }
                }
            }

            // Pengaturan badge: rakit sendiri (warna, bentuk, centang), lihat preview, lalu Simpan.
            // Developer/Admin yang juga Premium punya DUA badge: peran + PREMIUM. Di preview ada tombol
            // panah (next/prev) untuk berpindah dan mengatur gaya masing-masing secara terpisah.
            if (bolehAturBadge) {
                item {
                    KartuBagian(
                        KyoraIcons.Verified,
                        if (soloCentang) "Centang Premium" else "Gaya Badge",
                        if (soloCentang) {
                            "Pilih warna centang di samping namamu. Cek preview, lalu tekan Simpan."
                        } else if (punyaBadgePremium) {
                            "Atur badge peran dan badge Premium. Pakai tombol panah di preview untuk berpindah, lalu tekan Simpan."
                        } else {
                            "Atur warna, bentuk, dan centang. Cek preview, lalu tekan Simpan Badge."
                        },
                    ) {
                        val halaman = if (punyaBadgePremium) halamanBadge else 0
                        val untukPremium = halaman == 1
                        val gayaAktif = if (untukPremium) premiumDipilih else tagDipilih
                        val kodeTersimpanAktif = if (untukPremium) premiumTersimpan else tagTersimpan
                        fun ubahGayaAktif(g: com.kyora.app.ui.components.GayaTagDev) {
                            if (untukPremium) premiumDipilih = g else tagDipilih = g
                        }
                        val labelPeran = if (adalahDev) "Developer" else "Admin"
                        val teksBadge = if (untukPremium) {
                            com.kyora.app.ui.components.TAG_PREMIUM
                        } else {
                            (user?.tag ?: "").ifBlank { if (adalahDev) "DEVELOPER" else "ADMIN" }.uppercase()
                        }
                        // Centang di samping nama mengikuti badge peran, jadi tidak ikut diatur di badge Premium.
                        val warnaCek = if (untukPremium) null
                        else com.kyora.app.ui.components.warnaCentangDariGaya(tagDipilih.kode)

                        // ── Preview: badge + tombol panah untuk berpindah (bila punya dua badge) ──
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(com.kyora.app.ui.theme.KyoraSecondary)
                                .padding(vertical = 18.dp, horizontal = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                                    if (punyaBadgePremium && untukPremium) {
                                        Box(
                                            Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .clickable { halamanBadge = 0 },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                KyoraIcons.ChevronRight,
                                                contentDescription = "Ke badge $labelPeran",
                                                tint = KyoraForeground,
                                                modifier = Modifier.size(22.dp).rotate(180f),
                                            )
                                        }
                                    }
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (soloCentang) {
                                            Text(
                                                user?.displayName ?: "Kamu",
                                                color = KyoraForeground,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        } else {
                                            TagDevBanner(style = gayaAktif, teks = teksBadge, fontSize = 11f, megah = false)
                                        }
                                        if (warnaCek != null) {
                                            Spacer(Modifier.width(8.dp))
                                            Icon(KyoraIcons.Verified, contentDescription = null, tint = warnaCek, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    if (punyaBadgePremium) {
                                        Spacer(Modifier.height(10.dp))
                                        Text(
                                            if (untukPremium) "Badge Premium" else "Badge $labelPeran",
                                            color = KyoraMutedForeground,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Spacer(Modifier.height(5.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                            repeat(2) { i ->
                                                Box(
                                                    Modifier
                                                        .size(6.dp)
                                                        .clip(CircleShape)
                                                        .background(if (i == halaman) KyoraForeground else KyoraMutedForeground.copy(alpha = 0.35f)),
                                                )
                                            }
                                        }
                                    }
                                }
                                Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                                    if (punyaBadgePremium && !untukPremium) {
                                        Box(
                                            Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .clickable { halamanBadge = 1 },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                KyoraIcons.ChevronRight,
                                                contentDescription = "Ke badge Premium",
                                                tint = KyoraForeground,
                                                modifier = Modifier.size(22.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (!soloCentang) {
                            Spacer(Modifier.height(14.dp))
                            Text("Warna pita", color = KyoraForeground, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(6.dp))
                            com.kyora.app.ui.components.WARNA_TAG_DEV.chunked(7).forEach { baris ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    baris.forEach { w ->
                                        PilihanWarna(w, terpilih = gayaAktif.warna.id == w.id) {
                                            ubahGayaAktif(gayaAktif.copy(warna = w, tema = null))
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(12.dp))
                            Text("Bentuk pita", color = KyoraForeground, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            com.kyora.app.ui.components.BENTUK_TAG_DEV.chunked(4).forEach { baris ->
                                Row(
                                    Modifier.fillMaxWidth().padding(bottom = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                ) {
                                    baris.forEach { b ->
                                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                            PilihanBentuk(b, gayaAktif.warna.warna, terpilih = gayaAktif.bentuk == b) {
                                                ubahGayaAktif(gayaAktif.copy(bentuk = b))
                                            }
                                        }
                                    }
                                    repeat(4 - baris.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }

                        }

                        if (!untukPremium) {
                            Spacer(Modifier.height(4.dp))
                            Text("Centang di samping nama", color = KyoraForeground, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                (com.kyora.app.ui.components.WARNA_CENTANG.map { it.first to it.second } + ("off" to KyoraMutedForeground))
                                    .forEach { (id, warna) ->
                                        val terpilih = tagDipilih.centang == id
                                        Box(
                                            Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(if (terpilih) warna.copy(alpha = 0.22f) else Color.Transparent)
                                                .clickable { tagDipilih = tagDipilih.copy(centang = id) },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (id == "off") {
                                                Text("Off", color = warna, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                            } else {
                                                Icon(KyoraIcons.Verified, contentDescription = id, tint = warna, modifier = Modifier.size(20.dp))
                                            }
                                        }
                                    }
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        val berubah = gayaAktif.kode != kodeTersimpanAktif
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(
                                onClick = {
                                    if (untukPremium) premiumDipilih = gayaTagDev(premiumTersimpan)
                                    else tagDipilih = gayaTagDev(tagTersimpan)
                                },
                                enabled = berubah,
                                modifier = Modifier.weight(1f),
                            ) { Text("Batal") }
                            Button(
                                onClick = {
                                    if (untukPremium) pakaiPremium(premiumDipilih) else pakaiTag(tagDipilih)
                                },
                                enabled = berubah,
                                modifier = Modifier.weight(1f),
                            ) { Text(if (soloCentang) "Simpan Centang" else if (untukPremium) "Simpan Badge Premium" else "Simpan Badge") }
                        }
                    }
                }
            }

            // Border hasil gacha — semua akun, termasuk Developer & admin/moderator.
            item {
                KartuBagian(KyoraIcons.Image, "Border Koleksi", "Hasil Toko Kyrstal. Ketuk untuk memasang atau melepas.") {
                    IsiKoleksiBorder(bisaAtur = true, kodeAktif = bingkaiDipilih) {
                        bingkaiTersimpan = it; bingkaiDipilih = it
                    }
                }
            }

            // Bingkai foto - khusus Developer & admin. Banyak bingkai bisa dipakai sekaligus.
            if (bolehAturTag) {
                item {
                    KartuBagian(KyoraIcons.Image, "Bingkai Foto", "Pilih satu gaya bingkai. Langsung dipakai — tanpa tekan Simpan.") {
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
                        if (aktif != null && aktif.sayap != com.kyora.app.ui.components.Sayap.TANPA) {
                            val tanpa = com.kyora.app.ui.components.sayapDisembunyikan(bingkaiDipilih)
                            Text(
                                if (tanpa) "Sayap: disembunyikan (ketuk untuk tampilkan)"
                                else "Sayap: tampil (ketuk untuk sembunyikan)",
                                color = KyoraForeground,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .padding(bottom = 12.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(com.kyora.app.ui.theme.KyoraSecondary)
                                    .clickable {
                                        pakaiBingkai(
                                            if (tanpa) aktif.id
                                            else "${aktif.id},${com.kyora.app.ui.components.TANPA_SAYAP}",
                                        )
                                    }
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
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
                                        val terkunci = b?.khususDev == true && !adalahDev
                                        val bentukKotak = RoundedCornerShape(16.dp)
                                        Column(
                                            Modifier
                                                .weight(1f)
                                                // Perbaikan #1: ubin pemilih ini memuat pratinjau bingkai
                                                // (tag Developer & bingkai besar). Isinya tidak dipotong lagi;
                                                // bentuk sudutnya digambar langsung pada latar.
                                                .background(
                                                    if (terpilih) KyoraPrimary.copy(alpha = 0.22f)
                                                    else com.kyora.app.ui.theme.KyoraSecondary,
                                                    bentukKotak,
                                                )
                                                .clickable {
                                                    if (terkunci) {
                                                        galat = true
                                                        pesan = "Bingkai ini khusus Developer."
                                                    } else {
                                                        val tanpa = com.kyora.app.ui.components.sayapDisembunyikan(bingkaiDipilih)
                                                        pakaiBingkai(
                                                            if (b != null && tanpa) "${b.id},${com.kyora.app.ui.components.TANPA_SAYAP}"
                                                            else b?.id.orEmpty(),
                                                        )
                                                    }
                                                }
                                                .graphicsLayer { alpha = if (terkunci) 0.5f else 1f }
                                                .padding(vertical = 9.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
                                            Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                                                BingkaiAvatar(
                                                    frameStyle = if (com.kyora.app.ui.components.sayapDisembunyikan(bingkaiDipilih)) {
                                                        b?.let { "${it.id},${com.kyora.app.ui.components.TANPA_SAYAP}" }
                                                    } else b?.id,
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
                        // Jangan pernah tampilkan galat mentah (JSON/SQL) ke pengguna —
                        // lapis terakhir setelah KyoraCloud juga sudah membersihkannya.
                        Text(
                            com.kyora.app.data.bersihkanPesanTeknis(it),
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
                    buangDraf(backgroundDipilih)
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
                galat = false
                pesan = "Pilih ikon di bagian \"Pilihan ikon\" di bawah, lalu tekan Simpan."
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
                // Hanya buang media yang baru dipilih; kalau yang diatur ulang adalah pilihan
                // yang sedang aktif, biarkan tetap ada.
                if (aturBackgroundUrl != backgroundDipilih) buangDraf(aturBackgroundUrl)
                aturBackgroundUrl = ""
                aturBackgroundType = "image"
            },
            onSelesai = { skala, sx, sy ->
                gantiDraf(backgroundDipilih, aturBackgroundUrl)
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
                val kunci = android.net.Uri.fromFile(file).toString()
                buangDraf(backgroundDipilih)
                tertunda[kunci] = MediaTertunda(file, "background")
                backgroundDipilih = kunci
                tipeDipilih = "image"
                skalaDipilih = 1f
                geserXDipilih = 0f
                geserYDipilih = 0f
                galat = false
                pesan = "Background dipilih. Tekan Simpan untuk mengunggah dan menerapkannya."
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
                pilihHasilPotong(file)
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
                else com.kyora.app.ui.theme.KyoraSecondary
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
                .background(isianTag(warna)),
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

/** "X jam Y menit" (atau "Y menit" bila kurang dari sejam) untuk jeda ganti profil 24 jam. */
private fun teksSisaProfil(ms: Long): String {
    val totalMenit = ((ms + 59_999L) / 60_000L).coerceAtLeast(1L)
    val jam = totalMenit / 60L
    val menit = totalMenit % 60L
    return if (jam > 0L) "$jam jam $menit menit" else "$menit menit"
}

/** Berkas lokal hasil potong/pilih yang menunggu diunggah saat Simpan (kategori = `X-Jenis`). */
private class MediaTertunda(val berkas: java.io.File, val kategori: String)
