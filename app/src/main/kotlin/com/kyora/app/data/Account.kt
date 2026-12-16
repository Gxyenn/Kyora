package com.kyora.app.data

import android.content.Context
import android.util.Base64
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import org.json.JSONObject

/** Hasil login Google yang sudah dinormalkan ke model Kyora. */
sealed interface GoogleSignInResult {
    /**
     * Login berhasil.
     *
     * [idToken] adalah ID token Google (JWT) yang masih berlaku ±1 jam. Token inilah yang
     * dikirim aplikasi ke backend pada header `x-google-id-token` supaya identitas pengguna
     * terbukti (bukan sekadar dipercaya dari isi permintaan).
     */
    data class Success(val user: KyoraUser, val idToken: String) : GoogleSignInResult
    /** Pengguna menutup picker — bukan error, cukup dibiarkan. */
    data object Cancelled : GoogleSignInResult
    /** Belum ada Client ID / tidak ada akun terdaftar di perangkat. */
    data class Unavailable(val message: String) : GoogleSignInResult
    data class Failed(val message: String) : GoogleSignInResult
}

/**
 * Login Google memakai **Google Account Picker** (Credential Manager API).
 *
 * Ini cara yang Google anjurkan sekarang: sheet akun asli milik sistem (bukan WebView, bukan
 * dialog buatan sendiri), plus dukungan passkey/One Tap. Yang dibutuhkan hanya **Web Client ID**
 * dari Google Cloud Console — lihat `README.md` bagian Google.
 *
 * Token yang dikembalikan adalah **ID token (JWT)**. Payload-nya kita baca untuk mengambil
 * `sub`, `email`, `name`, dan `picture`. Untuk produksi, verifikasi tanda tangan token di
 * backend (langkah opsional tapi disarankan, dijelaskan di panduan).
 */
object GoogleAuth {

    /**
     * Buka picker. [context] harus Activity context (Credential Manager butuh itu).
     *
     * Dua percobaan, karena Credential Manager kadang mengembalikan **jenis kredensial lain**
     * (mis. kredensial sandi ketika pengguna memilih "gunakan akun lain" lalu mengetik sandi).
     * Percobaan pertama membiarkan semua akun terlihat; kalau yang kembali bukan ID token Google,
     * percobaan kedua memaksa **hanya akun Google yang sudah memberi izin** — jalur itu selalu
     * menghasilkan ID token. Tanpa percobaan kedua, pengguna hanya melihat "jenis kredensial tidak
     * didukung" padahal akunnya baik-baik saja.
     */
    suspend fun signIn(context: Context): GoogleSignInResult {
        val clientId = AccountConfig.GOOGLE_WEB_CLIENT_ID
        if (clientId.isBlank()) {
            return GoogleSignInResult.Unavailable(
                "GOOGLE_WEB_CLIENT_ID belum diisi di data/Social.kt. Lihat README.md."
            )
        }

        // Login dipicu tombol → pakai alur "Sign in with Google" (dialog pemilih akun penuh).
        // One Tap (GetGoogleIdOption) sering gagal di sebagian HP: kena cooldown setelah sheet
        // pernah ditutup (muncul sebagai "dibatalkan"/NoCredential walau user tidak menyentuh
        // apa-apa), Play Services lama, atau tidak ada akun yang pernah memberi izin. Alur tombol
        // tidak kena cooldown dan selalu mengembalikan ID token. One Tap hanya cadangan.
        val pertama = mintaTombol(context, clientId)
        if (pertama is GoogleSignInResult.Success || pertama is GoogleSignInResult.Cancelled) return pertama
        val kedua = minta(context, clientId, hanyaAkunTerdaftar = false, pilihOtomatis = false)
        return if (kedua is GoogleSignInResult.Success || kedua is GoogleSignInResult.Cancelled) kedua else pertama.gabung(kedua)
    }

    /**
     * Menampilkan picker yang **hanya memuat akun Google yang sudah pernah masuk** ke Kyora.
     * Dipakai tombol "Pilih akun lain" saat login otomatis tidak menemukan akun.
     */
    suspend fun pickAccount(context: Context): GoogleSignInResult {
        val clientId = AccountConfig.GOOGLE_WEB_CLIENT_ID
        if (clientId.isBlank()) {
            return GoogleSignInResult.Unavailable(
                "GOOGLE_WEB_CLIENT_ID belum diisi di data/Social.kt. Lihat README.md."
            )
        }
        // Pemilih akun penuh: bisa memilih / menambah akun mana pun di HP.
        val hasil = mintaTombol(context, clientId)
        if (hasil is GoogleSignInResult.Success || hasil is GoogleSignInResult.Cancelled) return hasil
        return minta(context, clientId, hanyaAkunTerdaftar = false, pilihOtomatis = false)
    }

    /** Alur tombol "Sign in with Google" ([GetSignInWithGoogleOption]). */
    private suspend fun mintaTombol(context: Context, clientId: String): GoogleSignInResult =
        ambil(context, GetSignInWithGoogleOption.Builder(clientId).build())

