package com.kyora.app.push

import com.google.firebase.messaging.FirebaseMessaging
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

/** Pengambil token perangkat Firebase Cloud Messaging. */
object PushTokens {

    /**
     * Ambil token FCM perangkat ini.
     *
     * Mengembalikan `null` bila belum tersedia (mis. tanpa layanan Google Play). Aman dipanggil
     * berulang kali — Firebase mengembalikan token yang sama selama aplikasi terpasang.
     */
    suspend fun ambil(): String? = suspendCancellableCoroutine { lanjut ->
        runCatching {
            FirebaseMessaging.getInstance().token
                .addOnCompleteListener { tugas ->
                    lanjut.resume(if (tugas.isSuccessful) tugas.result else null)
                }
        }.onFailure { lanjut.resume(null) }
    }
}
