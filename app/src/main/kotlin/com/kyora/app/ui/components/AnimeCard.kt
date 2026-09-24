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

            anime.episode?.let { ep ->
                Box(
                    Modifier
                        .align(Alignment.TopStart)
                        .padding(7.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(KyoraPrimary)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        "EP $ep",
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            anime.quality?.let { q ->
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(7.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(GlassSurfaceSoft)
                        .border(1.dp, KyoraBorder.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(
                        q,
                        color = KyoraForeground,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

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
