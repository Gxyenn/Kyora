package com.kyora.app.ui.components

import androidx.compose.foundation.layout.offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import com.kyora.app.ui.theme.KyoraCard
import androidx.compose.ui.draw.drawBehind
import android.graphics.Bitmap
import android.net.Uri
import android.content.ContentValues
import android.content.Context
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import com.kyora.app.ui.theme.KyoraAksiIsi
import com.kyora.app.ui.theme.KyoraPrimaryBrush
import com.kyora.app.ui.theme.cahayaLembut
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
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
import com.kyora.app.data.QrisSetting
import com.kyora.app.data.PremiumRequest
import com.kyora.app.data.PremiumSubscriber
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraBackground
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraGold
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Aksen Premium: putih lembut, dipakai untuk teks/tombol/ikon di Panel Transaksi & elemen netral. */
val WarnaPremium = Color(0xFFF5F4F8)

/** Latar kartu: kaca putih tipis tembus pandang, sama dengan kartu lain di aplikasi. */
private val KartuPremium = Color(0x1AFFFFFF)

/** Token aksen ungu khas Kyora untuk banner & tab Premium. */
private val UnguPremium = Color(0x667052E8)
private val UnguPremiumPekat = Color(0x4D5438C4)
private val UnguPremiumTerang = Color(0xFFB8A6FF)
private val UnguPremiumLatar = Color(0xFF23185E)
private val KartuPremiumUngu = Color(0x267052E8)
private val GarisPremiumUngu = Color(0x4DA794FF)

private enum class LangkahBeliPremium {
    PILIH_PAKET,
    PEMBAYARAN,
    BUKTI,
}

private enum class TabPremium(val label: String, val icon: ImageVector) {
    PAKET("Paket", KyoraIcons.Star),
    BENEFIT("Benefit", KyoraIcons.Verified),
    RIWAYAT("Riwayat", KyoraIcons.History),
}

private data class BenefitPremiumItem(
    val id: String,
    val icon: ImageVector,
    val judul: String,
    val ringkas: String,
    val detail: String,
)

private val daftarBenefitData = listOf(
    BenefitPremiumItem(
        id = "kyrstal",
        icon = KyoraIcons.Gift,
        judul = "Bonus Kyrstal",
        ringkas = "Tiap pembelian paket memberi Kyrstal untuk gacha border.",
        detail = "Bonus masuk otomatis saat pembayaranmu disetujui: 1 minggu 500, 1 bulan 1.000, 2 bulan 3.500, 4 bulan 6.500, 6 bulan 10.000, 1 tahun 20.000 Kyrstal. Premium dari gift atau giveaway tidak mendapat bonus ini. Kyrstal dipakai di Gacha Border (1× = 100, 10× = 1.000).",
    ),
    BenefitPremiumItem(
        id = "xp",
        icon = KyoraIcons.Speed,
        judul = "3× lipat XP per menit",
        ringkas = "Naik level jauh lebih cepat setiap menonton anime.",
        detail = "Normalnya kamu mendapat 100 XP per menit menonton. Dengan Premium, perolehan naik menjadi 300 XP per menit sehingga progres level dan peringkatmu melaju 3× lebih cepat.",
    ),
    BenefitPremiumItem(
        id = "popup",
        icon = KyoraIcons.ChatBubble,
        judul = "Popup chat kecil",
        ringkas = "Chat melayang di atas aplikasi, lengkap dengan angka pesan baru.",
        detail = "Khusus Premium. Aktifkan di Chat Manager → Pengaturan Chat. Popup kecil bisa digeser, dibuka-tutup sendiri, dan tetap menampilkan jumlah pesan baru walau kamu sedang menonton anime.",
    ),
    BenefitPremiumItem(
        id = "latar",
        icon = KyoraIcons.Image,
        judul = "Background profil",
        ringkas = "Pasang banner gambar, GIF, atau video di profilmu.",
        detail = "Buka Pengaturan Profil → ikon banner untuk mengunggah gambar, GIF, atau MP4 (di bawah 10 MB) sebagai background profil. Atur ukuran, posisi, dan efek blur; banner tampil di profilmu untuk semua orang. Pengguna biasa tidak bisa memasang banner.",
    ),
    BenefitPremiumItem(
        id = "fotogif",
        icon = KyoraIcons.Image,
        judul = "Foto profil GIF",
        ringkas = "Pasang foto profil GIF beranimasi, termasuk GIF dari Google.",
        detail = "Pengguna biasa hanya bisa memakai foto profil gambar statis. Dengan Premium kamu bisa memasang GIF sebagai foto profil di Pengaturan Profil (di bawah 10 MB) dan animasinya tampil di chat, komentar, dan profil publik.",
    ),
    BenefitPremiumItem(
        id = "komentar",
        icon = KyoraIcons.Comment,
        judul = "Komentar 15 per episode",
        ringkas = "Batas komentar per episode naik dari 5 menjadi 15.",
        detail = "Pengguna biasa dibatasi 5 komentar per episode; khusus Premium batasnya menjadi 15 komentar per episode, termasuk balasan.",
    ),
    BenefitPremiumItem(
        id = "centang",
        icon = KyoraIcons.CheckCircle,
        judul = "Centang custom",
        ringkas = "Centang di samping nama, warnanya bisa kamu ganti.",
        detail = "Tambahkan ikon centang terverifikasi di samping username dengan palet warna khusus Premium yang bisa diganti kapan saja.",
    ),
    BenefitPremiumItem(
        id = "tampil",
        icon = KyoraIcons.Star,
        judul = "Tampil di semua tempat",
        ringkas = "Centang ikut tampil di chat, komentar, dan Leaderboard.",
        detail = "Identitas Premium-mu otomatis sinkron di Global Chat, kolom komentar episode, halaman profil publik, hingga papan peringkat Leaderboard.",
    ),
)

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


/**
 * Border kilau ungu spesial: garis tipis dengan kilatan lavender yang menyapu pelan.
 * Dipakai hanya pada elemen penting/terpilih; elemen lain dibuat tanpa border.
 */
@Composable
internal fun Modifier.borderKilau(shape: Shape, lebar: Dp = 1.2.dp): Modifier {
    val transisi = rememberInfiniteTransition(label = "kilauBorder")
    val geser by transisi.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
        label = "geserKilauBorder",
    )
    val x = geser * 1600f - 400f
    return this.border(
        lebar,
        Brush.linearGradient(
            colors = listOf(
                UnguPremium.copy(alpha = 0.35f),
                UnguPremiumTerang.copy(alpha = 0.95f),
                Color.White.copy(alpha = 0.95f),
                UnguPremiumTerang.copy(alpha = 0.95f),
                UnguPremium.copy(alpha = 0.35f),
            ),
            start = Offset(x, 0f),
            end = Offset(x + 400f, 300f),
            tileMode = TileMode.Clamp,
        ),
        shape,
    )
}


/* ══════════════════════════════════════════════════════════════════════════════════════════
 *  GAYA SOFT AMBIENT GLOW untuk halaman Premium
 *   - Soft glow      : pancaran ungu lembut di sekeliling elemen penting ([cahayaLembut]).
 *   - Ambient light  : seberkas cahaya ungu dari sudut kiri-atas yang menyinari permukaan panel.
 *   - Subtle gradient: tombol berubah halus dari ungu ke violet ([KyoraPrimaryBrush]).
 *   - Soft shadow    : bayangan menyebar tanpa tepi keras (bukan elevation).
 *   - Bloom          : kilau putih tipis di tepi atas tombol, menyatu dengan latar.
 * ══════════════════════════════════════════════════════════════════════════════════════════ */

/** Gradien halus ungu → violet untuk indikator aktif (sedikit tembus pandang). */
private val GradienLembut: Brush
    get() = Brush.linearGradient(
        listOf(Color(0xFF857FFD).copy(alpha = 0.90f), KyoraAksiIsi.copy(alpha = 0.85f)),
    )

/** Panel kaca dengan cahaya ambient: glow tipis di luar + sinar ungu dari kiri-atas di dalam. */
@Composable
private fun Modifier.panelAmbien(bentuk: Shape = RoundedCornerShape(24.dp)): Modifier = this
    .clip(bentuk)
    .background(KartuPremium)
    .drawBehind {
        drawRect(
            Brush.radialGradient(
                0f to KyoraPrimary.copy(alpha = 0.16f),
                0.6f to KyoraPrimary.copy(alpha = 0.05f),
                1f to Color.Transparent,
                center = Offset(size.width * 0.12f, 0f),
                radius = size.width * 0.95f,
            ),
        )
    }

