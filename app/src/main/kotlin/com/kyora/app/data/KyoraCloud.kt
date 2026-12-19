package com.kyora.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Klien backend Kyora (REST di depan **server Kyora**).
 *
 * Aplikasi Android tidak pernah bicara langsung ke server: kredensial SQL tidak boleh
 * ikut ter-distribusi di APK, dan server Kyora memakai protokol Postgres (bukan HTTP). Karena itu
 * semua baca/tulis lewat satu backend kecil (Cloudflare Worker — lihat `backend/`) yang memegang
 * connection string dan menerjemahkannya jadi REST.
 *
 * **Selalu aman dipanggil walau backend belum dipasang.** Kalau [AccountConfig.CLOUD_BASE_URL]
 * kosong atau jaringan gagal, method mengembalikan `Result.failure` dan pemanggil tetap memakai
 * penyimpanan lokal. Jadi fitur tidak pernah "mati" hanya karena backend belum diisi.
 */
class KyoraCloud {

    /**
     * Penyedia ID token Google.
     *
     * Diisi oleh [KyoraRepo]. Sebelum setiap permintaan, token diambil dari sini — kalau sudah
     * kedaluwarsa, penyedianya yang menyegarkan lewat Credential Manager (tanpa membuka picker
     * bila memungkinkan).
     *
     * Backend memakai token ini untuk **membuktikan identitas** pemanggil, sehingga `sub`/`email`
     * yang ditulis di badan permintaan tidak lagi bisa dipalsukan.
     */
    var idTokenProvider: (suspend (Boolean) -> String?)? = null

    /**
     * Token sesi Kyora (berlaku 30 hari) — dikirim sebagai header `x-kyora-session`.
     *
     * Inilah yang membuat aplikasi tidak bergantung pada ID token Google yang hanya bertahan ±1 jam.
     * Sebelumnya, begitu token Google tua, semua permintaan beridentitas ditolak "Login Google
     * diperlukan" padahal pengguna jelas sedang masuk.
     */
    var sessionToken: String? = null

    /**
     * Pembuat ulang token sesi.
     *
     * Diisi oleh [KyoraRepo]: ia mengambil ID token Google baru **tanpa membuka UI** lalu menukarnya
     * dengan token sesi baru. Dipanggil otomatis saat server menolak sesi lama, sehingga sesi
     * praktis bertahan sampai pengguna menekan Keluar atau aplikasinya dihapus — bukan tiba-tiba
     * diminta login lagi.
     */
    var sessionRefresher: (suspend () -> String?)? = null

    /** Dipanggil bila sesi benar-benar tidak bisa dipakai lagi — pemanggil bisa meminta masuk ulang. */
    var onSessionInvalid: (() -> Unit)? = null

    /** Dipanggil setiap kali ada permintaan beridentitas yang berhasil — penanda dapat dibersihkan. */
    var onSessionValid: (() -> Unit)? = null

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    /** true bila backend sudah dikonfigurasi. */
    val configured: Boolean get() = AccountConfig.CLOUD_BASE_URL.isNotBlank()

    /*
     * Cache percakapan global (room → daftar pesan + kapan terakhir dimuat).
     *
     * Dulu setiap kali layar chat dibuka, daftar pesan diambil ulang dari nol — jadi "masuk →
     * keluar → masuk" selalu memunculkan keadaan memuat yang sama. Sekarang salinan terakhir
     * dititipkan di sini: layar langsung menggambar cache-nya, lalu menyegarkan di belakang.
     * Ukurannya dibatasi (8 room terakhir) dan hidup hanya selama proses aplikasi — data tetap
     * dianggap segar setiap kali layar dibuka karena penyegaran tetap berjalan.
     */
    private val cacheGlobal = LinkedHashMap<String, Pair<List<GlobalMessage>, Long>>(8, 0.75f, true)

    /** Ambil salinan cache pesan global (bisa kosong). */
    fun cachePesanGlobal(roomId: String): List<GlobalMessage>? =
        cacheGlobal[roomId]?.first

    /** Simpan hasil pemuatan pesan global ke cache. */
    fun simpanCachePesanGlobal(roomId: String, pesan: List<GlobalMessage>) {
        cacheGlobal[roomId] = pesan to System.currentTimeMillis()
        while (cacheGlobal.size > 8) cacheGlobal.remove(cacheGlobal.keys.first())
    }

    /*
     * Cache percakapan **pribadi** (lawan bicara → daftar pesan + kapan terakhir dimuat).
     *
     * Sama seperti cache chat global: dulu setiap kali percakapan dibuka — termasuk saat kembali
     * dari layar lain — daftar pesan diambil ulang dari nol sehingga selalu muncul keadaan
     * "memuat". Sekarang salinan terakhir dititipkan di sini, layar langsung menggambarnya, lalu
     * menyegarkan di belakang. Ukurannya dibatasi (16 percakapan terakhir) dan hidup selama proses
     * aplikasi; data tetap dianggap segar karena penyegaran berkala tetap berjalan.
     */
    private val cacheDm = LinkedHashMap<String, Pair<List<InboxItem>, Long>>(16, 0.75f, true)

    /** Ambil salinan cache percakapan pribadi dengan seseorang (bisa kosong). */
    fun cachePesanDm(peerId: String): List<InboxItem>? = cacheDm[peerId]?.first

    /** Simpan hasil pemuatan percakapan pribadi ke cache. */
    fun simpanCachePesanDm(peerId: String, pesan: List<InboxItem>) {
        cacheDm[peerId] = pesan to System.currentTimeMillis()
        while (cacheDm.size > 16) cacheDm.remove(cacheDm.keys.first())
    }

    /** Buang cache percakapan pribadi — dipakai saat percakapan dihapus. */
    fun hapusCachePesanDm(peerId: String) {
        cacheDm.remove(peerId)
    }

    /*
     * Cache daftar room Chat Global.
     *
     * Layar chat dan Chat Manager memulai dari salinan ini (atau dari room bawaan di
     * [ChatDefaults]) supaya daftar room langsung tampil, lalu menyegarkannya dari server.
     */
    private var cacheRooms: List<GlobalRoom>? = null

    /** Salinan terakhir daftar room, atau `null` bila belum pernah dimuat. */
    fun cacheDaftarRoom(): List<GlobalRoom>? = cacheRooms

    /** Simpan daftar room hasil penggabungan dengan room bawaan. */
    fun simpanCacheDaftarRoom(rooms: List<GlobalRoom>) {
        cacheRooms = rooms
    }

    /** Bentuk URL absolut dari path relatif, mis. `/comments` → `https://api.kyora/comments`. */
    private fun url(path: String): String =
        AccountConfig.CLOUD_BASE_URL.trimEnd('/') + path

    /**
     * Encode nilai untuk dipakai di query string.
     *
     * Namanya sengaja `enc`, bukan `url` — kalau ikut bernama `url`, JVM melihat dua metode
     * `url(String): String` sekaligus dan pemanggilan seperti `url(sub)` menjadi ambigu.
     */
    private fun enc(s: String) = java.net.URLEncoder.encode(s, "UTF-8")


    /** Pintu akses API Clan (rute /clan) untuk modul Clan. */
    internal suspend fun clanCall(
        method: String,
        path: String,
        body: JSONObject? = null,
    ): JSONObject = call(method, path, body)

    private suspend fun call(
        method: String,
        path: String,
        body: JSONObject? = null,
        sudahDicobaUlang: Boolean = false,
        tokenPaksa: String? = null,
    ): JSONObject = withContext(Dispatchers.IO) {
        check(configured) { "Backend belum dikonfigurasi" }
        val idToken = tokenPaksa ?: runCatching { idTokenProvider?.invoke(false) }.getOrNull()
        val builder = Request.Builder()
            .url(url(path))
            .header("Accept", "application/json")
            .apply {
                if (AccountConfig.CLOUD_API_TOKEN.isNotBlank()) {
                    header("x-kyora-token", AccountConfig.CLOUD_API_TOKEN)
                }
                if (!idToken.isNullOrBlank()) {
                    header(AccountConfig.CLOUD_ID_TOKEN_HEADER, idToken)
                }
                if (!sessionToken.isNullOrBlank()) {
                    header("x-kyora-session", sessionToken!!)
                }
            }
        val jsonType = "application/json; charset=utf-8".toMediaType()
        when (method) {
            "GET" -> builder.get()
            "POST" -> builder.post((body ?: JSONObject()).toString().toRequestBody(jsonType))
            "PUT" -> builder.put((body ?: JSONObject()).toString().toRequestBody(jsonType))
            "PATCH" -> builder.patch((body ?: JSONObject()).toString().toRequestBody(jsonType))
            "DELETE" -> builder.delete((body ?: JSONObject()).toString().toRequestBody(jsonType))
        }
        val panggilan = try {
            client.newCall(builder.build()).execute()
        } catch (e: java.io.IOException) {
            // Jangan pernah meneruskan pesan mentah OkHttp: isinya bisa memuat alamat project
            // server Kyora. Saat internet putus, pengguna hanya perlu tahu koneksinya bermasalah.
            throw ApiException(pesanKoneksiRamah(e))
        }
        panggilan.use { res ->
            val text = res.body?.string().orEmpty()
            val obj = runCatching { JSONObject(text) }.getOrNull()
            if (!res.isSuccessful) {
                val msg = obj?.optString("error").orEmpty()

                // "Token tidak valid" adalah masalah token aplikasi↔server, BUKAN sesi pengguna.
                // Jangan pernah memperlakukan ini sebagai sesi kedaluwarsa — dulu inilah yang
                // membuat pengguna terlihat "belum login" padahal akunnya masih aktif.
                if (res.code == 401 && msg.contains("Token tidak valid", ignoreCase = true)) {
                    throw ApiException(msg)
                }

                // 401 pada permintaan beridentitas. Diperbaiki berlapis, dari yang paling tidak
                // mengganggu pengguna:
                //   1) buat ulang token sesi dari akun Google di perangkat (senyap),
                //   2) segarkan token Google lalu ulangi,
                //   3) baru minta masuk ulang.
                // Panggilan ke `/session` sendiri dilewati supaya tidak berputar-putar.
                val bolehSegarkan = path != "/session"
                if (res.code == 401 && !sudahDicobaUlang && bolehSegarkan) {
                    // Juga dijalankan saat belum punya sesi sama sekali (pembuatan sesi gagal
                    // waktu login), supaya akun tidak bergantung pada token Google ±1 jam.
                    val baru = runCatching { sessionRefresher?.invoke() }.getOrNull()
                    if (!baru.isNullOrBlank()) {
                        return@withContext call(method, path, body, sudahDicobaUlang = true)
                    }
                    // Token Google segar harus benar-benar dikirim: tanpa `tokenPaksa`, penyedia
                    // mengembalikan null selama token sesi lama masih tersimpan.
                    val tokenBaru = runCatching { idTokenProvider?.invoke(true) }.getOrNull()
                    if (!tokenBaru.isNullOrBlank()) {
                        return@withContext call(
                            method, path, body,
                            sudahDicobaUlang = true,
                            tokenPaksa = tokenBaru,
                        )
                    }
                    onSessionInvalid?.invoke()
                }
                throw ApiException(
                    bersihkanPesanTeknis(msg).ifBlank { "HTTP ${res.code} — backend menolak permintaan" },
                )
            }
            val hasil = obj ?: throw ApiException("Balasan backend tidak dikenali")
            // Satu permintaan berhasil berarti sesi sehat — pemanggil memakai ini untuk
            // membersihkan penanda "perlu masuk ulang".
            onSessionValid?.invoke()
            hasil
        }
    }

