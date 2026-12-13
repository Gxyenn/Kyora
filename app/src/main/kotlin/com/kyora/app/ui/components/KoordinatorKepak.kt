package com.kyora.app.ui.components

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.SystemClock
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import com.kyora.app.R
import com.kyora.app.player.PlayerHub
import androidx.media3.common.Player

/**
 * Pengatur bunyi kibasan sayap border Imortal di **semua** tempat bingkai itu tampil (chat, komentar,
 * profil, popup gacha). Tiap bingkai Imortal yang beranimasi mendaftar di sini dan melapor tiap kali
 * sayapnya mengibas; koordinator memutuskan apakah kibasan itu boleh berbunyi:
 *
 *  • **Satu suara saja**: dari semua bingkai yang terlihat, hanya yang paling menonjol (ukuran foto
 *    terbesar; sama besar → yang paling baru muncul) yang berbunyi. Puluhan avatar Imortal di satu
 *    layar tidak jadi bising, dan pratinjau + kartu di popup yang sama tidak berbunyi dobel.
 *  • **Yang tak terlihat diam**: bingkai yang terpangkas/tergulir keluar layar (mis. chat lama yang
 *    sudah tertimbun) atau yang layarnya sedang tidak aktif (aplikasi di latar) tidak berbunyi.
 *    Keterlihatan dihitung SAAT kibasan terjadi, jadi akurat walau daftar sedang digulir.
 *  • **Volume nyaris seragam**: foto kecil di chat hanya sedikit lebih pelan dari pratinjau besar.
 *  • **Diam selama video berjalan**: bunyi baru terdengar lagi saat video dijeda, selesai, atau ditutup.
 *  • **Jeda minimum** antarbunyi, jadi dua kibasan yang nyaris bersamaan tetap terdengar sebagai satu.
 *
 * Semua dipanggil dari thread utama (Compose), jadi tanpa penguncian.
 */
object KoordinatorKepak {
    private class Entri(var ukuranDp: Float, val urut: Long) {
        var koordinat: LayoutCoordinates? = null
        var aktif: Boolean = true
    }

    private val daftar = LinkedHashMap<Any, Entri>()
    private var urutan = 0L
    private var terakhirMs = 0L
    private var pool: SoundPool? = null
    private var sampel = 0
    private var siap = false

    /** Minimal sebagian ini dari kotak bingkai harus terlihat agar dianggap "tampil". */
    private const val MIN_TERLIHAT = 0.6f
    private const val JEDA_MS = 450L

    private fun siapkan(context: Context) {
        if (pool != null) return
        val p = SoundPool.Builder()
            .setMaxStreams(2)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .build()
        // Putar hanya setelah sampel selesai dimuat (memutar sebelum siap = senyap).
        p.setOnLoadCompleteListener { _, _, status -> if (status == 0) siap = true }
        sampel = p.load(context.applicationContext, R.raw.gacha_kepak, 1)
        pool = p
    }

    fun daftarkan(kunci: Any, context: Context, ukuranDp: Float) {
        siapkan(context)
        daftar[kunci] = Entri(ukuranDp, ++urutan)
    }

    fun perbarui(kunci: Any, ukuranDp: Float, koordinat: LayoutCoordinates) {
        daftar[kunci]?.let { it.ukuranDp = ukuranDp; it.koordinat = koordinat }
    }

    /** Layar pemilik bingkai sedang aktif (RESUMED)? Di latar → diam. */
    fun setAktif(kunci: Any, aktif: Boolean) {
        daftar[kunci]?.aktif = aktif
    }

    fun lepas(kunci: Any) {
        daftar.remove(kunci)
    }

    /** Pecahan 0..1 kotak bingkai yang benar-benar terlihat (sudah dipangkas induk/layar). */
    private fun terlihat(e: Entri): Float {
        val k = e.koordinat ?: return 0f
        if (!k.isAttached) return 0f
        val penuh = k.size.width.toFloat() * k.size.height
        if (penuh <= 0f) return 0f
        val b: Rect = k.boundsInWindow()
        val luas = b.width.coerceAtLeast(0f) * b.height.coerceAtLeast(0f)
        return (luas / penuh).coerceIn(0f, 1f)
    }

    /** Video (layar Tonton atau Mini Player) sedang diputar, termasuk saat memuat sebentar. */
    private fun videoBerjalan(): Boolean {
        val p = PlayerHub.playerOrNull() ?: return false
        return p.playWhenReady &&
            (p.playbackState == Player.STATE_READY || p.playbackState == Player.STATE_BUFFERING)
    }

    /** Dipanggil sebuah bingkai tiap sayapnya mengibas; berbunyi hanya bila ia pemenangnya. */
    fun kepak(kunci: Any) {
        if (videoBerjalan()) return
        val saya = daftar[kunci] ?: return
        if (!saya.aktif || terlihat(saya) < MIN_TERLIHAT) return
        val pemenang = daftar.entries
            .filter { it.value.aktif && terlihat(it.value) >= MIN_TERLIHAT }
            .maxWithOrNull(compareBy({ it.value.ukuranDp }, { it.value.urut }))
            ?.key
        if (pemenang != kunci) return
        val sekarang = SystemClock.uptimeMillis()
        if (sekarang - terakhirMs < JEDA_MS) return
        if (!siap) return
        terakhirMs = sekarang
        // Volume nyaris seragam (pratinjau besar vs foto kecil di chat) supaya pratinjau = aslinya.
        val volume = (0.25f + 0.1f * (saya.ukuranDp / 100f)).coerceIn(0.25f, 0.35f)
        pool?.play(sampel, volume, volume, 1, 0, 1f)
    }
}
