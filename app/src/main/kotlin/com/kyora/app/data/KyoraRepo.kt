package com.kyora.app.data

import com.kyora.app.KyoraApplication
import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.kyora.app.push.PushTokens
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject

/** Riwayat tonton + posisi resume. */
data class HistoryEntry(
    val episodeSlug: String,
    val animeSlug: String,
    val animeTitle: String,
    val episodeTitle: String,
    val poster: String?,
    val positionMs: Long,
    val durationMs: Long,
    val updatedAt: Long,
    /** Penanda episode sudah ditonton sampai akhir (dipakai riwayat lokal untuk reset posisi). */
    val selesai: Boolean = false,
) {
    val progress: Float
        get() = if (durationMs <= 0L) 0f else (positionMs.toFloat() / durationMs).coerceIn(0f, 1f)
}

/**
 * Repositori tunggal aplikasi.
 *
 * Membungkus [VelyApi] (katalog anime) + [KyoraCloud] (server Kyora) + penyimpanan lokal.
 *
 * **Pola penyimpanannya offline-first.** Bookmark dan riwayat selalu ditulis ke `SharedPreferences`
 * lebih dulu supaya UI instan dan tetap jalan tanpa internet, lalu **disalin ke server** di
 * belakang (bila pengguna sudah login dan backend dikonfigurasi). Saat aplikasi dibuka, salinan
 * cloud ditarik dan menggabungkan yang lokal — jadi data tidak hilang walau aplikasi dipasang ulang.
 */
class KyoraRepo(context: Context) {

    private val appContext = context.applicationContext

    private val prefs: SharedPreferences =
        appContext.getSharedPreferences("kyora_store", Context.MODE_PRIVATE)

    val api = VelyApi(appContext)

    /** Klien server Kyora. Tidak akan dipakai kalau [AccountConfig.CLOUD_BASE_URL] kosong. */
    val cloud = KyoraCloud()

    /** Scope khusus pekerjaan latar; tidak menahan UI dan tidak pernah melempar ke pemanggil. */
    private val syncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    init {
        // Setiap permintaan ke backend membawa ID token Google yang masih berlaku.
        // Backend memakainya untuk membuktikan identitas, jadi `sub` yang dikirim badan
        // permintaan tidak lagi bisa dipalsukan.
        cloud.idTokenProvider = { paksa -> freshIdToken(paksa) }
        // Token sesi dipakai lebih dulu oleh klien; kalau server menolak karena sesi tidak sah
        // lagi, aplikasi menandainya supaya pengguna diminta masuk ulang (bukan gagal diam-diam).
        cloud.sessionToken = sessionToken
        // Sesi yang ditolak server langsung dibuat ulang dari akun Google di perangkat — senyap,
        // tanpa membuka layar login. Jadi pengguna tetap masuk selama akunnya masih ada di HP.
        cloud.sessionRefresher = { segarkanSesi() }

        // Dipanggil hanya kalau server benar-benar menolak dan pembaruan otomatis gagal.
        // Sejak sesi Kyora bersifat permanen, penolakan sesaat TIDAK pernah mengeluarkan pengguna:
        // aplikasi hanya mencoba memulihkan di latar. Layar "sesi perlu diperbarui" baru muncul
        // bila pemulihan berulang menyatakan akun Google memang sudah tidak ada di perangkat.
        cloud.onSessionInvalid = {
            syncScope.launch {
                var hasil = pulihkanSesi()
                var jeda = 2_000L
                var percobaan = 0
                while (hasil == PemulihanSesi.GAGAL_SEMENTARA && percobaan < 4) {
                    delay(jeda)
                    jeda = (jeda * 2).coerceAtMost(15_000L)
                    hasil = pulihkanSesi()
                    percobaan++
                }
                // Tidak pernah mengeluarkan pengguna secara otomatis. Satu penolakan sesaat —
                // termasuk salah token aplikasi — tidak boleh mengubah akun menjadi "belum login".
                // Pengguna hanya keluar kalau ia sendiri menekan Keluar.
                perluMasukUlang = false
            }
        }

        // Begitu ada satu permintaan yang berhasil, tanda "perlu masuk ulang" langsung dibersihkan.
        cloud.onSessionValid = { if (perluMasukUlang) perluMasukUlang = false }
    }

    /** Ambil detail anime terbaru dari katalog. */
    suspend fun detailAnime(slug: String): AnimeDetail? = api.detailTerbaru(slug)

    /** Detail dari simpanan perangkat, untuk ditampilkan sambil menunggu. */
    suspend fun detailTersimpan(slug: String): AnimeDetail? = api.detailTersimpan(slug)

    /**
     * Membuat ulang token sesi dari akun Google yang tersimpan di perangkat.
     *
     * Sengaja **tanpa UI**: ID token diambil lewat jalur senyap Credential Manager, lalu ditukar
     * dengan token sesi baru. Dipanggil otomatis saat server menolak sesi lama, sehingga satu-satunya
     * cara sesi benar-benar berakhir adalah pengguna menekan Keluar atau aplikasinya dihapus.
     *
     * Mengembalikan `null` bila akunnya memang sudah tidak ada lagi di perangkat.
     */
    /** Hasil satu percobaan memulihkan sesi — membedakan "akun hilang" dari "gagal sementara". */
    private enum class PemulihanSesi { BERHASIL, TANPA_AKUN, GAGAL_SEMENTARA }

    /**
     * Satu percobaan pemulihan sesi yang **membedakan sebab kegagalan**.
     *
     * Ini penting: sebelumnya semua kegagalan diperlakukan sama, sehingga gangguan jaringan
     * singkat atau server yang sibuk bisa melempar pengguna ke layar "sesi perlu diperbarui" —
     * padahal akunnya masih ada. Sekarang hanya [TANPA_AKUN] yang boleh berujung ke layar itu.
     */
    private suspend fun pulihkanSesi(): PemulihanSesi {
        // Sesi Kyora TIDAK punya masa kedaluwarsa dan disimpan di perangkat. Jadi kegagalan
        // login senyap Google (mis. pengguna menutup pemilih akun, Play Services lambat) bukan
        // alasan untuk menganggap pengguna "belum login" — token sesi lama tetap dipakai dan
        // dicoba lagi pada permintaan berikutnya. Inilah perbaikan utama keluhan "disuruh login
        // ulang terus".
        val token = freshIdToken(paksa = true)
        if (token.isNullOrBlank()) {
            return if (sessionToken.isNullOrBlank()) PemulihanSesi.TANPA_AKUN else PemulihanSesi.GAGAL_SEMENTARA
        }
        val baru = cloud.createSession(token).getOrNull()
            ?: return PemulihanSesi.GAGAL_SEMENTARA
        sessionToken = baru
        perluMasukUlang = false
        return PemulihanSesi.BERHASIL
    }

    suspend fun segarkanSesi(): String? =
        if (pulihkanSesi() == PemulihanSesi.BERHASIL) sessionToken else null

    /**
     * Token sesi Kyora — inilah yang dipakai untuk semua permintaan setelah login, sehingga tidak
     * lagi bergantung pada ID token Google yang hanya ±1 jam.
     *
     * **Tidak punya masa kedaluwarsa.** Sesi hanya berakhir kalau pengguna menekan Keluar, datanya
     * dihapus, atau server mencabutnya (mis. akun diblokir). Jadi tidak ada lagi "keluar sendiri".
     */
    var sessionToken: String?
        get() = prefs.getString(KEY_SESSION, null)
        private set(v) {
            prefs.edit().putString(KEY_SESSION, v).apply()
            cloud.sessionToken = v
        }

    /** True bila sesi sudah tidak bisa dipakai dan pengguna perlu masuk ulang. */
    var perluMasukUlang by mutableStateOf(false)
        private set

    /**
     * Id pengguna menurut **server**, disimpan di perangkat.
     *
     * Berupa `State` supaya seluruh layar ikut menyesuaikan begitu nilainya berubah — nilai inilah
     * yang dipakai untuk menentukan "pesan ini milikku" (kiri/kanan) di percakapan.
     */
    var serverUserId: String by mutableStateOf(prefs.getString(KEY_SERVER_UID, "").orEmpty())
        private set

    /**
     * Id yang dipakai untuk menentukan arah pesan.
     *
     * Server lebih dipercaya daripada salinan lokal; salinan lokal hanya dipakai sebagai cadangan
     * sebelum sinkronisasi pertama selesai.
     */
    val myId: String get() = serverUserId.ifBlank { currentUser?.id.orEmpty() }

    /**
     * Samakan identitas dengan server, sekaligus **perbaiki salinan lokal** yang sudah tidak cocok.
     *
     * Tanpa langkah ini, kalau id di perangkat berbeda dari id yang tercatat pada pesan (mis. akun
     * Google ditautkan ulang), semua pesan sendiri akan dianggap milik orang lain dan tampil di
     * sisi kiri. Aplikasi memanggil ini saat masuk dan berkala.
     */
    suspend fun sinkronkanIdentitas(): Boolean {
        if (!isSignedIn) return false
        // `/me` adalah sumber paling akurat (membawa tag, status Developer, gaya pita, bingkai,
        // dan ID publik). Kalau endpoint itu tidak tersedia di backend lama, `/profile` dipakai
        // sebagai cadangan — supaya status Developer/admin tidak pernah "hilang" hanya karena
        // satu endpoint belum ada.
        var u = cloud.me().getOrNull()
        if (u == null) {
            val sub = currentUser?.id.orEmpty()
            if (sub.isNotBlank()) u = cloud.profile(sub).getOrNull()
        }
        if (u == null) return false

        serverUserId = u.id
        val lama = currentUser
        val hasilGabung = gabungkanProfil(lama, u)
        if (lama == null || hasilGabung != lama) currentUser = hasilGabung
        return true
    }

    /**
     * Gabungkan salinan lokal dengan jawaban server.
     *
     * Server selalu menang untuk data yang memang miliknya (peran, tag, status Developer, gaya
     * pita, bingkai, ID publik). Nilai lokal hanya dipakai sebagai cadangan bila server
     * mengirim kosong — misalnya saat respons dibuat oleh backend versi lama yang belum
     * menyertakan kolom tersebut. Dengan begitu label/tag Developer atau admin yang sudah benar
     * tidak terhapus hanya karena satu field absen dari balasan.
     */
    private fun gabungkanProfil(lama: KyoraUser?, baru: KyoraUser): KyoraUser {
        // Jangan mencampur dua akun: kalau id-nya berbeda, ini login akun lain — pakai data baru.
        val dasar = if (lama != null && lama.id == baru.id) lama else baru
        val email = baru.email.ifBlank { dasar.email }
        val pemilik = AccountConfig.isOwner(email)
        // Fitur admin sudah dicabut di server: jangan pertahankan bingkai/pita lama dari salinan
        // lokal. `publicId` terisi menandakan balasan benar-benar dari server.
        val dicabut = !pemilik && baru.publicId.isNotBlank() &&
            baru.role != UserRole.ADMIN && !baru.isDeveloper
        val gabungan = dasar.copy(
            id = baru.id.ifBlank { dasar.id },
            email = email,
            name = baru.name.ifBlank { dasar.name },
            avatarUrl = baru.avatarUrl ?: dasar.avatarUrl,
            googleAvatar = baru.googleAvatar ?: dasar.googleAvatar,
            username = baru.username ?: dasar.username,
            role = if (pemilik) UserRole.ADMIN else baru.role,
            tag = baru.tag.ifBlank { if (pemilik) "Developer" else dasar.tag },
            isDeveloper = baru.isDeveloper || pemilik ||
                (baru.tag.isBlank() && dasar.isDeveloper),
            devTagStyle = baru.devTagStyle.ifBlank { dasar.devTagStyle },
            adminTagStyle = baru.adminTagStyle.ifBlank { dasar.adminTagStyle },
            premiumTagStyle = baru.premiumTagStyle.ifBlank { dasar.premiumTagStyle },
            avatarFrame = baru.avatarFrame.ifBlank { dasar.avatarFrame },
            // Background: pakai nilai server bila ada; kalau balasan lama tidak membawanya,
            // pertahankan banner lokal supaya tidak "menghilang" setelah login/sinkronisasi.
            backgroundUrl = baru.backgroundUrl.ifBlank { dasar.backgroundUrl },
            backgroundBlur = if (baru.backgroundUrl.isBlank()) dasar.backgroundBlur else baru.backgroundBlur,
            backgroundType = if (baru.backgroundUrl.isBlank()) dasar.backgroundType else baru.backgroundType,
            backgroundScale = if (baru.backgroundUrl.isBlank()) dasar.backgroundScale else baru.backgroundScale,
            backgroundShiftX = if (baru.backgroundUrl.isBlank()) dasar.backgroundShiftX else baru.backgroundShiftX,
            backgroundShiftY = if (baru.backgroundUrl.isBlank()) dasar.backgroundShiftY else baru.backgroundShiftY,
            publicId = baru.publicId.ifBlank { dasar.publicId },
            // Masa aktif Premium milik server. `publicId` kosong = balasan bukan dari server.
            premiumUntil = if (baru.publicId.isNotBlank()) baru.premiumUntil else dasar.premiumUntil,
        )
        // Premium bukan admin, tapi gaya badge & warna centangnya harus tetap dipakai.
        val premium = baru.premiumUntil > System.currentTimeMillis()
        return if (!dicabut) gabungan else gabungan.copy(
            tag = baru.tag,
            isDeveloper = false,
            devTagStyle = "",
            adminTagStyle = if (premium) baru.adminTagStyle else "",
            premiumTagStyle = if (premium) baru.premiumTagStyle else "",
            avatarFrame = "",
        )
    }

