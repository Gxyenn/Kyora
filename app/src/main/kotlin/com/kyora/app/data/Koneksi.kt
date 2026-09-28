package com.kyora.app.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities

/**
 * Pemeriksaan koneksi perangkat.
 *
 * Dipakai untuk menahan aplikasi di popup "tidak ada internet" ketika perangkat memang tidak bisa
 * menjangkau jaringan. Lebih baik menjelaskan keadaannya daripada membiarkan pengguna masuk lalu
 * menemukan semua daftar kosong tanpa sebab yang jelas.
 *
 * **Kenapa memakai `NET_CAPABILITY_VALIDATED`.** Cukup dengan `NET_CAPABILITY_INTERNET` saja,
 * WiFi yang tersambung tetapi tidak punya internet tetap dianggap "online" — akibatnya popup
 * offline tidak pernah muncul padahal aplikasi sebenarnya tidak bisa memuat apa pun. Penanda
 * VALIDATED memastikan perangkat benar-benar bisa menjangkau internet. Kalau ternyata masih ada
 * jeda sesaat setelah menyambung, popup akan menutup sendiri pada pemeriksaan berikutnya.
 */
object Koneksi {

    /** Benar bila perangkat punya jaringan yang benar-benar terhubung ke internet. */
    fun online(context: Context): Boolean = runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return true
        val jaringan = cm.activeNetwork ?: return false
        val sifat = cm.getNetworkCapabilities(jaringan) ?: return false
        sifat.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            sifat.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }.getOrDefault(true)
}
