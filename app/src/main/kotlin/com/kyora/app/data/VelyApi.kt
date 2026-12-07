package com.kyora.app.data

import android.content.Context
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Klien katalog VelyDocs — author: Gxyenn.
 *
 * Sejak API VelyDocs privat (wajib API key), semua permintaan diarahkan ke proxy backend Kyora
 * (`.../functions/v1/kyora/anime/...`), bukan langsung ke `velydocs.ai.studio`. Kunci hanya
 * hidup di secret server dan tidak pernah ada di APK.
 *
 * Semua request memakai satu OkHttpClient bersama supaya connection pool & HTTP/2 reuse
 * dipakai ulang. Response JSON di-cache dua lapis: memori (LruCache) dan disk
 * (cacheDir/kyora_api) sehingga membuka ulang halaman terasa instan dan tetap jalan saat offline.
 */
class VelyApi(private val context: Context) {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .followRedirects(true)
        .build()

    private val DETAIL_SEGAR_MS = 3 * 60_000L

    private val mem = LruCache<String, String>(120)
    private val diskDir: File = File(context.cacheDir, "kyora_api").apply { mkdirs() }

    /**
     * Buang seluruh cache katalog \u2014 memori **dan** disk.
     *
     * Dipakai saat pengguna keluar dari akun. Tanpa ini, halaman yang sempat dimuat akun sebelumnya
     * masih bisa terbaca dari cache, sehingga aplikasi tidak benar-benar terasa seperti baru dipasang
     * dan sisa data akun lama tetap terlihat.
     */
    fun bersihkanCache() {
        detailSegarPada.clear()
        runCatching { mem.evictAll() }
        runCatching { diskDir.deleteRecursively() }
    }

    /* ------------------------------------------------------------------ low level ---- */

    /**
     * Menyusun alamat proksi katalog di backend Kyora (bukan ke penyedia langsung).
     *
     * Parameter `source` TIDAK pernah dikirim: sejak penyedia katalog memakai API privat,
     * menyertakan `source` (nilai apa pun) membuat endpoint membalas **404**. Nama sumber
     * sekarang urusan server, bukan klien.
     *
     * Kunci katalog juga tidak pernah ikut dari sini — hanya hidup sebagai secret di server.
     */
    private fun buildUrl(path: String, params: Map<String, String?>): String {
        val sb = StringBuilder(ApiConfig.CATALOG_BASE).append(ApiConfig.CATALOG_PATH).append(path)
        val q = mutableListOf<String>()
        params.forEach { (k, v) -> if (!v.isNullOrBlank()) q += "$k=${urlEncode(v)}" }
        if (q.isEmpty()) return sb.toString()
        return sb.append('?').append(q.joinToString("&")).toString()
    }

    private suspend fun raw(url: String, forceRefresh: Boolean = false, simpan: Boolean = true): JSONObject =
        withContext(Dispatchers.IO) {
            if (!forceRefresh) {
                mem.get(url)?.let { return@withContext JSONObject(it) }
                readDisk(url)?.let {
                    mem.put(url, it)
                    return@withContext JSONObject(it)
                }
            }
            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .header("User-Agent", ApiConfig.API_USER_AGENT)
                .apply { if (!simpan) header("Cache-Control", "no-cache") }
                // Token bersama APK ↔ backend. Rute /anime/* ada di belakang gerbang token ini,
                // jadi tanpanya proxy membalas 401. Ini BUKAN kunci katalog: kunci VelyDocs
                // hanya hidup di secret server (`KYORA_CATALOG_KEY`).
                .header("x-kyora-token", AccountConfig.CLOUD_API_TOKEN)
                .build()

            val panggilan = try {
                client.newCall(req).execute()
            } catch (e: java.io.IOException) {
                // Pesan mentah OkHttp memuat alamat server. Saat internet putus, cukup tampilkan
                // kalimat yang bisa dipahami — tanpa URL maupun kunci apa pun.
                throw ApiException(pesanKoneksiRamah(e))
            }
            panggilan.use { res ->
                val body = res.body?.string().orEmpty()
                if (!res.isSuccessful || body.isBlank()) {
                    // Sebagian endpoint membalas 4xx dengan JSON {"error": ...} yang tetap informatif.
                    val msg = runCatching { JSONObject(body).optString("error") }.getOrNull()
                    throw ApiException(
                        msg?.takeIf { it.isNotBlank() } ?: "HTTP ${res.code} — gagal memuat data"
                    )
                }
                val obj = JSONObject(body)
                if (!obj.optBoolean("success", true)) {
                    throw ApiException(obj.optString("error").ifBlank { "Permintaan gagal" })
                }
                if (simpan) {
                    writeDisk(url, body)
                    mem.put(url, body)
                }
                obj
            }
        }

