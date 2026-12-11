package com.kyora.app.ui.components

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.kyora.app.KyoraApplication
import com.kyora.app.R
import com.kyora.app.data.AccountConfig
import com.kyora.app.data.ImageUpload
import com.kyora.app.data.PremiumCheckout
import com.kyora.app.data.PremiumHistoryItem
import com.kyora.app.data.PremiumInfo
import com.kyora.app.data.PremiumPackage
import com.kyora.app.data.PremiumRequest
import com.kyora.app.data.PremiumSubscriber
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraBackground
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Aksen Premium: putih lembut (bukan ungu), dipakai untuk teks/tombol/ikon. */
val WarnaPremium = Color(0xFFF5F4F8)

/** Latar kartu: kaca putih tipis tembus pandang, sama dengan kartu lain di aplikasi. */
private val KartuPremium = Color(0x1AFFFFFF)

private enum class LangkahBeliPremium {
    PILIH_PAKET,
    PEMBAYARAN,
}

/** Gambar QR dari teks (QRIS) dengan zxing — hitam di atas putih, tanpa bingkai lebar. */
fun bitmapQr(isi: String, ukuran: Int = 720): Bitmap? = runCatching {
    val m = QRCodeWriter().encode(
        isi, BarcodeFormat.QR_CODE, ukuran, ukuran,
        mapOf(EncodeHintType.MARGIN to 1, EncodeHintType.CHARACTER_SET to "UTF-8"),
    )
    val px = IntArray(ukuran * ukuran) { i ->
        if (m[i % ukuran, i / ukuran]) android.graphics.Color.BLACK else android.graphics.Color.WHITE
    }
    Bitmap.createBitmap(px, ukuran, ukuran, Bitmap.Config.ARGB_8888)
}.getOrNull()

private fun formatTanggal(ms: Long): String {
    if (ms <= 0L) return "-"
    return SimpleDateFormat("d MMM yyyy, HH:mm", Locale("id", "ID")).format(Date(ms))
}

private fun formatTanggalSingkat(ms: Long): String {
    if (ms <= 0L) return "-"
    return SimpleDateFormat("d MMM yyyy", Locale("id", "ID")).format(Date(ms))
}

private fun formatRupiah(nominal: Int): String {
    val nf = NumberFormat.getIntegerInstance(Locale("id", "ID"))
    return "Rp${nf.format(nominal)}"
}

/** Hitung mundur Premium yang berjalan tiap detik; `null` bila tidak aktif. */
@Composable
private fun sisaWaktuPremium(sampai: Long): String? {
    var kini by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(sampai) {
        while (true) {
            kini = System.currentTimeMillis()
            if (kini >= sampai) break
            delay(1000L)
        }
    }
    val detik = (sampai - kini) / 1000L
    if (detik <= 0L) return null
    return String.format(
        Locale.US, "%d hari %02d jam %02d mnt %02d dtk",
        detik / 86_400L, detik % 86_400L / 3600L, detik % 3600L / 60L, detik % 60L,
    )
}

