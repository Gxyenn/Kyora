package com.kyora.app.ui.components

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.kyora.app.KyoraApplication
import com.kyora.app.data.ImageUpload
import com.kyora.app.data.PremiumInfo
import com.kyora.app.data.PremiumRequest
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Warna emas khas Premium. */
val WarnaPremium = Color(0xFFF5B301)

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

private fun tanggal(ms: Long): String =
    SimpleDateFormat("d MMM yyyy, HH:mm", Locale("id", "ID")).format(Date(ms))

/** Satu baris keuntungan Premium. */
@Composable
private fun BarisBenefit(judul: String, isi: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
        Icon(KyoraIcons.Verified, null, tint = WarnaPremium, modifier = Modifier.size(16.dp).padding(top = 1.dp))
        Spacer(Modifier.width(8.dp))
        Column {
            Text(judul, color = KyoraForeground, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
            Text(isi, color = KyoraMutedForeground, fontSize = 11.sp, lineHeight = 15.sp)
        }
    }
}

/**
 * Panel **Kyora Premium**: keuntungan, QRIS Rp5.000, unggah bukti bayar, lalu menunggu approve
 * Developer utama. Setelah di-approve, premium aktif 30 hari (diperpanjang bila beli lagi).
 */
@Composable
fun PremiumSheet(onDismiss: () -> Unit) {
    val repo = KyoraApplication.repo
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var info by remember { mutableStateOf<PremiumInfo?>(null) }
    var galat by remember { mutableStateOf<String?>(null) }
    var bukti by remember { mutableStateOf<String?>(null) }
    var sibuk by remember { mutableStateOf(false) }
    var pesan by remember { mutableStateOf<String?>(null) }

    suspend fun muat() {
        repo.cloud.premiumInfo()
            .onSuccess { info = it; galat = null }
            .onFailure { galat = it.message ?: "Gagal memuat info Premium" }
    }
    LaunchedEffect(Unit) { muat() }

    val pilih = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            sibuk = true
            pesan = "Mengunggah bukti…"
            ImageUpload.upload(context, uri, repo.cloud)
                .onSuccess { bukti = it; pesan = null }
                .onFailure { pesan = it.message ?: "Unggahan gagal" }
            sibuk = false
        }
    }

    KyoraSheet(onDismiss = onDismiss, latarKyora = true) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(WarnaPremium.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) { Icon(KyoraIcons.Verified, null, tint = WarnaPremium, modifier = Modifier.size(22.dp)) }
            Spacer(Modifier.width(10.dp))
            Column {
                Text("Kyora Premium", color = KyoraForeground, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                Text("Rp5.000 / 30 hari", color = WarnaPremium, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(12.dp))
        BarisBenefit("3× lipat XP per menit", "Naik level jauh lebih cepat setiap menonton.")
        BarisBenefit("Badge PREMIUM custom", "Atur warna, bentuk, dan tema pita sendiri di Pengaturan Profil.")
        BarisBenefit("Centang custom", "Centang di samping nama dengan warna pilihanmu — seperti moderator, tanpa panel admin.")
        BarisBenefit("Tampil di semua tempat", "Badge & centang ikut tampil di chat, komentar, dan Leaderboard.")
        Spacer(Modifier.height(12.dp))

        val i = info
        when {
            galat != null && i == null -> Text(galat!!, color = Color(0xFFF87171), fontSize = 11.5.sp)
            i == null -> Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = WarnaPremium, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
            }
            else -> {
                if (i.active) {
                    Text(
                        "Premium aktif sampai ${tanggal(i.until)}. Beli lagi untuk menambah 30 hari.",
                        color = Color(0xFF4ADE80), fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(10.dp))
                }
                if (i.pending) {
                    Text(
                        "Bukti pembayaranmu sudah terkirim dan sedang menunggu approve Developer utama.",
                        color = WarnaPremium, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                    )
                } else {
                    Text("1. Scan QRIS di bawah (nominal otomatis Rp5.000)", color = KyoraForeground, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    val qr = remember(i.qris) { bitmapQr(i.qris) }
                    if (qr != null) {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Column(
                                Modifier.clip(RoundedCornerShape(16.dp)).background(Color.White).padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Image(qr.asImageBitmap(), "QRIS Rp5.000", modifier = Modifier.size(220.dp))
                                Text("Gxyenn · Rp5.000", color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("2. Unggah screenshot bukti pembayaran", color = KyoraForeground, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    Box(
                        Modifier.fillMaxWidth().height(if (bukti != null) 160.dp else 64.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, WarnaPremium.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                            .clickable(enabled = !sibuk) { pilih.launch("image/*") },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (bukti != null) {
                            AsyncImage(bukti, "Bukti bayar", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth().height(160.dp))
                        } else {
                            Text(if (sibuk) "Mengunggah…" else "Pilih foto bukti", color = KyoraMutedForeground, fontSize = 12.sp)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            val url = bukti ?: return@Button
                            scope.launch {
                                sibuk = true
                                repo.cloud.premiumRequest(url)
                                    .onSuccess { pesan = "Terkirim! Tunggu approve Developer utama."; bukti = null; muat() }
                                    .onFailure { pesan = it.message ?: "Gagal mengirim" }
                                sibuk = false
                            }
                        },
                        enabled = bukti != null && !sibuk,
                        colors = ButtonDefaults.buttonColors(containerColor = WarnaPremium, contentColor = Color.Black),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                    ) { Text("Kirim & tunggu approve", fontWeight = FontWeight.Bold) }
                }
                pesan?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, color = KyoraMutedForeground, fontSize = 11.5.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

/** Daftar permintaan Premium untuk Developer utama: lihat bukti, Approve (+30 hari) atau Tolak. */
@Composable
fun DaftarPermintaanPremium(
    /** "pending", "approved", "rejected", atau "all". */
    status: String = "pending",
    /** `true` = Developer utama (Approve/Tolak); `false` = admin hanya melihat bukti. */
    bolehPutuskan: Boolean = true,
) {
    val repo = KyoraApplication.repo
    val scope = rememberCoroutineScope()
    var daftar by remember { mutableStateOf<List<PremiumRequest>?>(null) }
    var galat by remember { mutableStateOf<String?>(null) }
    var lihatBukti by remember { mutableStateOf<String?>(null) }

    suspend fun muat() {
        repo.cloud.premiumRequests(status)
            .onSuccess { daftar = it; galat = null }
            .onFailure { galat = it.message }
    }
    LaunchedEffect(status) { daftar = null; muat() }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        galat?.let { Text(it, color = Color(0xFFF87171), fontSize = 11.sp) }
        val d = daftar
        if (d == null) {
            Text("Memuat…", color = KyoraMutedForeground, fontSize = 11.sp)
        } else if (d.isEmpty()) {
            Text("Belum ada transaksi di sini.", color = KyoraMutedForeground, fontSize = 11.sp)
        } else d.forEach { r ->
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.05f)).padding(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AsyncImage(r.avatarUrl, null, contentScale = ContentScale.Crop, modifier = Modifier.size(34.dp).clip(CircleShape))
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(r.name, color = KyoraForeground, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "#${r.publicId} · Rp${r.amount} · ${tanggal(r.createdAt)}",
                            color = KyoraMutedForeground, fontSize = 10.sp,
                        )
                    }
                    TextButton(onClick = { lihatBukti = r.proofUrl }) { Text("Bukti", color = KyoraPrimary, fontSize = 11.sp) }
                }
                if (r.premiumUntil > System.currentTimeMillis()) {
                    Text("Masih premium sampai ${tanggal(r.premiumUntil)}", color = WarnaPremium, fontSize = 10.sp)
                }
                if (r.status != "pending") {
                    val ok = r.status == "approved"
                    Text(
                        if (ok) "Disetujui" else "Ditolak",
                        color = if (ok) Color(0xFF4ADE80) else Color(0xFFF87171),
                        fontSize = 10.5.sp, fontWeight = FontWeight.Bold,
                    )
                }
                // Bukti transaksi langsung terlihat sebagai pratinjau; ketuk untuk memperbesar.
                Spacer(Modifier.height(6.dp))
                AsyncImage(
                    r.proofUrl, "Bukti transaksi", contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(10.dp))
                        .clickable { lihatBukti = r.proofUrl },
                )
                if (bolehPutuskan && r.status == "pending") {
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { scope.launch { repo.cloud.premiumDecide(r.id, true).onFailure { galat = it.message }; muat() } },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF22C55E)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(38.dp),
                    ) { Text("Approve", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                    Button(
                        onClick = { scope.launch { repo.cloud.premiumDecide(r.id, false).onFailure { galat = it.message }; muat() } },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(38.dp),
                    ) { Text("Tolak", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                }
                }
            }
        }
    }

    lihatBukti?.let { url ->
        KyoraSheet(onDismiss = { lihatBukti = null }) {
            Text("Bukti pembayaran", color = KyoraForeground, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            AsyncImage(url, "Bukti", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth().height(420.dp))
            Spacer(Modifier.height(16.dp))
        }
    }
}


/**
 * **Pusat Premium** — layar khusus Developer utama untuk meninjau bukti transaksi dan
 * meng-approve Premium. Tab: Menunggu / Disetujui / Ditolak.
 */
@Composable
fun PusatPremiumScreen(onDismiss: () -> Unit) {
    var tab by remember { mutableStateOf(0) }
    val tabs = listOf("Menunggu" to "pending", "Disetujui" to "approved", "Ditolak" to "rejected")
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            Modifier.fillMaxWidth().fillMaxHeightSafe().background(Color(0xFF0E0B1F)).padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    KyoraIcons.ArrowBack, "Kembali", tint = KyoraForeground,
                    modifier = Modifier.size(24.dp).clickable { onDismiss() },
                )
                Spacer(Modifier.width(10.dp))
                Box(
                    Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(WarnaPremium.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) { Icon(KyoraIcons.Verified, null, tint = WarnaPremium, modifier = Modifier.size(20.dp)) }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("Pusat Premium", color = KyoraForeground, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Tinjau bukti transaksi & approve", color = KyoraMutedForeground, fontSize = 11.sp)
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                tabs.forEachIndexed { i, (label, _) ->
                    val aktif = tab == i
                    Box(
                        Modifier.clip(RoundedCornerShape(50))
                            .background(if (aktif) WarnaPremium else Color.White.copy(alpha = 0.06f))
                            .clickable { tab = i }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Text(
                            label, color = if (aktif) Color.Black else KyoraMutedForeground,
                            fontSize = 12.sp, fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                DaftarPermintaanPremium(status = tabs[tab].second, bolehPutuskan = true)
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

private fun Modifier.fillMaxHeightSafe(): Modifier = this.then(Modifier.fillMaxHeight())

/** Banner kuning **Unlock Premium** di Home — disembunyikan bila Premium sudah aktif. */
@Composable
fun BannerPremium(modifier: Modifier = Modifier) {
    val repo = KyoraApplication.repo
    val user = repo.currentUser ?: return
    if (user.premiumUntil > System.currentTimeMillis()) return
    var buka by remember { mutableStateOf(false) }
    val kilau = androidx.compose.animation.core.rememberInfiniteTransition(label = "kilauPremium")
    val geser by kilau.animateFloat(
        initialValue = -1f, targetValue = 2f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            androidx.compose.animation.core.tween(2600, easing = androidx.compose.animation.core.LinearEasing),
        ),
        label = "geser",
    )
    Box(
        modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(
                androidx.compose.ui.graphics.Brush.linearGradient(
                    listOf(Color(0xFFFFD54A), Color(0xFFF5B301), Color(0xFFE08A00)),
                ),
            )
            .clickable { buka = true },
    ) {
        // Kilau tipis yang menyapu banner.
        Box(
            Modifier.matchParentSize().background(
                androidx.compose.ui.graphics.Brush.linearGradient(
                    listOf(Color.Transparent, Color.White.copy(alpha = 0.35f), Color.Transparent),
                    start = androidx.compose.ui.geometry.Offset(geser * 900f, 0f),
                    end = androidx.compose.ui.geometry.Offset(geser * 900f + 260f, 260f),
                ),
            ),
        )
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(42.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) { Icon(KyoraIcons.Verified, null, tint = Color.White, modifier = Modifier.size(24.dp)) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Unlock Premium", color = Color(0xFF1A1200), fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    "3× XP · badge & centang custom · cuma Rp5.000/bulan",
                    color = Color(0xFF3A2A00), fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                )
            }
            Box(
                Modifier.clip(RoundedCornerShape(50)).background(Color(0xFF1A1200))
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            ) { Text("Beli", color = WarnaPremium, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold) }
        }
    }
    if (buka) PremiumSheet { buka = false }
}
