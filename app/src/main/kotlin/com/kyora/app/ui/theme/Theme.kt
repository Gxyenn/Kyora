package com.kyora.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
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
    // Material tetap memakai permukaan gelap solid: popup/sheet bawaan Material butuh latar
    // yang tidak tembus, sedangkan kartu aplikasi memakai kaca putih tipis (KyoraCard).
    surface = KacaDialog,
    // Komponen Material (dialog, menu, sheet) memakai keluarga surfaceContainer; tanpa ini
    // warnanya jatuh ke abu-abu bawaan dan beda sendiri dari popup Kyora.
    surfaceContainerLowest = KacaDialog,
    surfaceContainerLow = KacaDialog,
    surfaceContainer = KacaDialog,
    surfaceContainerHigh = KacaDialog,
    surfaceContainerHighest = LatarAtas,
    onSurface = KyoraForeground,
    surfaceVariant = KyoraMuted,
    onSurfaceVariant = KyoraMutedForeground,
    error = KyoraDestructive,
    onError = KyoraPrimaryForeground,
    // Material memakai `outline` untuk tepi OutlinedTextField, Divider, dan garis kartu. Dulu
    // keduanya `Color.Transparent`, jadi semua komponen Material tampil tanpa tepi dan menyatu
    // dengan latar gelap. Sekarang diisi garis rambut yang sama dengan kaca Kyora.
    outline = KyoraHairline,
    outlineVariant = KyoraHairlineSoft,
    scrim = KyoraBackground,
)

/**
 * Keluarga huruf Kyora: **Plus Jakarta Sans** (SIL Open Font License).
 *
 * Sora sebelumnya terasa "kaku/bergado" pada teks kecil. Plus Jakarta Sans dipilih karena
 * bentuknya lebih smooth dan hangat — tetap geometris modern, tetapi lengkungnya lebih lunak,
 * jadi nyaman dibaca lama tanpa kehilangan karakter. Semua bobot disertakan sebagai berkas
 * statis supaya tebal hurufnya pasti sama di setiap perangkat.
 */
val KyoraFont = FontFamily(
    Font(R.font.plus_jakarta_regular, FontWeight.Normal),
    Font(R.font.plus_jakarta_medium, FontWeight.Medium),
    Font(R.font.plus_jakarta_semibold, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_bold, FontWeight.Bold),
    Font(R.font.plus_jakarta_extrabold, FontWeight.ExtraBold),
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
        fontSize = 27.sp,
        lineHeight = 33.sp,
        letterSpacing = (-0.5).sp,
    ),
    headlineLarge = Dasar.headlineLarge.kyora(),
    headlineMedium = Dasar.headlineMedium.kyora().copy(
        fontWeight = FontWeight.ExtraBold,
        fontSize = 23.sp,
        lineHeight = 29.sp,
        letterSpacing = (-0.4).sp,
    ),
    headlineSmall = Dasar.headlineSmall.kyora().copy(
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.3).sp,
    ),
    titleLarge = Dasar.titleLarge.kyora().copy(
        fontWeight = FontWeight.Bold,
        fontSize = 18.5.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleMedium = Dasar.titleMedium.kyora().copy(
        fontWeight = FontWeight.Bold,
        fontSize = 15.5.sp,
        lineHeight = 21.sp,
        letterSpacing = (-0.1).sp,
    ),
    titleSmall = Dasar.titleSmall.kyora().copy(
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.5.sp,
        lineHeight = 19.sp,
    ),
    bodyLarge = Dasar.bodyLarge.kyora().copy(
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = Dasar.bodyMedium.kyora().copy(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = Dasar.bodySmall.kyora().copy(
        fontWeight = FontWeight.Normal,
        fontSize = 12.5.sp,
        lineHeight = 18.sp,
    ),
    labelLarge = Dasar.labelLarge.kyora().copy(
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    labelMedium = Dasar.labelMedium.kyora().copy(
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.5.sp,
        lineHeight = 16.sp,
    ),
    labelSmall = Dasar.labelSmall.kyora().copy(
        fontWeight = FontWeight.SemiBold,
        fontSize = 10.5.sp,
        lineHeight = 14.sp,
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
        // Sabuk pengaman ukuran UI: `kunciUkuranUi` (MainActivity.attachBaseContext) sudah menyamakan
        // lebar terkecil ke 360 dp, tetapi sebagian HP/ROM tetap menerapkan ulang DPI atau ukuran
        // font pilihan pengguna (mis. saat jendela diubah, mode layar terbagi, atau setelan
        // "ukuran tampilan"). Di sini kepadatan dikoreksi lagi dari ukuran jendela yang SEBENARNYA
        // dan skala font dikunci 1, supaya tampilan sama di semua ponsel. Tablet (>= 600 dp)
        // dibiarkan memakai ukuran bawaannya.
        val kepadatan = androidx.compose.ui.platform.LocalDensity.current
        val sisiPendekDp = androidx.compose.ui.platform.LocalConfiguration.current.smallestScreenWidthDp
        val kepadatanTetap = remember(kepadatan.density, kepadatan.fontScale, sisiPendekDp) {
            val rasio = if (sisiPendekDp in 280..599) sisiPendekDp / 360f else 1f
            androidx.compose.ui.unit.Density(
                density = kepadatan.density * (if (kotlin.math.abs(rasio - 1f) > 0.015f) rasio else 1f),
                fontScale = 1f,
            )
        }
        CompositionLocalProvider(
            androidx.compose.ui.platform.LocalDensity provides kepadatanTetap,
            LocalTextStyle provides gaya,
        ) {
            content()
        }
    }
}