/** Kartu paket: baris kaca transparan (gaya kartu), radio di kiri, harga di kanan. */
@Composable
private fun KartuPaket(pkg: PremiumPackage, terpilih: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val bentuk = RoundedCornerShape(14.dp)
    Row(
        modifier
            .fillMaxWidth()
            .clip(bentuk)
            .background(if (terpilih) Color.White.copy(alpha = 0.16f) else KartuPremium)
            .then(if (terpilih) Modifier.border(1.5.dp, Color.White.copy(alpha = 0.55f), bentuk) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(20.dp)
                .clip(CircleShape)
                .border(1.5.dp, if (terpilih) Color.White else Color.White.copy(alpha = 0.35f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (terpilih) Box(Modifier.size(10.dp).clip(CircleShape).background(Color.White))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(pkg.name, color = KyoraForeground, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text("${pkg.durationDays} hari · 3× EXP", color = KyoraMutedForeground, fontSize = 11.5.sp)
        }
        Text(formatRupiah(pkg.price), color = KyoraForeground, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
    }
}

/** Satu baris keuntungan Premium. */
@Composable
private fun BarisBenefit(judul: String, isi: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.Top) {
        Box(
            Modifier.size(26.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.10f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(KyoraIcons.Verified, null, tint = WarnaPremium, modifier = Modifier.size(15.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(judul, color = KyoraForeground, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(1.dp))
            Text(isi, color = KyoraMutedForeground, fontSize = 11.5.sp, lineHeight = 16.sp)
        }
    }
}

@Composable
private fun DaftarBenefitPremium() {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(KartuPremium)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Text("Benefit Premium", color = KyoraForeground, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(4.dp))
        BarisBenefit("3× lipat XP per menit", "Naik level jauh lebih cepat setiap menonton anime.")
        BarisBenefit("Badge PREMIUM custom", "Atur warna, bentuk, dan tema pita di Pengaturan Profil.")
        BarisBenefit("Centang custom", "Centang di samping nama dengan warna pilihanmu.")
        BarisBenefit("Tampil di semua tempat", "Badge & centang ikut tampil di chat, komentar, dan Leaderboard.")
        Spacer(Modifier.height(6.dp))
        Text(
            "Semua paket punya benefit yang sama. Beda hanya di harga, durasi aktif, dan total EXP.",
            color = KyoraMutedForeground,
            fontSize = 10.5.sp,
            lineHeight = 14.sp,
        )
    }
}

/**
 * Banner Premium di halaman Home — ukuran & proporsi menyamai banner Global Chat (`ChatTicker`),
 * tanpa popup, dan langsung mengarahkan ke halaman pembelian Premium saat ditekan.
 */
@Composable
fun BannerPremium(
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
) {
    val repo = KyoraApplication.repo
    val user = repo.currentUser ?: return
    // Ambil status terbaru supaya Premium yang baru di-approve langsung terlihat.
    LaunchedEffect(user.id) {
        while (true) {
            runCatching { repo.sinkronkanIdentitas() }
            delay(60_000L)
        }
    }
    val sisa = sisaWaktuPremium(user.premiumUntil)
    val aktif = sisa != null

    val kilau = rememberInfiniteTransition(label = "kilauPremium")
    val geser by kilau.animateFloat(
        initialValue = -1f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            tween(2600, easing = LinearEasing),
        ),
        label = "geser",
    )

    Box(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.07f)),
                ),
            )
            .clickable { onClick() },
    ) {
        // Kilau tipis yang menyapu banner.
        Box(
            Modifier
                .matchParentSize()
                .background(
                    Brush.linearGradient(
                        listOf(Color.Transparent, Color.White.copy(alpha = 0.10f), Color.Transparent),
                        start = Offset(geser * 900f, 0f),
                        end = Offset(geser * 900f + 260f, 260f),
                    ),
                ),
        )
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(44.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(WarnaPremium.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(KyoraIcons.Verified, null, tint = WarnaPremium, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (aktif) "Kamu sedang Premium" else "Unlock Kyora Premium",
                    color = KyoraForeground,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    if (sisa != null) "Sisa $sisa" else "3× XP · Badge & centang custom · Mulai Rp5.000",
                    color = KyoraMutedForeground,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(WarnaPremium.copy(alpha = 0.22f))
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            ) {
                Text(if (aktif) "Tambah" else "Beli", color = WarnaPremium, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

/**
 * Halaman pembelian **Kyora Premium** (full-screen, bukan popup):
 * 1. Pilih Paket (1 Bulan Rp5.000, 2 Bulan Rp10.000, 4 Bulan Rp15.000) + daftar benefit.
 * 2. Pembayaran QRIS dinamis sesuai paket + upload bukti transaksi.
 * 3. Status Menunggu Verifikasi hingga disetujui Developer Utama di Panel TRX.
 */
@Composable
fun PremiumScreen(onBack: () -> Unit) {
    val repo = KyoraApplication.repo
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var info by remember { mutableStateOf<PremiumInfo?>(null) }
    var loadingInfo by remember { mutableStateOf(true) }
    var errorInfo by remember { mutableStateOf<String?>(null) }

    var langkah by remember { mutableStateOf(LangkahBeliPremium.PILIH_PAKET) }
    var selectedPkg by remember { mutableStateOf<PremiumPackage?>(null) }

    // State sesi QRIS dinamis
    var checkoutLoading by remember { mutableStateOf(false) }
    var checkoutError by remember { mutableStateOf<String?>(null) }
    var checkout by remember { mutableStateOf<PremiumCheckout?>(null) }

    // State upload bukti & submit
    var buktiUrl by remember { mutableStateOf<String?>(null) }
    var uploadingBukti by remember { mutableStateOf(false) }
    var submitting by remember { mutableStateOf(false) }
    var pesanStatus by remember { mutableStateOf<String?>(null) }
    var pesanError by remember { mutableStateOf<String?>(null) }

    suspend fun muatInfo() {
        loadingInfo = true
        repo.cloud.premiumInfo()
            .onSuccess { res ->
                info = res
                errorInfo = null
                val localUntil = repo.currentUser?.premiumUntil ?: 0L
                if (res.until != localUntil) {
                    runCatching { repo.sinkronkanIdentitas() }
                }
            }
            .onFailure {
                errorInfo = it.message ?: "Gagal memuat info Premium"
            }
        loadingInfo = false
    }

    suspend fun buatQrisDinamis(pkg: PremiumPackage) {
        checkoutLoading = true
        checkoutError = null
        checkout = null
        repo.cloud.premiumCheckout(pkg.id)
            .onSuccess { checkout = it }
            .onFailure {
                checkoutError = it.message ?: "Gagal membuat QRIS dinamis"
            }
        checkoutLoading = false
    }

    LaunchedEffect(Unit) { muatInfo() }

    // Selama menunggu verifikasi, status dicek ulang berkala. Pengajuan tidak punya batas waktu.
    LaunchedEffect(info?.pending) {
        while (info?.pending == true) {
            delay(20_000L)
            muatInfo()
        }
    }

    val pilihGambar = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            uploadingBukti = true
            pesanError = null
            pesanStatus = "Mengunggah bukti transaksi…"
            ImageUpload.upload(context, uri, repo.cloud)
                .onSuccess { url ->
                    buktiUrl = url
                    pesanStatus = "Bukti berhasil diunggah. Siap dikirim."
                }
                .onFailure {
                    pesanStatus = null
                    pesanError = it.message ?: "Gagal mengunggah bukti transaksi"
                }
            uploadingBukti = false
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(KyoraBackground)
            .latarGelembung()
            .navigationBarsPadding(),
    ) {
        KyoraTopBar(
            title = if (langkah == LangkahBeliPremium.PEMBAYARAN) "Pembayaran QRIS" else "Kyora Premium",
            subtitle = if (langkah == LangkahBeliPremium.PEMBAYARAN) {
                selectedPkg?.let { "Paket ${it.name} · ${formatRupiah(it.price)}" }
            } else {
                "Pilih paket & aktifkan fitur Premium"
            },
            onBack = {
                if (langkah == LangkahBeliPremium.PEMBAYARAN) {
                    langkah = LangkahBeliPremium.PILIH_PAKET
                    checkoutError = null
                    pesanError = null
                    pesanStatus = null
                } else {
                    onBack()
                }
            },
        )

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            val i = info
            when {
                loadingInfo && i == null -> {
                    Box(Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = WarnaPremium, strokeWidth = 2.5.dp, modifier = Modifier.size(30.dp))
                            Spacer(Modifier.height(10.dp))
                            Text("Memuat informasi Premium…", color = KyoraMutedForeground, fontSize = 12.sp)
                        }
                    }
                }
                errorInfo != null && i == null -> {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFEF4444).copy(alpha = 0.12f))
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(errorInfo!!, color = Color(0xFFF87171), fontSize = 12.5.sp, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(10.dp))
                        Button(
                            shape = RoundedCornerShape(10.dp),
                            onClick = { scope.launch { muatInfo() } },
                            colors = ButtonDefaults.buttonColors(containerColor = WarnaPremium, contentColor = Color.Black),
                        ) { Text("Coba Lagi", fontWeight = FontWeight.Bold) }
                    }
                }
                i != null -> {
                    // Status aktif saat ini (jika sudah Premium)
                    if (i.active) {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF22C55E).copy(alpha = 0.12f))
                                .padding(14.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(KyoraIcons.Verified, null, tint = Color(0xFF4ADE80), modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "Premium Aktif · ${sisaWaktuPremium(i.until) ?: "habis"}",
                                    color = Color(0xFF4ADE80),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            val pkgText = i.packageName.ifBlank { "Premium" }
                            Text(
                                "Paket: $pkgText · Berlaku hingga ${formatTanggal(i.until)}. Jika membeli lagi, durasi akan ditambahkan tanpa menghapus sisa waktu.",
                                color = KyoraForeground.copy(alpha = 0.85f),
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp,
                            )
                        }
                    }

                    // Jika ada pengajuan yang sedang Menunggu Verifikasi
                    if (i.pending) {
                        val pr = i.pendingRequest
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(WarnaPremium.copy(alpha = 0.10f))
                                .padding(16.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(KyoraIcons.Info, null, tint = WarnaPremium, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "Menunggu Verifikasi",
                                    color = WarnaPremium,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Bukti pembayaranmu sudah tersimpan dan sedang diperiksa oleh Developer Utama. Premium akan otomatis aktif setelah disetujui.",
                                color = KyoraForeground,
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                            )
                            if (pr != null) {
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    "Paket: ${pr.packageName} (${formatRupiah(pr.amount)} · ${pr.durationDays} hari)",
                                    color = KyoraMutedForeground,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    "Diajukan: ${formatTanggal(pr.createdAt)}",
                                    color = KyoraMutedForeground,
                                    fontSize = 11.sp,
                                )
                                if (pr.proofUrl.isNotBlank()) {
                                    Spacer(Modifier.height(10.dp))
                                    AsyncImage(
                                        model = pr.proofUrl,
                                        contentDescription = "Bukti transaksi menunggu verifikasi",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(180.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color.Black.copy(alpha = 0.25f)),
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = { scope.launch { muatInfo() } },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = WarnaPremium.copy(alpha = 0.16f)),
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Text("Segarkan Status", color = WarnaPremium, fontWeight = FontWeight.Bold)
                            }
                        }
                        DaftarBenefitPremium()
                    } else if (langkah == LangkahBeliPremium.PILIH_PAKET) {
                        // Info penolakan terakhir jika sebelumnya pernah ditolak
                        i.lastRejected?.let { rej ->
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFEF4444).copy(alpha = 0.12f))
                                    .padding(12.dp),
                            ) {
                                Text(
                                    "Pengajuan sebelumnya (${rej.packageName}) ditolak",
                                    color = Color(0xFFF87171),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                if (rej.rejectionReason.isNotBlank()) {
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        "Alasan: ${rej.rejectionReason}",
                                        color = KyoraForeground.copy(alpha = 0.9f),
                                        fontSize = 11.5.sp,
                                    )
                                }
                            }
                        }

                        Text(
                            "1. Pilih Paket Premium",
                            color = KyoraForeground,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            i.packages.forEach { pkg ->
                                KartuPaket(
                                    pkg = pkg,
                                    terpilih = selectedPkg?.id == pkg.id,
                                    onClick = { selectedPkg = pkg },
                                    modifier = Modifier,
                                )
                            }
                        }

                        // Daftar benefit berada di bawah pilihan harga.
                        DaftarBenefitPremium()

                        Button(
                            onClick = {
                                val pkg = selectedPkg ?: return@Button
                                buktiUrl = null
                                pesanError = null
                                pesanStatus = null
                                langkah = LangkahBeliPremium.PEMBAYARAN
                                scope.launch { buatQrisDinamis(pkg) }
                            },
                            enabled = selectedPkg != null,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = WarnaPremium,
                                contentColor = Color.Black,
                                disabledContainerColor = Color.White.copy(alpha = 0.08f),
                                disabledContentColor = KyoraMutedForeground,
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            Text(
                                selectedPkg?.let { "Lanjut Bayar · ${formatRupiah(it.price)}" }
                                    ?: "Pilih paket terlebih dahulu",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    } else {
                        // LANGKAH 2: PEMBAYARAN QRIS DINAMIS + UPLOAD BUKTI TRANSAKSI
                        val pkg = selectedPkg
                        if (pkg == null) {
                            langkah = LangkahBeliPremium.PILIH_PAKET
                        } else {
                            // Ringkasan paket terpilih
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(KartuPremium)
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("Paket ${pkg.name} (${pkg.durationDays} hari)", color = KyoraForeground, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Text("Nominal otomatis di QRIS dinamis", color = KyoraMutedForeground, fontSize = 11.sp)
                                }
                                Text(formatRupiah(pkg.price), color = WarnaPremium, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                            }

                            when {
                                checkoutLoading -> {
                                    Box(
                                        Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(KartuPremium)
                                            .padding(32.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            CircularProgressIndicator(color = WarnaPremium, strokeWidth = 2.5.dp, modifier = Modifier.size(30.dp))
                                            Spacer(Modifier.height(10.dp))
                                            Text("Membuat QRIS dinamis…", color = KyoraForeground, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                                checkoutError != null -> {
                                    Column(
                                        Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color(0xFFEF4444).copy(alpha = 0.12f))
                                            .padding(16.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Text(checkoutError!!, color = Color(0xFFF87171), fontSize = 12.5.sp, textAlign = TextAlign.Center)
                                        Spacer(Modifier.height(10.dp))
                                        Button(
                                            shape = RoundedCornerShape(10.dp),
                                            onClick = { scope.launch { buatQrisDinamis(pkg) } },
                                            colors = ButtonDefaults.buttonColors(containerColor = WarnaPremium, contentColor = Color.Black),
                                        ) { Text("Coba Buat QRIS Lagi", fontWeight = FontWeight.Bold) }
                                    }
                                }
                                checkout != null -> {
                                    val co = checkout!!
                                        // Kartu QRIS Dinamis
                                        Column(
                                            Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(KartuPremium)
                                                .padding(14.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
                                            Text("Scan QRIS Dinamis", color = KyoraForeground, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                            Spacer(Modifier.height(12.dp))
                                            val gambar = when (co.packageId) {
                                                "1m" -> R.drawable.qris_1m
                                                "2m" -> R.drawable.qris_2m
                                                "4m" -> R.drawable.qris_4m
                                                else -> null
                                            }
                                            val qr = remember(co.qris) { if (gambar == null) bitmapQr(co.qris) else null }
                                            if (gambar != null) {
                                                Image(
                                                    painterResource(gambar),
                                                    "QRIS ${formatRupiah(co.amount)}",
                                                    contentScale = ContentScale.FillWidth,
                                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)),
                                                )
                                            }
                                            if (qr != null) {
                                                Column(
                                                    Modifier
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(Color.White)
                                                        .padding(12.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                ) {
                                                    Image(qr.asImageBitmap(), "QRIS ${formatRupiah(co.amount)}", modifier = Modifier.size(220.dp))
                                                    Spacer(Modifier.height(4.dp))
                                                    Text("Gxyenn · ${formatRupiah(co.amount)}", color = Color.Black, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                                                    Text("QRIS Dinamis · Nominal Otomatis", color = Color(0xFF475569), fontSize = 10.sp)
                                                }
                                            }
                                            Spacer(Modifier.height(12.dp))
                                            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text("Petunjuk Pembayaran:", color = KyoraForeground, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                Text("1. Buka aplikasi e-wallet atau mobile banking yang mendukung QRIS.", color = KyoraMutedForeground, fontSize = 11.sp)
                                                Text("2. Scan kode QR di atas — nominal ${formatRupiah(co.amount)} terisi otomatis.", color = KyoraMutedForeground, fontSize = 11.sp)
                                                Text("3. Selesaikan pembayaran, lalu screenshot dan unggah bukti di bawah.", color = KyoraMutedForeground, fontSize = 11.sp)
                                            }
                                        }

                                        // Upload Bukti Transaksi (Wajib)
                                        Column(
                                            Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(KartuPremium)
                                                .padding(14.dp),
                                        ) {
                                            Text("Upload Bukti Transaksi (Wajib)", color = KyoraForeground, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                "Bukti transaksi akan diperiksa oleh Developer Utama sebelum Premium diaktifkan.",
                                                color = KyoraMutedForeground,
                                                fontSize = 11.sp,
                                            )
                                            Spacer(Modifier.height(10.dp))
                                            Box(
                                                Modifier
                                                    .fillMaxWidth()
                                                    .height(if (buktiUrl != null) 190.dp else 84.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(Color.White.copy(alpha = 0.03f))
                                                    .clickable(enabled = !uploadingBukti && !submitting) {
                                                        pilihGambar.launch("image/*")
                                                    },
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                when {
                                                    uploadingBukti -> {
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            CircularProgressIndicator(color = WarnaPremium, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                                                            Spacer(Modifier.width(8.dp))
                                                            Text("Mengunggah bukti…", color = KyoraForeground, fontSize = 12.sp)
                                                        }
                                                    }
                                                    buktiUrl != null -> {
                                                        AsyncImage(
                                                            model = buktiUrl,
                                                            contentDescription = "Preview bukti transaksi",
                                                            contentScale = ContentScale.Fit,
                                                            modifier = Modifier.fillMaxSize().padding(6.dp),
                                                        )
                                                    }
                                                    else -> {
                                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                            Icon(KyoraIcons.Image, null, tint = WarnaPremium, modifier = Modifier.size(24.dp))
                                                            Spacer(Modifier.height(4.dp))
                                                            Text("Pilih foto / screenshot bukti bayar", color = KyoraMutedForeground, fontSize = 12.sp)
                                                        }
                                                    }
                                                }
                                            }
                                            if (buktiUrl != null && !uploadingBukti) {
                                                Spacer(Modifier.height(6.dp))
                                                TextButton(
                                                    shape = RoundedCornerShape(10.dp),
                                                    onClick = { pilihGambar.launch("image/*") },
                                                    modifier = Modifier.align(Alignment.End),
                                                ) {
                                                    Text("Ganti gambar", color = WarnaPremium, fontSize = 11.5.sp)
                                                }
                                            }

                                            pesanStatus?.let {
                                                Spacer(Modifier.height(6.dp))
                                                Text(it, color = Color(0xFF4ADE80), fontSize = 11.5.sp)
                                            }
                                            pesanError?.let {
                                                Spacer(Modifier.height(6.dp))
                                                Text(it, color = Color(0xFFF87171), fontSize = 11.5.sp)
                                            }

                                            Spacer(Modifier.height(10.dp))
                                            Button(
                                                onClick = {
                                                    val url = buktiUrl ?: return@Button
                                                    scope.launch {
                                                        submitting = true
                                                        pesanError = null
                                                        pesanStatus = null
                                                        repo.cloud.premiumRequest(
                                                            proofUrl = url,
                                                            packageId = pkg.id,
                                                            checkoutId = co.checkoutId,
                                                        )
                                                            .onSuccess {
                                                                buktiUrl = null
                                                                checkout = null
                                                                langkah = LangkahBeliPremium.PILIH_PAKET
                                                                muatInfo()
                                                            }
                                                            .onFailure {
                                                                pesanError = it.message ?: "Gagal mengirim pengajuan"
                                                            }
                                                        submitting = false
                                                    }
                                                },
                                                enabled = buktiUrl != null && !uploadingBukti && !submitting,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = WarnaPremium,
                                                    contentColor = Color.Black,
                                                    disabledContainerColor = Color.White.copy(alpha = 0.08f),
                                                    disabledContentColor = KyoraMutedForeground,
                                                ),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                            ) {
                                                if (submitting) {
                                                    CircularProgressIndicator(color = Color.Black, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                                    Spacer(Modifier.width(8.dp))
                                                }
                                                Text(
                                                    if (submitting) "Mengirim…" else "Kirim Bukti & Ajukan Verifikasi",
                                                    fontWeight = FontWeight.ExtraBold,
                                                )
                                            }
                                        }
                                }
                            }
                        }
                    }
                    if (langkah == LangkahBeliPremium.PILIH_PAKET) RiwayatPembelian(i.history)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** Riwayat pembelian milik pengguna sendiri beserta status verifikasinya. */
@Composable
private fun RiwayatPembelian(daftar: List<PremiumHistoryItem>) {
    if (daftar.isEmpty()) return
    Text("Riwayat Pembelianmu", color = KyoraForeground, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
    daftar.forEach { h ->
        val (label, warna) = when (h.status) {
            "approved" -> "Disetujui" to Color(0xFF4ADE80)
            "rejected" -> "Ditolak" to Color(0xFFF87171)
            else -> "Menunggu Verifikasi" to WarnaPremium
        }
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(KartuPremium)
                .padding(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${h.packageName} · ${formatRupiah(h.amount)}",
                    color = KyoraForeground,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                Text(label, color = warna, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            Text("Diajukan: ${formatTanggal(h.createdAt)}", color = KyoraMutedForeground, fontSize = 11.sp)
            if (h.decidedAt > 0L) {
                Text("Diputuskan: ${formatTanggal(h.decidedAt)}", color = KyoraMutedForeground, fontSize = 11.sp)
            }
            if (h.status == "rejected" && h.rejectionReason.isNotBlank()) {
                Text("Alasan: ${h.rejectionReason}", color = Color(0xFFF87171), fontSize = 11.sp)
            }
        }
    }
}

/**
 * **Panel TRX** — khusus Developer Utama (`ownerAsli`).
 * Fitur:
 * - Pengajuan Transaksi & Verifikasi (Approve / Tolak dengan alasan + konfirmasi, anti double-process)
 * - Riwayat Transaksi (pencarian & filter status)
 * - Monitoring Premium (daftar pengguna Premium, tanggal mulai/berakhir, sisa hari, aktif/kedaluwarsa)
 */
@Composable
fun PanelTrxScreen(onBack: () -> Unit) {
    val repo = KyoraApplication.repo
    val scope = rememberCoroutineScope()
    val ownerAsli = AccountConfig.isOwner(repo.currentUser?.email)

    var tabUtama by remember { mutableStateOf(0) } // 0 = Transaksi, 1 = Monitoring Premium
    var filterStatus by remember { mutableStateOf("pending") }
    var searchTrx by remember { mutableStateOf("") }
    var searchSub by remember { mutableStateOf("") }

    var trxList by remember { mutableStateOf<List<PremiumRequest>?>(null) }
    var trxError by remember { mutableStateOf<String?>(null) }
    var subList by remember { mutableStateOf<List<PremiumSubscriber>?>(null) }
    var subError by remember { mutableStateOf<String?>(null) }

    var previewBuktiUrl by remember { mutableStateOf<String?>(null) }
    var confirmApprove by remember { mutableStateOf<PremiumRequest?>(null) }
    var confirmReject by remember { mutableStateOf<PremiumRequest?>(null) }
    var rejectReason by remember { mutableStateOf("") }
    var decidingId by remember { mutableStateOf<String?>(null) }
    var confirmRevoke by remember { mutableStateOf<PremiumSubscriber?>(null) }
    var revokingId by remember { mutableStateOf<String?>(null) }

    suspend fun muatTransaksi() {
        repo.cloud.premiumRequests(status = filterStatus, query = searchTrx)
            .onSuccess { trxList = it; trxError = null }
            .onFailure { trxError = it.message ?: "Gagal memuat transaksi" }
    }

    suspend fun muatSubscribers() {
        repo.cloud.premiumSubscribers(query = searchSub)
            .onSuccess { subList = it; subError = null }
            .onFailure { subError = it.message ?: "Gagal memuat monitoring Premium" }
    }

    LaunchedEffect(tabUtama, filterStatus) {
        if (!ownerAsli) return@LaunchedEffect
        if (tabUtama == 0) {
            trxList = null
            muatTransaksi()
        } else {
            subList = null
            muatSubscribers()
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(KyoraBackground)
            .latarGelembung()
            .navigationBarsPadding(),
    ) {
        KyoraTopBar(
            title = "Panel TRX",
            subtitle = "Khusus Developer Utama · Verifikasi & Monitoring Premium",
            onBack = onBack,
        )

        if (!ownerAsli) {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(KyoraIcons.Lock, null, tint = Color(0xFFF87171), modifier = Modifier.size(36.dp))
                    Spacer(Modifier.height(10.dp))
                    Text("Akses Ditolak", color = KyoraForeground, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Panel TRX hanya dapat diakses oleh Developer Utama.",
                        color = KyoraMutedForeground,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            return@Column
        }

        // Tab Utama Panel TRX
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("Transaksi" to 0, "Monitoring Premium" to 1).forEach { (label, idx) ->
                val aktif = tabUtama == idx
                Box(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (aktif) WarnaPremium else KartuPremium)
                        .clickable { tabUtama = idx }
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label,
                        color = if (aktif) Color.Black else KyoraMutedForeground,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        if (tabUtama == 0) {
            // Pencarian & Filter Status Transaksi
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = searchTrx,
                        onValueChange = { searchTrx = it },
                        placeholder = { Text("Cari nama, #id, atau paket…", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            focusedContainerColor = KartuPremium,
                            unfocusedContainerColor = KartuPremium,
                            focusedTextColor = KyoraForeground,
                            unfocusedTextColor = KyoraForeground,
                        ),
                    )
                    Button(
                        onClick = { scope.launch { muatTransaksi() } },
                        colors = ButtonDefaults.buttonColors(containerColor = WarnaPremium, contentColor = Color.Black),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(52.dp),
                    ) { Text("Cari", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                }

                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(
                        "Menunggu" to "pending",
                        "Disetujui" to "approved",
                        "Ditolak" to "rejected",
                        "Semua" to "all",
                    ).forEach { (label, st) ->
                        val aktif = filterStatus == st
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (aktif) WarnaPremium.copy(alpha = 0.22f) else KartuPremium)
                                .clickable { filterStatus = st }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                        ) {
                            Text(
                                label,
                                color = if (aktif) WarnaPremium else KyoraMutedForeground,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                trxError?.let {
                    Text(it, color = Color(0xFFF87171), fontSize = 12.sp)
                }
                val list = trxList
                when {
                    list == null -> {
                        Box(Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = WarnaPremium, strokeWidth = 2.dp, modifier = Modifier.size(26.dp))
                        }
                    }
                    list.isEmpty() -> {
                        Text("Belum ada transaksi untuk filter ini.", color = KyoraMutedForeground, fontSize = 12.sp)
                    }
                    else -> {
                        list.forEach { r ->
                            val statusLabel = when (r.status) {
                                "approved" -> "Disetujui"
                                "rejected" -> "Ditolak"
                                else -> "Menunggu Verifikasi"
                            }
                            val statusColor = when (r.status) {
                                "approved" -> Color(0xFF4ADE80)
                                "rejected" -> Color(0xFFF87171)
                                else -> WarnaPremium
                            }
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(KartuPremium)
                                    .padding(12.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    AsyncImage(
                                        model = r.avatarUrl,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(38.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.08f)),
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            r.name,
                                            color = KyoraForeground,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            buildString {
                                                if (r.username.isNotBlank()) append("@${r.username} · ")
                                                if (r.publicId.isNotBlank()) append("#${r.publicId}") else append(r.userId.take(10))
                                            },
                                            color = KyoraMutedForeground,
                                            fontSize = 10.5.sp,
                                        )
                                    }
                                    Box(
                                        Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(statusColor.copy(alpha = 0.16f))
                                            .padding(horizontal = 9.dp, vertical = 4.dp),
                                    ) {
                                        Text(statusLabel, color = statusColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                Spacer(Modifier.height(8.dp))
                                Text(
                                    "Paket: ${r.packageName} · ${formatRupiah(r.amount)} · ${r.durationDays} hari",
                                    color = KyoraForeground,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    "Diajukan: ${formatTanggal(r.createdAt)}",
                                    color = KyoraMutedForeground,
                                    fontSize = 11.sp,
                                )
                                if (r.decidedAt > 0L) {
                                    Text(
                                        "Diputuskan: ${formatTanggal(r.decidedAt)}",
                                        color = KyoraMutedForeground,
                                        fontSize = 11.sp,
                                    )
                                }
                                if (r.premiumUntil > System.currentTimeMillis()) {
                                    Text(
                                        "Premium aktif s/d ${formatTanggal(r.premiumUntil)}",
                                        color = WarnaPremium,
                                        fontSize = 11.sp,
                                    )
                                }
                                if (r.status == "rejected" && r.rejectionReason.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "Alasan penolakan: ${r.rejectionReason}",
                                        color = Color(0xFFF87171),
                                        fontSize = 11.sp,
                                    )
                                }

                                Spacer(Modifier.height(8.dp))
                                AsyncImage(
                                    model = r.proofUrl,
                                    contentDescription = "Bukti transaksi",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(140.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.Black.copy(alpha = 0.25f))
                                        .clickable { previewBuktiUrl = r.proofUrl },
                                )
                                TextButton(
                                    shape = RoundedCornerShape(10.dp),
                                    onClick = { previewBuktiUrl = r.proofUrl },
                                    modifier = Modifier.align(Alignment.End),
                                ) {
                                    Text("Perbesar Bukti", color = KyoraPrimary, fontSize = 11.sp)
                                }

                                if (r.status == "pending") {
                                    val sibuk = decidingId == r.id
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { confirmApprove = r },
                                            enabled = !sibuk,
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF22C55E), contentColor = Color.Black),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f).height(40.dp),
                                        ) { Text("Approve", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold) }
                                        Button(
                                            onClick = {
                                                rejectReason = ""
                                                confirmReject = r
                                            },
                                            enabled = !sibuk,
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444), contentColor = Color.White),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f).height(40.dp),
                                        ) { Text("Tolak", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold) }
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        } else {
            // TAB MONITORING PREMIUM
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = searchSub,
                        onValueChange = { searchSub = it },
                        placeholder = { Text("Cari pengguna Premium…", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            focusedContainerColor = KartuPremium,
                            unfocusedContainerColor = KartuPremium,
                            focusedTextColor = KyoraForeground,
                            unfocusedTextColor = KyoraForeground,
                        ),
                    )
                    Button(
                        onClick = { scope.launch { muatSubscribers() } },
                        colors = ButtonDefaults.buttonColors(containerColor = WarnaPremium, contentColor = Color.Black),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(52.dp),
                    ) { Text("Cari", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                }

                subList?.let { subs ->
                    val aktifCount = subs.count { it.active }
                    val expiredCount = subs.size - aktifCount
                    Text(
                        "Total: ${subs.size} · Aktif: $aktifCount · Kedaluwarsa: $expiredCount",
                        color = KyoraMutedForeground,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                subError?.let { Text(it, color = Color(0xFFF87171), fontSize = 12.sp) }
                val subs = subList
                when {
                    subs == null -> {
                        Box(Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = WarnaPremium, strokeWidth = 2.dp, modifier = Modifier.size(26.dp))
                        }
                    }
                    subs.isEmpty() -> {
                        Text("Belum ada pengguna Premium tercatat.", color = KyoraMutedForeground, fontSize = 12.sp)
                    }
                    else -> {
                        subs.forEach { s ->
                            val statusColor = if (s.active) Color(0xFF4ADE80) else Color(0xFFF87171)
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(KartuPremium)
                                    .padding(12.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    AsyncImage(
                                        model = s.avatarUrl,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(38.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.08f)),
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(s.name, color = KyoraForeground, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        Text(
                                            buildString {
                                                if (s.username.isNotBlank()) append("@${s.username} · ")
                                                if (s.publicId.isNotBlank()) append("#${s.publicId}") else append(s.userId.take(10))
                                            },
                                            color = KyoraMutedForeground,
                                            fontSize = 10.5.sp,
                                        )
                                    }
                                    Box(
                                        Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(statusColor.copy(alpha = 0.16f))
                                            .padding(horizontal = 9.dp, vertical = 4.dp),
                                    ) {
                                        Text(
                                            if (s.active) "Aktif (${s.remainingDays} hari)" else "Kedaluwarsa",
                                            color = statusColor,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Text("Paket: ${s.packageName}", color = WarnaPremium, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    "Mulai: ${formatTanggalSingkat(s.startedAt)} · Berakhir: ${formatTanggalSingkat(s.until)}",
                                    color = KyoraMutedForeground,
                                    fontSize = 11.sp,
                                )
                                Spacer(Modifier.height(10.dp))
                                Button(
                                    onClick = { confirmRevoke = s },
                                    enabled = revokingId == null,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFEF4444).copy(alpha = 0.18f),
                                        contentColor = Color(0xFFF87171),
                                    ),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        if (revokingId == s.userId) "Menghapus…" else "Hapus Premium",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    // Dialog Perbesar Bukti Transaksi
    previewBuktiUrl?.let { url ->
        Dialog(
            onDismissRequest = { previewBuktiUrl = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.92f))
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(16.dp),
            ) {
                AsyncImage(
                    model = url,
                    contentDescription = "Bukti transaksi penuh",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                        .clickable { previewBuktiUrl = null },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(KyoraIcons.Close, "Tutup", tint = Color.White)
                }
            }
        }
    }

    // Dialog Konfirmasi Hapus Premium
    confirmRevoke?.let { sub ->
        AlertDialog(
            shape = RoundedCornerShape(10.dp),
            onDismissRequest = { confirmRevoke = null },
            containerColor = Color(0xFF151226),
            title = { Text("Hapus Premium?", color = KyoraForeground, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Premium ${sub.name} akan dihapus penuh: masa aktif, paket, badge PREMIUM, dan centang. Tindakan ini tidak bisa dibatalkan.",
                    color = KyoraMutedForeground,
                    fontSize = 13.sp,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val target = sub
                    confirmRevoke = null
                    revokingId = target.userId
                    scope.launch {
                        repo.cloud.premiumRevoke(target.userId)
                            .onSuccess { muatSubscribers() }
                            .onFailure { subError = it.message ?: "Gagal menghapus Premium" }
                        revokingId = null
                    }
                }) { Text("Hapus", color = Color(0xFFF87171), fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { confirmRevoke = null }) { Text("Batal", color = KyoraMutedForeground) }
            },
        )
    }

    // Dialog Konfirmasi Approve
    confirmApprove?.let { req ->
        AlertDialog(
            shape = RoundedCornerShape(10.dp),
            onDismissRequest = { confirmApprove = null },
            containerColor = Color(0xFF151226),
            title = { Text("Setujui Transaksi?", color = KyoraForeground, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Aktifkan Premium ${req.packageName} (${req.durationDays} hari) untuk ${req.name} (#${req.publicId}) senilai ${formatRupiah(req.amount)}?",
                    color = KyoraMutedForeground,
                    fontSize = 13.sp,
                )
            },
            confirmButton = {
                Button(
                    shape = RoundedCornerShape(10.dp),
                    onClick = {
                        confirmApprove = null
                        scope.launch {
                            decidingId = req.id
                            repo.cloud.premiumDecide(req.id, approve = true)
                                .onFailure { trxError = it.message ?: "Gagal menyetujui transaksi" }
                            decidingId = null
                            muatTransaksi()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF22C55E), contentColor = Color.Black),
                ) { Text("Ya, Approve", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { confirmApprove = null }) {
                    Text("Batal", color = KyoraMutedForeground)
                }
            },
        )
    }

    // Dialog Konfirmasi Tolak + Alasan Penolakan
    confirmReject?.let { req ->
        AlertDialog(
            shape = RoundedCornerShape(10.dp),
            onDismissRequest = { confirmReject = null },
            containerColor = Color(0xFF151226),
            title = { Text("Tolak Transaksi?", color = KyoraForeground, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Masukkan alasan penolakan untuk ${req.name} (#${req.publicId}):",
                        color = KyoraMutedForeground,
                        fontSize = 12.5.sp,
                    )
                    OutlinedTextField(
                        value = rejectReason,
                        onValueChange = { rejectReason = it },
                        placeholder = { Text("Contoh: Nominal tidak sesuai / bukti buram", fontSize = 12.sp) },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            focusedContainerColor = KartuPremium,
                            unfocusedContainerColor = KartuPremium,
                            focusedTextColor = KyoraForeground,
                            unfocusedTextColor = KyoraForeground,
                        ),
                    )
                }
            },
            confirmButton = {
                Button(
                    shape = RoundedCornerShape(10.dp),
                    onClick = {
                        val alasan = rejectReason.trim()
                        if (alasan.isEmpty()) return@Button
                        confirmReject = null
                        scope.launch {
                            decidingId = req.id
                            repo.cloud.premiumDecide(req.id, approve = false, reason = alasan)
                                .onFailure { trxError = it.message ?: "Gagal menolak transaksi" }
                            decidingId = null
                            muatTransaksi()
                        }
                    },
                    enabled = rejectReason.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444), contentColor = Color.White),
                ) { Text("Tolak Transaksi", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { confirmReject = null }) {
                    Text("Batal", color = KyoraMutedForeground)
                }
            },
        )
    }
}
