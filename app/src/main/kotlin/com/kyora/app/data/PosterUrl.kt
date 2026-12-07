package com.kyora.app.data

import okhttp3.Interceptor
import okhttp3.Response

/**
 * Merapikan URL poster dari katalog sebelum dipakai Coil.
 *
 * Beberapa sumber (mis. Animeku) mengirim URL yang tidak langsung bisa dimuat:
 *  - tanpa skema (`//cdn.situs/poster.jpg` atau `situs.net/poster.jpg`),
 *  - berisi spasi / karakter yang belum di-encode,
 *  - berspasi di awal/akhir atau dibungkus tanda kutip.
 *
 * URL yang sudah benar dikembalikan apa adanya. URL relatif murni (`/uploads/x.jpg`) tidak bisa
 * ditebak induknya, jadi dibiarkan — penanganan headernya ada di [HeaderGambarInterceptor].
 */
internal fun normalisasiPoster(mentah: String?): String? {
    var url = mentah?.trim()?.trim('"', '\'')?.takeIf { it.isNotBlank() } ?: return null
    if (url.startsWith("//")) {
        url = "https:$url"
    } else if (!url.startsWith("http://", true) && !url.startsWith("https://", true)) {
        // "host.tld/path" tanpa skema. Hanya diperlakukan sebagai host bila bagian pertamanya
        // memang berbentuk domain; selain itu (path relatif, data:, file:) dibiarkan.
        val awal = url.substringBefore('/')
        val mirip = awal.contains('.') && !awal.contains(' ') && !url.startsWith("/") &&
            !url.contains("://")
        if (mirip) url = "https://$url"
    }
    // Spasi dan karakter terlarang di URL → di-encode, tanpa menyentuh "%xx" yang sudah ada.
    if (url.any { it == ' ' || it == '|' || it == '[' || it == ']' || it == '{' || it == '}' }) {
        url = buildString {
            for (c in url) when (c) {
                ' ' -> append("%20")
                '|' -> append("%7C")
                '[' -> append("%5B")
                ']' -> append("%5D")
                '{' -> append("%7B")
                '}' -> append("%7D")
                else -> append(c)
            }
        }
    }
    return url
}

/**
 * Header untuk permintaan **gambar** (poster, avatar, dll.) lewat Coil.
 *
 * Banyak situs katalog memasang perlindungan hotlink: gambar hanya dikirim bila permintaan
 * membawa `Referer` dan `User-Agent` seperti browser, dan sebagian CDN mengirim format AVIF bila
 * diizinkan — format itu tidak bisa didekode Android lama sehingga poster tampil kosong. Karena
 * itu interceptor ini:
 *  - mengisi `User-Agent` browser seluler bila belum ada,
 *  - mengisi `Referer` = asal URL gambar itu sendiri (permintaan "satu situs", yang diterima
 *    hampir semua perlindungan hotlink) bila belum ada,
 *  - menyatakan format yang didukung lewat `Accept` (tanpa AVIF).
 *
 * Header yang sudah diisi pemanggil tidak ditimpa.
 */
class HeaderGambarInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val asli = chain.request()
        val baru = asli.newBuilder()
        if (asli.header("User-Agent") == null) baru.header("User-Agent", UA_BROWSER)
        if (asli.header("Referer") == null) {
            val url = asli.url
            baru.header("Referer", "${url.scheme}://${url.host}/")
        }
        if (asli.header("Accept") == null) baru.header("Accept", AKSEP_GAMBAR)
        return chain.proceed(baru.build())
    }

    private companion object {
        const val UA_BROWSER =
            "Mozilla/5.0 (Linux; Android 13; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) " +
                "Chrome/124.0.0.0 Mobile Safari/537.36"
        const val AKSEP_GAMBAR = "image/webp,image/png,image/jpeg,image/gif,image/*;q=0.8,*/*;q=0.5"
    }
}
