package com.kyora.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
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
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.StyleStore
import com.kyora.app.ui.theme.warnaAksen

/**
 * Tujuan navigasi utama Kyora.
 *
 * Hanya tiga, dan tanpa label teks: "Ongoing" dan "Populer" pindah ke dalam layar Browse, jadi
 * navbar tidak berdesakan dan ikonnya tidak bertabrakan dengan tulisan.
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
                .height(58.dp),
            shape = RoundedCornerShape(20.dp),
            color = GlassNavSurface,
            borderColor = GlassBorder,
        ) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val itemWidth = maxWidth / tabs.size
                val indicatorOffset by animateDpAsState(
                    targetValue = itemWidth * safeIndex,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                    label = "navIndicator",
                )

                Box(
                    Modifier
                        .offset(x = indicatorOffset)
                        .width(itemWidth)
                        .fillMaxHeight()
                        // Dengan lima tab, jarak dalam penanda dikecilkan supaya bentuknya tetap
                        // seimbang dan tidak bertabrakan dengan ikon tetangga.
                        .padding(horizontal = 8.dp, vertical = 11.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(warnaAksen().copy(alpha = 0.16f))
                        // Cahaya lembut di bawah ikon aktif — satu-satunya glow di navbar,
                        // sesuai prinsip: cahaya hanya untuk elemen yang sedang dipilih.
                        .drawBehind {
                            drawRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        warnaAksen().copy(alpha = 0.22f),
                                        Color.Transparent,
                                    ),
                                    center = Offset(size.width / 2f, size.height * 0.75f),
                                    radius = size.width * 0.9f,
                                ),
                            )
                        }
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
        targetValue = if (selected) warnaAksen() else KyoraMutedForeground,
        label = "navTint",
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.08f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "navIconScale",
    )
    val interaction = remember { MutableInteractionSource() }

    Box(
        modifier.clickable(
            interactionSource = interaction,
            indication = null,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        ),
        contentAlignment = Alignment.Center,
    ) {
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

/** Jarak aman di bawah konten supaya tidak tertutup navbar. */
val NavBarReservedSpace = 104.dp
