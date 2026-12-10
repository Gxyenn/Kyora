package com.kyora.app.data

import org.json.JSONArray
import org.json.JSONObject

/** Jumlah suara per pilihan + pilihan milikku (-1 = belum memilih). */
data class HasilPoll(val counts: List<Int> = emptyList(), val mine: Int = -1)

/**
 * Polling di channel Pengumuman. Disimpan sebagai isi pesan: `#poll {"q":"…","o":["…","…"]}`.
 * Suara disimpan server di tabel `global_poll_votes`.
 */
data class Polling(val pertanyaan: String, val opsi: List<String>) {
    fun keBody(): String = "#poll " + JSONObject()
        .put("q", pertanyaan.trim())
        .put("o", JSONArray(opsi.map { it.trim() }))
        .toString()

    companion object {
        fun dari(body: String): Polling? {
            val t = body.trim()
            if (!t.startsWith("#poll ")) return null
            return runCatching {
                val o = JSONObject(t.removePrefix("#poll "))
                val arr = o.getJSONArray("o")
                Polling(o.optString("q"), (0 until arr.length()).map { arr.optString(it) })
            }.getOrNull()?.takeIf { it.pertanyaan.isNotBlank() && it.opsi.size >= 2 }
        }
    }
}