    /** ID token Google terakhir yang kita pegang (belum tentu masih berlaku). */
    private var idToken: String?
        get() = prefs.getString(KEY_ID_TOKEN, null)
        set(v) = prefs.edit().putString(KEY_ID_TOKEN, v).apply()

    private var idTokenAt: Long
        get() = prefs.getLong(KEY_ID_TOKEN_AT, 0L)
        set(v) = prefs.edit().putLong(KEY_ID_TOKEN_AT, v).apply()

    @Volatile
    private var gagalSenyapAt = 0L

    private val JEDA_GAGAL_SENYAP_MS = 60_000L

    /**
     * ID token yang siap dipakai: dipakai ulang selama belum mendekati kedaluwarsa (±1 jam),
     * dan disegarkan secara senyap lewat Credential Manager bila sudah waktunya.
     *
     * Mengembalikan `null` kalau akun sudah tidak bisa dipakai lagi — pemanggil backend akan
     * menerima 401 dan aplikasi meminta pengguna masuk ulang.
     */
    suspend fun freshIdToken(paksa: Boolean = false): String? {
        // Sesi Kyora yang tersimpan adalah autentikasi utama untuk permintaan normal. Jangan
        // memanggil Credential Manager tiap kali ID token Google melewati TTL: sesi tidak bergantung
        // pada token Google. Token Google hanya diminta paksa ketika server benar-benar menolak
        // sesi dan proses pemulihan dijalankan.
        if (!paksa && !sessionToken.isNullOrBlank()) return null

        val now = System.currentTimeMillis()
        val current = idToken
        val masihSegar = !current.isNullOrBlank() && now - idTokenAt < AccountConfig.GOOGLE_TOKEN_TTL_MS
        if (!paksa && masihSegar) return current

        // Setelah gagal, jangan langsung memanggil Credential Manager lagi: obrolan memeriksa
        // server berkala dan pemilih akun bisa muncul berulang-ulang.
        if (now - gagalSenyapAt < JEDA_GAGAL_SENYAP_MS) return if (masihSegar) current else null

        // Credential Manager butuh Activity context; application context membuat penyegaran gagal.
        val refreshed = GoogleAuth.silentIdToken(KyoraApplication.activityAktif ?: appContext)
        gagalSenyapAt = if (refreshed.isNullOrBlank()) System.currentTimeMillis() else 0L
        if (!refreshed.isNullOrBlank()) {
            if (refreshed != current) {
                idToken = refreshed
                idTokenAt = now
            }
            return refreshed
        }

        // Login senyap gagal. Token lama hanya dipakai bila masih dalam masa berlaku yang aman;
        // mengirim token yang sudah kedaluwarsa hanya menghasilkan 401 dan memicu pemulihan sesi
        // yang tidak perlu (akibatnya layar "sesi perlu diperbarui" muncul padahal tidak perlu).
        return if (masihSegar) current else null
    }

    /* ----------------------------------------------------------------------- akun ---- */

    /**
     * Identitas yang sedang login, disimpan sebagai **state Compose**.
     *
     * Dibuat state supaya seluruh layar ikut menyesuaikan saat identitasnya berubah — mis. ketika
     * Developer baru memberi akses panel, baris "Panel Developer" di Profil muncul tanpa perlu
     * keluar-masuk aplikasi.
     */
    private var currentUserState by mutableStateOf<KyoraUser?>(
        // Dibaca di sini (bukan di blok `init`) supaya urutan inisialisasi aman: `prefs` sudah
        // siap pada saat baris ini dieksekusi.
        runCatching {
            prefs.getString(KEY_USER, null)?.let { parseUser(JSONObject(it)) }
        }.getOrNull(),
    )

    /** Pengguna yang sedang login, atau `null` bila belum login. */
    var currentUser: KyoraUser?
        get() = currentUserState
        private set(value) {
            currentUserState = value
            if (value == null) {
                prefs.edit().remove(KEY_USER).apply()
            } else {
                prefs.edit().putString(KEY_USER, value.toJson().toString()).apply()
                // Setiap perubahan identitas langsung dicatat ke catatan lencana bersama. Dengan
                // begitu bingkai/title yang baru dipakai langsung terlihat di semua permukaan
                // (Profil, chat, komentar, "Lihat Profil") tanpa perlu memuat ulang layar.
                catatLencanaSendiri(value)
            }
        }

    /**
     * Perbarui catatan lencana bersama untuk akun yang sedang login.
     *
     * Catatan ini dibaca lebih dulu daripada payload tiap layar, jadi kalau tidak diperbarui
     * di sini, bingkai/title yang baru disimpan tetap tampil versi lama sampai ada muat ulang.
     */
    private fun catatLencanaSendiri(u: KyoraUser) {
        if (u.id.isBlank()) return
        ProfilLencana.catat(
            u.id,
            ProfilLencana.Info(
                developer = u.isDeveloper || AccountConfig.isOwner(u.email),
                role = u.role,
                tag = u.tag,
                devTagStyle = u.devTagStyle,
                adminTagStyle = u.adminTagStyle,
                bingkai = u.avatarFrame,
                levelRank = u.levelRank,
                donorRank = u.donorRank,
                giveawayRank = u.giveawayRank,
                premium = u.premiumUntil > System.currentTimeMillis(),
                premiumStyle = u.premiumTagStyle,
            ),
        )
    }

    val isSignedIn: Boolean get() = currentUser != null

    /**
     * Pulihkan profil lokal dari sesi Kyora yang masih tersimpan.
     * Server menjadi sumber identitas bila cache profil di perangkat hilang atau gagal diparse.
     */
    suspend fun pulihkanAkunDariSesi(): Boolean {
        if (isSignedIn) return true
        if (sessionToken.isNullOrBlank() || !cloud.configured) return false

        val user = cloud.me().getOrNull() ?: return false
        currentUser = user
        serverUserId = user.id
        perluMasukUlang = false
        sesiTerakhirSehat = System.currentTimeMillis()
        return true
    }

    /** Syarat & ketentuan sudah dicentang dan onboarding sudah dilewati. */
    var termsAccepted: Boolean
        get() = prefs.getBoolean(KEY_TERMS, false)
        set(v) = prefs.edit().putBoolean(KEY_TERMS, v).apply()

    /** Apakah splash sudah pernah ditampilkan (supaya animasi panjang tidak diulang terus). */
    var splashSeen: Boolean
        get() = prefs.getBoolean(KEY_SPLASH_SEEN, false)
        set(v) = prefs.edit().putBoolean(KEY_SPLASH_SEEN, v).apply()

    /**
     * Buat sesi Kyora dengan percobaan ulang singkat.
     *
     * Kegagalan jaringan/Google token sesaat saat login sebelumnya diabaikan, akibatnya akun
     * tersimpan lokal tetapi tidak memiliki token sesi permanen. Ketika ID token Google (±1 jam)
     * kedaluwarsa, pengguna akhirnya diminta memilih akun lagi. Coba ulang dan minta token Google
     * senyap yang baru sebelum menyerah.
     */
    private suspend fun buatSesiDenganPemulihan(idTokenAwal: String): String? {
        val token = idTokenAwal
        repeat(5) { percobaan ->
            val sesi = cloud.createSession(token).getOrNull()
            if (!sesi.isNullOrBlank()) return sesi
            if (percobaan < 4) {
                // Token dari login baru masih berlaku ±1 jam, jadi cukup dipakai ulang untuk
                // percobaan berikutnya. TIDAK memanggil login Google lagi di sini: itu bisa
                // memunculkan pemilih akun berulang kali dan mengganggu login yang sedang berjalan.
                delay(700L * (percobaan + 1))
            }
        }
        return null
    }

    /**
     * Pastikan token sesi benar-benar terbentuk setelah login.
     *
     * Bila pembuatan sesi saat login gagal (jaringan lemah, server baru bangun), percobaan diulang
     * di latar dengan jeda bertahap selama token Google dari login masih berlaku. Tanpa ini sesi
     * tidak ada dan semua permintaan beridentitas mulai ditolak sekitar satu jam kemudian.
     */
    private fun pastikanSesiPermanen(idTokenLogin: String) {
        if (!sessionToken.isNullOrBlank()) return
        syncScope.launch {
            var jeda = 3_000L
            repeat(8) {
                if (!sessionToken.isNullOrBlank() || !isSignedIn) return@launch
                val sesi = cloud.createSession(idToken ?: idTokenLogin).getOrNull()
                if (!sesi.isNullOrBlank()) {
                    sessionToken = sesi
                    perluMasukUlang = false
                    sesiTerakhirSehat = System.currentTimeMillis()
                    return@launch
                }
                delay(jeda)
                jeda = (jeda * 2).coerceAtMost(240_000L)
            }
        }
    }

    /** Login Google lewat Account Picker, lalu simpan sesi + dorong profil ke server. */
    suspend fun signInWithGoogle(context: Context): GoogleSignInResult {
        val result = GoogleAuth.signIn(context)
        if (result is GoogleSignInResult.Success) {
            // Simpan salinan akun sebelumnya: kalau server tidak sempat menjawab, tag/status
            // Developer yang sudah benar tidak ikut hilang hanya karena login ulang.
            val lama = currentUser
            // Simpan ID token lebih dulu supaya upsertProfile di bawah ikut terbukti identitasnya.
            idToken = result.idToken
            idTokenAt = System.currentTimeMillis()
            currentUser = result.user
            // Langsung tukar dengan token sesi permanen. Tanpa ini aplikasi hanya bergantung pada
            // ID token Google yang berlaku ±1 jam; begitu aplikasi dibuka lagi setelah token itu
            // tua, permintaan beridentitas ditolak dan layar "sesi perlu diperbarui" muncul
            // padahal pengguna baru saja masuk.
            buatSesiDenganPemulihan(result.idToken)?.let { token ->
                sessionToken = token
                perluMasukUlang = false
                sesiTerakhirSehat = System.currentTimeMillis()
            }
            // Balasan upsert membawa identitas lengkap dari server (tag, status Developer,
            // gaya pita, bingkai, ID publik). Dulu nilainya dibuang, sehingga di layar Profil
            // tag/centang baru muncul setelah sinkronisasi latar selesai — dan kalau
            // sinkronisasi itu gagal, tag seolah "tidak kembali" setelah login.
            pastikanSesiPermanen(result.idToken)
            val profilServer = cloud.upsertProfile(result.user).getOrNull()
            currentUser = gabungkanProfil(lama, profilServer ?: result.user)
            // Samakan identitas SEKARANG (bukan hanya di latar), supaya panel Developer/admin
            // langsung terbuka dan label/tag pasti sudah benar sebelum layar pertama digambar.
            sinkronkanIdentitas()
            syncScope.launch { pullFromCloud() }
        }
        return result
    }