    private fun cacheFile(url: String) = File(diskDir, url.hashCode().toString() + ".json")

    private fun readDisk(url: String): String? = runCatching {
        val f = cacheFile(url)
        if (f.exists() && f.length() > 0) f.readText() else null
    }.getOrNull()

    private fun writeDisk(url: String, body: String) {
        runCatching { cacheFile(url).writeText(body) }
    }

    /** Endpoint list apa pun yang mengembalikan { data: [...] } + pagination. */
    private suspend fun paged(
        path: String,
        page: Int,
        extra: Map<String, String?> = emptyMap(),
        forceRefresh: Boolean = false,
    ): Page<Anime> =
        withContext(Dispatchers.IO) {
            val obj = raw(buildUrl(path, extra + mapOf("page" to page.toString())), forceRefresh = forceRefresh)
            val items = parseAnimeList(obj.optJSONArray("data"))
            val pag = obj.optJSONObject("pagination")
            val next = pag?.let { if (it.isNull("next_page")) null else it.optInt("next_page") }
            Page(
                items = items,
                page = obj.optInt("page", page),
                totalPages = pag?.optInt("total_pages", 0) ?: 0,
                hasNext = next != null && items.isNotEmpty(),
            )
        }

    /* ------------------------------------------------------------------ endpoints ---- */

    /**
     * Penyaring konten dewasa, dipasang oleh repo setelah dibuat. Bila tidak terpasang
     * (null), daftar dilewatkan apa adanya.
     */
    internal var penyaring: KyoraHiddenFilter? = null

    /**
     * Terapkan [KyoraHiddenFilter.saring] pada satu halaman hasil.
     *
     * [KyoraHiddenFilter.siapkan] dipanggil lebih dulu. Pada pemasangan baru daftar judul dewasa
     * belum ada di cache, dan tanpa menunggu sebentar judul itu sempat tampil di layar pertama.
     * Setelah cache terisi (pemakaian berikutnya) panggilan ini langsung kembali tanpa jeda.
     */
    private suspend fun Page<Anime>.tersaring(): Page<Anime> {
        val f = penyaring ?: return this
        f.siapkan()
        val sisa = f.saringLengkap(items)
        return copy(items = sisa, hasNext = hasNext && sisa.isNotEmpty())
    }

    /** `ongoing` (dulu `recent-updates`, kini dihapus dari API) | `completed` | `popular` | `recommended` | `hype` | `anime-list` */
    suspend fun list(aksiMasuk: String, page: Int = 1, refresh: Boolean = false): Page<Anime> {
        // Aksi lama dari tautan/notifikasi versi sebelumnya dipetakan ke endpoint yang masih ada.
        val action = when (aksiMasuk) {
            "recent-updates" -> "ongoing"
            "hype" -> "popular"
            "anime-list" -> "completed"
            else -> aksiMasuk
        }
        // `recommended` di API baru diurutkan lewat `orderby` (rating = paling relevan).
        val extra = if (action == "recommended") mapOf("orderby" to "rating") else emptyMap()
        if (refresh) raw(buildUrl("/$action", extra + mapOf("page" to page.toString())), forceRefresh = true)
        return paged("/$action", page, extra).tersaring()
    }

    /**
     * Pencarian anime.
     *
     * Bila permintaan pertama mengembalikan daftar kosong, sekali lagi dicoba **tanpa cache**.
     * Penyedia kadang membalas kosong sesaat (kuota/lambat), dan hasil kosong itu ikut tersimpan
     * di cache sehingga pencarian berikutnya dengan kata kunci sama tetap terlihat kosong — inilah
     * yang dulu membuat pencarian seperti "Boruto" sesekali berkata "anime tidak ditemukan"
     * padahal datanya ada di API.
     */
    suspend fun search(q: String, page: Int = 1): Page<Anime> {
        val bersih = q.trim()
        if (bersih.isBlank()) return Page(items = emptyList(), page = page, totalPages = 0, hasNext = false)
        val pertama = paged("/search", page, mapOf("q" to bersih)).tersaring()
        if (pertama.items.isNotEmpty() || page > 1) return pertama
        return paged("/search", page, mapOf("q" to bersih), forceRefresh = true).tersaring()
    }

