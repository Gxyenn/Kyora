package com.kyora.app.data

import android.content.Context
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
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
 */
object ThemeStore {

    private const val PREFS = "kyora_theme"
    private const val KEY_AKUN = "tema_"

    /** Tema yang sedang aktif — dibaca oleh layar obrolan lewat Compose. */
    val aktif: MutableState<TemaChat> = mutableStateOf(temaChat(null))

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Muat tema tersimpan untuk satu akun. Dipanggil saat aplikasi dibuka atau akun berganti. */
    fun muat(context: Context, akunId: String?) {
        val kunci = KEY_AKUN + (akunId ?: "tamu")
        val kode = prefs(context).getString(kunci, "") ?: ""
        aktif.value = temaChat(kode)
    }

    /** Simpan pilihan tema untuk satu akun. */
    fun simpan(context: Context, akunId: String?, tema: TemaChat) {
        prefs(context).edit().putString(KEY_AKUN + (akunId ?: "tamu"), tema.id).apply()
        aktif.value = tema
    }
}
