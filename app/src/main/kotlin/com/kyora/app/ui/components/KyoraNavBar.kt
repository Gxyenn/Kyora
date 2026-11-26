package com.kyora.app.ui.components

import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraForeground
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Column
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.GlassBorder
import com.kyora.app.ui.theme.GlassNavSurface
import com.kyora.app.ui.theme.KyoraMutedForeground

/**
 * Tujuan navigasi utama Kyora.
 *
 * Lima tujuan, masing-masing ikon dengan label pendek. "Ongoing" dan "Populer" ada di dalam
 * layar Browse.
 */
enum class KyoraTab(val route: String, val title: String, val icon: ImageVector) {
    HOME("home", "Home", KyoraIcons.Home),
    BROWSE("browse", "Jelajah", KyoraIcons.Apps),
    SCHEDULE("schedule", "Jadwal", KyoraIcons.CalendarMonth),
    LIBRARY("library", "Koleksi", KyoraIcons.Bookmark),
    PROFILE("profile", "Profil", KyoraIcons.Person),
}

/**
 * Navbar bawah melayang.
 *
 * Penanda tab aktif **meluncur** dari satu tab ke tab berikutnya, bukan berkedip hilang-timbul.
 * Perpindahan yang mengalir seperti ini yang membuat navigasi terasa halus; sebelumnya tiap tab
 * hanya menyalakan dan mematikan latarnya sendiri, sehingga perpindahan terasa melompat.
 *
 * Setiap ketukan juga memberi umpan balik haptik halus.
 *
 * Permukaannya memakai [GlassNavSurface] yang jauh lebih opak daripada panel kaca biasa.
 * Sebelumnya navbar hanya 80% opak, sehingga tulisan di belakangnya masih mengganggu;
 * sekarang isi halaman tidak lagi menembus navbar.
 */
@Composable
fun KyoraNavBar(
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tabs = KyoraTab.entries
    val safeIndex = selectedIndex.coerceIn(0, tabs.lastIndex)

    Box(
        modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        GlassPanel(
            modifier = Modifier
                .fillMaxWidth()
                .height(70.dp),
            shape = RoundedCornerShape(24.dp),
            color = GlassNavSurface,
            borderColor = GlassBorder,
        ) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val itemWidth = maxWidth / tabs.size
                val lebarPenanda = 52.dp
                val indicatorOffset by animateDpAsState(
                    targetValue = itemWidth * safeIndex + (itemWidth - lebarPenanda) / 2,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                    label = "navIndicator",
                )

                // Tab aktif: pil ungu lembut di belakang ikon yang meluncur antar tab.
                Box(
                    Modifier
                        .offset(x = indicatorOffset, y = 9.dp)
                        .size(width = lebarPenanda, height = 30.dp)
                        .clip(RoundedCornerShape(50))
                        .background(KyoraPrimary.copy(alpha = 0.22f))
                )

                Row(Modifier.fillMaxSize()) {
                    tabs.forEachIndexed { index, tab ->
                        val selected = index == safeIndex
                        NavBarItem(
                            tab = tab,
                            selected = selected,
                            onClick = { onSelect(index) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }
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
    val haptic = LocalHapticFeedback.current
    val tint by animateColorAsState(
        targetValue = if (selected) KyoraPrimary else KyoraMutedForeground,
        label = "navTint",
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.08f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "navIconScale",
    )
    val interaction = remember { MutableInteractionSource() }

    Column(
        modifier
            .selectable(
                selected = selected,
                interactionSource = interaction,
                indication = null,
                role = Role.Tab,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            )
            .padding(top = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.height(30.dp), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = tab.icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier
                    .size(21.dp)
                    .scale(iconScale),
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            tab.title,
            color = if (selected) KyoraForeground else KyoraMutedForeground,
            fontSize = 10.5.sp,
            lineHeight = 14.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
        )
    }
}

/** Jarak aman di bawah konten supaya tidak tertutup navbar. */
val NavBarReservedSpace = 104.dp
