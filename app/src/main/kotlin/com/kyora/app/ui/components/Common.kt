package com.kyora.app.ui.components

import android.os.Build
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.GlassBorder
import com.kyora.app.ui.theme.StyleStore
import com.kyora.app.ui.theme.chatDari
import com.kyora.app.ui.theme.chatKe
import com.kyora.app.ui.theme.KyoraHairline
import com.kyora.app.ui.theme.GlassSurface
import com.kyora.app.ui.theme.KyoraAccent
import com.kyora.app.ui.theme.KyoraBackground
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraChatFrom
import com.kyora.app.ui.theme.KyoraChatTo
import com.kyora.app.ui.theme.KyoraGlowBottom
import com.kyora.app.ui.theme.KyoraGlowTop
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraViolet
import com.kyora.app.ui.theme.KyoraPrimaryForeground
import com.kyora.app.ui.theme.KyoraRose
import com.kyora.app.ui.theme.kacaCair
import com.kyora.app.ui.theme.kacaCairTipis

/** True bila perangkat mendukung blur GPU asli (RenderEffect, API 31+). */
val supportsBlur: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

fun Modifier.softBlur(radius: Dp): Modifier =
    if (supportsBlur) this.blur(radius) else this

/** Panel kaca (glassmorphism) yang dipakai di navbar, sheet, dan kontrol player. */
@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    color: Color = com.kyora.app.ui.theme.KacaIsi,
    borderColor: Color = com.kyora.app.ui.theme.KacaGaris,
    content: @Composable () -> Unit,
) {
    Box(
        modifier
            .clip(shape)
            .background(color)
            // Kilau + garis refraksi: panel mengambang (navbar, sheet, kontrol pemutar) juga
            // ikut bahasa kaca cair, bukan hanya kartu di dalam layar.
            .background(com.kyora.app.ui.theme.KacaCairKilau)
    ) { content() }
}

