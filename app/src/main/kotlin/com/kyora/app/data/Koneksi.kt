package com.kyora.app.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities

/**
 * Pemeriksaan koneksi perangkat.
 *
 * Dipakai untuk menahan aplikasi di halaman pembuka ketika perangkat memang tidak punya internet.
 * Lebih baik menjelaskan keadaannya di awal daripada membiarkan pengguna masuk lalu menemukan
 * semua daftar kosong tanpa sebab yang jelas.
 *
 * Sengaja **tidak** memakai `NET_CAPABILITY_VALIDATED`: penanda itu kadang belum terpasang tepat
 * setelah perangkat menyambung, dan kalau dipakai aplikasi bisa menuduh "offline" padahal internet
 * baru saja tersambung. Cukup kemampuan INTERNET — yang penting bukan mode pesawat / tanpa jaringan.
 */
object Koneksi {

    /** Benar bila perangkat punya jaringan dengan kemampuan internet. */
    fun online(context: Context): Boolean = runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return true
        val jaringan = cm.activeNetwork ?: return false
        val sifat = cm.getNetworkCapabilities(jaringan) ?: return false
        sifat.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }.getOrDefault(true)
}