    /* --------------------------------------------------------------- unggah gambar ---- */

    /**
     * Unggah gambar ke backend (`POST /upload`) dan kembalikan URL publiknya.
     *
     * `muatan` adalah JSON `{ data: <base64>, name: "nama.jpg" }`. Permintaan ini memakai jalur
     * [call] yang sama dengan API lain, jadi identitas (token Google / sesi) ikut terkirim dan
     * pembaruan sesi otomatis juga bekerja di sini.
     */
    suspend fun uploadGambar(muatan: JSONObject): String {
        val res = call("POST", "/upload", muatan)
        val url = res.optString("url")
        if (url.isBlank()) throw ApiException("Backend tidak mengembalikan tautan gambar")
        return url
    }

    /**
     * Klien khusus unggahan media (termasuk GIF/MP4 hingga 10 MB) dengan batas waktu kirim/baca
     * yang lebih longgar dibanding panggilan JSON biasa.
     */
    private val mediaClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(180, TimeUnit.SECONDS)
            .readTimeout(180, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    /**
     * Unggah media ke **server Kyora sendiri** (`POST /media`) dan kembalikan URL-nya.
     *
     * Kontrak backend: badan biner mentah, `Content-Type` salah satu dari
     * `image/jpeg|image/png|image/webp|image/gif|video/mp4`, dan header `X-Jenis`
     * (`avatar|background|bukti|qris|chat_global|chat_pb|chat_clan|stiker|clan|feedback|ikon|lain`).
     *
     * Bila sesi kedaluwarsa, sesi disegarkan sekali lalu unggahan diulang — sama seperti [call].
     */
    suspend fun uploadMedia(bytes: ByteArray, mime: String, jenis: String): String = withContext(Dispatchers.IO) {
        check(configured) { "Backend belum dikonfigurasi" }
        var sudahDicobaUlang = false
        var tokenPaksa: String? = null
        while (true) {
            val idToken = tokenPaksa ?: runCatching { idTokenProvider?.invoke(false) }.getOrNull()
            val builder = Request.Builder()
                .url(url("/media"))
                .header("Accept", "application/json")
                .header("Content-Type", mime)
                .header("X-Jenis", jenis)
                .apply {
                    if (AccountConfig.CLOUD_API_TOKEN.isNotBlank()) {
                        header("x-kyora-token", AccountConfig.CLOUD_API_TOKEN)
                    }
                    if (!idToken.isNullOrBlank()) {
                        header(AccountConfig.CLOUD_ID_TOKEN_HEADER, idToken)
                    }
                    if (!sessionToken.isNullOrBlank()) {
                        header("x-kyora-session", sessionToken!!)
                    }
                }
                .post(bytes.toRequestBody(mime.toMediaType()))

            val panggilan = try {
                mediaClient.newCall(builder.build()).execute()
            } catch (e: java.io.IOException) {
                throw ApiException(pesanKoneksiRamah(e))
            }
            val hasilUrl = panggilan.use { res ->
                val text = res.body?.string().orEmpty()
                val obj = runCatching { JSONObject(text) }.getOrNull()
                if (!res.isSuccessful) {
                    val msg = obj?.optString("error").orEmpty()
                    if (res.code == 401 && !sudahDicobaUlang && !msg.contains("Token tidak valid", ignoreCase = true)) {
                        sudahDicobaUlang = true
                        val baru = runCatching { sessionRefresher?.invoke() }.getOrNull()
                        if (baru.isNullOrBlank()) {
                            tokenPaksa = runCatching { idTokenProvider?.invoke(true) }.getOrNull()
                        }
                        return@use null
                    }
                    throw ApiException(
                        bersihkanPesanTeknis(msg).ifBlank { "Unggahan media ditolak (HTTP ${res.code})" },
                    )
                }
                val hasil = obj ?: throw ApiException("Balasan backend tidak dikenali")
                onSessionValid?.invoke()
                val tautan = hasil.optString("url")
                if (tautan.isBlank()) throw ApiException("Backend tidak mengembalikan tautan media")
                tautan
            }
            if (hasilUrl != null) return@withContext hasilUrl
        }
        @Suppress("UNREACHABLE_CODE")
        throw ApiException("Unggahan media gagal")
    }

    /**
     * Hapus satu media milik sendiri di server (`DELETE /media/<id>`).
     *
     * Aman dipanggil untuk URL apa pun: tautan yang bukan milik server sendiri (mis. Google atau
     * tautan lama) langsung diabaikan. Server juga tetap menolak penghapusan bila media ternyata
     * masih dirujuk pesan/profil aktif.
     */
    suspend fun hapusMedia(urlAtauId: String): Result<Unit> = runCatching {
        if (!configured) return@runCatching
        val id = ImageUpload.ekstrakMediaId(urlAtauId) ?: return@runCatching
        call("DELETE", "/media/$id")
        Unit
    }

    /**
     * Hapus banyak media draf/batal sekaligus (`POST /media/hapus`).
     * Hanya ID milik server sendiri yang dikirim; yang lain diabaikan otomatis.
     */
    suspend fun hapusMediaBatch(urls: Collection<String>): Result<Unit> = runCatching {
        if (!configured) return@runCatching
        val ids = urls.mapNotNull { ImageUpload.ekstrakMediaId(it) }.distinct()
        if (ids.isEmpty()) return@runCatching
        val arr = JSONArray()
        ids.forEach { arr.put(it) }
        call("POST", "/media/hapus", JSONObject().put("ids", arr))
        Unit
    }

    /* --------------------------------------------------------------- lewati intro ---- */

    /**
     * Jendela intro/outro satu episode.
     *
     * `judul` ikut dikirim supaya backend bisa mencari MAL ID di AniList saat datanya belum
     * pernah dicari — tanpa itu, pencarian judul harus lewat katalog lagi.
     */
    suspend fun skipTimes(
        anime: String,
        episode: String,
        judul: String,
        panjang: Int,
    ): Result<SkipTimes> = runCatching {
        val path = "/skip?anime=${enc(anime)}&episode=${enc(episode)}" +
            "&judul=${enc(judul)}&panjang=${panjang.coerceAtLeast(0)}"
        SkipTimes.from(call("GET", path).optJSONObject("data"))
    }

    /** Tandai intro/outro sebuah anime — hanya Developer yang diizinkan server. */
    suspend fun simpanSkipManual(
        anime: String,
        episode: String,
        opStart: Float? = null,
        opEnd: Float? = null,
        edStart: Float? = null,
        edEnd: Float? = null,
    ): Result<SkipTimes> = runCatching {
        val body = JSONObject().put("anime", anime).put("episode", episode)
        opStart?.let { body.put("op_start", it.toDouble()) }
        opEnd?.let { body.put("op_end", it.toDouble()) }
        edStart?.let { body.put("ed_start", it.toDouble()) }
        edEnd?.let { body.put("ed_end", it.toDouble()) }
        SkipTimes.from(call("POST", "/skip/manual", body).optJSONObject("data"))
    }

    /** Hapus tanda Developer, kembali ke data otomatis. */
    suspend fun hapusSkipManual(anime: String, episode: String): Result<Unit> = runCatching {
        call("POST", "/skip/hapus", JSONObject().put("anime", anime).put("episode", episode))
        Unit
    }

    /**
     * Catat lompatan pengguna supaya jendela intro bisa dipelajari otomatis.
     *
     * Ini satu-satunya lapis yang bisa menutup donghua tanpa kerja manual, karena AniSkip tidak
     * punya datanya sama sekali.
     */
    suspend fun kirimSampelSeek(
        anime: String,
        episode: String,
        dari: Float,
        ke: Float,
    ): Result<Unit> = runCatching {
        call(
            "POST",
            "/skip/sample",
            JSONObject()
                .put("anime", anime)
                .put("episode", episode)
                .put("dari", dari.toDouble())
                .put("ke", ke.toDouble()),
        )
        Unit
    }

    /* -------------------------------------------------------------------- profil ---- */

    suspend fun profile(sub: String): Result<KyoraUser?> = runCatching {
        val obj = call("GET", "/profile?sub=${enc(sub)}")
        obj.optJSONObject("data")?.let { parseUser(it) }
    }

    /**
     * Identitas yang sedang masuk **menurut server**.
     *
     * Dipakai [KyoraRepo] untuk menyamakan id pengguna dengan `user_id` yang dipakai server pada
     * setiap pesan. Salinan di perangkat bisa saja sudah tidak cocok (mis. setelah akun Google
     * ditautkan ulang sehingga `sub`-nya berubah) — dan akibatnya pesan sendiri tampil di sisi
     * lawan bicara. Itulah bug "pesanku ada di kiri".
     */
    suspend fun me(): Result<KyoraUser?> = runCatching {
        call("GET", "/me").optJSONObject("data")?.let { parseUser(it) }
    }

    suspend fun upsertProfile(user: KyoraUser): Result<KyoraUser> = runCatching {
        // Profil dari login tidak boleh menimpa background: objek pengguna baru belum membawa
        // nilai dari server, jadi kolom background dibuang dari permintaan ini. Perubahan
        // background dikirim khusus lewat [updateBackground].
        val isi = user.toJson()
        isi.remove("background_url")
        isi.remove("background_blur")
        isi.remove("background_type")
        isi.remove("background_scale")
        isi.remove("background_shift_x")
        isi.remove("background_shift_y")
        val obj = call("PUT", "/profile", isi)
        obj.optJSONObject("data")?.let { parseUser(it) } ?: user
    }

    /**
     * Ganti foto profil. URL sudah diunggah ke layanan gambar sebelum dipanggil.
     *
     * `avatar_set` memberi tahu server bahwa ini **pilihan pengguna**, bukan sekadar
     * "login sync" yang ikut mengirim foto akun Google. Tanpa penanda itu, server akan
     * menganggap foto Google sebagai nilai bawaan dan menolak menimpanya — sehingga
     * tombol "hapus foto" (yang mengembalikan foto ke akun Google) tidak pernah berhasil.
     */
    suspend fun updateAvatar(user: KyoraUser, url: String): Result<KyoraUser> = runCatching {
        val obj = call("PUT", "/profile", user.copy(avatarUrl = url).toJson().put("avatar_set", true))
        obj.optJSONObject("data")?.let { parseUser(it) } ?: user
    }

    /**
     * Simpan **background kartu profil** (semua pengguna).
     *
     * `url` kosong berarti melepas background. `blur` hanya penanda tampilan — server tidak
     * mengolah gambarnya, aplikasi yang menampilkan efek blur.
     */
    suspend fun updateBackground(
        user: KyoraUser,
        url: String,
        blur: Boolean,
        type: String = "image",
        scale: Float = 1f,
        shiftX: Float = 0f,
        shiftY: Float = 0f,
    ): Result<KyoraUser> = runCatching {
        val isi = user.copy(
            backgroundUrl = url,
            backgroundBlur = blur,
            backgroundType = type,
            backgroundScale = scale,
            backgroundShiftX = shiftX,
            backgroundShiftY = shiftY,
        ).toJson()
            .put("background_url", url)
            .put("background_blur", blur)
            .put("background_type", type)
            .put("background_scale", scale)
            .put("background_shift_x", shiftX)
            .put("background_shift_y", shiftY)
        val obj = call("PUT", "/profile", isi)
        obj.optJSONObject("data")?.let { parseUser(it) } ?: user
    }

    /**
     * Simpan gaya pita tag DEVELOPER.
     *
     * Server hanya mengizinkan **pemilik asli**; permintaan dari akun lain ditolak 403, jadi
     * fitur ini memang tidak bisa dipakai admin biasa walau memanggil API langsung.
     */
    suspend fun simpanGayaTagDev(style: String, untukPremium: Boolean = false): Result<Unit> = runCatching {
        val body = JSONObject().put("style", style)
        if (untukPremium) body.put("target", "premium")
        call("POST", "/profile/dev-tag-style", body)
        Unit
    }

    /** Simpan **bingkai foto profil** (daftar id dipisah koma) — khusus Developer & admin. */
    suspend fun simpanBingkaiFoto(style: String): Result<Unit> = runCatching {
        call("POST", "/profile/avatar-frame", JSONObject().put("style", style))
        Unit
    }

    /* ------------------------------------------------------------------ Kyrstal ---- */

    /** Saldo Kyrstal, harga tarik, dan koleksi border milik sendiri. */
    suspend fun kyrstalInfo(): Result<KyrstalInfo> = runCatching {
        val o = call("GET", "/kyrstal").getJSONObject("data")
        val peluang = o.optJSONArray("peluang")
        val kolam = o.optJSONArray("kolam")
        KyrstalInfo(
            saldo = o.optLong("saldo"),
            takTerbatas = o.optBoolean("tak_terbatas"),
            hargaTarik = o.optInt("harga_tarik", 100),
            hargaTarik10 = o.optInt("harga_tarik_10", 1000),
            pitySisa = o.optInt("pity_sisa"),
            pityMaks = o.optInt("pity_maks", 30),
            terpasang = o.optString("terpasang"),
            perLevel = o.optInt("per_level", 40).also { XpStore.kyrstalPerLevel = it },
            premiumPerHari = o.optInt("premium_per_hari", 20),
            peluang = (0 until (peluang?.length() ?: 0)).mapNotNull { i ->
                val p = peluang?.optJSONObject(i) ?: return@mapNotNull null
                PeluangBorder(RaritasBorder.dari(p.optString("raritas")), p.optDouble("persen"), p.optInt("kembali"), p.optInt("kembali_10"))
            },
            kolam = (0 until (kolam?.length() ?: 0)).mapNotNull { i ->
                val b = kolam?.optJSONObject(i) ?: return@mapNotNull null
                BorderKoleksi(b.optString("id"), RaritasBorder.dari(b.optString("raritas")), b.optInt("jumlah"))
            },
        )
    }

    /** Tarik gacha border: [jumlah] 1 atau 10. */
    /** Developer utama: kirim [jumlah] Kyrstal ke ID publik [target]. Hasil = nama & saldo penerima. */
    suspend fun kyrstalGift(target: String, jumlah: Long): Result<Pair<String, Long>> = runCatching {
        val body = JSONObject().put("target", target).put("jumlah", jumlah)
        val o = call("POST", "/kyrstal/gift", body).getJSONObject("data")
        o.optString("nama") to o.optLong("saldo")
    }

    suspend fun kyrstalGacha(jumlah: Int): Result<HasilGacha> = runCatching {
        val o = call("POST", "/kyrstal/gacha", JSONObject().put("jumlah", jumlah)).getJSONObject("data")
        val arr = o.optJSONArray("hasil")
        HasilGacha(
            hasil = (0 until (arr?.length() ?: 0)).mapNotNull { i ->
                val h = arr?.optJSONObject(i) ?: return@mapNotNull null
                HasilTarik(h.optString("id"), RaritasBorder.dari(h.optString("raritas")), h.optBoolean("baru"), h.optInt("kembali"))
            },
            saldo = o.optLong("saldo"),
            pitySisa = o.optInt("pity_sisa"),
        )
    }

    /** Pasang border koleksi sebagai bingkai foto; [id] kosong = lepas. */
    suspend fun kyrstalPasang(id: String, warnaHex: List<String>? = null): Result<Unit> = runCatching {
        val body = JSONObject().put("id", id)
        // Warna kustom hanya dipakai server untuk border Imortal (4 warna heksadesimal).
        if (warnaHex != null) body.put("warna", JSONArray(warnaHex))
        call("POST", "/kyrstal/equip", body)
        Unit
    }

    /** Simpan daftar ikon profil pilihan — khusus pemilik/Developer. */
    suspend fun saveAvatarIcons(items: JSONArray): Result<Unit> = runCatching {
        call(
            "PUT",
            "/settings",
            JSONObject().put("key", "avatar_icons").put("value", JSONObject().put("items", items)),
        )
        Unit
    }

    /* ------------------------------------------------------------------ bookmark ---- */

    suspend fun bookmarks(sub: String): Result<List<Anime>> = runCatching {
        val obj = call("GET", "/bookmarks?sub=${enc(sub)}")
        parseAnimeList(obj.optJSONArray("data"))
    }

    suspend fun addBookmark(sub: String, anime: Anime): Result<Unit> = runCatching {
        call(
            "POST",
            "/bookmarks",
            JSONObject().put("sub", sub).put("anime", anime.toJson()),
        )
        Unit
    }

    suspend fun removeBookmark(sub: String, slug: String): Result<Unit> = runCatching {
        call(
            "DELETE",
            "/bookmarks",
            JSONObject().put("sub", sub).put("slug", slug),
        )
        Unit
    }

    /* ------------------------------------------------------------------- riwayat ---- */

    suspend fun history(sub: String, limit: Int = 200): Result<List<HistoryEntry>> = runCatching {
        val obj = call("GET", "/history?sub=${enc(sub)}&limit=$limit")
        parseHistoryList(obj.optJSONArray("data"))
    }

    suspend fun putHistory(sub: String, entry: HistoryEntry): Result<Unit> = runCatching {
        call(
            "POST",
            "/history",
            JSONObject().put("sub", sub).put("entry", entry.toJson()),
        )
        Unit
    }

    suspend fun clearHistory(sub: String): Result<Unit> = runCatching {
        call("DELETE", "/history", JSONObject().put("sub", sub))
        Unit
    }

    /* ------------------------------------------------------------------ komentar ---- */

    /** Semua komentar sebuah episode, sudah berbentuk pohon satu tingkat. */
    suspend fun comments(
        episodeSlug: String,
        viewerSub: String? = null,
    ): Result<List<Comment>> = runCatching {
        val subQuery = viewerSub?.let { "&sub=${enc(it)}" }.orEmpty()
        val obj = call("GET", "/comments?episode=${enc(episodeSlug)}$subQuery")
        parseCommentList(obj.optJSONArray("data"))
    }

    suspend fun postComment(
        episodeSlug: String,
        animeSlug: String?,
        body: String,
        author: KyoraUser,
        parentId: String? = null,
    ): Result<Comment> = runCatching {
        val payload = JSONObject()
            .put("episode_slug", episodeSlug)
            .put("anime_slug", animeSlug ?: "")
            .put("parent_id", parentId ?: "")
            .put("body", body)
            .put("author", author.toJson().put("role", author.role.wire))
        val obj = call("POST", "/comments", payload)
        obj.optJSONObject("data")?.let(::parseComment)
            ?: throw ApiException("Komentar terkirim tapi balasan tidak dikenali")
    }

    /** Suka / batal suka sebuah komentar. Mengembalikan jumlah suka terbaru dari server. */
    suspend fun likeComment(id: String, sub: String, liked: Boolean): Result<Int> = runCatching {
        val obj = call(
            "POST",
            "/comments/like",
            JSONObject().put("comment_id", id).put("sub", sub).put("liked", liked),
        )
        obj.optJSONObject("data")?.optInt("likes", 0) ?: 0
    }

    suspend fun deleteComment(id: String, sub: String): Result<Unit> = runCatching {
        call("DELETE", "/comments", JSONObject().put("id", id).put("sub", sub))
        Unit
    }

    /* -------------------------------------------------------------------- kotak masuk ---- */

    /** Notifikasi milik pengguna yang sedang masuk + jumlah yang belum dibaca. */
    suspend fun inbox(): Result<InboxState> = runCatching {
        parseInbox(call("GET", "/inbox"))
    }

    /** Satu percakapan utuh dengan seseorang (kedua arah). */
    suspend fun chatThread(withSub: String): Result<List<InboxItem>> = runCatching {
        val obj = call("GET", "/inbox/thread?with=${enc(withSub)}")
        parseInboxList(obj.optJSONArray("data"))
    }

    /** Daftar percakapan (khusus pemilik). */
    suspend fun chatPartners(): Result<List<ChatPartner>> = runCatching {
        val obj = call("GET", "/inbox/threads")
        parseChatPartners(obj.optJSONArray("data"))
    }

    /**
     * Daftar percakapan milik pengguna ini.
     *
     * Terbuka untuk **semua pengguna** sejak Kyora v2 — bukan hanya Developer — karena chat
     * antar-pengguna memang fiturnya. Isinya hanya percakapan yang melibatkan dirinya sendiri.
     */
    /**
     * Salinan terakhir daftar percakapan.
     *
     * Disimpan di memori supaya layar Kelola Chat langsung menampilkan isi terakhir saat dibuka
     * kembali. Sebelumnya daftarnya selalu diambil dari nol, jadi setiap kali pengguna kembali
     * dari beranda layar itu menampilkan keadaan "memuat" lagi padahal datanya baru saja dilihat.
     */
    private var cacheThreads: List<ChatPartner>? = null

    /** Kontak Developer terakhir, supaya barisnya tidak muncul belakangan tiap layar dibuka. */
    var cacheKontakDeveloper: AppUser? = null

    /** Isi terakhir daftar percakapan, atau null bila belum pernah dimuat. */
    fun cacheDaftarChat(): List<ChatPartner>? = cacheThreads

    suspend fun chatThreads(): Result<List<ChatPartner>> = runCatching {
        parseChatPartners(call("GET", "/chat/threads").optJSONArray("data"))
            .mapNotNull { if (it.isFeedback) pisahkanMasukan(it) else it }
            .sortedByDescending { it.lastAt }
            .also { cacheThreads = it }
    }

    /**
     * Server lama menandai **seluruh** percakapan sebagai masukan begitu ada satu masukan di
     * dalamnya, padahal bisa saja sudah ada obrolan biasa. Isi percakapannya diperiksa: yang
     * punya pesan biasa tetap tampil (dengan pesan biasa terakhir), yang isinya hanya masukan
     * disembunyikan.
     */
    private suspend fun pisahkanMasukan(t: ChatPartner): ChatPartner? {
        val isi = chatThread(t.id).getOrNull()
            ?: return cacheThreads?.firstOrNull { it.id == t.id }
        val obrolan = isi.filterNot { it.kind == "feedback" }
        val terakhir = obrolan.maxByOrNull { it.createdAt } ?: return null
        return t.copy(
            kind = "chat",
            last = terakhir.body,
            lastAt = terakhir.createdAt,
            unread = obrolan.count { !it.isRead && it.fromId == t.id },
        )
    }

    /** Cari orang untuk diajak chat — nama, username, email, atau id. */
    suspend fun searchPeople(query: String): Result<List<AppUser>> = runCatching {
        parseAppUsers(call("GET", "/chat/search?q=${enc(query)}").optJSONArray("data"))
    }

    suspend fun friendState(): Result<FriendState> = runCatching {
        parseFriendState(call("GET", "/friends").optJSONObject("data"))
    }

    suspend fun friendProfile(id: String): Result<FriendProfile> = runCatching {
        parseFriendProfile(call("GET", "/friends/profile?id=${enc(id)}").optJSONObject("data"))
    }

    suspend fun requestFriend(targetId: String): Result<Unit> = runCatching {
        call("POST", "/friends/request", JSONObject().put("target_id", targetId))
        cacheThreads = null
        Unit
    }

    suspend fun decideFriend(id: String, accept: Boolean): Result<Unit> = runCatching {
        call("POST", "/friends/decision", JSONObject().put("id", id).put("accept", accept))
        cacheThreads = null
        Unit
    }

    suspend fun cancelFriend(id: String): Result<Unit> = runCatching {
        call("POST", "/friends/cancel", JSONObject().put("id", id))
        cacheThreads = null
        Unit
    }

    suspend fun removeFriend(id: String): Result<Unit> = runCatching {
        call("POST", "/friends/remove", JSONObject().put("id", id))
        cacheThreads = null
        Unit
    }

    /** Balasan baru untuk komentar-komentarku sejak [sejakMs] (cadangan bila push tidak sampai). */
    suspend fun balasanKomentar(sejakMs: Long): Result<List<BalasanKomentar>> = runCatching {
        val arr = call("GET", "/comments/replies?since=$sejakMs").optJSONArray("data")
            ?: return@runCatching emptyList()
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            BalasanKomentar(
                id = o.optString("id"),
                episode = o.optString("episode"),
                isi = o.optString("body"),
                createdAt = o.optLong("created_at"),
                dariId = o.optString("dari"),
                nama = o.optString("nama"),
                avatar = o.optString("avatar"),
                peran = o.optString("peran"),
                bingkai = o.optString("bingkai"),
            )
        }.filter { it.id.isNotBlank() }
    }

