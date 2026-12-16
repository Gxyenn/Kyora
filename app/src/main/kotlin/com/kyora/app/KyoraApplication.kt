package com.kyora.app

import android.os.Build
import android.os.Bundle
import android.app.Activity
import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import com.kyora.app.data.KyoraRepo

/**
 * Kyora application entry point.
 *
 * Holds the single repository instance (VelyDocs API client + local library store)
 * so every screen shares one OkHttp connection pool and one in-memory cache.
 */
class KyoraApplication : Application(), ImageLoaderFactory {

    /**
     * ImageLoader aplikasi dengan dukungan **GIF beranimasi**.
     *
     * Tanpa ini, `coil-gif` yang ikut dipasang tidak dipakai: Coil hanya menampilkan frame
     * pertama GIF (terlihat seperti gambar diam). Dekoder didaftarkan di sini supaya semua
     * `AsyncImage` — termasuk background profil — memutar animasinya.
     */
    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            // Header browser + Referer satu-situs untuk gambar, supaya poster dari situs yang
            // memasang perlindungan hotlink (mis. Animeku) tetap tampil.
            .okHttpClient {
                okhttp3.OkHttpClient.Builder()
                    .addInterceptor(com.kyora.app.data.HeaderGambarInterceptor())
                    .connectTimeout(20, java.util.concurrent.TimeUnit.SECONDS)
                    .readTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
                    .build()
            }
            .components {
                add(coil.decode.VideoFrameDecoder.Factory())
                if (Build.VERSION.SDK_INT >= 28) {
                    add(coil.decode.ImageDecoderDecoder.Factory())
                } else {
                    add(coil.decode.GifDecoder.Factory())
                }
            }
            .crossfade(true)
            .build()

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
            override fun onActivityResumed(a: Activity) {
                activityAktif = a
                aplikasiDiDepan = true
            }
            override fun onActivityPaused(a: Activity) {
                if (activityAktif === a) aplikasiDiDepan = false
            }
            override fun onActivityStopped(a: Activity) {
                if (activityAktif === a) aplikasiDiDepan = false
            }
            override fun onActivitySaveInstanceState(a: Activity, b: Bundle) {}
            override fun onActivityDestroyed(a: Activity) {
                if (activityAktif === a) {
                    activityAktif = null
                    aplikasiDiDepan = false
                }
            }
        })
    }

    companion object {
        /** Activity yang sedang hidup, atau `null` saat aplikasi hanya berjalan di latar. */
        @Volatile
        var activityAktif: Activity? = null
            private set

        /** Benar hanya saat ada Activity di depan (resumed), bukan sekadar masih hidup di latar. */
        @Volatile
        var aplikasiDiDepan: Boolean = false
            private set

        lateinit var instance: KyoraApplication
            private set

        lateinit var repo: KyoraRepo
            private set
    }
}
