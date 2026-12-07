package com.kyora.app.data

import kotlin.math.abs

/** Angka kualitas dari label ("360p" → 360) atau, kalau kosong, dari resolusi ("1280x720" → 720). */
private fun angkaKualitas(s: Stream): Int? =
    angkaKualitas(s.quality) ?: angkaKualitas(s.resolution?.substringAfterLast('x'))

private fun angkaKualitas(label: String?): Int? =
    label?.filter { it.isDigit() }?.takeIf { it.isNotEmpty() }?.toIntOrNull()

/** Kualitas bawaan bila pilihan pengguna bukan angka (mis. "auto"). */
private const val KUALITAS_BAWAAN = 720

/**
 * Urutan keunggulan stream untuk target [target]: yang persis sama dulu, lalu yang paling dekat;
 * saat sama-sama dekat, yang lebih rendah menang (lebih hemat kuota daripada naik).
 */
private fun jarak(stream: Stream, target: Int): Pair<Int, Int> {
    val angka = angkaKualitas(stream) ?: return Int.MAX_VALUE to 0
    return abs(angka - target) to (if (angka > target) 1 else 0)
}

/**
 * Memilih satu stream dari [streams] sesuai kualitas yang disukai pengguna.
 *
 * Kualitas dibandingkan sebagai **angka**, jadi "360", "360p", dan resolusi "640x360" dianggap
 * sama. Kalau kualitas itu tidak ada, dipakai yang terdekat. Mengembalikan null kalau kosong.
 */
fun pilihStreamUntukKualitas(streams: List<Stream>, preferredQuality: String?): Stream? {
    val target = angkaKualitas(preferredQuality) ?: KUALITAS_BAWAAN
    return streams.minWithOrNull(
        compareBy<Stream>({ jarak(it, target).first }, { jarak(it, target).second }),
    )
}

/**
 * Menentukan server + stream awal untuk sebuah episode.
 *
 * 1. Server dicoba mulai dari [preferredServer], lalu yang bernomor paling dekat — di atas
 *    maupun di bawah — dan hanya yang tersedia serta punya stream.
 * 2. Server pertama yang memuat kualitas **persis** seperti pilihan pengguna dipakai.
 * 3. Baru kalau tidak ada satu server pun yang punya kualitas itu, dipakai kualitas terdekat
 *    (lihat [pilihStreamUntukKualitas]) dari server yang paling dekat dengan pilihan.
 */
fun pilihResolusiDanServer(
    ep: EpisodeDetail,
    preferredQuality: String?,
    preferredServer: Int,
): Pair<EpisodeDetail, Stream?> {
    val urutan = ep.servers
        .filter { it.tersedia && it.streams.isNotEmpty() }
        .sortedWith(compareBy({ abs(it.nomor - preferredServer) }, { it.nomor }))

    // Format lama / tidak ada server layak: pakai stream bawaan respons.
    if (urutan.isEmpty()) {
        return ep to pilihStreamUntukKualitas(ep.streams, preferredQuality)
    }

    val target = angkaKualitas(preferredQuality) ?: KUALITAS_BAWAAN

    val (server, stream) = urutan.firstNotNullOfOrNull { sv ->
        sv.streams.firstOrNull { angkaKualitas(it) == target }?.let { sv to it }
    } ?: urutan
        .flatMap { sv -> sv.streams.map { sv to it } }
        .minWithOrNull(
            compareBy<Pair<VideoServer, Stream>>(
                { jarak(it.second, target).first },
                { jarak(it.second, target).second },
            ),
        )!!

    val episode = if (server.nomor == ep.serverTerpilih && server.streams == ep.streams) {
        ep
    } else {
        ep.copy(
            streams = server.streams,
            streamHeaders = server.headers.ifEmpty { ep.streamHeaders },
            serverTerpilih = server.nomor,
        )
    }
    return episode to stream
}