    /** Snapshot permintaan dan hubungan milik akun yang sedang masuk. */
    suspend fun affinityState(): Result<AffinityState> = runCatching {
        parseAffinityState(call("GET", "/affinity").optJSONObject("data"))
    }

    /** Hubungan publik sebuah profil dan status relasi antara profil itu dengan pemilik akun. */
    suspend fun affinityProfile(id: String): Result<AffinityProfile> = runCatching {
        parseAffinityProfile(call("GET", "/affinity/profile?id=${enc(id)}").optJSONObject("data"))
    }

    suspend fun requestAffinity(targetId: String, kind: AffinityKind): Result<Unit> = runCatching {
        call("POST", "/affinity/request", JSONObject().put("target_id", targetId).put("kind", kind.wire))
        Unit
    }

    suspend fun decideAffinity(id: String, kind: AffinityKind, accept: Boolean): Result<Unit> = runCatching {
        call("POST", "/affinity/decision", JSONObject().put("id", id).put("kind", kind.wire).put("accept", accept))
        Unit
    }

    suspend fun cancelAffinity(id: String): Result<Unit> = runCatching {
        call("POST", "/affinity/cancel", JSONObject().put("id", id))
        Unit
    }

    suspend fun endAffinity(id: String): Result<Unit> = runCatching {
        call("POST", "/affinity/end", JSONObject().put("id", id))
        Unit
    }

