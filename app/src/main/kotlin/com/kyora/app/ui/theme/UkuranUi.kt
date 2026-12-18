package com.kyora.app.ui.theme

import android.content.Context
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.ui.components.RuangBawah

/**
 * Kelas lebar layar berbasis `dp` asli perangkat (Window Width Size Class).
 *
 * - [KOMPAK]: `< 360 dp` (ponsel kecil, layar terbagi, atau jendela popup chat mengambang).
 * - [STANDAR]: `360..419 dp` (mayoritas ponsel Android).
 * - [LEBAR]: `420..599 dp` (ponsel layar besar atau mode lanskap ringkas).
 * - [TABLET]: `>= 600 dp` (tablet dan ponsel lipat terbuka).
 */
enum class KelasLayar {
    KOMPAK,
    STANDAR,
    LEBAR,
    TABLET,
}

/**
 * Token ukuran adaptif Kyora — seluruhnya dalam satuan `dp` dan `sp` berbasis lebar layar nyata
 * dan kepadatan (`density`) asli perangkat.
 *
 * Tidak ada penimpaan `densityDpi` atau skala piksel paksa: tata letak menyesuaikan ruang yang
 * tersedia secara proporsional sehingga kartu, bubble chat, avatar, lencana, banner gift, navbar,
 * dan kolom input selalu seimbang di berbagai resolusi serta ukuran layar Android.
 */
@Immutable
data class KyoraDimens(
    val kelas: KelasLayar,
    val lebarLayar: Dp,
    // ── Margin, padding layar, dan batas konten ───────────────────────────
    val paddingLayar: Dp,
    val lebarMaksKonten: Dp,
    val lebarMaksChat: Dp,
    val kolomGridAnime: Int,
    // ── Navbar & tab navigasi ─────────────────────────────────────────────
    val navBarTinggi: Dp,
    val navBarPaddingH: Dp,
    val navBarPaddingV: Dp,
    val navBarMaksLebar: Dp,
    val navBarIkon: Dp,
    val navBarLabelSp: TextUnit,
    val navBarBobotAktif: Float,
    val tabTinggiMin: Dp,
    val tabFontSp: TextUnit,
    // ── Kartu & bubble Global Chat / DM / Clan ────────────────────────────
    val chatPaddingH: Dp,
    val chatAvatar: Dp,
    val chatAvatarSlot: Dp,
    val chatMarginLawan: Dp,
    val chatGelembungMaks: Dp,
    val chatGelembungPadH: Dp,
    val chatGelembungPadV: Dp,
    val chatUsernameSp: Float,
    val chatBodySp: TextUnit,
    val chatBodyLineHeight: TextUnit,
    val chatBadgeSp: Float,
    val chatIdSp: Float,
    val chatWaktuSp: TextUnit,
    val chatFotoMaks: Dp,
    val chatKutipanMaks: Dp,
    val chatStiker: Dp,
    val chatStikerVideo: Dp,
    val chatGiftMaks: Dp,
    // ── Input pesan & tombol ──────────────────────────────────────────────
    val chatTombolIkon: Dp,
    val chatInputSp: TextUnit,
    val chatInputLineHeight: TextUnit,
    val chatDokPaddingH: Dp,
    val chatDokPaddingV: Dp,
    // ── Banner & kartu Gift Premium ───────────────────────────────────────
    val giftIkonBanner: Dp,
    val giftIkonKartu: Dp,
    val giftPadKartu: Dp,
) {
    val kompak: Boolean get() = kelas == KelasLayar.KOMPAK
    val tablet: Boolean get() = kelas == KelasLayar.TABLET
}

