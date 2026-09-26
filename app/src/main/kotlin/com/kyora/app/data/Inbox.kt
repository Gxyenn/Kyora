package com.kyora.app.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * Satu pesan di **kotak masuk**: bisa pemberitahuan balasan komentar, atau pesan chat dari pemilik.
 *
 * Ditampilkan di panel notifikasi yang sama supaya pengguna hanya punya satu tempat untuk melihat
 * "ada apa dengan akunku" — bukan dua ikon berbeda untuk hal yang serupa.
 */
data class InboxItem(
    val id: String,
    /** `reply` (komentar dibalas) atau `chat` (percakapan pribadi dengan pemilik). */
    val kind: String,
    val title: String,
    val body: String,
    /** Id komentar untuk `reply`, atau id pengirim untuk `chat`. */
    val refId: String,
    /** Slug episode — dipakai untuk membuka halaman yang tepat saat notifikasi diketuk. */
    val refSlug: String,
    val fromId: String,
    val fromName: String,
    val fromAvatar: String?,
    val isRead: Boolean,
    val createdAt: Long,
    /** Id pesan yang dibalas (kosong bila bukan balasan). */
    val replyId: String = "",
    /** Cuplikan pesan yang dibalas, ditampilkan sebagai kutipan di atas isi pesan. */
    val replyPreview: String = "",
    /** Peran pengirim saat pesan dibuat — dipakai untuk centang biru di percakapan. */
    val fromRole: String = "",
    /** Email & label pengirim, supaya header percakapan bisa menampilkan info yang benar. */
    val fromEmail: String = "",
    val fromTag: String = "",
) {
    val isReply: Boolean get() = kind == "reply"
    val isReplying: Boolean get() = replyId.isNotBlank()

    /**
     * Semua gambar dalam pesan ini.
     *
     * Satu pesan bisa memuat **lebih dari satu** gambar (dipisah `|` pada baris pertama), jadi
     * mengirim dua foto tidak lagi menghasilkan dua pesan terpisah. Pesan lama yang memakai
     * penanda satu-gambar ([ImageMark]) tetap terbaca.
     */
    val images: List<String>
        get() {
            val t = body.trim()
            return when {
                t.startsWith(ImagesMark) -> t.lineSequence().first()
                    .removePrefix(ImagesMark)
                    .split("|")
                    .map { it.trim() }
                    .filter { it.startsWith("http") }
                t.startsWith(ImageMark) ->
                    listOfNotNull(t.removePrefix(ImageMark).trim().takeIf { it.isNotBlank() })
                ImageUpload.isImageUrl(t) -> listOf(t)
                else -> emptyList()
            }
        }

    /** Keterangan teks yang menempel pada gambar — satu pesan, bukan pesan terpisah. */
    val caption: String
        get() {
            val t = body.trim()
            if (t.startsWith(ImagesMark)) {
                return t.lineSequence().drop(1).joinToString("\n").trim()
            }
            return if (images.isEmpty()) t else ""
        }

    /** Gambar pertama, untuk pemakaian ringkas (mis. pratinjau di daftar). */
    val imageUrl: String? get() = images.firstOrNull()

    /** Isi yang ditampilkan sebagai teks — URL gambar **tidak pernah** ditampilkan. */
    val displayText: String get() = caption

    companion object {
        /** Penanda pesan gambar (satu gambar). URL-nya tidak pernah tampil ke pengguna. */
        const val ImageMark = "#img "

        /** Penanda pesan banyak gambar + keterangan opsional di baris berikutnya. */
        const val ImagesMark = "#imgs "
    }
    val isChat: Boolean get() = kind == "chat"

    /** Agar `remember(item)` dan perbandingan daftar bekerja tanpa kejutan. */
    val stableKey: String get() = "$id-$isRead"
}

/** Isi kotak masuk: daftar pesan + jumlah yang belum dibaca. */
data class InboxState(
    val items: List<InboxItem> = emptyList(),
    val unread: Int = 0,
) {
    val replies: List<InboxItem> get() = items.filter { it.isReply }
    val chats: List<InboxItem> get() = items.filter { it.isChat }

    /** Hanya chat, satu baris per lawan bicara — pesan terbaru yang menang. */
    val chatPartners: List<InboxItem>
        get() = chats
            .groupBy { it.fromId }
            .mapNotNull { (_, list) -> list.maxByOrNull { it.createdAt } }
            .sortedByDescending { it.createdAt }
}