/** Header seksi dengan judul + tautan "Lihat Semua", persis pola `AnimeSection` di web. */
@Composable
fun SectionHeader(
    title: String,
    icon: ImageVector? = null,
    onSeeAll: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Box(
                    Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(KyoraPrimary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = KyoraPrimary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            } else {
                Box(
                    Modifier
                        .size(width = 4.dp, height = 18.dp)
                        .clip(RoundedCornerShape(50))
                        .background(KyoraPrimary),
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = title,
                color = KyoraForeground,
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.2).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (onSeeAll != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable { onSeeAll() }
                    .heightIn(min = 40.dp)
                    .padding(start = 12.dp, end = 4.dp),
            ) {
                Text(
                    "Lihat Semua",
                    color = KyoraPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Icon(
                    imageVector = KyoraIcons.ChevronRight,
                    contentDescription = null,
                    tint = KyoraPrimary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

/** Chip informasi kecil (skor / status / tipe) — padanan `InfoChip` di DetailPage web. */
@Composable
fun InfoChip(
    label: String,
    icon: ImageVector? = null,
    accent: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(if (accent) KyoraPrimary.copy(alpha = 0.22f) else com.kyora.app.ui.theme.KyoraTagIsi)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (accent) KyoraPrimary else com.kyora.app.ui.theme.KyoraTagTeks,
                modifier = Modifier.size(11.dp),
            )
            Spacer(Modifier.width(4.dp))
        }
        Text(
            text = label,
            color = if (accent) KyoraPrimary else com.kyora.app.ui.theme.KyoraTagTeks,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Baris label/nilai untuk tabel informasi di halaman detail. */
@Composable
fun InfoRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        Text(
            text = label,
            color = KyoraMutedForeground,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
        )
        Spacer(Modifier.height(1.dp))
        Text(
            text = value,
            color = KyoraForeground,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Baris aksi bergaya daftar setelan: ikon kecil, label, keterangan opsional, dan panah.
 *
 * Dipakai di halaman Profil supaya semua aksi (bersihkan cache, sinkronkan, tentang, keluar)
 * punya bentuk yang sama dan mudah dipindai.
 */
@Composable
fun ActionRow(
    label: String,
    icon: ImageVector,
    trailing: String? = null,
    danger: Boolean = false,
    onClick: () -> Unit,
) {
    val accent = if (danger) com.kyora.app.ui.theme.KyoraRose else KyoraPrimary
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(com.kyora.app.ui.theme.KacaBrush)
            .kyoraClickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    if (danger) Color(0xFFEF4444)
                    else com.kyora.app.ui.theme.gradienDari(label).first(),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(15.dp),
            )
        }
        Spacer(Modifier.width(11.dp))
        Text(
            label,
            color = if (danger) com.kyora.app.ui.theme.KyoraRose else KyoraForeground,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
        )
        if (trailing != null) {
            Text(trailing, color = KyoraMutedForeground, fontSize = 10.5.sp)
            Spacer(Modifier.width(5.dp))
        }
        Icon(
            imageVector = KyoraIcons.ChevronRight,
            contentDescription = null,
            tint = KyoraMutedForeground,
            modifier = Modifier.size(15.dp),
        )
    }
}

/** Efek shimmer untuk skeleton loading. */
@Composable
fun ShimmerBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(12.dp),
) {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.75f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "shimmerAlpha",
    )
    Box(
        modifier
            .clip(shape)
            // Warna menyatu latar, hanya kepekatannya yang berdenyut — tanpa semburat ungu.
            .background(WARNA_SKELETON.copy(alpha = WARNA_SKELETON.alpha * alpha.coerceIn(0.6f, 1f)))
    )
}

/**
 * Grid skeleton 3 kolom untuk kartu poster ([AnimeCard]) — dipakai di beranda.
 * Bentuknya kini meniru kartu aslinya; lihat [AnimeGridSkeleton].
 */
@Composable
fun SkeletonGrid(count: Int = 9, modifier: Modifier = Modifier) {
    AnimeGridSkeleton(count = count, modifier = modifier)
}

/** Placeholder untuk daftar kosong / error, dengan tombol coba lagi. */
@Composable
fun StateMessage(
    title: String,
    subtitle: String? = null,
    icon: ImageVector = KyoraIcons.SearchOff,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 56.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(56.dp)
                .kacaCair(RoundedCornerShape(18.dp), elevasi = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = KyoraMutedForeground,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = title,
            color = KyoraForeground,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
        )
        if (subtitle != null) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                color = KyoraMutedForeground,
                fontSize = 11.5.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(16.dp))
            Box(
                Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(com.kyora.app.ui.theme.KyoraPrimaryBrush)
                    .clickable { onAction() }
                    .padding(horizontal = 18.dp, vertical = 9.dp),
            ) {
                Text(
                    actionLabel,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
fun ErrorState(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    StateMessage(
        title = "Gagal memuat data",
        subtitle = message,
        icon = KyoraIcons.CloudOff,
        actionLabel = "Coba Lagi",
        onAction = onRetry,
        modifier = modifier,
    )
}

/**
 * Indikator memuat Kyora: wajah aplikasi yang berkedip pelan.
 *
 * Menggantikan lingkaran berputar generik supaya memuat pun terasa bagian dari aplikasi —
 * gaya yang sama dengan ikon peluncur dan layar splash.
 */
@Composable
fun LoadingDots(modifier: Modifier = Modifier) {
    Box(modifier.padding(vertical = 22.dp), contentAlignment = Alignment.Center) {
        KyoraFaceLoading(size = 34.dp)
    }
}

/**
 * Latar halaman.
 *
 * Tetap **hitam pekat** di keseluruhan layar, tetapi tidak mati: dua pantulan cahaya ungu yang
 * sangat lembut (dari pojok kanan-atas dan kiri-bawah) memberi kesan ruang yang hidup, plus
 * gradasi vertikal tipis agar halaman terasa punya kedalaman — premium, bukan gradien mencolok.
 */
fun kyoraBackdropBrush(gaya: com.kyora.app.ui.theme.GayaAktif = StyleStore.aktif.value): Brush {
    val aksen = gaya.aksen
    val atas = Color(aksen.glowTop)
    val bawah = Color(aksen.glowBottom)

    // Campur warna khas gaya dengan warna aksen (70% gaya : 30% aksen).
    //
    // Rasio ini yang membuat dua hal sekaligus terpenuhi: tiap gaya tetap punya ciri yang jelas
    // (Aurora tetap biru-hijau, Rimba tetap hijau), tetapi nuansanya selalu nyambung dengan warna
    // tema yang dipilih. Versi sebelumnya memakai warna tetap sama sekali, jadi terasa lepas dari
    // tema; versi paling awal hanya menggeser alpha, jadi semua gaya terlihat sama.
    // Gradasi diredam: warna atas ditarik ~55% ke hitam supaya latar tidak terlalu berwarna.
    fun c(warna: Color): Color =
        warna.lerpMenuju(Color(aksen.primary), 0.30f).lerpMenuju(Color(0xFF0A0A0F), 0.55f)

    return when (gaya.latar.id) {
        "aurora" -> Brush.verticalGradient(
            0f to c(Color(0xFF07324A)),
            0.28f to c(Color(0xFF0E5B52)),
            0.55f to c(Color(0xFF1B1440)),
            0.80f to Color(0xFF0A0916),
            1f to Color(0xFF07060C),
        )
        "hutan" -> Brush.verticalGradient(
            0f to c(Color(0xFF12301C)),
            0.42f to c(Color(0xFF0B1F13)),
            1f to Color(0xFF070C09),
        )
        "laut" -> Brush.verticalGradient(
            0f to c(Color(0xFF0B2A3C)),
            0.50f to c(Color(0xFF08202E)),
            1f to Color(0xFF050D14),
        )
        "kabut" -> Brush.verticalGradient(
            0f to c(Color(0xFF2A323B)),
            0.45f to c(Color(0xFF1A2027)),
            1f to Color(0xFF0E1216),
        )
        "sepi" -> Brush.verticalGradient(
            0f to c(Color(0xFF0B0A10)),
            0.30f to c(Color(0xFF060509)),
            1f to Color(0xFF040406),
        )
        // kyora: gradasi indigo di atas yang memudar ke hampir-hitam keunguan di bawah — sama
        // dengan splash/login. Dipakai juga sebagai latar akar aplikasi ([LatarKyora]).
        else -> LatarKyora
    }
}

/** Gradasi latar bawaan Kyora (indigo → hampir hitam), sama di splash, login, dan semua layar. */
val LatarKyora: Brush = Brush.verticalGradient(
    // Dark purple yang dalam dan tenang: sedikit lebih terang di atas, memudar ke hampir-hitam
    // keunguan di bawah. Cahaya ambien (radial putih/lavender tipis) ditambahkan di atasnya oleh
    // [kyoraAmbientGlow].
    0f to Color(0xFF1B172D),
    0.40f to Color(0xFF161227),
    1f to Color(0xFF100D1C),
)

/**
 * Cahaya ambien: dua pendar radial yang sangat lembut — putih-keabuan dari pojok kanan-atas dan
 * lavender redup dari kiri-tengah. Alfanya sengaja rendah (≤ 9%) sehingga latar tetap terbaca
 * dark purple; yang muncul hanya kesan ruang yang diterangi, bukan gradasi warna mencolok.
 */
private fun DrawScope.gambarCahayaAmbien(aksen: Color) {
    val w = size.width
    val h = size.height
    val pusat1 = Offset(w * 0.88f, h * -0.04f)
    val r1 = w * 1.05f
    drawCircle(
        brush = Brush.radialGradient(
            0f to Color(0x17F3F0FF),
            0.45f to Color(0x0AE7E2FA),
            1f to Color.Transparent,
            center = pusat1,
            radius = r1,
        ),
        radius = r1,
        center = pusat1,
    )
    val pusat2 = Offset(w * 0.02f, h * 0.50f)
    val r2 = w * 0.95f
    drawCircle(
        brush = Brush.radialGradient(
            0f to aksen.copy(alpha = 0.10f),
            0.55f to aksen.copy(alpha = 0.035f),
            1f to Color.Transparent,
            center = pusat2,
            radius = r2,
        ),
        radius = r2,
        center = pusat2,
    )
}

/** Campur dua warna secara linear (dipakai agar latar klasik ikut warna aksen). */
private fun Color.lerpMenuju(lain: Color, rasio: Float): Color = Color(
    red = red + (lain.red - red) * rasio,
    green = green + (lain.green - green) * rasio,
    blue = blue + (lain.blue - blue) * rasio,
    alpha = alpha,
)

/**
 * Lapisan cahaya latar — digambar di ATAS latar hitam, DI BAWAH konten.
 *
 * Tiga lingkaran radial ungu dengan opasitas sangat rendah (kanan-atas, kiri-tengah, bawah).
 * Karena alfanya kecil, latar tetap terbaca **hitam pekat**; yang berubah hanya kesan bahwa
 * halaman tidak lagi datar — ada kedalaman, seperti cahaya ruangan yang memantul lembut.
 * Dipakai oleh Scaffold utama pada semua layar.
 */
@Composable
fun Modifier.kyoraAmbientGlow(): Modifier {
    val gaya = StyleStore.aktif.value
    val aksen = gaya.aksen
    val efek = gaya.efek
    val waktuGelembung = rememberWaktuGelembung()

    val partikel = remember(efek.id) {
        val acak = kotlin.random.Random(efek.id.hashCode())
        List(30) {
            floatArrayOf(
                acak.nextFloat(),
                acak.nextFloat(),
                0.25f + acak.nextFloat() * 0.85f,
                1.0f + acak.nextFloat() * 2.2f,
                acak.nextFloat() * 6.28f,
            )
        }
    }

    return this.drawWithContent {
        // Jam bersama yang terus berjalan (satu satuan = 14 detik). Dulu memakai animasi yang
        // diulang dari 0, sehingga partikel dan gumpalan cahaya meloncat tiap putaran.
        val waktu = waktuGelembung.value / 14f

        // Latar dipilih di sini, bukan oleh masing-masing layar — jadi pilihan tema berlaku di
        // SEMUA layar, bukan hanya yang kebetulan memakainya.
        //
        // Warna latar SELALU sama dengan layar pembuka (splash → login): gradasi [LatarKyora].
        // Dulu tiap layar dalam aplikasi memakai gaya latar sendiri sehingga warnanya berbeda
        // dari pembuka; sekarang satu sumber warna untuk semuanya.
        drawRect(brush = LatarKyora)
        gambarCahayaAmbien(Color(aksen.glowTop).lerpMenuju(Color(aksen.primary), 0.55f))

        // Gelembung lembut yang sama persis dengan splash/login (jam bersama, jadi tidak melompat
        // saat layar berganti). Hanya bila pengguna tidak memilih efek latar lain.
        if (efek.id == "mati") gambarGelembung(waktuGelembung.value, Color(aksen.primary), Color(aksen.glowTop))

        // Partikel. Sebelumnya komponen efek ini tidak pernah dipanggil di layar mana pun,
        // jadi animasi apa pun yang dipilih pengguna tidak pernah terlihat.
        // Kilau menyapu: satu pita cahaya diagonal yang bergerak pelan melintasi layar.
        if (efek.id == "kilau") {
            val geser = ((waktu % 1f) * 1.7f - 0.35f)
            val x = geser * size.width
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color(aksen.primary).copy(alpha = 0.10f),
                        Color.Transparent,
                    ),
                    start = Offset(x - size.width * 0.45f, 0f),
                    end = Offset(x + size.width * 0.25f, size.height),
                ),
            )
        }

        // Ombak halus: lima garis mendatar yang bergerak naik-turun perlahan.
        if (efek.id == "ombak") {
            for (i in 0 until 5) {
                val y = size.height * (0.18f + i * 0.16f) +
                    kotlin.math.sin(waktu * 6.283f + i * 1.3f) * 10f
                drawLine(
                    color = Color(aksen.primary).copy(alpha = 0.09f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.5f,
                )
            }
        }

        // Nebula: tiga gumpalan cahaya lembut yang mengalun perlahan. Dibedakan dari partikel
        // karena bentuknya bidang luas — kesan "aurora di balik kaca", bukan titik.
        if (efek.id == "nebula") {
            val besar = size.minDimension * 0.85f
            for (i in 0 until 3) {
                val fase = i * 2.094f
                val cx = size.width * (0.5f + 0.34f * kotlin.math.sin(waktu * 0.55f + fase))
                val cy = size.height * (0.42f + 0.30f * kotlin.math.cos(waktu * 0.40f + fase))
                val warna = if (i == 1) Color(aksen.glowBottom) else Color(aksen.primary)
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(warna.copy(alpha = 0.12f), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = besar * (0.75f + 0.15f * i),
                    ),
                    radius = besar * (0.75f + 0.15f * i),
                    center = Offset(cx, cy),
                )
            }
        }

        // Grid sinematik: garis mendatar yang bergerak turun perlahan + garis tegak tipis.
        if (efek.id == "grid") {
            val warna = Color(aksen.primary)
            val langkah = size.height / 14f
            val geser = (waktu * langkah * 1.6f) % langkah
            var y = -langkah + geser
            while (y < size.height + langkah) {
                drawLine(
                    color = warna.copy(alpha = 0.055f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1f,
                )
                y += langkah
            }
            val kolom = size.width / 8f
            for (i in 0..8) {
                drawLine(
                    color = warna.copy(alpha = 0.035f),
                    start = Offset(kolom * i, 0f),
                    end = Offset(kolom * i, size.height),
                    strokeWidth = 1f,
                )
            }
        }

        if (efek.id != "mati" && efek.id != "kilau" && efek.id != "ombak" &&
            efek.id != "nebula" && efek.id != "grid"
        ) {
            val w = size.width
            val h = size.height
            val warna = Color(aksen.primary)
            partikel.forEach { p ->
                val naik = efek.id == "gelembung" || efek.id == "debu"
                val dasar = if (naik) p[1] - waktu * p[2] else p[1] + waktu * p[2]
                val y = ((dasar % 1f) + 1f) % 1f
                val ayun = if (efek.id == "salju" || efek.id == "gelembung") {
                    kotlin.math.sin(waktu * 6.283f + p[4]) * 0.02f
                } else {
                    0f
                }
                val geser = if (efek.id == "hujan") 0f else kotlin.math.sin(waktu * 3.14f + p[4]) * 0.012f
                val x = (((p[0] + ayun + geser) % 1f) + 1f) % 1f
                // Kedalaman: partikel besar dianggap lebih dekat, jadi lebih terang. Tanpa ini
                // semua titik tampak sama rata dan efeknya terasa datar.
                val kedalaman = (p[3] / 3.2f).coerceIn(0.35f, 1f)
                val kelip = if (efek.id == "bintang") {
                    val dasarKelip = 0.5f + 0.5f * kotlin.math.sin(waktu * 12.566f + p[4] * 3f)
                    // Dua lapis kelip supaya tidak terasa seperti kedip mekanis.
                    val lapisKedua = 0.5f + 0.5f * kotlin.math.sin(waktu * 5.2f + p[4])
                    (0.25f + 0.75f * dasarKelip) * (0.7f + 0.3f * lapisKedua)
                } else {
                    1f
                }
                val alfa = 0.26f * kedalaman * kelip
                // Ukuran mengikuti lebar layar, bukan angka piksel tetap. Sebelumnya radius
                // 1-3 px — di layar 1080p itu nyaris tak terlihat. Sekarang diskalakan supaya
                // proporsinya sama di semua perangkat.
                val skala = size.minDimension * 0.0038f

                if (efek.id == "hujan") {
                    // Garis lebih panjang dan lebih tebal: kesan hujan, bukan titik.
                    drawLine(
                        color = warna.copy(alpha = 0.34f),
                        start = Offset(x * w, y * h),
                        end = Offset(x * w, y * h + h * 0.055f),
                        strokeWidth = p[3] * 0.9f,
                    )
                } else if (efek.id == "berlian") {
                    // Empat sinar tipis membentuk wajik + inti terang: kilau seperti berlian,
                    // bukan sekadar titik bulat.
                    val cx = x * w
                    val cy = y * h
                    val panjang = p[3] * skala * 3.4f
                    val alfaKilau = alfa * 1.7f
                    drawLine(
                        color = warna.copy(alpha = alfaKilau),
                        start = Offset(cx - panjang, cy),
                        end = Offset(cx + panjang, cy),
                        strokeWidth = 0.9f,
                    )
                    drawLine(
                        color = warna.copy(alpha = alfaKilau),
                        start = Offset(cx, cy - panjang),
                        end = Offset(cx, cy + panjang),
                        strokeWidth = 0.9f,
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = (alfaKilau * 1.4f).coerceAtMost(0.85f)),
                        radius = p[3] * skala * 0.55f,
                        center = Offset(cx, cy),
                    )
                } else {
                    val radius = p[3] * skala * when (efek.id) {
                        "gelembung" -> 2.6f   // paling besar: kesan mengapung
                        "bintang" -> 1.35f    // cukup besar untuk terlihat berkelip
                        "salju" -> 1.15f
                        "debu" -> 0.75f       // sengaja kecil: butiran halus
                        else -> 1f
                    }
                    drawCircle(
                        color = warna.copy(alpha = alfa),
                        radius = radius,
                        center = Offset(x * w, y * h),
                    )
                }
            }
        }

        drawContent()
    }
}

fun kyoraChatBackdropBrush(): Brush = Brush.verticalGradient(
    listOf(
        // Latar percakapan ikut hitam pekat; warna aksen hanya muncul sebagai semburat sangat tipis.
        chatDari().copy(alpha = 0.02f),
        KyoraBackground,
        chatKe().copy(alpha = 0.015f),
    ),
)

/**
 * Latar percakapan: hitam pekat dengan **dua cahaya lembut yang bergerak pelan** — biru dari kiri
 * atas, ungu dari kanan bawah.
 *
 * Dipasang sebagai pengubah (bukan kotak terpisah) supaya tidak perlu mengubah susunan layar.
 * Gerakannya sengaja sangat lambat (12 detik sekali putar) dan halus: terasa hidup, tetapi tidak
 * menarik perhatian dari isi percakapan.
 */
@Composable
fun Modifier.chatBackdrop(): Modifier {
    val denyut by rememberInfiniteTransition(label = "latarPercakapan").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(12_000, easing = EaseInOut),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "gerakCahaya",
    )

    // Warna latar chat mengikuti aksen aktif, bukan biru/ungu tetap.
    val aksenChat = StyleStore.aktif.value.aksen
    return this.drawBehind {
        val w = size.width
        val h = size.height

        val pusatBiru = Offset(w * (0.16f + 0.30f * denyut), h * (0.04f + 0.07f * denyut))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(aksenChat.chatFrom).copy(alpha = 0.05f), Color.Transparent),
                center = pusatBiru,
                radius = h * 0.55f,
            ),
            radius = h * 0.55f,
            center = pusatBiru,
        )

        val pusatUngu = Offset(w * (0.96f - 0.30f * denyut), h * (0.88f - 0.07f * denyut))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(aksenChat.chatTo).copy(alpha = 0.04f), Color.Transparent),
                center = pusatUngu,
                radius = h * 0.60f,
            ),
            radius = h * 0.60f,
            center = pusatUngu,
        )
    }
}