    /**
     * Keluar dari akun.
     *
     * Riwayat tonton yang sedang berjalan ikut dihentikan di sisi UI (`PlayerHub.close()`),
     * sebab kalau pemutar masih jalan setelah akun berganti, posisi tonton akun lama akan
     * tercatat sebagai milik akun yang baru — inilah penyebab riwayat “nyasar” antar akun.
     */
    /** Login dengan memilih akun secara eksplisit (dipakai saat login otomatis gagal). */
    suspend fun pickGoogleAccount(context: Context): GoogleSignInResult {
        val result = GoogleAuth.pickAccount(context)
        if (result is GoogleSignInResult.Success) {
            val lama = currentUser
            idToken = result.idToken
            idTokenAt = System.currentTimeMillis()
            currentUser = result.user
            buatSesiDenganPemulihan(result.idToken)?.let { token ->
                sessionToken = token
                perluMasukUlang = false
                sesiTerakhirSehat = System.currentTimeMillis()
            }
            pastikanSesiPermanen(result.idToken)
            val profilServer = cloud.upsertProfile(result.user).getOrNull()
            currentUser = gabungkanProfil(lama, profilServer ?: result.user)
            // Sama seperti signInWithGoogle: identitas segar ditarik langsung supaya status
            // Developer/admin dan tag langsung benar begitu masuk.
            sinkronkanIdentitas()
            syncScope.launch { pullFromCloud() }
        }
        return result
    }

    /**
     * Kapan sesi terakhir kali terbukti sehat. Dipakai untuk mencegah pemeriksaan berulang.
     *
     * Dulu `pastikanSesi()` dipanggil setiap 15 detik dari layar utama; setiap panggilan
     * menghubungi server dan bisa memicu pembuatan sesi baru. Efeknya terasa seperti "sesi
     * diperbarui terus" dan membuat pengguna harus login ulang. Sekarang pemeriksaan dibatasi
     * (maksimal sekali per 10 menit) dan dipakai bersama oleh semua layar.
     */
    @Volatile
    private var sesiTerakhirSehat: Long = 0L

    private val kunciSesi = kotlinx.coroutines.sync.Mutex()

    /**
     * Pastikan sesi masih bisa dipakai saat aplikasi dibuka.
     *
     * Sesi Kyora **permanen** sampai pengguna menekan Keluar. Karena itu fungsi ini bersifat
     * sangat konservatif: satu kegagalan jaringan atau sesi sementara tidak pernah mengeluarkan
     * pengguna. Token sesi lama tetap dipakai, dan pemeriksaan berikutnya dijadwalkan otomatis.
     */
    suspend fun pastikanSesi(paksa: Boolean = false): Boolean {
        if (!isSignedIn) return false
        val sekarang = System.currentTimeMillis()
        if (!paksa && sekarang - sesiTerakhirSehat < JEDA_PERIKSA_SESI_MS) return true

        return kunciSesi.withLock {
            if (!isSignedIn) return@withLock false
            val kini = System.currentTimeMillis()
            if (!paksa && kini - sesiTerakhirSehat < JEDA_PERIKSA_SESI_MS) return@withLock true

            // Sesi permanen belum ada (mis. setelah pembaruan aplikasi): buat sekali, senyap.
            if (sessionToken.isNullOrBlank()) {
                runCatching { pulihkanSesi() }
            }

            // Uji ringan beridentitas — hanya sekali. Kegagalan apa pun selain penolakan
            // identitas diperlakukan sebagai gangguan sementara dan TIDAK mengeluarkan pengguna.
            val uji = cloud.banStatus()
            if (uji.isSuccess) {
                perluMasukUlang = false
                sesiTerakhirSehat = System.currentTimeMillis()
                // Samakan id kita dengan server (arah pesan di percakapan) tapi jangan menahan UI.
                syncScope.launch { runCatching { sinkronkanIdentitas() } }
                return@withLock true
            }

            val pesan = uji.exceptionOrNull()?.message.orEmpty()
            val ditolak = pesan.contains("Login Google", ignoreCase = true) ||
                pesan.contains("sesi", ignoreCase = true) ||
                pesan.contains("401", ignoreCase = true)
            if (!ditolak) {
                // Jaringan/server bermasalah — sesi lokal tetap dianggap sah.
                return@withLock true
            }

            // Coba buat ulang sesi dari akun Google di perangkat, sekali. Kalau gagal, jangan
            // mengeluarkan pengguna: token sesi permanen masih tersimpan dan akan dicoba lagi
            // pada permintaan berikutnya.
            if (runCatching { pulihkanSesi() }.getOrNull() == PemulihanSesi.BERHASIL) {
                sesiTerakhirSehat = System.currentTimeMillis()
                perluMasukUlang = false
            }
            true
        }
    }

    /* -------------------------------------------------------------- notifikasi anime ---- */

    /**
     * Satu sakelar untuk SEMUA kabar Kyora: episode/anime baru, rilis aplikasi, balasan
     * komentar, dan balasan di percakapan pribadi. Dulu ada dua sakelar terpisah (episode vs
     * balasan); sekarang disatukan.
     *
     * Pilihannya disimpan di perangkat, **tetapi hanya dianggap menyala kalau izin notifikasi
     * Android benar-benar diberikan**. Jadi saat izin belum ada, sakelarnya tampil mati — tidak
     * ada lagi keadaan "kelihatan aktif padahal tidak akan pernah muncul". Begitu izin diberikan,
     * pilihannya berlaku kembali tanpa perlu diatur ulang.
     */
    var notif: Boolean
        get() {
            if (!prefs.getBoolean(KEY_NOTIF, true)) return false
            return izinNotifikasiDiberikan()
        }
        set(v) = prefs.edit().putBoolean(KEY_NOTIF, v).apply()

    /** Nama lama untuk [notif] \u2014 dipertahankan agar kode lain tetap jalan. */
    var notifAnime: Boolean
        get() = notif
        set(v) { notif = v }

