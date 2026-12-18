package com.kyora.app.data

import org.json.JSONArray
import org.json.JSONObject

/** Satu track subtitle eksternal (mis. `.vtt` dari Tsukuyomi / Crystaldrift) beserta headernya. */
data class SubtitleTrack(
    val url: String,
    val label: String,
    val lang: String = "id",
    val isDefault: Boolean = false,
    /** Header HTTP khusus berkas `.vtt` ini (`Referer`, `Origin`, `User-Agent`). */
    val headers: Map<String, String> = emptyMap(),
)

/** Kualitas stream tunggal dari endpoint `episode`. */
data class Stream(
    val url: String,
    val quality: String,
    val type: String = "mp4",
    val resolution: String? = null,
    /** Header HTTP khusus stream ini (mis. `Referer`/`Origin`/`User-Agent`) bila API mengirimnya. */
    val headers: Map<String, String> = emptyMap(),
    /** Sub-provider / host stream bila dikirim per stream (mis. Anikoto Vidstream, VidPlay, KickAssAnime, Icarus). */
    val provider: String = "",
    /** Subtitle khusus stream ini bila dikirim menempel di objek stream. */
    val subtitles: List<SubtitleTrack> = emptyList(),
)

/** Satu jendela waktu (intro atau outro), dalam detik. */
data class RentangSkip(val mulai: Float, val selesai: Float)

/**
 * Jendela intro/outro sebuah episode.
 *
 * Datang dari backend yang menggabungkan tiga sumber: tanda tangan Developer, AniSkip, dan hasil
 * belajar dari lompatan pengguna. **Kosong bukan kesalahan** — banyak judul, terutama donghua,
 * memang belum punya datanya sama sekali.
 */
data class SkipTimes(
    val op: RentangSkip? = null,
    val ed: RentangSkip? = null,
    val sumber: String = "",
) {
    val ada: Boolean get() = op != null || ed != null

    companion object {
        fun from(o: JSONObject?): SkipTimes {
            if (o == null) return SkipTimes()
            fun rentang(kunci: String): RentangSkip? {
                val r = o.optJSONObject(kunci) ?: return null
                val a = r.optDouble("mulai", -1.0)
                val b = r.optDouble("selesai", -1.0)
                return if (a >= 0.0 && b > a) RentangSkip(a.toFloat(), b.toFloat()) else null
            }
            return SkipTimes(
                op = rentang("op"),
                ed = rentang("ed"),
                sumber = o.optString("sumber"),
            )
        }
    }
}

/** Satu host download untuk sebuah kualitas. */
data class DownloadLink(val url: String, val host: String)

/** Grup link download untuk satu kualitas (360p / 480p / 720p / 1080p). */
data class DownloadQuality(val quality: String, val links: List<DownloadLink>)

data class Nav(val prevEpisode: String?, val nextEpisode: String?)

/**
 * Satu server video dari respons episode (`servers[]`). Satu respons memuat semua server
 * sekaligus, jadi berpindah server tidak butuh permintaan baru.
 */
data class VideoServer(
    val nomor: Int,
    val nama: String,
    val penyedia: String,
    val tersedia: Boolean,
    val streams: List<Stream> = emptyList(),
    val headers: Map<String, String> = emptyMap(),
    val subtitles: List<SubtitleTrack> = emptyList(),
)

/** Item anime generik — dipakai di grid mana pun (recent, ongoing, popular, search, genre, ...). */
data class Anime(
    val title: String,
    val slug: String,
    val poster: String? = null,
    val type: String? = null,
    val quality: String? = null,
    val status: String? = null,
    val score: String? = null,
    val episode: String? = null,
    val totalEpisodes: String? = null,
    val episodeSlug: String? = null,
    val source: String? = null,
    val relation: String? = null,
    /** `title_english` dari API; kosong bila judul itu tidak punya padanan English. */
    val titleEnglish: String? = null,
    val synopsis: String? = null,
    val genres: List<String> = emptyList(),
    val studio: String? = null,
    /** Tanggal rilis/tayang apa adanya dari API (sudah berupa teks siap tampil). */
    val tanggal: String? = null,
    /** `age_rating` bila ikut dikirim di daftar ("Rx: Hentai" = dewasa). */
    val ageRating: String? = null,
)

