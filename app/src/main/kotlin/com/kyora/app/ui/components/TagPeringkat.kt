package com.kyora.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * **Tag peringkat Leaderboard** — kapsul kecil "TOP LEVEL 1/2/3" dan "TOP DONATUR 1/2/3" untuk
 * pemegang top 1–3 di papan Level maupun papan Donatur.
 *
 * Aturannya:
 *
 *   • gayanya mengikuti POSISI terbaru di papan — turun dari top 1 ke top 2 berarti warnanya
 *     berganti sendiri mengikuti versi top 2;
 *   • keluar dari top 3 → [rank] di luar 1..3 dan tag **tidak digambar sama sekali**;
 *   • hanya SATU tag yang dipakai (tidak bertumpuk): bila seseorang memegang peringkat di dua
 *     papan sekaligus, papan Donatur yang ditampilkan di umum;
 *   • tampilannya sengaja **datar dan sederhana**: satu warna aksen, tanpa sayap, kerlip, atau
 *     gradien logam. Ini badge peringkat, bukan badge peran Developer/Admin — jadi tidak pernah
 *     memakai gaya pita peran.
 *
 * Tag ini dihitung server dari peringkat (kolom `leader_level_rank` / `leader_donor_rank`),
 * jadi tidak bisa dipasang manual dan tidak pernah tersangkut setelah posisi lepas.
 */

/** Kode gaya pita (format `warna.bentuk.ikon`) milik peringkat di [papan]. */
fun gayaTagPapan(papan: PapanPeringkat, rank: Int): String = when (papan) {
    // Papan Level: emas → perak/es → perunggu, semuanya kapsul datar.
    PapanPeringkat.LEVEL -> when (rank) {
        1 -> "amber.kapsul.none"
        2 -> "cyan.kapsul.none"
        3 -> "orange.kapsul.none"
        else -> ""
    }
    // Papan Donatur: keluarga warna berbeda (pink/rose).
    PapanPeringkat.DONATUR -> when (rank) {
        1 -> "pink.kapsul.none"
        2 -> "rose.kapsul.none"
        3 -> "rose.kapsul.none"
        else -> ""
    }
}

/** Teks pita milik peringkat di [papan]. Kosong bila bukan top 3. */
fun teksTagPapan(papan: PapanPeringkat, rank: Int): String = when (papan) {
    PapanPeringkat.LEVEL -> when (rank) {
        1 -> "TOP LEVEL 1"
        2 -> "TOP LEVEL 2"
        3 -> "TOP LEVEL 3"
        else -> ""
    }
    PapanPeringkat.DONATUR -> when (rank) {
        1 -> "TOP DONATUR 1"
        2 -> "TOP DONATUR 2"
        3 -> "TOP DONATUR 3"
        else -> ""
    }
}

/**
 * Tag peringkat yang berlaku di umum untuk sebuah pengguna: prioritas papan Donatur bila ia
 * memegang dua peringkat sekaligus (sama seperti aturan satu bingkai di [bingkaiPeringkat]).
 * `null` bila ia tidak memegang top 3 mana pun.
 */
fun tagPeringkat(levelRank: Int, donorRank: Int): Pair<PapanPeringkat, Int>? = when {
    donorRank in 1..3 -> PapanPeringkat.DONATUR to donorRank
    levelRank in 1..3 -> PapanPeringkat.LEVEL to levelRank
    else -> null
}

/** Satu warna aksen per papan/peringkat — cukup untuk membedakan juara tanpa efek berlebihan. */
fun warnaTagPeringkat(papan: PapanPeringkat, rank: Int): Color = when (papan) {
    PapanPeringkat.LEVEL -> when (rank) {
        1 -> Color(0xFFF59E0B)
        2 -> Color(0xFF38BDF8)
        else -> Color(0xFFFB923C)
    }
    PapanPeringkat.DONATUR -> when (rank) {
        1 -> Color(0xFFF43F5E)
        2 -> Color(0xFFFB7185)
        else -> Color(0xFFFDA4AF)
    }
}

/**
 * Pita tag peringkat. Tidak menggambar apa pun bila [rank] di luar 1..3 — pemanggil tidak perlu
 * memeriksa sendiri.
 */
@Composable
fun TagPeringkat(
    papan: PapanPeringkat,
    rank: Int,
    modifier: Modifier = Modifier,
    fontSize: Float = 7.5f,
) {
    val teks = teksTagPapan(papan, rank)
    if (teks.isBlank()) return
    val aksen = warnaTagPeringkat(papan, rank)
    // Juara 1 sedikit lebih tegas (isi & garis lebih pekat), tetapi bentuknya sama dengan posisi
    // lain — tidak ada efek mewah yang membedakan secara berlebihan.
    val juara = rank == 1
    val isi = aksen.copy(alpha = if (juara) 0.26f else 0.18f)
    val garis = aksen.copy(alpha = if (juara) 0.70f else 0.50f)
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .background(isi)
            .border(1.dp, garis, RoundedCornerShape(50))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Text(
            text = teks,
            color = lerp(aksen, Color.White, 0.55f),
            fontSize = fontSize.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}
