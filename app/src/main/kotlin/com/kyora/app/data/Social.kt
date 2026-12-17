package com.kyora.app.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * Peran pengguna di Kyora.
 *
 * Aturan produknya sederhana dan sengaja tegas:
 *  - **[ADMIN]** mendapat **centang biru** (`verified`) di samping namanya.
 *  - **[MEMBER]** member biasa: **tidak ada centang biru sama sekali** — bukan centang abu,
 *    bukan centang kosong. Hanya nama biasa.
 *
 * Peran ditentukan dari email Google yang login. Daftar email admin ada di
 * [AccountConfig.ADMIN_EMAILS]; sisi server (server Kyora) juga menyimpannya di kolom `role`
 * supaya penandaan tetap benar walau email diperiksa dari klien.
 */
enum class UserRole(val wire: String) {
    ADMIN("admin"),
    MEMBER("member");

    companion object {
        fun fromWire(value: String?): UserRole =
            entries.firstOrNull { it.wire.equals(value, ignoreCase = true) } ?: MEMBER

        /** Admin ditentukan oleh email, bukan oleh input pengguna. */
        fun fromEmail(email: String?): UserRole =
            if (email != null && AccountConfig.ADMIN_EMAILS.any { it.equals(email.trim(), true) }) {
                ADMIN
            } else {
                MEMBER
            }

        /** Role akhir: server boleh menaikkan, tapi tidak boleh menurunkan admin yang sah. */
        fun resolve(email: String?, serverRole: String?): UserRole {
            val byEmail = fromEmail(email)
            if (byEmail == ADMIN) return ADMIN
            return fromWire(serverRole)
        }
    }
}

/** Jenis relasi yang bisa diminta di fitur Afinitas. */
enum class AffinityKind(val wire: String, val label: String, val limit: Int) {
    PARTNER("partner", "Pasangan", 1),
    FRIEND("friend", "Sahabat", 5),
    SIBLING("sibling", "Saudara", 5),
    TRUSTED("trusted", "Orang kepercayaan", 5);

    companion object {
        fun fromWire(value: String) = entries.firstOrNull { it.wire == value } ?: FRIEND
    }
}

/** Hubungan aktif atau permintaan satu pengguna dengan orang lain. */
data class AffinityEntry(
    val id: String,
    val userId: String,
    val publicId: String = "",
    val name: String,
    val avatarUrl: String? = null,
    val role: UserRole = UserRole.MEMBER,
    val tag: String = "",
    val isDeveloper: Boolean = false,
    val avatarFrame: String = "",
    val kind: AffinityKind = AffinityKind.FRIEND,
    val status: String,
    val fromMe: Boolean,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
)

/** Snapshot Afinitas milik akun yang sedang masuk. */
data class AffinityState(
    val publicEnabled: Boolean = true,
    val requestsEnabled: Boolean = true,
    val incoming: List<AffinityEntry> = emptyList(),
    val outgoing: List<AffinityEntry> = emptyList(),
    val active: List<AffinityEntry> = emptyList(),
)

/** Tampilan relasi pada profil publik dan status relasi pemilik yang sedang melihatnya. */
data class AffinityProfile(
    val visible: Boolean = false,
    val relationships: List<AffinityEntry> = emptyList(),
    val pair: AffinityEntry? = null,
    val canRequest: Boolean = false,
    val requestEnabled: Boolean = true,
    val isFriend: Boolean = false,
)

/** Pertemanan aktif atau permintaan teman dari/ke akun yang sedang masuk. */
data class FriendEntry(
    val id: String,
    val userId: String,
    val publicId: String = "",
    val name: String,
    val avatarUrl: String? = null,
    val role: UserRole = UserRole.MEMBER,
    val tag: String = "",
    val isDeveloper: Boolean = false,
    val avatarFrame: String = "",
    val status: String,
    val fromMe: Boolean,
    val createdAt: Long = 0L,
)

data class FriendState(
    val incoming: List<FriendEntry> = emptyList(),
    val outgoing: List<FriendEntry> = emptyList(),
    val friends: List<FriendEntry> = emptyList(),
)

