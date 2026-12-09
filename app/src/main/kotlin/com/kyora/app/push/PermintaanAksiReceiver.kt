package com.kyora.app.push

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.app.NotificationManagerCompat
import com.kyora.app.KyoraApplication
import com.kyora.app.data.AffinityKind
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Menjawab permintaan teman / Afinitas langsung dari tombol **Terima** atau **Tolak** di panel
 * notifikasi. Memakai API yang sama dengan layar Afinitas dan Chat Manager.
 */
class PermintaanAksiReceiver : BroadcastReceiver() {

    companion object {
        const val EXTRA_JENIS = "kyora_permintaan_jenis"
        const val EXTRA_RELASI = "kyora_permintaan_relasi"
        const val EXTRA_KIND = "kyora_permintaan_kind"
        const val EXTRA_TERIMA = "kyora_permintaan_terima"
        const val EXTRA_NOTIF_ID = "kyora_permintaan_notif_id"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val jenis = intent.getStringExtra(EXTRA_JENIS).orEmpty()
        val relasi = intent.getStringExtra(EXTRA_RELASI).orEmpty()
        val kind = intent.getStringExtra(EXTRA_KIND).orEmpty()
        val terima = intent.getBooleanExtra(EXTRA_TERIMA, false)
        val notifId = intent.getIntExtra(EXTRA_NOTIF_ID, 0)
        if (relasi.isBlank()) return
        val app = context.applicationContext

        val selesai = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val cloud = KyoraApplication.repo.cloud
                val hasil = if (jenis == PushRouter.JENIS_TEMAN) {
                    cloud.decideFriend(relasi, terima)
                } else {
                    cloud.decideAffinity(relasi, AffinityKind.fromWire(kind), terima)
                }
                val pesan = hasil.fold(
                    onSuccess = {
                        when {
                            jenis == PushRouter.JENIS_TEMAN && terima -> "Permintaan teman diterima"
                            jenis == PushRouter.JENIS_TEMAN -> "Permintaan teman ditolak"
                            terima -> "Afinitas diterima"
                            else -> "Ajakan afinitas ditolak"
                        }
                    },
                    onFailure = { it.message?.takeIf { m -> m.isNotBlank() } ?: "Gagal memproses permintaan" },
                )
                if (hasil.isSuccess) runCatching { NotificationManagerCompat.from(app).cancel(notifId) }
                withContext(Dispatchers.Main) {
                    ChatAktif.kabari()
                    Toast.makeText(app, pesan, Toast.LENGTH_SHORT).show()
                }
            } finally {
                selesai.finish()
            }
        }
    }
}