    /** Pesan akhir: utamakan pesan yang paling menjelaskan (Unavailable > Failed). */
    private fun GoogleSignInResult.gabung(lain: GoogleSignInResult): GoogleSignInResult =
        if (this is GoogleSignInResult.Unavailable) this else lain

    /** Satu permintaan kredensial dengan pengaturan tertentu. */
    private suspend fun minta(
        context: Context,
        clientId: String,
        hanyaAkunTerdaftar: Boolean,
        pilihOtomatis: Boolean,
    ): GoogleSignInResult {
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(hanyaAkunTerdaftar)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(pilihOtomatis)
            .build()
        return ambil(context, googleIdOption)
    }

    private suspend fun ambil(
        context: Context,
        option: androidx.credentials.CredentialOption,
    ): GoogleSignInResult {
        return try {
            val credentialManager = CredentialManager.create(context)
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(option)
                .build()

            val result = credentialManager.getCredential(
                context = context,
                request = request,
            )
            val credential = result.credential

            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val google = GoogleIdTokenCredential.createFrom(credential.data)
                // Email TIDAK tersedia sebagai properti di GoogleIdTokenCredential —
                // satu-satunya sumbernya adalah payload ID token di bawah ini.
                val claims = decodeIdToken(google.idToken)
                val email = claims.optString("email")
                val sub = google.id ?: claims.optString("sub")
                val name = google.displayName
                    ?: claims.optString("name").ifBlank { email.substringBefore('@') }
                val picture = google.profilePictureUri?.toString()
                    ?: claims.optString("picture").takeIf { it.isNotBlank() }

                if (sub.isBlank()) {
                    GoogleSignInResult.Failed("ID token tidak memuat subjek pengguna")
                } else {
                    GoogleSignInResult.Success(
                        user = KyoraUser(
                            id = sub,
                            email = email,
                            name = name,
                            avatarUrl = picture,
                            role = UserRole.fromEmail(email),
                            createdAt = System.currentTimeMillis(),
                        ),
                        idToken = google.idToken,
                    )
                }
            } else {
                GoogleSignInResult.Failed(
                    "Google mengembalikan jenis kredensial lain. Ketuk tombol Pilih akun Google " +
                        "untuk memilih akunnya lagi."
                )
            }
        } catch (_: GetCredentialCancellationException) {
            GoogleSignInResult.Cancelled
        } catch (_: NoCredentialException) {
            GoogleSignInResult.Unavailable(
                "Google tidak menemukan akun yang bisa dipakai untuk aplikasi ini.\n\n" +
                    "Yang perlu diperiksa: (1) akun itu sudah ditambahkan di Setelan Android, " +
                    "(2) emailnya terdaftar sebagai Test user di Google Cloud Console, bagian " +
                    "OAuth consent screen (kalau aplikasinya masih mode Testing), dan " +
                    "(3) SHA-1 aplikasi sudah didaftarkan pada OAuth client Android."
            )
        } catch (e: GetCredentialException) {
            GoogleSignInResult.Failed(e.message ?: "Login Google gagal")
        } catch (e: Exception) {
            GoogleSignInResult.Failed(e.message ?: "Login Google gagal")
        }
    }

    /**
     * Ambil ID token baru **tanpa membuka picker** bila memungkinkan.
     *
     * ID token Google hanya berlaku ±1 jam, sedangkan sesi aplikasi bertahan berhari-hari.
     * Karena itu token perlu disegarkan di latar belakang:
     *
     *  • `setFilterByAuthorizedAccounts(true)` → hanya akun yang **sudah memberi izin** ke aplikasi
     *    ini yang dipertimbangkan,
     *  • `setAutoSelectEnabled(true)` → akun itu dipilih otomatis, jadi biasanya tidak muncul UI.
     *
     * Bila gagal (mis. akun dihapus dari perangkat, atau izin dicabut), kembaliannya `null` dan
     * pemanggil cukup meminta pengguna masuk ulang.
     */
    suspend fun silentIdToken(context: Context): String? {
        if (AccountConfig.GOOGLE_WEB_CLIENT_ID.isBlank()) return null
        return try {
            val option = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setServerClientId(AccountConfig.GOOGLE_WEB_CLIENT_ID)
                .setAutoSelectEnabled(true)
                .build()
            val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
            val credential = CredentialManager.create(context).getCredential(context, request).credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                GoogleIdTokenCredential.createFrom(credential.data).idToken
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    /** Lupakan status kredensial (dipanggil saat pengguna logout). */
    suspend fun signOut(context: Context) {
        runCatching { CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest()) }
    }

    /**
     * Baca payload JWT tanpa memverifikasi tanda tangan.
     *
     * Aman untuk mengambil identitas tampilan: token datang langsung dari Credential Manager,
     * bukan dari jaringan pihak ketiga. Verifikasi penuh tetap dilakukan di backend bila
     * diaktifkan (`backend/README.md`).
     */
    private fun decodeIdToken(idToken: String?): JSONObject {
        if (idToken.isNullOrBlank()) return JSONObject()
        val parts = idToken.split('.')
        if (parts.size < 2) return JSONObject()
        return runCatching {
            val payload = Base64.decode(parts[1], Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
            JSONObject(String(payload, Charsets.UTF_8))
        }.getOrElse { JSONObject() }
    }
}