data class FriendProfile(
    val pair: FriendEntry? = null,
    val canRequest: Boolean = false,
    val isFriend: Boolean = false,
)

/** Profil pengguna Kyora — cerminan baris tabel `users` di server. */
data class KyoraUser(
    /** Google `sub` — id stabil, dipakai sebagai PRIMARY KEY. */
    val id: String,
    val email: String,
    val name: String,
    val avatarUrl: String? = null,
    /** Foto asli dari akun Google — dipakai tombol "hapus foto profil". */
    val googleAvatar: String? = null,
    val username: String? = null,
    val role: UserRole = UserRole.MEMBER,
    val createdAt: Long = 0L,
    /** Epoch ms kapan nama boleh diubah lagi (dihitung server: sekali per jam). */
    val nameChangeAvailableAt: Long = 0L,
    /** Masa aktif Premium (epoch ms). 0 = tidak premium. */
    val premiumUntil: Long = 0L,
    /** Label tampilan dari Developer, mis. "Moderator". */
    val tag: String = "",
    /** Boleh membuka panel Developer. */
    val isDeveloper: Boolean = false,
    /**
     * Gaya pita tag DEVELOPER yang dipilih pemilik asli (mis. `"violet"`). Kosong = gaya bawaan.
     * Hanya pemilik asli yang bisa mengubahnya, tetapi nilainya tampil untuk semua orang.
     */
    val devTagStyle: String = "",
    /** Gaya pita tag ADMIN (label admin) — diatur pemilik asli lewat panel. */
    val adminTagStyle: String = "",
    /** Gaya badge PREMIUM terpisah (Developer/admin yang juga Premium). Kosong = bawaan. */
    val premiumTagStyle: String = "",
    /** Bingkai foto profil (khusus Developer & admin), mis. `"ring.aurora"`. */
    val avatarFrame: String = "",
    /**
     * Peringkat **Leaderboard Level** (1..3, 0 = bukan top 3). Dihitung server, jadi bingkai
     * & tag peringkat otomatis berganti mengikuti posisi terbaru di papan.
     */
    val levelRank: Int = 0,
    /** Peringkat **Leaderboard Donatur** (1..3, 0 = bukan top 3). */
    val donorRank: Int = 0,
    /** Peringkat Leaderboard Giveaway (1..3, 0 = bukan top 3). */
    val giveawayRank: Int = 0,
    /** Foto latar kartu profil (semua pengguna). Kosong = gradien tema bawaan. */
    val backgroundUrl: String = "",
    /** Tampilkan latar dengan efek blur. */
    val backgroundBlur: Boolean = false,
    /** Jenis background: `image`, `gif`, atau `video`. */
    val backgroundType: String = "image",
    /** Zoom tampilan background (1..3). */
    val backgroundScale: Float = 1f,
    /** Geser tampilan (-0.5..0.5), dipakai GIF/MP4 yang tidak dipotong. */
    val backgroundShiftX: Float = 0f,
    val backgroundShiftY: Float = 0f,
    /**
     * **ID publik** — angka 1–9 digit yang ditampilkan ke pengguna lain.
     *
     * Berbeda dari [id] (subjek Google yang panjang dan teknis): ID ini yang dipakai orang
     * untuk mencari akun, menyebut pemilik di obrolan, atau membagikan profil. Dibuat dan
     * dijaga unik oleh server. Kosong hanya bila server belum sempat membuatnya.
     */
    val publicId: String = "",
) {
    /** Sisa jeda ganti nama dalam milidetik; `0` berarti sudah boleh diubah. */
    fun renameCooldownLeft(now: Long = System.currentTimeMillis()): Long =
        (nameChangeAvailableAt - now).coerceAtLeast(0L)

    /** Nama yang ditampilkan; username kustom menang atas nama Google. */
    val displayName: String
        get() = username?.takeIf { it.isNotBlank() } ?: name.ifBlank { email.substringBefore('@') }
}

