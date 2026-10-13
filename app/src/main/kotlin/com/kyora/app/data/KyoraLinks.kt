package com.kyora.app.data

/**
 * Alamat resmi Kyora di web.
 *
 * Dikumpulkan di satu tempat supaya saat domain berpindah (atau halaman ditambah) cukup satu
 * baris yang berubah — bukan tersebar di beberapa layar.
 *
 * Halaman kebijakan privasi sengaja diarahkan ke **situs resmi**, bukan ditulis ulang di dalam
 * aplikasi: teksnya jadi selalu versi terbaru tanpa perlu menerbitkan pembaruan APK, dan
 * pengguna bisa membukanya di peramban untuk disimpan atau dibagikan.
 *
 * Alamat ini bekerja di Netlify **dan** Vercel — lihat `netlify.toml` dan `vercel.json` di repo
 * `Kyora-webs`, yang sama-sama memetakan `/privasi` ke berkas `privasi.html`.
 */
object KyoraLinks {

    /** Situs resmi Kyora. */
    const val SITE: String = "https://kyorastream.netlify.app"

    /** Halaman kebijakan privasi (dipanggil dari onboarding, layar login, dan Pengaturan). */
    const val PRIVACY: String = "$SITE/privasi"

    /** Halaman kebijakan privasi versi lama (`.html`) — cadangan bila `/privasi` tidak tersedia. */
    const val PRIVACY_FALLBACK: String = "$SITE/privasi.html"

    /** Halaman rilis APK. */
    const val RELEASES: String = "https://github.com/Gxyenn/Kyora-app/releases"

    /** Tempat melaporkan masalah. */
    const val ISSUES: String = "https://github.com/Gxyenn/Kyora-app/issues"

    /** Daftar alamat halaman privasi yang dicoba berurutan. */
    val PRIVACY_CANDIDATES: List<String> = listOf(PRIVACY, PRIVACY_FALLBACK)
}