/** Tombol utama: gradien ungu → violet, glow menyebar, dan bloom putih tipis di tepi atas. */
@Composable
private fun TombolGlow(
    teks: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    ikon: ImageVector? = null,
) {
    val bentuk = RoundedCornerShape(50)
    Box(
        modifier
            .fillMaxWidth()
            .height(52.dp)
            .then(
                if (enabled) Modifier.cahayaLembut(KyoraPrimary, jangkauan = 18.dp, intensitas = 0.30f, geserY = 6.dp)
                else Modifier,
            )
            .clip(bentuk)
            .background(if (enabled) KyoraPrimaryBrush else SolidColor(Color.White.copy(alpha = 0.08f)))
            .drawBehind {
                if (enabled) {
                    drawRect(
                        Brush.verticalGradient(
                            0f to Color.White.copy(alpha = 0.20f),
                            0.55f to Color.Transparent,
                        ),
                    )
                }
            }
            .clickable(enabled = enabled && !loading, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (loading) {
                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
            } else if (ikon != null) {
                Icon(ikon, null, tint = if (enabled) Color.White else KyoraMutedForeground, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(
                teks,
                color = if (enabled) Color.White else KyoraMutedForeground,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.ExtraBold,
            )
        }
    }
}

/** Tombol sekunder kaca ungu lembut (mis. Download QRIS), dengan glow yang jauh lebih tipis. */
@Composable
private fun TombolKaca(
    teks: String,
    ikon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
) {
    Box(
        modifier
            .fillMaxWidth()
            .height(48.dp)
            .cahayaLembut(KyoraPrimary, jangkauan = 12.dp, intensitas = 0.10f, geserY = 4.dp)
            .clip(RoundedCornerShape(50))
            .background(KyoraPrimary.copy(alpha = 0.14f))
            .clickable(enabled = !loading, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (loading) {
                CircularProgressIndicator(color = UnguPremiumTerang, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
            } else {
                Icon(ikon, null, tint = UnguPremiumTerang, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(8.dp))
            Text(teks, color = UnguPremiumTerang, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/** Indikator 3 langkah: Paket → Bayar → Bukti. Langkah aktif menyala lembut, yang selesai bercentang. */
@Composable
private fun IndikatorLangkah(langkah: LangkahBeliPremium) {
    val judul = listOf("Paket", "Bayar", "Bukti")
    val aktif = langkah.ordinal
    Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), verticalAlignment = Alignment.Top) {
        judul.forEachIndexed { idx, label ->
            val selesai = idx < aktif
            val sekarang = idx == aktif
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier
                        .size(30.dp)
                        .then(
                            if (sekarang) Modifier.cahayaLembut(KyoraPrimary, jangkauan = 12.dp, intensitas = 0.40f, geserY = 0.dp)
                            else Modifier,
                        )
                        .clip(CircleShape)
                        .background(if (selesai || sekarang) KyoraPrimaryBrush else SolidColor(Color.White.copy(alpha = 0.10f))),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        if (selesai) "✓" else "${idx + 1}",
                        color = if (selesai || sekarang) Color.White else KyoraMutedForeground,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    label,
                    color = if (sekarang) KyoraForeground else KyoraMutedForeground,
                    fontSize = 11.sp,
                    fontWeight = if (sekarang) FontWeight.ExtraBold else FontWeight.Medium,
                )
            }
            if (idx < judul.lastIndex) {
                Box(
                    Modifier
                        .weight(1f)
                        .padding(top = 14.dp, start = 8.dp, end = 8.dp)
                        .height(2.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (idx < aktif) KyoraPrimaryBrush else SolidColor(Color.White.copy(alpha = 0.10f))),
                )
            }
        }
    }
}

/**
 * Simpan gambar QRIS ke galeri (Pictures/Kyora). Android 10+ memakai MediaStore tanpa izin;
 * Android 8–9 memakai insertImage dan butuh izin tulis penyimpanan (gagal → mengembalikan false).
 */
private fun simpanQrisKeGaleri(context: Context, bitmap: Bitmap, nama: String): Boolean = runCatching {
    if (Build.VERSION.SDK_INT >= 29) {
        val nilai = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "$nama.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Kyora")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, nilai)
            ?: return@runCatching false
        val tertulis = resolver.openOutputStream(uri)?.use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) } ?: false
        nilai.clear()
        nilai.put(MediaStore.Images.Media.IS_PENDING, 0)
        resolver.update(uri, nilai, null, null)
        tertulis
    } else {
        @Suppress("DEPRECATION")
        MediaStore.Images.Media.insertImage(context.contentResolver, bitmap, nama, "QRIS Kyora Premium") != null
    }
}.getOrDefault(false)

/** Bar tab bulat bergaya pil kaca Kyora di dalam halaman Premium. */
@Composable
private fun TabPremiumBar(
    tabs: List<TabPremium>,
    aktif: TabPremium,
    onPilih: (TabPremium) -> Unit,
) {
    TabPilKaca(
        items = tabs.map { it.label to it.icon },
        aktifIndex = tabs.indexOf(aktif),
        onPilih = { onPilih(tabs[it]) },
    )
}

/**
 * Tab pil kaca berkilau ungu — satu komponen untuk halaman Premium dan Panel Transaksi,
 * supaya gayanya selalu sama.
 */
