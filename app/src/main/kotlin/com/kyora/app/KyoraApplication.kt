package com.kyora.app

import android.os.Bundle
import android.app.Activity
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
        pantauActivity()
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

    /** Ingat Activity yang sedang hidup; Credential Manager membutuhkannya. */
    private fun pantauActivity() {
        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityCreated(a: Activity, b: Bundle?) { activityAktif = a }
            override fun onActivityStarted(a: Activity) {}
            override fun onActivityResumed(a: Activity) { activityAktif = a }
            override fun onActivityPaused(a: Activity) {}
            override fun onActivityStopped(a: Activity) {}
            override fun onActivitySaveInstanceState(a: Activity, b: Bundle) {}
            override fun onActivityDestroyed(a: Activity) {
                if (activityAktif === a) activityAktif = null
            }
        })
    }

    companion object {
        /** Activity yang sedang hidup, atau `null` saat aplikasi hanya berjalan di latar. */
        @Volatile
        var activityAktif: Activity? = null
            private set

        lateinit var instance: KyoraApplication
            private set

        lateinit var repo: KyoraRepo
            private set
    }
}