    suspend fun byGenre(slug: String, page: Int = 1): Page<Anime> {
        // Genre dewasa tidak pernah dibuka lewat jalur mana pun (chip, tautan, riwayat).
        if (slug.trim().lowercase() in KyoraHiddenFilter.KATEGORI_DEWASA) {
            return Page(items = emptyList(), page = page, totalPages = 0, hasNext = false)
        }
        return paged("/genre/$slug", page).tersaring()
    }

    /**
     * Hanya slug-nya, seluruh halaman — dipakai [KyoraHiddenFilter] untuk mengumpulkan judul
     * yang harus disembunyikan. Tanpa parse poster dsb, cukup slug mentahnya.
     */
    suspend fun allSlugsOfGenre(slug: String): Set<String> = withContext(Dispatchers.IO) {
        val hasil = mutableSetOf<String>()
        var page = 1
        while (page <= 12) {
            val p = paged("/genre/$slug", page)
            p.items.forEach { if (it.slug.isNotBlank()) hasil += it.slug }
            if (!p.hasNext || p.items.isEmpty()) break
            page++
        }
        hasil
    }

    suspend fun byType(slug: String, page: Int = 1): Page<Anime> =
        paged("/type/$slug", page).tersaring()

    /**
     * Endpoint `az` sudah tidak ada di API baru. Daftar huruf disusun dari pencarian, lalu
     * disaring di sisi klien: hanya judul yang **diawali** huruf itu ("#" = diawali angka/simbol).
     * Beberapa halaman pencarian dibaca sampai terkumpul cukup judul supaya layar tidak kosong.
     */
    suspend fun byLetter(letter: String, page: Int = 1): Page<Anime> = withContext(Dispatchers.IO) {
        val huruf = letter.trim().take(1)
        val kueri = if (huruf == "#" || huruf.isBlank()) "0" else huruf
        fun cocok(a: Anime): Boolean {
            val t = a.title.trim()
            return if (huruf == "#" || huruf.isBlank()) t.firstOrNull()?.isLetter() == false
            else t.startsWith(huruf, ignoreCase = true)
        }
        val hasil = mutableListOf<Anime>()
        var p = page
        var lanjut = true
        var total = 0
        var dibaca = 0
        while (hasil.size < 12 && lanjut && dibaca < 4) {
            val hal = paged("/search", p, mapOf("q" to kueri))
            hasil += hal.items.filter(::cocok)
            total = hal.totalPages
            lanjut = hal.hasNext
            p++; dibaca++
        }
        Page(items = hasil, page = page, totalPages = total, hasNext = lanjut).tersaring()
    }

    suspend fun genres(): List<Genre> = withContext(Dispatchers.IO) {
        parseGenres(raw(buildUrl("/genres", emptyMap())).optJSONArray("data"))
            // Genre dewasa tidak ditampilkan sama sekali di layar Jelajah, supaya isinya tidak
            // bisa ditelusuri lewat chip genre.
            .filterNot { it.slug.lowercase() in KyoraHiddenFilter.KATEGORI_DEWASA }
            // Urut abjad: daftar dari API tidak berurutan, sehingga chip terasa acak.
            .sortedBy { it.name.lowercase() }
    }

    suspend fun detail(slug: String): AnimeDetail = withContext(Dispatchers.IO) {
        parseDetail(raw(buildUrl("/detail/$slug", emptyMap())).getJSONObject("data"))
    }

    /** Detail yang tersimpan di perangkat, tanpa menyentuh jaringan. Bisa saja sudah usang. */
    suspend fun detailTersimpan(slug: String): AnimeDetail? = withContext(Dispatchers.IO) {
        val url = buildUrl("/detail/$slug", emptyMap())
        val body = mem.get(url) ?: readDisk(url) ?: return@withContext null
        runCatching { parseDetail(JSONObject(body).getJSONObject("data")) }.getOrNull()
    }

