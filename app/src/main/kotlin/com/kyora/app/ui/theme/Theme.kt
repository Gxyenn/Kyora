package com.kyora.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val KyoraColors = darkColorScheme(
    primary = KyoraPrimary,
    onPrimary = KyoraPrimaryForeground,
    primaryContainer = KyoraPrimary,
    onPrimaryContainer = KyoraPrimaryForeground,
    secondary = KyoraSecondary,
    onSecondary = KyoraSecondaryForeground,
    tertiary = KyoraAccent,
    onTertiary = KyoraAccentForeground,
    background = KyoraBackground,
    onBackground = KyoraForeground,
    surface = KyoraCard,
    onSurface = KyoraForeground,
    surfaceVariant = KyoraMuted,
    onSurfaceVariant = KyoraMutedForeground,
    error = KyoraDestructive,
    onError = KyoraPrimaryForeground,
    outline = KyoraBorder,
    outlineVariant = KyoraBorder,
    scrim = KyoraBackground,
)

/**
 * Tipografi: web Kyora memakai "Plus Jakarta Sans". Font itu tidak di-bundle agar APK tetap
 * ringan, jadi kita pakai sans-serif sistem dengan bobot & letter-spacing yang sama supaya
 * hierarki visualnya tetap identik.
 */
private val KyoraTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.4).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.3).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 11.5.sp,
        lineHeight = 17.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 10.sp,
        lineHeight = 13.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 15.sp,
    ),
)

@Composable
fun KyoraTheme(
    @Suppress("UNUSED_PARAMETER") darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    // Kyora selalu tampil dalam mode gelap — sama seperti versi webnya.
    MaterialTheme(
        colorScheme = KyoraColors,
        typography = KyoraTypography,
        content = content,
    )
}
