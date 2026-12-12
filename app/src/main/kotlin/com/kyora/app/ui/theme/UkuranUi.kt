package com.kyora.app.ui.theme

import android.content.Context
import android.content.res.Configuration
import android.hardware.display.DisplayManager
import android.util.DisplayMetrics
import android.view.Display
import kotlin.math.min
import kotlin.math.roundToInt

/** Lebar rancangan UI (dp) untuk ponsel. */
private const val LEBAR_RANCANGAN_DP = 360f

/**
 * Membuat ukuran UI **sama di semua ponsel**, apa pun DPI ("lebar terkecil") dan ukuran font yang
 * dipilih pengguna: sisi pendek layar selalu dihitung [LEBAR_RANCANGAN_DP] dp dan skala font 1.
 * Tablet (dilihat dari kepadatan bawaan pabrik) tetap memakai ukuran bawaannya.
 */
fun kunciUkuranUi(dasar: Context): Context =
    // Dipanggil dari attachBaseContext, sebelum apa pun siap: kegagalan di sini tidak boleh
    // membuat aplikasi force close. Kalau gagal, pakai ukuran bawaan sistem.
    runCatching { hitungKunciUkuranUi(dasar) }.getOrDefault(dasar)

private fun hitungKunciUkuranUi(dasar: Context): Context {
    val layar = dasar.getSystemService(DisplayManager::class.java)?.getDisplay(Display.DEFAULT_DISPLAY)
        ?: return dasar
    val ukuran = DisplayMetrics()
    @Suppress("DEPRECATION")
    layar.getRealMetrics(ukuran)
    val sisiPendek = min(ukuran.widthPixels, ukuran.heightPixels)
    if (sisiPendek <= 0) return dasar

    val lebarBawaan = sisiPendek * 160f / DisplayMetrics.DENSITY_DEVICE_STABLE
    val lebar = if (lebarBawaan >= 600f) lebarBawaan else LEBAR_RANCANGAN_DP

    val atur = Configuration(dasar.resources.configuration)
    atur.densityDpi = (sisiPendek * 160f / lebar).roundToInt()
    atur.fontScale = 1f
    return dasar.createConfigurationContext(atur)
}
