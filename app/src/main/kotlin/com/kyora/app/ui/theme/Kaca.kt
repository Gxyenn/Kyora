package com.kyora.app.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/* ══════════════════════════════════════════════════════════════════════════════════════════════
 *  KACA CAIR (liquid glass)
 *
 *  Kaca di Kyora bukan sekadar "putih 10%" yang datar. Ia dibentuk dari empat lapisan tipis
 *  yang meniru kaca fisik:
 *
 *   1. **Isi** — gradien vertikal: lebih terang di tepi atas, memudar di tengah, sedikit
 *      menyala lagi di kaki kartu. Inilah yang membuat permukaan terasa melengkung, bukan
 *      seperti stiker datar.
 *   2. **Kilau** — pantulan cahaya miring dari kiri atas (specular). Sangat tipis (≤10%), hanya
 *      untuk memberi kesan basah/mengkilap.
 *   3. **Garis** — tepi dengan gradien: terang di sisi cahaya, hampir hilang di tengah, lalu
 *      menyala tipis di sisi seberang. Ini yang menciptakan efek "refraksi" khas kaca.
 *   4. **Pendar** — cahaya lembut berwarna aksen (bukan bayangan elevasi), jadi kartu tampak mengapung di
 *      atas latar gelap tanpa perlu blok warna padat.
 *
 *  Catatan penting: dulu lapisan 2–4 hanya ada di komentar. `KacaCairKilau` dan `KacaCairGaris`
 *  bernilai `Transparent`, dan `kacaCair()` mengabaikan parameter `kilau`, `garis`, `aksen`, serta
 *  `elevasi` — hasilnya kaca datar tanpa tepi. Sekarang semuanya benar-benar digambar, dan
 *  parameternya dipakai.
 *
 *  Lapisan 1–3 memakai putih transparan sehingga tetap netral terhadap tema; aksen hanya hadir
 *  di bayangan dan di ujung gradien tepi. Dengan begitu kaca ini bekerja untuk kedelapan aksen.
 * ══════════════════════════════════════════════════════════════════════════════════════════════ */

/**
 * Lapisan 1 — isi kaca: **putih transparan**, sedikit lebih terang di tepi atas lalu memudar.
 *
 * Latar tembus: warna khas halaman (semburat aksen, bintang, sampul) tetap terlihat, dan kartu
 * hanya menambah satu lapis kabut putih tipis di atasnya.
 */
val KacaCairIsi: Brush = androidx.compose.ui.graphics.SolidColor(Color(0x1AFFFFFF))

/**
 * Lapisan 2 — pantulan miring dari kiri atas (specular).
 *
 * Putih 10% di sudut cahaya, memudar ke transparan sebelum separuh kartu. Dulu `Transparent`.
 */
val KacaCairKilau: Brush = Brush.linearGradient(
    0f to Color(0x1AFFFFFF),
    0.45f to Color(0x08FFFFFF),
    1f to Color.Transparent,
    start = Offset.Zero,
    end = Offset.Infinite,
)

/**
 * Lapisan 3 — garis tepi: terang di sisi cahaya, hampir hilang di tengah, menyala tipis di
 * seberang dengan warna aksen. Dulu `Transparent`, sehingga kaca tidak punya tepi sama sekali.
 */
val KacaCairGaris: Brush = Brush.linearGradient(
    0f to Color(0x38FFFFFF),
    0.5f to Color(0x0FFFFFFF),
    1f to Color(0x24FFFFFF),
    start = Offset.Zero,
    end = Offset.Infinite,
)

/** Isi kaca untuk permukaan kecil (chip, tile, baris) — lebih ringan dari [KacaCairIsi]. */
val KacaCairIsiTipis: Brush = androidx.compose.ui.graphics.SolidColor(Color(0x14FFFFFF))

/**
 * Lapisan 2–4 di atas isi kaca: kilau, konten, lalu garis tepi.
 *
 * Dipisah sebagai satu fungsi supaya [kacaCair], [kacaCairTipis], dan [kacaCairDatar] memakai
 * lapisan yang sama — dulu masing-masing hanya menggambar isi, jadi tidak ada yang punya tepi.
 */