/** Gabungkan info lengkap dari [AnimeDetail] ke kartu anime (nilai yang sudah ada dipertahankan). */
fun Anime.dilengkapi(d: AnimeDetail): Anime = copy(
    poster = poster ?: d.poster,
    type = type ?: d.type,
    status = status ?: d.status,
    score = score ?: d.score,
    totalEpisodes = totalEpisodes ?: d.episodesTotal,
    titleEnglish = titleEnglish ?: d.titleEnglish,
    synopsis = synopsis ?: d.synopsis,
    genres = genres.ifEmpty { d.genres.map { it.name } },
    studio = studio ?: d.studio,
    tanggal = tanggal ?: d.aired?.substringBefore(" s/d")?.trim()?.takeIf { it.isNotBlank() && it != "?" },
    ageRating = ageRating ?: d.ageRating,
)

data class Episode(
    val title: String,
    val number: String?,
    val slug: String,
)

data class Genre(val name: String, val slug: String)

data class AnimeDetail(
    val title: String,
    val slug: String,
    val poster: String? = null,
    val japaneseTitle: String? = null,
    val titleEnglish: String? = null,
    val synopsis: String? = null,
    val score: String? = null,
    val status: String? = null,
    val type: String? = null,
    val episodesTotal: String? = null,
    val duration: String? = null,
    val season: String? = null,
    val studio: String? = null,
    val aired: String? = null,
    val country: String? = null,
    val adaptation: String? = null,
    val demographic: String? = null,
    val theme: String? = null,
    val quality: String? = null,
    val fansCount: String? = null,
    val ageRating: String? = null,
    val credit: String? = null,
    val source: String? = null,
    val animeId: String? = null,
    val batch: String? = null,
    val explicit: String? = null,
    val genres: List<Genre> = emptyList(),
    val episodes: List<Episode> = emptyList(),
    val related: List<Anime> = emptyList(),
    val recommendations: List<Anime> = emptyList(),
)

data class EpisodeDetail(
    val title: String,
    val episode: String?,
    val animeSlug: String?,
    val animeTitle: String?,
    val streams: List<Stream> = emptyList(),
    val downloads: List<DownloadQuality> = emptyList(),
    val nav: Nav? = null,
    /**
     * Header HTTP yang diminta API untuk episode ini (biasanya `Referer` + `User-Agent`).
     * Nilainya bisa berubah antar sumber, jadi dipakai pemutar kalau ada — kalau kosong,
     * pemutar jatuh ke User-Agent netral [ApiConfig.STREAM_FALLBACK_USER_AGENT] (tanpa nama
     * server video mana pun, karena nilai itu tidak boleh tertanam di APK).
     */
    val streamHeaders: Map<String, String> = emptyMap(),
    /** Semua server yang dikirim API untuk episode ini (kosong pada format lama). */
    val servers: List<VideoServer> = emptyList(),
    /** Nomor server yang sedang dipakai [streams]. */
    val serverTerpilih: Int = 1,
    /** Daftar track subtitle (`.vtt`/`.srt`) untuk server aktif. */
    val subtitles: List<SubtitleTrack> = emptyList(),
)

data class ScheduleDay(
    val day: String,
    val slug: String,
    val count: Int,
    val items: List<Anime>,
)

data class Page<T>(
    val items: List<T>,
    val page: Int,
    val totalPages: Int,
    val hasNext: Boolean,
)

/* --------------------------------------------------------------------------------------------
 * Parsing helpers. The VelyDocs API is tolerant with its JSON shapes (some fields appear only
 * for certain sources), so every accessor is defensive.
 * ------------------------------------------------------------------------------------------ */