    /** Benar bila aplikasi boleh menampilkan notifikasi di perangkat ini. */
    fun izinNotifikasiDiberikan(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    /** Id fisik perangkat, dipakai server untuk mengganti token lama saat FCM merotasi token. */
    private fun idPerangkat(): String = runCatching {
        android.provider.Settings.Secure.getString(
            appContext.contentResolver,
            android.provider.Settings.Secure.ANDROID_ID,
        ).orEmpty()
    }.getOrDefault("")

    /**
     * Daftarkan token aktif dan lepaskan token lama perangkat ini bila pernah berubah.
     * Mencegah server mengirim event yang sama dua kali ke token lama + token baru.
     */
    private suspend fun daftarkanTokenAman(token: String, aktif: Boolean) {
        val lama = prefs.getString(KEY_PUSH_TOKEN, "").orEmpty()
        if (lama.isNotBlank() && lama != token) {
            runCatching { cloud.unregisterDevice(lama) }
        }
        runCatching { cloud.registerDevice(token, aktif, aktif, idPerangkat()) }
        prefs.edit().putString(KEY_PUSH_TOKEN, token).apply()
    }

    /** Daftarkan token perangkat ini (dipakai juga saat Firebase merotasi token). */
    suspend fun daftarkanTokenPerangkat(token: String) {
        if (!isSignedIn || token.isBlank()) return
        daftarkanTokenAman(token, notif)
    }

    /**
     * Selaraskan keadaan notifikasi dengan server.
     *
     * Dipanggil saat aplikasi dibuka dan setelah masuk: kalau menyala, token perangkat
     * didaftarkan; kalau dimatikan, server diberi tahu supaya berhenti mengirim.
     */
    suspend fun sinkronkanNotifikasi() {
        if (!isSignedIn) return
        val token = PushTokens.ambil()
        if (token == null) {
            // Belum ada token: setidaknya samakan sakelar di server supaya perilakunya konsisten.
            runCatching { cloud.setPushEnabled(notif) }
            return
        }
        // Satu nilai untuk semua kabar (episode + balasan).
        daftarkanTokenAman(token, notif)
    }

    /** Kirim notifikasi uji ke perangkat ini. `null` = gagal menghubungi server. */
    suspend fun ujiNotifikasi(): Int? =
        cloud.kirimNotifikasiUji().getOrNull()

    /**
     * Dipanggil dari sakelar "Notifikasi" di Profil \u2014 satu sakelar untuk semua kabar Kyora
     * (episode/rilis + balasan). Menyalakan/mematikan sekaligus di perangkat dan di server.
     */
    suspend fun aturNotifikasi(aktif: Boolean) {
        notif = aktif
        if (!isSignedIn) return
        val token = PushTokens.ambil()
        if (token != null) daftarkanTokenAman(token, aktif)
        else runCatching { cloud.setPushEnabled(aktif) }
    }

    /** Nama lama \u2014 kini sama dengan [aturNotifikasi]. */
    suspend fun aturNotifikasiAnime(aktif: Boolean) = aturNotifikasi(aktif)

    /** Nama lama \u2014 kini sama dengan [aturNotifikasi]. */
    suspend fun aturNotifikasiBalasan(aktif: Boolean) = aturNotifikasi(aktif)

    suspend fun signOut(context: Context) {
        GoogleAuth.signOut(context)
        // Lepaskan perangkat ini dari daftar notifikasi, lalu hapus sesi di server.
        runCatching { cloud.unregisterDevice(PushTokens.ambil()) }
        runCatching { cloud.endSession() }
        currentUser = null
        idToken = null
        idTokenAt = 0L
        sessionToken = null
        ban = null
        perluMasukUlang = false
    }

    /**
     * Bersihkan **seluruh** jejak akun di perangkat supaya aplikasi kembali seperti baru dipasang.
     *
     * Dipanggil setelah [signOut]. Sebelumnya keluar dari akun hanya melepas kredensial Google dan
     * sesi, sementara preferensi pemutar, penanda onboarding, cache katalog, sampai catatan riwayat
     * lokal tetap tertinggal \u2014 sehingga aplikasi masih \u201cterasa\u201d milik akun sebelumnya.
     *
     * Yang dihapus: identitas, sesi & token, bendera pemblokiran, preferensi pemutar, penanda
     * onboarding/splash/pengumuman, angka belum-dibaca, cache katalog, dan riwayat tontonan lokal.
     * Karena syarat & ketentuan ikut dibersihkan, layar penyambut (onboarding) muncul lagi \u2014
     * persis seperti pemasangan pertama.
     *
     * Yang **sengaja dipertahankan**: berkas episode yang sudah diunduh (`filesDir/kyora_downloads`).
     * Unduhan adalah milik perangkat \u2014 menghapusnya hanya karena pengguna keluar dari akun akan
     * membuang kuota dan tontonan offline yang sudah disiapkan.
     */
    suspend fun bersihkanUntukKeluar(context: Context) {
        signOut(context)

        // Prefs dibersihkan dengan `commit()` supaya benar-benar selesai sebelum layar berganti;
        // kalau tidak, penyambut bisa membaca sisa penanda lama dan terlihat \u201csalah\u201d.
        try {
            prefs.edit().clear().commit()
        } catch (_: Exception) {
            prefs.edit().clear().apply()
        }

        // Cache katalog (memori + disk) ikut dibuang: tanpa ini halaman akun lama masih terbaca
        // dari cache sehingga aplikasi tidak benar-benar terasa seperti baru dipasang.
        runCatching { api.bersihkanCache() }
        runCatching { appContext.cacheDir.deleteRecursively() }

        // State di memori yang tidak ikut tersimpan di prefs.
        serverUserId = ""
        unread = UnreadCounts()
        remoteConfig = RemoteConfig()

        // Riwayat tontonan lokal mengikuti akun \u2014 muat ulang setelah ruangnya berganti.
        KyoraWatchHistory.muatUlang()
        KyoraDownloads.muat(appContext)
    }

    /* ------------------------------------------------------- konfigurasi pemilik ---- */

    /**
     * Konfigurasi terakhir dari backend.
     *
     * Disimpan sebagai state Compose supaya layar mana pun yang membacanya ikut diperbarui
     * begitu nilainya berubah (mis. mode perawatan baru dimatikan pemilik).
     */
    var remoteConfig by mutableStateOf(RemoteConfig())
        private set

    /** Tarik konfigurasi terbaru; kembaliannya nilai yang berlaku sekarang. */
    suspend fun refreshRemoteConfig(): RemoteConfig {
        if (!cloud.configured) return remoteConfig
        cloud.settings().onSuccess { remoteConfig = it }
        return remoteConfig
    }

    /** Sudah pernah ditutup pengguna di perangkat ini? Supaya popup tidak muncul berulang. */
    fun broadcastAlreadyShown(popup: BroadcastPopup): Boolean =
        prefs.getString(KEY_BROADCAST_SEEN, null) == popup.fingerprint

    fun markBroadcastShown(popup: BroadcastPopup) {
        prefs.edit().putString(KEY_BROADCAST_SEEN, popup.fingerprint).apply()
    }

    /* --------------------------------------------------------------- panel pemilik ---- */

    suspend fun saveSetting(key: String, value: JSONObject): Result<Unit> {
        val result = cloud.putSetting(key, value)
        if (result.isSuccess) refreshRemoteConfig()
        return result
    }

    suspend fun admins(): Result<List<AdminEntry>> = cloud.admins()

    suspend fun addAdmin(
        email: String,
        tag: String = "",
        isDeveloper: Boolean? = null,
        name: String = "",
        userId: String = "",
    ): Result<AksiHasil> = cloud.addAdmin(email, tag, isDeveloper, name = name, userId = userId)

    suspend fun removeAdmin(email: String): Result<Unit> = cloud.removeAdmin(email)

    /** Minta backend membaca rilis terbaru dari GitHub Release. */
    suspend fun refreshUpdateInfo(): Result<AppUpdate?> {
        val result = cloud.refreshUpdate()
        if (result.isSuccess) refreshRemoteConfig()
        return result
    }

    /**
     * Periksa pembaruan **secepat mungkin** saat aplikasi dibuka.
     *
     * Dipisah dari [refreshUpdateInfo] karena dua hal:
     *  - **Tidak menahan startup.** Dipanggil di latar belakang begitu pengguna masuk aplikasi,
     *    jadi indikator pembaruan muncul begitu datanya tiba — bukan setelah splash selesai.
     *  - **Tidak berulang.** Hasilnya diingat 60 detik, jadi membuka-tutup aplikasi berkali-kali
     *    tidak membanjiri server maupun menguras baterai/kuota.
     */
    suspend fun refreshUpdateInfoCepat(): Result<AppUpdate?> {
        val sekarang = System.currentTimeMillis()
        if (sekarang - prefs.getLong(KEY_UPDATE_CHECKED_AT, 0L) < 60_000L) {
            return Result.success(remoteConfig.update)
        }
        prefs.edit().putLong(KEY_UPDATE_CHECKED_AT, sekarang).apply()
        return refreshUpdateInfo()
    }

    /* ------------------------------------------ jeda ganti profil 24 jam (lokal) ---- */

    /** Jeda antar-perubahan nama, foto, dan background: 1× per 24 jam, dicatat di perangkat. */
    private val JEDA_GANTI_MS = 24L * 60 * 60 * 1000

    private fun kunciJeda(jenis: String): String = "jeda_ganti_${jenis}_${currentUser?.id ?: "anon"}"

    /** Sisa jeda (ms) sebelum [jenis] ("nama", "foto", "background") boleh diganti lagi; 0 = boleh. */
    fun sisaJedaGanti(jenis: String): Long {
        if (AccountConfig.isOwner(currentUser?.email)) return 0L
        val terakhir = prefs.getLong(kunciJeda(jenis), 0L)
        if (terakhir <= 0L) return 0L
        return (terakhir + JEDA_GANTI_MS - System.currentTimeMillis()).coerceAtLeast(0L)
    }

    private fun catatGanti(jenis: String) {
        if (AccountConfig.isOwner(currentUser?.email)) return
        prefs.edit().putLong(kunciJeda(jenis), System.currentTimeMillis()).apply()
    }

    private fun gagalJeda(jenis: String, label: String): Result<Unit>? {
        val sisa = sisaJedaGanti(jenis)
        if (sisa <= 0L) return null
        val jam = sisa / 3_600_000L
        val menit = (sisa % 3_600_000L) / 60_000L
        val teks = if (jam > 0) "$jam jam $menit menit" else "${menit.coerceAtLeast(1)} menit"
        return Result.failure(ApiException("$label hanya bisa diganti 1× per 24 jam. Coba lagi dalam $teks."))
    }

    /**
     * Ubah nama tampilan.
     *
     * Server hanya menerima **sekali per jam**; hasilnya dikembalikan apa adanya supaya antarmuka
     * bisa menampilkan alasannya (mis. "coba lagi dalam 43 menit") alih-alih diam-diam gagal.
     */
    suspend fun updateUsername(name: String): Result<Unit> {
        val user = currentUser ?: return Result.failure(ApiException("Belum login"))
        val bersih = name.trim()
        if (bersih.isBlank()) return Result.failure(ApiException("Nama tidak boleh kosong"))
        if (bersih == user.username) return Result.success(Unit)
        gagalJeda("nama", "Nama")?.let { return it }
        val updated = user.copy(username = bersih)
        return cloud.upsertProfile(updated)
            .map { tersimpan ->
                // Pakai balasan server: di situ ada waktu kapan nama boleh diubah lagi.
                currentUser = tersimpan.copy(
                    nameChangeAvailableAt = tersimpan.nameChangeAvailableAt,
                )
                catatGanti("nama")
            }
            .recoverCatching { err ->
                throw err
            }
    }

    /**
     * Ganti gaya pita tag DEVELOPER.
     *
     * Khusus pemilik asli - server menolak akun lain. Profil lokal ikut diperbarui supaya tag di
     * layar langsung memakai gaya baru tanpa perlu memuat ulang.
     */
    suspend fun simpanGayaTagDev(style: String, sebagaiDev: Boolean = true): Result<Unit> {
        val user = currentUser ?: return Result.failure(ApiException("Belum login"))
        return cloud.simpanGayaTagDev(style).map {
            // `currentUser` mencatat ulang lencana bersama di setter-nya, jadi pita/title baru
            // langsung terbaca oleh chat, komentar, dan halaman profil.
            currentUser = if (sebagaiDev) user.copy(devTagStyle = style) else user.copy(adminTagStyle = style)
        }
    }

    /**
     * Simpan gaya badge **PREMIUM** milik Developer/admin yang juga membeli Premium. Disimpan di
     * kolom terpisah dari gaya badge peran, jadi keduanya bisa tampil beda.
     */
    suspend fun simpanGayaPremium(style: String): Result<Unit> {
        val user = currentUser ?: return Result.failure(ApiException("Belum login"))
        return cloud.simpanGayaTagDev(style, untukPremium = true).map {
            currentUser = user.copy(premiumTagStyle = style)
        }
    }

    /** Simpan bingkai foto profil (khusus Developer & admin). */
    suspend fun simpanBingkaiFoto(style: String): Result<Unit> {
        val user = currentUser ?: return Result.failure(ApiException("Belum login"))
        return cloud.simpanBingkaiFoto(style).map {
            // Sama seperti tag: cache lencana ikut diperbarui, jadi bingkai langsung terpakai.
            currentUser = user.copy(avatarFrame = style)
        }
    }

    /** Pasang/lepas border koleksi Kyrstal sebagai bingkai foto (berlaku untuk semua pengguna). */
    suspend fun pasangBorder(id: String, warnaHex: List<String>? = null): Result<Unit> {
        val user = currentUser ?: return Result.failure(ApiException("Belum login"))
        val kode = if (warnaHex != null && id.isNotBlank()) "$id,w=${warnaHex.joinToString("-")}" else id
        return cloud.kyrstalPasang(id, warnaHex).map { currentUser = user.copy(avatarFrame = kode) }
    }

    /* --------------------------------------------------------------- lewati intro ---- */

    /** Cache dalam memori: kunci `slug|episode`. */
    private val cacheSkip = mutableMapOf<String, SkipTimes>()

    /**
     * Jendela intro/outro sebuah episode.
     *
     * Hasilnya di-cache di memori supaya mengganti kualitas atau memutar ulang episode yang sama
     * tidak memanggil backend lagi. Yang kosong pun ikut disimpan — backend sudah mencatatnya
     * sebagai "tidak ada data", jadi mengulanginya hanya menambah waktu tunggu.
     */
    suspend fun skipTimes(anime: String, episode: String, judul: String, panjang: Int): SkipTimes {
        // Panjang ikut jadi kunci cache: hasil "tidak ada data" saat panjang belum diketahui
        // tidak boleh menutup percobaan berikutnya yang memakai panjang sebenarnya.
        val kunci = "$anime|$episode|${if (panjang > 0) "L" else "u"}"
        cacheSkip[kunci]?.let { return it }
        val hasil = cloud.skipTimes(anime, episode, judul, panjang).getOrNull() ?: SkipTimes()
        cacheSkip[kunci] = hasil
        return hasil
    }

    /** Tandai intro/outro sebuah anime — khusus Developer. Cache-nya ikut diperbarui. */
    suspend fun simpanSkipManual(
        anime: String,
        episode: String,
        opStart: Float? = null,
        opEnd: Float? = null,
        edStart: Float? = null,
        edEnd: Float? = null,
    ): Result<SkipTimes> {
        val hasil = cloud.simpanSkipManual(anime, episode, opStart, opEnd, edStart, edEnd)
        if (hasil.isSuccess) {
            // Tanda Developer berlaku untuk SELURUH seri, jadi seluruh cache episode judul ini
            // dibuang — bukan hanya kunci episode yang sedang dibuka. Tanpa ini, episode lain
            // akan tetap memakai hasil lama sampai aplikasi ditutup.
            cacheSkip.keys.filter { it.startsWith("$anime|") }.forEach { cacheSkip.remove(it) }
        }
        return hasil
    }

    /** Hapus tanda Developer, kembali ke data otomatis. */
    suspend fun hapusSkipManual(anime: String, episode: String): Result<Unit> {
        val hasil = cloud.hapusSkipManual(anime, episode)
        if (hasil.isSuccess) {
            cacheSkip.keys.filter { it.startsWith("$anime|") }.forEach { cacheSkip.remove(it) }
        }
        return hasil
    }

    /** Kirim sampel lompatan untuk dipelajari backend. Kegagalan diabaikan. */
    suspend fun kirimSampelSeek(anime: String, episode: String, dari: Float, ke: Float) {
        cloud.kirimSampelSeek(anime, episode, dari, ke)
    }

    /** Ikon profil pilihan dari pengaturan (diunggah Developer). */
    val avatarIcons: List<AvatarIcon> get() = remoteConfig.avatarIcons

    /**
     * Ganti foto profil.
     *
     * [url] sudah berupa hasil unggahan (mis. ke layanan gambar). Server menyimpannya, lalu
     * aplikasi menerima kembali profil yang sudah diperbarui.
     */
    suspend fun gantiAvatar(url: String): Result<Unit> {
        val user = currentUser ?: return Result.failure(ApiException("Belum login"))
        if (url == user.avatarUrl) return Result.success(Unit)
        // Foto profil GIF khusus Premium/admin/Developer.
        if (urlGif(url) && !punyaAksesPremium()) {
            return Result.failure(ApiException("Foto profil GIF khusus Premium. Buka Premium untuk memasangnya."))
        }
        gagalJeda("foto", "Foto profil")?.let { return it }
        return cloud.updateAvatar(user, url).map { tersimpan -> currentUser = tersimpan; catatGanti("foto") }
    }

    /** `true` bila [url] menunjuk berkas GIF (abaikan query/fragmen). */
    private fun urlGif(url: String): Boolean =
        url.substringBefore('#').substringBefore('?').lowercase().endsWith(".gif")

    /** Simpan / lepas background kartu profil, termasuk blur, jenis media, dan transformasi. */
    suspend fun simpanBackground(
        url: String,
        blur: Boolean,
        type: String = "image",
        scale: Float = 1f,
        shiftX: Float = 0f,
        shiftY: Float = 0f,
    ): Result<Unit> {
        val user = currentUser ?: return Result.failure(ApiException("Belum login"))
        // Background profil khusus Premium/admin/Developer. Menghapus banner (URL kosong)
        // tetap boleh supaya akun yang Premium-nya habis bisa membersihkannya.
        if (url.isNotBlank() && !punyaAksesPremium()) {
            return Result.failure(ApiException("Background profil khusus Premium. Buka Premium untuk memasangnya."))
        }
        // Hanya mengganti gambar/video yang kena jeda; atur blur/posisi tetap bebas.
        val gantiMedia = url != user.backgroundUrl
        // Akun tanpa hak yang menghapus background lamanya dikecualikan dari jeda 24 jam
        // (dan tidak memulai jeda baru) — background itu memang tidak boleh ada.
        val bersihkanTanpaHak = url.isBlank() && !punyaAksesPremium()
        if (gantiMedia && !bersihkanTanpaHak) gagalJeda("background", "Background")?.let { return it }
        return cloud.updateBackground(user, url, blur, type, scale, shiftX, shiftY)
            .map { tersimpan ->
                currentUser = tersimpan
                if (gantiMedia && !bersihkanTanpaHak) catatGanti("background")
            }
    }

    /**
     * Hapus otomatis background profil milik akun yang bukan Premium/admin/Developer — mis.
     * sisa dari sebelum fitur ini jadi Premium, atau Premium yang sudah habis. Berlaku walau
     * banner itu baru diganti dan masih kena jeda 24 jam. Dipanggil saat sesi dimulai.
     */
    suspend fun bersihkanBackgroundTanpaHak() {
        val user = currentUser ?: return
        if (user.backgroundUrl.isNullOrBlank() || punyaAksesPremium()) return
        simpanBackground(url = "", blur = false)
    }

    /** Simpan daftar ikon profil pilihan — khusus pemilik/Developer. */
    suspend fun simpanIkonProfil(items: JSONArray): Result<Unit> {
        val hasil = cloud.saveAvatarIcons(items)
        if (hasil.isSuccess) refreshRemoteConfig()
        return hasil
    }

    fun updateRole(role: UserRole) {
        val user = currentUser ?: return
        currentUser = user.copy(role = role)
    }

    /* ------------------------------------------------------------- gerbang premium ---- */

    /**
     * Apakah akun ini berhak atas fitur Premium.
     *
     * Satu-satunya tempat aturan itu ditulis: masa aktif Premium masih berjalan, **atau** akun
     * berperan admin, **atau** ia Developer utama (pemilik). Semua gerbang fitur memakai ini
     * supaya daftar fitur Premium tidak pernah berbeda antar layar.
     */
    fun punyaAksesPremium(sekarang: Long = System.currentTimeMillis()): Boolean {
        val u = currentUser ?: return false
        return u.premiumUntil > sekarang || u.role == UserRole.ADMIN || u.isDeveloper ||
            AccountConfig.isOwner(u.email)
    }

    /** Batas komentar per episode: 5 untuk pengguna biasa, 15 untuk Premium/admin/Developer. */
    fun batasKomentarPerEpisode(): Int = if (punyaAksesPremium()) 15 else 5

    /** Teks pengingat batas komentar — satu bentuk kalimat untuk server & aplikasi. */
    fun pesanBatasKomentar(): String =
        "Batas ${batasKomentarPerEpisode()} komentar per episode. Premium: 15 komentar."

    /**
     * Bersihkan sisa fitur Premium milik akun yang tidak berhak.
     *
     * Dipanggil setiap kali sesi dimulai: popup chat dipaksa mati (termasuk nilai lamanya di
     * `SharedPreferences`) dan tema latar yang pernah dipasang **dihapus**, bukan sekadar
     * disembunyikan.
     */
    fun bersihkanFiturPremiumLokal() {
        // Belum ada akun yang dikenal (mis. baru membuka aplikasi) — jangan sentuh apa pun.
        if (currentUser == null) return
        if (punyaAksesPremium()) return
        _chatPopupAktif = false
        prefs.edit().putBoolean(KEY_CHAT_POPUP, false).apply()
        ThemeStore.hapusTersimpan(appContext, currentUser?.id)
        com.kyora.app.ui.theme.StyleStore.hapusTemaLatar(appContext, currentUser?.id)
    }

    /* -------------------------------------------------------------------- settings ---- */

    var preferQuality: String
        get() = prefs.getString(KEY_QUALITY, "720p") ?: "720p"
        set(v) = prefs.edit().putString(KEY_QUALITY, v).apply()

    /** Server video yang diutamakan (1–3). Bila tidak tersedia untuk sebuah episode, pemutar memilih server lain. */
    var serverUtama: Int
        get() = prefs.getInt(KEY_SERVER, 1).coerceIn(1, 3)
        set(v) = prefs.edit().putInt(KEY_SERVER, v.coerceIn(1, 3)).apply()

    /** Header percakapan disembunyikan; diingat untuk semua layar chat. */
    var headerChatTersembunyi: Boolean
        get() = prefs.getBoolean("hide_chat_header", false)
        set(v) = prefs.edit().putBoolean("hide_chat_header", v).apply()

    /**
     * Popup chat mengambang kecil di dalam aplikasi (diatur dari Pengaturan Chat Manager).
     *
     * Fitur Premium: akun tanpa hak **selalu** membaca `false`, dan nilai lamanya dihapus dari
     * penyimpanan — supaya pengaturan yang dibeli lalu kedaluwarsa tidak menyisakan perilaku
     * setengah aktif.
     */
    private var _chatPopupAktif by mutableStateOf(false)
    var chatPopupAktif: Boolean
        get() {
            if (!punyaAksesPremium()) {
                if (_chatPopupAktif || prefs.getBoolean(KEY_CHAT_POPUP, false)) {
                    _chatPopupAktif = false
                    prefs.edit().putBoolean(KEY_CHAT_POPUP, false).apply()
                }
                return false
            }
            return _chatPopupAktif
        }
        set(v) {
            val boleh = v && punyaAksesPremium()
            _chatPopupAktif = boleh
            prefs.edit().putBoolean(KEY_CHAT_POPUP, boleh).apply()
        }

    /** Muat ulang sakelar popup dari penyimpanan, tetap tunduk pada gerbang Premium. */
    fun muatChatPopup() {
        _chatPopupAktif = punyaAksesPremium() && prefs.getBoolean(KEY_CHAT_POPUP, false)
        if (!punyaAksesPremium()) prefs.edit().putBoolean(KEY_CHAT_POPUP, false).apply()
    }

    /**
     * Ikon popup chat disembunyikan (ditekan lama) — yang tersisa hanya tab tipis di tepi layar
     * untuk memunculkannya lagi. Diingat antar sesi.
     */
    private var _chatIkonDisembunyikan by mutableStateOf(prefs.getBoolean(KEY_CHAT_IKON_SEMBUNYI, false))
    var chatIkonDisembunyikan: Boolean
        get() = _chatIkonDisembunyikan
        set(v) {
            _chatIkonDisembunyikan = v
            prefs.edit().putBoolean(KEY_CHAT_IKON_SEMBUNYI, v).apply()
        }

    /** Tampilkan judul English (bila ada) di seluruh aplikasi. */
    var judulEnglish: Boolean
        get() = prefs.getBoolean("judul_english", false)
        set(v) = prefs.edit().putBoolean("judul_english", v).apply()

    /** Cache judul English per judul asli; terpisah supaya tidak membengkakkan prefs utama. */
    val judulEnPrefs: SharedPreferences =
        appContext.getSharedPreferences("kyora_judul_en", Context.MODE_PRIVATE)

    var popupXp: Boolean
        get() = prefs.getBoolean("popup_xp", true)
        set(v) = prefs.edit().putBoolean("popup_xp", v).apply()

    var popupLevel: Boolean
        get() = prefs.getBoolean("popup_level", true)
        set(v) = prefs.edit().putBoolean("popup_level", v).apply()

    /**
     * Cache leaderboard di memori, dipakai bersama banner Explore dan halaman Leaderboard.
     *
     * Selama cache masih segar ([UMUR_CACHE_LEADERBOARD_MS]) server tidak ditanya lagi, jadi
     * membuka-tutup Explore/Leaderboard tidak memuat ulang terus. Penyegaran manual memakai
     * `paksa = true`. Data lama tetap boleh ditampilkan lebih dulu lewat [donasiTersimpan] dan
     * [levelTersimpan] sementara data baru dimuat.
     */
    private class CacheDaftar<T>(val at: Long, val limit: Int, val data: List<T>)

    @Volatile private var cacheDonasi: CacheDaftar<DonationLeaderEntry>? = null
    @Volatile private var cacheLevel: CacheDaftar<LevelLeaderEntry>? = null
    @Volatile private var cacheGiveaway: CacheDaftar<GiveawayLeaderEntry>? = null
    private val UMUR_CACHE_LEADERBOARD_MS = 120_000L

    /** Daftar donatur terakhir yang berhasil dimuat (boleh sudah lama), atau null bila belum ada. */
    fun donasiTersimpan(): List<DonationLeaderEntry>? = cacheDonasi?.data

    /** Daftar Level terakhir yang berhasil dimuat (boleh sudah lama), atau null bila belum ada. */
    fun levelTersimpan(limit: Int = 100): List<LevelLeaderEntry>? =
        cacheLevel?.takeIf { it.limit >= limit }?.data?.take(limit)

    /** Daftar Giveaway terakhir yang berhasil dimuat (boleh sudah lama), atau null bila belum ada. */
    fun giveawayTersimpan(): List<GiveawayLeaderEntry>? = cacheGiveaway?.data

    /** Peringkat Giveaway: pemberi gift/giveaway Premium dengan total hari terbanyak. */
    suspend fun leaderboardGiveaway(paksa: Boolean = false): Result<List<GiveawayLeaderEntry>> {
        val c = cacheGiveaway
        if (!paksa && c != null && System.currentTimeMillis() - c.at < UMUR_CACHE_LEADERBOARD_MS) {
            return Result.success(c.data)
        }
        return cloud.leaderboardGiveaway().onSuccess {
            cacheGiveaway = CacheDaftar(System.currentTimeMillis(), 0, it)
        }
    }

    /** Peringkat donatur Saweria, diurutkan dari total donasi terbesar. */
    suspend fun leaderboardDonasi(paksa: Boolean = false): Result<List<DonationLeaderEntry>> {
        val c = cacheDonasi
        if (!paksa && c != null && System.currentTimeMillis() - c.at < UMUR_CACHE_LEADERBOARD_MS) {
            return Result.success(c.data)
        }
        return cloud.leaderboardDonasi("all").onSuccess {
            cacheDonasi = CacheDaftar(System.currentTimeMillis(), 0, it)
        }
    }

    /** Peringkat Level (XP). Developer utama sudah dikecualikan di server. */
    suspend fun leaderboardLevel(limit: Int = 100, paksa: Boolean = false): Result<List<LevelLeaderEntry>> {
        val c = cacheLevel
        if (!paksa && c != null && c.limit >= limit &&
            System.currentTimeMillis() - c.at < UMUR_CACHE_LEADERBOARD_MS
        ) {
            return Result.success(c.data.take(limit))
        }
        return cloud.leaderboardLevel(limit).onSuccess {
            val lama = cacheLevel
            // Daftar kecil milik banner tidak boleh menimpa daftar lengkap yang masih segar.
            val lamaMasihSegar = lama != null &&
                System.currentTimeMillis() - lama.at < UMUR_CACHE_LEADERBOARD_MS
            if (lama == null || limit >= lama.limit || !lamaMasihSegar) {
                cacheLevel = CacheDaftar(System.currentTimeMillis(), limit, it)
            }
        }
    }

    /** Detik tontonan yang belum diterima server. */
    fun xpTertunda(userId: String): Int = prefs.getInt("xp_tertunda_$userId", 0)
    fun setXpTertunda(userId: String, detik: Int) = prefs.edit().putInt("xp_tertunda_$userId", detik).apply()

    /** Jumlah klaim giveaway milikku yang sudah dirayakan lewat popup level; -1 = belum tercatat. */
    fun giftDirayakan(idGift: String): Int = prefs.getInt("gift_dirayakan_$idGift", -1)
    fun setGiftDirayakan(idGift: String, klaim: Int) = prefs.edit().putInt("gift_dirayakan_$idGift", klaim).apply()

    var autoplayNext: Boolean
        get() = prefs.getBoolean(KEY_AUTOPLAY, true)
        set(v) = prefs.edit().putBoolean(KEY_AUTOPLAY, v).apply()

    var gestures: Boolean
        get() = prefs.getBoolean(KEY_GESTURES, true)
        set(v) = prefs.edit().putBoolean(KEY_GESTURES, v).apply()

    /**
     * Tombol **Lewati Intro/Outro** aktif atau tidak. Bawaan: aktif.
     *
     * Kalau aktif, tombol muncul memakai data yang tersedia; kalau episode itu tidak punya data,
     * tombolnya memang tidak muncul. Kalau dimatikan, tombolnya tidak pernah muncul sama sekali.
     */
    var skipIntroAktif: Boolean
        get() = prefs.getBoolean(KEY_SKIP_INTRO, true)
        set(v) = prefs.edit().putBoolean(KEY_SKIP_INTRO, v).apply()

    var playbackSpeed: Float
        get() = prefs.getFloat(KEY_SPEED, 1f)
        set(v) = prefs.edit().putFloat(KEY_SPEED, v).apply()

    /**
     * Nama lama untuk [notif]. Notifikasi balasan kini bagian dari satu sakelar yang sama.
     *
     * Pilihan ini disinkronkan ke server (kolom `reply_push`) lewat [aturNotifikasiBalasan],
     * sehingga server berhenti mengirim notifikasi balasan ke perangkat ini — bukan sekadar
     * disembunyikan di antarmuka.
     */
    var commentNotifications: Boolean
        get() = notif
        set(v) { notif = v }

    var pipCoachSeen: Boolean
        get() = prefs.getBoolean(KEY_PIP_COACH, false)
        set(v) = prefs.edit().putBoolean(KEY_PIP_COACH, v).apply()

    /* --------------------------------------------------------------- jumlah belum dibaca ---- */

    /** Belum dibaca untuk lonceng (komentar) dan ikon Chat (DM + chat global). */
    var unread: UnreadCounts by mutableStateOf(UnreadCounts())
        private set

    /**
     * Segarkan angka belum dibaca.
     *
     * Dipanggil berkala dari beranda dan setiap kali kembali dari layar chat, jadi badge selalu
     * sesuai tanpa perlu membuka notifikasi.
     */
    suspend fun refreshUnread(): UnreadCounts {
        if (!cloud.configured || !isSignedIn) return unread
        cloud.unreadCounts().onSuccess { unread = it }
        return unread
    }

    /**
     * Bersihkan salinan **lokal** koleksi setelah data server dihapus.
     *
     * Tanpa ini, bookmark dan riwayat yang tersimpan di perangkat tetap terlihat — padahal di
     * server sudah kosong — sehingga pengguna mengira penghapusan gagal.
     */
    fun wipeLocalCollections() {
        prefs.edit()
            .remove(scoped(KEY_FAVOURITES))
            .remove(scoped(KEY_HISTORY))
            .apply()
    }

    /* ------------------------------------------------------------------- favourites ---- */

    fun favourites(): List<Anime> = readAnimeArray(scoped(KEY_FAVOURITES))

    fun isFavourite(slug: String): Boolean = favourites().any { it.slug == slug }

    /**
     * Lengkapi bookmark yang datanya masih tipis (tersimpan sebelum info lengkap ikut disimpan,
     * atau datang dari cloud): sinopsis, genre, studio, dan tanggal diambil dari detail anime.
     * Mengembalikan `true` bila ada yang berubah.
     */
    suspend fun lengkapiBookmark(): Boolean {
        val daftar = favourites()
        val kurang = daftar.filter { it.synopsis.isNullOrBlank() }.take(12)
        if (kurang.isEmpty()) return false
        val hasil = daftar.associateBy { it.slug }.toMutableMap()
        var berubah = false
        for (a in kurang) {
            val d = runCatching { detailTersimpan(a.slug) ?: detailAnime(a.slug) }.getOrNull() ?: continue
            hasil[a.slug] = a.dilengkapi(d)
            berubah = true
        }
        if (berubah) writeAnimeArray(scoped(KEY_FAVOURITES), daftar.map { hasil[it.slug] ?: it })
        return berubah
    }

    /**
     * Tandai/lepas bookmark. Penyimpanan lokal langsung berubah (UI responsif), lalu perubahan
     * disalin ke server di belakang.
     */
    fun toggleFavourite(a: Anime): Boolean {
        val list = favourites().toMutableList()
        val removed = list.removeAll { it.slug == a.slug }
        if (!removed) list.add(0, a)
        writeAnimeArray(scoped(KEY_FAVOURITES), list)

        currentUser?.let { user ->
            if (cloud.configured) {
                syncScope.launch {
                    if (removed) cloud.removeBookmark(user.id, a.slug)
                    else cloud.addBookmark(user.id, a)
                }
            }
        }
        return !removed
    }

    /* ---------------------------------------------------------------------- history ---- */

    /** Riwayat **mentah**: satu baris per episode. Dipakai untuk lanjut-tonton dan simpan posisi. */
    fun history(limit: Int = 60): List<HistoryEntry> = runCatching {
        val arr = JSONArray(prefs.getString(scoped(KEY_HISTORY), "[]"))
        (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.let(::parseHistoryEntry) }
            .sortedByDescending { it.updatedAt }
            .take(limit)
    }.getOrElse { emptyList() }

    /**
     * Riwayat **untuk ditampilkan**: satu baris per anime, bukan per episode.
     *
     * Sebelumnya menonton tiga episode anime yang sama menghasilkan tiga baris riwayat, sehingga
     * daftar terasa berisi judul berulang. Sekarang yang mewakili satu anime adalah **episode
     * paling tinggi** yang pernah ditonton — bukan episode terakhir yang dibuka. Ini penting:
     * kalau pengguna membuka ulang episode 1 dari anime yang sudah sampai episode 5, yang dicatat
     * tetap episode 5 (perkembangan tontonan tidak pernah mundur).
     *
     * Disebut "semua", urutannya tetap dari yang paling baru ditonton supaya terasa alami.
     */
    fun historyByAnime(limit: Int = 60): List<HistoryEntry> =
        history(500)
            .groupBy { it.animeSlug }
            .mapNotNull { (_, daftar) ->
                // Episode tertinggi menang; bila nomornya sama, yang paling baru diperbarui menang.
                daftar.maxWithOrNull(
                    compareBy({ episodeNumberFrom(it.episodeSlug) }, { it.updatedAt }),
                )
            }
            .sortedByDescending { it.updatedAt }
            .take(limit)

    /**
     * Episode yang pernah ditonton sebuah anime → nomor episode tertinggi yang tercatat.
     * Dipakai untuk menandai daftar episode di halaman detail.
     */
    fun watchedEpisodes(animeSlug: String): Map<String, HistoryEntry> =
        history(500).filter { it.animeSlug == animeSlug }.associateBy { it.episodeSlug }

    /** Entri riwayat terjauh (episode tertinggi) untuk sebuah anime — dipakai tombol lanjut-tonton. */
    fun historyFor(animeSlug: String): HistoryEntry? =
        history(500)
            .filter { it.animeSlug == animeSlug }
            .maxWithOrNull(compareBy({ episodeNumberFrom(it.episodeSlug) }, { it.updatedAt }))

    fun saveProgress(entry: HistoryEntry) {
        val list = history(200).filterNot { it.episodeSlug == entry.episodeSlug }.toMutableList()
        list.add(0, entry)
        writeHistory(list.take(200))

        currentUser?.let { user ->
            if (cloud.configured) {
                syncScope.launch { cloud.putHistory(user.id, entry) }
            }
        }
    }

    /**
     * Posisi lanjut-tonton sebuah episode.
     *
     * Dibatasi supaya tidak melewati durasi berkas: kalau posisi tersimpan sudah mendekati/melewati
     * durasi yang tercatat (mis. tontonan sebelumnya memakai berkas yang durasinya berbeda),
     * pemutaran dimulai dari awal. Inilah penyebab galat `IO_READ_POSITION_OUT_OF_RANGE`: pemutar
     * diminta membaca di posisi yang tidak ada di berkas.
     */
    fun resumePosition(episodeSlug: String): Long {
        val entri = history(200).firstOrNull { it.episodeSlug == episodeSlug } ?: return 0L
        if (entri.positionMs <= 0L) return 0L
        if (entri.durationMs > 0L && entri.positionMs >= (entri.durationMs * 0.95).toLong()) return 0L
        return entri.positionMs
    }


    /* -------------------------------------------------------------------- komentar ---- */

    /** Waktu komentar terakhir yang berhasil dikirim — dipakai menghitung jeda di antarmuka. */
    var lastCommentAt: Long
        get() = prefs.getLong(KEY_LAST_COMMENT, 0L)
        private set(v) = prefs.edit().putLong(KEY_LAST_COMMENT, v).apply()

    /** Sisa jeda (detik) sebelum boleh berkomentar lagi. `0` berarti sudah boleh. */
    fun commentCooldownRemaining(): Int {
        val lewat = (System.currentTimeMillis() - lastCommentAt) / 1000
        return (COMMENT_COOLDOWN_DETIK - lewat).coerceAtLeast(0L).toInt()
    }

    /**
     * Komentar bersih dari kata kasar?
     *
     * Diperiksa lebih dulu di perangkat supaya pengguna langsung dapat jawaban tanpa menunggu
     * jaringan. Server tetap memeriksa ulang — itu yang sebenarnya menjaga.
     */
    fun isCommentClean(text: String): Boolean = !KataKasar.terdeteksi(text)

    suspend fun comments(episodeSlug: String): List<Comment> =
        cloud.comments(episodeSlug, currentUser?.id).getOrDefault(emptyList())

    suspend fun postComment(
        episodeSlug: String,
        animeSlug: String?,
        body: String,
        parentId: String? = null,
    ): Result<Comment> {
        val user = currentUser
            ?: return Result.failure(ApiException("Kamu harus login untuk berkomentar"))
        if (body.isBlank()) return Result.failure(ApiException("Komentar tidak boleh kosong"))
        if (!isCommentClean(body)) {
            return Result.failure(
                ApiException("Ada kata yang tidak boleh dipakai. Tolong tulis dengan cara lain."),
            )
        }
        val sisa = commentCooldownRemaining()
        if (sisa > 0) {
            return Result.failure(
                ApiException("Sabar ya — beri jeda $sisa detik sebelum mengirim komentar lagi."),
            )
        }
        return cloud.postComment(episodeSlug, animeSlug, body.trim(), user, parentId)
            .onSuccess { lastCommentAt = System.currentTimeMillis() }
    }

    /* ------------------------------------------------------------------ pemblokiran ---- */

    /** Keadaan pemblokiran akun yang sedang masuk. `null` berarti tidak diblokir. */
    var ban: BanInfo? by mutableStateOf(null)
        private set

    /**
     * Periksa apakah akun ini sedang diblokir.
     *
     * Dipanggil saat aplikasi dibuka dan berkala; hasilnya menentukan apakah layar pemblokiran
     * ditampilkan. Dijawab server walau sedang diblokir, jadi alasannya selalu bisa ditampilkan.
     */
    suspend fun refreshBanStatus(): BanInfo? {
        if (!cloud.configured || !isSignedIn) {
            ban = null
            return null
        }
        cloud.banStatus()
            .onSuccess { info -> ban = if (info.banned) info else null }
        return ban
    }

    suspend fun bans(): Result<List<BanEntry>> = cloud.bans()

    suspend fun banUser(userId: String, reason: String, untilMs: Long): Result<AksiHasil> =
        cloud.banUser(userId, reason, untilMs)

    /* --------------------------------------------------- persetujuan Developer ---- */

    /** Permintaan admin yang menunggu persetujuan (Developer: semua, admin: miliknya). */
    suspend fun staffRequests(status: String = "pending"): Result<List<StaffRequest>> =
        cloud.staffRequests(status)

    suspend fun decideStaffRequest(id: String, approve: Boolean): Result<Unit> =
        cloud.decideStaffRequest(id, approve)

    suspend fun cancelStaffRequest(id: String): Result<Unit> = cloud.cancelStaffRequest(id)

    suspend fun unbanUser(userId: String): Result<Unit> = cloud.unbanUser(userId)

    /* -------------------------------------------------------------------- kotak masuk ---- */

    /**
     * Sisa notifikasi balasan **lama** dari server (kalau masih ada).
     *
     * Sejak notifikasi beranda dipindahkan ke perangkat, isi lonceng tidak lagi diambil dari sini —
     * lihat [notifikasiLokal]. Bidang ini tinggal wadah sementara untuk memindahkan baris lama.
     */
    var inbox: InboxState by mutableStateOf(InboxState())
        private set

    /**
     * Pindahkan sisa notifikasi lama, lalu berhenti menanyakan server.
     *
     * Aman dipanggil berulang: selama sisa data lama belum pernah terbaca, panggilan pertama
     * mengambilnya dari server dan memindahkannya ke daftar lokal; setelah itu penanda
     * [NotifikasiLokal.imporSelesai] membuat fungsi ini langsung selesai **tanpa permintaan
     * jaringan** — tidak ada gunanya menanyakan berulang kali daftar yang tidak lagi bertambah.
     */
    suspend fun refreshInbox(): InboxState {
        if (!cloud.configured || !isSignedIn) return inbox
        // Notifikasi komentar sepenuhnya lokal: tidak ada lagi impor/baca dari database.
        if (!NotifikasiLokal.imporSelesai(prefsNotif)) NotifikasiLokal.tandaiImporSelesai(prefsNotif)
        return inbox
    }

    /* ------------------------------------------------- notifikasi beranda (lokal saja) ---- */

    /**
     * Penyimpanan notifikasi "komentarmu dibalas".
     *
     * Notifikasi jenis ini hanya memberi tahu, jadi **tidak lagi disimpan di database** — cukup di
     * perangkat lewat [NotifikasiLokal]. Percakapan pribadi dan masukan pengguna tetap dibaca dari
     * server ([inbox]), karena isinya benar-benar perlu ditindaklanjuti.
     */
    private val prefsNotif: SharedPreferences =
        appContext.getSharedPreferences(NotifikasiLokal.NAMA_PREFS, Context.MODE_PRIVATE)

    /** Daftar notifikasi lokal, terbaru di depan. Dipakai lonceng & panel beranda. */
    var notifikasiLokal: List<InboxItem> by mutableStateOf(NotifikasiLokal.muat(prefsNotif))
        private set

    /** Jumlah notifikasi lokal yang belum dibaca — angka di lonceng beranda. */
    val jumlahNotifikasiLokal: Int get() = NotifikasiLokal.belumDibaca(notifikasiLokal)

    /**
     * Catat kabar balasan komentar yang baru masuk (dari push).
     *
     * Dipanggil penerima push di latar belakang, jadi tidak ada permintaan jaringan di sini —
     * seluruhnya bekerja di perangkat.
     */
    fun catatNotifikasiLokal(
        judul: String,
        isi: String,
        slugEpisode: String,
        komentarId: String,
        dariId: String,
        dariNama: String,
        dariAvatar: String,
        dariPeran: String,
        dariFrame: String,
    ) {
        notifikasiLokal = NotifikasiLokal.tambah(
            prefsNotif,
            judul = judul,
            isi = isi,
            slugEpisode = slugEpisode,
            komentarId = komentarId,
            dariId = dariId,
            dariNama = dariNama,
            dariAvatar = dariAvatar,
            dariPeran = dariPeran,
            dariFrame = dariFrame,
        )
    }

    /**
     * Cadangan push balasan komentar: tanya server balasan baru untuk komentar-komentarku sejak
     * pengecekan terakhir, lalu simpan **di perangkat ini saja** (tidak ada baris notifikasi di
     * database). Yang sudah tercatat lewat push tidak dicatat ulang.
     */
    suspend fun sinkronBalasanKomentar() {
        if (currentUser == null) return
        val kunci = "balasan_sejak"
        val sejak = prefsNotif.getLong(kunci, System.currentTimeMillis() - 3L * 24 * 3600 * 1000)
        val mulai = System.currentTimeMillis()
        val daftar = cloud.balasanKomentar(sejak).getOrNull() ?: return
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
            daftar.sortedBy { it.createdAt }.forEach { b ->
                notifikasiLokal = NotifikasiLokal.tambah(
                    prefsNotif,
                    judul = "${b.nama.ifBlank { "Seseorang" }} membalas komentarmu",
                    isi = b.isi,
                    slugEpisode = b.episode,
                    komentarId = b.id,
                    dariId = b.dariId,
                    dariNama = b.nama,
                    dariAvatar = b.avatar,
                    dariPeran = b.peran,
                    dariFrame = b.bingkai,
                    waktu = b.createdAt.takeIf { it > 0 } ?: System.currentTimeMillis(),
                )
            }
        }
        // Mundur 1 menit untuk menutup selisih jam server/perangkat; duplikat sudah disaring.
        prefsNotif.edit().putLong(kunci, mulai - 60_000).apply()
    }

