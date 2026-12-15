package com.kyora.app.ui.components

import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.data.PremiumRayakanData
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.screens.formatRupiah
import com.kyora.app.ui.screens.kilauBanner
import com.kyora.app.ui.theme.KyoraPrimaryForeground
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraChatAccent
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay

/** Aksen popup: ungu kebiruan senada KyoraChatAccent / tombol aksi Kyora. */
private val AKSEN = Color(0xFF7B73FE)
private val AKSEN_TERANG = Color(0xFFB9C0FF)
private val AKSEN_UJUNG = Color(0xFF5B8CFF)
private val LOGAM_TERKUNCI = Color(0xFF7F86A8)
private val KEYHOLE = Color(0xFF1B1636)

/**
 * Popup **segel Premium terbuka**: muncul saat pembayaran Premium disetujui, baik ketika pembeli
 * masih di dalam aplikasi maupun saat ia membukanya kembali.
 *
 * Urutan animasinya (satu garis waktu, dibaca langsung oleh kanvas):
 *  1. kartu masuk, gembok masih terkunci dan dikelilingi cincin segel;
 *  2. gembok bergetar, pendar membesar (`gemetar`);
 *  3. cincin segel pecah ke luar, gerendel gembok terangkat dan terbuka, kilatan cahaya (`buka`);
 *  4. gembok berubah emas, sinar berputar dan percikan menyebar (`rayakan`), lalu isi kartu muncul.
 * Popup baru bisa ditutup setelah animasinya selesai, supaya tidak terlewat tanpa sengaja.
 */
@Composable
fun PopupPremiumTerbuka(data: PremiumRayakanData, onTutup: () -> Unit) {
    val haptik = LocalHapticFeedback.current
    val masuk = remember { Animatable(0f) }
    val gemetar = remember { Animatable(0f) }
    val buka = remember { Animatable(0f) }
    val rayakan = remember { Animatable(0f) }
    val isi = remember { Animatable(0f) }
    var bisaTutup by remember { mutableStateOf(false) }
    val sumberKetuk = remember { MutableInteractionSource() }

    LaunchedEffect(Unit) {
        masuk.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 300f))
        delay(220)
        haptik.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        gemetar.animateTo(1f, tween(900, easing = LinearEasing))
        haptik.performHapticFeedback(HapticFeedbackType.LongPress)
        buka.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
    }
    // Perayaan dan isi kartu berjalan begitu gembok terbuka.
    LaunchedEffect(Unit) {
        while (buka.value < 0.55f) delay(16)
        rayakan.animateTo(1f, tween(2_200, easing = LinearEasing))
    }
    LaunchedEffect(Unit) {
        while (buka.value < 0.85f) delay(16)
        isi.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
        bisaTutup = true
    }
    // Dibuka sebagai jendela dialog (seperti popup lain) supaya halaman di belakangnya ikut
    // diburamkan lewat EfekKaburPopup; popup sendiri tetap tajam.
    Dialog(
        onDismissRequest = { if (bisaTutup) onTutup() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
        ),
    ) {
    EfekKaburPopup()
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.18f * masuk.value.coerceIn(0f, 1f)))
            .clickable(enabled = bisaTutup, indication = null, interactionSource = sumberKetuk) { onTutup() },
        contentAlignment = Alignment.Center,
    ) {
        val bentuk = RoundedCornerShape(28.dp)
        Column(
            Modifier
                .padding(horizontal = 24.dp)
                .widthIn(max = 320.dp)
                .fillMaxWidth()
                .graphicsLayer {
                    val s = 0.82f + 0.18f * masuk.value
                    scaleX = s
                    scaleY = s
                    alpha = masuk.value.coerceIn(0f, 1f)
                }
                .clip(bentuk)
                .background(com.kyora.app.ui.theme.LatarAtas.copy(alpha = if (supportsBlur) 0.84f else 0.96f))
                .background(
                    Brush.verticalGradient(
                        listOf(AKSEN.copy(alpha = 0.24f), AKSEN.copy(alpha = 0.06f), KyoraCard),
                    ),
                )
                .kilauBanner(AKSEN)
                // Menelan ketukan di kartu supaya tidak ikut menutup popup lewat latarnya.
                .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) {}
                .verticalScroll(rememberScrollState())
                .padding(top = 6.dp, bottom = 16.dp, start = 18.dp, end = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Gembok digambar di kanvas 240 dp lalu diperkecil, supaya popup berukuran sedang.
            Box(Modifier.size(168.dp), contentAlignment = Alignment.Center) {
                SegelGembok(
                    gemetar = gemetar.value,
                    buka = buka.value,
                    rayakan = rayakan.value,
                    modifier = Modifier
                        .requiredSize(240.dp)
                        .graphicsLayer {
                            scaleX = 0.7f
                            scaleY = 0.7f
                        },
                )
            }

            Column(
                Modifier.graphicsLayer {
                    alpha = isi.value
                    translationY = (1f - isi.value) * 24.dp.toPx()
                },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "SEGEL TERBUKA",
                    color = AKSEN_TERANG,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.8.sp,
                )
                Spacer(Modifier.height(4.dp))
                TeksKilau("Premium Aktif!", fontSize = 21.sp)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Pembayaranmu sudah disetujui. Fitur Premium kini terbuka.",
                    color = KyoraMutedForeground,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(12.dp))

                // Ringkasan transaksi.
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    ChipInfo("Paket ${data.namaPaket}")
                    if (data.berlakuSampai > 0L) ChipInfo("Sampai ${tanggalIndonesia(data.berlakuSampai)}")
                }
                if (data.bonusKyrstal > 0) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(AKSEN.copy(alpha = 0.18f))
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IkonKyrstal(16.dp)
                        Spacer(Modifier.size(6.dp))
                        Text(
                            "+${formatRupiah(data.bonusKyrstal.toLong())} Kyrstal bonus",
                            color = AKSEN_TERANG,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text(
                    "YANG KINI TERBUKA",
                    color = KyoraMutedForeground,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.4.sp,
                )
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    DAFTAR_KEUNTUNGAN.chunked(2).forEach { baris ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            baris.forEach { (ikon, label) -> SelKeuntungan(ikon, label, Modifier.weight(1f)) }
                            if (baris.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(50))
                        .background(Brush.horizontalGradient(listOf(AKSEN, AKSEN_UJUNG)))
                        .clickable(enabled = bisaTutup) { onTutup() }
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "Mulai Nikmati",
                        color = KyoraPrimaryForeground,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }
        }
    }
    }
}

