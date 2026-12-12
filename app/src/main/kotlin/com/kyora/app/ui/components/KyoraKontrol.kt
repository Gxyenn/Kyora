package com.kyora.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonElevation
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import com.kyora.app.ui.theme.KyoraAccent
import com.kyora.app.ui.theme.KyoraAksiIsi
import com.kyora.app.ui.theme.KyoraIkonBrush
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraPrimaryBrush

/**
 * `Icon` Material yang otomatis memakai gradien Kyora bila warnanya warna aksen.
 * Ikon putih, abu-abu, dan ikon penanda (merah, emas, hijau) tetap apa adanya.
 */
@Composable
fun Icon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
) {
    val gradien = tint == KyoraPrimary || tint == KyoraAccent || tint.ungubiru()
    androidx.compose.material3.Icon(
        imageVector = imageVector,
        contentDescription = contentDescription,
        tint = tint,
        modifier = if (!gradien) modifier else modifier
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                drawRect(KyoraIkonBrush, blendMode = BlendMode.SrcAtop)
            },
    )
}

/** Warna pekat berona biru–ungu (bukan putih, abu-abu, atau biru verifikasi). */
private fun Color.ungubiru(): Boolean =
    alpha > 0.9f && blue > 0.75f && blue - green > 0.18f && blue - red > 0.08f && red > 0.3f

/** `Button` Material; tombol aksi utama diisi gradien Kyora. */
@Composable
fun Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = ButtonDefaults.shape,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    elevation: ButtonElevation? = ButtonDefaults.buttonElevation(),
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val gradien = enabled &&
        (colors.containerColor == KyoraAksiIsi || colors.containerColor == KyoraPrimary)
    androidx.compose.material3.Button(
        onClick = onClick,
        modifier = if (!gradien) modifier else modifier
            .minimumInteractiveComponentSize()
            .background(KyoraPrimaryBrush, shape),
        enabled = enabled,
        shape = shape,
        colors = if (!gradien) colors else colors.copy(containerColor = Color.Transparent),
        elevation = if (!gradien) elevation else null,
        border = border,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        content = content,
    )
}
