package com.kyora.app.ui.components

import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.Arrangement
import com.kyora.app.ui.theme.KyoraPrimary
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Spacer
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.kyora.app.ui.icons.KyoraIcons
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
    BROWSE("browse", "Explore", KyoraIcons.Apps),
    SCHEDULE("schedule", "Jadwal", KyoraIcons.CalendarMonth),
    LIBRARY("library", "Koleksi", KyoraIcons.Bookmark),
    PROFILE("profile", "Profil", KyoraIcons.Person),
}

/**
 * Navbar bawah melayang bergaya "dok".
 *
 * Tab aktif **melebar** menjadi pil bergradien berisi ikon dan label; tab lain cukup ikon.
 * Lebar tiap tab dianimasikan, jadi pilnya terasa berpindah dengan mulus. Nama tab tetap
 * dibacakan pembaca layar lewat deskripsi ikon.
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
            .padding(horizontal = 20.dp, vertical = 8.dp)
    ) {
        GlassPanel(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp),
            shape = RoundedCornerShape(29.dp),
            color = GlassNavSurface,
            borderColor = KyoraPrimary.copy(alpha = 0.30f),
        ) {
            Row(
                Modifier
                    .fillMaxSize()
                    // Hairline putih tipis di atas permukaan dok: menyatu dengan kartu, bukan blok terpisah.
                    .border(0.8.dp, com.kyora.app.ui.theme.KyoraCardEdge, RoundedCornerShape(29.dp))
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEachIndexed { index, tab ->
                    val selected = index == safeIndex
                    val bobot by animateFloatAsState(
                        targetValue = if (selected) 2.1f else 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                        label = "navBobot",
                    )
                    NavBarItem(
                        tab = tab,
                        selected = selected,
                        onClick = { onSelect(index) },
                        modifier = Modifier
                            .weight(bobot)
                            .fillMaxHeight(),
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
    val haptic = LocalHapticFeedback.current
    val tint by animateColorAsState(
        targetValue = if (selected) Color.White else KyoraMutedForeground,
        label = "navTint",
    )
    val interaction = remember { MutableInteractionSource() }

    Row(
        modifier
            .clip(RoundedCornerShape(50))
            .then(
                if (selected) Modifier.background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        listOf(KyoraPrimary.copy(alpha = 0.95f), KyoraPrimary.copy(alpha = 0.78f)),
                    ),
                )
                else Modifier
            )
            .selectable(
                selected = selected,
                interactionSource = interaction,
                indication = null,
                role = Role.Tab,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            ),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = tab.icon,
            contentDescription = if (selected) null else tab.title,
            tint = tint,
            modifier = Modifier.size(21.dp),
        )
        if (selected) {
            Spacer(Modifier.width(6.dp))
            Text(
                tab.title,
                color = Color.White,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Jarak aman di bawah konten supaya tidak tertutup navbar. */
val NavBarReservedSpace = 90.dp
