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
        com.kyora.app.ui.theme.StyleStore.muat(this, null)
    }

    companion object {
        lateinit var instance: KyoraApplication
            private set

        lateinit var repo: KyoraRepo
            private set
    }
}