    /** Simpan kabar Afinitas dari FCM ke notifikasi Home secara lokal saja. */
    fun catatAfinitasLokal(
        eventId: String,
        judul: String,
        isi: String,
        relationId: String,
        aksi: String,
        dariId: String,
        dariNama: String,
        dariAvatar: String,
        dariPeran: String,
        dariFrame: String,
    ) {
        notifikasiLokal = NotifikasiLokal.tambahAfinitas(
            prefsNotif,
            eventId = eventId,
            judul = judul,
            isi = isi,
            relationId = relationId,
            aksi = aksi,
            dariId = dariId,
            dariNama = dariNama,
            dariAvatar = dariAvatar,
            dariPeran = dariPeran,
            dariFrame = dariFrame,
        )
    }

    /** Simpan kabar permintaan pertemanan dari FCM ke notifikasi lokal saja. */
    fun catatPermintaanTemanLokal(
        eventId: String,
        judul: String,
        isi: String,
        requestId: String,
        dariId: String,
        dariNama: String,
        dariAvatar: String,
        dariPeran: String,
        dariFrame: String,
    ) {
        val hasil = NotifikasiLokal.tambahPermintaan(
            prefsNotif,
            kind = "friend",
            eventId = eventId.ifBlank { requestId },
            judul = judul,
            isi = isi,
            refId = requestId,
            dariId = dariId,
            dariNama = dariNama,
            dariAvatar = dariAvatar,
            dariPeran = dariPeran,
            dariFrame = dariFrame,
        )
        if (hasil != null) notifikasiLokal = hasil
    }