    /** Kapan detail tiap judul terakhir berhasil diambil segar (selama aplikasi hidup). */
    private val detailSegarPada = java.util.concurrent.ConcurrentHashMap<String, Long>()

    /**
     * Detail **terbaru** untuk halaman anime: daftar episodenya bertambah, jadi cache tidak boleh
     * dipakai selamanya. Urutannya: `refresh=true` (menembus cache server katalog), lalu jalur
     * biasa, dan terakhir simpanan di perangkat bila sedang tidak bisa terhubung. Hasil segar
     * dipakai ulang selama [DETAIL_SEGAR_MS] supaya kuota tidak habis saat bolak-balik halaman.
     */
    suspend fun detailTerbaru(slug: String): AnimeDetail = withContext(Dispatchers.IO) {
        val url = buildUrl("/detail/$slug", emptyMap())
        val terakhir = detailSegarPada[slug]
        if (terakhir != null && System.currentTimeMillis() - terakhir < DETAIL_SEGAR_MS) {
            detailTersimpan(slug)?.let { return@withContext it }
        }
        val baru = runCatching {
            raw(
                buildUrl("/detail/$slug", mapOf("refresh" to "true", "_t" to System.currentTimeMillis().toString())),
                forceRefresh = true,
                simpan = false,
            )
        }.recoverCatching {
            raw(
                buildUrl("/detail/$slug", mapOf("_t" to System.currentTimeMillis().toString())),
                forceRefresh = true,
                simpan = false,
            )
        }
        val obj = baru.getOrNull()
            ?: return@withContext detailTersimpan(slug) ?: throw baru.exceptionOrNull()!!
        val hasil = parseDetail(obj.getJSONObject("data"))
        // Disimpan di bawah alamat biasa supaya pembacaan berikutnya mendapat versi terbaru.
        writeDisk(url, obj.toString())
        mem.put(url, obj.toString())
        detailSegarPada[slug] = System.currentTimeMillis()
        hasil
    }

    /**
     * URL stream di dalam respons ini membawa token (`lud`, `pid`, `sid`, …). Token bisa
     * kedaluwarsa, jadi responsnya **tidak pernah di-cache** — selalu diambil segar dari API.
     * Kalau di-cache, episode bisa terus memutar URL mati sampai cache dibersihkan.
     */
    suspend fun episode(slug: String, server: Int? = null): EpisodeDetail = withContext(Dispatchers.IO) {
        // Episode judul dewasa tidak bisa dibuka lewat riwayat, tautan, atau unduhan.
        if (penyaring?.tertutupEpisode(slug) == true) throw ApiException("Konten tidak tersedia")
        // `refresh=true` membuat VelyDocs mengambil link stream BARU dari sumber (respons
        // `cached:false`). Tanpa ini API menyajikan cache yang bisa berumur berhari-hari, padahal
        // link bertandatangan di dalamnya hanya berlaku 1–8 jam → server video membalas
        // "ExpiredRequest" (HTTP 403). Parameter `_t`/no-cache saja TIDAK menembus cache itu.
        // Kalau jalur segar gagal (kuota/timeout), jatuh ke jalur biasa supaya tetap ada hasil.
        val segar = runCatching {
            raw(
                buildUrl("/episode/$slug", mapOf("refresh" to "true", "_t" to System.currentTimeMillis().toString())),
                forceRefresh = true,
                simpan = false,
            ).getJSONObject("data")
        }
        val data = segar.getOrNull() ?: raw(
            // `_t` HARUS lewat parameter: dulu ditempel "&_t=…" ke alamat tanpa "?", sehingga ikut
            // menjadi bagian slug dan API membalas "Episode '…&_t=…' tidak ditemukan".
            buildUrl("/episode/$slug", mapOf("_t" to System.currentTimeMillis().toString())),
            forceRefresh = true,
            simpan = false,
        ).getJSONObject("data")
        val hasil = parseEpisodeDetail(data, server)
        if (hasil.animeSlug?.let { penyaring?.tersembunyi(it) } == true) throw ApiException("Konten tidak tersedia")
        hasil
    }