/** Penulis sebuah komentar — salinan ringkas profil supaya komentar bisa dirender sendiri. */
data class CommentAuthor(
    val id: String,
    val name: String,
    val avatarUrl: String? = null,
    val role: UserRole = UserRole.MEMBER,
    /** Username kustom, kalau pengirim mengisinya. */
    val username: String = "",
    /** ID publik singkat — ditampilkan di samping nama supaya orang mudah dikenali. */
    val publicId: String = "",
    /** Label dari Developer, mis. "Moderator". */
    val tag: String = "",
    /** Boleh membuka panel Developer (pengaturan pemilik). */
    val isDeveloper: Boolean = false,
    /** `true` hanya untuk pemilik asli (gxyenndev@gmail.com). */
    val isOwner: Boolean = false,
    /** Gaya pita tag DEVELOPER milik penulis ini. */
    val devTagStyle: String = "",
    /** Gaya pita tag ADMIN milik penulis ini (diatur pemilik di panel). */
    val adminTagStyle: String = "",
    /** Bingkai foto profil (khusus Developer & admin). */
    val avatarFrame: String = "",
    /** Peringkat Leaderboard Level (1..3, 0 = bukan top 3). */
    val levelRank: Int = 0,
    /** Peringkat Leaderboard Donatur (1..3, 0 = bukan top 3). */
    val donorRank: Int = 0,
    /** Peringkat Leaderboard Giveaway (1..3, 0 = bukan top 3). */
    val giveawayRank: Int = 0,
    /** [TAG] clan penulis (kosong bila belum punya clan). */
    val clanTag: String = "",
) {
    /** Nama tampilan: username menang atas nama Google. */
    val displayName: String get() = username.takeIf { it.isNotBlank() } ?: name.ifBlank { "Pengguna" }

    /** Nama untuk ruang publik (komentar, chat global): `[TAG] nama` bila punya clan. */
    val namaDenganClan: String get() = displayName
}

/**
 * Satu komentar di sebuah episode.
 *
 * `parentId` menunjuk ke komentar yang **benar-benar dibalas** — bisa komentar utama, bisa juga
 * sebuah balasan. Dengan begitu percakapan bisa bercabang seperti balasan sungguhan, dan UI
 * menggambar garis penghubung dari induk masing-masing (bukan semuanya dari akar utas).
 *
 * `replies` berisi anak langsung komentar ini; isinya disusun server.
 */
data class Comment(
    val id: String,
    val episodeSlug: String,
    val animeSlug: String? = null,
    val parentId: String? = null,
    val body: String,
    val createdAt: Long,
    val updatedAt: Long? = null,
    val author: CommentAuthor,
    val replies: List<Comment> = emptyList(),
    /**
     * Komentar Developer yang disematkan di atas kolom komentar semua episode.
     *
     * Ini **komentar nyata** milik pemilik (bukan kartu terpisah/popup), jadi bisa dibalas,
     * memakai profil asli Developer, dan ikut aturan yang sama dengan komentar lain.
     */
    val pinned: Boolean = false,
    /** Jumlah suka dan apakah penonton yang sedang masuk sudah menyukainya. */
    val likes: Int = 0,
    val liked: Boolean = false,
) {
    val isReply: Boolean get() = parentId != null
    val isEdited: Boolean get() = updatedAt != null && updatedAt != createdAt
    val isAdmin: Boolean get() = author.role == UserRole.ADMIN
}

/* --------------------------------------------------------------------------------------------
 * Serialisasi — JSON ringkas yang sama dipakai untuk REST (server Kyora lewat backend) dan
 * cache lokal, jadi kedua jalur tidak pernah berbeda bentuk.
 * ------------------------------------------------------------------------------------------ */