/** Satu percakapan (khusus pemilik): ringkasan lawan bicara + pesan terakhir. */
data class ChatPartner(
    val id: String,
    val name: String,
    val avatarUrl: String?,
    val last: String,
    val lastAt: Long,
    val unread: Int,
    /** Email, peran, dan label lawan bicara — supaya daftar tidak menampilkan "Pengguna". */
    val email: String = "",
    val role: UserRole = UserRole.MEMBER,
    val tag: String = "",
    /** Username kustom, kalau pengguna mengisinya. */
    val username: String = "",
) {
    /** Nama tampilan: username menang atas nama Google, seperti di seluruh aplikasi. */
    val displayName: String get() = username.takeIf { it.isNotBlank() } ?: name.ifBlank { "Pengguna" }
    val isAdmin: Boolean get() = role == UserRole.ADMIN
}

internal fun parseInboxItem(o: JSONObject): InboxItem = InboxItem(
    id = o.optString("id"),
    kind = o.optString("kind").ifBlank { "system" },
    title = o.optString("title"),
    body = o.optString("body"),
    refId = o.optString("ref_id"),
    refSlug = o.optString("ref_slug"),
    fromId = o.optString("from_id"),
    fromName = o.optString("from_name").ifBlank { "Pengguna" },
    fromAvatar = o.optString("from_avatar").takeIf { it.isNotBlank() },
    isRead = o.optBoolean("is_read", false),
    createdAt = o.optLong("created_at", 0L),
    replyId = o.optString("reply_id"),
    replyPreview = o.optString("reply_preview"),
    fromRole = o.optString("from_role"),
    fromEmail = o.optString("from_email"),
    fromTag = o.optString("from_tag"),
)

internal fun parseInbox(o: JSONObject?): InboxState {
    val data = o?.optJSONObject("data") ?: return InboxState()
    return InboxState(
        items = parseInboxList(data.optJSONArray("items")),
        unread = data.optInt("unread", 0),
    )
}

internal fun parseInboxList(a: JSONArray?): List<InboxItem> =
    a?.let { arr -> (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.let(::parseInboxItem) } }
        .orEmpty()
        .sortedByDescending { it.createdAt }

internal fun parseChatPartners(a: JSONArray?): List<ChatPartner> =
    a?.let { arr ->
        (0 until arr.length()).mapNotNull { i ->
            arr.optJSONObject(i)?.let { o ->
                ChatPartner(
                    id = o.optString("id"),
                    name = o.optString("name").ifBlank { "Pengguna" },
                    avatarUrl = o.optString("avatar_url").takeIf { it.isNotBlank() },
                    last = o.optString("last"),
                    lastAt = o.optLong("last_at", 0L),
                    unread = o.optInt("unread", 0),
                    email = o.optString("email"),
                    role = UserRole.fromWire(o.optString("role")),
                    tag = o.optString("tag"),
                    username = o.optString("username"),
                )
            }
        }
    }.orEmpty()

/**
 * Saringan kata kasar **di sisi aplikasi**.
 *
 * Ini hanya untuk memberi tanggapan cepat (pengguna langsung tahu sebelum menekan kirim). Yang
 * benar-benar menjaga adalah pemeriksaan yang sama di server — klien selalu bisa dilewati.
 */
object KataKasar {

    private val daftar = listOf(
        "anjing", "anjg", "anjir", "anjay", "ajg", "bangsat", "bgst", "bajingan", "kontol", "kntl",
        "memek", "mmk", "ngentot", "ngentd", "entot", "pepek", "titit", "pukimak", "kimak", "jancok",
        "jancuk", "kampret", "keparat", "goblok", "gblk", "tolol", "idiot", "bego", "dungu", "sialan",
        "monyet", "babi", "taik", "brengsek", "setan",
        "fuck", "fck", "fuk", "shit", "bitch", "bastard", "asshole", "dickhead", "motherfucker",
        "pussy", "cunt", "whore", "slut", "nigger",
    )

