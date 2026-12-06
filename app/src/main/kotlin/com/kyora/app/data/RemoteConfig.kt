package com.kyora.app.data

import org.json.JSONObject

/**
 * Konfigurasi yang dikirim pemilik aplikasi dari jauh (tabel `app_settings` di Supabase).
 *
 * Empat kunci yang dipakai — semuanya sudah didukung backend dan **hanya bisa diubah pemilik**:
 *
 * | Kunci | Isi |
 * |---|---|
 * | `maintenance` | mode perawatan: aplikasi terkunci sebentar/sampai dimatikan |
 * | `broadcast` | popup pengumuman yang muncul saat aplikasi dibuka |
 * | `social` | tautan media sosial pemilik aplikasi |
 * | `update` | info rilis terbaru dari GitHub Release (diisi backend, bukan diketik manual) |
 * | `donation` | tautan Saweria (`saweria_url`) untuk tombol Donate |
 *
 * Semuanya **opsional**: bila backend tidak bisa dihubungi, nilai bawaannya membuat aplikasi
 * berjalan normal — tidak ada satu pun yang boleh membuat aplikasi tidak bisa dipakai.
 */
data class RemoteConfig(
    val maintenance: MaintenanceState = MaintenanceState(),
    val broadcast: BroadcastPopup = BroadcastPopup(),
    val social: SocialLinks = SocialLinks(),
    val devComment: DevComment = DevComment(),
    /** Ikon profil pilihan yang disediakan Developer. */
    val avatarIcons: List<AvatarIcon> = emptyList(),
    /** Filter kata kasar Chat Global — bisa diatur admin & Developer. */
    val chatFilter: ChatFilterState = ChatFilterState(),
    /** Tautan donasi Saweria (kunci `donation`). */
    val donation: DonationConfig = DonationConfig(),
    val update: AppUpdate? = null,
) {
    companion object {
        fun from(o: JSONObject?): RemoteConfig {
            if (o == null) return RemoteConfig()
            return RemoteConfig(
                maintenance = MaintenanceState.from(o.optJSONObject("maintenance")),
                broadcast = BroadcastPopup.from(o.optJSONObject("broadcast")),
                social = SocialLinks.from(o.optJSONObject("social")),
                // Disimpan bersama objek `broadcast` (lihat [DevComment]) supaya tidak perlu
                // menambah kunci pengaturan baru di server.
                devComment = DevComment.from(o.optJSONObject("broadcast")),
                avatarIcons = AvatarIcon.from(o.optJSONObject("avatar_icons")),
                chatFilter = ChatFilterState.from(o.optJSONObject("chat_filter")),
                donation = DonationConfig.from(o.optJSONObject("donation")),
                update = AppUpdate.from(o.optJSONObject("update")),
            )
        }
    }
}

/**
 * Pengaturan **filter kata kasar Chat Global**.
 *
 * Disimpan di pengaturan jauh dengan kunci `chat_filter`:
 *     {
 *       "enabled": true,           // nyala/matikan saringan
 *       "extra_words": ["kata1"],  // kata tambahan di luar daftar bawaan
 *       "disabled_base": ["asu"]   // kata bawaan yang dimatikan admin/Developer
 *     }
 *
 * Server juga mengirim [baseWords] dan [baseWordsShort] — daftar bawaan yang diketahui
 * server — supaya Panel bisa menampilkannya dan tiap kata bawaan bisa dimatikan lewat
 * [removedBase]. Yang tidak ada di [removedBase] tetap aktif.
 *
 * Bisa diubah **admin dan Developer**: admin lewat Panel Admin, Developer lewat Panel
 * Developer (tab Ringkasan).
 */
data class ChatFilterState(
    val enabled: Boolean = true,
    val extraWords: List<String> = emptyList(),
    val removedBase: List<String> = emptyList(),
    val baseWords: List<String> = emptyList(),
    val baseWordsShort: List<String> = emptyList(),
) {
    companion object {
        private fun daftar(o: JSONObject?, kunci: String): List<String> {
            val arr = o?.optJSONArray(kunci) ?: return emptyList()
            return (0 until arr.length()).mapNotNull { i ->
                arr.optString(i).trim().takeIf { it.isNotBlank() }
            }.distinct()
        }

        fun from(o: JSONObject?): ChatFilterState {
            if (o == null) return ChatFilterState()
            return ChatFilterState(
                enabled = o.optBoolean("enabled", true),
                // `words` dipakai versi pertama fitur — dibaca sebagai cadangan.
                extraWords = daftar(o, "extra_words").ifEmpty { daftar(o, "words") },
                removedBase = daftar(o, "disabled_base"),
                baseWords = daftar(o, "base_words"),
                baseWordsShort = daftar(o, "base_words_short"),
            )
        }
    }
}

/**
 * Tautan donasi Saweria.
 *
 * Disimpan di `app_settings` dengan kunci `donation`:
 *     { "saweria_url": "https://saweria.co/<username>" }
 *
 * Tautan **tidak pernah ditebak** dari nama pengguna. Bila kosong, tombol Donate tetap tampil
 * tetapi dialog menjelaskan bahwa donasi belum dibuka dan tombol buka Saweria dinonaktifkan.
 */