private fun Modifier.lapisanKaca(
    shape: Shape,
    aksen: Color,
    kilau: Boolean,
    garis: Boolean,
): Modifier = this.drawWithContent {
    val tebal = 1.dp.toPx()
    // Satu outline dipakai untuk semua lapisan supaya kilau tidak pernah "bocor" ke sudut
    // persegi saat `potong = false` (mis. kartu dengan foto berbingkai).
    val outline = shape.createOutline(size, layoutDirection, this)

    if (kilau) {
        // 2a. Pantulan miring dari kiri atas.
        drawOutline(
            outline = outline,
            brush = Brush.linearGradient(
                0f to Color(0x1AFFFFFF),
                0.5f to Color(0x05FFFFFF),
                1f to Color.Transparent,
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height),
            ),
        )
        // 2b. Semburat aksen tipis di kaki kartu: kaca terasa "berisi", bukan kosong.
        drawOutline(
            outline = outline,
            brush = Brush.verticalGradient(
                0f to Color.Transparent,
                1f to aksen.copy(alpha = 0.10f),
                startY = size.height * 0.55f,
                endY = size.height,
            ),
        )
    }

    drawContent()

    if (garis) {
        // 3. Tepi bergradasi: terang di sisi cahaya, tipis di tengah, beraksen di seberang.
        drawOutline(
            outline = outline,
            brush = Brush.linearGradient(
                0f to Color(0x40FFFFFF),
                0.5f to Color(0x12FFFFFF),
                1f to aksen.copy(alpha = 0.30f),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height),
            ),
            style = Stroke(width = tebal),
        )
    }
}

/**
 * Permukaan kaca (glassmorphism): isi putih tembus pandang, kilau miring, garis tepi bergradasi,
 * dan bayangan lembut berwarna aksen. Latar hidup di belakangnya tetap terlihat menembus.
 *
 * [elevasi] dipakai untuk bayangan: `0.dp` mematikan bayangan sepenuhnya (mis. untuk panel yang
 * menempel di sheet dan tidak boleh terlihat mengapung).
 */
fun Modifier.kacaCair(
    shape: Shape = RoundedCornerShape(22.dp),
    elevasi: Dp = 18.dp,
    aksen: Color = KyoraPrimary,
    kilau: Boolean = true,
    garis: Boolean = true,
    /**
     * `true` (bawaan) = isi permukaan dipotong mengikuti [shape].
     *
     * Setel `false` bila di dalam permukaan ini ada **foto berbingkai** atau tag Developer: ornamen
     * bingkai memang tumbuh melewati kotak fotonya (sampai ~1,2x ukuran foto), jadi pemotongan
     * membuat bingkai besar — terutama bingkai Developer — terlihat terpangkas. Latarnya sendiri
     * tetap bersudut karena [shape] dipakai saat menggambar, bukan hanya untuk memotong.
     */
    potong: Boolean = true,
): Modifier {
    var m: Modifier = this
    if (elevasi > 0.dp) {
        // 4. Bayangan berwarna aksen: kartu tampak mengapung tanpa blok warna padat.
        // Bukan `Modifier.shadow`: bayangan elevasi Android digambar di balik permukaan, dan
        // karena isi kaca tembus pandang ia terlihat sebagai kotak/garis gelap di dalam kartu.
        m = m.cahayaLembut(aksen, jangkauan = elevasi, intensitas = 0.10f)
    }
    if (potong) m = m.clip(shape)
    return m
        .background(KacaCairIsi, shape)
        .lapisanKaca(shape, aksen, kilau, garis)
}

/**
 * Varian ringan untuk elemen kecil (chip, baris daftar, ubin ikon): kaca tipis berbingkai halus,
 * tanpa kilau — supaya daftar panjang tidak terlihat "berat".
 */
fun Modifier.kacaCairTipis(
    shape: Shape = RoundedCornerShape(16.dp),
    elevasi: Dp = 6.dp,
    aksen: Color = KyoraPrimary,
    /** Lihat [kacaCair] — `false` bila barisnya memuat foto berbingkai/tag Developer. */
    potong: Boolean = true,
): Modifier {
    var m: Modifier = this
    if (elevasi > 0.dp) {
        // Bukan `Modifier.shadow`: bayangan elevasi Android digambar di balik permukaan, dan
        // karena isi kaca tembus pandang ia terlihat sebagai kotak/garis gelap di dalam kartu.
        m = m.cahayaLembut(aksen, jangkauan = elevasi, intensitas = 0.10f)
    }
    if (potong) m = m.clip(shape)
    return m
        .background(KacaCairIsiTipis, shape)
        .lapisanKaca(shape, aksen, kilau = false, garis = true)
}

/** Kaca datar — untuk panel yang menempel (mis. di dalam sheet). Tanpa bayangan, tetap bertepi. */
fun Modifier.kacaCairDatar(
    shape: Shape = RoundedCornerShape(18.dp),
    aksen: Color = KyoraPrimary,
    /** Lihat [kacaCair] — `false` bila panelnya memuat foto berbingkai/tag Developer. */
    potong: Boolean = true,
): Modifier {
    val m = if (potong) this.clip(shape) else this
    return m
        .background(KacaCairIsiTipis, shape)
        .lapisanKaca(shape, aksen, kilau = false, garis = true)
}