    private val daftarPendek = listOf("asu", "tai", "cok", "anj", "telk", "sex")

    /** Sama seperti di server: pemisah dibuang, huruf kecil, huruf berulang dipadatkan. */
    private fun padatkan(s: String): String =
        s.lowercase().replace(Regex("[^a-z0-9]"), "").replace(Regex("(.)\\1{2,}"), "$1")

    /** Benar bila teks memuat kata yang tidak diizinkan. */
    fun terdeteksi(text: String): Boolean {
        val padat = padatkan(text)
        if (daftar.any { padat.contains(it) }) return true
        val kata = text.lowercase().split(Regex("[^a-z0-9]+")).filter { it.isNotBlank() }
        return daftarPendek.any { kata.contains(it) }
    }
}

/**
 * Nomor episode dari sebuah slug.
 *
 * Slug episode berbentuk `5039__judul-anime__episode-2`, jadi angka yang dipakai adalah **angka
 * terakhir** — bukan id anime di depan. Dipakai untuk memutuskan episode mana yang mewakili satu
 * anime di daftar riwayat, dan untuk menandai episode yang sudah ditonton.
 */
internal fun episodeNumberFrom(slug: String): Int =
    Regex("(\\d+)(?!.*\\d)").find(slug)?.groupValues?.get(1)?.toIntOrNull() ?: -1

/**
 * Informasi pemblokiran (ban) untuk satu akun.
 *
 * `untilMs = 0` berarti permanen. [reason] wajib diisi Developer — itulah yang ditampilkan pada
 * popup pemblokiran sehingga pengguna tahu sebabnya, bukan sekadar "kamu diblokir".
 */
data class BanInfo(
    val banned: Boolean = false,
    val reason: String = "",
    val untilMs: Long = 0L,
    val bannedBy: String = "",
) {
    /** Sisa waktu dalam ms, atau `null` bila permanen / sudah lewat. */
    fun remainingMs(now: Long = System.currentTimeMillis()): Long? =
        if (untilMs > 0 && untilMs > now) untilMs - now else null

    val permanent: Boolean get() = untilMs == 0L
}

internal fun parseBanInfo(o: JSONObject?): BanInfo {
    if (o == null) return BanInfo()
    return BanInfo(
        banned = o.optBoolean("banned", false),
        reason = o.optString("reason"),
        untilMs = o.optLong("until_ms", 0L),
        bannedBy = o.optString("banned_by"),
    )
}

/** Satu baris daftar pemblokiran untuk Developer. */
data class BanEntry(
    val userId: String,
    val email: String,
    val name: String,
    val reason: String,
    val untilMs: Long,
    val bannedBy: String,
    val createdAt: Long,
    val active: Boolean,
) {
    val permanent: Boolean get() = untilMs == 0L
}

internal fun parseBanList(a: JSONArray?): List<BanEntry> =
    a?.let { arr ->
        (0 until arr.length()).mapNotNull { i ->
            arr.optJSONObject(i)?.let { o ->
                BanEntry(
                    userId = o.optString("user_id"),
                    email = o.optString("email"),
                    name = o.optString("name").ifBlank { o.optString("email").substringBefore('@') },
                    reason = o.optString("reason"),
                    untilMs = o.optLong("until_ms", 0L),
                    bannedBy = o.optString("banned_by"),
                    createdAt = o.optLong("created_at", 0L),
                    active = o.optBoolean("active", true),
                )
            }
        }
    }.orEmpty()

/**
 * Teks pesan yang aman ditampilkan di daftar/ringkasan.
 *
 * Pesan bergambar tidak pernah menampilkan URL-nya — cukup ditandai "Foto". Jadi alamat layanan
 * unggah tidak bocor ke antarmuka mana pun, termasuk di daftar percakapan dan notifikasi.
 */
fun censorImageBody(raw: String): String {
    val t = raw.trim()
    return when {
        t.startsWith(InboxItem.ImagesMark) -> {
            val jumlah = t.lineSequence().first().removePrefix(InboxItem.ImagesMark)
                .split("|").count { it.trim().startsWith("http") }
            val ket = t.lineSequence().drop(1).joinToString(" ").trim()
            when {
                jumlah > 1 && ket.isNotBlank() -> "📷 $jumlah Foto · $ket"
                jumlah > 1 -> "📷 $jumlah Foto"
                ket.isNotBlank() -> "📷 Foto · $ket"
                else -> "📷 Foto"
            }
        }
        t.startsWith(InboxItem.ImageMark) -> "📷 Foto"
        else -> raw
    }
}

