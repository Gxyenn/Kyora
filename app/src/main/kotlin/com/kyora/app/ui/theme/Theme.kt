package com.kyora.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.kyora.app.R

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
 * Keluarga huruf Kyora: **Plus Jakarta Sans** (SIL Open Font License).
 *
 * Sengaja dibundel, bukan memakai huruf bawaan sistem: huruf bawaan berbeda-beda di tiap merek HP,
 * jadi tampilan Kyora ikut berubah dan terasa polos. Semua bobot yang dipakai aplikasi disertakan
 * sebagai berkas statis supaya tebal hurufnya pasti sama di semua perangkat.
 */
val KyoraFont = FontFamily(
    Font(R.font.plus_jakarta_sans_regular, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans_medium, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans_semibold, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans_bold, FontWeight.Bold),
    Font(R.font.plus_jakarta_sans_extrabold, FontWeight.ExtraBold),
)

/** Menyalin satu gaya tipografi apa pun agar memakai huruf Kyora. */
private fun TextStyle.kyora(): TextStyle = copy(fontFamily = KyoraFont)

/**
 * Tipografi Kyora.
 *
 * **Penting — kenapa SEMUA gaya di sini diisi `fontFamily`.** `MaterialTheme` menjadikan
 * `typography.bodyLarge` sebagai gaya teks bawaan (`LocalTextStyle`). Dulu `bodyLarge` tidak
 * didefinisikan, sehingga ia jatuh ke gaya bawaan Compose yang ber-huruf sistem — akibatnya
 * hampir semua teks masih memakai huruf bawaan HP walau huruf kustom sudah dibundel.
 *
 * Sekarang setiap gaya (termasuk `bodyLarge`) memakai [KyoraFont], jadi hurufnya benar-benar
 * berganti di seluruh aplikasi — bukan hanya di beberapa judul.
 */
private val Dasar = Typography()

private val KyoraTypography = Typography(
    displayLarge = Dasar.displayLarge.kyora(),
    displayMedium = Dasar.displayMedium.kyora(),
    displaySmall = Dasar.displaySmall.kyora().copy(
        fontWeight = FontWeight.ExtraBold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.5).sp,
    ),
    headlineLarge = Dasar.headlineLarge.kyora(),
    headlineMedium = Dasar.headlineMedium.kyora().copy(
        fontWeight = FontWeight.ExtraBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.4).sp,
    ),
    headlineSmall = Dasar.headlineSmall.kyora().copy(
        fontWeight = FontWeight.Bold,
        fontSize = 19.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.3).sp,
    ),
    titleLarge = Dasar.titleLarge.kyora().copy(
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleMedium = Dasar.titleMedium.kyora().copy(
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.1).sp,
    ),
    titleSmall = Dasar.titleSmall.kyora().copy(
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    bodyLarge = Dasar.bodyLarge.kyora().copy(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 21.sp,
    ),
    bodyMedium = Dasar.bodyMedium.kyora().copy(
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp,
    ),
    bodySmall = Dasar.bodySmall.kyora().copy(
        fontWeight = FontWeight.Normal,
        fontSize = 11.5.sp,
        lineHeight = 17.sp,
    ),
    labelLarge = Dasar.labelLarge.kyora().copy(
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.5.sp,
        lineHeight = 17.sp,
    ),
    labelMedium = Dasar.labelMedium.kyora().copy(
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 15.sp,
    ),
    labelSmall = Dasar.labelSmall.kyora().copy(
        fontWeight = FontWeight.SemiBold,
        fontSize = 10.sp,
        lineHeight = 13.sp,
    ),
)

/**
 * Gaya teks untuk kolom isian (`BasicTextField`) yang menuliskan `TextStyle` sendiri.
 *
 * `BasicTextField` tidak mewarisi `LocalTextStyle`, jadi tanpa helper ini kolom isian tetap
 * memakai huruf sistem walau sisa aplikasi sudah memakai Plus Jakarta Sans.
 */
fun kyoraFieldStyle(
    color: androidx.compose.ui.graphics.Color,
    fontSize: androidx.compose.ui.unit.TextUnit,
    lineHeight: androidx.compose.ui.unit.TextUnit? = null,
): TextStyle = TextStyle(
    color = color,
    fontFamily = KyoraFont,
    fontSize = fontSize,
    lineHeight = lineHeight ?: androidx.compose.ui.unit.TextUnit.Unspecified,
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
    ) {
        // Lapisan kedua: jadikan huruf Kyora sebagai gaya teks bawaan DI DALAM MaterialTheme.
        // Provider sebelumnya sempat ditaruh di luar MaterialTheme, sehingga ditimpa kembali oleh
        // `typography.bodyLarge` — inilah sebab hurufnya tidak pernah terasa berubah.
        val gaya = LocalTextStyle.current.copy(fontFamily = KyoraFont)
        CompositionLocalProvider(LocalTextStyle provides gaya) {
            content()
        }
    }
}
