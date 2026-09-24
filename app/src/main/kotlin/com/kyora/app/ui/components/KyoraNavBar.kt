package com.kyora.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.GlassBorder
import com.kyora.app.ui.theme.GlassSurface
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary

/** Tujuan navigasi utama Kyora. */
enum class KyoraTab(val route: String, val label: String, val icon: ImageVector) {
    HOME("home", "Home", KyoraIcons.Home),
    ONGOING("list/ongoing", "Ongoing", KyoraIcons.PlayCircle),
    SCHEDULE("schedule", "Jadwal", KyoraIcons.CalendarMonth),
    POPULAR("list/popular", "Populer", KyoraIcons.Whatshot),
}

/**
 * Navbar bawah melayang — replika `Navbar.tsx` web: pill kaca dengan sudut membulat,
 * ikon aktif membesar + berwarna primary.
 */
@Composable
fun KyoraNavBar(
    currentRoute: String?,
    onSelect: (KyoraTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        GlassPanel(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp),
            shape = RoundedCornerShape(20.dp),
            color = GlassSurface,
            borderColor = GlassBorder,
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                KyoraTab.entries.forEach { tab ->
                    val selected = isSelected(currentRoute, tab)
                    val tint by animateColorAsState(
                        targetValue = if (selected) KyoraPrimary else KyoraMutedForeground,
                        label = "navTint",
                    )
                    val scale by animateFloatAsState(
                        targetValue = if (selected) 1.1f else 1f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "navScale",
                    )
                    val interaction = remember { MutableInteractionSource() }
                    Column(
                        Modifier
                            .weight(1f)
                            .height(60.dp)
                            .clickable(
                                interactionSource = interaction,
                                indication = null,
                            ) { onSelect(tab) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box(
                            Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(
                                    if (selected) KyoraPrimary.copy(alpha = 0.13f)
                                    else Color.Transparent
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = tint,
                                modifier = Modifier
                                    .size(18.dp)
                                    .scale(scale),
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            color = tint,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.scale(if (selected) 1f else 0.96f),
                        )
                    }
                }
            }
        }
    }
}

private fun isSelected(currentRoute: String?, tab: KyoraTab): Boolean {
    if (currentRoute == null) return false
    return when (tab) {
        KyoraTab.HOME -> currentRoute == KyoraTab.HOME.route
        else -> currentRoute == tab.route
    }
}
