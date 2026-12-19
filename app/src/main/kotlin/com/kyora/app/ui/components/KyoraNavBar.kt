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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import com.kyora.app.ui.theme.cahayaLembut
import com.kyora.app.ui.theme.safeAreaHorizontal
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.kyora.app.ui.icons.KyoraIcons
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

/** Warna latar navbar beranda: #1C1A24, solid. */
val WarnaNavBar = Color(0xFF1C1A24)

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
    val dimens = com.kyora.app.ui.theme.LocalKyoraDimens.current
    val radiusDok = dimens.navBarTinggi / 2

    Box(
        modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .safeAreaHorizontal()
            .padding(horizontal = dimens.navBarPaddingH, vertical = dimens.navBarPaddingV),
        contentAlignment = Alignment.Center,
    ) {
        // Warna solid #1C1A24 — tanpa kilau/blur kaca dan tanpa semburat ungu.
        Box(
            modifier = Modifier
                .then(
                    if (dimens.navBarMaksLebar != androidx.compose.ui.unit.Dp.Unspecified) {
                        Modifier.widthIn(max = dimens.navBarMaksLebar)
                    } else Modifier,
                )
                .fillMaxWidth()
                .height(dimens.navBarTinggi)
                .clip(RoundedCornerShape(radiusDok))
                .background(WarnaNavBar),
        ) {
            Row(
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = if (dimens.kompak) 6.dp else 8.dp, vertical = if (dimens.kompak) 6.dp else 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEachIndexed { index, tab ->
                    val selected = index == safeIndex
                    val bobot by animateFloatAsState(
                        targetValue = if (selected) dimens.navBarBobotAktif else 1f,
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
    val dimens = com.kyora.app.ui.theme.LocalKyoraDimens.current
    val haptic = LocalHapticFeedback.current
    val tint by animateColorAsState(
        targetValue = if (selected) Color.White else KyoraMutedForeground,
        label = "navTint",
    )
    val interaction = remember { MutableInteractionSource() }

    Row(
        modifier
            .then(
                if (selected) Modifier.cahayaLembut(jangkauan = 10.dp, intensitas = 0.22f, geserY = 3.dp)
                else Modifier
            )
            .clip(RoundedCornerShape(50))
            .then(
                if (selected) Modifier.background(com.kyora.app.ui.theme.KyoraPrimaryBrush)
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
            )
            .padding(horizontal = if (selected) (if (dimens.kompak) 6.dp else 8.dp) else 0.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = tab.icon,
            contentDescription = if (selected) null else tab.title,
            tint = tint,
            modifier = Modifier.size(dimens.navBarIkon),
        )
        if (selected) {
            Spacer(Modifier.width(if (dimens.kompak) 5.dp else 7.dp))
            Text(
                tab.title,
                color = Color.White,
                fontSize = dimens.navBarLabelSp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Jarak aman bawaan di bawah konten supaya tidak tertutup navbar (untuk layar yang juga memakai [com.kyora.app.ui.theme.ruangBawahNavbar]). */
val NavBarReservedSpace = 104.dp
