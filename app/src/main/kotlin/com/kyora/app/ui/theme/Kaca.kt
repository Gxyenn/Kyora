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
val KacaCairIsi: Brush = Brush.verticalGradient(
    0f to Color(0x2BFFFFFF),
    0.45f to Color(0x17FFFFFF),
    1f to Color(0x10FFFFFF),
)

/** Lapisan 2 — pantulan miring dari kiri atas (specular). */
val KacaCairKilau: Brush = Brush.linearGradient(
    0f to Color(0x24FFFFFF),
    0.38f to Color(0x08FFFFFF),
    1f to Color.Transparent,
    start = Offset.Zero,
    end = Offset(900f, 900f),
)

/** Lapisan 3 — garis tepi: terang di sisi cahaya, hampir hilang di tengah, menyala tipis di seberang. */
val KacaCairGaris: Brush = Brush.linearGradient(
    0f to Color(0x6BFFFFFF),
    0.5f to Color(0x14FFFFFF),
    1f to Color(0x33FFFFFF),
    start = Offset.Zero,
    end = Offset(700f, 700f),
)

/** Isi kaca untuk permukaan kecil (chip, tile, baris) — lebih ringan dari [KacaCairIsi]. */
val KacaCairIsiTipis: Brush = Brush.verticalGradient(
    0f to Color(0x1FFFFFFF),
    1f to Color(0x12FFFFFF),
)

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
): Modifier {
    var m = this
        .clip(shape)
        .background(KacaCairIsi)
    if (kilau) m = m.background(KacaCairKilau)
    if (garis) m = m.border(0.8.dp, KacaCairGaris, shape)
    return m
}

/**
 * Varian ringan untuk elemen kecil (chip, baris daftar, ubin ikon): kaca tipis berbingkai halus,
 * tanpa kilau — supaya daftar panjang tidak terlihat "berat".
 */
fun Modifier.kacaCairTipis(
    shape: Shape = RoundedCornerShape(16.dp),
    elevasi: Dp = 6.dp,
    aksen: Color = KyoraPrimary,
): Modifier = this
    .clip(shape)
    .background(KacaCairIsiTipis)
    .border(0.7.dp, KacaCairGaris, shape)

/** Kaca datar — untuk panel yang menempel (mis. di dalam sheet). */
fun Modifier.kacaCairDatar(
    shape: Shape = RoundedCornerShape(18.dp),
): Modifier = this
    .clip(shape)
    .background(KacaCairIsiTipis)
    .border(0.7.dp, Color(0x24FFFFFF), shape)