    suspend fun setAffinityPreferences(publicEnabled: Boolean, requestsEnabled: Boolean): Result<Unit> = runCatching {
        call(
            "POST",
            "/affinity/preferences",
            JSONObject().put("public", publicEnabled).put("requests_enabled", requestsEnabled),
        )
        Unit
    }

    /** Kartu profil publik satu pengguna (dipakai saat nama di komentar ditekan). */
    suspend fun publicProfile(id: String): Result<PublicProfile?> = runCatching {
        parsePublicProfile(call("GET", "/people?id=${enc(id)}").optJSONObject("data"))
    }

    /** Komentar terbaru + riwayat tonton satu pengguna (halaman profilnya). */
    suspend fun aktivitasProfil(id: String): Result<AktivitasProfil?> = runCatching {
        parseAktivitasProfil(call("GET", "/people/activity?id=${enc(id)}").optJSONObject("data"))
    }

    /** Pemilik akun menyalakan/mematikan aktivitas publik di profilnya. */
    suspend fun setAktivitasPublik(publik: Boolean): Result<Unit> = runCatching {
        call("POST", "/profile/activity-visibility", JSONObject().put("public", publik))
        Unit
    }

    /** Hasil polling beberapa pesan pengumuman sekaligus. */
    suspend fun pollHasil(ids: List<String>): Result<Map<String, HasilPoll>> = runCatching {
        val data = call("GET", "/global/poll?ids=${enc(ids.joinToString(","))}").getJSONObject("data")
        data.keys().asSequence().associateWith { id ->
            val o = data.getJSONObject(id)
            val arr = o.optJSONArray("counts")
            HasilPoll(
                counts = (0 until (arr?.length() ?: 0)).map { arr!!.optInt(it) },
                mine = o.optInt("mine", -1),
            )
        }
    }

    /** Pilih satu opsi polling (memilih ulang mengganti pilihan lama). */
    suspend fun pollPilih(messageId: String, opsi: Int): Result<Unit> = runCatching {
        call("POST", "/global/poll/vote", JSONObject().put("message_id", messageId).put("option", opsi))
        Unit
    }

    /** XP beberapa pengguna sekaligus. */
    suspend fun xpBanyak(ids: List<String>): Result<Map<String, Long>> = runCatching {
        val data = call("GET", "/xp?ids=${enc(ids.joinToString(","))}").getJSONObject("data")
        data.keys().asSequence().associateWith { data.optLong(it) }
    }

    /** Kirim detik tontonan; server yang menghitung XP-nya. */
    suspend fun xpTambah(detik: Int): Result<HasilXp> = runCatching {
        val data = call("POST", "/xp/add", JSONObject().put("seconds", detik)).getJSONObject("data")
        HasilXp(data.optInt("gained"), data.optLong("total"), kyrstal = data.optInt("kyrstal"))
    }

    /**
     * Leaderboard donatur Saweria.
     *
     * `period` = `all` | `month` | `week`. Endpoint ini publik (tanpa login), tetapi tetap lewat
     * [call] supaya token aplikasi dan penanganan galat jaringan sama dengan permintaan lain.
     */
    suspend fun leaderboardDonasi(period: String): Result<List<DonationLeaderEntry>> = runCatching {
        val data = call("GET", "/leaderboard/donations?period=${enc(period)}").optJSONObject("data")
        val isi = data?.optJSONArray("entries") ?: JSONArray()
        (0 until isi.length()).mapNotNull { i ->
            isi.optJSONObject(i)?.let { DonationLeaderEntry.from(it) }
        }
    }

    /**
     * Leaderboard Level (XP). Publik seperti leaderboard donatur.
     *
     * Developer utama sudah dibuang di server, jadi daftar ini aman ditampilkan apa adanya.
     */
    suspend fun leaderboardLevel(limit: Int = 100): Result<List<LevelLeaderEntry>> = runCatching {
        val data = call("GET", "/leaderboard/level?limit=${limit.coerceIn(1, 100)}").optJSONObject("data")
        val isi = data?.optJSONArray("entries") ?: JSONArray()
        (0 until isi.length()).mapNotNull { i ->
            isi.optJSONObject(i)?.let { LevelLeaderEntry.from(it) }
        }
    }

    /** Leaderboard Giveaway (total hari Premium yang dibagikan). Publik, Developer utama dikecualikan server. */
    suspend fun leaderboardGiveaway(limit: Int = 100): Result<List<GiveawayLeaderEntry>> = runCatching {
        val data = call("GET", "/leaderboard/giveaway?limit=${limit.coerceIn(1, 100)}").optJSONObject("data")
        val isi = data?.optJSONArray("entries") ?: JSONArray()
        (0 until isi.length()).mapNotNull { i ->
            isi.optJSONObject(i)?.let { GiveawayLeaderEntry.from(it) }
        }
    }

    /** Ping kehadiran: menandai akun ini sedang online. */
    suspend fun pingKehadiran(): Result<Unit> = runCatching {
        call("POST", "/presence/ping", JSONObject())
        Unit
    }

    /** Jumlah belum dibaca untuk lonceng (komentar), ikon Chat, dan popup chat mengambang. */
    suspend fun unreadCounts(): Result<UnreadCounts> = runCatching {
        val data = call("GET", "/chat/unread").optJSONObject("data")
        val hasil = parseUnreadCounts(data)
        if (data?.has("global_chat") == true) {
            hasil
        } else {
            val rooms = globalRooms().getOrNull()
            if (rooms != null) {
                hasil.copy(
                    global = rooms.filter { it.isAnnouncement }.sumOf { it.unread },
                    globalChat = rooms.filterNot { it.isAnnouncement }.sumOf { it.unread },
                )
            } else {
                hasil
            }
        }
    }

    /**
     * Hapus seluruh data aplikasi (bookmark, riwayat, komentar, pesan, blokir) — khusus Developer.
     *
     * Akun pengguna tidak ikut dihapus, jadi tidak ada yang perlu login ulang. Frasa konfirmasi
     * wajib persis; server menolak apa pun yang lain.
     */
    suspend fun purgeAllData(confirm: String): Result<Unit> = runCatching {
        call("POST", "/admin/purge", JSONObject().put("confirm", confirm))
        Unit
    }

    /* ------------------------------------------------------------------- chat global ---- */

    /** Daftar room Chat Global yang aktif, lengkap dengan jumlah belum dibaca. */
    suspend fun globalRooms(): Result<List<GlobalRoom>> = runCatching {
        parseGlobalRooms(call("GET", "/global/rooms").optJSONArray("data"))
    }

    /**
     * Pesan sebuah room, sudah dalam urutan naik (terlama → terbaru).
     *
     * Batas **50 pesan** terbaru: cukup untuk membaca percakapan berjalan tanpa membebani
     * server maupun memori saat room sudah berisi ribuan pesan.
     */
    /**
     * Pesan sebuah room, terbaru lebih dulu.
     *
     * [sampai] (opsional) = id pesan jangkar. Bila diisi, server mengembalikan pesan sampai pesan
     * itu ikut termuat — dipakai **Perbaikan #4** supaya pesan yang dibalas tetap ketemu meskipun
     * umurnya sudah lewat dari jendela [limit] pesan terakhir, sehingga lompatannya tidak gagal.
     */
    suspend fun globalMessages(
        roomId: String,
        limit: Int = 50,
        sampai: String? = null,
    ): Result<List<GlobalMessage>> = runCatching {
        val url = buildString {
            append("/global/messages?room=${enc(roomId)}&limit=$limit")
            if (!sampai.isNullOrBlank()) append("&pesan=${enc(sampai)}")
        }
        parseGlobalMessages(call("GET", url).optJSONArray("data"))
    }

    suspend fun sendGlobalMessage(roomId: String, body: String, replyId: String? = null): Result<Unit> =
        runCatching {
            val p = JSONObject().put("room", roomId).put("body", body)
            if (!replyId.isNullOrBlank()) p.put("reply_id", replyId)
            call("POST", "/global/messages", p)
            Unit
        }

    /** Ubah teks pesan sendiri. Server mempertahankan foto yang menempel pada pesan itu. */
    suspend fun editGlobalMessage(id: String, teks: String): Result<Unit> = runCatching {
        call("PUT", "/global/messages", JSONObject().put("id", id).put("text", teks))
        Unit
    }

    suspend fun editChat(id: String, teks: String): Result<Unit> = runCatching {
        call("PUT", "/inbox/chat", JSONObject().put("id", id).put("text", teks))
        Unit
    }

    suspend fun deleteGlobalMessage(id: String): Result<Unit> = runCatching {
        call("DELETE", "/global/messages", JSONObject().put("id", id))
        Unit
    }