/**
 * Profil ringkas lawan bicara.
 *
 * Diambil dari server saat percakapan dibuka, supaya header selalu menampilkan nama, foto, dan
 * email yang benar — termasuk ketika percakapan dibuka dari notifikasi (yang hanya membawa id).
 */
data class ChatPeer(
    val id: String,
    val name: String,
    val avatarUrl: String?,
    val email: String = "",
    val role: UserRole = UserRole.MEMBER,
    val tag: String = "",
)

internal fun parseChatPeer(o: JSONObject?): ChatPeer? {
    if (o == null) return null
    val id = o.optString("id")
    if (id.isBlank()) return null
    return ChatPeer(
        id = id,
        name = o.optString("name").ifBlank { "Pengguna" },
        avatarUrl = o.optString("avatar_url").takeIf { it.isNotBlank() },
        email = o.optString("email"),
        role = UserRole.fromWire(o.optString("role")),
        tag = o.optString("tag"),
    )
}

/* ════════════════════════════════════════════════════════════════════════════════════════════
 *  Kyora v2 — model tambahan
 *
 *  Chat antar-pengguna, Chat Global, kartu profil publik, dan jumlah pesan belum dibaca.
 * ════════════════════════════════════════════════════════════════════════════════════════════ */

/**
 * Kartu profil publik satu pengguna.
 *
 * Dipakai saat nama/foto di komentar ditekan: peran, label dari Developer, kapan bergabung,
 * terakhir terlihat, jumlah komentar, dan tombol Chat. Email hanya berisi nilai bila server
 * mengizinkannya (Developer, atau akun sendiri) — selain itu kosong dan barisnya tidak digambar.
 */
data class PublicProfile(
    val id: String,
    val name: String,
    val username: String = "",
    val avatarUrl: String? = null,
    val email: String = "",
    val role: UserRole = UserRole.MEMBER,
    val tag: String = "",
    val isDeveloper: Boolean = false,
    val createdAt: Long = 0L,
    val lastSeenAt: Long = 0L,
    val comments: Int = 0,
) {
    val displayName: String get() = username.takeIf { it.isNotBlank() } ?: name.ifBlank { "Pengguna" }
    val isAdmin: Boolean get() = role == UserRole.ADMIN

    /** Label peran yang ditampilkan di kartu. Developer menang atas admin. */
    val roleLabel: String
        get() = when {
            isDeveloper -> "DEVELOPER"
            isAdmin -> "ADMIN"
            else -> "MEMBER"
        }
}

/** Satu room Chat Global. `kind` menentukan siapa yang boleh menulis. */
data class GlobalRoom(
    val id: String,
    val name: String,
    val description: String = "",
    val slug: String = "",
    /** `room` = bebas; `announcement` = read-only bagi selain Developer. */
    val kind: String = "room",
    val icon: String = "chat",
    val sortOrder: Int = 0,
    /** Jeda minimal antar pesan dari satu orang, dalam detik. */
    val slowSeconds: Int = 3,
    val isActive: Boolean = true,
    val unread: Int = 0,
    val lastBody: String = "",
    val lastAt: Long = 0L,
) {
    val isAnnouncement: Boolean get() = kind == "announcement"
}

