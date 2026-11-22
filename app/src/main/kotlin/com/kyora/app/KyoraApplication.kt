package com.kyora.app

import android.app.Application
import com.kyora.app.data.KyoraRepo

/**
 * Kyora application entry point.
 *
 * Holds the single repository instance (VelyDocs API client + local library store)
 * so every screen shares one OkHttp connection pool and one in-memory cache.
 */
class KyoraApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        instance = this
        repo = KyoraRepo(this)
        // Unduhan dan riwayat tontonan lokal disiapkan sedini mungkin. Keduanya adalah state
        // Compose, jadi kalau tidak dimuat di sini layar pertama akan sempat menggambar keadaan
        // kosong ("belum ada unduhan") walaupun isinya sebenarnya ada di perangkat.
        com.kyora.app.data.KyoraDownloads.muat(this)
        com.kyora.app.data.KyoraWatchHistory.muat(this)
        // Saluran notifikasi dibuat sedini mungkin supaya notifikasi pertama tidak terlewat.
        com.kyora.app.push.PushNotifier.pastikanChannel(this)
        // Tema obrolan dimuat dari penyimpanan perangkat supaya layar chat langsung memakai
        // tema pilihan pengguna, tanpa kedipan tema bawaan dulu.
        com.kyora.app.data.ThemeStore.muat(this, null)
        // Muat tema milik akun terakhir, bukan kunci "tamu", supaya layar pertama
        // sudah memakai tema pilihan pengguna tanpa berkedip ke bawaan.
        com.kyora.app.ui.theme.StyleStore.muatTerakhir(this)
    }

    companion object {
        lateinit var instance: KyoraApplication
            private set

        lateinit var repo: KyoraRepo
            private set
    }
}
