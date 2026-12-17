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
    /** Bingkai foto pengirim (daftar id dipisah koma), kosong bila tanpa bingkai. */
    val fromAvatarFrame: String = "",
    /** Isi pesan pernah diubah pengirimnya. */
    val edited: Boolean = false,
) {
    /** Alamat stiker, kosong bila pesan ini bukan stiker. */
    val sticker: String get() = stikerDari(body)

    val isReply: Boolean get() = kind == "reply"
    val isAffinity: Boolean get() = kind == "affinity"
    /** Permintaan teman yang masuk — ditampilkan bersama permintaan Afinitas di lonceng. */
    val isFriend: Boolean get() = kind == "friend"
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
            return if (images.isEmpty() && sticker.isEmpty()) t else ""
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

        /** Penanda pesan stiker. */
        const val StickerMark = "#stk "
    }
    val isChat: Boolean get() = kind == "chat"

    /** Agar `remember(item)` dan perbandingan daftar bekerja tanpa kejutan. */
    val stableKey: String get() = "$id-$isRead"
}

/**
 * Kunci pembanding isi pesan untuk mencocokkan pesan lokal (belum dikonfirmasi server) dengan
 * pesan yang datang dari server.
 *
 * **Kenapa bukan perbandingan teks mentah.** Server menulis ulang URL gambar menjadi tautan
 * proksi (`…/img?u=…`). Pesan lokal masih memakai URL asli hasil unggahan, jadi teksnya tidak
 * pernah sama persis — akibatnya pesan foto tampil DUA kali (salinan lokal + salinan server)
 * sampai salinan lokal dibuang setelah 45 detik. Kunci ini hanya membandingkan **jumlah gambar
 * dan keterangannya**, bukan alamat URL-nya.
 */
fun kunciBandingPesan(body: String): String {
    val utuh = body.trim()
    // Alamat stiker juga ditulis ulang server menjadi tautan proksi.
    if (utuh.startsWith(InboxItem.StickerMark)) return InboxItem.StickerMark
    val baris = utuh.lineSequence().toList()
    val kepala = baris.firstOrNull().orEmpty()
    val jumlahGambar = when {
        kepala.startsWith(InboxItem.ImagesMark) ->
            kepala.removePrefix(InboxItem.ImagesMark).split("|").count { it.isNotBlank() }
        kepala.startsWith(InboxItem.ImageMark) -> 1
        else -> 0
    }
    if (jumlahGambar == 0) return utuh
    val keterangan = baris.drop(1).joinToString("\n").trim()
    return "#imgs:$jumlahGambar\n$keterangan"
}

fun stikerDari(body: String): String {
    val t = body.trim()
    if (!t.startsWith(InboxItem.StickerMark)) return ""
    return t.removePrefix(InboxItem.StickerMark).trim().takeIf { it.startsWith("http") }.orEmpty()
}