/**
 * Titik penanda jumlah yang belum dibaca.
 *
 * Dibuat sekecil mungkin tapi tetap terbaca: tinggi 13dp, angka 7.5sp, dengan **cincin** sewarna
 * kartu di sekelilingnya supaya menempel rapi di sudut ikon dan tidak terlihat seperti tempelan
 * yang merusak tema. Sebelumnya bulatannya lebih besar dari ikonnya sendiri.
 */
@Composable
fun NotifDot(count: Int, modifier: Modifier = Modifier) {
    if (count <= 0) return
    Box(
        modifier
            .heightIn(min = 17.dp)
            .widthIn(min = 17.dp)
            .clip(RoundedCornerShape(50))
            .background(KyoraRose)
            .border(1.dp, KyoraCard, RoundedCornerShape(50))
            .padding(horizontal = 3.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            if (count > 99) "99+" else "$count",
            color = Color.White,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

/** Garis rambut pemisah — elemen utama gaya editorial. */
@Composable
fun Hairline(
    modifier: Modifier = Modifier,
    color: Color = KyoraBorder,
) {
    Box(
        modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(color)
    )
}

/**
 * Tab pil membulat dengan keadaan terpilih bergradien.
 * Dipakai di Browse dan halaman jelajah.
 *
 * Desainnya diperbaiki setelah versi pertama terlihat "gepeng": teksnya nempel ke tepi pil
 * (tidak ada padding horizontal) dan pil tak-terpilih nyaris sama warnanya dengan latar,
 * jadi deretan tab terlihat seperti gumpalan gelap tanpa bentuk yang jelas. Sekarang:
 *  - pil punya ruang napas kiri-kanan dan tinggi yang konsisten;
 *  - tak-terpilih = kaca putih tipis dengan tepi yang terbaca, jadi bentuk pilnya jelas;
 *  - terpilih = gradien aksen penuh dengan teks putih.
 */
@Composable
fun PillTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** Ikon kecil di samping label — dipakai saat tab dibagi rata selebar layar. */
    icon: ImageVector? = null,
) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier
            .clip(shape)
            .then(
                if (selected) Modifier.background(com.kyora.app.ui.theme.KyoraPrimaryBrush)
                else Modifier.background(Color.Transparent)
            )
            .kyoraClickableTight(onClick = onClick)
            .heightIn(min = 44.dp)
            .padding(horizontal = 18.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selected && icon == null) {
            Box(Modifier.size(7.dp).clip(RoundedCornerShape(50)).background(Color.White))
            Spacer(Modifier.width(8.dp))
        }
        icon?.let {
            Icon(
                it,
                contentDescription = null,
                tint = if (selected) Color.White else KyoraMutedForeground,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(7.dp))
        }
        Text(
            label,
            color = if (selected) Color.White else KyoraMutedForeground,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

/**
 * Tab editorial: label dengan garis bawah sebagai penanda terpilih.
 * Dipakai di Jadwal dan halaman jelajah.
 */
@Composable
fun EditorialTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    supporting: String? = null,
) {
    // Garis bawah digambar lewat `drawBehind`, bukan lewat `Box` ber-`fillMaxWidth`, supaya
    // lebarnya otomatis persis selebar teks tanpa perlu pengukuran intrinsik (yang bisa gagal
    // di dalam daftar yang menggulir).
    Column(
        modifier
            .clip(RoundedCornerShape(4.dp))
            .clickable { onClick() }
            .drawBehind {
                if (selected) {
                    val thickness = 2.dp.toPx()
                    drawRect(
                        color = KyoraPrimary,
                        topLeft = Offset(0f, size.height - thickness),
                        size = Size(size.width, thickness),
                    )
                }
            }
            .padding(top = 2.dp, bottom = 7.dp),
    ) {
        Text(
            label,
            color = if (selected) KyoraForeground else KyoraMutedForeground,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
        )
        if (supporting != null) {
            Spacer(Modifier.height(2.dp))
            Text(
                supporting,
                color = KyoraMutedForeground.copy(alpha = if (selected) 1f else 0.65f),
                fontSize = 10.sp,
                maxLines = 1,
            )
        }
    }
}


/**
 * Blok skeleton dengan denyut halus.
 *
 * Dipakai saat data dari API belum tiba (detail anime, info watch) supaya halaman tidak
 * menampilkan layar "memuat" besar, melainkan bentuk akhir halaman yang perlahan terisi.
 */
/** Satu warna untuk semua balok skeleton: putih tipis yang menyatu dengan latar maupun kartu. */
val WARNA_SKELETON = Color(0x1AFFFFFF)
val DASAR_SKELETON_KARTU = WARNA_SKELETON

@Composable
fun KyoraSkeleton(
    modifier: Modifier = Modifier,
    radius: Dp = 10.dp,
    /** Warna dasar balok. Di atas kartu pakai [DASAR_SKELETON_KARTU] supaya balok tetap terbaca. */
    dasar: Color = WARNA_SKELETON,
) {
    // Kilau menyapu (shimmer) dengan warna tema — bukan denyut putih polos yang terlihat
    // "mati" dan tidak menyatu dengan tema gelap Kyora. Lapisan dasar memakai warna kartu,
    // lalu pita miring berwarna aksen tema disapukan dari kiri ke kanan.
    val sapu by rememberInfiniteTransition(label = "skeleton").animateFloat(
        initialValue = -1f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(1150, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "skeletonSweep",
    )
    // Netral tapi menyatu dengan latar: satu tingkat lebih terang dari KyoraBackground
    // (0xFF090D16), tanpa semburat ungu. Jadi kerangka terbaca sebagai bayangan permukaan,
    // bukan lubang hitam di atas halaman.
    // Kilau berwarna aksen Kyora (violet) supaya geraknya terbaca dan senada tema.
    val kilau = Color(0xFF8B5CF6).copy(alpha = 0.10f)
    val tepi = Color.White.copy(alpha = 0.03f)
    Box(
        modifier
            .clip(RoundedCornerShape(radius))
            .background(dasar)
            .drawWithContent {
                drawContent()
                val lebar = size.width
                val x = sapu * lebar
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color.Transparent, kilau, tepi, kilau, Color.Transparent),
                        // Titik awal/akhir digeser mengikuti posisi sapu supaya pita bergerak.
                        start = Offset(x - lebar * 0.4f, 0f),
                        end = Offset(x + lebar * 0.4f, size.height),
                    ),
                )
            },
    )
}
