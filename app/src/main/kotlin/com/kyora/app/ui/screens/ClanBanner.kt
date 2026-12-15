package com.kyora.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.kyora.app.data.ClanSummary
import com.kyora.app.ui.components.Icon
import com.kyora.app.ui.components.kyoraClickable
import com.kyora.app.ui.icons.ClanIcons
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary

/**
 * Banner Clan dengan gaya identik banner Explore (rasio, radius 28dp, kilau, overlay gelap +
 * glow ungu halus, tipografi di atas banner).
 */
@Composable
internal fun BannerClanProfil(
    clan: ClanSummary,
    level: Int,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val bentuk = RoundedCornerShape(28.dp)
    val aksen = KyoraPrimary
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(148.dp)
            .clip(bentuk)
            .background(
                Brush.verticalGradient(
                    listOf(aksen.copy(alpha = 0.24f), aksen.copy(alpha = 0.06f), KyoraCard),
                ),
            )
            .kilauBanner(aksen)
            .then(if (onClick != null) Modifier.kyoraClickable(onClick = onClick) else Modifier),
    ) {
        if (clan.bannerUrl.isNotBlank()) {
            AsyncImage(
                model = clan.bannerUrl,
                contentDescription = clan.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xCC111017),
                                aksen.copy(alpha = 0.18f),
                                Color(0xE6111017),
                            ),
                        ),
                    ),
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(ClanIcons.ClanCrestActive, contentDescription = null, tint = aksen, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "[${clan.tag}]",
                        color = aksen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.8.sp,
                    )
                }
                Text(
                    "LV.$level · ${clan.memberCount}/${clan.maxMembers}",
                    color = KyoraForeground,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(aksen.copy(alpha = 0.22f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (clan.logoUrl.isNotBlank()) {
                    AsyncImage(
                        model = clan.logoUrl,
                        contentDescription = clan.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(44.dp).clip(CircleShape),
                    )
                } else {
                    Box(
                        Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(aksen.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(ClanIcons.ClanCrest, contentDescription = null, tint = aksen, modifier = Modifier.size(24.dp))
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        clan.name,
                        color = KyoraForeground,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (clan.description.isNotBlank()) {
                        Text(
                            clan.description,
                            color = KyoraMutedForeground,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