data class DonationConfig(
    val saweriaUrl: String = "",
) {
    /** Benar bila admin/Developer sudah mengisi tautan Saweria. */
    val tersedia: Boolean get() = saweriaUrl.isNotBlank()

    companion object {
        fun from(o: JSONObject?): DonationConfig {
            if (o == null) return DonationConfig()
            return DonationConfig(saweriaUrl = o.optString("saweria_url", "").trim())
        }
    }
}

/**
 * Satu ikon profil pilihan yang diunggah Developer.
 *
 * URL-nya diterima lewat proksi backend (bukan alamat penyimpanan aslinya), jadi tampil di
 * aplikasi tanpa membocorkan tautan layanan gambarnya.
 */
data class AvatarIcon(
    val id: String,
    val url: String,
    val label: String = "",
) {
    val valid: Boolean get() = url.isNotBlank()

    companion object {
        fun from(o: JSONObject?): List<AvatarIcon> {
            val arr = o?.optJSONArray("items") ?: return emptyList()
            return (0 until arr.length()).mapNotNull { i ->
                val it = arr.optJSONObject(i) ?: return@mapNotNull null
                val url = it.optString("url").ifBlank { it.optString("link") }
                if (url.isBlank()) null
                else AvatarIcon(
                    id = it.optString("id").ifBlank { url.hashCode().toString() },
                    url = url,
                    label = it.optString("label"),
                )
            }
        }
    }
}

/**
 * Komentar Developer yang **disematkan** di semua episode.
 *
 * Muncul di paling atas kolom komentar setiap episode dengan nama "Gxyenn", dan hanya pemilik
 * yang bisa mengubah isinya atau mematikannya.
 *
 * Nilainya dititipkan pada objek pengaturan `broadcast` dengan kunci `dev_comment_*`. Alasannya:
 * server hanya menerima kunci pengaturan yang sudah dikenal (`maintenance`, `broadcast`, `social`,
 * `update`), jadi cara ini membuat fitur tetap tersinkron ke semua perangkat lewat `GET /settings`
 * **tanpa** perlu mengubah server.
 */
data class DevComment(
    val enabled: Boolean = false,
    val text: String = "",
) {
    /** Benar bila komentar ini memang perlu ditampilkan. */
    val tampil: Boolean get() = enabled && text.isNotBlank()

    companion object {
        fun from(o: JSONObject?): DevComment {
            if (o == null) return DevComment()
            return DevComment(
                enabled = o.optBoolean("dev_comment_enabled", false),
                text = o.optString("dev_comment_text", ""),
            )
        }
    }
}

/**
 * Mode perawatan.
 *
 * Aplikasi tidak bisa dipakai selama [enabled] masih benar **dan** waktunya belum lewat.
 * Pemilik (email di `AccountConfig.OWNER_EMAILS`) selalu kebal, jadi ia tetap bisa masuk
 * untuk mematikan perawatan — kalau tidak, satu kesalahan bisa mengunci pemiliknya sendiri.
 */
data class MaintenanceState(
    val enabled: Boolean = false,
    val title: String = "Kyora sedang dirawat",
    val message: String =
        "Kami sedang membenahi beberapa bagian supaya lebih nyaman dipakai. Coba lagi sebentar lagi ya.",
    /** Epoch ms kapan perawatan berakhir. `0` berarti sampai dimatikan pemilik. */
    val untilMs: Long = 0L,
) {
    /** Apakah perawatan sedang berlaku untuk pengguna biasa. */
    fun blocksNow(now: Long = System.currentTimeMillis()): Boolean =
        enabled && (untilMs <= 0L || now < untilMs)

    /** Sisa waktu perawatan, atau `null` bila tanpa batas waktu. */
    fun remainingMs(now: Long = System.currentTimeMillis()): Long? =
        if (untilMs > now) untilMs - now else null

    companion object {
        fun from(o: JSONObject?): MaintenanceState {
            if (o == null) return MaintenanceState()
            return MaintenanceState(
                enabled = o.optBoolean("enabled", false),
                title = o.optString("title").ifBlank { MaintenanceState().title },
                message = o.optString("message").ifBlank { MaintenanceState().message },
                untilMs = o.optLong("until_ms", 0L),
            )
        }
    }
}

/**
 * Popup pengumuman (dulu hanya "broadcast" teks kosong).
 *
 * Muncul saat aplikasi dibuka, setelah [delaySeconds] detik, dengan judul, isi, tautan
 * berikon, ikon Kyora, dan foto pemilik. [id] dipakai aplikasi untuk mengingat popup mana
 * yang sudah pernah ditutup, supaya tidak muncul berulang kali.
 */