internal fun KyoraUser.toJson(): JSONObject = JSONObject()
    .put("id", id)
    .put("email", email)
    .put("name", name)
    .put("avatar_url", avatarUrl ?: "")
    // Semua field identitas ikut disimpan. Dulu `tag`, `is_developer`, dan `avatar_frame`
    // TIDAK ditulis di sini, sehingga salinan lokal kehilangan status Developer setiap kali
    // disimpan \u2014 akibatnya panel Developer menolak Developer asli setelah aplikasi dibuka ulang.
    .put("google_avatar", googleAvatar ?: "")
    .put("premium_until", premiumUntil)
    .put("username", username ?: "")
    .put("role", role.wire)
    .put("created_at", createdAt)
    .put("name_change_available_at", nameChangeAvailableAt)
    .put("tag", tag)
    .put("is_developer", isDeveloper)
    .put("dev_tag_style", devTagStyle)
    .put("admin_tag_style", adminTagStyle)
    .put("premium_tag_style", premiumTagStyle)
    .put("avatar_frame", avatarFrame)
    .put("leader_level_rank", levelRank)
    .put("leader_donor_rank", donorRank)
    .put("leader_giveaway_rank", giveawayRank)
    // Background ikut disimpan ke cache lokal supaya banner tetap ada saat aplikasi dibuka ulang.
    // Saat mengirim profil ke server, `upsertProfile` membuang kolom ini (lihat KyoraCloud)
    // agar login ulang tidak menghapus background.
    .put("background_url", backgroundUrl)
    .put("background_blur", backgroundBlur)
    .put("background_type", backgroundType)
    .put("background_scale", backgroundScale)
    .put("background_shift_x", backgroundShiftX)
    .put("background_shift_y", backgroundShiftY)
    .put("public_id", publicId)

internal fun parseUser(o: JSONObject): KyoraUser {
    val email = o.optString("email")
    return KyoraUser(
        id = o.optString("id"),
        email = email,
        name = o.optString("name"),
        avatarUrl = o.optString("avatar_url").takeIf { it.isNotBlank() },
        googleAvatar = o.optString("google_avatar").takeIf { it.isNotBlank() },
        username = o.optString("username").takeIf { it.isNotBlank() },
        role = UserRole.resolve(email, o.optString("role")),
        createdAt = o.optLong("created_at"),
        nameChangeAvailableAt = o.optLong("name_change_available_at", 0L),
        premiumUntil = o.optLong("premium_until", 0L),
        tag = o.optString("tag"),
        isDeveloper = o.optBoolean("is_developer", false),
        devTagStyle = o.optString("dev_tag_style"),
        adminTagStyle = o.optString("admin_tag_style"),
        premiumTagStyle = o.optString("premium_tag_style"),
        avatarFrame = o.optString("avatar_frame"),
        levelRank = o.optInt("leader_level_rank", 0),
        donorRank = o.optInt("leader_donor_rank", 0),
        giveawayRank = o.optInt("leader_giveaway_rank", 0),
        backgroundUrl = o.optString("background_url"),
        backgroundBlur = o.optBoolean("background_blur", false),
        backgroundType = o.optString("background_type").ifBlank { "image" },
        backgroundScale = o.optDouble("background_scale", 1.0).toFloat().coerceIn(1f, 3f),
        backgroundShiftX = o.optDouble("background_shift_x", 0.0).toFloat().coerceIn(-0.5f, 0.5f),
        backgroundShiftY = o.optDouble("background_shift_y", 0.0).toFloat().coerceIn(-0.5f, 0.5f),
        publicId = o.optString("public_id").takeIf { it.isNotBlank() }.orEmpty(),
    )
}

internal fun CommentAuthor.toJson(): JSONObject = JSONObject()
    .put("id", id)
    .put("name", name)
    .put("avatar_url", avatarUrl ?: "")
    .put("role", role.wire)
    .put("username", username)
    .put("public_id", publicId)
    .put("tag", tag)
    .put("is_developer", isDeveloper)
    .put("is_owner", isOwner)
    .put("dev_tag_style", devTagStyle)
    .put("admin_tag_style", adminTagStyle)
    .put("avatar_frame", avatarFrame)
    .put("leader_level_rank", levelRank)
    .put("leader_donor_rank", donorRank)
    .put("leader_giveaway_rank", giveawayRank)