internal fun JSONObject.optStr(key: String): String? =
    if (isNull(key)) null else optString(key).takeIf { it.isNotBlank() && it != "N/A" && it != "?" }

private fun JSONArray.jsonObjects(): List<JSONObject> =
    (0 until length()).mapNotNull { optJSONObject(it) }

internal fun parseAnime(o: JSONObject): Anime = Anime(
    title = o.optString("title"),
    slug = o.optString("slug").ifBlank { o.optString("anime_slug") },
    poster = normalisasiPoster(o.optStr("poster")),
    type = o.optStr("type"),
    // API baru memakai `format` (TV/Movie/ONA…) sebagai pengganti `quality`.
    quality = o.optStr("quality") ?: o.optStr("format"),
    status = o.optStr("status"),
    score = o.optStr("score"),
    episode = o.optStr("episode"),
    totalEpisodes = o.optStr("total_episodes"),
    episodeSlug = o.optStr("episode_slug"),
    source = o.optStr("source"),
    relation = o.optStr("relation"),
    titleEnglish = o.optStr("title_english"),
    synopsis = o.optStr("synopsis"),
    genres = parseNamaGenre(o.opt("genres") ?: o.opt("genre")),
    studio = o.optStr("studio") ?: o.optStr("studios"),
    // `aired` berbentuk "20 Jun 2026 s/d ?": yang ditampilkan hanya tanggal mulainya.
    tanggal = (o.optStr("aired") ?: o.optStr("released") ?: o.optStr("release_date")
        ?: o.optStr("start_date") ?: o.optStr("updated") ?: o.optStr("updated_at"))
        ?.substringBefore(" s/d")?.trim()?.takeIf { it.isNotBlank() && it != "?" },
    ageRating = o.optStr("age_rating"),
)

/** Genre bisa berupa array string, array objek `{name, slug}`, atau satu string dipisah koma. */
private fun parseNamaGenre(v: Any?): List<String> = when (v) {
    is JSONArray -> (0 until v.length()).mapNotNull { i ->
        when (val e = v.opt(i)) {
            is JSONObject -> e.optString("name").ifBlank { e.optString("slug") }
            is String -> e
            else -> null
        }?.trim()?.trimEnd(',')?.takeIf { it.isNotBlank() }
    }
    is String -> v.split(',').map { it.trim() }.filter { it.isNotBlank() }
    else -> emptyList()
}

internal fun parseAnimeList(a: JSONArray?): List<Anime> =
    a?.jsonObjects()?.map { parseAnime(it) } ?: emptyList()

/**
 * Genre dari API: bisa objek `{name, slug}` (bentuk lama) atau **string polos** (`"Action"`,
 * bentuk baru). Versi sebelumnya hanya membaca objek, sehingga genre berbentuk string terbuang
 * dan penyaring hentai — yang memeriksa genre halaman detail — tidak pernah menemukan apa pun.
 */
internal fun parseGenres(a: JSONArray?): List<Genre> =
    a?.let { arr ->
        (0 until arr.length()).mapNotNull { i ->
            when (val e = arr.opt(i)) {
                is JSONObject -> {
                    val n = e.optString("name").trim().trimEnd(',')
                    val sl = e.optString("slug").ifBlank { slugGenre(n) }
                    if (sl.isBlank()) null else Genre(n.ifBlank { sl }, sl)
                }
                is String -> {
                    val n = e.trim().trimEnd(',')
                    if (n.isBlank()) null else Genre(n, slugGenre(n))
                }
                else -> null
            }
        }
    } ?: emptyList()

/**
 * Genre dari kunci `genres`/`genre` dalam bentuk apa pun: array (objek atau string) **atau satu
 * string dipisah koma**. Dulu hanya array yang dibaca, jadi judul yang genrenya berupa teks
 * ("Action, Hentai") terbaca tanpa genre sama sekali dan lolos dari penyaring dewasa.
 */
