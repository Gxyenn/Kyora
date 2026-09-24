package com.kyora.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.GlassBorder
import com.kyora.app.ui.theme.GlassSurface
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary

/**
 * Tujuan navigasi utama Kyora.
 *
 * Sengaja hanya tiga, dan tanpa label teks: "Ongoing" dan "Populer" pindah ke dalam layar
 * Browse, jadi navbar tidak lagi berdesakan dan ikonnya tidak bertabrakan dengan tulisan.
 */
enum class KyoraTab(val route: String, val title: String, val icon: ImageVector) {
    HOME("home", "Home", KyoraIcons.Home),
    BROWSE("browse", "Browse", KyoraIcons.Apps),
    SCHEDULE("schedule", "Jadwal", KyoraIcons.CalendarMonth),
}

/**
 * Navbar bawah melayang — pill kaca membulat.
 *
 * Hanya ikon: tidak ada tag teks di bawah ikon, jadi tidak ada lagi tulisan yang menabrak
 * ikon dan bar-nya terlihat rapi. Ikon aktif membesar di dalam pill berwarna primary.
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
                .height(58.dp),
            shape = RoundedCornerShape(20.dp),
            color = GlassSurface,
            borderColor = GlassBorder,
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                KyoraTab.entries.forEach { tab ->
                    NavBarItem(
                        tab = tab,
                        selected = isSelected(currentRoute, tab),
                        onClick = { onSelect(tab) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun NavBarItem(
    tab: KyoraTab,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tint by animateColorAsState(
        targetValue = if (selected) KyoraPrimary else KyoraMutedForeground,
        label = "navTint",
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.1f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "navIconScale",
    )
    val pillAlpha by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        label = "navPillAlpha",
    )
    val interaction = remember { MutableInteractionSource() }

    Box(
        modifier
            .height(58.dp)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        // Latar pill untuk item aktif. Dibiarkan selalu ada dan hanya di-animasikan alpha-nya
        // supaya tidak ada lompatan ukuran saat berpindah tab.
        Box(
            Modifier
                .size(width = 52.dp, height = 34.dp)
                .alpha(pillAlpha)
                .clip(RoundedCornerShape(13.dp))
                .background(KyoraPrimary.copy(alpha = 0.16f))
        )
        Icon(
            imageVector = tab.icon,
            contentDescription = tab.title,
            tint = tint,
            modifier = Modifier
                .size(21.dp)
                .scale(iconScale),
        )
    }
}

private fun isSelected(currentRoute: String?, tab: KyoraTab): Boolean =
    currentRoute == tab.route

/** Jarak aman di bawah konten supaya tidak tertutup navbar. */
val NavBarReservedSpace = 104.dp
