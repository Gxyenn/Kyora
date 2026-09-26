package com.kyora.app.player

import android.content.Intent
import androidx.media3.common.Player
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.kyora.app.KyoraApplication

/**
 * Layanan pemutaran latar depan.
 *
 * **Kenapa perlu.** Tanpa layanan latar depan, Android bebas menghentikan proses Kyora begitu
 * aplikasi ditinggalkan — itulah sebabnya video berhenti saat pengguna keluar aplikasi. Layanan
 * ini membuat pemutaran tetap hidup, lengkap dengan notifikasi pemutaran (judul, putar/jeda,
 * dan tombol tutup) yang bisa dikendalikan dari layar kunci.
 *
 * **Kapan menyala.** Hanya ketika pengguna menyalakan **Putar di latar belakang** di Profil.
 * Bawaannya mati, dan begitu aplikasi ditinggalkan video memang berhenti — supaya tidak ada
 * suara yang jalan sendiri.
 *
 * Pemutarnya tetap satu dan sama dengan yang dipakai layar Tonton: [PlayerHub] memegang satu
 * ExoPlayer untuk seluruh aplikasi, dan layanan ini hanya membungkusnya dengan [MediaSession].
 * Jadi menyambung-tonton dan mini player tidak pernah kehilangan posisi.
 */
class PlaybackService : MediaSessionService() {

    private var session: MediaSession? = null
    private var pendengar: Player.Listener? = null

    override fun onCreate() {
        super.onCreate()

        val player = PlayerHub.player(this)
        session = MediaSession.Builder(this, player).build()

        // Ketika media benar-benar selesai, layanan menutup dirinya sendiri supaya tidak ada
        // notifikasi yang menggantung tanpa isi.
        pendengar = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_ENDED || state == Player.STATE_IDLE) {
                    if (!player.isPlaying) stopSelf()
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                // Dijeda lama dari notifikasi juga menutup layanan — perilaku yang diharapkan
                // pengguna: menekan jeda berarti tidak ada lagi yang perlu dijaga.
                if (!isPlaying && player.playbackState == Player.STATE_ENDED) stopSelf()
            }
        }.also { player.addListener(it) }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    /**
     * Aplikasi dihapus dari daftar aplikasi terakhir.
     *
     * Kalau pengguna memang mengaktifkan pemutaran latar belakang, pemutaran **dilanjutkan** —
     * sama seperti aplikasi musik. Kalau tidak, layanan berhenti seperti biasa.
     */
    override fun onTaskRemoved(rootIntent: Intent?) {
        if (!KyoraApplication.repo.backgroundPlay) {
            session?.player?.stop()
            stopSelf()
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        pendengar?.let { p -> runCatching { PlayerHub.playerOrNull()?.removeListener(p) } }
        pendengar = null
        session?.release()
        session = null
        super.onDestroy()
    }
}