internal fun parseAuthor(o: JSONObject?): CommentAuthor {
    if (o == null) return CommentAuthor(id = "", name = "Pengguna")
    if (o.has("online")) Kehadiran.catat(o.optString("id"), o.optBoolean("online", false))
    if (o.has("avatar_frame") && o.has("dev_tag_style")) {
        val lama = ProfilLencana[o.optString("id")]
        ProfilLencana.catat(
            o.optString("id"),
            ProfilLencana.Info(
                developer = o.optBoolean("is_developer", false) || o.optBoolean("is_owner", false),
                role = UserRole.fromWire(o.optString("role")),
                tag = o.optString("tag"),
                devTagStyle = o.optString("dev_tag_style"),
                adminTagStyle = o.optString("admin_tag_style"),
                bingkai = o.optString("avatar_frame"),
                // Sumber lama belum mengirim peringkat: pertahankan nilai yang sudah dicatat
                // supaya bingkai/tag peringkat tidak lepas hanya karena payload tidak lengkap.
                levelRank = if (o.has("leader_level_rank")) o.optInt("leader_level_rank", 0)
                else lama?.levelRank ?: 0,
                donorRank = if (o.has("leader_donor_rank")) o.optInt("leader_donor_rank", 0)
                else lama?.donorRank ?: 0,
                giveawayRank = if (o.has("leader_giveaway_rank")) o.optInt("leader_giveaway_rank", 0)
                else lama?.giveawayRank ?: 0,
                premium = if (o.has("premium_aktif")) o.optBoolean("premium_aktif") else lama?.premium,
                premiumStyle = if (o.has("premium_tag_style")) o.optString("premium_tag_style") else lama?.premiumStyle,
            ),
            lengkapDeveloper = o.has("is_developer"),
        )
    }
    return CommentAuthor(
        id = o.optString("id"),
        name = o.optString("name").ifBlank { "Pengguna" },
        avatarUrl = o.optString("avatar_url").takeIf { it.isNotBlank() },
        role = UserRole.fromWire(o.optString("role")),
        username = o.optString("username"),
        publicId = o.optString("public_id"),
        tag = o.optString("tag"),
        isDeveloper = o.optBoolean("is_developer", false),
        avatarFrame = o.optString("avatar_frame"),
        isOwner = o.optBoolean("is_owner", false),
        devTagStyle = o.optString("dev_tag_style"),
        adminTagStyle = o.optString("admin_tag_style"),
        levelRank = o.optInt("leader_level_rank", 0),
        donorRank = o.optInt("leader_donor_rank", 0),
        giveawayRank = o.optInt("leader_giveaway_rank", 0),
        clanTag = o.optString("clan_tag"),
    ).also { penulis ->
        LencanaClanStore.catat(
            penulis.id,
            if (penulis.clanTag.isBlank()) null else LencanaClan(
                tag = penulis.clanTag,
                tier = o.optString("clan_tier"),
                warnaHex = o.optString("clan_color"),
                emblem = o.optString("clan_emblem"),
            ),
        )
    }
}

internal fun parseComment(o: JSONObject): Comment {
    val replies = o.optJSONArray("replies")?.let { arr ->
        (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.let(::parseComment) }
    }.orEmpty()
    return Comment(
        id = o.optString("id").ifBlank { o.optString("comment_id") },
        episodeSlug = o.optString("episode_slug"),
        animeSlug = o.optString("anime_slug").takeIf { it.isNotBlank() },
        parentId = o.optString("parent_id").takeIf { it.isNotBlank() },
        body = o.optString("body"),
        createdAt = o.optLong("created_at"),
        updatedAt = o.optLong("updated_at").takeIf { it > 0L },
        author = parseAuthor(o.optJSONObject("author")),
        replies = replies,
        pinned = o.optBoolean("pinned", false),
        likes = o.optInt("likes", 0),
        liked = o.optBoolean("liked", false),
    )
}

internal fun parseCommentList(a: JSONArray?): List<Comment> =
    a?.let { arr -> (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.let(::parseComment) } }
        .orEmpty()

/**
 * Konfigurasi akun: admin, kredensial Google, dan alamat backend.
 *
 * ─────────────────────────────────────────────────────────────────────────────────────────────
 *  SEMUA NILAI DI SINI DIISI MANUAL. Aplikasi tetap berjalan (mode lokal) kalau dikosongkan,
 *  jadi kamu bisa isi bertahap. Panduan langkah demi langkah ada di `README.md`.
 * ─────────────────────────────────────────────────────────────────────────────────────────────
 */
object AccountConfig {