internal fun parseGenresFleksibel(v: Any?): List<Genre> = when (v) {
    is JSONArray -> parseGenres(v)
    is String -> v.split(',', ';', '/').mapNotNull { n ->
        val bersih = n.trim()
        if (bersih.isBlank()) null else Genre(bersih, slugGenre(bersih))
    }
    else -> emptyList()
}

private fun slugGenre(nama: String): String =
    nama.trim().lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')

internal fun parseEpisodes(a: JSONArray?): List<Episode> =
    a?.jsonObjects()?.mapNotNull {
        val slug = it.optString("slug")
        if (slug.isBlank()) null
        else Episode(
            title = it.optString("title").ifBlank { "Episode" },
            number = it.optStr("episode_number") ?: it.optStr("episode"),
            slug = slug,
        )
    }?.distinctBy { it.slug }
        // Urutan episode **selalu** menaik (1, 2, 3, …). Sebagian sumber mengirim daftarnya
        // tidak beraturan, dan tanpa ini daftar episode di halaman detail, panel unduh, serta
        // pemutar bisa tampil acak.
        ?.sortedBy { nomorEpisode(it) }
        ?: emptyList()

/**
 * Nomor episode sebagai angka, untuk pengurutan.
 *
 * Dipakai angka pada field `number` lebih dulu; kalau kosong, angka **terakhir** di slug
 * (`5039__judul__episode-12` → 12). Episode yang nomornya tidak bisa dibaca ditaruh paling akhir
 * supaya tidak mengacak urutan yang sudah benar.
 */
internal fun nomorEpisode(ep: Episode): Int =
    ep.number?.filter { it.isDigit() }?.toIntOrNull()
        ?: Regex("(\\d+)(?!.*\\d)").find(ep.slug)?.groupValues?.get(1)?.toIntOrNull()
        ?: Int.MAX_VALUE

internal fun parseDetail(o: JSONObject): AnimeDetail = AnimeDetail(
    title = o.optString("title"),
    slug = o.optString("slug"),
    poster = normalisasiPoster(o.optStr("poster")),
    japaneseTitle = o.optStr("japanese_title"),
    titleEnglish = o.optStr("title_english"),
    synopsis = o.optStr("synopsis"),
    score = o.optStr("score"),
    status = o.optStr("status"),
    type = o.optStr("type"),
    episodesTotal = o.optStr("episodes_total") ?: o.optStr("total_episodes"),
    duration = o.optStr("duration"),
    season = o.optStr("season"),
    studio = o.optStr("studio"),
    aired = o.optStr("aired") ?: o.optStr("released"),
    country = o.optStr("country"),
    adaptation = o.optStr("adaptation"),
    demographic = o.optStr("demographic"),
    theme = o.optStr("theme"),
    quality = o.optStr("quality"),
    fansCount = o.optStr("fans_count"),
    ageRating = o.optStr("age_rating"),
    credit = o.optStr("credit"),
    source = o.optStr("source"),
    animeId = o.optStr("anime_id"),
    batch = o.optStr("batch"),
    explicit = o.optStr("explicit"),
    genres = parseGenresFleksibel(o.opt("genres") ?: o.opt("genre")),
    episodes = parseEpisodes(o.optJSONArray("episodes")),
    related = parseAnimeList(o.optJSONArray("related_anime")),
    recommendations = parseAnimeList(o.optJSONArray("recommendations")),
)

internal fun parseSubtitles(a: JSONArray?): List<SubtitleTrack> =
    a?.jsonObjects()?.mapNotNull { s ->
        val url = s.optString("url").ifBlank { s.optString("file") }.trim()
        if (url.isBlank()) return@mapNotNull null
        // Abaikan track thumbnails/sprites VTT yang bukan teks dialog.
        val kind = s.optString("kind").lowercase()
        if (kind == "thumbnails" || kind == "chapters") return@mapNotNull null
        val langRaw = s.optStr("lang") ?: s.optStr("language") ?: s.optStr("srclang") ?: ""
        val labelRaw = s.optStr("label") ?: s.optStr("title") ?: langRaw.ifBlank { "Subtitle" }
        val langNorm = when {
            langRaw.startsWith("id", true) || langRaw.contains("ind", true) || labelRaw.contains("indo", true) -> "id"
            langRaw.startsWith("en", true) || labelRaw.contains("eng", true) -> "en"
            langRaw.isNotBlank() -> langRaw.lowercase()
            else -> "und"
        }
        SubtitleTrack(
            url = url,
            label = labelRaw,
            lang = langNorm,
            isDefault = s.optBoolean("default", false) || s.optBoolean("is_default", false),
            headers = parseHeaders(s.optJSONObject("headers")),
        )
    }?.distinctBy { it.url } ?: emptyList()