/** Menghitung [KyoraDimens] yang proporsional untuk lebar wadah/layar [lebarDp]. */
fun hitungKyoraDimens(lebarDp: Dp): KyoraDimens {
    val w = lebarDp.value
    val kelas = when {
        w < 360f -> KelasLayar.KOMPAK
        w < 420f -> KelasLayar.STANDAR
        w < 600f -> KelasLayar.LEBAR
        else -> KelasLayar.TABLET
    }
    return when (kelas) {
        KelasLayar.KOMPAK -> KyoraDimens(
            kelas = kelas,
            lebarLayar = lebarDp,
            paddingLayar = 12.dp,
            lebarMaksKonten = Dp.Unspecified,
            lebarMaksChat = Dp.Unspecified,
            kolomGridAnime = 3,
            navBarTinggi = 60.dp,
            navBarPaddingH = 10.dp,
            navBarPaddingV = 8.dp,
            navBarMaksLebar = Dp.Unspecified,
            navBarIkon = 20.dp,
            navBarLabelSp = 11.5.sp,
            navBarBobotAktif = 2.15f,
            tabTinggiMin = 38.dp,
            tabFontSp = 11.5.sp,
            chatPaddingH = 12.dp,
            chatAvatar = 40.dp,
            chatAvatarSlot = 58.dp,
            chatMarginLawan = 14.dp,
            chatGelembungMaks = Dp.Unspecified,
            chatGelembungPadH = 11.dp,
            chatGelembungPadV = 8.dp,
            chatUsernameSp = 14.5f,
            chatBodySp = 14.sp,
            chatBodyLineHeight = 20.sp,
            chatBadgeSp = 10.5f,
            chatIdSp = 10f,
            chatWaktuSp = 10.5.sp,
            chatFotoMaks = 168.dp,
            chatKutipanMaks = 176.dp,
            chatStiker = 96.dp,
            chatStikerVideo = 124.dp,
            chatGiftMaks = 236.dp,
            chatTombolIkon = 36.dp,
            chatInputSp = 13.5.sp,
            chatInputLineHeight = 19.sp,
            chatDokPaddingH = 12.dp,
            chatDokPaddingV = 8.dp,
            giftIkonBanner = 28.dp,
            giftIkonKartu = 38.dp,
            giftPadKartu = 12.dp,
        )

        KelasLayar.STANDAR -> KyoraDimens(
            kelas = kelas,
            lebarLayar = lebarDp,
            paddingLayar = 16.dp,
            lebarMaksKonten = Dp.Unspecified,
            lebarMaksChat = Dp.Unspecified,
            kolomGridAnime = 3,
            navBarTinggi = 64.dp,
            navBarPaddingH = 14.dp,
            navBarPaddingV = 10.dp,
            navBarMaksLebar = Dp.Unspecified,
            navBarIkon = 22.dp,
            navBarLabelSp = 12.sp,
            navBarBobotAktif = 2.3f,
            tabTinggiMin = 40.dp,
            tabFontSp = 12.sp,
            chatPaddingH = 16.dp,
            chatAvatar = 44.dp,
            chatAvatarSlot = 64.dp,
            chatMarginLawan = 24.dp,
            chatGelembungMaks = Dp.Unspecified,
            chatGelembungPadH = 12.dp,
            chatGelembungPadV = 9.dp,
            chatUsernameSp = 15.5f,
            chatBodySp = 14.5.sp,
            chatBodyLineHeight = 21.sp,
            chatBadgeSp = 11.5f,
            chatIdSp = 11f,
            chatWaktuSp = 11.sp,
            chatFotoMaks = 192.dp,
            chatKutipanMaks = 216.dp,
            chatStiker = 104.dp,
            chatStikerVideo = 140.dp,
            chatGiftMaks = 264.dp,
            chatTombolIkon = 40.dp,
            chatInputSp = 14.sp,
            chatInputLineHeight = 20.sp,
            chatDokPaddingH = 16.dp,
            chatDokPaddingV = 10.dp,
            giftIkonBanner = 32.dp,
            giftIkonKartu = 42.dp,
            giftPadKartu = 14.dp,
        )

        KelasLayar.LEBAR -> KyoraDimens(
            kelas = kelas,
            lebarLayar = lebarDp,
            paddingLayar = 18.dp,
            lebarMaksKonten = Dp.Unspecified,
            lebarMaksChat = 560.dp,
            kolomGridAnime = 3,
            navBarTinggi = 64.dp,
            navBarPaddingH = 16.dp,
            navBarPaddingV = 10.dp,
            navBarMaksLebar = 480.dp,
            navBarIkon = 22.dp,
            navBarLabelSp = 12.sp,
            navBarBobotAktif = 2.3f,
            tabTinggiMin = 40.dp,
            tabFontSp = 12.sp,
            chatPaddingH = 18.dp,
            chatAvatar = 46.dp,
            chatAvatarSlot = 68.dp,
            chatMarginLawan = 32.dp,
            chatGelembungMaks = 340.dp,
            chatGelembungPadH = 12.dp,
            chatGelembungPadV = 9.dp,
            chatUsernameSp = 16f,
            chatBodySp = 15.sp,
            chatBodyLineHeight = 22.sp,
            chatBadgeSp = 12f,
            chatIdSp = 11f,
            chatWaktuSp = 11.sp,
            chatFotoMaks = 216.dp,
            chatKutipanMaks = 240.dp,
            chatStiker = 108.dp,
            chatStikerVideo = 144.dp,
            chatGiftMaks = 280.dp,
            chatTombolIkon = 40.dp,
            chatInputSp = 14.sp,
            chatInputLineHeight = 20.sp,
            chatDokPaddingH = 18.dp,
            chatDokPaddingV = 10.dp,
            giftIkonBanner = 32.dp,
            giftIkonKartu = 42.dp,
            giftPadKartu = 14.dp,
        )

        KelasLayar.TABLET -> KyoraDimens(
            kelas = kelas,
            lebarLayar = lebarDp,
            paddingLayar = 24.dp,
            lebarMaksKonten = 760.dp,
            lebarMaksChat = 640.dp,
            kolomGridAnime = if (w >= 840f) 5 else 4,
            navBarTinggi = 64.dp,
            navBarPaddingH = 20.dp,
            navBarPaddingV = 10.dp,
            navBarMaksLebar = 520.dp,
            navBarIkon = 22.dp,
            navBarLabelSp = 12.5.sp,
            navBarBobotAktif = 2.3f,
            tabTinggiMin = 42.dp,
            tabFontSp = 12.5.sp,
            chatPaddingH = 24.dp,
            chatAvatar = 46.dp,
            chatAvatarSlot = 68.dp,
            chatMarginLawan = 48.dp,
            chatGelembungMaks = 420.dp,
            chatGelembungPadH = 13.dp,
            chatGelembungPadV = 10.dp,
            chatUsernameSp = 16f,
            chatBodySp = 15.sp,
            chatBodyLineHeight = 22.sp,
            chatBadgeSp = 12f,
            chatIdSp = 11.5f,
            chatWaktuSp = 11.sp,
            chatFotoMaks = 240.dp,
            chatKutipanMaks = 280.dp,
            chatStiker = 112.dp,
            chatStikerVideo = 148.dp,
            chatGiftMaks = 296.dp,
            chatTombolIkon = 42.dp,
            chatInputSp = 14.5.sp,
            chatInputLineHeight = 21.sp,
            chatDokPaddingH = 24.dp,
            chatDokPaddingV = 10.dp,
            giftIkonBanner = 34.dp,
            giftIkonKartu = 44.dp,
            giftPadKartu = 16.dp,
        )
    }
}

