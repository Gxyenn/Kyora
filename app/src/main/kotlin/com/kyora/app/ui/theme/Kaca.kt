package com.kyora.app.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/* ══════════════════════════════════════════════════════════════════════════════════════════
 *  KACA CAIR (liquid glass)
 *
 *  Kaca di Kyora bukan sekadar "putih 10%" yang datar. Ia dibentuk dari empat lapisan tipis
 *  yang meniru kaca fisik:
 *
 *   1. **Isi** — gradien vertikal: lebih terang di tepi atas, memudar di tengah, sedikit
 *      menyala lagi di kaki kartu. Inilah yang membuat permukaan terasa melengkung, bukan
 *      seperti stiker datar.
 *   2. **Kilau** — pantulan cahaya miring dari kiri atas (specular). Sangat tipis (≤8%), hanya
 *      untuk memberi kesan basah/mengkilap.
 *   3. **Garis** — tepi dengan gradien: terang di sisi cahaya, hampir hilang di tengah, lalu
 *      menyala tipis di sisi seberang. Ini yang menciptakan efek "refraksi" khas kaca.
 *   4. **Bayangan** — jatuh lembut dengan semburat warna aksen, jadi kartu tampak mengapung di
 *      atas latar gelap tanpa perlu blok warna padat.
 *
 *  Semua lapisan memakai putih transparan sehingga tetap netral terhadap tema: aksen hanya
 *  hadir di bayangan. Dengan begitu kaca ini bekerja untuk kedelapan aksen Kyora.
 * ══════════════════════════════════════════════════════════════════════════════════════════ */

/**
 * Lapisan 1 — isi kaca: **putih transparan**, sedikit lebih terang di tepi atas lalu memudar.
 *
 * Sebelumnya berupa gradien gelap pekat (#172136 → #131C2F) sehingga setiap kartu menutup latar
 * halaman. Kini latar tembus: warna khas halaman (semburat ungu, bintang, sampul) tetap terlihat,
 * dan kartu hanya menambah satu lapis kabut putih tipis di atasnya.
 */
val KacaCairIsi: Brush = androidx.compose.ui.graphics.SolidColor(Color(0xFF222746))

/** Lapisan 2 — pantulan miring dari kiri atas (specular). */
val KacaCairKilau: Brush = androidx.compose.ui.graphics.SolidColor(Color.Transparent)

/** Lapisan 3 — garis tepi: terang di sisi cahaya, hampir hilang di tengah, menyala tipis di seberang. */
val KacaCairGaris: Brush = androidx.compose.ui.graphics.SolidColor(Color.Transparent)

/** Isi kaca untuk permukaan kecil (chip, tile, baris) — lebih ringan dari [KacaCairIsi]. */
val KacaCairIsiTipis: Brush = androidx.compose.ui.graphics.SolidColor(Color(0xFF2A3054))

/**
 * Permukaan kaca (glassmorphism): isi putih tembus pandang bergradien, kilau miring, dan garis
 * tepi bergradasi. Latar hidup di belakangnya tetap terlihat menembus. Tanpa bayangan — bayangan
 * di balik permukaan tembus pandang justru tampak kotor.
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
    val m = if (potong) this.clip(shape) else this
    return m.background(KacaCairIsi, shape)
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
    val m = if (potong) this.clip(shape) else this
    return m.background(KacaCairIsiTipis, shape)
}

/** Kaca datar — untuk panel yang menempel (mis. di dalam sheet). */
fun Modifier.kacaCairDatar(
    shape: Shape = RoundedCornerShape(18.dp),
    /** Lihat [kacaCair] — `false` bila panelnya memuat foto berbingkai/tag Developer. */
    potong: Boolean = true,
): Modifier {
    val m = if (potong) this.clip(shape) else this
    return m.background(KacaCairIsiTipis, shape)
}
