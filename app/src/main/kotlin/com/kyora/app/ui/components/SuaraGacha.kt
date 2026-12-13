package com.kyora.app.ui.components

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.kyora.app.R

/** Sound effect gacha. Panggil [lepas] saat layar ditutup. */
class SuaraGacha(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("kyora_gacha", Context.MODE_PRIVATE)
    private val pool = SoundPool.Builder()
        .setMaxStreams(4)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()

    private val pukulan = pool.load(context, R.raw.gacha_pukul, 1)
    private val isi = pool.load(context, R.raw.gacha_isi, 1)
    private val ledak = pool.load(context, R.raw.gacha_ledak, 1)
    private val buka = pool.load(context, R.raw.gacha_buka, 1)
    private val epik = pool.load(context, R.raw.gacha_epik, 1)
    private val legendaris = pool.load(context, R.raw.gacha_legendaris, 1)

    var senyap: Boolean = prefs.getBoolean("senyap", false)
        set(value) {
            field = value
            prefs.edit().putBoolean("senyap", value).apply()
            if (value) pool.autoPause() else pool.autoResume()
        }

    private var aliranIsi = 0

    private fun putar(id: Int): Int = if (senyap) 0 else pool.play(id, 1f, 1f, 1, 0, 1f)

    fun mulaiIsi() { aliranIsi = putar(isi) }
    fun hentikanIsi() { pool.stop(aliranIsi) }
    fun pukul() { putar(pukulan) }
    fun ledakan() { putar(ledak) }
    fun kartu() { putar(buka) }
    fun kartuEpik() { putar(epik) }
    fun kartuLegendaris() { putar(legendaris) }
    fun lepas() { pool.release() }
}