/** Satu pesan di sebuah room Chat Global. */
data class GlobalMessage(
    val id: String,
    val roomId: String,
    val userId: String = "",
    val body: String = "",
    /** Pesan yang dimoderasi: barisnya tetap ada, tetapi isinya tidak ditampilkan lagi. */
    val deleted: Boolean = false,
    val replyId: String = "",
    val createdAt: Long = 0L,
    val author: CommentAuthor = CommentAuthor(id = "", name = "Pengguna"),
) {
    /**
     * Gambar dalam pesan ini.
     *
     * Sama seperti chat pribadi: satu pesan bisa memuat lebih dari satu gambar (dipisah `|`),
     * sehingga dua foto tetap satu pesan dan bisa digeser.
     */
    val images: List<String>
        get() {
            val t = body.trim()
            return when {
                t.startsWith(InboxItem.ImagesMark) -> t.lineSequence().first()
                    .removePrefix(InboxItem.ImagesMark)
                    .split("|")
                    .map { it.trim() }
                    .filter { it.startsWith("http") }
                t.startsWith(InboxItem.ImageMark) ->
                    listOfNotNull(t.removePrefix(InboxItem.ImageMark).trim().takeIf { it.isNotBlank() })
                ImageUpload.isImageUrl(t) -> listOf(t)
                else -> emptyList()
            }
        }

    /** Keterangan teks yang menempel pada gambar. Kosong bila tidak ada. */
    val caption: String
        get() {
            val t = body.trim()
            if (t.startsWith(InboxItem.ImagesMark)) {
                return t.lineSequence().drop(1).joinToString("\n").trim()
            }
            return if (images.isEmpty()) t else ""
        }

    /** Agar daftar ikut diperbarui saat status hapusnya berubah. */
    val stableKey: String get() = "$id-$deleted"
}

/** Jumlah belum dibaca, dipisah per jenis — satu panggilan untuk dua badge. */
data class UnreadCounts(
    val comments: Int = 0,
    val dm: Int = 0,
    val global: Int = 0,
) {
    /** Total untuk ikon Chat (percakapan pribadi + chat global). */
    val chat: Int get() = dm + global
    val any: Boolean get() = comments > 0 || chat > 0
}

internal fun parsePublicProfile(o: JSONObject?): PublicProfile? {
    if (o == null) return null
    val id = o.optString("id")
    if (id.isBlank()) return null
    return PublicProfile(
        id = id,
        name = o.optString("name").ifBlank { "Pengguna" },
        username = o.optString("username"),
        avatarUrl = o.optString("avatar_url").takeIf { it.isNotBlank() },
        email = o.optString("email"),
        role = UserRole.fromWire(o.optString("role")),
        tag = o.optString("tag"),
        isDeveloper = o.optBoolean("is_developer", false),
        createdAt = o.optLong("created_at", 0L),
        lastSeenAt = o.optLong("last_seen_at", 0L),
        comments = o.optInt("comments", 0),
    )
}

internal fun parseGlobalRooms(a: JSONArray?): List<GlobalRoom> =
    a?.let { arr ->
        (0 until arr.length()).mapNotNull { i ->
            arr.optJSONObject(i)?.let { o ->
                GlobalRoom(
                    id = o.optString("id"),
                    name = o.optString("name").ifBlank { "Room" },
                    description = o.optString("description"),
                    slug = o.optString("slug"),
                    kind = o.optString("kind").ifBlank { "room" },
                    icon = o.optString("icon").ifBlank { "chat" },
                    sortOrder = o.optInt("sort_order", 0),
                    slowSeconds = o.optInt("slow_seconds", 3),
                    isActive = o.optBoolean("is_active", true),
                    unread = o.optInt("unread", 0),
                    lastBody = o.optString("last_body"),
                    lastAt = o.optLong("last_at", 0L),
                )
            }
        }
    }.orEmpty()

internal fun parseGlobalMessages(a: JSONArray?): List<GlobalMessage> =
    a?.let { arr ->
        (0 until arr.length()).mapNotNull { i ->
            arr.optJSONObject(i)?.let { o ->
                GlobalMessage(
                    id = o.optString("id"),
                    roomId = o.optString("room_id"),
                    userId = o.optString("user_id"),
                    body = o.optString("body"),
                    deleted = o.optBoolean("deleted", false),
                    replyId = o.optString("reply_id"),
                    createdAt = o.optLong("created_at", 0L),
                    author = parseAuthor(o.optJSONObject("author")),
                )
            }
        }
    }.orEmpty()

internal fun parseUnreadCounts(o: JSONObject?): UnreadCounts =
    UnreadCounts(
        comments = o?.optInt("comments", 0) ?: 0,
        dm = o?.optInt("dm", 0) ?: 0,
        global = o?.optInt("global", 0) ?: 0,
    )
