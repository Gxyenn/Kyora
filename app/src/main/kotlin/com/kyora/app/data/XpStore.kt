package com.kyora.app.data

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

/** Hasil satu sesi tontonan, untuk popup. */
data class HasilXp(val tambah: Int, val total: Long) {
    val level: Int get() = XpStore.level(total)
    val naikLevel: Boolean get() = level > XpStore.level(total - tambah)
}

/**
 * XP & level. Angka resminya ada di server; di sini hanya cache dan penghitung detik tontonan.
 * 1.000 XP = 1 level, mulai dari level 1.
 */
object XpStore {
    const val XP_PER_LEVEL = 1000L
    private const val MIN_DETIK_POPUP = 60

    fun level(xp: Long): Int = (xp / XP_PER_LEVEL).toInt() + 1

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val repo get() = KyoraApplication.repo

    private val peta = mutableStateMapOf<String, Long>()
    private val diambil = HashMap<String, Long>()
    private val antrean = LinkedHashSet<String>()
    private var pengambilanJalan = false
    private var detikSesi = 0

    /** Popup yang menunggu ditampilkan. */
    var popup by mutableStateOf<HasilXp?>(null)

    operator fun get(userId: String): Long? = if (userId.isBlank()) null else peta[userId]

    /** Minta XP seorang pengguna. Permintaan dikumpulkan dulu supaya daftar panjang jadi satu panggilan. */
    fun minta(userId: String) {
        if (userId.isBlank()) return
        if (System.currentTimeMillis() - (diambil[userId] ?: 0L) < 5 * 60_000L) return
        antrean.add(userId)
        if (pengambilanJalan) return
        pengambilanJalan = true
        scope.launch {
            try {
                delay(350)
                while (antrean.isNotEmpty()) {
                    val ids = antrean.take(50)
                    antrean.removeAll(ids.toSet())
                    val waktu = System.currentTimeMillis()
                    ids.forEach { diambil[it] = waktu }
                    repo.cloud.xpBanyak(ids).onSuccess { peta.putAll(it) }
                }
            } finally {
                pengambilanJalan = false
            }
        }
    }

    /** Dipanggil tiap satu detik video benar-benar diputar. */
    fun catatDetik() {
        val uid = repo.myId
        if (uid.isBlank()) return
        detikSesi++
        repo.setXpTertunda(uid, repo.xpTertunda(uid) + 1)
    }

    /**
     * Dipanggil saat pengguna keluar dari pemutar (bukan saat pindah episode).
     * Popup hanya muncul bila sesi ini lebih dari satu menit.
     */
    fun selesaiSesi() {
        val lamaSesi = detikSesi
        detikSesi = 0
        val uid = repo.myId
        if (uid.isBlank()) return
        val detik = repo.xpTertunda(uid)
        if (detik < 10) return
        repo.setXpTertunda(uid, 0)
        scope.launch {
            repo.cloud.xpTambah(detik)
                .onSuccess { hasil ->
                    peta[uid] = hasil.total
                    if (lamaSesi >= MIN_DETIK_POPUP && hasil.tambah > 0) {
                        val boleh = if (hasil.naikLevel) repo.popupLevel || repo.popupXp else repo.popupXp
                        if (boleh) popup = hasil
                    }
                }
                // Gagal (mis. tanpa internet): detiknya disimpan untuk dicoba lagi.
                .onFailure { repo.setXpTertunda(uid, repo.xpTertunda(uid) + detik) }
        }
    }
}
