package com.kyora.app.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale

/**
 * Klik yang terasa hidup.
 *
 * Elemen mengecil sedikit saat ditekan lalu memantul balik dengan pegas — jargon animasinya
 * "spring". Ini yang membuat sentuhan terasa nyata; tanpa ini tombol hanya diam lalu berpindah
 * halaman, dan seluruh aplikasi terasa datar.
 *
 * Ripple tetap dipakai sebagai indikasi sentuh, jadi ada dua umpan balik sekaligus: ripple dan
 * skala.
 */
@Composable
fun Modifier.kyoraClickable(
    enabled: Boolean = true,
    scaleTo: Float = 0.96f,
    onClick: () -> Unit,
): Modifier {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) scaleTo else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow,
        ),
        label = "pressScale",
    )
    return this
        .scale(scale)
        .clickable(
            interactionSource = interaction,
            indication = ripple(),
            enabled = enabled,
            onClick = onClick,
        )
}

/** Varian untuk elemen kecil (chip, ikon) yang tidak perlu mengecil sebanyak kartu. */
@Composable
fun Modifier.kyoraClickableTight(
    enabled: Boolean = true,
    onClick: () -> Unit,
): Modifier = kyoraClickable(enabled = enabled, scaleTo = 0.93f, onClick = onClick)
