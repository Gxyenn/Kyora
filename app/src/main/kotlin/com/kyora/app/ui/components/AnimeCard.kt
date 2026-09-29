package com.kyora.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kyora.app.data.Anime
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.GlassSurfaceSoft
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraGold
import com.kyora.app.ui.theme.KyoraAccent
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary

/**
 * Kartu anime — replika `AnimeCard.tsx` dari web Kyora.
 * Poster rasio 3:4, badge "EP n" kiri-atas, badge kualitas kanan-atas,
 * dan badge skor kaca kanan-bawah.
 */
@Composable
fun AnimeCard(
    anime: Anime,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showTitle: Boolean = true,
) {
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(KyoraCard)
            .border(1.dp, KyoraBorder.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
            .kyoraClickable(onClick = onClick)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(3f / 4f)
                .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
                .background(KyoraCard)
        ) {
            val poster = anime.poster
            if (!poster.isNullOrBlank()) {
                AsyncImage(
                    model = poster,
                    contentDescription = anime.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        KyoraIcons.BrokenImage,
                        contentDescription = null,
                        tint = KyoraMutedForeground,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            // Gradien bawah supaya badge tetap terbaca di atas poster terang.
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.55f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.55f),
                        )
                    )
            )

            EpisodeBadgeText(anime.episode)?.let { ep ->
                Box(Modifier.align(Alignment.TopStart).padding(7.dp)) {
                    EpisodeBadge(ep, overPoster = true)
                }
            }

            // Tag kualitas (HD/WEB-DL) sengaja dihapus dari kartu: tidak informatif dan
            // mengotori poster. Cukup tipe di bawah judul.

            val score = anime.score
            if (!score.isNullOrBlank()) {
                Row(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(7.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(GlassSurfaceSoft)
                        .border(1.dp, KyoraBorder.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 5.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text("★", color = KyoraGold, fontSize = 9.sp)
                    Text(
                        formatScore(score),
                        color = KyoraForeground,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        if (showTitle) {
            Column(Modifier.padding(horizontal = 8.dp, vertical = 7.dp)) {
                Text(
                    text = anime.title,
                    color = KyoraForeground,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 14.sp,
                )
                val sub = listOfNotNull(anime.type, anime.status).firstOrNull()
                if (sub != null) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = sub,
                        color = KyoraMutedForeground,
                        fontSize = 9.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** "9.30" -> "9.3", "N/A" -> apa adanya. */
fun formatScore(raw: String): String = runCatching { "%.1f".format(raw.toFloat()) }.getOrDefault(raw)

/**
 * Baris daftar anime — dipakai bersama oleh Jadwal, Browse, dan Cari.
 *
 * Bentuknya seragam (poster, judul, meta, badge EP, skor) supaya ketiga layar terasa satu
 * keluarga. Badge EP dibuat mencolok: gradien aksen + bayangan berwarna, jadi nomor episode
 * langsung terbaca tanpa harus dicari.
 */
@Composable
fun AnimeListRow(
    anime: Anime,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    index: Int? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(KyoraCard)
            .border(1.dp, KyoraBorder.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val episodeLabel = EpisodeBadgeText(anime.episode)
        // Poster 2:3 (84 × 126 dp) — rasio poster anime yang sebenarnya, jadi gambarnya tidak
        // lagi tampak "gepeng" seperti saat tingginya dipaksa pendek.
        Box(
            Modifier
                .width(84.dp)
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(12.dp))
                .background(KyoraBorder.copy(alpha = 0.35f))
        ) {
            val poster = anime.poster
            if (!poster.isNullOrBlank()) {
                AsyncImage(
                    model = poster,
                    contentDescription = anime.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        KyoraIcons.BrokenImage,
                        contentDescription = null,
                        tint = KyoraMutedForeground,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.55f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.45f),
                        )
                    )
            )
            // Badge EP menempel pada poster — tidak ada lagi kolom kanan terpisah yang membuat
            // baris terlihat bercelah dan tidak seimbang.
            episodeLabel?.let {
                Box(Modifier.align(Alignment.BottomStart).padding(6.dp)) {
                    EpisodeBadge(it, overPoster = true)
                }
            }
        }

        Spacer(Modifier.width(13.dp))
        // Kolom kanan mengalir dari atas: judul, baris meta, lalu baris bawah berisi nomor urut
        // dan skor. Tingginya mengikuti poster, sehingga semua baris seragam tanpa celah kosong.
        Column(Modifier.weight(1f)) {
            Text(
                anime.title,
                color = KyoraForeground,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 19.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(5.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                anime.type?.takeIf { it.isNotBlank() }?.let {
                    Text(it, color = KyoraMutedForeground, fontSize = 10.5.sp)
                }
                anime.status?.takeIf { it.isNotBlank() }?.let { status ->
                    Spacer(Modifier.width(7.dp))
                    Box(
                        Modifier
                            .size(3.dp)
                            .clip(RoundedCornerShape(50))
                            .background(KyoraBorder),
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        status,
                        color = KyoraMutedForeground.copy(alpha = 0.85f),
                        fontSize = 10.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        // Menyerahkan ruang, jadi teks panjang tidak menabrak elemen lain.
                        modifier = Modifier.weight(1f, fill = false),
                    )
                }
            }
            Spacer(Modifier.height(9.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (index != null) {
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(KyoraPrimary.copy(alpha = 0.16f))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            "#${index + 1}",
                            color = KyoraPrimary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                anime.score?.let { s ->
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(KyoraBorder.copy(alpha = 0.28f))
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("★", color = KyoraGold, fontSize = 9.5.sp)
                        Spacer(Modifier.width(3.dp))
                        Text(
                            formatScore(s),
                            color = KyoraForeground,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Nilai episode yang layak ditampilkan sebagai badge.
 *
 * Kalau kolom episode kosong atau bukan angka (mis. berupa kata status), badge tidak ditampilkan
 * supaya tidak muncul teks aneh seperti "EP MISS".
 */
fun EpisodeBadgeText(raw: String?): String? {
    val text = raw?.trim()?.takeIf { it.isNotBlank() } ?: return null
    // API sudah menaruh awalan "Eps"/"Episode", sehingga badge sempat tampil ganda
    // ("EP Eps 12"). Buang awalannya, lalu sisakan yang benar-benar angka.
    val lowered = text.lowercase()
    val withoutPrefix = when {
        lowered.startsWith("episode") -> text.substring(7)
        lowered.startsWith("eps") -> text.substring(3)
        lowered.startsWith("ep") -> text.substring(2)
        else -> text
    }.trim().trimStart('.', ':', '-', ' ', '\t')
    return withoutPrefix.takeIf { it.isNotBlank() && it.any(Char::isDigit) }
}

/**
 * Badge "EP n".
 *
 * @param overPoster `true` saat dipasang di atas poster (latar gelap transparan); `false` saat
 *   berada di atas permukaan gelap aplikasi (kaca terang transparan). Tidak ada gradien atau
 *   cahaya berwarna, jadi tidak bertabrakan dengan tema.
 */
@Composable
fun EpisodeBadge(number: String, overPoster: Boolean = false) {
    val shape = RoundedCornerShape(6.dp)
    val bg = if (overPoster) Color.Black.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.12f)
    val border = if (overPoster) Color.White.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.22f)
    val fg = if (overPoster) Color.White else KyoraForeground
    Box(
        Modifier
            .clip(shape)
            .background(bg)
            .border(1.dp, border, shape)
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Text(
            text = "EP $number",
            color = fg,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

/**
 * Kartu katalog bergaya editorial untuk Browse.
 *
 * Bukan kartu kotak dengan border dan latar, melainkan poster telanjang dengan nomor urut
 * kecil di atasnya dan judul besar di bawahnya — persis daftar isi majalah. Lebih lapang,
 * lebih sedikit "kotak", dan tipografinya yang membawa hierarki.
 */
@Composable
fun EditorialAnimeCard(
    anime: Anime,
    index: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() },
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(3f / 4f)
                .clip(RoundedCornerShape(10.dp))
                .background(KyoraCard)
                .border(1.dp, KyoraBorder.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
        ) {
            val poster = anime.poster
            if (!poster.isNullOrBlank()) {
                AsyncImage(
                    model = poster,
                    contentDescription = anime.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        KyoraIcons.BrokenImage,
                        contentDescription = null,
                        tint = KyoraMutedForeground,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.35f),
                            0.35f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.6f),
                        )
                    )
            )
            Text(
                "%02d".format(index + 1),
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(9.dp)
            )
        }
        Spacer(Modifier.height(9.dp))
        Text(
            text = anime.title,
            color = KyoraForeground,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 16.sp,
            maxLines = 2,
            minLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(3.dp))
        Text(
            listOfNotNull(anime.type, anime.status).joinToString(" · ").uppercase(),
            color = KyoraMutedForeground,
            fontSize = 9.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.8.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Grid statis 3 kolom (dipakai di beranda, di mana tiap seksi hanya menampilkan 12 item).
 * Untuk daftar panjang dengan paging, pakai LazyVerticalGrid di layar daftar.
 */
@Composable
fun AnimeGridStatic(
    items: List<Anime>,
    columns: Int = 3,
    onOpen: (Anime) -> Unit,
    modifier: Modifier = Modifier,
    limit: Int = 12,
) {
    val shown = items.take(limit)
    Column(modifier.fillMaxWidth()) {
        shown.chunked(columns).forEach { row ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(11.dp),
            ) {
                row.forEach { anime ->
                    AnimeCard(
                        anime = anime,
                        onClick = { onOpen(anime) },
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