internal fun parseStreams(a: JSONArray?): List<Stream> =
    a?.jsonObjects()?.mapNotNull {
        val url = it.optString("url").trim()
        if (url.isBlank()) null
        else Stream(
            url = url,
            quality = it.optStr("quality") ?: it.optStr("size") ?: if (url.contains(".m3u8", true)) "Auto (HLS)" else "Auto",
            type = it.optStr("type") ?: if (url.contains(".m3u8", true)) "hls" else "mp4",
            resolution = it.optStr("resolution"),
            headers = parseHeaders(it.optJSONObject("headers")),
            provider = it.optStr("provider") ?: it.optStr("server") ?: it.optStr("host") ?: "",
            subtitles = parseSubtitles(
                it.optJSONArray("subtitles") ?: it.optJSONArray("tracks") ?: it.optJSONArray("captions"),
            ),
        )
    }?.distinctBy { "${it.quality}|${it.url}" } ?: emptyList()

/** `stream_headers` — peta header HTTP yang diminta API (Referer/User-Agent). */
internal fun parseHeaders(o: JSONObject?): Map<String, String> {
    if (o == null) return emptyMap()
    return o.keys().asSequence().mapNotNull { key ->
        o.optString(key).takeIf { it.isNotBlank() }?.let { key to it }
    }.toMap()
}

internal fun parseDownloads(a: JSONArray?): List<DownloadQuality> =
    a?.jsonObjects()?.mapNotNull { g ->
        val q = g.optStr("quality") ?: return@mapNotNull null
        val links = g.optJSONArray("links")?.jsonObjects()?.mapNotNull {
            val u = it.optString("url")
            if (u.isBlank()) null else DownloadLink(u, it.optStr("host") ?: "Host")
        } ?: emptyList()
        if (links.isEmpty()) null else DownloadQuality(q, links)
    } ?: emptyList()

/**
 * Susun detail episode.
 *
 * Format baru VelyDocs: `servers[]` (tiap server membawa `streams[]` dan `headers` sendiri),
 * `downloads[]` datar (`server`, `provider`, `host`, `quality`, `url`), dan `episode` berupa objek.
 * Format lama (`streams` di tingkat atas, `download_qualities`, `stream_headers`) tetap dibaca.
 *
 * [serverPilihan] = server yang diminta pengguna; bila tidak tersedia/ tanpa stream, dipakai
 * `selected_server` dari API, lalu server pertama yang punya stream.
 */