    suspend fun schedule(): List<ScheduleDay> = withContext(Dispatchers.IO) {
        val days = parseSchedule(raw(buildUrl("/schedule", emptyMap())).optJSONArray("data"))
        val f = penyaring
        if (f == null) return@withContext days
        // Jadwal juga menunggu daftar siap, supaya judul dewasa tidak sempat muncul di sana.
        f.siapkan()
        return@withContext days.map { day ->
            val tersaring = f.saringLengkap(day.items)
            day.copy(items = tersaring, count = tersaring.size)
        }
    }

    /**
     * Endpoint `random` tidak menyediakan data untuk sumber yang dipakai (API membalas
     * "No anime found to pick from"), jadi pengacakan diambil dari katalog popular.
     */
    suspend fun randomAnime(): Anime {
        val pool = list("popular").items
        return pool.randomOrNull() ?: throw ApiException("Katalog kosong")
    }

    fun clearCache() {
        detailSegarPada.clear()
        mem.evictAll()
        runCatching { diskDir.listFiles()?.forEach { it.delete() } }
    }

    private fun urlEncode(s: String) = java.net.URLEncoder.encode(s, "UTF-8")
}

class ApiException(message: String) : Exception(message)

/**
 * Konfigurasi klien katalog.
 *
 * ─────────────────────────────────────────────────────────────────────────────────────────────
 *  KENAPA KATALOG LEWAT BACKEND, BUKAN LANGSUNG KE PENYEDIA
 * ─────────────────────────────────────────────────────────────────────────────────────────────
 *  Penyedia katalog (VelyDocs) sekarang **privat**: setiap permintaan wajib menyertakan API key.
 *  Kunci yang tertanam di APK bisa dibaca siapa pun yang membongkar APK, jadi kunci itu tidak
 *  boleh ada di sini sama sekali.
 *
 *  Karena itu seluruh permintaan katalog diarahkan ke Edge Function Kyora (`/anime/...`) yang
 *  menyimpan kunci sebagai secret server `KYORA_CATALOG_KEY` dan meneruskannya sebagai header
 *  `X-API-Key`. Konsekuensinya backend harus sudah di-deploy — dan memang sudah
 *  (`AccountConfig.CLOUD_BASE_URL` terisi).
 *
 *  Catatan penting soal penyedia: parameter `source` **tidak boleh** dikirim lagi. Sejak API
 *  menjadi privat, menyertakan `source` (nilai apa pun) membuat endpoint membalas 404.
 *
 *  Yang TIDAK ada di sini: header `Referer`/`User-Agent` server video. Nilai itu dikirim API
 *  pada setiap episode (`stream_headers`) sehingga tidak pernah ditulis di kode.
 */
object ApiConfig {
    /**
     * Alamat katalog: **backend Kyora sendiri**, bukan penyedia langsung.
     *
     * Sejak VelyDocs mewajibkan API key, penyedia tidak bisa lagi dipanggil dari perangkat:
     * kunci yang tertanam di APK bisa dibaca siapa pun. Jadi seluruh permintaan katalog lewat
     * Edge Function (`/anime/...`), dan kunci hanya ada di secret server.
     */
    const val CATALOG_BASE = AccountConfig.CLOUD_BASE_URL
    const val CATALOG_PATH = "/anime"

    /** User-Agent aplikasi saat memanggil katalog. */
    const val API_USER_AGENT = "Kyora/1.0 (Android)"
    /**
     * User-Agent cadangan untuk permintaan berkas video: dipakai HANYA kalau API tidak
     * menyertakan `stream_headers`.
     *
     * Sengaja bergaya **browser**, bukan nama aplikasi: sebagian CDN (di belakang Cloudflare)
     * menolak User-Agent bawaan pemutar mobile, sehingga berkas video gagal dimuat. Tidak memuat
     * nama server video mana pun — hanya penanda browser standar.
     */
    /**
     * Referer cadangan untuk berkas video: dipakai kalau `stream_headers` dari API kosong atau
     * tidak memuat `Referer`. Server video Kurama menolak (HTTP 403) permintaan tanpa Referer
     * situs aslinya — inilah penyebab "Video tidak bisa diputar" pada sebagian judul/episode.
     */
    const val STREAM_FALLBACK_REFERER = "https://v20.kuramanime.ing/"

    const val STREAM_FALLBACK_USER_AGENT =
        "Mozilla/5.0 (Linux; Android 13; Pixel 6) AppleWebKit/537.36 (KHTML, like Gecko) " +
            "Chrome/124.0.0.0 Mobile Safari/537.36"
}
