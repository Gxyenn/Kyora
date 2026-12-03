package com.kyora.app.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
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
    0f to Color(0x17FFFFFF),
    1f to Color(0x0DFFFFFF),
)

/** Lapisan 2 — pantulan miring dari kiri atas (specular). */
val KacaCairKilau: Brush = Brush.verticalGradient(0f to Color.Transparent, 1f to Color.Transparent)

/** Lapisan 3 — garis tepi: hairline putih, sedikit lebih terang di sisi cahaya. */
val KacaCairGaris: Brush = Brush.verticalGradient(0f to Color(0x26FFFFFF), 1f to Color(0x14FFFFFF))

/** Isi kaca untuk permukaan kecil (chip, tile, baris) — lebih ringan dari [KacaCairIsi]. */
val KacaCairIsiTipis: Brush = Brush.verticalGradient(
    0f to Color(0x12FFFFFF),
    1f to Color(0x12FFFFFF),
)

/**
 * Permukaan kaca cair lengkap: bayangan lembut berwarna aksen, isi bergradien, kilau, dan garis
 * refraksi. Dipakai untuk kartu utama supaya seluruh aplikasi punya satu bahasa "kaca".
 *
 * Urutan modifier penting: `shadow` dipasang **sebelum** `clip` agar bayangannya tidak terpotong,
 * sedangkan seluruh lapisan kaca dipasang sebelum `padding` pemanggil.
 */
fun Modifier.kacaCair(
    shape: Shape = RoundedCornerShape(22.dp),
    elevasi: Dp = 18.dp,
    aksen: Color = KyoraPrimary,
    kilau: Boolean = true,
    garis: Boolean = true,
): Modifier {
    // AMOLED: tanpa bayangan; kedalaman datang dari permukaan solid + garis tipis.
    var m = this
        .clip(shape)
        .background(KacaCairIsi)
    if (kilau) m = m.background(KacaCairKilau)
    if (garis) m = m.border(1.dp, KacaCairGaris, shape)
    return m
}

/**
 * Varian ringan untuk elemen kecil (chip, baris daftar, ubin ikon): tetap bergradien dan
 * berbingkai refraksi, tetapi tanpa kilau dan dengan bayangan tipis — supaya daftar panjang tidak
 * terlihat "berat".
 */
fun Modifier.kacaCairTipis(
    shape: Shape = RoundedCornerShape(16.dp),
    elevasi: Dp = 6.dp,
    aksen: Color = KyoraPrimary,
): Modifier = kacaCair(
    shape = shape,
    elevasi = elevasi,
    aksen = aksen,
    kilau = false,
)

/** Kaca datar tanpa bayangan — untuk panel yang menempel (mis. di dalam sheet). */
fun Modifier.kacaCairDatar(
    shape: Shape = RoundedCornerShape(18.dp),
): Modifier = this
    .clip(shape)
    .background(KacaCairIsiTipis)
    .border(1.dp, KacaCairGaris, shape)