    /**
     * Hapus **seluruh pesan** di satu room Chat Global — khusus Developer Utama.
     *
     * Pesan dihapus secara lunak oleh server (isinya disembunyikan, jejak moderasi tetap ada),
     * jadi balasan yang menunjuk ke pesan lama tidak menggantung.
     */
    suspend fun purgeGlobalRoom(roomId: String): Result<Unit> = runCatching {
        call(
            "DELETE",
            "/global/messages",
            JSONObject().put("all", true).put("room", roomId),
        )
        Unit
    }

    /** Buat (tanpa `id`) atau ubah (dengan `id`) room global — khusus Developer. */
    suspend fun saveGlobalRoom(room: JSONObject): Result<Unit> = runCatching {
        call("POST", "/global/rooms", room)
        Unit
    }

    suspend fun deleteGlobalRoom(id: String, hard: Boolean = false): Result<Unit> = runCatching {
        call("DELETE", "/global/rooms", JSONObject().put("id", id).put("hard", hard))
        Unit
    }

    /** Tandai room sudah dibaca, supaya badge-nya hilang. */
    suspend fun markGlobalRead(roomId: String): Result<Unit> = runCatching {
        call("POST", "/global/read", JSONObject().put("room", roomId))
        Unit
    }

    /** Kirim pesan chat. Pengguna biasa otomatis ditujukan ke pemilik; pemilik memakai [to]. */
    suspend fun sendChat(
        body: String,
        to: String? = null,
        replyId: String? = null,
        replyPreview: String? = null,
    ): Result<Unit> = runCatching {
        val payload = JSONObject().put("body", body)
        if (!to.isNullOrBlank()) payload.put("to", to)
        if (!replyId.isNullOrBlank()) payload.put("reply_id", replyId)
        if (!replyPreview.isNullOrBlank()) payload.put("reply_preview", replyPreview)
        call("POST", "/inbox/chat", payload)
        Unit
    }

    /** Kirim masukan (feedback) ke Developer sebagai pesan sistem.
     *
     * Beda dengan chat biasa: ini masuk ke inbox owner dengan `kind = "feedback"`,
     * jadi tidak tercampur chat pribadi. User tidak pernah melihat chat dengan owner.
     * Server otomatis menambahkan metadata (user info, device, app version).
     */
    suspend fun sendFeedback(
        body: String,
        images: List<String> = emptyList(),
        /** Jenis masukan: "Masalah", "Saran", atau "Lainnya". Server memakainya sebagai judul. */
        kategori: String = "Lainnya",
        /** Info perangkat, mis. "Xiaomi 2201117TG (Android 13)". Ditulis di server ke pesan. */
        device: String = "",
        /** Versi aplikasi, mis. "2.50 (25000)". */
        appVersion: String = "",
    ): Result<Unit> = runCatching {
        val payload = JSONObject()
            .put("body", body)
            .put("images", JSONArray(images))
            .put("kategori", kategori)
        if (device.isNotBlank()) payload.put("device", device)
        if (appVersion.isNotBlank()) payload.put("app_version", appVersion)
        call("POST", "/feedback", payload)
        Unit
    }

    /**
     * **System** — daftar masukan pengguna (khusus Developer/admin).
     *
     * Masukan ditampilkan sebagai pesan dari "System", bukan sebagai DM pengguna, supaya
     * percakapan pribadi tetap bersih. Isi tiap entri membawa informasi pengirimnya.
     */
    suspend fun systemFeedback(): Result<List<InboxItem>> = runCatching {
        parseInboxList(call("GET", "/system/feedback").optJSONArray("data"))
    }

    /** Tandai semua masukan System sudah dibaca. */
    suspend fun markSystemFeedbackRead(): Result<Unit> = runCatching {
        call("POST", "/system/feedback/read", JSONObject())
        Unit
    }

    /** Profil lawan bicara (nama, foto, email) — untuk header percakapan. */
    suspend fun chatPeer(id: String): Result<ChatPeer?> = runCatching {
        parseChatPeer(call("GET", "/inbox/peer?id=${enc(id)}").optJSONObject("data"))
    }

    /** Hapus seluruh percakapan dengan seseorang; pesannya hilang di kedua sisi. */
    suspend fun deleteChatThread(withSub: String): Result<Unit> = runCatching {
        call("DELETE", "/inbox/thread", JSONObject().put("with", withSub))
        Unit
    }

    suspend fun markInboxRead(all: Boolean = true, ids: List<String> = emptyList()): Result<Unit> = runCatching {
        val payload = JSONObject().put("all", all)
        if (ids.isNotEmpty()) payload.put("ids", JSONArray(ids))
        call("POST", "/inbox/read", payload)
        Unit
    }

    /**
     * Daftar pengguna aplikasi — **khusus pemilik**.
     *
     * Dipakai panel pemilik untuk memulai percakapan pribadi dengan pengguna mana pun, bukan
     * hanya menunggu mereka menulis lebih dulu. Admin biasa akan ditolak server.
     */
    suspend fun users(query: String = ""): Result<List<AppUser>> = runCatching {
        val suffix = if (query.isBlank()) "" else "?q=${enc(query)}"
        val obj = call("GET", "/users$suffix")
        parseAppUsers(obj.optJSONArray("data"))
    }

    suspend fun deleteInbox(id: String): Result<Unit> = runCatching {
        call("DELETE", "/inbox", JSONObject().put("id", id))
        Unit
    }

    /* ------------------------------------------------------------------ pemblokiran ---- */

    /** Keadaan pemblokiran akun ini. Selalu bisa dibaca, termasuk saat sedang diblokir. */
    suspend fun banStatus(): Result<BanInfo> = runCatching {
        parseBanInfo(call("GET", "/ban-status").optJSONObject("data"))
    }

    /** Daftar pemblokiran — khusus Developer. */
    suspend fun bans(): Result<List<BanEntry>> = runCatching {
        parseBanList(call("GET", "/bans").optJSONArray("data"))
    }

    /** Blokir pengguna. `untilMs = 0` berarti permanen. Alasan wajib diisi. */
    suspend fun banUser(userId: String, reason: String, untilMs: Long): Result<AksiHasil> = runCatching {
        val obj = call(
            "POST",
            "/bans",
            JSONObject().put("user_id", userId).put("reason", reason).put("until_ms", untilMs),
        )
        AksiHasil.dari(obj)
    }

    /** Cabut pemblokiran, termasuk sebelum waktunya habis. */
    suspend fun unbanUser(userId: String): Result<Unit> = runCatching {
        call("DELETE", "/bans", JSONObject().put("user_id", userId))
        Unit
    }

    /* --------------------------------------------------------------------------- sesi ---- */