@Composable
private fun ChipInfo(teks: String) {
    Text(
        teks,
        color = KyoraForeground,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(AKSEN.copy(alpha = 0.16f))
            .padding(horizontal = 11.dp, vertical = 5.dp),
    )
}

/** Keuntungan Premium yang terbuka, sama dengan daftar di tab Benefit halaman Premium. */
private val DAFTAR_KEUNTUNGAN: List<Pair<ImageVector, String>> = listOf(
    KyoraIcons.Speed to "3× XP per menit",
    KyoraIcons.CheckCircle to "Centang custom",
    KyoraIcons.Image to "Background profil",
    KyoraIcons.Image to "Foto profil GIF",
    KyoraIcons.ChatBubble to "Popup chat kecil",
    KyoraIcons.Comment to "15 komentar/episode",
    KyoraIcons.Star to "Tampil di Leaderboard",
    KyoraIcons.Gift to "Bonus Kyrstal",
)

@Composable
private fun SelKeuntungan(ikon: ImageVector, teks: String, modifier: Modifier = Modifier) {
    Row(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(AKSEN.copy(alpha = 0.13f))
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(ikon, contentDescription = null, tint = AKSEN_TERANG, modifier = Modifier.size(14.dp))
        Spacer(Modifier.size(6.dp))
        Text(teks, color = KyoraForeground, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

private fun tanggalIndonesia(ms: Long): String =
    SimpleDateFormat("d MMM yyyy", Locale("id", "ID")).format(Date(ms))

/**
 * Gembok bersegel yang terbuka. Semua parameter bernilai 0..1:
 * [gemetar] gembok bergetar dan memanas, [buka] segel pecah dan gerendel terangkat,
 * [rayakan] sinar dan percikan menyebar setelah terbuka.
 */
@Composable
private fun SegelGembok(gemetar: Float, buka: Float, rayakan: Float, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val dp = 1.dp.toPx()
        val c = Offset(size.width / 2f, size.height / 2f)
        // Warna logam: abu-ungu saat terkunci → emas seiring pemanasan dan pembukaan.
        val panas = maxOf(gemetar * 0.55f, buka)
        val logam = lerp(LOGAM_TERKUNCI, AKSEN, panas)

        // Pendar di belakang.
        val pendar = 0.10f + 0.22f * gemetar + 0.40f * buka * (1f - 0.45f * rayakan)
        drawCircle(
            Brush.radialGradient(
                listOf(lerp(KyoraChatAccent, AKSEN, buka).copy(alpha = pendar), Color.Transparent),
                center = c,
                radius = 112.dp.toPx(),
            ),
            radius = 112.dp.toPx(),
            center = c,
        )

        // Sinar berputar setelah terbuka.
        if (buka > 0f) {
            val alfaSinar = 0.55f * buka * (1f - 0.55f * rayakan)
            repeat(14) { i ->
                val a = (i * (360f / 14f) + rayakan * 50f) * PI.toFloat() / 180f
                val dalam = 60.dp.toPx()
                val luar = dalam + (22.dp.toPx() + 30.dp.toPx() * (i % 3) / 2f) * buka
                drawLine(
                    AKSEN_TERANG.copy(alpha = alfaSinar),
                    Offset(c.x + cos(a) * dalam, c.y + sin(a) * dalam),
                    Offset(c.x + cos(a) * luar, c.y + sin(a) * luar),
                    strokeWidth = 2.2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }

        // Cincin segel: 12 ruas yang pecah ke luar saat gembok dibuka.
        val ruas = 12
        repeat(ruas) { i ->
            val tengah = (i * 360f / ruas) + 15f
            val rad = tengah * PI.toFloat() / 180f
            val jauh = 40.dp.toPx() * buka
            val alfa = (1f - buka).coerceIn(0f, 1f)
            if (alfa > 0f) {
                translate(left = cos(rad) * jauh, top = sin(rad) * jauh) {
                    rotate(degrees = buka * (if (i % 2 == 0) 25f else -25f), pivot = c) {
                        drawArc(
                            color = logam.copy(alpha = alfa),
                            startAngle = tengah - 12f,
                            sweepAngle = 24f,
                            useCenter = false,
                            topLeft = Offset(c.x - 80.dp.toPx(), c.y - 80.dp.toPx()),
                            size = Size(160.dp.toPx(), 160.dp.toPx()),
                            style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }
                }
            }
        }
        // Cincin tipis dalam, tetap ada.
        drawCircle(logam.copy(alpha = 0.30f), radius = 66.dp.toPx(), center = c, style = Stroke(1.2.dp.toPx()))

        // Piringan medali.
        drawCircle(
            Brush.verticalGradient(
                listOf(Color(0xFF2E2658), Color(0xFF16112F)),
                startY = c.y - 56.dp.toPx(),
                endY = c.y + 56.dp.toPx(),
            ),
            radius = 56.dp.toPx(),
            center = c,
        )
        drawCircle(logam.copy(alpha = 0.85f), radius = 56.dp.toPx(), center = c, style = Stroke(2.dp.toPx()))

        gambarGembok(c, dp, logam, gemetar, buka)

        // Kilatan: cincin cahaya melebar + semburan putih singkat saat terbuka.
        if (buka > 0f && buka < 1f) {
            drawCircle(
                AKSEN_TERANG.copy(alpha = (1f - buka) * 0.9f),
                radius = 30.dp.toPx() + 95.dp.toPx() * buka,
                center = c,
                style = Stroke(3.dp.toPx() * (1f - buka * 0.6f)),
            )
            drawCircle(
                Brush.radialGradient(
                    listOf(Color.White.copy(alpha = (1f - buka) * 0.55f), Color.Transparent),
                    center = c,
                    radius = 90.dp.toPx(),
                ),
                radius = 90.dp.toPx(),
                center = c,
            )
        }

        // Percikan.
        if (rayakan > 0f && rayakan < 1f) gambarPercikan(c, dp, rayakan)
    }
}

/** Gembok: badan, gerendel yang terangkat dan miring saat [buka] naik, lubang kunci yang menyala. */
private fun DrawScope.gambarGembok(c: Offset, dp: Float, logam: Color, gemetar: Float, buka: Float) {
    // Getaran hanya selama fase gemetar; berhenti sebelum membuka.
    val amplitudo = if (buka > 0f) 0f else sin(gemetar * PI.toFloat()) * 3f * dp
    val gesekX = sin(gemetar * 2f * PI.toFloat() * 7f) * amplitudo
    val miring = sin(gemetar * 2f * PI.toFloat() * 7f + 1f) * amplitudo / dp * 0.9f

    translate(left = gesekX, top = 0f) {
        rotate(degrees = miring, pivot = c) {
            val badanKiri = c.x - 24.dp.toPx()
            val badanAtas = c.y - 4.dp.toPx()
            val badanLebar = 48.dp.toPx()
            val badanTinggi = 36.dp.toPx()

            // Gerendel: kaki kiri tetap sebagai poros, kaki kanan terangkat lalu keluar dari badan.
            val kaki = 14.dp.toPx()
            val tinggiKaki = 12.dp.toPx()
            val gerendel = Path().apply {
                moveTo(c.x - kaki, badanAtas)
                lineTo(c.x - kaki, badanAtas - tinggiKaki)
                arcTo(
                    Rect(c.x - kaki, badanAtas - tinggiKaki - kaki, c.x + kaki, badanAtas - tinggiKaki + kaki),
                    startAngleDegrees = 180f,
                    sweepAngleDegrees = 180f,
                    forceMoveTo = false,
                )
                lineTo(c.x + kaki, badanAtas)
            }
            translate(top = -9.dp.toPx() * buka) {
                rotate(degrees = -32f * buka, pivot = Offset(c.x - kaki, badanAtas)) {
                    drawPath(
                        gerendel,
                        color = logam,
                        style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
            }

            // Badan gembok.
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(lerp(logam, Color.White, 0.18f), logam, lerp(logam, Color.Black, 0.25f)),
                    startY = badanAtas,
                    endY = badanAtas + badanTinggi,
                ),
                topLeft = Offset(badanKiri, badanAtas),
                size = Size(badanLebar, badanTinggi),
                cornerRadius = CornerRadius(9.dp.toPx()),
            )
            // Lubang kunci; menyala saat gembok terbuka.
            val pusatLubang = Offset(c.x, badanAtas + 14.dp.toPx())
            if (buka > 0f) {
                drawCircle(
                    Brush.radialGradient(
                        listOf(AKSEN_TERANG.copy(alpha = 0.95f * (1f - buka * 0.5f)), Color.Transparent),
                        center = pusatLubang,
                        radius = 22.dp.toPx(),
                    ),
                    radius = 22.dp.toPx(),
                    center = pusatLubang,
                )
            }
            drawCircle(KEYHOLE, radius = 4.8.dp.toPx(), center = pusatLubang)
            drawRoundRect(
                KEYHOLE,
                topLeft = Offset(c.x - 2.2.dp.toPx(), pusatLubang.y + 2.dp.toPx()),
                size = Size(4.4.dp.toPx(), 10.dp.toPx()),
                cornerRadius = CornerRadius(2.dp.toPx()),
            )
        }
    }
}

/** Percikan emas/ungu/putih yang menyebar dari gembok lalu jatuh perlahan. Posisinya deterministik. */
private fun DrawScope.gambarPercikan(c: Offset, dp: Float, q: Float) {
    val ease = 1f - (1f - q) * (1f - q)
    val warna = listOf(AKSEN, AKSEN_TERANG, Color.White, KyoraChatAccent)
    repeat(34) { i ->
        val sudut = (i * 137.5f) * PI.toFloat() / 180f
        val laju = (54f + (i * 53 % 74)) * dp
        val x = c.x + cos(sudut) * laju * ease
        val y = c.y + sin(sudut) * laju * ease + 46f * dp * q * q
        val alfa = (1f - q).coerceIn(0f, 1f)
        val w = warna[i % warna.size].copy(alpha = alfa)
        val r = (1.6f + (i % 4) * 0.8f) * dp
        if (i % 3 == 0) {
            // Bintang empat sudut kecil.
            val k = r * 2.2f
            drawLine(w, Offset(x - k, y), Offset(x + k, y), strokeWidth = 1.3.dp.toPx(), cap = StrokeCap.Round)
            drawLine(w, Offset(x, y - k), Offset(x, y + k), strokeWidth = 1.3.dp.toPx(), cap = StrokeCap.Round)
        } else {
            drawCircle(w, radius = r, center = Offset(x, y))
        }
    }
}
