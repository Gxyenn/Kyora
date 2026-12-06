package com.kyora.app.data

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.kyora.app.KyoraApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Judul English (opsional, bisa dimatikan di Pengaturan).
 *
 * Situs sumber hanya punya judul romaji, jadi judul English dicari lewat AniList lalu disimpan
 * di perangkat. Judul yang tidak punya padanan English tersimpan sebagai kosong supaya tidak
 * dicari berulang; tampilannya otomatis kembali ke judul asli.
 */
object JudulEnglish {
    private val repo get() = KyoraApplication.repo
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val http = OkHttpClient.Builder()
        .callTimeout(10, TimeUnit.SECONDS)
        .build()

    /** Saklar dari Pengaturan; state Compose supaya layar langsung berganti saat diubah. */
    private var aktifState by mutableStateOf(KyoraApplication.repo.judulEnglish)
    val aktif: Boolean get() = aktifState

    private val cache = mutableStateMapOf<String, String>()
    private val diminta = HashSet<String>()
    private val antrean = LinkedHashSet<String>()
    private var pekerjaJalan = false

    fun setAktif(nilai: Boolean) {
        aktifState = nilai
        repo.judulEnglish = nilai
    }

    private fun kunci(judul: String) = bersihkan(judul).lowercase()

    /** Buang embel-embel situs yang mengganggu pencarian ("Subtitle Indonesia", "Sub Indo", dst). */
    private fun bersihkan(judul: String): String =
        judul.replace(Regex("(?i)\\b(subtitle\\s+indonesia|sub\\s*indo|batch|bd|480p|720p|1080p)\\b"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    /** Judul untuk ditampilkan: English bila saklar aktif dan ada padanannya, jika tidak yang asli. */
    fun tampil(judul: String): String {
        if (!aktifState || judul.isBlank()) return judul
        val k = kunci(judul)
        cache[k]?.let { return it.ifBlank { judul } }
        repo.judulEnPrefs.getString(k, null)?.let { cache[k] = it; return it.ifBlank { judul } }
        minta(judul)
        return judul
    }

    private fun minta(judul: String) {
        val k = kunci(judul)
        if (!diminta.add(k)) return
        antrean.add(judul)
        if (pekerjaJalan) return
        pekerjaJalan = true
        scope.launch {
            try {
                while (true) {
                    val j = synchronized(antrean) { antrean.firstOrNull()?.also { antrean.remove(it) } } ?: break
                    val hasil = runCatching { cari(bersihkan(j)) }
                    val en = hasil.getOrNull()
                    if (hasil.isSuccess) {
                        val kk = kunci(j)
                        repo.judulEnPrefs.edit().putString(kk, en.orEmpty()).apply()
                        cache[kk] = en.orEmpty()
                    } else {
                        // Gagal (mis. tanpa internet): boleh dicoba lagi lain kali.
                        diminta.remove(kunci(j))
                    }
                    delay(700) // di bawah batas AniList (90 permintaan/menit)
                }
            } finally {
                pekerjaJalan = false
            }
        }
    }

    private fun cari(judul: String): String? {
        if (judul.isBlank()) return null
        val badan = JSONObject()
            .put("query", "query(\$s:String){Media(search:\$s,type:ANIME){title{english}}}")
            .put("variables", JSONObject().put("s", judul))
            .toString()
            .toRequestBody("application/json".toMediaType())
        val req = Request.Builder().url("https://graphql.anilist.co").post(badan).build()
        http.newCall(req).execute().use { r ->
            if (r.code == 404) return null // tidak ditemukan: simpan sebagai "tidak ada"
            if (!r.isSuccessful) error("HTTP ${r.code}")
            val en = JSONObject(r.body?.string().orEmpty())
                .optJSONObject("data")?.optJSONObject("Media")?.optJSONObject("title")
                ?.optString("english").orEmpty()
            return en.takeIf { it.isNotBlank() && it != "null" }
        }
    }
}

/** Pakai di dalam Text(...) untuk judul anime. */
@Composable
fun judulTampil(judul: String): String = JudulEnglish.tampil(judul)