internal fun parseEpisodeDetail(o: JSONObject, serverPilihan: Int? = null): EpisodeDetail {
    val navObj = o.optJSONObject("navigation")
    val epObj = o.optJSONObject("episode")
    val animeObj = o.optJSONObject("anime")

    val topSubtitles = parseSubtitles(
        o.optJSONArray("subtitles") ?: o.optJSONArray("tracks") ?: o.optJSONArray("captions"),
    )

    val servers = o.optJSONArray("servers")?.jsonObjects()?.mapIndexed { i, sv ->
        val svSubs = parseSubtitles(
            sv.optJSONArray("subtitles") ?: sv.optJSONArray("tracks") ?: sv.optJSONArray("captions"),
        )
        VideoServer(
            nomor = sv.optInt("server", i + 1),
            nama = sv.optStr("name") ?: "Server ${i + 1}",
            penyedia = sv.optStr("provider") ?: sv.optStr("name") ?: "",
            tersedia = sv.optBoolean("available", true),
            streams = parseStreams(sv.optJSONArray("streams")),
            headers = parseHeaders(sv.optJSONObject("headers")),
            subtitles = svSubs.ifEmpty { topSubtitles },
        )
    }.orEmpty()

    val dipakai: VideoServer? = servers.firstOrNull { it.nomor == serverPilihan && it.streams.isNotEmpty() }
        ?: servers.firstOrNull { it.nomor == o.optInt("selected_server", -1) && it.streams.isNotEmpty() }
        ?: servers.firstOrNull { it.streams.isNotEmpty() }

    val judulEpisode = o.optString("title")
    val judulAnime = animeObj?.optStr("title")?.takeIf { it != judulEpisode }
    val streamList = dipakai?.streams ?: parseStreams(o.optJSONArray("streams"))
    val subsAktif = dipakai?.subtitles?.ifEmpty { null }
        ?: streamList.firstOrNull { it.subtitles.isNotEmpty() }?.subtitles
        ?: topSubtitles
    return EpisodeDetail(
        title = judulEpisode,
        episode = epObj?.optStr("number") ?: o.optStr("episode"),
        animeSlug = animeObj?.optStr("slug"),
        animeTitle = judulAnime,
        streams = streamList,
        downloads = parseDownloadsDatar(o.optJSONArray("downloads"))
            .ifEmpty { parseDownloads(o.optJSONArray("download_qualities")) },
        nav = navObj?.let { Nav(it.optStr("prev_episode"), it.optStr("next_episode")) },
        streamHeaders = dipakai?.headers?.takeIf { it.isNotEmpty() }
            ?: parseHeaders(o.optJSONObject("stream_headers")),
        servers = servers,
        serverTerpilih = dipakai?.nomor ?: 1,
        subtitles = subsAktif,
    )
}

/** `downloads[]` datar → dikelompokkan per kualitas, tiap host jadi satu link. */
internal fun parseDownloadsDatar(a: JSONArray?): List<DownloadQuality> {
    val baris = a?.jsonObjects().orEmpty()
    return baris.groupBy { it.optStr("quality") ?: "" }
        .mapNotNull { (q, items) ->
            if (q.isBlank()) return@mapNotNull null
            val links = items.mapNotNull {
                val u = it.optString("url")
                if (u.isBlank()) null else DownloadLink(u, it.optStr("host") ?: "Host")
            }
            if (links.isEmpty()) null else DownloadQuality(q, links)
        }
}

internal fun parseSchedule(a: JSONArray?): List<ScheduleDay> =
    a?.jsonObjects()?.mapNotNull { d ->
        val day = d.optString("day").ifBlank { return@mapNotNull null }
        ScheduleDay(
            day = day,
            slug = d.optString("day_slug"),
            count = d.optInt("count", 0),
            items = parseAnimeList(d.optJSONArray("items")),
        )
    } ?: emptyList()

/**
 * Satu baris Leaderboard Donatur Saweria.
 *
 * `total` adalah akumulasi **seluruh** donasi tertaut milik akun itu; donasi ulang menambah total.
 * `userId` terisi hanya bila nama donatur bisa dipetakan ke akun Kyora — kalau tidak, kartu
 * tetap tampil memakai inisial nama donatur.
 */
data class DonationLeaderEntry(
    val rank: Int,
    val donorName: String,
    val total: Long,
    val count: Int,
    val lastDonationAt: Long = 0L,
    val lastMessage: String = "",
    val userId: String = "",
    val avatarUrl: String = "",
    val publicId: String = "",
) {
    val initials: String
        get() = donorName.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .take(2)
            .map { it.first().uppercaseChar() }
            .joinToString("")
            .ifBlank { "?" }

    companion object {
        fun from(o: JSONObject): DonationLeaderEntry = DonationLeaderEntry(
            rank = o.optInt("rank"),
            donorName = o.optString("donor_name").ifBlank { "Donatur" },
            total = o.optLong("total"),
            count = o.optInt("count"),
            lastDonationAt = o.optLong("last_donation_at"),
            lastMessage = o.optString("last_message"),
            userId = o.optString("user_id"),
            avatarUrl = o.optString("avatar_url"),
            publicId = o.optString("public_id"),
        )
    }
}