    /** Tukar ID token Google dengan token sesi Kyora. Mengembalikan tokennya. */
    suspend fun createSession(idToken: String): Result<String> = runCatching {
        check(configured) { "Backend belum dikonfigurasi" }
        val request = Request.Builder()
            .url(url("/session"))
            .header("Accept", "application/json")
            .header(AccountConfig.CLOUD_ID_TOKEN_HEADER, idToken)
            .apply { if (AccountConfig.CLOUD_API_TOKEN.isNotBlank()) header("x-kyora-token", AccountConfig.CLOUD_API_TOKEN) }
            .post(JSONObject().toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()
        val panggilan = try {
            client.newCall(request).execute()
        } catch (e: java.io.IOException) {
            throw ApiException(pesanKoneksiRamah(e))
        }
        panggilan.use { res ->
            val text = res.body?.string().orEmpty()
            val obj = runCatching { JSONObject(text) }.getOrNull()
            if (!res.isSuccessful) {
                throw ApiException(
                    bersihkanPesanTeknis(obj?.optString("error").orEmpty())
                        .ifBlank { "Sesi gagal dibuat (HTTP ${res.code})" },
                )
            }
            val data = obj?.optJSONObject("data")
            val token = data?.optString("token").orEmpty()
            if (token.isBlank()) throw ApiException("Balasan sesi tidak dikenali")
            sessionToken = token
            token
        }
    }

    /** Hapus token sesi di server saat keluar, supaya tidak bisa dipakai lagi. */

    /* ------------------------------------------------------------- notifikasi perangkat ---- */

    /**
     * Daftarkan token perangkat.
     *
     * [enabled] = sakelar "Kabar episode baru" (siaran episode/rilis), [replyPush] = sakelar
     * "Notifikasi balasan" (komentar dibalas & pesan pribadi). Keduanya terpisah supaya
     * mematikan salah satu tidak ikut mematikan yang lain.
     */
    suspend fun registerDevice(
        token: String,
        enabled: Boolean,
        replyPush: Boolean = true,
        deviceId: String = "",
    ): Result<Unit> = runCatching {
        call(
            "POST",
            "/push/register",
            JSONObject()
                .put("token", token)
                .put("enabled", enabled)
                .put("reply", replyPush)
                .put("platform", "android")
                .put("device_id", deviceId),
        )
        Unit
    }

    suspend fun setPushEnabled(enabled: Boolean): Result<Unit> = runCatching {
        call("POST", "/push/enabled", JSONObject().put("enabled", enabled))
        Unit
    }

    /** Nyalakan/matikan notifikasi balasan (komentar dibalas & pesan pribadi). */
    suspend fun setReplyPush(enabled: Boolean): Result<Unit> = runCatching {
        call("POST", "/push/reply", JSONObject().put("enabled", enabled))
        Unit
    }

    /** Kirim notifikasi uji ke perangkat sendiri. Mengembalikan jumlah yang terkirim. */
    suspend fun kirimNotifikasiUji(): Result<Int> = runCatching {
        val obj = call("POST", "/push/test", JSONObject())
        obj.optJSONObject("data")?.optInt("terkirim") ?: 0
    }

    suspend fun unregisterDevice(token: String?): Result<Unit> = runCatching {
        call("POST", "/push/unregister", JSONObject().apply {
            if (!token.isNullOrBlank()) put("token", token)
        })
        Unit
    }

    suspend fun endSession(): Result<Unit> = runCatching {
        if (!configured) return@runCatching
        runCatching { call("DELETE", "/session") }
        sessionToken = null
    }

    /* --------------------------------------------------------------- pengaturan jauh ---- */

    /**
     * Konfigurasi pemilik: perawatan, popup, sosial, dan info rilis.
     *
     * Bisa dibaca **tanpa login** — mode perawatan dan pengumuman harus diketahui sebelum
     * pengguna masuk. Isinya bukan rahasia.
     */
    suspend fun settings(): Result<RemoteConfig> = runCatching {
        val obj = call("GET", "/settings")
        RemoteConfig.from(obj.optJSONObject("data"))
    }

    /** Simpan satu kunci pengaturan. Hanya diterima backend bila pemanggil adalah pemilik. */
    suspend fun putSetting(key: String, value: JSONObject): Result<Unit> = runCatching {
        call("PUT", "/settings", JSONObject().put("key", key).put("value", value))
        Unit
    }

    /** Minta backend menyegarkan info rilis dari GitHub Release, lalu kembalikan nilainya. */
    suspend fun refreshUpdate(): Result<AppUpdate?> = runCatching {
        val obj = call("POST", "/update/check", JSONObject())
        AppUpdate.from(obj.optJSONObject("data"))
    }

    /* ------------------------------------------------------------------------- admin ---- */

    /** Daftar admin (termasuk pemilik). Terbaca siapa pun yang sudah login. */
    suspend fun admins(): Result<List<AdminEntry>> = runCatching {
        val obj = call("GET", "/admins")
        parseAdminList(obj.optJSONArray("data"))
    }

    suspend fun addAdmin(
        email: String,
        tag: String = "",
        isDeveloper: Boolean? = null,
        adminTagStyle: String = "",
        name: String = "",
        userId: String = "",
    ): Result<AksiHasil> = runCatching {
        val payload = JSONObject().put("tag", tag)
        // Target bisa lewat ID (pilihan dari daftar) atau email (jalur lama).
        if (userId.isNotBlank()) payload.put("user_id", userId) else payload.put("email", email)
        // Nama tampilan opsional — hanya dikirim kalau diisi, supaya nama akun tidak terhapus.
        if (name.isNotBlank()) payload.put("name", name)
        if (isDeveloper != null) payload.put("is_developer", isDeveloper)
        if (adminTagStyle.isNotBlank()) payload.put("admin_tag_style", adminTagStyle)
        AksiHasil.dari(call("POST", "/admins", payload))
    }

    /* ------------------------------------------------------- persetujuan Developer ---- */

    /**
     * Permintaan tindakan admin (angkat admin, blokir, cabut blokir).
     *
     * Developer menerima semuanya; admin biasa hanya permintaannya sendiri — daftar itulah
     * yang tampil sebagai status "menunggu persetujuan" di Panel Admin.
     */
    suspend fun staffRequests(status: String = "pending"): Result<List<StaffRequest>> = runCatching {
        val suffix = if (status.isBlank()) "" else "?status=${enc(status)}"
        val obj = call("GET", "/staff-requests$suffix")
        parseStaffRequests(obj.optJSONArray("data"))
    }

    /** Setujui atau tolak satu permintaan. Khusus Developer (server menolak selain itu). */
    suspend fun decideStaffRequest(id: String, approve: Boolean): Result<Unit> = runCatching {
        call(
            "POST",
            "/staff-requests/decide",
            JSONObject().put("id", id).put("approve", approve),
        )
        Unit
    }

    /* ---------------------------------------------------------------- premium ---- */

    /** Gift ke satu user ([to]), atau giveaway di room chat / komentar episode. */
    suspend fun kirimGift(
        days: Int,
        slots: Int = 1,
        to: String = "",
        room: String = "",
        episodeSlug: String = "",
        animeSlug: String = "",
        pesan: String = "",
        jedaDetik: Int = 0,
        konteks: String = "",
    ): Result<HasilKirimGift> = runCatching {
        val body = JSONObject().put("days", days).put("slots", slots).put("to", to).put("room", room)
            .put("episode_slug", episodeSlug).put("anime_slug", animeSlug)
            .put("message", pesan).put("delay_seconds", jedaDetik)
        if (konteks.isNotBlank()) body.put("context", konteks)
        val d = call("POST", "/premium/gift", body).optJSONObject("data") ?: JSONObject()
        HasilKirimGift(
            id = d.optString("id"),
            // Versi server lama tidak mengirim `days`; pakai angka permintaan.
            hari = d.optInt("days", days),
            orang = d.optInt("slots", slots),
        )
    }

    suspend fun statusGift(id: String): Result<StatusGift> = runCatching {
        statusGiftBanyak(listOf(id)).getOrThrow()[id] ?: throw ApiException("Giveaway tidak ditemukan")
    }

    /** Status beberapa gift sekaligus; hasilnya juga disimpan ke [StatusGiftCache]. */
    suspend fun statusGiftBanyak(ids: List<String>): Result<Map<String, StatusGift>> = runCatching {
        val data = call("GET", "/premium/gift?ids=${enc(ids.joinToString(","))}").optJSONObject("data")
        val hasil = ids.mapNotNull { id ->
            val o = data?.optJSONObject(id) ?: return@mapNotNull null
            if (o.has("kyrstal_per_level")) XpStore.kyrstalPerLevel = o.optInt("kyrstal_per_level")
            val sisa = o.optLong("claim_in_ms")
            id to StatusGift(
                days = o.optInt("days"),
                slots = o.optInt("slots"),
                claimed = o.optInt("claimed"),
                mine = o.optBoolean("mine"),
                own = o.optBoolean("own"),
                ended = o.optBoolean("ended"),
                klaimTutup = o.optBoolean("claim_closed"),
                alasanKlaimTutup = o.optString("claim_closed_reason"),
                premiumJam = o.optInt("premium_hours", 0),
                klaimMaksHari = o.optInt("claim_max_days", 30),
                xpPerHari = o.optInt("xp_per_day", XP_GIFT_PER_HARI),
                pesan = o.optString("message"),
                bukaPada = if (sisa > 0) System.currentTimeMillis() + sisa else 0L,
            )
        }.toMap()
        hasil.values.firstOrNull()?.let { XpStore.xpGiftPerHari = it.xpPerHari }
        com.kyora.app.data.StatusGiftCache.peta.putAll(hasil)
        hasil
    }

    suspend fun klaimGift(id: String): Result<HasilKlaimGift> = runCatching {
        val d = call("POST", "/premium/gift/claim", JSONObject().put("id", id)).optJSONObject("data")
        HasilKlaimGift(jam = d?.optInt("hours") ?: 0, hari = d?.optInt("days") ?: 0)
    }

    /** Info Premium milik sendiri, daftar paket, transaksi menunggu, dan penolakan terakhir. */
    suspend fun premiumInfo(): Result<PremiumInfo> = runCatching {
        val o = call("GET", "/premium").optJSONObject("data") ?: JSONObject()
        val pkgArr = o.optJSONArray("packages")
        val packages = if (pkgArr != null && pkgArr.length() > 0) {
            (0 until pkgArr.length()).mapNotNull { idx ->
                val p = pkgArr.optJSONObject(idx) ?: return@mapNotNull null
                PremiumPackage(
                    id = p.optString("id"),
                    name = p.optString("name"),
                    price = p.optInt("price", 12000),
                    durationDays = p.optInt("duration_days", 30),
                    durationLabel = p.optString("duration_label", p.optString("name")),
                )
            }
        } else {
            defaultPremiumPackages()
        }
        val pendObj = o.optJSONObject("pending_request")
        val pendingRequest = pendObj?.let {
            PremiumPendingRequest(
                id = it.optString("id"),
                packageId = it.optString("package_id", "1m"),
                packageName = it.optString("package_name", "1 Bulan"),
                amount = it.optInt("amount", 12000),
                durationDays = it.optInt("duration_days", 30),
                proofUrl = it.optString("proof_url"),
                status = it.optString("status", "pending"),
                createdAt = it.optLong("created_at", 0L),
            )
        }
        val rejObj = o.optJSONObject("last_rejected")
        val lastRejected = rejObj?.let {
            PremiumRejectedInfo(
                id = it.optString("id"),
                packageName = it.optString("package_name", "1 Bulan"),
                amount = it.optInt("amount", 12000),
                rejectionReason = it.optString("rejection_reason"),
                decidedAt = it.optLong("decided_at", 0L),
            )
        }
        val hisArr = o.optJSONArray("history") ?: JSONArray()
        val history = (0 until hisArr.length()).mapNotNull { idx ->
            val h = hisArr.optJSONObject(idx) ?: return@mapNotNull null
            PremiumHistoryItem(
                id = h.optString("id"),
                packageName = h.optString("package_name", "1 Bulan"),
                amount = h.optInt("amount", 12000),
                status = h.optString("status", "pending"),
                rejectionReason = h.optString("rejection_reason"),
                createdAt = h.optLong("created_at", 0L),
                decidedAt = h.optLong("decided_at", 0L),
            )
        }
        PremiumInfo(
            history = history,
            price = o.optInt("price", 12000),
            days = o.optInt("days", 30),
            packages = packages,
            qris = o.optString("qris"),
            active = o.optBoolean("active", false),
            until = o.optLong("until", 0L),
            startedAt = o.optLong("started_at", 0L),
            packageName = o.optString("package_name"),
            pending = o.optBoolean("pending", false),
            pendingAt = o.optLong("pending_at", 0L),
            pendingRequest = pendingRequest,
            lastRejected = lastRejected,
        )
    }

    /** Buat sesi checkout QRIS dinamis berdasarkan paket yang dipilih. */
    suspend fun premiumCheckout(packageId: String): Result<PremiumCheckout> = runCatching {
        val o = call(
            "POST",
            "/premium/checkout",
            JSONObject().put("package_id", packageId),
        ).optJSONObject("data") ?: throw IllegalStateException("Respons QRIS kosong")
        PremiumCheckout(
            checkoutId = o.optString("checkout_id"),
            packageId = o.optString("package_id", packageId),
            packageName = o.optString("package_name"),
            durationDays = o.optInt("duration_days", 30),
            durationLabel = o.optString("duration_label"),
            amount = o.optInt("amount", 12000),
            qris = o.optString("qris"),
            expiresAt = o.optLong("expires_at", 0L),
        )
    }

    /** Kirim bukti bayar Premium — transaksi menunggu keputusan Developer Utama. */
    suspend fun kirimBuktiPremium(
        packageId: String,
        proofUrl: String,
        checkoutId: String = "",
        note: String = "",
    ): Result<String> = runCatching {
        val body = JSONObject()
            .put("package_id", packageId)
            .put("proof_url", proofUrl)
            .put("note", note)
        if (checkoutId.isNotBlank()) body.put("checkout_id", checkoutId)
        val o = call("POST", "/premium/request", body).optJSONObject("data") ?: JSONObject()
        o.optString("id")
    }

    /** Setujui / tolak pengajuan Premium — HANYA Developer Utama (Panel Transaksi). */
    suspend fun putuskanPremium(id: String, approve: Boolean, reason: String = ""): Result<Unit> = runCatching {
        call(
            "POST",
            "/premium/requests/decide",
            JSONObject()
                .put("id", id)
                .put("approve", approve)
                .put("reason", reason),
        )
        Unit
    }

    /** QRIS pembayaran yang berlaku saat ini. Khusus Developer Utama. */
    suspend fun qrisSetting(): Result<QrisSetting> = runCatching {
        val o = call("GET", "/premium/qris-setting").optJSONObject("data") ?: JSONObject()
        QrisSetting(
            custom = o.optBoolean("custom", false),
            payload = o.optString("payload"),
            merchant = o.optString("merchant"),
            city = o.optString("city"),
        )
    }

    /** Simpan QRIS baru; [payload] kosong = kembali ke QRIS bawaan. Galat server (mis. CRC salah) dilempar. */
    suspend fun simpanQris(payload: String): Result<QrisSetting> = runCatching {
        val o = call("PUT", "/premium/qris-setting", JSONObject().put("payload", payload)).optJSONObject("data") ?: JSONObject()
        QrisSetting(
            custom = o.optBoolean("custom", false),
            payload = payload.trim(),
            merchant = o.optString("merchant"),
            city = o.optString("city"),
        )
    }

    /** Daftar pengajuan & riwayat transaksi Premium (HANYA Developer Utama). */
    suspend fun premiumRequests(status: String = "pending", query: String = ""): Result<List<PremiumRequest>> = runCatching {
        val qParam = if (query.isBlank()) "" else "&q=${enc(query.trim())}"
        val a = call("GET", "/premium/requests?status=${enc(status)}$qParam").optJSONArray("data") ?: JSONArray()
        (0 until a.length()).mapNotNull { i ->
            val o = a.optJSONObject(i) ?: return@mapNotNull null
            PremiumRequest(
                id = o.optString("id"),
                userId = o.optString("user_id"),
                name = o.optString("name"),
                username = o.optString("username"),
                publicId = o.optString("public_id"),
                avatarUrl = o.optString("avatar_url").takeIf { it.isNotBlank() },
                proofUrl = o.optString("proof_url"),
                note = o.optString("note"),
                packageId = o.optString("package_id", "1m"),
                packageName = o.optString("package_name", "1 Bulan"),
                durationDays = o.optInt("duration_days", 30),
                status = o.optString("status"),
                rejectionReason = o.optString("rejection_reason"),
                amount = o.optInt("amount", 12000),
                createdAt = o.optLong("created_at", 0L),
                decidedAt = o.optLong("decided_at", 0L),
                premiumUntil = o.optLong("premium_until", 0L),
            )
        }
    }

    /** Hapus riwayat terpilih dari Panel Transaksi (HANYA Developer Utama). */
    suspend fun premiumHapusRiwayat(ids: List<String>): Result<Unit> = runCatching {
        call("POST", "/premium/history/delete", JSONObject().put("ids", JSONArray(ids)))
        Unit
    }

    /** Hapus Premium penuh dari satu pengguna (masa aktif, paket, badge & centang) — HANYA Developer Utama. */
    suspend fun premiumRevoke(userId: String): Result<Unit> = runCatching {
        call("POST", "/premium/revoke", JSONObject().put("user_id", userId))
        Unit
    }

    /** Monitoring seluruh pengguna Premium (aktif & kedaluwarsa) — HANYA Developer Utama. */
    suspend fun premiumSubscribers(query: String = ""): Result<List<PremiumSubscriber>> = runCatching {
        val qParam = if (query.isBlank()) "" else "?q=${enc(query.trim())}"
        val a = call("GET", "/premium/subscribers$qParam").optJSONArray("data") ?: JSONArray()
        (0 until a.length()).mapNotNull { i ->
            val o = a.optJSONObject(i) ?: return@mapNotNull null
            PremiumSubscriber(
                userId = o.optString("user_id"),
                name = o.optString("name"),
                username = o.optString("username"),
                publicId = o.optString("public_id"),
                avatarUrl = o.optString("avatar_url").takeIf { it.isNotBlank() },
                packageName = o.optString("package_name", "1 Bulan"),
                startedAt = o.optLong("started_at", 0L),
                until = o.optLong("until", 0L),
                remainingDays = o.optInt("remaining_days", 0),
                active = o.optBoolean("active", false),
            )
        }
    }

    /** Batalkan permintaan yang masih menunggu (pembuatnya sendiri atau Developer). */
    suspend fun cancelStaffRequest(id: String): Result<Unit> = runCatching {
        call("DELETE", "/staff-requests", JSONObject().put("id", id))
        Unit
    }

    /** Ganti gaya pita tag ADMIN seorang admin — khusus pemilik asli. */
    suspend fun setAdminTagStyle(userId: String, style: String): Result<Unit> = runCatching {
        call(
            "POST",
            "/admins/badge-style",
            JSONObject().put("user_id", userId).put("style", style),
        )
        Unit
    }

    suspend fun removeAdmin(email: String): Result<Unit> = runCatching {
        call("DELETE", "/admins", JSONObject().put("email", email))
        Unit
    }

}

/** Satu pengguna aplikasi dari `GET /users` (khusus pemilik). */
data class AppUser(
    val id: String,
    val email: String,
    val name: String,
    val avatarUrl: String?,
    val role: UserRole,
    val isOwner: Boolean,
    /** Label tampilan, mis. "Moderator". Kosong = tanpa label. */
    val tag: String = "",
    /** Boleh membuka panel Developer (diatur pemilik asli). */
    val isDeveloper: Boolean = false,
    /** Username kustom, kalau diisi. */
    val username: String = "",
    /** Bingkai foto profil (daftar id dipisah koma), kosong bila tanpa bingkai. */
    val avatarFrame: String = "",
    /** ID publik (1–9 digit) yang bisa dicari orang lain. */
    val publicId: String = "",
    val devTagStyle: String = "",
    val adminTagStyle: String = "",
    /** Peringkat Leaderboard Level (1..3, 0 = bukan top 3). */
    val levelRank: Int = 0,
    /** Peringkat Leaderboard Donatur (1..3, 0 = bukan top 3). */
    val donorRank: Int = 0,
    /** Peringkat Leaderboard Giveaway (1..3, 0 = bukan top 3). */
    val giveawayRank: Int = 0,
    /** Apakah pengguna ini menerima permintaan Afinitas baru. */
    val affinityRequestsEnabled: Boolean = true,
    val isFriend: Boolean = false,
) {
    /** Nama tampilan: username menang atas nama Google. */
    val displayName: String get() = username.takeIf { it.isNotBlank() } ?: name.ifBlank { email.substringBefore('@') }
}

internal fun parseAppUsers(a: JSONArray?): List<AppUser> {
    if (a == null) return emptyList()
    return (0 until a.length()).mapNotNull { i ->
        val o = a.optJSONObject(i) ?: return@mapNotNull null
        if (o.has("is_developer") && o.has("dev_tag_style")) {
            val id = o.optString("id")
            val lama = ProfilLencana[id]
            ProfilLencana.catat(
                id,
                ProfilLencana.Info(
                    developer = o.optBoolean("is_developer", false),
                    role = UserRole.fromWire(o.optString("role")),
                    tag = o.optString("tag"),
                    devTagStyle = o.optString("dev_tag_style"),
                    adminTagStyle = o.optString("admin_tag_style"),
                    // Hanya pertahankan bingkai lama bila server benar-benar tidak mengirim kolom
                    // itu. Nilai kosong yang dikirim server berarti "tanpa bingkai" dan harus
                    // menghapus bingkai lama — bukan mewarisinya dari cache.
                    bingkai = if (o.has("avatar_frame")) o.optString("avatar_frame")
                    else lama?.bingkai.orEmpty(),
                    levelRank = if (o.has("leader_level_rank")) o.optInt("leader_level_rank", 0)
                    else lama?.levelRank ?: 0,
                    donorRank = if (o.has("leader_donor_rank")) o.optInt("leader_donor_rank", 0)
                    else lama?.donorRank ?: 0,
                    giveawayRank = if (o.has("leader_giveaway_rank")) o.optInt("leader_giveaway_rank", 0)
                    else lama?.giveawayRank ?: 0,
                    premium = if (o.has("premium_aktif")) o.optBoolean("premium_aktif") else lama?.premium,
                    premiumStyle = if (o.has("premium_tag_style")) o.optString("premium_tag_style") else lama?.premiumStyle,
                ),
            )
        }
        AppUser(
            id = o.optString("id"),
            email = o.optString("email"),
            name = o.optString("name").ifBlank { o.optString("email").substringBefore('@') },
            avatarUrl = o.optString("avatar_url").takeIf { it.isNotBlank() },
            role = UserRole.fromWire(o.optString("role")),
            isOwner = o.optBoolean("is_owner", false),
            tag = o.optString("tag"),
            devTagStyle = o.optString("dev_tag_style"),
            adminTagStyle = o.optString("admin_tag_style"),
            isDeveloper = o.optBoolean("is_developer", false),
            username = o.optString("username"),
            avatarFrame = o.optString("avatar_frame"),
            publicId = o.optString("public_id"),
            levelRank = o.optInt("leader_level_rank", 0),
            donorRank = o.optInt("leader_donor_rank", 0),
            giveawayRank = o.optInt("leader_giveaway_rank", 0),
            affinityRequestsEnabled = o.optBoolean("affinity_requests_enabled", true),
            isFriend = o.optBoolean("is_friend", false),
        )
    }
}

/**
 * Hasil satu tindakan admin.
 *
 * `pending = true` berarti tindakan belum berlaku: permintaannya masuk ke Panel Developer
 * untuk disetujui lebih dulu. Developer utama selalu mendapat `pending = false`.
 */
data class AksiHasil(val pending: Boolean = false, val pesan: String = "") {
    companion object {
        internal fun dari(obj: JSONObject): AksiHasil {
            val data = obj.optJSONObject("data") ?: obj
            return AksiHasil(
                pending = data.optBoolean("pending", false),
                pesan = data.optString("message").orEmpty(),
            )
        }
    }
}

/**
 * Satu permintaan tindakan admin yang menunggu keputusan Developer.
 *
 * `kind` berisi `"admin"`, `"ban"`, atau `"unban"`. Nama & ID publik target dipakai untuk
 * menampilkan siapa yang dimaksud — alamat email tidak ikut (tidak perlu, dan tidak boleh
 * tersebar ke panel admin).
 */
data class StaffRequest(
    val id: String,
    val kind: String,
    val targetId: String,
    val targetName: String,
    val targetPublicId: String,
    val targetAvatar: String?,
    val reason: String,
    val tag: String,
    val adminName: String,
    val untilMs: Long,
    val requestedBy: String,
    val requestedByName: String,
    val status: String,
    val createdAt: Long,
) {
    /** Kalimat ringkas untuk daftar persetujuan. */
    val ringkas: String
        get() = when (kind) {
            "admin" -> "Angkat admin" + if (tag.isNotBlank()) " · $tag" else ""
            "ban" -> "Blokir akun" + if (reason.isNotBlank()) " · $reason" else ""
            else -> "Cabut blokir"
        }
}

internal fun parseStaffRequests(a: JSONArray?): List<StaffRequest> {
    if (a == null) return emptyList()
    return (0 until a.length()).mapNotNull { i ->
        val o = a.optJSONObject(i) ?: return@mapNotNull null
        StaffRequest(
            id = o.optString("id"),
            kind = o.optString("kind"),
            targetId = o.optString("target_id"),
            targetName = o.optString("target_name"),
            targetPublicId = o.optString("target_public_id"),
            targetAvatar = o.optString("target_avatar").takeIf { it.isNotBlank() },
            reason = o.optString("reason"),
            tag = o.optString("tag"),
            adminName = o.optString("admin_name"),
            untilMs = o.optLong("until_ms"),
            requestedBy = o.optString("requested_by"),
            requestedByName = o.optString("requested_by_name"),
            status = o.optString("status").ifBlank { "pending" },
            createdAt = o.optLong("created_at"),
        )
    }
}

/** Satu baris daftar admin dari `GET /admins`. */
data class AdminEntry(
    val id: String,
    val email: String,
    val name: String,
    val avatarUrl: String?,
    val addedBy: String?,
    val isOwner: Boolean,
    /** Label tampilan, mis. "Moderator". */
    val tag: String = "",
    /** Boleh membuka panel Developer. */
    val isDeveloper: Boolean = false,
    /** Gaya pita tag ADMIN (diatur pemilik). */
    val adminTagStyle: String = "",
    /** Bingkai foto profil (daftar id dipisah koma), kosong bila tanpa bingkai. */
    val avatarFrame: String = "",
)

internal fun parseAdminList(a: JSONArray?): List<AdminEntry> {
    if (a == null) return emptyList()
    return (0 until a.length()).mapNotNull { i ->
        val o = a.optJSONObject(i) ?: return@mapNotNull null
        AdminEntry(
            id = o.optString("id"),
            email = o.optString("email"),
            name = o.optString("name").ifBlank { o.optString("email").substringBefore('@') },
            avatarUrl = o.optString("avatar_url").takeIf { it.isNotBlank() },
            addedBy = o.optString("addedBy").takeIf { it.isNotBlank() },
            isOwner = o.optBoolean("isOwner", false),
            tag = o.optString("tag"),
            isDeveloper = o.optBoolean("is_developer", false),
            adminTagStyle = o.optString("admin_tag_style"),
            avatarFrame = o.optString("avatar_frame"),
        )
    }
}

/* --------------------------------------------------------------------------------------------
 * JSON helper bersama — dipakai klien REST dan cache lokal.
 * ------------------------------------------------------------------------------------------ */

internal fun Anime.toJson(): JSONObject = JSONObject()
    .put("title", title)
    .put("slug", slug)
    .put("poster", poster ?: "")
    .put("type", type ?: "")
    .put("quality", quality ?: "")
    .put("status", status ?: "")
    .put("score", score ?: "")
    .put("episode", episode ?: "")
    .put("total_episodes", totalEpisodes ?: "")
    .put("episode_slug", episodeSlug ?: "")
    .put("source", source ?: "")

/**
 * Versi **lengkap** untuk simpanan lokal bookmark: ditambah info yang tidak punya kolom di
 * database cloud (sinopsis, genre, studio, tanggal), supaya kartu bookmark selengkap kartu lain.
 */
internal fun Anime.toJsonLokal(): JSONObject = toJson()
    .put("title_english", titleEnglish ?: "")
    .put("synopsis", synopsis ?: "")
    .put("genres", JSONArray(genres))
    .put("studio", studio ?: "")
    .put("aired", tanggal ?: "")
    .put("relation", relation ?: "")
    .put("age_rating", ageRating ?: "")

internal fun HistoryEntry.toJson(): JSONObject = JSONObject()
    .put("episode_slug", episodeSlug)
    .put("anime_slug", animeSlug)
    .put("anime_title", animeTitle)
    .put("episode_title", episodeTitle)
    .put("poster", poster ?: "")
    .put("position_ms", positionMs)
    .put("duration_ms", durationMs)
    .put("updated_at", updatedAt)
    .put("selesai", selesai)

internal fun parseHistoryEntry(o: JSONObject): HistoryEntry = HistoryEntry(
    episodeSlug = o.optString("episode_slug").ifBlank { o.optString("episodeSlug") },
    animeSlug = o.optString("anime_slug").ifBlank { o.optString("animeSlug") },
    animeTitle = o.optString("anime_title").ifBlank { o.optString("animeTitle") },
    episodeTitle = o.optString("episode_title").ifBlank { o.optString("episodeTitle") },
    poster = o.optString("poster").takeIf { it.isNotBlank() },
    positionMs = o.optLong("position_ms").takeIf { it != 0L } ?: o.optLong("positionMs"),
    durationMs = o.optLong("duration_ms").takeIf { it != 0L } ?: o.optLong("durationMs"),
    updatedAt = o.optLong("updated_at").takeIf { it != 0L } ?: o.optLong("updatedAt"),
)

internal fun parseHistoryList(a: JSONArray?): List<HistoryEntry> =
    a?.let { arr -> (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.let(::parseHistoryEntry) } }
        .orEmpty()
        .sortedByDescending { it.updatedAt }

/**
 * Ubah kegagalan jaringan menjadi kalimat yang aman ditampilkan ke pengguna.
 *
 * Pesan bawaan OkHttp berisi alamat lengkap server (mis. `Failed to connect to
 * exroacinloirouierqkj.supabase.co`). Alamat project dan token backend tidak boleh muncul di
 * layar mana pun — termasuk Chat Global, Home, dan notifikasi galat — jadi semua kegagalan
 * koneksi dipetakan ke satu kalimat yang mudah dipahami.
 */
internal fun pesanKoneksiRamah(err: Throwable): String {
    val mentah = err.message.orEmpty()
    val terputus = err is java.net.UnknownHostException ||
        err is java.net.ConnectException ||
        err is java.net.SocketTimeoutException ||
        err is java.net.NoRouteToHostException ||
        err is javax.net.ssl.SSLException ||
        mentah.contains("Unable to resolve host", true) ||
        mentah.contains("Failed to connect", true) ||
        mentah.contains("Connection reset", true) ||
        mentah.contains("Connection refused", true) ||
        mentah.contains("timeout", true) ||
        mentah.contains("timed out", true)
    return if (terputus) {
        "Koneksi internet terputus. Periksa jaringan, lalu coba lagi."
    } else {
        bersihkanPesanTeknis(mentah).ifBlank {
            "Tidak bisa menghubungi server. Periksa koneksi internet."
        }
    }
}

/**
 * Buang alamat server, nama host, dan token dari teks apa pun sebelum ditampilkan.
 *
 * Dipakai untuk pesan galat; bukan untuk data yang memang ditampilkan (mis. URL gambar profil).
 */
internal fun bersihkanPesanTeknis(teks: String): String {
    if (teks.isBlank()) return ""
    var s = teks
    val base = AccountConfig.CLOUD_BASE_URL.trimEnd('/')
    if (base.isNotBlank()) {
        s = s.replace(base, "server Kyora")
        runCatching { java.net.URI(base).host }.getOrNull()
            ?.takeIf { it.isNotBlank() }
            ?.let { s = s.replace(it, "server Kyora") }
    }
    s = s.replace(Regex("""https?://\S*supabase\S*""", RegexOption.IGNORE_CASE), "server Kyora")
    s = s.replace(Regex("""\bsupabase\S*""", RegexOption.IGNORE_CASE), "server Kyora")
    if (AccountConfig.CLOUD_API_TOKEN.isNotBlank()) {
        s = s.replace(AccountConfig.CLOUD_API_TOKEN, "•••")
    }
    if (AccountConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank()) {
        s = s.replace(AccountConfig.GOOGLE_WEB_CLIENT_ID, "•••")
    }
    // Token panjang (JWT / hex) yang mungkin ikut tercetak di pesan galat.
    s = s.replace(Regex("""\b[A-Za-z0-9_-]{24,}\b"""), "•••")
    // Galat teknis (JSON PostgREST, kode SQL, pesan driver) tidak pernah ditampilkan apa adanya.
    // Dulu Edit Profil bisa memperlihatkan `{"code":"42703",..."column users.avatar_changed_at
    // does not exist"}`. Sekarang semuanya dipetakan ke kalimat Indonesia yang ramah.
    return pesanGalatRamah(s).trim()
}

/**
 * Ubah teks galat apa pun menjadi satu kalimat Indonesia yang layak dibaca pengguna.
 *
 * Dipakai [bersihkanPesanTeknis] sehingga SEMUA jalur galat aplikasi (profil, komentar, chat)
 * ikut bersih — bukan hanya satu layar. Pesan aplikasi yang sudah ramah dibiarkan lewat.
 */
internal fun pesanGalatRamah(teks: String): String {
    val s = teks.trim()
    if (s.isEmpty()) return ""
    val teknis = s.startsWith("{") || s.startsWith("[") ||
        Regex("""\b(42703|42P01|42883|23505|23503|23P01|PGRST\d+)\b""").containsMatchIn(s) ||
        Regex(
            """\b(column|relation|syntax error|SQLSTATE|does not exist|violates|constraint)\b""",
            RegexOption.IGNORE_CASE,
        ).containsMatchIn(s)
    if (!teknis) return s
    return when {
        s.contains("42703") || s.contains("42P01") || s.contains("42883") ||
            s.contains("does not exist", true) || s.contains("PGRST202") ->
            "Fitur ini belum siap di server. Coba lagi beberapa saat lagi."
        s.contains("23505") || s.contains("23P01") ->
            "Data ini sudah dipakai. Coba nilai lain."
        s.contains("23503") -> "Data yang dirujuk tidak ditemukan. Muat ulang lalu coba lagi."
        s.contains("57014") -> "Server terlalu sibuk. Coba lagi sebentar lagi."
        else -> "Terjadi kesalahan di server. Coba lagi sebentar lagi."
    }
}

/** Satu balasan untuk komentar milik pengguna (dibaca dari tabel komentar, bukan tabel notifikasi). */
data class BalasanKomentar(
    val id: String,
    val episode: String,
    val isi: String,
    val createdAt: Long,
    val dariId: String,
    val nama: String,
    val avatar: String,
    val peran: String,
    val bingkai: String,
)

data class PremiumPackage(
    val id: String,
    val name: String,
    val price: Int,
    val durationDays: Int,
    val durationLabel: String,
)

/** Bonus Kyrstal membeli Premium menurut lama paket (hari); sama dengan tabel di server. */
fun bonusKyrstalPaket(hari: Int): Int = when {
    hari >= 10800 -> 600_000
    hari >= 7200 -> 400_000
    hari >= 3600 -> 200_000
    hari >= 1800 -> 100_000
    hari >= 360 -> 20_000
    hari >= 180 -> 10_000
    hari >= 120 -> 6_500
    hari >= 60 -> 3_500
    hari >= 30 -> 1_000
    hari >= 7 -> 500
    else -> 0
}

/** Daftar paket bawaan bila server belum mengirim daftar; sama dengan server. */
fun defaultPremiumPackages(): List<PremiumPackage> = listOf(
    PremiumPackage("1w", "1 Minggu", 5000, 7, "7 hari"),
    PremiumPackage("1m", "1 Bulan", 10000, 30, "30 hari"),
    PremiumPackage("2m", "2 Bulan", 16000, 60, "60 hari"),
    PremiumPackage("4m", "4 Bulan", 30000, 120, "120 hari"),
    PremiumPackage("6m", "6 Bulan", 45000, 180, "180 hari"),
    PremiumPackage("1y", "1 Tahun", 65000, 365, "365 hari"),
)

/** QRIS pembayaran yang sedang dipakai (diatur Developer Utama di Panel Transaksi). */
data class QrisSetting(
    val custom: Boolean,
    val payload: String,
    val merchant: String,
    val city: String,
)

data class PremiumPendingRequest(
    val id: String,
    val packageId: String,
    val packageName: String,
    val amount: Int,
    val durationDays: Int,
    val proofUrl: String,
    val status: String,
    val createdAt: Long,
)

data class PremiumRejectedInfo(
    val id: String,
    val packageName: String,
    val amount: Int,
    val rejectionReason: String,
    val decidedAt: Long,
)

data class PremiumInfo(
    val price: Int,
    val days: Int,
    val packages: List<PremiumPackage> = defaultPremiumPackages(),
    val qris: String,
    val active: Boolean,
    val until: Long,
    val startedAt: Long = 0L,
    val packageName: String = "",
    val pending: Boolean,
    val pendingAt: Long = 0L,
    val pendingRequest: PremiumPendingRequest? = null,
    val lastRejected: PremiumRejectedInfo? = null,
    val history: List<PremiumHistoryItem> = emptyList(),
)

data class PremiumHistoryItem(
    val id: String,
    val packageName: String,
    val amount: Int,
    val status: String,
    val rejectionReason: String,
    val createdAt: Long,
    val decidedAt: Long,
)

data class PremiumCheckout(
    val checkoutId: String,
    val packageId: String,
    val packageName: String,
    val durationDays: Int,
    val durationLabel: String,
    val amount: Int,
    val qris: String,
    /** Batas bayar (ms epoch). */
    val expiresAt: Long = 0L,
)

data class PremiumRequest(
    val id: String,
    val userId: String,
    val name: String,
    val username: String = "",
    val publicId: String,
    val avatarUrl: String?,
    val proofUrl: String,
    val note: String,
    val packageId: String = "1m",
    val packageName: String = "1 Bulan",
    val durationDays: Int = 30,
    val status: String = "pending",
    val rejectionReason: String = "",
    val amount: Int,
    val createdAt: Long,
    val decidedAt: Long = 0L,
    val premiumUntil: Long,
)

data class PremiumSubscriber(
    val userId: String,
    val name: String,
    val username: String,
    val publicId: String,
    val avatarUrl: String?,
    val packageName: String,
    val startedAt: Long,
    val until: Long,
    val remainingDays: Int,
    val active: Boolean,
)
