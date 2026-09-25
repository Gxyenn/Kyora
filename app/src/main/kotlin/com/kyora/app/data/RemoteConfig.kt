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
 *
 * Semuanya **opsional**: bila backend tidak bisa dihubungi, nilai bawaannya membuat aplikasi
 * berjalan normal — tidak ada satu pun yang boleh membuat aplikasi tidak bisa dipakai.
 */
data class RemoteConfig(
    val maintenance: MaintenanceState = MaintenanceState(),
    val broadcast: BroadcastPopup = BroadcastPopup(),
    val social: SocialLinks = SocialLinks(),
    val update: AppUpdate? = null,
) {
    companion object {
        fun from(o: JSONObject?): RemoteConfig {
            if (o == null) return RemoteConfig()
            return RemoteConfig(
                maintenance = MaintenanceState.from(o.optJSONObject("maintenance")),
                broadcast = BroadcastPopup.from(o.optJSONObject("broadcast")),
                social = SocialLinks.from(o.optJSONObject("social")),
                update = AppUpdate.from(o.optJSONObject("update")),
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

/** Tautan media sosial milik pemilik aplikasi. */
data class SocialLinks(
    val instagram: String = "",
    val x: String = "",
    val discord: String = "",
    val telegram: String = "",
    val youtube: String = "",
    val tiktok: String = "",
    val website: String = "",
) {
    val entries: List<Pair<String, String>>
        get() = listOf(
            "Instagram" to instagram,
            "X" to x,
            "Discord" to discord,
            "Telegram" to telegram,
            "YouTube" to youtube,
            "TikTok" to tiktok,
            "Website" to website,
        ).filter { it.second.isNotBlank() }

    val isEmpty: Boolean get() = entries.isEmpty()

    companion object {
        fun from(o: JSONObject?): SocialLinks {
            if (o == null) return SocialLinks()
            return SocialLinks(
                instagram = o.optString("instagram"),
                x = o.optString("x"),
                discord = o.optString("discord"),
                telegram = o.optString("telegram"),
                youtube = o.optString("youtube"),
                tiktok = o.optString("tiktok"),
                website = o.optString("website"),
            )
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