/**
 * Satu baris **Leaderboard Level** (peringkat XP tontonan).
 *
 * `level` dan `tier` dihitung server dari XP dengan aturan yang sama seperti [XpStore]:
 * `level = xp / 1000 + 1`, tier mengikuti [XpStore.BATAS_TIER]. Akun Developer utama tidak
 * pernah dikirim server, jadi daftar ini murni penonton.
 */
data class LevelLeaderEntry(
    val rank: Int,
    val userId: String = "",
    val username: String,
    val avatarUrl: String = "",
    val publicId: String = "",
    val xp: Long = 0L,
    val level: Int = 1,
    val tier: String = "Stone",
    val tierIndex: Int = 0,
    val role: String = "member",
    val tag: String = "",
    val adminTagStyle: String = "",
    val devTagStyle: String = "",
    val avatarFrame: String = "",
) {
    companion object {
        fun from(o: JSONObject): LevelLeaderEntry = LevelLeaderEntry(
            rank = o.optInt("rank"),
            userId = o.optString("user_id"),
            username = o.optString("username").ifBlank { "Penonton" },
            avatarUrl = o.optString("avatar_url"),
            publicId = o.optString("public_id"),
            xp = o.optLong("xp"),
            level = o.optInt("level", 1),
            tier = o.optString("tier").ifBlank { "Stone" },
            tierIndex = o.optInt("tier_index"),
            role = o.optString("role", "member"),
            tag = o.optString("tag"),
            adminTagStyle = o.optString("admin_tag_style"),
            devTagStyle = o.optString("dev_tag_style"),
            avatarFrame = o.optString("avatar_frame"),
        ).also { e -> LencanaClanStore.catatDariJson(e.userId, o) }
    }
}

/**
 * Satu baris **Leaderboard Giveaway** — peringkat pemberi gift/giveaway Premium.
 *
 * [totalDays] = total hari Premium yang benar-benar diterima orang lain (dihitung server dari
 * gift langsung + klaim giveaway; slot yang tidak diklaim tidak ikut). Seperti papan Level,
 * akun Developer utama tidak pernah dikirim server dan email tidak pernah ikut.
 */
data class GiveawayLeaderEntry(
    val rank: Int,
    val userId: String = "",
    val username: String,
    val avatarUrl: String = "",
    val publicId: String = "",
    val totalDays: Int = 0,
    /** Jumlah penerima (klaim giveaway + gift langsung). */
    val recipients: Int = 0,
    /** Berapa gift/giveaway yang sudah diklaim minimal satu orang. */
    val giveawayCount: Int = 0,
    val role: String = "member",
    val tag: String = "",
    val adminTagStyle: String = "",
    val devTagStyle: String = "",
    val avatarFrame: String = "",
) {
    companion object {
        fun from(o: JSONObject): GiveawayLeaderEntry = GiveawayLeaderEntry(
            rank = o.optInt("rank"),
            userId = o.optString("user_id"),
            username = o.optString("username").ifBlank { "Penonton" },
            avatarUrl = o.optString("avatar_url"),
            publicId = o.optString("public_id"),
            totalDays = o.optInt("total_days"),
            recipients = o.optInt("recipients"),
            giveawayCount = o.optInt("giveaway_count"),
            role = o.optString("role", "member"),
            tag = o.optString("tag"),
            adminTagStyle = o.optString("admin_tag_style"),
            devTagStyle = o.optString("dev_tag_style"),
            avatarFrame = o.optString("avatar_frame"),
        ).also { e -> LencanaClanStore.catatDariJson(e.userId, o) }
    }
}
