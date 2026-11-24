package com.kyora.app.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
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

/** Lapisan 1 — isi kaca: kilau di atas, memudar, lalu sedikit menyala di kaki. */
val KacaCairIsi: Brush = Brush.verticalGradient(
    0.00f to Color(0x26FFFFFF),
    0.22f to Color(0x14FFFFFF),
    0.58f to Color(0x0AFFFFFF),
    1.00f to Color(0x12FFFFFF),
)

/** Lapisan 2 — pantulan miring dari kiri atas (specular). */
val KacaCairKilau: Brush = Brush.linearGradient(
    0.00f to Color(0x12FFFFFF),
    0.28f to Color(0x04FFFFFF),
    0.55f to Color(0x00FFFFFF),
)

/** Lapisan 3 — garis tepi: terang di sisi cahaya, gelap-tipis di tengah, menyala di ujung. */
val KacaCairGaris: Brush = Brush.linearGradient(
    0.00f to Color(0x52FFFFFF),
    0.30f to Color(0x16FFFFFF),
    0.68f to Color(0x0FFFFFFF),
    1.00f to Color(0x3AFFFFFF),
)

/** Isi kaca untuk permukaan kecil (chip, tile, baris) — lebih ringan dari [KacaCairIsi]. */
val KacaCairIsiTipis: Brush = Brush.verticalGradient(
    0.00f to Color(0x1FFFFFFF),
    1.00f to Color(0x0AFFFFFF),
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
    var m = this
        .shadow(
            elevation = elevasi,
            shape = shape,
            clip = false,
            ambientColor = Color.Black.copy(alpha = 0.55f),
            spotColor = aksen.copy(alpha = 0.22f),
        )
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