    /** Simpan permintaan afinitas dari FCM ke lonceng, memakai id relasi supaya tidak dobel. */
    fun catatPermintaanAfinitasLokal(
        requestId: String,
        judul: String,
        isi: String,
        dariId: String,
        dariNama: String,
        dariAvatar: String,
        dariPeran: String,
        dariFrame: String,
    ) {
        val hasil = NotifikasiLokal.tambahPermintaan(
            prefsNotif,
            kind = "affinity",
            eventId = requestId,
            judul = judul,
            isi = isi,
            refId = requestId,
            dariId = dariId,
            dariNama = dariNama,
            dariAvatar = dariAvatar,
            dariPeran = dariPeran,
            dariFrame = dariFrame,
        )
        if (hasil != null) notifikasiLokal = hasil
    }

    /**
     * Cadangan bila push FCM tidak sampai: permintaan yang baru pertama kali terlihat saat
     * daftar dibaca dari server juga dimunculkan sebagai notifikasi sistem (dengan tombol
     * Terima/Tolak). Id notifikasinya sama dengan versi push, jadi tidak pernah dobel.
     */
    private fun tampilkanPermintaanSistem(
        jenis: String,
        relasi: String,
        judul: String,
        isi: String,
        dariId: String,
        nama: String,
        avatar: String,
        peran: String,
        bingkai: String,
        kind: String = "",
    ) {
        runCatching {
            com.kyora.app.push.PushNotifier.tampilkan(
                appContext,
                judul,
                isi,
                buildMap {
                    put("jenis", jenis)
                    put("aksi", "request")
                    put("relasi", relasi)
                    put("dari", dariId)
                    put("nama", nama)
                    put("avatar", avatar)
                    put("peran", peran)
                    put("bingkai", bingkai)
                    if (kind.isNotBlank()) put("kind", kind)
                },
            )
        }
    }

