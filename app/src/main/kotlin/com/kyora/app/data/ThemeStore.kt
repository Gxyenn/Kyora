package com.kyora.app.data

import android.content.Context
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import com.kyora.app.KyoraApplication
import com.kyora.app.ui.theme.TemaChat
import com.kyora.app.ui.theme.temaChat

/**
 * Tema obrolan yang sedang dipakai pengguna.
 *
 * Disimpan **per akun** di `SharedPreferences`, dengan pola yang sama seperti unduhan dan
 * penyaring konten: satu kunci per akun, sehingga berganti akun berarti berganti tema.
 * Pilihan ini hanya memengaruhi tampilan — tidak ada data lain yang ikut berubah.
 *
 * Nilainya juga disimpan ke akun lewat [KyoraCloud] supaya tema yang sama muncul di perangkat
 * lain. Kalau backend belum dikonfigurasi, penyimpanan lokal tetap bekerja.
 *
 * **Fitur Premium.** Tema latar (selain bawaan) hanya untuk Premium/admin/Developer. Akun tanpa
 * hak selalu memakai [temaChat]`(null)`, dan tema yang pernah tersimpan untuk akun itu **dihapus**
 * dari perangkat — bukan sekadar diabaikan — supaya tidak muncul lagi saat masa Premium habis.
 */
object ThemeStore {

    private const val PREFS = "kyora_theme"
    private const val KEY_AKUN = "tema_"

    /** Tema yang sedang aktif — dibaca oleh layar obrolan lewat Compose. */
    val aktif: MutableState<TemaChat> = mutableStateOf(temaChat(null))

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** `true` bila akun yang sedang masuk boleh memakai tema latar. */
    private fun bolehTema(): Boolean = runCatching {
        KyoraApplication.repo.punyaAksesPremium()
    }.getOrDefault(false)

    /** Muat tema tersimpan untuk satu akun. Dipanggil saat aplikasi dibuka atau akun berganti. */
    fun muat(context: Context, akunId: String?) {
        val kunci = KEY_AKUN + (akunId ?: "tamu")
        if (!bolehTema()) {
            // Saat aplikasi baru dibuka belum ada akun yang dikenal — jangan hapus apa pun dulu,
            // supaya tema milik akun Premium tidak ikut terhapus sebelum sempat login.
            if (akunId != null) prefs(context).edit().remove(kunci).apply()
            aktif.value = temaChat(null)
            return
        }
        val kode = prefs(context).getString(kunci, "") ?: ""
        aktif.value = temaChat(kode)
    }

    /** Simpan pilihan tema untuk satu akun. Akun tanpa hak Premium tidak bisa menyimpan. */
    fun simpan(context: Context, akunId: String?, tema: TemaChat) {
        if (!bolehTema()) {
            hapusTersimpan(context)
            aktif.value = temaChat(null)
            return
        }
        prefs(context).edit().putString(KEY_AKUN + (akunId ?: "tamu"), tema.id).apply()
        aktif.value = tema
    }

    /**
     * Hapus semua tema tersimpan untuk **akun ini** (dan tema tamu).
     *
     * Kalau [akunId] null, seluruh kunci `tema_*` dihapus — dipakai saat akun yang tidak berhak
     * Premium masuk, supaya tema milik akun lain di perangkat yang sama tidak tertinggal.
     */
    fun hapusTersimpan(context: Context, akunId: String? = null) {
        val p = prefs(context)
        val editor = p.edit()
        if (akunId != null) {
            editor.remove(KEY_AKUN + akunId)
        } else {
            p.all.keys.filter { it.startsWith(KEY_AKUN) }.forEach { editor.remove(it) }
        }
        editor.apply()
        aktif.value = temaChat(null)
    }
}
