package com.kyora.app.data

/**
 * Memilih satu stream dari [streams] sesuai kualitas yang disukai pengguna.
 *
 * Urutan: kualitas yang cocok persis → 720p → stream pertama yang ada.
 * Mengembalikan null kalau daftarnya kosong.
 */
fun pilihStreamUntukKualitas(streams: List<Stream>, preferredQuality: String?): Stream? =
    streams.firstOrNull { preferredQuality != null && it.quality.equals(preferredQuality, true) }
        ?: streams.firstOrNull { it.quality == "720p" }
        ?: streams.firstOrNull()

/**
 * Menentukan server + stream awal untuk sebuah episode.
 *
 * - Kalau server pilihan pengguna ([preferredServer]) tersedia dan punya stream, tetapi respons
 *   memuat server lain, episode dialihkan ke server pilihan itu.
 * - Kalau respons tidak punya stream sama sekali, dipakai server pertama yang tersedia.
 * - Selain itu episode dipakai apa adanya.
 *
 * Stream-nya sendiri dipilih lewat [pilihStreamUntukKualitas].
 */
fun pilihResolusiDanServer(
    ep: EpisodeDetail,
    preferredQuality: String?,
    preferredServer: Int,
): Pair<EpisodeDetail, Stream?> {
    val layak = ep.servers.filter { it.tersedia && it.streams.isNotEmpty() }

    val server = layak.firstOrNull { it.nomor == preferredServer }
        ?.takeIf { it.nomor != ep.serverTerpilih }
        ?: layak.firstOrNull().takeIf { ep.streams.isEmpty() }

    val episode = if (server == null) {
        ep
    } else {
        ep.copy(
            streams = server.streams,
            streamHeaders = server.headers.ifEmpty { ep.streamHeaders },
            serverTerpilih = server.nomor,
        )
    }
    return episode to pilihStreamUntukKualitas(episode.streams, preferredQuality)
}