    /**
     * Catat permintaan **afinitas dan teman** yang masuk sebagai notifikasi lokal.
     *
     * Dipanggil setiap kali daftar permintaan dibaca dari server (layar Afinitas, Chat Manager,
     * dan beranda). Id permintaan dipakai sebagai kunci, jadi satu permintaan hanya muncul sekali
     * di lonceng walau daftarnya dibaca berkali-kali. Permintaan yang sudah tidak ada di server
     * (diterima/ditolak/dibatalkan) otomatis tidak lagi dicatat.
     */
    fun catatPermintaanMasuk(afinitas: List<AffinityEntry>, teman: List<FriendEntry>) {
        var daftar = notifikasiLokal
        var berubah = false
        afinitas.forEach { entry ->
            val hasil = NotifikasiLokal.tambahPermintaan(
                prefsNotif,
                kind = "affinity",
                eventId = entry.id,
                judul = "Ajakan jadi ${entry.kind.label}",
                isi = "${entry.name} mengajakmu menjalin hubungan sebagai ${entry.kind.label.lowercase()}.",
                refId = entry.id,
                dariId = entry.userId,
                dariNama = entry.name,
                dariAvatar = entry.avatarUrl.orEmpty(),
                dariPeran = entry.role.wire,
                dariFrame = entry.avatarFrame,
            )
            if (hasil != null) {
                daftar = hasil
                berubah = true
                tampilkanPermintaanSistem(
                    com.kyora.app.push.PushRouter.JENIS_AFINITAS, entry.id,
                    "Ajakan jadi ${entry.kind.label}",
                    "${entry.name} mengajakmu menjalin hubungan sebagai ${entry.kind.label.lowercase()}.",
                    entry.userId, entry.name, entry.avatarUrl.orEmpty(), entry.role.wire, entry.avatarFrame,
                    kind = entry.kind.wire,
                )
            }
        }
        teman.forEach { entry ->
            val hasil = NotifikasiLokal.tambahPermintaan(
                prefsNotif,
                kind = "friend",
                eventId = entry.id,
                judul = "Permintaan teman baru",
                isi = "${entry.name} ingin menambahkanmu sebagai teman.",
                refId = entry.id,
                dariId = entry.userId,
                dariNama = entry.name,
                dariAvatar = entry.avatarUrl.orEmpty(),
                dariPeran = entry.role.wire,
                dariFrame = entry.avatarFrame,
            )
            if (hasil != null) {
                daftar = hasil
                berubah = true
                tampilkanPermintaanSistem(
                    com.kyora.app.push.PushRouter.JENIS_TEMAN, entry.id,
                    "Permintaan teman baru",
                    "${entry.name} ingin menambahkanmu sebagai teman.",
                    entry.userId, entry.name, entry.avatarUrl.orEmpty(), entry.role.wire, entry.avatarFrame,
                )
            }
        }
        if (berubah) notifikasiLokal = daftar
    }

