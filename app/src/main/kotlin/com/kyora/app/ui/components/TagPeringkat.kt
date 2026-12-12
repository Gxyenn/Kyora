package com.kyora.app.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * **Tag peringkat Leaderboard** — kapsul kecil "TOP LEVEL 1/2/3" dan "TOP GIVEAWAY 1/2/3" untuk
 * pemegang top 1–3 di papan Level maupun papan Giveaway.
 *
 * Aturannya:
 *
 *   • gayanya mengikuti POSISI terbaru di papan — turun dari top 1 ke top 2 berarti warnanya
 *     berganti sendiri mengikuti versi top 2;
 *   • keluar dari top 3 → [rank] di luar 1..3 dan tag **tidak digambar sama sekali**;
 *   • hanya SATU tag yang dipakai (tidak bertumpuk): bila seseorang memegang peringkat di dua
 *     papan sekaligus, papan Donatur yang ditampilkan di umum;
 *   • tampilannya **efek minim**: gradasi halus + kilau tipis, tanpa sayap atau kerlip. Ini badge
 *     peringkat — tingkatnya di bawah pita Admin dan Developer.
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
    // Papan Giveaway: keluarga hijau (zamrud → teal → lime), beda dari Level (emas/es/perunggu).
    PapanPeringkat.GIVEAWAY -> when (rank) {
        1 -> "emerald.kapsul.none"
        2 -> "teal.kapsul.none"
        3 -> "lime.kapsul.none"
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
    PapanPeringkat.GIVEAWAY -> when (rank) {
        1 -> "TOP GIVEAWAY 1"
        2 -> "TOP GIVEAWAY 2"
        3 -> "TOP GIVEAWAY 3"
        else -> ""
    }
}

/**
 * Tag peringkat yang berlaku di umum untuk sebuah pengguna: prioritas papan Donatur bila ia
 * memegang dua peringkat sekaligus.
 * `null` bila ia tidak memegang top 3 mana pun.
 */
fun tagPeringkat(levelRank: Int, donorRank: Int): Pair<PapanPeringkat, Int>? = when {
    // Leaderboard donatur dihapus: hanya papan Level yang memberi tag.
    levelRank in 1..3 -> PapanPeringkat.LEVEL to levelRank
    else -> null
}

/**
 * Semua tag peringkat yang berlaku untuk seorang pengguna: Level dulu, lalu Giveaway. Seseorang
 * yang memegang top 3 di dua papan sekaligus menampilkan kedua tagnya; yang tidak memegang
 * apa pun mendapat daftar kosong.
 */
fun daftarTagPeringkat(levelRank: Int, giveawayRank: Int): List<Pair<PapanPeringkat, Int>> = buildList {
    if (levelRank in 1..3) add(PapanPeringkat.LEVEL to levelRank)
    if (giveawayRank in 1..3) add(PapanPeringkat.GIVEAWAY to giveawayRank)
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
    PapanPeringkat.GIVEAWAY -> when (rank) {
        1 -> Color(0xFF10B981)
        2 -> Color(0xFF14B8A6)
        else -> Color(0xFF84CC16)
    }
}

/**
 * Pita tag peringkat. Tidak menggambar apa pun bila [rank] di luar 1..3 — pemanggil tidak perlu
 * memeriksa sendiri.
 *
 * Tingkatnya di bawah Admin: tanpa sayap/kerlip, hanya gradasi halus, pantulan kaca tipis, dan
 * satu kilau pelan. Juara 1 sedikit lebih terang dan berkilau; juara 2–3 statis dan kalem.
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
    val kedua = lerp(aksen, Color(0xFFFFFFFF), 0.28f)
    val juara = rank == 1
    val waktu = waktuLencana(animasi = juara)
    val bentuk = RoundedCornerShape(50)
    Box(
        modifier
            .clip(bentuk)
            .drawWithCache {
                val w = size.width
                val h = size.height
                val gelapA = lerp(aksen, Color.Black, 0.30f)
                val gelapB = lerp(kedua, Color.Black, 0.38f)
                onDrawWithContent {
                    drawRect(Brush.horizontalGradient(listOf(gelapA, gelapB)))
                    // Pantulan kaca tipis di separuh atas.
                    drawRect(
                        Brush.verticalGradient(
                            0f to Color.White.copy(alpha = 0.26f),
                            0.5f to Color.White.copy(alpha = 0.04f),
                            0.51f to Color.Transparent,
                        ),
                    )
                    if (juara) {
                        val x = (waktu.value % 1f) * (w * 2.2f) - w * 0.6f
                        drawLine(
                            Color.White.copy(alpha = 0.32f),
                            Offset(x + h * 0.4f, -1f), Offset(x - h * 0.4f, h + 1f), h * 0.34f,
                        )
                    }
                    drawContent()
                }
            }
            .border(
                1.dp,
                Brush.horizontalGradient(
                    listOf(aksen.copy(alpha = if (juara) 0.95f else 0.65f), kedua.copy(alpha = if (juara) 0.95f else 0.65f)),
                ),
                bentuk,
            )
            .padding(horizontal = 6.dp, vertical = 1.dp),
    ) {
        Text(
            text = teks,
            color = Color.White,
            fontSize = fontSize.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.3.sp,
            lineHeight = (fontSize * 1.2f).sp,
            maxLines = 1,
        )
    }
}