    /**
     * Email yang otomatis mendapat **centang biru admin**.
     *
     * Pemeriksaan ini hanya untuk tampilan; sumber kebenarannya tetap kolom `role` di tabel
     * `users` server Kyora yang di-set oleh backend (lihat `backend/schema.sql`).
     */
    val ADMIN_EMAILS: Set<String> = setOf(
        "gxyenndev@gmail.com",
    )

    /**
     * Email **pemilik** aplikasi.
     *
     * Hanya email ini yang boleh mengangkat/mencabut admin, mengubah popup, mode perawatan,
     * dan tautan sosial. Panel Pengaturan Sosial juga hanya terbuka untuk email ini.
     *
     * Admin yang diangkat pemilik tetap memakai centang biru, tetapi **tidak** mendapat
     * wewenang tersebut — dan di aplikasi mereka tidak melihat panel pemilik sama sekali.
     */
    val OWNER_EMAILS: Set<String> = setOf(
        "gxyenndev@gmail.com",
    )

    /** Pemilik selalu kebal mode perawatan, supaya tidak bisa mengunci dirinya sendiri. */
    fun isOwner(email: String?): Boolean =
        email != null && OWNER_EMAILS.any { it.equals(email.trim(), ignoreCase = true) }

    /**
     * OAuth Client ID tipe **Web application** dari Google Cloud Console.
     *
     * Dipakai `GetGoogleIdOption.setServerClientId(...)` di Google Account Picker.
     * Client ID ini bukan rahasia — memang selalu terlihat di klien — jadi aman di-commit.
     * Yang harus dijaga kerahasiaannya adalah Client **Secret**, dan itu tidak dipakai di sini.
     *
     * Client ID tipe **Android** (package `com.kyora.app` + SHA-1) tetap wajib terdaftar di
     * Google Cloud Console, tapi nilainya tidak ditempel di kode.
     */
    const val GOOGLE_WEB_CLIENT_ID: String =
        "836836326925-q767ho4qqb306mnlhj13kshl0nm1p493.apps.googleusercontent.com"

    /**
     * SHA-1 sertifikat penandatangan (untuk rujukan; didaftarkan di Google Cloud Console,
     * bukan dipakai aplikasi).
     *
     *   debug   : (lihat `./gradlew signingReport`)
     *   release : 5F:AE:20:C7:0E:72:DD:51:C9:F2:C1:84:36:79:83:59:8C:4C:50:07
     */
    const val RELEASE_SHA1: String = "5F:AE:20:C7:0E:72:DD:51:C9:F2:C1:84:36:79:83:59:8C:4C:50:07"

    /**
     * Alamat backend Kyora — Edge Function di project server Kyora sendiri.
     *
     * Sudah diisi, jadi **tidak perlu build ulang** setelah fungsi di-deploy. Ini memang alamat
     * server, bukan kredensial: tidak ada password/kunci apa pun di sini.
     *
     * Kalau fungsi belum di-deploy, katalog tetap jalan (dipanggil langsung, lihat
     * [ApiConfig]) dan hanya komentar serta sinkronisasi akun yang belum aktif.
     */
    const val CLOUD_BASE_URL: String = com.kyora.app.BuildConfig.KYORA_BACKEND_URL

    /**
     * Token bersama APK ↔ backend, dikirim sebagai header `x-kyora-token`.
     * Nilainya harus sama dengan secret `KYORA_API_TOKEN` di server.
     *
     * Ini **bukan** token akun dan **bukan** token Google. Gunanya hanya menyaring permintaan
     * yang datang dari luar aplikasi; identitas pengguna tetap dibuktikan dengan ID token Google
     * (lihat `CLOUD_ID_TOKEN_HEADER` dan `GoogleAuth`).
     */
    const val CLOUD_API_TOKEN: String = "31049f25a59b07b28988ab8e191a3265b550acf9c99b26bec8cdd50f348b7b13"

    /** Nama header tempat aplikasi mengirim ID token Google (JWT) ke backend. */
    const val CLOUD_ID_TOKEN_HEADER: String = "x-google-id-token"

    /** Selama token Google belum kadaluarsa, token itu dipakai ulang (tidak minta ulang). */
    const val GOOGLE_TOKEN_TTL_MS: Long = 45L * 60L * 1000L
}
