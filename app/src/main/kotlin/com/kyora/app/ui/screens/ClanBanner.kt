package com.kyora.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kyora.app.data.ClanSummary
import com.kyora.app.ui.components.Icon
import com.kyora.app.ui.components.kyoraClickable
import com.kyora.app.ui.icons.ClanIcons
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraGold
import com.kyora.app.ui.theme.KyoraPrimary

/** Warna identitas clan: tetap untuk ID yang sama, supaya tiap clan punya ciri sendiri. */
@Composable
internal fun warnaClan(id: String): Color {
    val palet = listOf(KyoraPrimary, Color(0xFF38BDF8), Color(0xFF2DD4BF), KyoraGold, Color(0xFFFF6B9D))
    return palet[Math.floorMod(id.hashCode(), palet.size)]
}

/** Lambang clan: logo bila ada, kalau tidak huruf TAG di atas gradien warna clan. */
@Composable
internal fun EmblemClan(logoUrl: String, tag: String, warna: Color, ukuran: Dp) {
    val bentuk = RoundedCornerShape(ukuran * 0.3f)
    Box(
        Modifier
            .size(ukuran)
            .clip(bentuk)
            .background(KyoraCard)
            .background(Brush.linearGradient(listOf(warna.copy(alpha = 0.55f), warna.copy(alpha = 0.14f))))
            .border(1.5.dp, warna.copy(alpha = 0.85f), bentuk),
        contentAlignment = Alignment.Center,
    ) {
        if (logoUrl.isNotBlank()) {
            AsyncImage(
                model = logoUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(ukuran).clip(bentuk),
            )
        } else {
            Text(
                tag.take(3),
                color = KyoraForeground,
                fontSize = (ukuran.value * 0.26f).sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
            )
        }
    }
}

/**
 * Banner Clan: sampul (gambar clan, atau motif warna clan bila belum diunggah), lambang, nama,
 * level, jumlah anggota, dan bar XP opsional.
 */
@Composable
internal fun BannerClanProfil(
    clan: ClanSummary,
    level: Int,
    modifier: Modifier = Modifier,
    progres: Float? = null,
    keteranganXp: String? = null,
    onClick: (() -> Unit)? = null,
) {
    val bentuk = RoundedCornerShape(28.dp)
    val aksen = warnaClan(clan.id)
    Column(
        modifier
            .fillMaxWidth()
            .clip(bentuk)
            .background(KyoraCard)
            .then(if (onClick != null) Modifier.kyoraClickable(onClick = onClick) else Modifier),
    ) {
        Box(Modifier.fillMaxWidth().height(116.dp).kilauBanner(aksen)) {
            Canvas(Modifier.matchParentSize()) {
                drawRect(Brush.linearGradient(listOf(aksen.copy(alpha = 0.55f), aksen.copy(alpha = 0.10f))))
                val pusat = Offset(size.width * 0.82f, size.height * 0.45f)
                for (i in 1..4) {
                    drawCircle(
                        Color.White.copy(alpha = 0.11f - i * 0.02f),
                        radius = size.height * 0.28f * i,
                        center = pusat,
                        style = Stroke(1.5.dp.toPx()),
                    )
                }
                val jarak = 22.dp.toPx()
                var x = -size.height
                while (x < size.width * 0.5f) {
                    drawLine(Color.White.copy(alpha = 0.06f), Offset(x, size.height), Offset(x + size.height, 0f), 5.dp.toPx())
                    x += jarak
                }
            }
            if (clan.bannerUrl.isNotBlank()) {
                AsyncImage(
                    model = clan.bannerUrl,
                    contentDescription = clan.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                )
            } else {
                Icon(
                    ClanIcons.ClanCrestActive,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.22f),
                    modifier = Modifier.align(Alignment.CenterEnd).padding(end = 30.dp).size(72.dp),
                )
            }
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color.Transparent, KyoraCard))))
            Text(
                "LV.$level",
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0x99000000))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
        Column(
            Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                EmblemClan(clan.logoUrl, clan.tag, aksen, 62.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        clan.name,
                        color = KyoraForeground,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        "[${clan.tag}] · ${clan.memberCount}/${clan.maxMembers} anggota",
                        color = aksen,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            if (clan.description.isNotBlank()) {
                Text(
                    clan.description,
                    color = KyoraForeground.copy(alpha = 0.72f),
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (progres != null) {
                Box(Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.10f))) {
                    Box(Modifier.fillMaxWidth(progres.coerceIn(0f, 1f)).fillMaxHeight().background(aksen))
                }
            }
            if (keteranganXp != null) {
                Text(keteranganXp, color = KyoraForeground.copy(alpha = 0.6f), fontSize = 11.sp)
            }
        }
    }
}