@Composable
private fun TabPilKaca(
    items: List<Pair<String, ImageVector>>,
    aktifIndex: Int,
    onPilih: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val kilauTab = rememberInfiniteTransition(label = "kilauTabPremium")
    val geserTab by kilauTab.animateFloat(
        initialValue = -1f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(tween(2800, easing = LinearEasing)),
        label = "geserTabPremium",
    )
    val bentukPil = RoundedCornerShape(18.dp)
    androidx.compose.foundation.layout.BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(KyoraCard)
            .padding(5.dp)
            .height(58.dp),
    ) {
        val lebar = maxWidth / items.size
        // Satu pil yang meluncur membal ke tab terpilih.
        val posisi by androidx.compose.animation.core.animateDpAsState(
            targetValue = lebar * aktifIndex.coerceAtLeast(0),
            animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.72f, stiffness = 380f),
            label = "posisiTabPremium",
        )
        Box(
            Modifier
                .offset(x = posisi)
                .width(lebar)
                .height(58.dp)
                .cahayaLembut(KyoraPrimary, jangkauan = 8.dp, intensitas = 0.30f, geserY = 3.dp)
                .clip(bentukPil)
                .background(GradienLembut)
                .drawBehind {
                    drawRect(
                        Brush.linearGradient(
                            listOf(Color.Transparent, Color.White.copy(alpha = 0.16f), Color.Transparent),
                            start = Offset(geserTab * size.width, 0f),
                            end = Offset(geserTab * size.width + size.width * 0.5f, size.height),
                        ),
                    )
                },
        )
        Row {
            items.forEachIndexed { idx, (label, icon) ->
                val terpilih = idx == aktifIndex
                val warna by animateColorAsState(
                    targetValue = if (terpilih) Color.White else KyoraMutedForeground,
                    animationSpec = tween(220),
                    label = "warnaTabPremium",
                )
                val skala by androidx.compose.animation.core.animateFloatAsState(
                    targetValue = if (terpilih) 1.18f else 1f,
                    animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.45f),
                    label = "skalaTabPremium",
                )
                Column(
                    Modifier
                        .width(lebar)
                        .height(58.dp)
                        .clip(bentukPil)
                        .clickable { onPilih(idx) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                ) {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = warna,
                        modifier = Modifier.size(18.dp).graphicsLayer { scaleX = skala; scaleY = skala },
                    )
                    Text(
                        label,
                        color = warna,
                        fontSize = 11.5.sp,
                        fontWeight = if (terpilih) FontWeight.ExtraBold else FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** Chip filter pil: aktif = gradien ungu Premium, tidak aktif = kaca tipis. */
@Composable
private fun ChipFilterPremium(label: String, aktif: Boolean, onClick: () -> Unit) {
    val bentuk = RoundedCornerShape(50)
    val warnaTeks by animateColorAsState(
        targetValue = if (aktif) Color.White else KyoraMutedForeground,
        animationSpec = tween(220),
        label = "warnaChipPremium",
    )
    Box(
        Modifier
            .clip(bentuk)
            .then(
                if (aktif) Modifier.background(GradienLembut)
                else Modifier.background(Color(0x14FFFFFF)),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = warnaTeks,
            fontSize = 11.5.sp,
            fontWeight = if (aktif) FontWeight.ExtraBold else FontWeight.SemiBold,
        )
    }
}

/** Chip ringkas benefit di dalam kartu paket saat diklik. */
@Composable
private fun ChipBenefitMini(teks: String) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(UnguPremium.copy(alpha = 0.22f))
            .padding(horizontal = 10.dp, vertical = 5.dp),
    ) {
        Text(
            teks,
            color = UnguPremiumTerang,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

/** Kartu paket: sudut lebih bulat, aksen ungu lembut saat dipilih, dan langsung menampilkan benefit ketika diklik. */
@Composable
private fun KartuPaket(
    pkg: PremiumPackage,
    terpilih: Boolean,
    onClick: () -> Unit,
    onLihatSemuaBenefit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bentuk = RoundedCornerShape(22.dp)
    val hemat = pkg.durationDays >= 360
    Column(
        modifier
            .fillMaxWidth()
            .then(
                if (terpilih) Modifier.cahayaLembut(KyoraPrimary, jangkauan = 16.dp, intensitas = 0.16f, geserY = 6.dp)
                else Modifier,
            )
            .clip(bentuk)
            .background(
                if (terpilih) {
                    Brush.linearGradient(
                        listOf(
                            UnguPremium.copy(alpha = 0.24f),
                            UnguPremiumPekat.copy(alpha = 0.16f),
                        ),
                    )
                } else {
                    Brush.linearGradient(listOf(KartuPremium, Color(0x10FFFFFF)))
                },
            )
            .then(
                if (terpilih) Modifier.drawBehind {
                    drawRect(
                        Brush.radialGradient(
                            0f to KyoraPrimary.copy(alpha = 0.18f),
                            1f to Color.Transparent,
                            center = Offset(size.width * 0.10f, 0f),
                            radius = size.width * 0.85f,
                        ),
                    )
                } else Modifier,
            )
            .then(if (terpilih) Modifier.borderKilau(bentuk, 1.5.dp) else Modifier)
            .animateContentSize(animationSpec = tween(260, easing = FastOutSlowInEasing))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(
                        if (terpilih) UnguPremium.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.12f),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (terpilih) {
                    Box(
                        Modifier
                            .size(11.dp)
                            .clip(CircleShape)
                            .background(UnguPremiumTerang),
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(pkg.name, color = KyoraForeground, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                    if (hemat) {
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .background(KyoraGold.copy(alpha = 0.20f))
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            Text("Paling Hemat", color = KyoraGold, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text("${pkg.durationDays} hari · 3× EXP · +${com.kyora.app.data.formatAngka(com.kyora.app.data.bonusKyrstalPaket(pkg.durationDays).toLong())} Kyrstal", color = KyoraMutedForeground, fontSize = 11.5.sp)
            }
            Text(
                formatRupiah(pkg.price),
                color = if (terpilih) UnguPremiumTerang else KyoraForeground,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.ExtraBold,
            )
        }

        AnimatedVisibility(
            visible = terpilih,
            enter = fadeIn(tween(200)) + expandVertically(tween(240)),
            exit = fadeOut(tween(150)) + shrinkVertically(tween(200)),
        ) {
            Column(Modifier.padding(top = 12.dp)) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Color.White.copy(alpha = 0.10f)),
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "Yang kamu dapat di paket ${pkg.name}:",
                    color = KyoraForeground,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ChipBenefitMini("3× Lipat XP")
                    ChipBenefitMini("Centang Custom")
                    ChipBenefitMini("Aktif ${pkg.durationDays} Hari")
                    ChipBenefitMini("+${com.kyora.app.data.formatAngka(com.kyora.app.data.bonusKyrstalPaket(pkg.durationDays).toLong())} Kyrstal")
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    val perBulan = formatRupiah((pkg.price * 30f / pkg.durationDays).toInt()) + "/bln"
                    Text(
                        "Setara $perBulan · Durasi ditumpuk jika perpanjang",
                        color = KyoraMutedForeground,
                        fontSize = 11.sp,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Detail benefit →",
                        color = UnguPremiumTerang,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { onLihatSemuaBenefit() }
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
        }
    }
}

/** Satu baris keuntungan Premium yang bisa diklik untuk membuka detail benefit. */
@Composable
private fun BarisBenefit(
    item: BenefitPremiumItem,
    terbuka: Boolean,
    onClick: () -> Unit,
) {
    val bentuk = RoundedCornerShape(18.dp)
    val rotasiPanah by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (terbuka) 90f else 0f,
        animationSpec = tween(220),
        label = "rotasiPanahBenefit",
    )
    Column(
        Modifier
            .fillMaxWidth()
            .clip(bentuk)
            .background(if (terbuka) KartuPremiumUngu else Color(0x14FFFFFF))
            .animateContentSize(animationSpec = tween(240, easing = FastOutSlowInEasing))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(UnguPremium.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(item.icon, null, tint = UnguPremiumTerang, modifier = Modifier.size(17.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(item.judul, color = KyoraForeground, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(1.dp))
                Text(item.ringkas, color = KyoraMutedForeground, fontSize = 11.5.sp, lineHeight = 16.sp)
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                KyoraIcons.ChevronRight,
                contentDescription = null,
                tint = if (terbuka) UnguPremiumTerang else KyoraMutedForeground,
                modifier = Modifier
                    .size(18.dp)
                    .rotate(rotasiPanah),
            )
        }
        AnimatedVisibility(
            visible = terbuka,
            enter = fadeIn(tween(180)) + expandVertically(tween(220)),
            exit = fadeOut(tween(140)) + shrinkVertically(tween(180)),
        ) {
            Column(Modifier.padding(top = 10.dp, start = 46.dp)) {
                Text(
                    item.detail,
                    color = KyoraForeground.copy(alpha = 0.90f),
                    fontSize = 11.5.sp,
                    lineHeight = 17.sp,
                )
            }
        }
    }
}

@Composable
private fun DaftarBenefitPremium() {
    var terbukaId by remember { mutableStateOf<String?>(daftarBenefitData.firstOrNull()?.id) }
    val bentukKartu = RoundedCornerShape(22.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(bentukKartu)
            .background(KartuPremium)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column {
            Text("Benefit Kyora Premium", color = KyoraForeground, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(2.dp))
            Text(
                "Ketuk setiap item untuk melihat detail keuntungannya.",
                color = KyoraMutedForeground,
                fontSize = 11.5.sp,
            )
        }
        daftarBenefitData.forEach { item ->
            BarisBenefit(
                item = item,
                terbuka = terbukaId == item.id,
                onClick = { terbukaId = if (terbukaId == item.id) null else item.id },
            )
        }
        Text(
            "Semua paket punya benefit yang sama. Beda hanya di harga, durasi aktif, dan total EXP.",
            color = KyoraMutedForeground,
            fontSize = 11.sp,
            lineHeight = 15.sp,
        )
    }
}

/**
 * Banner Premium di halaman Home — ukuran & proporsi menyamai banner Global Chat (`ChatTicker`),
 * memakai animasi shimmer & aurora ungu khas Kyora, dan langsung membuka halaman Premium saat ditekan.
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
        animationSpec = infiniteRepeatable(tween(3200, easing = LinearEasing)),
        label = "geser",
    )
    val putar by kilau.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing)),
        label = "putarPremium",
    )
    // Denyut pelan untuk cahaya ikon, kelip bintang, dan tombol.
    val denyut by kilau.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1300), RepeatMode.Reverse),
        label = "denyut",
    )

    // Palet pekat khusus banner ini: tiga warna Premium di atas sengaja transparan (untuk chip),
    // sehingga banner terlihat pucat; di sini ungu kebiruan Kyora dipakai penuh.
    val ungu = Color(0xFF7052E8)
    val unguGelap = Color(0xFF4A52C9)
    val bentuk = RoundedCornerShape(24.dp)
    Column(
        modifier
            .fillMaxWidth()
            .clip(bentuk)
            .background(KyoraCard)
            .background(
                Brush.linearGradient(
                    listOf(ungu.copy(alpha = 0.62f), unguGelap.copy(alpha = 0.30f), KyoraCard.copy(alpha = 0.10f)),
                ),
            )
            .drawBehind {
                // Pendar besar di pojok kiri atas, ikut berdenyut.
                drawCircle(
                    Brush.radialGradient(
                        listOf(UnguPremiumTerang.copy(alpha = 0.16f + 0.14f * denyut), Color.Transparent),
                        center = Offset(size.width * 0.12f, 0f),
                        radius = size.width * 0.6f,
                    ),
                    radius = size.width * 0.6f,
                    center = Offset(size.width * 0.12f, 0f),
                )
                // Bintang kecil yang berkelip bergantian.
                listOf(
                    0.22f to 0.18f, 0.40f to 0.70f, 0.58f to 0.14f, 0.70f to 0.62f,
                    0.84f to 0.24f, 0.95f to 0.78f, 0.30f to 0.40f,
                ).forEachIndexed { i, (x, y) ->
                    val t = if (i % 2 == 0) denyut else 1f - denyut
                    val pusat = Offset(size.width * x, size.height * y)
                    val r = (2f + 3.5f * t).dp.toPx()
                    val warna = Color.White.copy(alpha = 0.12f + 0.62f * t)
                    drawLine(warna, Offset(pusat.x - r, pusat.y), Offset(pusat.x + r, pusat.y), 1.1.dp.toPx())
                    drawLine(warna, Offset(pusat.x, pusat.y - r), Offset(pusat.x, pusat.y + r), 1.1.dp.toPx())
                }
                // Pita kilap yang menyapu dari kiri ke kanan.
                drawRect(
                    Brush.linearGradient(
                        listOf(Color.Transparent, Color.White.copy(alpha = 0.20f), Color.Transparent),
                        start = Offset(geser * size.width, 0f),
                        end = Offset(geser * size.width + size.width * 0.30f, size.height),
                    ),
                )
            }
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 13.dp),
    ) {
    val dimens = com.kyora.app.ui.theme.LocalKyoraDimens.current
    val medaliLuar = if (dimens.kompak) 46.dp else 54.dp
    val medaliCincin = if (dimens.kompak) 42.dp else 48.dp
    val medaliInti = if (dimens.kompak) 35.dp else 40.dp
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Medali: cincin berputar + pendar berdenyut + ikon centang bergoyang.
            Box(Modifier.size(medaliLuar), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .size(medaliLuar)
                        .graphicsLayer {
                            scaleX = 0.9f + 0.18f * denyut
                            scaleY = 0.9f + 0.18f * denyut
                            alpha = 0.50f - 0.28f * denyut
                        }
                        .clip(CircleShape)
                        .background(UnguPremiumTerang),
                )
                Box(
                    Modifier
                        .size(medaliCincin)
                        .graphicsLayer { rotationZ = putar * 360f }
                        .drawBehind {
                            drawCircle(
                                Brush.sweepGradient(
                                    listOf(
                                        UnguPremiumTerang,
                                        UnguPremiumTerang.copy(alpha = 0.10f),
                                        Color.White,
                                        UnguPremiumTerang.copy(alpha = 0.10f),
                                        UnguPremiumTerang,
                                    ),
                                ),
                                radius = size.minDimension / 2f - 1.5.dp.toPx(),
                                style = Stroke(2.5.dp.toPx()),
                            )
                        },
                )
                Box(
                    Modifier
                        .size(medaliInti)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(Color(0xFF8A92FF), unguGelap))),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        KyoraIcons.Verified,
                        null,
                        tint = Color.White,
                        modifier = Modifier.size(if (dimens.kompak) 20.dp else 23.dp).graphicsLayer { rotationZ = -8f + 16f * denyut },
                    )
                }
            }
            Spacer(Modifier.width(if (dimens.kompak) 10.dp else 12.dp))
            Column(Modifier.weight(1f)) {
                if (aktif) {
                    Text(
                        "Kamu sedang Premium",
                        color = KyoraForeground,
                        fontSize = if (dimens.kompak) 14.sp else 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    TeksKilau("Unlock Kyora Premium", fontSize = if (dimens.kompak) 14.sp else 15.sp)
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    if (sisa != null) "Sisa $sisa" else "Mulai Rp5.000 · semua fitur terbuka",
                    color = Color.White.copy(alpha = 0.82f),
                    fontSize = if (dimens.kompak) 11.sp else 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Row(
                Modifier
                    .graphicsLayer {
                        scaleX = 1f + 0.06f * denyut
                        scaleY = 1f + 0.06f * denyut
                    }
                    .clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(listOf(Color.White, Color(0xFFD9DDFF))))
                    .padding(start = if (dimens.kompak) 11.dp else 14.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    if (aktif) "Tambah" else "Beli",
                    color = unguGelap,
                    fontSize = if (dimens.kompak) 11.5.sp else 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    softWrap = false,
                )
                Icon(KyoraIcons.ChevronRight, null, tint = unguGelap, modifier = Modifier.size(16.dp))
            }
        }
        if (!aktif) {
            // Benefit utama sekilas, supaya alasan membelinya langsung terbaca.
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf(
                    KyoraIcons.Speed to "3× XP",
                    KyoraIcons.CheckCircle to "Centang custom",
                    KyoraIcons.Image to "Background & GIF",
                    KyoraIcons.ChatBubble to "Popup chat",
                    KyoraIcons.Comment to "15 komentar",
                    KyoraIcons.Gift to "Bonus Kyrstal",
                ).forEach { (ikon, label) ->
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.13f))
                            .padding(start = 7.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(ikon, null, tint = UnguPremiumTerang, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(label, color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }
        }
    }
}

/**
 * Halaman pembelian **Kyora Premium** (full-screen, bukan popup):
 * 1. Tab bulat Paket / Benefit / Riwayat dengan kartu interaktif (klik paket/item untuk melihat benefit).
 * 2. Pembayaran QRIS dinamis sesuai paket; terdeteksi otomatis.
 * 3. Status Menunggu Verifikasi hingga disetujui Developer Utama di Panel Transaksi.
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
    var tabAktif by remember { mutableStateOf(TabPremium.PAKET) }
    var selectedPkg by remember { mutableStateOf<PremiumPackage?>(null) }

    // State sesi QRIS dinamis
    var checkoutLoading by remember { mutableStateOf(false) }
    var checkoutError by remember { mutableStateOf<String?>(null) }
    var checkout by remember { mutableStateOf<PremiumCheckout?>(null) }

    // State unduh QRIS ke galeri
    var menyimpanQris by remember { mutableStateOf(false) }
    var qrisTersimpan by remember { mutableStateOf(false) }

    // Unggah bukti bayar — transaksi menunggu keputusan Developer Utama.
    var buktiUri by remember { mutableStateOf<Uri?>(null) }
    var buktiCatatan by remember { mutableStateOf("") }
    var buktiLoading by remember { mutableStateOf(false) }
    var buktiError by remember { mutableStateOf<String?>(null) }
    val pilihBukti = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            buktiUri = uri
            buktiError = null
        }
    }

    suspend fun muatInfo() {
        loadingInfo = true
        repo.cloud.premiumInfo()
            .onSuccess { res ->
                info = res
                errorInfo = null
                if (selectedPkg == null && res.packages.isNotEmpty()) {
                    selectedPkg = res.packages.first()
                }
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

    suspend fun kirimBukti(pkg: PremiumPackage) {
        val uri = buktiUri
        if (uri == null) {
            buktiError = "Pilih gambar bukti bayar dulu"
            return
        }
        buktiLoading = true
        buktiError = null
        val unggah = ImageUpload.uploadBukti(context, uri, repo.cloud)
        if (unggah.isFailure) {
            buktiError = unggah.exceptionOrNull()?.message ?: "Gagal mengunggah bukti bayar"
            buktiLoading = false
            return
        }
        repo.cloud.kirimBuktiPremium(
            packageId = pkg.id,
            proofUrl = unggah.getOrThrow(),
            checkoutId = checkout?.checkoutId.orEmpty(),
            note = buktiCatatan.trim(),
        ).onSuccess {
            buktiUri = null
            buktiCatatan = ""
            checkout = null
            langkah = LangkahBeliPremium.PILIH_PAKET
            Toast.makeText(context, "Bukti terkirim. Menunggu verifikasi Developer Utama.", Toast.LENGTH_LONG).show()
            muatInfo()
        }.onFailure {
            buktiError = it.message ?: "Gagal mengirim bukti bayar"
        }
        buktiLoading = false
    }

    suspend fun buatQrisDinamis(pkg: PremiumPackage) {
        checkoutLoading = true
        checkoutError = null
        checkout = null
        qrisTersimpan = false
        repo.cloud.premiumCheckout(pkg.id)
            .onSuccess {
                checkout = it
                com.kyora.app.data.PremiumRayakan.menunggu = true
            }
            .onFailure {
                checkoutError = it.message ?: "Gagal membuat QRIS dinamis"
            }
        checkoutLoading = false
    }

    LaunchedEffect(Unit) { muatInfo() }

    // Hitung mundur QRIS + pantau sampai pembayaran terdeteksi server.
    var sisaDetik by remember { mutableStateOf(0L) }
    LaunchedEffect(checkout?.checkoutId) {
        val co = checkout ?: return@LaunchedEffect
        val awal = info?.history?.map { it.id }?.toSet().orEmpty()
        var detik = 0
        while (true) {
            sisaDetik = ((co.expiresAt - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L)
            if (sisaDetik == 0L) break
            delay(1_000L)
            if (++detik % 5 == 0) {
                val baru = repo.cloud.premiumInfo().getOrNull() ?: continue
                if (baru.history.any { it.status == "approved" && it.id !in awal }) {
                    info = baru
                    runCatching { repo.sinkronkanIdentitas() }
                    checkout = null
                    langkah = LangkahBeliPremium.PILIH_PAKET
                    Toast.makeText(context, "Pembayaran diterima, Premium aktif", Toast.LENGTH_LONG).show()
                    break
                }
            }
        }
    }

    // Mundur satu langkah: Upload Bukti → Pembayaran → Pilih Paket → keluar.
    fun mundurSatuLangkah() {
        when (langkah) {
            LangkahBeliPremium.BUKTI -> {
                langkah = LangkahBeliPremium.PEMBAYARAN
                buktiError = null
            }
            LangkahBeliPremium.PEMBAYARAN -> {
                langkah = LangkahBeliPremium.PILIH_PAKET
                checkoutError = null
            }
            LangkahBeliPremium.PILIH_PAKET -> onBack()
        }
    }
    BackHandler(enabled = langkah != LangkahBeliPremium.PILIH_PAKET) { mundurSatuLangkah() }

    Column(
        Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
    ) {
        KyoraTopBar(
            title = when (langkah) {
                LangkahBeliPremium.PILIH_PAKET -> "Kyora Premium"
                LangkahBeliPremium.PEMBAYARAN -> "Pembayaran QRIS"
                LangkahBeliPremium.BUKTI -> "Kirim Bukti Bayar"
            },
            subtitle = if (langkah != LangkahBeliPremium.PILIH_PAKET) {
                selectedPkg?.let { "Paket ${it.name} · ${formatRupiah(it.price)}" }
            } else {
                "Pilih paket & aktifkan fitur Premium"
            },
            onBack = { mundurSatuLangkah() },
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
                            CircularProgressIndicator(color = UnguPremiumTerang, strokeWidth = 2.5.dp, modifier = Modifier.size(30.dp))
                            Spacer(Modifier.height(10.dp))
                            Text("Memuat informasi Premium…", color = KyoraMutedForeground, fontSize = 12.sp)
                        }
                    }
                }
                errorInfo != null && i == null -> {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color(0xFFEF4444).copy(alpha = 0.12f))
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(errorInfo!!, color = Color(0xFFF87171), fontSize = 12.5.sp, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(12.dp))
                        Button(
                            shape = RoundedCornerShape(50),
                            onClick = { scope.launch { muatInfo() } },
                            colors = ButtonDefaults.buttonColors(containerColor = UnguPremium, contentColor = Color.White),
                        ) { Text("Coba Lagi", fontWeight = FontWeight.Bold) }
                    }
                }
                i != null -> {
                    // Status aktif saat ini (jika sudah Premium)
                    if (i.active) {
                        val bentukAktif = RoundedCornerShape(22.dp)
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clip(bentukAktif)
                                .background(Color(0xFF22C55E).copy(alpha = 0.14f))
                                .padding(16.dp),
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

                    if (langkah == LangkahBeliPremium.BUKTI) {
                        // LANGKAH 3: unggah bukti bayar — transaksi masuk antrean Developer Utama.
                        val pkg = selectedPkg
                        if (pkg == null) {
                            langkah = LangkahBeliPremium.PILIH_PAKET
                        } else {
                            IndikatorLangkah(langkah)
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .panelAmbien(RoundedCornerShape(22.dp))
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text("Kirim Bukti Pembayaran", color = KyoraForeground, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                                Text(
                                    "Paket ${pkg.name} · ${formatRupiah(pkg.price)}. Unggah tangkapan layar/foto bukti transfer. " +
                                        "Developer Utama akan menyetujui atau menolak beserta alasannya.",
                                    color = KyoraMutedForeground,
                                    fontSize = 11.5.sp,
                                    lineHeight = 16.sp,
                                )

                                val tampil = buktiUri
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .height(180.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color.White.copy(alpha = 0.06f))
                                        .clickable { pilihBukti.launch("image/*") },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (tampil != null) {
                                        AsyncImage(
                                            model = tampil,
                                            contentDescription = "Pratinjau bukti bayar",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.fillMaxSize().padding(6.dp),
                                        )
                                    } else {
                                        Text(
                                            "Ketuk untuk memilih gambar bukti bayar",
                                            color = KyoraMutedForeground,
                                            fontSize = 12.sp,
                                            textAlign = TextAlign.Center,
                                        )
                                    }
                                }

                                TombolKaca(
                                    teks = if (tampil == null) "Pilih Gambar Bukti" else "Ganti Gambar Bukti",
                                    ikon = KyoraIcons.Image,
                                    onClick = { pilihBukti.launch("image/*") },
                                )

                                OutlinedTextField(
                                    value = buktiCatatan,
                                    onValueChange = { buktiCatatan = it.take(200) },
                                    placeholder = { Text("Catatan (opsional): nama pengirim, jam transfer…", fontSize = 12.sp) },
                                    singleLine = false,
                                    maxLines = 3,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = Color.Transparent,
                                        unfocusedBorderColor = Color.Transparent,
                                        focusedContainerColor = Color(0x14FFFFFF),
                                        unfocusedContainerColor = Color(0x14FFFFFF),
                                        focusedTextColor = KyoraForeground,
                                        unfocusedTextColor = KyoraForeground,
                                    ),
                                )

                                buktiError?.let {
                                    Text(it, color = Color(0xFFF87171), fontSize = 11.5.sp)
                                }
                            }

                            TombolGlow(
                                teks = if (buktiLoading) "Mengirim bukti…" else "Kirim Bukti Bayar",
                                enabled = buktiUri != null && !buktiLoading,
                                loading = buktiLoading,
                                onClick = { scope.launch { kirimBukti(pkg) } },
                            )
                            Text(
                                "Premium aktif setelah bukti disetujui Developer Utama.",
                                color = KyoraMutedForeground,
                                fontSize = 11.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    } else if (langkah == LangkahBeliPremium.PILIH_PAKET) {
                        // Kartu status pengajuan manual (menunggu / ditolak terakhir).
                        i.pendingRequest?.let { pr ->
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(UnguPremiumTerang.copy(alpha = 0.14f))
                                    .padding(16.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(KyoraIcons.History, null, tint = UnguPremiumTerang, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Menunggu verifikasi Developer Utama", color = UnguPremiumTerang, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "Paket ${pr.packageName} · ${formatRupiah(pr.amount)} — dikirim ${formatTanggal(pr.createdAt)}. " +
                                        "Premium aktif setelah bukti bayar disetujui.",
                                    color = KyoraForeground.copy(alpha = 0.85f),
                                    fontSize = 11.5.sp,
                                    lineHeight = 16.sp,
                                )
                            }
                        }
                        if (!i.pending) {
                            i.lastRejected?.let { rj ->
                                Column(
                                    Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(22.dp))
                                        .background(Color(0xFFEF4444).copy(alpha = 0.12f))
                                        .padding(16.dp),
                                ) {
                                    Text("Pengajuan terakhir ditolak", color = Color(0xFFF87171), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "Paket ${rj.packageName} · ${formatRupiah(rj.amount)}" +
                                            (if (rj.rejectionReason.isNotBlank()) " — alasan: ${rj.rejectionReason}" else ""),
                                        color = KyoraForeground.copy(alpha = 0.85f),
                                        fontSize = 11.5.sp,
                                        lineHeight = 16.sp,
                                    )
                                }
                            }
                        }
                        val tabsTersedia = remember(i.history.size) {
                            if (i.history.isNotEmpty()) {
                                listOf(TabPremium.PAKET, TabPremium.BENEFIT, TabPremium.RIWAYAT)
                            } else {
                                listOf(TabPremium.PAKET, TabPremium.BENEFIT)
                            }
                        }
                        if (tabAktif !in tabsTersedia) tabAktif = TabPremium.PAKET

                        TabPremiumBar(
                            tabs = tabsTersedia,
                            aktif = tabAktif,
                            onPilih = { tabAktif = it },
                        )

                        when (tabAktif) {
                            TabPremium.PAKET -> {
                                IndikatorLangkah(LangkahBeliPremium.PILIH_PAKET)
                                Text(
                                    "Pilih Paket Premium",
                                    color = KyoraForeground,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                )

                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    i.packages.forEach { pkg ->
                                        KartuPaket(
                                            pkg = pkg,
                                            terpilih = selectedPkg?.id == pkg.id,
                                            onClick = { selectedPkg = pkg },
                                            onLihatSemuaBenefit = { tabAktif = TabPremium.BENEFIT },
                                        )
                                    }
                                }

                                TombolGlow(
                                    teks = when {
                                        i.pending -> "Menunggu verifikasi Developer Utama"
                                        selectedPkg != null -> "Lanjut Bayar · ${formatRupiah(selectedPkg!!.price)}"
                                        else -> "Pilih paket terlebih dahulu"
                                    },
                                    enabled = selectedPkg != null && !i.pending,
                                    onClick = {
                                        val pkg = selectedPkg ?: return@TombolGlow
                                        langkah = LangkahBeliPremium.PEMBAYARAN
                                        scope.launch { buatQrisDinamis(pkg) }
                                    },
                                )
                            }
                            TabPremium.BENEFIT -> {
                                DaftarBenefitPremium()
                                TombolGlow(
                                    teks = "Pilih Paket Sekarang",
                                    onClick = { tabAktif = TabPremium.PAKET },
                                )
                            }
                            TabPremium.RIWAYAT -> {
                                RiwayatPembelian(i.history)
                            }
                        }
                    } else {
                        // LANGKAH 2: PEMBAYARAN QRIS (+ unduh QRIS), terdeteksi otomatis
                        val pkg = selectedPkg
                        if (pkg == null) {
                            langkah = LangkahBeliPremium.PILIH_PAKET
                        } else {
                            IndikatorLangkah(langkah)

                            // Ringkasan paket terpilih
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .panelAmbien(RoundedCornerShape(22.dp))
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("Paket ${pkg.name} (${pkg.durationDays} hari)", color = KyoraForeground, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Text(
                                        "Nominal unik otomatis di QRIS",
                                        color = KyoraMutedForeground,
                                        fontSize = 11.sp,
                                    )
                                }
                                Text(formatRupiah(pkg.price), color = UnguPremiumTerang, fontSize = 15.5.sp, fontWeight = FontWeight.ExtraBold)
                            }

                            when {
                                checkoutLoading -> {
                                    Box(
                                        Modifier
                                            .fillMaxWidth()
                                            .panelAmbien()
                                            .padding(32.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            CircularProgressIndicator(color = UnguPremiumTerang, strokeWidth = 2.5.dp, modifier = Modifier.size(30.dp))
                                            Spacer(Modifier.height(10.dp))
                                            Text("Membuat QRIS dinamis…", color = KyoraForeground, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                                checkoutError != null -> {
                                    Column(
                                        Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(22.dp))
                                            .background(Color(0xFFEF4444).copy(alpha = 0.12f))
                                            .padding(18.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Text(checkoutError!!, color = Color(0xFFF87171), fontSize = 12.5.sp, textAlign = TextAlign.Center)
                                        Spacer(Modifier.height(12.dp))
                                        TombolGlow(
                                            teks = "Coba Buat QRIS Lagi",
                                            onClick = { scope.launch { buatQrisDinamis(pkg) } },
                                        )
                                    }
                                }
                                checkout != null -> {
                                    val co = checkout!!
                                    // Selalu QR dinamis dari QRIS yang diatur Developer di Panel Transaksi —
                                    // bukan gambar QRIS statis per paket seperti dulu.
                                    val gambar: Int? = null
                                    val qr = remember(co.qris) { if (gambar == null) bitmapQr(co.qris) else null }

                                    // Kartu QRIS Dinamis
                                    Column(
                                        Modifier
                                            .fillMaxWidth()
                                            .panelAmbien()
                                            .padding(16.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Text("Scan QRIS Dinamis", color = KyoraForeground, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                                        Spacer(Modifier.height(12.dp))
                                        if (gambar != null) {
                                            Image(
                                                painterResource(gambar),
                                                "QRIS ${formatRupiah(co.amount)}",
                                                contentScale = ContentScale.FillWidth,
                                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)),
                                            )
                                        }
                                        if (qr != null) {
                                            Column(
                                                Modifier
                                                    .clip(RoundedCornerShape(18.dp))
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
                                        Spacer(Modifier.height(14.dp))
                                        TombolKaca(
                                            teks = if (qrisTersimpan) "QRIS Tersimpan di Galeri" else "Download QRIS",
                                            ikon = KyoraIcons.Download,
                                            loading = menyimpanQris,
                                            onClick = {
                                                scope.launch {
                                                    menyimpanQris = true
                                                    val bmp = withContext(Dispatchers.IO) {
                                                        if (gambar != null) BitmapFactory.decodeResource(context.resources, gambar)
                                                        else bitmapQr(co.qris)
                                                    }
                                                    val ok = bmp != null && withContext(Dispatchers.IO) {
                                                        simpanQrisKeGaleri(context, bmp, "Kyora-QRIS-${co.packageId}-${co.amount}")
                                                    }
                                                    menyimpanQris = false
                                                    if (ok) qrisTersimpan = true
                                                    Toast.makeText(
                                                        context,
                                                        if (ok) "QRIS tersimpan di galeri (Pictures/Kyora)" else "Gagal menyimpan QRIS",
                                                        Toast.LENGTH_SHORT,
                                                    ).show()
                                                }
                                            },
                                        )
                                        Spacer(Modifier.height(14.dp))
                                        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text("Petunjuk Pembayaran:", color = KyoraForeground, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            Text("1. Buka aplikasi e-wallet atau mobile banking yang mendukung QRIS.", color = KyoraMutedForeground, fontSize = 11.sp)
                                            Text("2. Scan kode QR di atas (atau unggah QRIS dari galeri) — nominal ${formatRupiah(co.amount)} terisi otomatis.", color = KyoraMutedForeground, fontSize = 11.sp)
                                            Text("3. Bayar persis sesuai nominal, lalu unggah bukti bayarnya di langkah berikut.", color = KyoraMutedForeground, fontSize = 11.sp)
                                        }
                                    }

                                    Spacer(Modifier.height(10.dp))
                                    TombolGlow(
                                        teks = "Sudah Bayar · Unggah Bukti",
                                        ikon = KyoraIcons.Image,
                                        onClick = {
                                            buktiError = null
                                            langkah = LangkahBeliPremium.BUKTI
                                        },
                                    )

                                    if (sisaDetik > 0L) {
                                        Text(
                                            "Menunggu pembayaran · %02d:%02d".format(sisaDetik / 60, sisaDetik % 60),
                                            color = UnguPremiumTerang,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    } else {
                                        TombolGlow(
                                            teks = "QRIS kedaluwarsa · Buat Baru",
                                            onClick = { scope.launch { buatQrisDinamis(pkg) } },
                                        )
                                    }
                                }
                            }
                        }
                    }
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
    Text("Riwayat Pembelianmu", color = KyoraForeground, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
    daftar.forEach { h ->
        val (label, warna) = when (h.status) {
            "approved" -> "Disetujui" to Color(0xFF4ADE80)
            "rejected" -> "Ditolak" to Color(0xFFF87171)
            else -> "Diproses" to UnguPremiumTerang
        }
        val bentuk = RoundedCornerShape(20.dp)
        Column(
            Modifier
                .fillMaxWidth()
                .clip(bentuk)
                .background(KartuPremium)
                .padding(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${h.packageName} · ${formatRupiah(h.amount)}",
                    color = KyoraForeground,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(warna.copy(alpha = 0.16f))
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                ) {
                    Text(label, color = warna, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(4.dp))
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

/** Baca teks QR dari sebuah gambar (mis. tangkapan layar/foto QRIS). `null` bila tidak terbaca. */
private fun bacaQrDariGambar(context: android.content.Context, uri: Uri): String? = runCatching {
    val bmp = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } ?: return null
    val px = IntArray(bmp.width * bmp.height)
    bmp.getPixels(px, 0, bmp.width, 0, 0, bmp.width, bmp.height)
    val peta = com.google.zxing.BinaryBitmap(
        com.google.zxing.common.HybridBinarizer(com.google.zxing.RGBLuminanceSource(bmp.width, bmp.height, px)),
    )
    com.google.zxing.MultiFormatReader().decode(
        peta,
        mapOf(
            com.google.zxing.DecodeHintType.TRY_HARDER to true,
            com.google.zxing.DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
        ),
    ).text
}.getOrNull()

/**
 * Tab **QRIS** di Panel Transaksi: Developer Utama menentukan QRIS mana yang dipakai pembeli.
 * Cukup tempel kodenya atau pilih gambar QRIS; server menanam nominal tiap paket ke QRIS itu
 * sehingga setiap paket menghasilkan QRIS dinamis dengan nominal yang tepat.
 */
@Composable
private fun PanelQrisSetting(modifier: Modifier = Modifier) {
    val repo = KyoraApplication.repo
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    var setting by remember { mutableStateOf<QrisSetting?>(null) }
    var input by remember { mutableStateOf("") }
    var galat by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf<String?>(null) }
    var menyimpan by remember { mutableStateOf(false) }

    suspend fun muat() {
        repo.cloud.qrisSetting()
            .onSuccess { setting = it; galat = null }
            .onFailure { galat = it.message ?: "Gagal memuat pengaturan QRIS" }
    }
    LaunchedEffect(Unit) { muat() }

    val pilihGambar = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val teks = bacaQrDariGambar(context, uri)
        if (teks == null) {
            status = null
            galat = "QR pada gambar tidak terbaca. Coba gambar yang lebih jelas atau tempel kodenya."
        } else {
            input = teks
            galat = null
            status = "QR terbaca. Periksa lalu tekan \"Pakai QRIS ini\"."
        }
    }

    fun simpan(isi: String) {
        scope.launch {
            menyimpan = true
            galat = null
            status = null
            repo.cloud.simpanQris(isi)
                .onSuccess {
                    status = if (isi.isBlank()) "Kembali memakai QRIS bawaan." else "QRIS disimpan: ${it.merchant}."
                    input = ""
                    muat()
                }
                .onFailure { galat = it.message ?: "Gagal menyimpan QRIS" }
            menyimpan = false
        }
    }

    Column(
        modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val aktif = setting
        Column(
            Modifier.fillMaxWidth().panelAmbien().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("QRIS yang dipakai sekarang", color = KyoraForeground, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(10.dp))
            if (aktif == null) {
                CircularProgressIndicator(color = UnguPremiumTerang, strokeWidth = 2.dp, modifier = Modifier.size(26.dp))
            } else {
                val qr = remember(aktif.payload) { bitmapQr(aktif.payload) }
                if (qr != null) {
                    Box(Modifier.clip(RoundedCornerShape(16.dp)).background(Color.White).padding(10.dp)) {
                        Image(qr.asImageBitmap(), "QRIS aktif", modifier = Modifier.size(180.dp))
                    }
                    Spacer(Modifier.height(8.dp))
                }
                Text(
                    aktif.merchant.ifBlank { "-" } + if (aktif.city.isNotBlank()) " · ${aktif.city}" else "",
                    color = KyoraForeground, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                )
                Text(
                    if (aktif.custom) "Diatur oleh Developer" else "QRIS bawaan aplikasi",
                    color = KyoraMutedForeground, fontSize = 11.sp,
                )
            }
        }

        Column(Modifier.fillMaxWidth().panelAmbien().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Pakai QRIS ini", color = KyoraForeground, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
            Text(
                "Tempel kode QRIS (diawali 000201) atau pilih gambar QRIS. Nominal tiap paket ditanam otomatis, jadi cukup satu QRIS.",
                color = KyoraMutedForeground, fontSize = 11.5.sp,
            )
            OutlinedTextField(
                value = input,
                onValueChange = { input = it; galat = null; status = null },
                placeholder = { Text("000201010211…", fontSize = 12.sp) },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = Color(0x14FFFFFF),
                    unfocusedContainerColor = Color(0x14FFFFFF),
                    focusedTextColor = KyoraForeground,
                    unfocusedTextColor = KyoraForeground,
                ),
            )
            galat?.let { Text(it, color = Color(0xFFF87171), fontSize = 12.sp) }
            status?.let { Text(it, color = Color(0xFF4ADE80), fontSize = 12.sp) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { pilihGambar.launch("image/*") },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0x1AFFFFFF), contentColor = KyoraForeground),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(1f),
                ) { Text("Pilih gambar", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                Button(
                    onClick = { simpan(input) },
                    enabled = !menyimpan && input.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = UnguPremium, contentColor = Color.White),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(1f),
                ) { Text(if (menyimpan) "Menyimpan…" else "Pakai QRIS ini", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
            }
            if (setting?.custom == true) {
                Text(
                    "Kembalikan ke QRIS bawaan",
                    color = UnguPremiumTerang, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(enabled = !menyimpan) { simpan("") }
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                )
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

/**
 * **Panel Transaksi** — khusus Developer Utama (`ownerAsli`).
 * Fitur:
 * - Riwayat Transaksi otomatis (pencarian, filter status, pilih & hapus)
 * - Monitoring Premium (daftar pengguna Premium, tanggal mulai/berakhir, sisa hari, aktif/kedaluwarsa)
 */
@Composable
fun PanelTrxScreen(onBack: () -> Unit) {
    val repo = KyoraApplication.repo
    val scope = rememberCoroutineScope()
    val ownerAsli = AccountConfig.isOwner(repo.currentUser?.email)

    var tabUtama by remember { mutableStateOf(0) } // 0 = Transaksi, 1 = Monitoring Premium, 2 = QRIS
    var filterStatus by remember { mutableStateOf("all") }
    var searchTrx by remember { mutableStateOf("") }
    var searchSub by remember { mutableStateOf("") }

    var trxList by remember { mutableStateOf<List<PremiumRequest>?>(null) }
    var trxError by remember { mutableStateOf<String?>(null) }
    var subList by remember { mutableStateOf<List<PremiumSubscriber>?>(null) }
    var subError by remember { mutableStateOf<String?>(null) }

    var terpilih by remember { mutableStateOf(setOf<String>()) }
    var fotoBuktiPenuh by remember { mutableStateOf<String?>(null) }
    var konfirmasiHapus by remember { mutableStateOf(false) }
    var menghapus by remember { mutableStateOf(false) }
    var confirmRevoke by remember { mutableStateOf<PremiumSubscriber?>(null) }
    var revokingId by remember { mutableStateOf<String?>(null) }

    // Verifikasi transaksi manual (unggah bukti bayar)
    var memutusId by remember { mutableStateOf<String?>(null) }
    var tolakTarget by remember { mutableStateOf<PremiumRequest?>(null) }
    var alasanTolak by remember { mutableStateOf("") }
    val context = androidx.compose.ui.platform.LocalContext.current

    suspend fun muatTransaksi() {
        repo.cloud.premiumRequests(status = filterStatus, query = searchTrx)
            .onSuccess { daftar ->
                trxList = daftar
                terpilih = terpilih.intersect(daftar.map { it.id }.toSet())
                trxError = null
            }
            .onFailure { trxError = it.message ?: "Gagal memuat transaksi" }
    }

    suspend fun muatSubscribers() {
        repo.cloud.premiumSubscribers(query = searchSub)
            .onSuccess { subList = it; subError = null }
            .onFailure { subError = it.message ?: "Gagal memuat monitoring Premium" }
    }

    /** Setujui / tolak satu pengajuan Premium, lalu muat ulang daftar. */
    suspend fun putuskanTrx(r: PremiumRequest, setuju: Boolean, alasan: String = "") {
        memutusId = r.id
        repo.cloud.putuskanPremium(r.id, setuju, alasan)
            .onSuccess {
                Toast.makeText(
                    context,
                    if (setuju) "Premium ${r.name} diaktifkan" else "Transaksi ${r.name} ditolak",
                    Toast.LENGTH_SHORT,
                ).show()
                muatTransaksi()
            }
            .onFailure {
                Toast.makeText(context, it.message ?: "Gagal memutuskan transaksi", Toast.LENGTH_LONG).show()
            }
        memutusId = null
    }

    LaunchedEffect(tabUtama, filterStatus) {
        if (!ownerAsli) return@LaunchedEffect
        if (tabUtama == 0) {
            trxList = null
            terpilih = emptySet()
            muatTransaksi()
        } else if (tabUtama == 1) {
            subList = null
            muatSubscribers()
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
    ) {
        KyoraTopBar(
            title = "Panel Transaksi",
            subtitle = "Transaksi, Monitoring Premium, dan QRIS",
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
                        "Panel Transaksi hanya dapat diakses oleh Developer Utama.",
                        color = KyoraMutedForeground,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            return@Column
        }

        // Tab Utama Panel Transaksi — gaya sama dengan tab halaman Premium.
        TabPilKaca(
            items = listOf(
                "Transaksi" to KyoraIcons.Verified,
                "Monitoring" to KyoraIcons.Star,
                "QRIS" to KyoraIcons.Image,
            ),
            aktifIndex = tabUtama,
            onPilih = { tabUtama = it },
            modifier = Modifier.padding(horizontal = 16.dp),
        )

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
                        shape = RoundedCornerShape(50),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            focusedContainerColor = Color(0x14FFFFFF),
                            unfocusedContainerColor = Color(0x14FFFFFF),
                            focusedTextColor = KyoraForeground,
                            unfocusedTextColor = KyoraForeground,
                        ),
                    )
                    Button(
                        onClick = { scope.launch { muatTransaksi() } },
                        colors = ButtonDefaults.buttonColors(containerColor = UnguPremium, contentColor = Color.White),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.height(52.dp),
                    ) { Text("Cari", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                }

                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(
                        "Semua" to "all",
                        "Menunggu" to "pending",
                        "Berhasil" to "approved",
                        "Kedaluwarsa" to "expired",
                    ).forEach { (label, st) ->
                        ChipFilterPremium(label = label, aktif = filterStatus == st) { filterStatus = st }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            val idTampil = trxList.orEmpty().map { it.id }
            if (idTampil.isNotEmpty()) {
                val semua = terpilih.containsAll(idTampil)
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { terpilih = if (semua) emptySet() else idTampil.toSet() }
                            .padding(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BulatPilih(semua)
                        Spacer(Modifier.width(8.dp))
                        Text("Pilih semua", color = KyoraForeground, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.weight(1f))
                    if (terpilih.isNotEmpty()) {
                        Button(
                            onClick = { konfirmasiHapus = true },
                            enabled = !menghapus,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFEF4444).copy(alpha = 0.18f),
                                contentColor = Color(0xFFF87171),
                            ),
                        ) {
                            Text(
                                if (menghapus) "Menghapus…" else "Hapus (${terpilih.size})",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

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
                            CircularProgressIndicator(color = UnguPremiumTerang, strokeWidth = 2.dp, modifier = Modifier.size(26.dp))
                        }
                    }
                    list.isEmpty() -> {
                        Text("Belum ada transaksi untuk filter ini.", color = KyoraMutedForeground, fontSize = 12.sp)
                    }
                    else -> {
                        list.forEach { r ->
                            val statusLabel = when (r.status) {
                                "approved" -> "Berhasil"
                                "rejected" -> "Ditolak"
                                "expired" -> "Kedaluwarsa"
                                "pending" -> if (r.proofUrl.isNotBlank()) "Menunggu Verifikasi" else "Menunggu Bayar"
                                else -> "Menunggu Bayar"
                            }
                            val statusColor = when (r.status) {
                                "approved" -> Color(0xFF4ADE80)
                                "rejected", "expired" -> Color(0xFFF87171)
                                else -> WarnaPremium
                            }
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(KartuPremiumUngu)
                                    .clickable {
                                        terpilih = if (r.id in terpilih) terpilih - r.id else terpilih + r.id
                                    }
                                    .padding(12.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .clickable {
                                                terpilih = if (r.id in terpilih) terpilih - r.id else terpilih + r.id
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) { BulatPilih(r.id in terpilih) }
                                    Spacer(Modifier.width(4.dp))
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
                                    "Dibuat: ${formatTanggal(r.createdAt)}",
                                    color = KyoraMutedForeground,
                                    fontSize = 11.sp,
                                )
                                if (r.decidedAt > 0L) {
                                    Text(
                                        "Dibayar: ${formatTanggal(r.decidedAt)}",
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

                                // Verifikasi manual: bukti bayar + keputusan Developer Utama.
                                if (r.status == "pending") {
                                    if (r.proofUrl.isNotBlank()) {
                                        Spacer(Modifier.height(8.dp))
                                        AsyncImage(
                                            model = r.proofUrl,
                                            contentDescription = "Bukti bayar ${r.name}",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(190.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(Color.White.copy(alpha = 0.06f))
                                                .clickable { fotoBuktiPenuh = r.proofUrl },
                                        )
                                    }
                                    if (r.note.isNotBlank()) {
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            "Catatan pembeli: ${r.note}",
                                            color = KyoraMutedForeground,
                                            fontSize = 11.sp,
                                        )
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { scope.launch { putuskanTrx(r, true) } },
                                            enabled = memutusId == null,
                                            shape = RoundedCornerShape(50),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color(0xFF22C55E).copy(alpha = 0.22f),
                                                contentColor = Color(0xFF4ADE80),
                                            ),
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Text(
                                                if (memutusId == r.id) "Memproses…" else "Setujui",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                        Button(
                                            onClick = {
                                                tolakTarget = r
                                                alasanTolak = ""
                                            },
                                            enabled = memutusId == null,
                                            shape = RoundedCornerShape(50),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color(0xFFEF4444).copy(alpha = 0.18f),
                                                contentColor = Color(0xFFF87171),
                                            ),
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Text("Tolak", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }

                            }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        } else if (tabUtama == 1) {
            // TAB MONITORING PREMIUM
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = searchSub,
                        onValueChange = { searchSub = it },
                        placeholder = { Text("Cari pengguna Premium…", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(50),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            focusedContainerColor = Color(0x14FFFFFF),
                            unfocusedContainerColor = Color(0x14FFFFFF),
                            focusedTextColor = KyoraForeground,
                            unfocusedTextColor = KyoraForeground,
                        ),
                    )
                    Button(
                        onClick = { scope.launch { muatSubscribers() } },
                        colors = ButtonDefaults.buttonColors(containerColor = UnguPremium, contentColor = Color.White),
                        shape = RoundedCornerShape(50),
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
                            CircularProgressIndicator(color = UnguPremiumTerang, strokeWidth = 2.dp, modifier = Modifier.size(26.dp))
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
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(KartuPremiumUngu)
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
        } else {
            PanelQrisSetting(Modifier.weight(1f))
        }
    }

    // Dialog Konfirmasi Hapus Riwayat
    if (konfirmasiHapus) {
        com.kyora.app.ui.components.KyoraAlertDialog(
            onDismissRequest = { konfirmasiHapus = false },
            bahaya = true,
            title = { Text("Hapus Riwayat?", color = KyoraForeground, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "${terpilih.size} riwayat akan dihapus dari Panel Transaksi. Premium pengguna tidak terpengaruh.",
                    color = KyoraMutedForeground,
                    fontSize = 13.sp,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    konfirmasiHapus = false
                    menghapus = true
                    scope.launch {
                        repo.cloud.premiumHapusRiwayat(terpilih.toList())
                            .onSuccess {
                                terpilih = emptySet()
                                muatTransaksi()
                            }
                            .onFailure { trxError = it.message ?: "Gagal menghapus riwayat" }
                        menghapus = false
                    }
                }) { Text("Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { konfirmasiHapus = false }) { Text("Batal", color = KyoraMutedForeground) }
            },
        )
    }

    // Dialog penolakan — alasan wajib supaya pembeli tahu apa yang harus diperbaiki.
    fotoBuktiPenuh?.let { PratinjauBukti(it) { fotoBuktiPenuh = null } }

    tolakTarget?.let { target ->
        com.kyora.app.ui.components.KyoraAlertDialog(
            onDismissRequest = { tolakTarget = null },
            bahaya = true,
            title = { Text("Tolak transaksi?", color = KyoraForeground, fontWeight = FontWeight.Bold) },
            text = {
                androidx.compose.foundation.layout.Column {
                    Text(
                        "Transaksi ${target.name} · ${target.packageName} · ${formatRupiah(target.amount)} akan ditolak. " +
                            "Alasan ini dikirim ke pembeli.",
                        color = KyoraMutedForeground,
                        fontSize = 12.sp,
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = alasanTolak,
                        onValueChange = { alasanTolak = it.take(200) },
                        placeholder = { Text("Alasan penolakan…", fontSize = 12.sp) },
                        singleLine = false,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = alasanTolak.isNotBlank(),
                    onClick = {
                        val t = target
                        val alasan = alasanTolak.trim()
                        tolakTarget = null
                        alasanTolak = ""
                        scope.launch { putuskanTrx(t, false, alasan) }
                    },
                ) { Text("Tolak") }
            },
            dismissButton = {
                TextButton(onClick = { tolakTarget = null }) { Text("Batal", color = KyoraMutedForeground) }
            },
        )
    }

    // Dialog Konfirmasi Hapus Premium
    confirmRevoke?.let { sub ->
        com.kyora.app.ui.components.KyoraAlertDialog(
            onDismissRequest = { confirmRevoke = null },
            bahaya = true,
            title = { Text("Hapus Premium?", color = KyoraForeground, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Premium ${sub.name} akan dihapus penuh: masa aktif, paket, dan centang. Tindakan ini tidak bisa dibatalkan.",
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
                }) { Text("Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { confirmRevoke = null }) { Text("Batal", color = KyoraMutedForeground) }
            },
        )
    }
}

/** Penanda pilih berbentuk bulat, tanpa garis tepi. */
/** Foto bukti bayar layar penuh: cubit untuk zoom, seret untuk menggeser, ketuk dua kali untuk reset. */
@Composable
private fun PratinjauBukti(url: String, onTutup: () -> Unit) {
    var skala by remember { mutableStateOf(1f) }
    var geser by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onTutup,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black)
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        skala = (skala * zoom).coerceIn(1f, 6f)
                        geser = if (skala <= 1f) androidx.compose.ui.geometry.Offset.Zero else geser + pan
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = {
                            if (skala > 1f) { skala = 1f; geser = androidx.compose.ui.geometry.Offset.Zero } else skala = 2.5f
                        },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            AsyncImage(
                model = url,
                contentDescription = "Bukti bayar",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = skala
                        scaleY = skala
                        translationX = geser.x
                        translationY = geser.y
                    },
            )
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(12.dp)
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f))
                    .clickable(onClick = onTutup),
                contentAlignment = Alignment.Center,
            ) { Text("✕", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
private fun BulatPilih(aktif: Boolean) {
    Box(
        Modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(if (aktif) UnguPremium else Color.White.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
    ) {
        if (aktif) Text("✓", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
    }
}
