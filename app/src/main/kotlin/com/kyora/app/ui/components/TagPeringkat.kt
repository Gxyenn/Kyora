package com.kyora.app.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * **Tag peringkat Leaderboard** — pita kecil "JUARA 1/2/3" dan "TOP DONATUR" untuk pemegang
 * top 1–3 di papan Level maupun papan Donatur.
 *
 * Sistemnya sama persis dengan bingkai peringkat (lihat [bingkaiPapan]):
 *
 *   • gayanya mengikuti POSISI terbaru di papan — turun dari top 1 ke top 2 berarti pita yang
 *     sedang dipakai berubah sendiri menjadi versi top 2 (warna/bentuk sedang), begitu juga
 *     sebaliknya;
 *   • keluar dari top 3 → tag hilang otomatis;
 *   • hanya SATU tag yang dipakai (tidak bertumpuk): bila seseorang memegang peringkat di dua
 *     papan sekaligus, papan Donatur yang ditampilkan di umum — papan lain tetap tampil di
 *     halaman leaderboardnya masing-masing.
 *
 * Tag ini dihitung server dari peringkat (kolom `leader_level_rank` / `leader_donor_rank`),
 * jadi tidak bisa dipasang manual dan tidak pernah tersangkut setelah posisi lepas.
 */

/** Kode gaya pita (format `warna.bentuk.ikon[.tema][.bingkai]`) milik peringkat di [papan]. */
fun gayaTagPapan(papan: PapanPeringkat, rank: Int): String = when (papan) {
    // Papan Level: emas megah → perak/es sedang → perunggu senja sederhana.
    PapanPeringkat.LEVEL -> when (rank) {
        1 -> "amber.pita.mahkota.emas.kaisar"
        2 -> "cyan.kapsul.permata.es.cincin"
        3 -> "orange.lurus.star.senja"
        else -> ""
    }
    // Papan Donatur: keluarga warna berbeda (pink/rose + tema hati).
    PapanPeringkat.DONATUR -> when (rank) {
        1 -> "pink.berlian.hati.neon.aurora"
        2 -> "rose.kapsul.hati.klasik.cincin"
        3 -> "rose.lurus.hati.klasik"
        else -> ""
    }
}

/** Teks pita milik peringkat di [papan]. Kosong bila bukan top 3. */
fun teksTagPapan(papan: PapanPeringkat, rank: Int): String = when (papan) {
    PapanPeringkat.LEVEL -> when (rank) {
        1 -> "JUARA 1"
        2 -> "JUARA 2"
        3 -> "JUARA 3"
        else -> ""
    }
    PapanPeringkat.DONATUR -> when (rank) {
        1 -> "TOP DONATUR"
        2 -> "DONATUR 2"
        3 -> "DONATUR 3"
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
    TagDevBanner(
        style = gayaTagDev(gayaTagPapan(papan, rank)),
        teks = teks,
        fontSize = fontSize,
        // Hanya juara satu yang megah (sayap + kerlip); posisi lain rapi dan sederhana.
        megah = rank == 1,
        modifier = modifier,
    )
}