/** Isi kotak masuk: daftar pesan + jumlah yang belum dibaca. */
data class InboxState(
    val items: List<InboxItem> = emptyList(),
    val unread: Int = 0,
) {
    val replies: List<InboxItem> get() = items.filter { it.isReply }
    val chats: List<InboxItem> get() = items.filter { it.isChat }
    val affinities: List<InboxItem> get() = items.filter { it.isAffinity }

    /** Permintaan masuk (afinitas + teman) — satu bagian di panel notifikasi. */
    val permintaan: List<InboxItem> get() = items.filter { it.isAffinity || it.isFriend }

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
    /** Jenis: "chat" = percakapan biasa, "feedback" = masukan sistem dari user */
    val kind: String = "chat",
    /** Email, peran, dan label lawan bicara — supaya daftar tidak menampilkan "Pengguna". */
    val email: String = "",
    val role: UserRole = UserRole.MEMBER,
    val tag: String = "",
    /** Username kustom, kalau pengguna mengisinya. */
    val username: String = "",
    /** ID publik singkat untuk ditampilkan di daftar percakapan. */
    val publicId: String = "",
    /** Bingkai foto profil (daftar id dipisah koma), kosong bila tanpa bingkai. */
    val avatarFrame: String = "",
    val devTagStyle: String = "",
    val adminTagStyle: String = "",
    /** Peringkat Leaderboard Level (1..3, 0 = bukan top 3). */
    val levelRank: Int = 0,
    /** Peringkat Leaderboard Donatur (1..3, 0 = bukan top 3). */
    val donorRank: Int = 0,
    /** Peringkat Leaderboard Giveaway (1..3, 0 = bukan top 3). */
    val giveawayRank: Int = 0,
) {
    /** Nama tampilan: username menang atas nama Google, seperti di seluruh aplikasi. */
    val displayName: String get() = username.takeIf { it.isNotBlank() } ?: name.ifBlank { "Pengguna" }
    val isAdmin: Boolean get() = role == UserRole.ADMIN
    val isFeedback: Boolean get() = kind == "feedback"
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
    fromAvatarFrame = o.optString("from_avatar_frame"),
    edited = o.optBoolean("edited", false),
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

internal fun parseAffinityEntry(o: JSONObject?): AffinityEntry? {
    if (o == null) return null
    val id = o.optString("id")
    val userId = o.optString("user_id")
    if (id.isBlank() || userId.isBlank()) return null
    return AffinityEntry(
        id = id,
        userId = userId,
        publicId = o.optString("public_id"),
        name = o.optString("name").ifBlank { "Pengguna" },
        avatarUrl = o.optString("avatar_url").takeIf { it.isNotBlank() },
        role = UserRole.fromWire(o.optString("role")),
        tag = o.optString("tag"),
        isDeveloper = o.optBoolean("is_developer"),
        avatarFrame = o.optString("avatar_frame"),
        kind = AffinityKind.fromWire(o.optString("kind")),
        status = o.optString("status"),
        fromMe = o.optBoolean("from_me"),
        createdAt = o.optLong("created_at"),
        updatedAt = o.optLong("updated_at"),
    )
}

internal fun parseAffinityState(o: JSONObject?): AffinityState {
    if (o == null) return AffinityState()
    fun list(key: String) = o.optJSONArray(key)?.let { arr ->
        (0 until arr.length()).mapNotNull { parseAffinityEntry(arr.optJSONObject(it)) }
    }.orEmpty()
    return AffinityState(
        publicEnabled = o.optBoolean("public_enabled", true),
        requestsEnabled = o.optBoolean("requests_enabled", true),
        incoming = list("incoming"),
        outgoing = list("outgoing"),
        active = list("active"),
    )
}

internal fun parseAffinityProfile(o: JSONObject?): AffinityProfile {
    if (o == null) return AffinityProfile()
    val rels = o.optJSONArray("relationships")?.let { arr ->
        (0 until arr.length()).mapNotNull { parseAffinityEntry(arr.optJSONObject(it)) }
    }.orEmpty()
    return AffinityProfile(
        visible = o.optBoolean("visible"),
        relationships = rels,
        pair = parseAffinityEntry(o.optJSONObject("pair")),
        canRequest = o.optBoolean("can_request"),
        requestEnabled = o.optBoolean("request_enabled", true),
        isFriend = o.optBoolean("is_friend"),
    )
}

internal fun parseFriendEntry(o: JSONObject?): FriendEntry? {
    if (o == null) return null
    val id = o.optString("id")
    val userId = o.optString("user_id")
    if (id.isBlank() || userId.isBlank()) return null
    return FriendEntry(
        id = id,
        userId = userId,
        publicId = o.optString("public_id"),
        name = o.optString("name").ifBlank { "Pengguna" },
        avatarUrl = o.optString("avatar_url").takeIf { it.isNotBlank() },
        role = UserRole.fromWire(o.optString("role")),
        tag = o.optString("tag"),
        isDeveloper = o.optBoolean("is_developer"),
        avatarFrame = o.optString("avatar_frame"),
        status = o.optString("status"),
        fromMe = o.optBoolean("from_me"),
        createdAt = o.optLong("created_at"),
    )
}

internal fun parseFriendState(o: JSONObject?): FriendState {
    if (o == null) return FriendState()
    fun list(key: String) = o.optJSONArray(key)?.let { arr ->
        (0 until arr.length()).mapNotNull { parseFriendEntry(arr.optJSONObject(it)) }
    }.orEmpty()
    return FriendState(
        incoming = list("incoming"),
        outgoing = list("outgoing"),
        friends = list("friends"),
    )
}

internal fun parseFriendProfile(o: JSONObject?): FriendProfile {
    if (o == null) return FriendProfile()
    return FriendProfile(
        pair = parseFriendEntry(o.optJSONObject("pair")),
        canRequest = o.optBoolean("can_request"),
        isFriend = o.optBoolean("is_friend"),
    )
}

internal fun parseChatPartners(a: JSONArray?): List<ChatPartner> =
    a?.let { arr ->
        (0 until arr.length()).mapNotNull { i ->
            arr.optJSONObject(i)?.let { o ->
                if (o.has("online")) Kehadiran.catat(o.optString("id"), o.optBoolean("online", false))
                if (o.has("avatar_frame") && o.has("dev_tag_style")) {
                    val lama = ProfilLencana[o.optString("id")]
                    ProfilLencana.catat(
                        o.optString("id"),
                        ProfilLencana.Info(
                            developer = o.optBoolean("is_developer", false),
                            role = UserRole.fromWire(o.optString("role")),
                            tag = o.optString("tag"),
                            devTagStyle = o.optString("dev_tag_style"),
                            adminTagStyle = o.optString("admin_tag_style"),
                            bingkai = o.optString("avatar_frame"),
                            // Sumber lama belum mengirim peringkat: pertahankan yang sudah ada.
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
                ChatPartner(
                    id = o.optString("id"),
                    name = o.optString("name").ifBlank { "Pengguna" },
                    avatarUrl = o.optString("avatar_url").takeIf { it.isNotBlank() },
                    last = o.optString("last"),
                    lastAt = o.optLong("last_at", 0L),
                    unread = o.optInt("unread", 0),
                    kind = o.optString("kind").ifBlank { "chat" },
                    email = o.optString("email"),
                    role = UserRole.fromWire(o.optString("role")),
                    tag = o.optString("tag"),
                    username = o.optString("username"),
                    publicId = o.optString("public_id"),
                    avatarFrame = o.optString("avatar_frame"),
                    devTagStyle = o.optString("dev_tag_style"),
                    adminTagStyle = o.optString("admin_tag_style"),
                    levelRank = o.optInt("leader_level_rank", 0),
                    donorRank = o.optInt("leader_donor_rank", 0),
                    giveawayRank = o.optInt("leader_giveaway_rank", 0),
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

    /**
     * Daftar kata terlarang.
     *
     * Pencocokan dilakukan **per kata** (sesudah awalan/akhiran wajar dilepas), jadi "babi" tidak
     * ikut menangkap "babinsa". Jangan menambahkan kata yang bisa muncul di dalam kata wajar —
     * mis. "peler" ikut tertangkap di "peleraian", dan "meki" di "mekanisme".
     */
    private val daftar = listOf(
        "anjing", "anjg", "anjir", "anjay", "ajg", "anjrot", "bangsat", "bangsad", "bgst", "bajingan",
        "kontol", "kntl", "memek", "mmk", "ngentot", "ngentod", "ngentd", "entot", "pepek",
        "titit", "pukimak", "kimak", "jancok", "jancuk", "jembut", "kampret", "keparat", "goblok",
        "gblk", "tolol", "idiot", "bego", "dungu", "sialan", "monyet", "babi", "taik", "brengsek",
        "setan", "lonte", "sundal", "jablay",
        "fuck", "fck", "fuk", "shit", "bitch", "bastard", "asshole", "dickhead", "motherfucker",
        "pussy", "cunt", "whore", "slut", "nigger",
    )

    /** Kata pendek: hanya cocok bila berdiri sendiri sebagai kata utuh ("asupan" aman). */
    private val daftarPendek = listOf("asu", "tai", "cok", "anj", "telk", "sex", "tolo")

    /** Karakter tak terlihat yang dipakai untuk memecah kata supaya lolos saringan. */
    private val takTerlihat = Regex("[\u200B-\u200F\u202A-\u202E\u2060-\u2064\uFEFF]")

    /**
     * Samakan angka & simbol yang lazim dipakai untuk mengelabui saringan: "4njing" → "anjing".
     *
     * Tanpa langkah ini semua variasi berangka lolos begitu saja — celah yang paling sering dipakai.
     */
    private fun samakanGaya(s: String): String =
        s.lowercase()
            .replace(takTerlihat, "")
            .replace("0", "o")
            .replace(Regex("[1|!]"), "i")
            .replace("3", "e")
            .replace(Regex("[4@]"), "a")
            .replace(Regex("[5$]"), "s")
            .replace("6", "g")
            .replace("7", "t")
            .replace("8", "b")
            .replace("9", "g")

    /** Bentuk pembanding satu kata: huruf ganda dipadatkan ("anjingg" → "anjing"). */
    private fun padatKata(s: String): String =
        s.lowercase().replace(Regex("[^a-z0-9]"), "").replace(Regex("(.)\\1+"), "$1")

    private val daftarNormal = daftar.map(::padatKata).toSet()
    private val daftarPendekNormal = daftarPendek.map(::padatKata).toSet()

    /** Imbuhan yang dilepas sebelum membandingkan: "menganjing" / "anjingnya" → "anjing". */
    private val awalan = listOf(
        "meng", "meny", "menge", "men", "mem", "me", "peng", "pem", "pen", "per", "di", "ter", "ber",
        "ke", "se",
    )
    private val akhiran = listOf("nya", "kah", "lah", "ku", "mu", "kan", "an", "in", "i")

    /** Kembalikan kata terlarang yang cocok dengan satu kata, atau `null` bila kata itu wajar. */
    private fun kataTerlarang(kata: String): String? {
        val kandidat = mutableSetOf(kata)
        for (a in awalan) {
            if (kata.startsWith(a) && kata.length > a.length + 2) kandidat += kata.drop(a.length)
        }
        for (t in kandidat.toList()) {
            for (b in akhiran) {
                if (t.endsWith(b) && t.length > b.length + 2) kandidat += t.dropLast(b.length)
            }
        }
        return kandidat.firstOrNull { it in daftarNormal }
            ?: kandidat.firstOrNull { it in daftarPendekNormal }
    }

    /** Benar bila teks memuat kata yang tidak diizinkan. */
    fun terdeteksi(text: String): Boolean {
        val kata = samakanGaya(text)
            .split(Regex("[^a-z0-9]+"))
            .filter { it.isNotBlank() }
            .map(::padatKata)

        // 1) Per kata — inilah yang menjaga "babinsa" dan "begonia" tetap lolos.
        if (kata.any { kataTerlarang(it) != null }) return true

        // 2) Gabungan pecahan pendek: hanya untuk tulisan yang sengaja dipecah. Pencocokan persis,
        //    bukan "mengandung", supaya kalimat wajar tidak ikut kena.
        val semua = daftarNormal + daftarPendekNormal
        var i = 0
        while (i < kata.size) {
            if (kata[i].length > 4) {
                i++
                continue
            }
            var akhir = i
            while (akhir < kata.size && kata[akhir].length <= 4) akhir++
            for (x in i until akhir) {
                var gabung = ""
                for (y in x until minOf(akhir, x + 6)) {
                    gabung += kata[y]
                    if (gabung in semua) return true
                }
            }
            i = akhir
        }
        return false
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
        t.startsWith("#poll ") -> "📊 Polling: " + (Polling.dari(t)?.pertanyaan ?: "")
        t.startsWith(InboxItem.StickerMark) -> "Stiker"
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
        // URL gambar yang dikirim tanpa penanda pun tidak boleh tampil sebagai alamat panjang.
        ImageUpload.isImageUrl(t) -> "📷 Foto"
        else -> raw
    }
}

/**
 * Ringkasan satu pesan untuk daftar dan kutipan.
 *
 * Selalu lewat [censorImageBody] lebih dulu, jadi alamat gambar tidak pernah muncul sebagai teks —
 * berapa pun bentuk penanda yang tersimpan (penanda baru, penanda lama, atau URL telanjang).
 */
fun ringkasPesan(raw: String, maks: Int = 90): String {
    val t = raw.trim()
    if (t.isBlank()) return "Pesan"
    if (idGift(t) != null) return "🎁 Gift Premium"
    val disensor = censorImageBody(t)
    if (disensor != t) return disensor
    return if (t.length <= maks) t else t.take(maks).trimEnd() + "…"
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
    /** Nama kustom pengguna, bila diisi. Menang atas nama akun Google. */
    val username: String = "",
    /** ID publik singkat — tampil di subjudul percakapan. */
    val publicId: String = "",
    /** Bingkai foto profil (daftar id dipisah koma), kosong bila tanpa bingkai. */
    val avatarFrame: String = "",
    val devTagStyle: String = "",
    val adminTagStyle: String = "",
    /** Peringkat Leaderboard Level (1..3, 0 = bukan top 3). */
    val levelRank: Int = 0,
    /** Peringkat Leaderboard Donatur (1..3, 0 = bukan top 3). */
    val donorRank: Int = 0,
    /** Peringkat Leaderboard Giveaway (1..3, 0 = bukan top 3). */
    val giveawayRank: Int = 0,
) {
    /** Nama tampilan: username menang atas nama Google, sama seperti di seluruh aplikasi. */
    val displayName: String get() = username.takeIf { it.isNotBlank() } ?: name.ifBlank { "Pengguna" }
}

internal fun parseChatPeer(o: JSONObject?): ChatPeer? {
    if (o == null) return null
    val id = o.optString("id")
    if (id.isBlank()) return null
    // Server lama tidak mengirim gaya tag; jangan sampai menimpa catatan yang lengkap.
    if (o.has("avatar_frame")) {
        val lama = ProfilLencana[id]
        ProfilLencana.catat(
            id,
            ProfilLencana.Info(
                developer = o.optBoolean("is_developer", false) ||
                    AccountConfig.isOwner(o.optString("email")),
                role = UserRole.fromWire(o.optString("role")),
                tag = o.optString("tag"),
                devTagStyle = if (o.has("dev_tag_style")) o.optString("dev_tag_style")
                else lama?.devTagStyle.orEmpty(),
                adminTagStyle = if (o.has("admin_tag_style")) o.optString("admin_tag_style")
                else lama?.adminTagStyle.orEmpty(),
                bingkai = o.optString("avatar_frame"),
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
    return ChatPeer(
        id = id,
        name = o.optString("name").ifBlank { "Pengguna" },
        avatarUrl = o.optString("avatar_url").takeIf { it.isNotBlank() },
        email = o.optString("email"),
        role = UserRole.fromWire(o.optString("role")),
        tag = o.optString("tag"),
        username = o.optString("username"),
        publicId = o.optString("public_id"),
        avatarFrame = o.optString("avatar_frame"),
        devTagStyle = o.optString("dev_tag_style"),
        adminTagStyle = o.optString("admin_tag_style"),
        levelRank = o.optInt("leader_level_rank", 0),
        donorRank = o.optInt("leader_donor_rank", 0),
        giveawayRank = o.optInt("leader_giveaway_rank", 0),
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
    /** `true` hanya untuk pemilik asli; member dengan akses panel tetap `false`. */
    val isOwner: Boolean = false,
    /** Gaya pita tag DEVELOPER milik pengguna ini. */
    val adminTagStyle: String = "",
    val devTagStyle: String = "",
    /** Bingkai foto profil (khusus Developer & admin). */
    val avatarFrame: String = "",
    /** Peringkat Leaderboard Level (1..3, 0 = bukan top 3). */
    val levelRank: Int = 0,
    /** Peringkat Leaderboard Donatur (1..3, 0 = bukan top 3). */
    val donorRank: Int = 0,
    /** Peringkat Leaderboard Giveaway (1..3, 0 = bukan top 3). */
    val giveawayRank: Int = 0,
    /** Foto latar kartu profil (semua pengguna). */
    val backgroundUrl: String = "",
    val backgroundBlur: Boolean = false,
    /** `image`, `gif`, atau `video`. */
    val backgroundType: String = "image",
    val backgroundScale: Float = 1f,
    val backgroundShiftX: Float = 0f,
    val backgroundShiftY: Float = 0f,
    val createdAt: Long = 0L,
    val lastSeenAt: Long = 0L,
    /** Sedang online (dihitung server dari ping terakhir). */
    val online: Boolean = false,
    val comments: Int = 0,
    /** Jumlah teman; -1 = belum diketahui. */
    val friends: Int = -1,
    /** ID publik (1–9 digit) yang bisa dibagikan/dicari. */
    val publicId: String = "",
) {
    val displayName: String get() = username.takeIf { it.isNotBlank() } ?: name.ifBlank { "Pengguna" }
    val isAdmin: Boolean get() = role == UserRole.ADMIN

    /** Label peran yang ditampilkan di kartu. Hanya pemilik asli yang berlabel DEVELOPER. */
    val roleLabel: String
        get() = when {
            isOwner -> "DEVELOPER"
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
    val replyPreview: String = "",
    val replyIsFoto: Boolean = false,
    val createdAt: Long = 0L,
    val author: CommentAuthor = CommentAuthor(id = "", name = "Pengguna"),
    val edited: Boolean = false,
) {
    val sticker: String get() = stikerDari(body)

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
            return if (images.isEmpty() && sticker.isEmpty()) t else ""
        }

    /** Agar daftar ikut diperbarui saat status hapusnya berubah. */
    val stableKey: String get() = "$id-$deleted"
}

/** Jumlah belum dibaca, dipisah per jenis — satu panggilan untuk lonceng, Chat, dan popup chat. */
data class UnreadCounts(
    val comments: Int = 0,
    val dm: Int = 0,
    val global: Int = 0,
    val globalChat: Int = 0,
) {
    /** Total untuk ikon Chat & popup mengambang (percakapan pribadi + pengumuman + chat global). */
    val chat: Int get() = dm + global + globalChat
    val any: Boolean get() = comments > 0 || chat > 0
}

internal fun parsePublicProfile(o: JSONObject?): PublicProfile? {
    if (o == null) return null
    val id = o.optString("id")
    if (id.isBlank()) return null
    if (o.has("online")) Kehadiran.catat(id, o.optBoolean("online", false))
    // Simpan juga ke catatan lencana bersama. Profil publik adalah sumber yang paling lengkap,
    // jadi membuka profil seseorang sekaligus menyegarkan badge/bingkai di semua layar lain.
    // Kolom yang tidak dikirim server lama tidak menghapus nilai yang sudah tercatat.
    val lama = ProfilLencana[id]
    ProfilLencana.catat(
        id,
        ProfilLencana.Info(
            developer = o.optBoolean("is_developer", false) || o.optBoolean("is_owner", false),
            role = if (o.has("role")) UserRole.fromWire(o.optString("role"))
            else lama?.role ?: UserRole.MEMBER,
            tag = if (o.has("tag")) o.optString("tag") else lama?.tag.orEmpty(),
            devTagStyle = if (o.has("dev_tag_style")) o.optString("dev_tag_style")
            else lama?.devTagStyle.orEmpty(),
            adminTagStyle = if (o.has("admin_tag_style")) o.optString("admin_tag_style")
            else lama?.adminTagStyle.orEmpty(),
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
        lengkapDeveloper = o.has("is_developer") || o.has("is_owner"),
    )
    LencanaClanStore.catatDariJson(id, o)
    return PublicProfile(
        id = id,
        name = o.optString("name").ifBlank { "Pengguna" },
        username = o.optString("username"),
        avatarUrl = o.optString("avatar_url").takeIf { it.isNotBlank() },
        email = o.optString("email"),
        role = UserRole.fromWire(o.optString("role")),
        tag = o.optString("tag"),
        isDeveloper = o.optBoolean("is_developer", false),
        isOwner = o.optBoolean("is_owner", false),
        adminTagStyle = o.optString("admin_tag_style"),
        devTagStyle = o.optString("dev_tag_style"),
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
        createdAt = o.optLong("created_at", 0L),
        lastSeenAt = o.optLong("last_seen_at", 0L),
        online = o.optBoolean("online", false),
        comments = o.optInt("comments", 0),
        friends = o.optInt("friends", -1),
        publicId = o.optString("public_id"),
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
                    replyPreview = o.optString("reply_preview"),
                    replyIsFoto = o.optBoolean("reply_is_foto", false),
                    createdAt = o.optLong("created_at", 0L),
                    author = parseAuthor(o.optJSONObject("author")),
                    edited = o.optBoolean("edited", false),
                )
            }
        }
    }.orEmpty()

internal fun parseUnreadCounts(o: JSONObject?): UnreadCounts =
    UnreadCounts(
        comments = o?.optInt("comments", 0) ?: 0,
        dm = o?.optInt("dm", 0) ?: 0,
        global = o?.optInt("announcement", o.optInt("global", 0)) ?: 0,
        globalChat = o?.optInt("global_chat", 0) ?: 0,
    )


/* ------------------------------------------------------------------------------------------
 * Aktivitas publik di halaman profil: komentar terbaru dan riwayat tonton satu pengguna.
 * ------------------------------------------------------------------------------------------ */

/** Satu komentar milik pengguna beserta anime/episode tempatnya ditulis. */
data class ProfilKomentar(
    val id: String,
    val episodeSlug: String,
    val animeSlug: String,
    /** Kosong bila server tidak punya judulnya; pakai [judulTampil]. */
    val animeTitle: String,
    val poster: String,
    val body: String,
    val isReply: Boolean,
    val createdAt: Long,
) {
    /** Judul anime; bila kosong, dibuat dari slug (`yozakura-san-chi-no-daisakusen` → Title Case). */
    val judulTampil: String
        get() = animeTitle.ifBlank {
            animeSlug.ifBlank {
                episodeSlug.split("__").let { if (it.size >= 2) it[1] else it[0] }
            }.replace(Regex("-episode-\\d+.*$"), "")
                .split('-').filter { it.isNotBlank() }
                .joinToString(" ") { it.replaceFirstChar { c -> c.uppercase() } }
        }

    /** "Episode 4" bila slug episode memuat nomornya. */
    val labelEpisode: String
        get() = Regex("episode-(\\d+)").find(episodeSlug)?.groupValues?.get(1)
            ?.let { "Episode $it" }.orEmpty()
}

/** Satu episode yang pernah ditonton pengguna. */
data class ProfilRiwayat(
    val episodeSlug: String,
    val animeSlug: String,
    val animeTitle: String,
    val episodeTitle: String,
    val poster: String,
    val positionMs: Long,
    val durationMs: Long,
    val updatedAt: Long,
) {
    /** Progres 0..1 (0 bila durasi tidak diketahui). */
    val progres: Float
        get() = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
}

data class AktivitasProfil(
    /** `false` = pemilik menyembunyikan aktivitasnya dari orang lain. */
    val visible: Boolean,
    /** Status pengaturan milik akun itu (dipakai pemilik untuk sakelar). */
    val isPublic: Boolean,
    val komentar: List<ProfilKomentar>,
    val riwayat: List<ProfilRiwayat>,
)

internal fun parseAktivitasProfil(o: JSONObject?): AktivitasProfil? {
    if (o == null) return null
    val komentar = o.optJSONArray("comments")?.let { a ->
        (0 until a.length()).mapNotNull { i ->
            a.optJSONObject(i)?.let { c ->
                ProfilKomentar(
                    id = c.optString("id"),
                    episodeSlug = c.optString("episode_slug"),
                    animeSlug = c.optString("anime_slug"),
                    animeTitle = c.optString("anime_title"),
                    poster = c.optString("poster"),
                    body = c.optString("body"),
                    isReply = c.optBoolean("is_reply", false),
                    createdAt = c.optLong("created_at", 0L),
                )
            }
        }
    }.orEmpty()
    val riwayat = o.optJSONArray("history")?.let { a ->
        (0 until a.length()).mapNotNull { i ->
            a.optJSONObject(i)?.let { h ->
                ProfilRiwayat(
                    episodeSlug = h.optString("episode_slug"),
                    animeSlug = h.optString("anime_slug"),
                    animeTitle = h.optString("anime_title"),
                    episodeTitle = h.optString("episode_title"),
                    poster = h.optString("poster"),
                    positionMs = h.optLong("position_ms", 0L),
                    durationMs = h.optLong("duration_ms", 0L),
                    updatedAt = h.optLong("updated_at", 0L),
                )
            }
        }
    }.orEmpty()
    return AktivitasProfil(
        visible = o.optBoolean("visible", true),
        isPublic = o.optBoolean("is_public", true),
        komentar = komentar,
        riwayat = riwayat,
    )
}
