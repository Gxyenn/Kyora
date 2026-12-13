package com.kyora.app.ui.components

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.kyora.app.R

/** Sound effect gacha. Panggil [lepas] saat layar ditutup. */
class SuaraGacha(context: Context) {
    private val pool = SoundPool.Builder()
        .setMaxStreams(4)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()

    private val isi = pool.load(context, R.raw.gacha_isi, 1)
    private val ledak = pool.load(context, R.raw.gacha_ledak, 1)
    private val buka = pool.load(context, R.raw.gacha_buka, 1)
    private val epik = pool.load(context, R.raw.gacha_epik, 1)
    private val legendaris = pool.load(context, R.raw.gacha_legendaris, 1)

    private val angin = pool.load(context, R.raw.gacha_angin, 1)
    private val sampelKepak = pool.load(context, R.raw.gacha_kepak, 1)

    private var aliranIsi = 0
    private var aliranAngin = 0

    private fun putar(id: Int): Int = pool.play(id, 1f, 1f, 1, 0, 1f)

    fun mulaiIsi() { aliranIsi = putar(isi) }
    fun hentikanIsi() { pool.stop(aliranIsi) }
    fun ledakan() { putar(ledak) }
    fun kartu() { putar(buka) }
    fun kartuEpik() { putar(epik) }
    fun kartuLegendaris() { putar(legendaris) }
    /** Desir angin berulang untuk border Imortal; matikan dengan [hentikanAngin]. */
    fun mulaiAngin() { hentikanAngin(); aliranAngin = pool.play(angin, 1f, 1f, 2, -1, 1f) }
    fun hentikanAngin() { pool.stop(aliranAngin) }
    /** Satu kibasan sayap Imortal; dipanggil tiap sayap mengepak (lihat `onKepak` di BingkaiAvatar). */
    fun kepak() { pool.play(sampelKepak, 0.9f, 0.9f, 1, 0, 1f) }
    fun lepas() { pool.release() }
}