data class BroadcastPopup(
    val enabled: Boolean = false,
    val id: String = "",
    val title: String = "",
    val message: String = "",
    val link: String = "",
    val linkLabel: String = "",
    /** Salah satu: `kyora`, `owner`, `info`, `gift`, `link`, `update`. */
    val icon: String = "kyora",
    /** Foto pemilik yang ditampilkan di popup. Kosong = pakai ikon [icon]. */
    val imageUrl: String = "",
    val delaySeconds: Int = 2,
    val showOnce: Boolean = true,
) {
    /** Penanda yang disimpan di perangkat setelah popup ditutup. */
    val fingerprint: String get() = if (id.isNotBlank()) id else "$title|$message|$link"

    val hasContent: Boolean get() = enabled && (title.isNotBlank() || message.isNotBlank())

    val hasLink: Boolean get() = link.isNotBlank()

    companion object {
        fun from(o: JSONObject?): BroadcastPopup {
            if (o == null) return BroadcastPopup()
            return BroadcastPopup(
                enabled = o.optBoolean("enabled", false),
                id = o.optString("id"),
                title = o.optString("title"),
                message = o.optString("message"),
                link = o.optString("link"),
                linkLabel = o.optString("link_label"),
                icon = o.optString("icon").ifBlank { "kyora" },
                imageUrl = o.optString("image_url"),
                delaySeconds = o.optInt("delay_seconds", 2).coerceIn(0, 60),
                showOnce = o.optBoolean("show_once", true),
            )
        }
    }
}

/**
 * Satu tautan sosial: [title] yang ditampilkan dan [url] tujuannya.
 *
 * Bentuknya bebas — bukan daftar platform yang dipaku. Pemilik bisa menambah apa saja
 * (Instagram, WhatsApp, server Discord, toko, dsb) lengkap dengan judulnya sendiri.
 */
data class SocialLink(
    val title: String = "",
    val url: String = "",
) {
    /** Hanya tautan yang punya judul **dan** alamat yang ditampilkan. */
    val valid: Boolean get() = title.isNotBlank() && url.isNotBlank()
}

/**
 * Tautan media sosial milik pemilik aplikasi.
 *
 * Sebelumnya platformnya dipaku (Instagram, X, Discord, Telegram, YouTube, TikTok, Website),
 * jadi pemilik tidak bisa menambah tautan lain. Sekarang isinya **daftar bebas**: berapa pun
 * jumlahnya, masing-masing dengan judul dan alamatnya sendiri.
 *
 * Bentuk lama tetap dibaca ([from]) supaya tautan yang sudah tersimpan tidak hilang saat
 * pembaruan — data lama otomatis dikonversi menjadi daftar.
 */
data class SocialLinks(
    val links: List<SocialLink> = emptyList(),
) {
    /** Pasangan judul→alamat yang siap ditampilkan (hanya yang lengkap). */
    val entries: List<Pair<String, String>>
        get() = links.filter { it.valid }.map { it.title to it.url }

    val isEmpty: Boolean get() = entries.isEmpty()

    companion object {
        fun from(o: JSONObject?): SocialLinks {
            if (o == null) return SocialLinks()

            // Bentuk baru: { "links": [ { "title": …, "url": … }, … ] }
            o.optJSONArray("links")?.let { arr ->
                val list = (0 until arr.length()).mapNotNull { i ->
                    val it = arr.optJSONObject(i) ?: return@mapNotNull null
                    val title = it.optString("title", "").ifBlank { it.optString("name", "") }
                    val url = it.optString("url", "").ifBlank { it.optString("link", "") }
                    if (title.isBlank() && url.isBlank()) null else SocialLink(title, url)
                }
                return SocialLinks(list)
            }

            // Bentuk lama: kunci-kunci tetap. Dibaca supaya data lama tidak hilang.
            val lama = listOf(
                "Instagram" to o.optString("instagram", ""),
                "X" to o.optString("x", ""),
                "Discord" to o.optString("discord", ""),
                "Telegram" to o.optString("telegram", ""),
                "YouTube" to o.optString("youtube", ""),
                "TikTok" to o.optString("tiktok", ""),
                "Website" to o.optString("website", ""),
            ).filter { it.second.isNotBlank() }.map { SocialLink(it.first, it.second) }
            return SocialLinks(lama)
        }
    }
}

/**
 * Info rilis terbaru. Diisi backend dari GitHub Release repo publik `Kyora-app`
 * (lihat `POST /update/check`), jadi tidak ada versi yang bisa "dikarang" dari aplikasi.
 */
data class AppUpdate(
    val version: String = "",
    val versionCode: Int = 0,
    val url: String = "",
    val notes: String = "",
    val mandatory: Boolean = false,
    val publishedAt: Long = 0L,
) {
    /** Benar bila rilis ini lebih baru daripada versi yang sedang terpasang. */
    fun isNewerThan(installedCode: Int): Boolean = versionCode > installedCode && url.isNotBlank()

    companion object {
        fun from(o: JSONObject?): AppUpdate? {
            if (o == null || o.isNull("url")) return null
            val url = o.optString("url")
            if (url.isBlank()) return null
            return AppUpdate(
                version = o.optString("version"),
                versionCode = o.optInt("version_code", o.optInt("versionCode", 0)),
                url = url,
                notes = o.optString("notes"),
                mandatory = o.optBoolean("mandatory", true),
                publishedAt = o.optLong("published_at", o.optLong("publishedAt", 0L)),
            )
        }
    }
}
