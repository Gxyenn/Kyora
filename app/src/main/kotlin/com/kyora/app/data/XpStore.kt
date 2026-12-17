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
data class HasilXp(val tambah: Int, val total: Long, val dariGift: Boolean = false, val kyrstal: Int = 0) {
    val level: Int get() = XpStore.level(total)
    val naikLevel: Boolean get() = level > XpStore.level(total - tambah)

    /** Berapa level yang naik sekaligus (bonus giveaway bisa menaikkan banyak level). */
    val levelNaik: Int get() = level - XpStore.level(total - tambah)

    /** True bila level baru ini membuka tier (judul + logo) yang lebih tinggi. */
    val naikTier: Boolean get() = XpStore.indeksTier(level) > XpStore.indeksTier(XpStore.level(total - tambah))
}

/**
 * XP & level. Angka resminya ada di server; di sini hanya cache dan penghitung detik tontonan.
 * 1.000 XP = 1 level, mulai dari level 1.
 */
object XpStore {
    const val XP_PER_LEVEL = 1000L

    /**
     * Kyrstal tiap naik 1 level — SAMA untuk tonton dan bonus gift/giveaway. Nilai resminya dari
     * server (Panel VPS → Hadiah naik level); ini hanya cache, bawaan 40.
     */
    var kyrstalPerLevel: Int = 40

    /** Bonus XP PEMBERI per 1 hari Premium (level × 1.000). Cache dari server, bawaan 3 level. */
    var xpGiftPerHari: Int = 3000

    /** 100 XP per menit tonton (sama dengan fungsi `kyora_add_xp` di server). */
    const val XP_PER_MENIT = 100L
    private const val MIN_DETIK_POPUP = 60

    fun level(xp: Long): Int = (xp / XP_PER_LEVEL).toInt() + 1

    /**
     * Level pertama tiap tier: Stone, Bronze, Silver, Gold, Emerald, Sapphire, Amethyst,
     * Ruby Star, Celestial, Eternal. Tier terakhir terbuka selamanya (tanpa batas atas).
     */
    val BATAS_TIER = intArrayOf(1, 50, 100, 400, 1500, 5500, 10_000, 25_000, 75_000, 150_000)

    /** Indeks tier (0 = Stone … 9 = Eternal) untuk sebuah level. */
    fun indeksTier(level: Int): Int {
        var hasil = 0
        for (i in BATAS_TIER.indices) if (level >= BATAS_TIER[i]) hasil = i
        return hasil
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val repo get() = KyoraApplication.repo

    private val peta = mutableStateMapOf<String, Long>()
    private val diambil = HashMap<String, Long>()
    private val antrean = LinkedHashSet<String>()
    private var pengambilanJalan = false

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

    /** Ambil ulang XP satu pengguna sekarang juga (mis. setelah klaim bonus giveaway). */
    fun segarkan(userId: String) {
        if (userId.isBlank()) return
        diambil.remove(userId)
        minta(userId)
    }

    /**
     * Bonus XP gift/giveaway untuk PEMBERI sudah dicatat server. Ambil XP terbaru lalu tampilkan
     * popup naik level versi gift. [bonus] = XP yang dijanjikan (hari × 3.000). Akun owner
     * levelnya tetap di server, jadi tidak diberi popup.
     */
    fun catatBonusGift(bonus: Long) {
        val uid = repo.myId
        if (uid.isBlank() || bonus <= 0) return
        if (AccountConfig.isOwner(repo.currentUser?.email.orEmpty())) return
        scope.launch {
            repo.cloud.xpBanyak(listOf(uid)).onSuccess { m ->
                val total = m[uid] ?: return@onSuccess
                peta[uid] = total
                diambil[uid] = System.currentTimeMillis()
                val kyrstal = ((bonus / XP_PER_LEVEL) * kyrstalPerLevel).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
                val hasil = HasilXp(bonus.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(), total, dariGift = true, kyrstal = kyrstal)
                if (hasil.naikLevel && (repo.popupLevel || repo.popupXp)) popup = hasil
            }
        }
    }

    /** Detik tontonan yang belum pernah ditampilkan lewat popup. */
    private var detikBelumPopup = 0

    /** Hasil yang sudah diterima server tetapi menunggu pemutar (termasuk mini player) ditutup. */
    private var menunggu by mutableStateOf<HasilXp?>(null)

    /**
     * Dipanggil tiap satu detik video benar-benar diputar — di layar Tonton MAUPUN di mini player,
     * karena penghitungnya dipasang di level aplikasi, bukan di satu layar.
     */
    fun catatDetik() {
        val uid = repo.myId
        if (uid.isBlank()) return
        detikBelumPopup++
        repo.setXpTertunda(uid, repo.xpTertunda(uid) + 1)
    }

    /**
     * Kirim detik yang terkumpul ke server, lalu putuskan apakah popup boleh tampil.
     *
     * Popup TIDAK muncul per menit. Ia hanya muncul:
     *  - [segera] = true: saat pindah ke episode berikutnya (pemutar masih berjalan), atau
     *  - saat pemutar benar-benar tertutup (layar Tonton ditinggalkan DAN mini player sudah
     *    ditutup). Meninggalkan layar Tonton dengan mini player yang masih jalan tidak memicunya.
     * Syaratnya sama: sudah menonton minimal satu menit sejak popup terakhir.
     */
    fun selesaiSesi(segera: Boolean = false) {
        val uid = repo.myId
        if (uid.isBlank()) return
        val detik = repo.xpTertunda(uid)
        if (detik < 10) {
            tampilkanBilaBoleh(segera)
            return
        }
        repo.setXpTertunda(uid, 0)
        scope.launch {
            repo.cloud.xpTambah(detik)
                .onSuccess { hasil ->
                    peta[uid] = hasil.total
                    if (hasil.tambah > 0) {
                        val lama = menunggu
                        menunggu = HasilXp((lama?.tambah ?: 0) + hasil.tambah, hasil.total, kyrstal = (lama?.kyrstal ?: 0) + hasil.kyrstal)
                    }
                    tampilkanBilaBoleh(segera)
                }
                // Gagal (mis. tanpa internet): detiknya disimpan untuk dicoba lagi.
                .onFailure { repo.setXpTertunda(uid, repo.xpTertunda(uid) + detik) }
        }
    }

    private fun tampilkanBilaBoleh(segera: Boolean) {
        val m = menunggu ?: return
        if (detikBelumPopup < MIN_DETIK_POPUP) return
        val pemutarTutup = com.kyora.app.player.PlayerHub.nowPlaying == null
        if (!segera && !pemutarTutup) return
        menunggu = null
        detikBelumPopup = 0
        val boleh = if (m.naikLevel) repo.popupLevel || repo.popupXp else repo.popupXp
        if (boleh) popup = m
    }
}