/** Provider token ukuran adaptif aktif untuk seluruh pohon Compose Kyora. */
val LocalKyoraDimens = staticCompositionLocalOf { hitungKyoraDimens(390.dp) }

/**
 * Ruang aman bawah untuk layar yang memiliki [com.kyora.app.ui.components.KyoraNavBar] melayang.
 *
 * Menghitung tinggi navbar aktual + inset bilah navigasi sistem (gestur maupun 3-tombol) +
 * tinggi Mini Player + ruang napas tambahan agar konten terbawah tidak pernah tertutup di HP mana pun.
 */
@Composable
fun ruangBawahNavbar(extra: Dp = 14.dp): Dp {
    val dimens = LocalKyoraDimens.current
    val insetNav = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return dimens.navBarTinggi + dimens.navBarPaddingV * 2 + insetNav + RuangBawah.mini + extra
}

/**
 * Ruang aman bawah untuk layar tanpa [com.kyora.app.ui.components.KyoraNavBar] (mis. katalog,
 * detail, pengaturan) agar konten tetap aman dari bilah navigasi sistem dan Mini Player.
 */
@Composable
fun ruangBawahAman(extra: Dp = 16.dp): Dp {
    val insetNav = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return insetNav + RuangBawah.mini + extra
}

/** Menambahkan jarak aman tepi horizontal untuk notch / kamera punch-hole saat mode lanskap. */
@Composable
fun Modifier.safeAreaHorizontal(): Modifier =
    this.windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))

/**
 * Kompatibilitas pemanggil lama: kepadatan sistem tidak lagi ditimpa secara paksa agar satuan
 * `dp`, `WindowInsets`, dialog, dan sheet konsisten mengikuti perangkat asli.
 */
fun kunciUkuranUi(dasar: Context): Context = dasar
