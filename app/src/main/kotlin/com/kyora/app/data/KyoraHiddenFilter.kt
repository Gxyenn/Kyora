package com.kyora.app.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Penyaring judul dewasa.
 *
 * Katalog sumber (kuramanime) memuat judul bergenre dewasa (hentai). Aplikasi ini tidak
 * menampilkan konten itu sama sekali: judulnya **disembunyikan** dari beranda, jelajah,
 * pencarian, genre, dan tidak bisa dibuka lewat halaman detail.
 *
 * Cara kerjanya sengaja sederhana dan tanpa biaya tambahan per halaman:
 *
 *  1. Saat aplikasi dibuka, [segarkan] sekali mengambil **daftar slug** dari genre dewasa
 *     (endpoint `genre/<slug>`), seluruh halamannya, lalu menyimpannya di cache memori **dan**
 *     di `SharedPreferences`. Jadi penyaringan tetap bekerja walau pemanggilan itu gagal
 *     (luring / kuota habis) — daftar dari sesi sebelumnya masih dipakai.
 *  2. Setiap daftar anime dari API dilewatkan [saring] (lihat `VelyApi.penyaring`), satu titik
 *     saja, sehingga semua layar ikut bersih tanpa perlu diubah satu per satu.
 *  3. Halaman detail juga diperiksa [tersembunyiDetail] — kalau data genre/usia menandai judul
 *     dewasa, halaman itu ditolak walau slug-nya lolos dari cache.
 *
 * Daftar genrenya sengaja berupa konstanta kecil; menambah genre cukup menambah satu baris.
 */
class KyoraHiddenFilter(
    context: Context,
    private val api: VelyApi,
) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("kyora_filter", Context.MODE_PRIVATE)

    /** Slug judul dewasa. Volatile karena ditulis dari coroutine latar, dibaca dari UI. */
    @Volatile
    private var slugs: Set<String> = prefs.getStringSet(KEY_SLUGS, emptySet()).orEmpty().toHashSet()

    /** Bila true, [saring] sudah pakai daftar terkini (dipakai untuk memutuskan segarkan ulang). */
    @Volatile
    var siap: Boolean = false
        private set

    /** Jumlah judul yang disembunyikan pada sesi ini — dipakai keterangan kecil di pengaturan. */
    @Volatile
    var jumlahDisembunyikan: Int = 0
        private set

    /** Apakah judul dengan slug ini termasuk konten dewasa. */
    fun tersembunyi(slug: String): Boolean = slug.isNotBlank() && slugs.contains(slug)

    /** Saring satu daftar anime; urutannya dipertahankan. */
    fun saring(list: List<Anime>): List<Anime> {
        if (slugs.isEmpty() || list.isEmpty()) return list
        val hasil = list.filterNot { slugs.contains(it.slug) }
        val dibuang = list.size - hasil.size
        if (dibuang > 0) jumlahDisembunyikan += dibuang
        return hasil
    }

    /**
     * Apakah halaman detail ini harus ditolak.
     *
     * Memeriksa slug **dan** metadata yang dikirim API (genre + peringkat usia), supaya judul
     * yang belum masuk cache pun tetap tertahan.
     */
    fun tersembunyiDetail(detail: AnimeDetail): Boolean {
        if (tersembunyi(detail.slug)) return true
        if (detail.genres.any { it.slug.lowercase() in KATEGORI_DEWASA }) return true
        val usia = detail.ageRating?.lowercase().orEmpty()
        return usia.contains("hentai") || usia.startsWith("rx")
    }

    /**
     * Ambil ulang daftar slug dewasa dari API dan simpan ke cache.
     *
     * Sengaja **tidak melempar**: kegagalan jaringan atau kuota tidak boleh mengganggu aplikasi.
     * Bila gagal, daftar lama (dari prefs) tetap dipakai.
     */
    suspend fun segarkan(force: Boolean = false) {
        if (siap && !force) return
        withContext(Dispatchers.IO) {
            val kumpulan = mutableSetOf<String>()
            KATEGORI_DEWASA.forEach { genre ->
                runCatching { api.allSlugsOfGenre(genre) }.getOrNull()?.let { kumpulan += it }
            }
            if (kumpulan.isNotEmpty()) {
                slugs = kumpulan
                runCatching { prefs.edit().putStringSet(KEY_SLUGS, kumpulan).apply() }
                siap = true
            }
        }
    }

    companion object {
        private const val KEY_SLUGS = "slug_dewasa"

        /** Genre yang seluruh judulnya disembunyikan. */
        val KATEGORI_DEWASA = setOf("hentai")
    }
}
