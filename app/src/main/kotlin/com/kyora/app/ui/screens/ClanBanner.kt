package com.kyora.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.kyora.app.ui.components.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.ui.components.kyoraClickable
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground

private val BIRU_CLAN = Color(0xFF38BDF8)

/**
 * Banner **Clan** di Explore, senada dengan banner Leaderboard dan Afinitas. Fiturnya masih
 * dikembangkan: belum ada layar tujuan, mengetuk hanya memberi tahu.
 */
@Composable
internal fun BannerClan() {
    val konteks = LocalContext.current
    val bentuk = RoundedCornerShape(28.dp)
    Column(
        Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .bingkaiMewah(aksen = BIRU_CLAN, bentuk = bentuk, tebal = 1.5.dp, cahaya = 14.dp)
            .clip(bentuk)
            .background(
                Brush.verticalGradient(
                    listOf(BIRU_CLAN.copy(alpha = 0.22f), BIRU_CLAN.copy(alpha = 0.05f), KyoraCard),
                ),
            )
            .kyoraClickable(onClick = {
                Toast.makeText(konteks, "Clan masih dalam pengembangan", Toast.LENGTH_SHORT).show()
            })
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Icon(KyoraIcons.Groups, contentDescription = null, tint = BIRU_CLAN, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                "CLAN",
                color = KyoraForeground,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                "SEGERA HADIR",
                color = BIRU_CLAN,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(BIRU_CLAN.copy(alpha = 0.16f))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }
        Spacer(Modifier.height(14.dp))
        Box(
            Modifier.size(56.dp).clip(CircleShape).background(BIRU_CLAN.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(KyoraIcons.Lock, contentDescription = "Terkunci", tint = BIRU_CLAN, modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text(
            "Masih tahap pengembangan",
            color = KyoraMutedForeground,
            fontSize = 11.5.sp,
            textAlign = TextAlign.Center,
        )
    }
}
