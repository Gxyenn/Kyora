package com.kyora.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.kyora.app.R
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
 * Keluarga huruf Kyora: **Plus Jakarta Sans** (SIL Open Font License).
 *
 * Sengaja dibundel, bukan memakai huruf bawaan sistem: huruf bawaan berbeda-beda di tiap merek HP,
 * jadi tampilan Kyora ikut berubah dan terasa polos. Semua bobot yang dipakai aplikasi disertakan
 * sebagai berkas statis supaya tebal hurufnya pasti sama di semua perangkat — huruf variabel tidak
 * selalu diterapkan sistem sebagai bobot.
 */
private val KyoraFont = FontFamily(
    Font(R.font.plus_jakarta_sans_regular, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans_medium, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans_semibold, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans_bold, FontWeight.Bold),
    Font(R.font.plus_jakarta_sans_extrabold, FontWeight.ExtraBold),
)

/**
 * Tipografi: bobot & letter-spacing mengikuti versi web Kyora, sekarang dengan huruf yang sama
 * persis sehingga hierarkinya konsisten di semua perangkat.
 */
private val KyoraTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = KyoraFont,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.4).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = KyoraFont,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.3).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = KyoraFont,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = KyoraFont,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = KyoraFont,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = KyoraFont,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = KyoraFont,
        fontWeight = FontWeight.Normal,
        fontSize = 11.5.sp,
        lineHeight = 17.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = KyoraFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 10.sp,
        lineHeight = 13.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = KyoraFont,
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
    // Huruf disetel lewat LocalTextStyle, BUKAN hanya lewat MaterialTheme.typography.
    //
    // Alasannya penting: hampir semua teks di aplikasi ini menuliskan ukuran dan bobotnya sendiri
    // (mis. `fontSize = 12.sp`). Teks seperti itu mengambil huruf dari LocalTextStyle, bukan dari
    // tipografi Material — jadi tanpa baris ini huruf kustomnya hanya terpakai di beberapa tempat
    // dan seluruh aplikasi masih tampil dengan huruf bawaan HP.
    val gayaTeks = LocalTextStyle.current.copy(fontFamily = KyoraFont)

    // Kyora selalu tampil dalam mode gelap — sama seperti versi webnya.
    CompositionLocalProvider(LocalTextStyle provides gayaTeks) {
        MaterialTheme(
            colorScheme = KyoraColors,
            typography = KyoraTypography,
            content = content,
        )
    }
}