    /**
     * Pindahkan notifikasi balasan lama (yang dulu tersimpan di tabel `inbox`) ke daftar lokal.
     *
     * Dijalankan sekali saat `/inbox` pertama dibaca; setelah itu server tidak lagi menulis baris
     * `kind = reply`, jadi daftar lokal ini sumbernya.
     */
    fun imporNotifikasiLama(lama: List<InboxItem>) {
        notifikasiLokal = NotifikasiLokal.imporLama(prefsNotif, lama)
    }

    /** Tandai satu notifikasi lokal sudah dibaca (dipanggil saat diketuk). */
    fun tandaiNotifikasiLokalDibaca(id: String) {
        notifikasiLokal = NotifikasiLokal.tandaiDibaca(prefsNotif, id)
    }

    /** Tandai semua notifikasi lokal sudah dibaca. */
    fun tandaiSemuaNotifikasiLokalDibaca() {
        notifikasiLokal = NotifikasiLokal.tandaiSemuaDibaca(prefsNotif)
    }

    /** Buang satu notifikasi lokal dari daftar. */
    fun hapusNotifikasiLokal(id: String) {
        notifikasiLokal = NotifikasiLokal.hapus(prefsNotif, id)
    }

    /** Waktu pesan chat terakhir dikirim — dipakai menghitung jeda anti-spam di antarmuka. */
    var lastChatAt: Long
        get() = prefs.getLong(KEY_LAST_CHAT, 0L)
        private set(v) = prefs.edit().putLong(KEY_LAST_CHAT, v).apply()

    /** Sisa jeda (detik) sebelum boleh mengirim pesan lagi. `0` berarti sudah boleh. */
    fun chatCooldownRemaining(): Int {
        val lewat = (System.currentTimeMillis() - lastChatAt) / 1000
        return (CHAT_COOLDOWN_DETIK - lewat).coerceAtLeast(0L).toInt()
    }

    suspend fun sendChat(
        body: String,
        to: String? = null,
        replyId: String? = null,
        replyPreview: String? = null,
    ): Result<Unit> =
        cloud.sendChat(body, to, replyId, replyPreview)
            .onSuccess {
                lastChatAt = System.currentTimeMillis()
                refreshInbox()
            }

    suspend fun markInboxRead(): Result<Unit> =
        cloud.markInboxRead(all = true).onSuccess { refreshInbox() }

    /**
     * Tandai **satu** notifikasi sudah dibaca.
     *
     * Dipakai saat notifikasi diketuk: begitu dibuka, notifikasi itu memang sudah terbaca — jadi
     * angkanya di lonceng ikut turun tanpa perlu menekan "tandai semua".
     */
    suspend fun markInboxRead(id: String): Result<Unit> =
        cloud.markInboxRead(all = false, ids = listOf(id)).onSuccess { refreshInbox() }

    /** Daftar pengguna untuk memulai chat (khusus pemilik; server menolak yang lain). */
    suspend fun users(query: String = ""): Result<List<AppUser>> = cloud.users(query)

    suspend fun chatPeer(id: String): Result<ChatPeer?> = cloud.chatPeer(id)

    /** Hapus seluruh percakapan (kedua sisi) lalu segarkan daftar notifikasi. */
    suspend fun deleteChatThread(withSub: String): Result<Unit> =
        cloud.deleteChatThread(withSub).onSuccess { refreshInbox() }

    suspend fun deleteInbox(id: String): Result<Unit> =
        cloud.deleteInbox(id).onSuccess { refreshInbox() }

    suspend fun likeComment(id: String, liked: Boolean): Result<Int> {
        val user = currentUser ?: return Result.failure(ApiException("Belum login"))
        return cloud.likeComment(id, user.id, liked)
    }

    suspend fun deleteComment(id: String): Result<Unit> {
        val user = currentUser ?: return Result.failure(ApiException("Belum login"))
        return cloud.deleteComment(id, user.id)
    }

    /* -------------------------------------------------------------------- sinkron ---- */

    /**
     * Sinkronkan bookmark & riwayat dengan database — **dua arah**.
     *
     * Sebelumnya hanya satu arah (server → perangkat). Akibatnya bookmark yang dibuat saat
     * backend belum aktif hanya menumpuk di perangkat dan tidak pernah ikut ke database.
     * Sekarang:
     *   • yang ada di server ditambahkan ke lokal, dan
     *   • yang masih ada di lokal tapi belum ada di server **dikirim naik**.
     *
     * Jadi database benar-benar menjadi tempat penyimpanan, bukan sekadar cermin.
     *
     * Riwayat: entri dengan `updatedAt` terbaru yang menang (progres paling akhir), lalu entri yang
     * belum ada di server dikirim naik.
     */
    suspend fun pullFromCloud() {
        val user = currentUser ?: return
        if (!cloud.configured) return

        // ── bookmark ──────────────────────────────────────────────────────────────────────────
        val localFav = favourites()
        cloud.bookmarks(user.id).onSuccess { remote ->
            val remoteSlugs = remote.map { it.slug }.toSet()
            // Data cloud tidak membawa sinopsis/genre/studio/tanggal: pakai salinan lokal yang
            // sudah lengkap bila ada, supaya info kartu bookmark tidak hilang tiap sinkron.
            val lokal = localFav.associateBy { it.slug }
            val merged = remote.map { r -> lokal[r.slug]?.takeIf { !it.synopsis.isNullOrBlank() } ?: r } +
                localFav.filterNot { it.slug in remoteSlugs }
            if (merged != localFav) {
                writeAnimeArray(scoped(KEY_FAVOURITES), merged)
            }
            localFav.filterNot { it.slug in remoteSlugs }.forEach { cloud.addBookmark(user.id, it) }
        }

        // ── riwayat ──────────────────────────────────────────────────────────────────────────
        val localHist = history(200)
        cloud.history(user.id).onSuccess { remote ->
            val merged = localHist.associateBy { it.episodeSlug }.toMutableMap()
            remote.forEach { r ->
                val existing = merged[r.episodeSlug]
                if (existing == null || r.updatedAt > existing.updatedAt) merged[r.episodeSlug] = r
            }
            writeHistory(merged.values.sortedByDescending { it.updatedAt }.take(200))

            val remoteSlugs = remote.map { it.episodeSlug }.toSet()
            localHist.filterNot { it.episodeSlug in remoteSlugs }.forEach { cloud.putHistory(user.id, it) }
        }
    }

    /* ------------------------------------------------------------------------ misc ---- */

    private fun writeHistory(list: List<HistoryEntry>) {
        val arr = JSONArray()
        list.forEach { arr.put(it.toJson()) }
        prefs.edit().putString(scoped(KEY_HISTORY), arr.toString()).apply()
    }

    private fun readAnimeArray(key: String): List<Anime> = runCatching {
        val arr = JSONArray(prefs.getString(key, "[]"))
        (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.let(::parseAnime) }
    }.getOrElse { emptyList() }

    private fun writeAnimeArray(key: String, list: List<Anime>) {
        val arr = JSONArray()
        list.forEach { arr.put(it.toJsonLokal()) }
        prefs.edit().putString(key, arr.toString()).apply()
    }

    /* ------------------------------------------------------------------ kunci simpanan ---- */

    /**
     * Kunci penyimpanan lokal **per akun**.
     *
     * Sebelumnya bookmark dan riwayat memakai kunci tetap, sehingga data satu akun terbaca oleh
     * akun lain di perangkat yang sama — inilah penyebab riwayat "nyasar" saat berganti akun.
     * Sekarang setiap akun punya ruangnya sendiri.
     */
    private fun scoped(base: String): String = "${base}__${currentUser?.id ?: "guest"}"

    private companion object {
        const val KEY_QUALITY = "prefer_quality"
        const val KEY_SERVER = "prefer_server"
        const val KEY_AUTOPLAY = "autoplay_next"
        const val KEY_GESTURES = "gestures"
        const val KEY_SPEED = "playback_speed"
        const val KEY_COMMENT_NOTIF = "comment_notifications"
        const val KEY_PIP_COACH = "pip_coach_seen"
        const val KEY_SKIP_INTRO = "skip_intro_enabled"
        const val KEY_FAVOURITES = "favourites"
        const val KEY_HISTORY = "history"
        const val KEY_USER = "account_user"

        /** Id pengguna menurut server — dipakai untuk menentukan arah pesan. */
        const val KEY_SERVER_UID = "account_server_uid"
        const val KEY_ID_TOKEN = "account_id_token"
        const val KEY_SESSION = "account_session"
        /** Satu sakelar untuk semua notifikasi Kyora (episode/rilis + balasan). */
        const val KEY_NOTIF = "notif_gabungan"
        /** Token FCM terakhir yang didaftarkan perangkat ini (untuk melepas token lama). */
        const val KEY_PUSH_TOKEN = "push_token_terdaftar"
        const val KEY_ID_TOKEN_AT = "account_id_token_at"
        const val KEY_TERMS = "terms_accepted"
        const val KEY_SPLASH_SEEN = "splash_seen"
        const val KEY_BROADCAST_SEEN = "broadcast_seen"
        const val KEY_UPDATE_CHECKED_AT = "update_checked_at"
        const val KEY_LAST_COMMENT = "last_comment_at"
        const val KEY_LAST_CHAT = "last_chat_at"
        const val KEY_CHAT_POPUP = "chat_popup_enabled"
        const val KEY_CHAT_IKON_SEMBUNYI = "chat_popup_icon_hidden"

        /** Harus sama dengan JEDA_KOMENTAR_DETIK di backend. */
        const val COMMENT_COOLDOWN_DETIK = 12L

        /** Harus sama dengan JEDA_CHAT_DETIK di backend (5 detik). */
        const val CHAT_COOLDOWN_DETIK = 5L

        /** Jarak minimal antar pemeriksaan sesi — supaya sesi tidak "diperbarui terus". */
        const val JEDA_PERIKSA_SESI_MS = 10L * 60L * 1000L
    }
}
