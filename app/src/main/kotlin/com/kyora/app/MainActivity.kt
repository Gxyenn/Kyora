package com.kyora.app

import com.kyora.app.ui.components.kaburSaatPopup
import android.widget.Toast
import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import com.kyora.app.ui.theme.latarTema
import com.kyora.app.ui.components.kyoraBackdropBrush
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.kyora.app.ui.components.latarUtama
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.kyora.app.data.AccountConfig
import com.kyora.app.data.Anime
import com.kyora.app.data.AppUpdate
import com.kyora.app.data.BroadcastPopup
import com.kyora.app.data.Genre
import com.kyora.app.data.KyoraDownloads
import com.kyora.app.data.DownloadService
import com.kyora.app.data.Koneksi
import com.kyora.app.data.PublicProfile
import com.kyora.app.data.AffinityEntry
import com.kyora.app.data.AffinityKind
import com.kyora.app.data.AffinityProfile
import com.kyora.app.data.FriendProfile
import com.kyora.app.player.MiniPlayer
import com.kyora.app.player.PlayerHub
import com.kyora.app.player.findActivity
import com.kyora.app.push.PushNotifier
import com.kyora.app.push.PushRouter
import com.kyora.app.ui.components.BroadcastDialog
import com.kyora.app.ui.components.KyoraNavBar
import com.kyora.app.ui.components.OfflineBanner
import com.kyora.app.ui.components.OfflinePopup
import com.kyora.app.ui.components.KyoraTab
import com.kyora.app.ui.screens.AzBrowseScreen
import com.kyora.app.ui.screens.ExploreScreen
import com.kyora.app.ui.screens.BanScreen
import com.kyora.app.ui.components.UserProfileScreen
import com.kyora.app.ui.screens.ChatManagerScreen
import com.kyora.app.ui.screens.ChatScreen
import com.kyora.app.ui.screens.DetailScreen
import com.kyora.app.ui.screens.DownloadsScreen
import com.kyora.app.ui.screens.GlobalChatScreen
import com.kyora.app.ui.screens.GenreBrowseScreen
import com.kyora.app.ui.screens.HomeScreen
import com.kyora.app.ui.screens.LeaderboardScreen
import com.kyora.app.ui.screens.LibraryScreen
import com.kyora.app.ui.screens.ListScreen
import com.kyora.app.ui.screens.LoginScreen
import com.kyora.app.ui.screens.MaintenanceScreen
import com.kyora.app.ui.screens.OnboardingScreen
import com.kyora.app.ui.screens.PerluMasukUlangScreen
import com.kyora.app.ui.screens.ProfileScreen
import com.kyora.app.ui.screens.ProfileSettingsScreen
import com.kyora.app.ui.screens.FeedbackScreen
import com.kyora.app.ui.screens.PrivacyPolicyScreen
import com.kyora.app.ui.screens.ScheduleScreen
import com.kyora.app.ui.screens.SystemScreen
import com.kyora.app.ui.screens.SearchScreen
import com.kyora.app.ui.screens.SplashScreen
import com.kyora.app.ui.screens.TypeBrowseScreen
import com.kyora.app.ui.screens.UpdateScreen
import com.kyora.app.ui.screens.WatchScreen
import com.kyora.app.ui.theme.KyoraBackground
import com.kyora.app.ui.theme.KyoraTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    /** Ukuran UI tidak ikut pengaturan DPI / ukuran font HP (lihat [kunciUkuranUi]). */
    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(com.kyora.app.ui.theme.kunciUkuranUi(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // Aplikasi dibuka dari notifikasi push: simpan tujuannya supaya lapisan navigasi bisa
        // langsung membuka episode/percakapan yang benar. Ringkasan gabungan ikut dibersihkan.
        PushNotifier.bersihkanRingkasan(this)
        PushRouter.isiDari(intent)
        setContent {
            val dm = resources.displayMetrics
            val lebarPx = minOf(dm.widthPixels, dm.heightPixels).toFloat()
            val basisDp = if (resources.configuration.smallestScreenWidthDp >= 600) 600f else 390f
            val densityTetap = androidx.compose.ui.unit.Density(
                density = (lebarPx / basisDp).coerceIn(1.5f, 4.5f),
                fontScale = 1f,
            )
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalDensity provides densityTetap,
            ) {
                KyoraTheme {
                    KyoraApp()
                }
            }
        }
        pakaiRefreshRateTerbaik()
    }

    override fun onResume() {
        super.onResume()
        // Mode layar bisa berubah (hemat daya, pindah layar lipat): pilih ulang yang terbaik.
        pakaiRefreshRateTerbaik()
    }

    /**
     * Minta refresh rate setinggi mungkin tetapi tidak lebih dari 90 Hz: 90 Hz bila layarnya
     * mendukung, kalau tidak 60 Hz. Resolusi layar tidak diubah. Banyak HP (terutama Android
     * 11 ke bawah dan beberapa ROM) tetap di 60 Hz kalau aplikasi tidak memintanya.
     */
    private fun pakaiRefreshRateTerbaik() {
        runCatching {
            @Suppress("DEPRECATION")
            val layar = if (android.os.Build.VERSION.SDK_INT >= 30) display else windowManager.defaultDisplay
            layar ?: return
            val sekarang = layar.mode
            val terbaik = layar.supportedModes
                .filter { it.physicalWidth == sekarang.physicalWidth && it.physicalHeight == sekarang.physicalHeight }
                .filter { it.refreshRate <= 91f }
                .maxByOrNull { it.refreshRate } ?: return
            val atur = window.attributes
            if (atur.preferredDisplayModeId != terbaik.modeId) {
                atur.preferredDisplayModeId = terbaik.modeId
                window.attributes = atur
            }
        }
    }

    /**
     * Aplikasi sudah berjalan lalu sebuah notifikasi diketuk.
     *
     * Dengan `launchMode="singleTop"`, aktivitas yang sama dipakai ulang; di sinilah tujuannya
     * diambil alih-alih membuka layar baru dari awal.
     */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        PushNotifier.bersihkanRingkasan(this)
        PushRouter.isiDari(intent)
    }

    /**
     * Aplikasi benar-benar tidak terlihat lagi.
     *
     * Pemutaran **dijeda otomatis** — keluar dari Kyora tidak boleh meninggalkan video yang jalan
     * sendiri. Satu-satunya pengecualian adalah **mode popup** (Picture-in-Picture): di mode itu
     * jendela videonya masih terlihat, jadi pemutaran memang harus lanjut, dan `onStop` tidak
     * dipanggil selama jendela popup terbuka.
     */
    override fun onStop() {
        super.onStop()
        if (isInPictureInPictureMode) return
        PlayerHub.pause()
    }
}

private object Routes {
    /** Satu rute untuk empat tab utama; perpindahannya memakai HorizontalPager, bukan NavHost. */
    const val MAIN = "main"
    const val LIST = "list/{action}"
    const val SEARCH = "search"
    const val BROWSE_GENRE = "browse/genre?slug={slug}"
    const val BROWSE_TYPE = "browse/type"
    const val BROWSE_AZ = "browse/az"
    const val DETAIL = "detail/{slug}"
    const val WATCH = "watch/{slug}?comment={comment}"
    const val LOGIN = "login"
    /** Halaman pembelian Kyora Premium (paket, QRIS dinamis, upload bukti). */
    const val PREMIUM = "premium"
    const val KYRSTAL = "kyrstal"
    /** Panel Transaksi — khusus Developer Utama untuk verifikasi transaksi & monitoring Premium. */
    const val PANEL_TRX = "owner/panel-trx"
    /** Pengaturan profil: ganti foto/ikon dan nama tampilan. */
    const val PROFILE_SETTINGS = "profile/settings"
    const val SETTINGS = "pengaturan"
    const val FEEDBACK = "profile/feedback"
    const val PRIVACY = "profile/privacy"
    /** Percakapan pribadi antara dua pengguna. */
    // Perbaikan #4: `pesan` (opsional) = id pesan yang harus dilihat setelah layarnya terbuka.
    const val CHAT = "chat/{peer}?name={name}&avatar={avatar}&pesan={pesan}"
    /** Chat Manager: daftar percakapan, Chat Global, dan pencarian orang. Untuk semua pengguna. */
    const val CHAT_MANAGER = "chats"
    /** Chat Global. Tanpa `room`, layar memilih room pertama yang aktif. */
    // Perbaikan #4: `pesan` (opsional) = id pesan yang harus dilihat (auto-scroll + sorot).
    const val GLOBAL_CHAT = "global?room={room}&pesan={pesan}"
    /** System: daftar masukan pengguna (khusus Developer/admin). */
    const val SYSTEM = "system"
    /** Unduhan: episode yang tersimpan di perangkat dan bisa ditonton tanpa internet. */
    const val UNDUHAN = "unduhan"
    /** Leaderboard komunitas: peringkat donatur Saweria (tab Level menyusul). */
    const val LEADERBOARD = "leaderboard"
    /** Rute Leaderboard dengan tab awal (0 = Donatur, 1 = Level). */
    const val LEADERBOARD_POLA = "leaderboard?tab={tab}"
    fun leaderboard(tab: Int) = "leaderboard?tab=$tab"

    fun list(action: String) = "list/$action"
    fun detail(slug: String) = "detail/$slug"
    fun watch(slug: String, commentId: String? = null): String =
        if (commentId.isNullOrBlank()) "watch/$slug" else "watch/$slug?comment=${android.net.Uri.encode(commentId)}"
    fun genre(slug: String?) =
        if (slug.isNullOrBlank()) "browse/genre" else "browse/genre?slug=$slug"

    fun chat(peer: String, name: String, avatar: String?, pesan: String? = null): String {
        val enc = { s: String -> android.net.Uri.encode(s) }
        val dasar = "chat/${enc(peer)}?name=${enc(name)}&avatar=${enc(avatar ?: "")}"
        // Perbaikan #4: hanya ditambahkan bila ada, supaya tautan biasa tetap pendek.
        return if (pesan.isNullOrBlank()) dasar else "$dasar&pesan=${enc(pesan)}"
    }

    fun global(roomId: String?, pesan: String? = null): String {
        val enc = { s: String -> android.net.Uri.encode(s) }
        val dasar = if (roomId.isNullOrBlank()) "global" else "global?room=${enc(roomId)}"
        // Perbaikan #4: `pesan` membuat Chat Global terbuka langsung pada pesan yang dituju.
        return if (pesan.isNullOrBlank()) dasar else "$dasar&pesan=${enc(pesan)}"
    }
}

private const val LIBRARY_PAGE = 3

/**
 * Buka percakapan pribadi tanpa menumpuk layar chat.
 *
 * Dulu setiap pembukaan (dari notifikasi, kartu profil, atau daftar) selalu menambah layar baru,
 * sehingga tombol kembali justru membawa pengguna ke chat sebelumnya. Sekarang: chat dengan orang
 * yang sama tidak dibuka dua kali, dan chat dengan orang lain **menggantikan** chat yang sedang
 * terbuka — jadi kembali selalu menuju layar sebelum chat.
 */
internal fun NavHostController.bukaChat(
    peer: String,
    name: String,
    avatar: String?,
    /**
     * Perbaikan #4 — id pesan yang harus dilihat. Bila diisi, layar chat langsung menggulir ke
     * pesan itu dan menyorotnya sebentar (dipakai saat membuka notifikasi balasan).
     */
    pesan: String? = null,
) {
    val sekarang = currentBackStackEntry
    val rute = sekarang?.destination?.route
    if (rute == Routes.CHAT) {
        val peerSekarang = sekarang.arguments?.getString("peer")
        // Sudah berada di percakapan yang sama **dan** tidak ada pesan yang perlu dituju: cukup.
        // Kalau ada pesan tujuan, layar dibuka ulang dengan argumen itu supaya lompatannya jalan.
        if (peerSekarang == peer && pesan.isNullOrBlank()) return
        navigate(Routes.chat(peer, name, avatar, pesan)) {
            popUpTo(Routes.CHAT) { inclusive = true }
            launchSingleTop = true
        }
        return
    }
    navigate(Routes.chat(peer, name, avatar, pesan)) { launchSingleTop = true }
}

/** Buka Chat Global tanpa menumpuk layar yang sama. */
internal fun NavHostController.bukaGlobal(roomId: String?, pesan: String? = null) {
    val rute = currentBackStackEntry?.destination?.route
    if (rute == Routes.GLOBAL_CHAT) {
        navigate(Routes.global(roomId, pesan)) {
            popUpTo(Routes.GLOBAL_CHAT) { inclusive = true }
            launchSingleTop = true
        }
        return
    }
    navigate(Routes.global(roomId, pesan)) { launchSingleTop = true }
}

/**
 * Gerbang masuk aplikasi.
 *
 * Alurnya sengaja tidak langsung: **splash → syarat & ketentuan → login Google → aplikasi**.
 * Pengguna yang sudah pernah menyetujui syarat dan masih punya sesi login langsung dilewatkan
 * ke aplikasi, jadi tidak ada pengulangan yang menjengkelkan.
 */
private enum class EntryGate { Splash, Onboarding, Login, App }

@Composable
private fun KyoraApp() {
    val repo = com.kyora.app.KyoraApplication.repo
    var gate by remember { mutableStateOf(EntryGate.Splash) }
    var checkingConfig by remember { mutableStateOf(false) }
    // Pengumuman yang sedang tampil.
    var broadcast by remember { mutableStateOf<BroadcastPopup?>(null) }
    // Pembaruan yang dibuka **sengaja** dari panel pemilik (bukan karena wajib).
    var manualUpdate by remember { mutableStateOf<AppUpdate?>(null) }
    // Setelah keluar dari akun, layar penyambut ditampilkan lagi (bukan langsung pemilih akun).
    var masukLagi by remember { mutableStateOf(false) }

    val config = repo.remoteConfig
    val context = LocalContext.current
    val prefsIzinNotif = context.getSharedPreferences("kyora_izin", android.content.Context.MODE_PRIVATE)
    val owner = AccountConfig.isOwner(repo.currentUser?.email)
    val gateScope = rememberCoroutineScope()
    // Pemblokiran akun: bila aktif, seluruh aplikasi digantikan layar pemblokiran.
    val banned = repo.ban

    // Koneksi: kalau perangkat benar-benar tanpa internet, aplikasi ditahan di popup ini — lebih
    // baik menjelaskan keadaannya di awal daripada membiarkan masuk lalu semua daftar kosong.
    var offline by remember { mutableStateOf(false) }
    // Membedakan judul popup: dibuka tanpa internet, atau putus di tengah pemakaian.
    var pernahOnline by remember { mutableStateOf(false) }
    var offlinePopupDitutup by remember { mutableStateOf(false) }
    // Tujuan yang diminta dari luar navigasi biasa: notifikasi unduhan, banner, atau popup offline.
    var permintaanUnduhan by remember { mutableStateOf(false) }
    // Permintaan membuka halaman Unduhan (dari popup offline mode unduhan, banner, dsb).
    // Popup baru muncul setelah keadaan "tanpa internet" terkonfirmasi dua kali berturut-turut
    // (± 4 detik). Ini mencegah popup berkedip sesaat saat aplikasi baru dibuka — beberapa
    // perangkat butuh sepersekian detik untuk menandai jaringannya benar-benar tersambung.
    var offlineBertiBerturut by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            if (Koneksi.online(context)) {
                offlineBertiBerturut = 0
                offline = false
                offlinePopupDitutup = false
                pernahOnline = true
            } else {
                offlineBertiBerturut++
                offline = offlineBertiBerturut >= 2
            }
            delay(2_000)
        }
    }

    // Konfigurasi pemilik diperiksa saat aplikasi dibuka. Kegagalan diabaikan — tanpa konfigurasi
    // pun aplikasi tetap berjalan normal (perawatan mati, tanpa popup).
    LaunchedEffect(Unit) {
        repo.refreshRemoteConfig()
        repo.refreshBanStatus()
    }

    // ── Izin notifikasi: diminta SEKALI saat aplikasi pertama kali dibuka ──────────────────────
    // Kalau diizinkan, preferensi notifikasi (anime & balasan) otomatis menyala — keduanya
    // memang bawaan ON, jadi cukup sinkronkan ke server agar pengiriman dimulai. Kalau ditolak,
    // tidak diminta lagi di sini; pengguna masih bisa menyalanya dari Profil.
    val mintaIzinNotif = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { diberikan ->
        gateScope.launch {
            if (diberikan) {
                // Izin diberikan: nyalakan sakelar notifikasi tunggal, lalu selaraskan ke server.
                repo.notif = true
                repo.sinkronkanNotifikasi()
            }
            prefsIzinNotif.edit().putBoolean("izin_notif_diminta", true).apply()
        }
    }
    LaunchedEffect(Unit) {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
            !prefsIzinNotif.getBoolean("izin_notif_diminta", false) &&
            !repo.izinNotifikasiDiberikan()
        ) {
            delay(2_500) // biarkan UI utama tampil dulu, baru dialog izin muncul
            mintaIzinNotif.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Stempel pemeriksaan sesi terakhir (dipakai loop berkala di bawah: maks. sekali per 10 menit).
    var sesiTerakhirDiperiksa by remember { mutableStateOf(0L) }

    // Saat masuk ke aplikasi: pastikan sesi masih sah. Kalau token sesi belum ada (mis. setelah
    // pembaruan aplikasi) atau sudah ditolak server, diperbaiki otomatis di sini — sehingga
    // pengguna tidak lagi melihat "Login Google diperlukan" di tengah pemakaian.
    LaunchedEffect(gate) {
        if (gate == EntryGate.App) {
            repo.pastikanSesi()
            // Setelah sesi dipastikan, selaraskan pendaftaran notifikasi perangkat.
            repo.sinkronkanNotifikasi()
            // Periksa pembaruan secepat mungkin, di latar belakang: indikator pembaruan muncul
            // begitu datanya tiba tanpa menahan startup, dan hasilnya diingat 60 detik supaya
            // tidak ada permintaan berulang saat aplikasi dibuka-tutup.
            repo.refreshUpdateInfoCepat()
        }
    }

    // Konfigurasi pemilik (perawatan, popup, info rilis) diperiksa berkala selama aplikasi terbuka:
    // aktifkan perawatan dari panel, dan aplikasi lain ikut terkunci tanpa perlu dibuka ulang.
    LaunchedEffect(gate) {
        while (gate == EntryGate.App) {
            // Semenit sekali: cukup cepat untuk pengumuman & mode perawatan, hemat kuota server.
            delay(60_000)
            // Tanpa internet, permintaan ini pasti gagal — jadi dilewati saja. Ini yang membuat
            // aplikasi tidak terus-menerus menghubungi API saat offline (hemat baterai & kuota).
            if (!Koneksi.online(context)) continue
            repo.refreshRemoteConfig()
            repo.refreshBanStatus()
            // Sesi hanya diperiksa ulang sekali per 10 menit (bukan tiap 15 detik). Kalau token
            // sesinya hilang/kedaluwarsa, ia dibuat ulang secara senyap di sini — pengguna tidak
            // pernah diminta login ulang hanya karena internet sempat terputus.
            if (System.currentTimeMillis() - sesiTerakhirDiperiksa > 10 * 60_000L) {
                sesiTerakhirDiperiksa = System.currentTimeMillis()
                runCatching { repo.pastikanSesi() }
            }
        }
    }

    // Mode perawatan: berlaku untuk semua orang KECUALI pemilik, supaya pemilik selalu bisa masuk
    // untuk mematikannya.
    val maintenanceActive = config.maintenance.blocksNow() && !owner

    // Pembaruan yang tersedia dari GitHub Release (info rilis diisi backend, bukan dikarang app).
    val offered: AppUpdate? = config.update?.takeIf { it.isNewerThan(BuildConfig.VERSION_CODE) }
    // Selalu dipaksakan: begitu ada versi lebih baru, aplikasi meminta pembaruan dan **tidak**
    // menyediakan tombol tunda. Sebelumnya pemilik bisa menekan "Nanti saja" — dan itu terbukti
    // membuat versi lama terus dipakai.
    val showUpdate = offered != null

    // Popup pengumuman muncul setelah jeda yang diatur pemilik. Tidak muncul saat perawatan atau
    // saat pembaruan sedang dipaksakan — supaya tidak ada dua hal yang berebut perhatian.
    LaunchedEffect(gate, maintenanceActive, showUpdate, config.broadcast.fingerprint) {
        broadcast = null
        if (gate != EntryGate.App || maintenanceActive || showUpdate) return@LaunchedEffect
        val popup = config.broadcast
        if (!popup.hasContent) return@LaunchedEffect
        if (popup.showOnce && repo.broadcastAlreadyShown(popup)) return@LaunchedEffect
        delay(popup.delaySeconds * 1000L)
        broadcast = popup
    }

    val gayaSekarang = com.kyora.app.ui.theme.StyleStore.aktif.value
    // Latar aplikasi dari tema chat hanya untuk Premium/admin/Developer. Akun tanpa hak selalu
    // memakai tema bawaan, walau ada id tema lama yang tersimpan di perangkat.
    val bolehLatarPremium = repo.punyaAksesPremium()
    val idTemaLatarAktif = if (bolehLatarPremium) gayaSekarang.idTemaLatar else "kyora"
    val temaLatarApp = com.kyora.app.ui.theme.temaChat(idTemaLatarAktif)
    Box(Modifier.fillMaxSize().kaburSaatPopup().background(com.kyora.app.ui.components.LatarKyora).latarTema(temaLatarApp, aktif = idTemaLatarAktif != "kyora")) {
        // Latar tema pilihan pengguna — mesin animasi yang SAMA dengan tema obrolan
        // (Modifier.latarTema menggambar efek di belakang konten, jadi tidak makan layout).
        //
        // Aura pembuka dipasang SEKALI di sini untuk splash → langkah penyambut → login, jadi
        // cahayanya mengalir terus dan tidak terpotong saat layar berganti.

        // Gelembung lembut berjatuhan di belakang semua layar.
        com.kyora.app.ui.components.BubbleFall()

        androidx.compose.animation.AnimatedContent(
            targetState = gate,
            transitionSpec = {
                // Pembuka → langkah → login: masuk memudar sambil naik tipis dan membesar dari
                // 98%. Keluar lebih cepat supaya tidak ada dua layar yang saling menimpa lama.
                (androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(380)) +
                    androidx.compose.animation.scaleIn(
                        androidx.compose.animation.core.tween(380, easing = androidx.compose.animation.core.EaseOutCubic),
                        initialScale = 0.98f,
                    ) +
                    androidx.compose.animation.slideInVertically(
                        androidx.compose.animation.core.tween(380, easing = androidx.compose.animation.core.EaseOutCubic),
                    ) { it / 40 }) togetherWith
                    androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(180))
            },
            label = "entryGate",
        ) { current ->
            when (current) {
                EntryGate.Splash -> SplashScreen(
                    onFinished = {
                        repo.splashSeen = true
                        gateScope.launch {
                            // Jika cache profil lokal tidak terbaca tetapi sesi Kyora masih ada,
                            // pulihkan identitas dari server sebelum menampilkan layar Login.
                            if (!masukLagi && !repo.isSignedIn && !repo.sessionToken.isNullOrBlank()) {
                                runCatching {
                                    kotlinx.coroutines.withTimeoutOrNull(8_000L) {
                                        repo.pulihkanAkunDariSesi()
                                    }
                                }
                            }
                            gate = when {
                                // Keluar dari akun → kembali ke layar penyambut, seperti saat
                                // pertama kali aplikasi dibuka.
                                masukLagi -> EntryGate.Onboarding
                                !repo.termsAccepted -> EntryGate.Onboarding
                                !repo.isSignedIn -> EntryGate.Login
                                else -> EntryGate.App
                            }
                            masukLagi = false
                        }
                    }
                )

                EntryGate.Onboarding -> OnboardingScreen(
                    onAccepted = { gate = EntryGate.Login }
                )

                EntryGate.Login -> LoginScreen(
                    onSignedIn = { gate = EntryGate.App }
                )

                EntryGate.App -> when {
                    // 0. Pemblokiran akun menang atas segalanya: aplikasi tidak bisa dipakai.
                    banned != null -> BanScreen(
                        info = banned,
                        checking = checkingConfig,
                        onCheckAgain = {
                            checkingConfig = true
                            gateScope.launch {
                                repo.refreshBanStatus()
                                repo.refreshRemoteConfig()
                                checkingConfig = false
                            }
                        },
                        // Tombol keluar: jalan keluar supaya pengguna tidak terjebak tanpa pilihan.
                        onSignOut = {
                            gateScope.launch {
                                PlayerHub.close()
                                repo.signOut(context)
                                // Sama seperti keluar biasa: ulang dari kebijakan & perkenalan.
                                masukLagi = true
                                gate = EntryGate.Splash
                            }
                        },
                    )

                    // 0b. Sesi tidak sah: minta masuk ulang dengan jelas, bukan gagal diam-diam.
                    repo.perluMasukUlang -> {
                        // Layar ini tidak boleh menjadi jalan buntu. Selama tampil, aplikasi terus
                        // mencoba memulihkan sesi secara senyap; begitu berhasil, layarnya hilang
                        // sendiri tanpa pengguna menekan apa pun.
                        LaunchedEffect(Unit) {
                            while (true) {
                                delay(3_000)
                                if (repo.pastikanSesi()) break
                            }
                        }
                        PerluMasukUlangScreen(
                            onSignInAgain = {
                                gateScope.launch {
                                    PlayerHub.close()
                                    repo.signOut(context)
                                    gate = EntryGate.Login
                                }
                            },
                        )
                    }

                    // 1. Perawatan mengunci semuanya lebih dulu.
                    maintenanceActive -> MaintenanceScreen(
                        state = config.maintenance,
                        isOwner = owner,
                        checking = checkingConfig,
                        onCheckAgain = {
                            checkingConfig = true
                            gateScope.launch {
                                repo.refreshRemoteConfig()
                                checkingConfig = false
                            }
                        },
                        onOwnerEnter = {},
                    )

                    // 2. Lalu pembaruan, kalau ada rilis yang lebih baru.
                    showUpdate && offered != null -> UpdateScreen(
                        update = offered,
                        installedVersion = BuildConfig.VERSION_NAME,
                        // Wajib untuk semua orang, termasuk pemilik — tidak ada tombol tunda.
                        mandatory = true,
                        onDismiss = { },
                    )

                    // 3. Baru aplikasi.
                    else -> KyoraShell(
                        // Keluar dari akun memutar ulang seluruh alur pembuka: splash, kebijakan
                        // (persetujuan ulang), perkenalan, lalu login.
                        // Pemutar ikut dihentikan: kalau tidak, posisi tonton akun lama akan
                        // tercatat sebagai milik akun berikutnya (riwayat “nyasar”).
                        onSignedOut = {
                            PlayerHub.close()
                            // Setelah keluar, tampilkan lagi layar penyambut + syarat, bukan
                            // langsung ke pemilih akun Google.
                            masukLagi = true
                            gate = EntryGate.Splash
                        },
                        onForceUpdate = { manualUpdate = it },
                        offline = offline,
                        // Banner baru muncul setelah popup ditinggalkan, jadi keduanya tidak bertumpuk.
                        popupOfflineDitutup = offlinePopupDitutup,
                        permintaanUnduhan = permintaanUnduhan,
                        onResetPermintaanUnduhan = { permintaanUnduhan = false },
                    )
                }
            }
        }

        // Pembaruan yang dibuka dari panel pemilik — menumpuk di atas seluruh aplikasi.
        manualUpdate?.let { update ->
            UpdateScreen(
                update = update,
                installedVersion = BuildConfig.VERSION_NAME,
                mandatory = false,
                onDismiss = { manualUpdate = null },
            )
        }

        // Satu popup offline untuk semua keadaan (saat dibuka maupun saat terputus).
        if (offline && !offlinePopupDitutup) {
            OfflinePopup(
                onRetry = {
                    if (Koneksi.online(context)) offline = false
                },
                saatBuka = !pernahOnline,
                jumlahSiap = if (KyoraDownloads.siap) KyoraDownloads.store.jumlahSiap() else 0,
                bisaUnduhan = gate == EntryGate.Splash || gate == EntryGate.App,
                onOpenDownloads = {
                    offlinePopupDitutup = true
                    // PENTING: masuk ke aplikasi dulu.
                    //
                    // Permintaan ke Unduhan dieksekusi oleh LaunchedEffect(dimintaUnduhan) yang
                    // hidup di dalam grafik navigasi — grafik itu baru dibuat setelah gate == App.
                    if (gate == EntryGate.Splash) gate = EntryGate.App
                    permintaanUnduhan = true
                },
            )
        }

        // Pantau persetujuan pembayaran Premium: tiap aplikasi dibuka / kembali ke depan, dan lebih
        // sering selama masih ada transaksi yang menunggu verifikasi.
        var picuPremium by remember { androidx.compose.runtime.mutableIntStateOf(0) }
        androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) { picuPremium++ }
        val idPenggunaPremium = repo.currentUser?.id
        LaunchedEffect(gate, idPenggunaPremium, picuPremium) {
            if (gate != EntryGate.App || idPenggunaPremium == null) return@LaunchedEffect
            val rayakan = com.kyora.app.data.PremiumRayakan
            var sisa = 0L
            while (true) {
                if (sisa <= 0L) {
                    runCatching { rayakan.periksa(context, repo) }
                    sisa = if (rayakan.menunggu) rayakan.JEDA_CEPAT_MS else rayakan.JEDA_SANTAI_MS
                }
                delay(2_000)
                sisa -= 2_000
                // Bukti bayar baru terkirim saat jeda santai sedang berjalan: percepat tanpa menunggu.
                if (rayakan.menunggu && sisa > rayakan.JEDA_CEPAT_MS) sisa = rayakan.JEDA_CEPAT_MS
            }
        }

        // Penghitung XP level aplikasi: jalan selama video benar-benar diputar, di layar Tonton
        // maupun mini player.
        LaunchedEffect(Unit) {
            while (true) {
                delay(1_000)
                if (PlayerHub.nowPlaying != null && PlayerHub.playerOrNull()?.isPlaying == true) {
                    com.kyora.app.data.XpStore.catatDetik()
                }
            }
        }
        // Mini player ditutup (pemutar sepenuhnya hilang) → kirim sisa XP dan tampilkan popup.
        val pemutarAda = PlayerHub.nowPlaying != null
        LaunchedEffect(pemutarAda) {
            if (!pemutarAda) com.kyora.app.data.XpStore.selesaiSesi()
        }

        // Popup XP / naik level, muncul setelah keluar dari pemutar.
        com.kyora.app.data.XpStore.popup?.let { hasil ->
            com.kyora.app.ui.components.PopupXp(hasil, animasiNaik = repo.popupLevel) { com.kyora.app.data.XpStore.popup = null }
        }

        // Popup "segel Premium terbuka" saat pembayaran Premium disetujui (di dalam app maupun saat dibuka lagi).
        com.kyora.app.data.PremiumRayakan.popup?.let { rayakan ->
            com.kyora.app.ui.components.PopupPremiumTerbuka(rayakan) { com.kyora.app.data.PremiumRayakan.tutup() }
        }

        // Popup pengumuman di lapisan teratas, di atas layar mana pun.
        broadcast?.let { popup ->
            BroadcastDialog(
                popup = popup,
                onDismiss = {
                    repo.markBroadcastShown(popup)
                    broadcast = null
                },
            )
        }

        // Banner "koneksi terputus" tidak lagi di sini: ia dirender di dalam [KyoraShell] supaya
        // bisa mengikuti rute yang sedang terbuka (dan tidak muncul saat halaman Unduhan sendiri
        // sudah tampil).
    }
}

@Composable
private fun KyoraShell(
    onSignedOut: () -> Unit,
    onForceUpdate: (AppUpdate) -> Unit,
    /** Benar bila perangkat sedang tanpa internet — dipakai mengunci navigasi di halaman Unduhan. */
    offline: Boolean = false,
    popupOfflineDitutup: Boolean = false,
    /** Root meminta KyoraShell membuka halaman Unduhan (popup offline mode unduhan). */
    permintaanUnduhan: Boolean = false,
    onResetPermintaanUnduhan: () -> Unit = {},
) {
    val nav = rememberNavController()
    val repo = com.kyora.app.KyoraApplication.repo

    // Begitu aplikasi dibuka, tarik bookmark & riwayat dari database sekali. Tanpa ini, pengguna
    // yang sesinya masih tersimpan tidak pernah menarik datanya, sehingga koleksi terlihat kosong
    // di perangkat baru walau sudah ada di server.
    val context = LocalContext.current
    val density = androidx.compose.ui.platform.LocalDensity.current
    // Kehadiran: selama aplikasi terbuka di depan dan akun masuk, kirim ping tiap 30 detik.
    val siklusApp = androidx.compose.ui.platform.LocalLifecycleOwner.current
    var appDepan by remember { mutableStateOf(true) }
    DisposableEffect(siklusApp) {
        val pengamat = androidx.lifecycle.LifecycleEventObserver { _, kejadian ->
            if (kejadian == androidx.lifecycle.Lifecycle.Event.ON_START) appDepan = true
            if (kejadian == androidx.lifecycle.Lifecycle.Event.ON_STOP) appDepan = false
        }
        siklusApp.lifecycle.addObserver(pengamat)
        onDispose { siklusApp.lifecycle.removeObserver(pengamat) }
    }
    val idAkunPing = repo.currentUser?.id
    LaunchedEffect(appDepan, idAkunPing) {
        if (!appDepan || idAkunPing == null) return@LaunchedEffect
        while (true) {
            repo.cloud.pingKehadiran()
            kotlinx.coroutines.delay(30_000)
        }
    }
    LaunchedEffect(appDepan, idAkunPing) {
        if (!appDepan || idAkunPing == null) return@LaunchedEffect
        while (true) {
            runCatching { repo.refreshUnread() }
            kotlinx.coroutines.delay(10_000)
        }
    }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        if (repo.isSignedIn) repo.pullFromCloud()
        // Daftarkan/lepaskan perangkat ini dari notifikasi sesuai pilihan di Profil.
        if (repo.isSignedIn) repo.sinkronkanNotifikasi()
        // Tema obrolan tersimpan per akun — muat setiap kali sesi dimulai, supaya berganti
        // akun (atau login pertama) tidak memakai tema akun sebelumnya.
        // Fitur Premium (popup chat & latar tema) dibersihkan untuk akun yang tidak berhak,
        // supaya sisa pengaturan lama tidak ikut terbawa.
        repo.bersihkanFiturPremiumLokal()
        // Background profil milik akun tanpa Premium dihapus otomatis (tanpa menunggu jeda 24 jam).
        runCatching { repo.bersihkanBackgroundTanpaHak() }
        repo.muatChatPopup()
        com.kyora.app.data.ThemeStore.muat(context, repo.currentUser?.id)
        com.kyora.app.ui.theme.StyleStore.muat(context, repo.currentUser?.id)
    }
    val backStackEntry by nav.currentBackStackEntryAsState()
    val route = backStackEntry?.destination?.route
    val showTabs = route == Routes.MAIN
    var openAffinityRequested by remember { mutableStateOf(false) }
    var affinityRefreshKey by remember { mutableIntStateOf(0) }
    var friendRefreshKey by remember { mutableIntStateOf(0) }
    // Permintaan membuka Unduhan dari luar (popup offline mode unduhan di root).
    var dimintaUnduhan by remember { mutableStateOf(false) }
    LaunchedEffect(permintaanUnduhan) {
        if (permintaanUnduhan) {
            dimintaUnduhan = true
            onResetPermintaanUnduhan()
        }
    }


    // Pemberitahuan "koneksi terputus" sudah ditutup pengguna? Direset **setiap kali koneksi
    // putus lagi**, jadi pemberitahuannya muncul lagi — bukan hilang selamanya hanya karena
    // pernah ditutup sekali.
    var bannerSudahDitutup by remember { mutableStateOf(false) }
    LaunchedEffect(offline) {
        if (offline) bannerSudahDitutup = false
    }

    // Notifikasi unduhan yang diketuk membawa penanda ini di Intent. Dibaca sekali lalu dihapus,
    // supaya halaman Unduhan tidak terbuka lagi setiap kali kembali dari layar lain.
    LaunchedEffect(Unit) {
        val act = context.findActivity()
        if (act?.intent?.getBooleanExtra(DownloadService.EXTRA_BUKA_UNDUHAN, false) == true) {
            act.intent.removeExtra(DownloadService.EXTRA_BUKA_UNDUHAN)
            dimintaUnduhan = true
        }
    }

    // Pindah ke halaman Unduhan begitu navigasi siap. Dijaga [backStackEntry] tidak null supaya
    // tidak pernah memanggil navigasi sebelum grafiknya terpasang.
    LaunchedEffect(dimintaUnduhan, backStackEntry) {
        if (dimintaUnduhan && backStackEntry != null) {
            dimintaUnduhan = false
            runCatching {
                nav.navigate(Routes.UNDUHAN) { launchSingleTop = true }
            }
        }
    }

    // ── Kunci navigasi saat luring di halaman Unduhan ─────────────────────
    // Tanpa internet, halaman Unduhan sengaja dibuat **terisolasi**: tidak ada jalan ke tab lain
    // maupun halaman berikutnya, sebab hanya episode yang tersimpan yang benar-benar bisa dipakai
    // di keadaan itu — halaman lain hanya akan menampilkan daftar kosong atau memuat tanpa henti.
    // Kuncinya dibuka sendiri begitu koneksi kembali.
    // Halaman Unduhan TIDAK lagi dikunci saat offline.
    //
    // Sebelumnya `offline && route == UNDUHAN` membuat pengguna terjebak: tombol kembali
    // ditahan dan halaman tidak bisa ditinggalkan. Padahal halaman Unduhan membaca penyimpanan
    // lokal, jadi justru di sinilah tempat paling berguna saat tanpa internet. Halaman lain
    // memang akan kosong tanpa koneksi — tapi itu pilihan pengguna, bukan alasan mengurung.
    val terkunci = false

    // Tombol/gestur kembali ditahan selama terkunci. Tanpa ini, kembali akan menurunkan
    // tumpukan navigasi ke halaman sebelumnya — yang justru ingin dicegah.
    BackHandler(enabled = terkunci) { /* tahan: tetap di halaman Unduhan */ }

    // Notifikasi push yang diketuk: buka layar yang tepat (episode + komentar tersorot, atau
    // percakapan pribadi). Dibaca sebagai state, jadi bila notifikasi datang saat aplikasi masih
    // di gerbang login, tujuannya baru diproses begitu aplikasi benar-benar terbuka.
    val pushTarget = PushRouter.pending
    LaunchedEffect(pushTarget) {
        val target = pushTarget ?: return@LaunchedEffect
        when (target.jenis) {
            PushRouter.JENIS_KOMENTAR -> if (target.episode.isNotBlank()) {
                nav.navigate(Routes.watch(target.episode, target.komentar.ifBlank { null }))
            }
            PushRouter.JENIS_AFINITAS -> openAffinityRequested = true
            PushRouter.JENIS_TEMAN -> nav.navigate(Routes.CHAT_MANAGER) { launchSingleTop = true }
            PushRouter.JENIS_CHAT -> if (target.dari.isNotBlank()) {
                // Perbaikan #4: bila notifikasi ini soal pesan yang dibalas, langsung menuju pesan
                // itu. Bila id-nya tidak ada (server versi lama), dibuka seperti biasa saja.
                nav.bukaChat(
                    target.dari,
                    "Pengguna",
                    null,
                    target.pesan.ifBlank { target.dibalas }.ifBlank { null },
                )
            }
            PushRouter.JENIS_PENGUMUMAN -> nav.bukaGlobal(target.room.ifBlank { null })
            // Perbaikan #4: "pesanmu di Chat Global dibalas" → masuk ke dalam room-nya lalu
            // melompat ke pesan yang dibalas, lengkap dengan sorotan.
            PushRouter.JENIS_BALASAN_GLOBAL -> nav.bukaGlobal(
                target.room.ifBlank { null },
                target.pesan.ifBlank { target.dibalas }.ifBlank { null },
            )
            PushRouter.JENIS_GIVEAWAY -> nav.bukaGlobal(
                target.room.ifBlank { null },
                target.pesan.ifBlank { null },
            )
            PushRouter.JENIS_FEEDBACK -> nav.navigate(Routes.SYSTEM)
            PushRouter.JENIS_PERMINTAAN -> Unit
            PushRouter.JENIS_PREMIUM -> nav.navigate(Routes.PANEL_TRX) { launchSingleTop = true }
        }
        PushRouter.kosongkan()
    }

    // Keadaan pager di-hoist ke sini supaya perpindahan tab tetap mulus (tanpa recreate halaman)
    // dan halaman yang sedang dibuka tidak hilang saat membuka detail/pemutar.
    val pagerState = rememberPagerState(pageCount = { KyoraTab.entries.size })
    LaunchedEffect(openAffinityRequested, route) {
        if (!openAffinityRequested) return@LaunchedEffect
        if (route != Routes.MAIN) {
            nav.navigate(Routes.MAIN) { launchSingleTop = true }
            return@LaunchedEffect
        }
        pagerState.animateScrollToPage(KyoraTab.BROWSE.ordinal)
        openAffinityRequested = false
    }
    var libraryTab by rememberSaveable { mutableIntStateOf(0) }
    // Dinaikkan setiap kembali ke rute utama, supaya daftar Koleksi ikut diperbarui
    // (mis. setelah menandai bookmark di halaman detail).
    var libraryReload by remember { mutableIntStateOf(0) }
    LaunchedEffect(route) {
        if (route == Routes.MAIN) libraryReload++
    }

    // Kartu profil: SATU overlay untuk seluruh aplikasi. Siapa pun (komentar, header chat, Chat
    // Global) cukup memanggil `openProfile(id)` — jadi tidak ada tiga implementasi berbeda untuk
    // hal yang sama, dan tidak ada layar yang perlu tahu dari mana kartu itu dibuka.
    var profileId by remember { mutableStateOf<String?>(null) }
    var profile by remember { mutableStateOf<PublicProfile?>(null) }
    var profileError by remember { mutableStateOf<String?>(null) }
    var affinityProfile by remember { mutableStateOf<AffinityProfile?>(null) }
    var friendProfile by remember { mutableStateOf<FriendProfile?>(null) }
    // Komentar + riwayat tonton pemilik profil yang sedang dibuka (dimuat sekali per profil).
    var aktivitasProfil by remember { mutableStateOf<com.kyora.app.data.AktivitasProfil?>(null) }
    var memuatAktivitas by remember { mutableStateOf(false) }
    LaunchedEffect(profileId, affinityRefreshKey) {
        val id = profileId ?: return@LaunchedEffect
        affinityProfile = null
        repo.cloud.affinityProfile(id).onSuccess { affinityProfile = it }
    }
    LaunchedEffect(profileId, friendRefreshKey) {
        val id = profileId ?: return@LaunchedEffect
        friendProfile = null
        repo.cloud.friendProfile(id).onSuccess { friendProfile = it }
    }
    fun jalankanAksiAfinitas(aksi: suspend () -> Result<Unit>) {
        val id = profileId ?: return
        scope.launch {
            aksi().onSuccess {
                Toast.makeText(context, "Afinitas diperbarui", Toast.LENGTH_SHORT).show()
                affinityRefreshKey++
            }.onFailure {
                Toast.makeText(context, it.message ?: "Aksi Afinitas gagal", Toast.LENGTH_LONG).show()
                repo.cloud.affinityProfile(id).onSuccess { affinityProfile = it }
            }
        }
    }
    fun jalankanAksiTeman(aksi: suspend () -> Result<Unit>) {
        val id = profileId ?: return
        scope.launch {
            aksi().onSuccess {
                Toast.makeText(context, "Pertemanan diperbarui", Toast.LENGTH_SHORT).show()
                friendRefreshKey++
                affinityRefreshKey++
            }.onFailure {
                Toast.makeText(context, it.message ?: "Aksi pertemanan gagal", Toast.LENGTH_LONG).show()
                repo.cloud.friendProfile(id).onSuccess { friendProfile = it }
            }
        }
    }
    LaunchedEffect(profileId) {
        val id = profileId ?: return@LaunchedEffect
        aktivitasProfil = null
        memuatAktivitas = true
        repo.cloud.aktivitasProfil(id).onSuccess { aktivitasProfil = it }
        memuatAktivitas = false
    }
    LaunchedEffect(profileId) {
        val id = profileId ?: return@LaunchedEffect
        profile = null
        profileError = null
        repo.cloud.publicProfile(id)
            .onSuccess { profile = it }
            .onFailure { profileError = it.message ?: "Gagal memuat profil" }
        // Status online disegarkan tiap 15 detik selama kartu terbuka.
        while (true) {
            kotlinx.coroutines.delay(15_000)
            repo.cloud.publicProfile(id).onSuccess { if (it != null) profile = it }
        }
    }

    // Tanpa background sendiri: backdrop tema di root Box harus terlihat di semua halaman.
    Column(
        Modifier
            .fillMaxSize()
    ) {
        // ─────────────────────────── Pemberitahuan "koneksi terputus" ───────────────────────────
        //
        // Hanya **pemberitahuan**, bukan pengalihan: aplikasi tidak pernah melompat sendiri ke
        // halaman mana pun. Pengguna memutuskan lewat tombol "Unduhan", atau mengabaikannya lewat
        // tombol tutup — dan begitu ditekan (cara apa pun), pemberitahuannya hilang. Muncul lagi
        // saat koneksi putus lagi.
        //
        // Ditaruh **di dalam alur tata letak** (bukan melayang di atas konten) supaya tingginya
        // mendorong halaman di bawahnya turun — jadi tidak ada header/konten/tombol yang tertutup.
        // Tidak ditampilkan di halaman Unduhan: di sana isinya sudah terlihat semua.
        androidx.compose.animation.AnimatedVisibility(
            visible = offline && popupOfflineDitutup && !bannerSudahDitutup && !terkunci && route != Routes.UNDUHAN,
            enter = androidx.compose.animation.fadeIn(
                androidx.compose.animation.core.tween(220)
            ) + androidx.compose.animation.expandVertically(
                animationSpec = androidx.compose.animation.core.tween(260)
            ),
            exit = androidx.compose.animation.fadeOut(
                androidx.compose.animation.core.tween(160)
            ) + androidx.compose.animation.shrinkVertically(
                animationSpec = androidx.compose.animation.core.tween(200)
            ),
        ) {
            OfflineBanner(
                jumlahSiap = if (KyoraDownloads.siap) KyoraDownloads.store.jumlahSiap() else 0,
                onOpenDownloads = {
                    bannerSudahDitutup = true
                    dimintaUnduhan = true
                },
                onDismiss = { bannerSudahDitutup = true },
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }

        Box(Modifier.weight(1f)) {
        NavHost(
            navController = nav,
            startDestination = Routes.MAIN,
            modifier = Modifier.fillMaxSize(),
            // Perpindahan antar halaman (detail, tonton, cari, chat, dsb.) memakai geser + pudar
            // yang halus. Sebelumnya hanya pudar singkat, sehingga membuka Pencarian atau Detail
            // terasa "muncul begitu saja" tanpa arah. Geserannya sengaja kecil (seperlima lebar)
            // supaya terasa mengalir, bukan melompat.
            enterTransition = {
                androidx.compose.animation.slideInHorizontally(
                    initialOffsetX = { it / 5 },
                    animationSpec = androidx.compose.animation.core.tween(
                        durationMillis = 360,
                        easing = androidx.compose.animation.core.EaseOutCubic,
                    ),
                ) + androidx.compose.animation.fadeIn(
                    androidx.compose.animation.core.tween(240)
                )
            },
            exitTransition = {
                androidx.compose.animation.slideOutHorizontally(
                    targetOffsetX = { -it / 8 },
                    animationSpec = androidx.compose.animation.core.tween(
                        durationMillis = 340,
                        easing = androidx.compose.animation.core.EaseOutCubic,
                    ),
                ) + androidx.compose.animation.fadeOut(
                    androidx.compose.animation.core.tween(200)
                )
            },
            popEnterTransition = {
                androidx.compose.animation.slideInHorizontally(
                    initialOffsetX = { -it / 5 },
                    animationSpec = androidx.compose.animation.core.tween(
                        durationMillis = 360,
                        easing = androidx.compose.animation.core.EaseOutCubic,
                    ),
                ) + androidx.compose.animation.fadeIn(
                    androidx.compose.animation.core.tween(240)
                )
            },
            popExitTransition = {
                androidx.compose.animation.slideOutHorizontally(
                    targetOffsetX = { it / 8 },
                    animationSpec = androidx.compose.animation.core.tween(
                        durationMillis = 340,
                        easing = androidx.compose.animation.core.EaseOutCubic,
                    ),
                ) + androidx.compose.animation.fadeOut(
                    androidx.compose.animation.core.tween(200)
                )
            },
        ) {
            composable(Routes.MAIN) {
                MainPagerScreen(
                    pagerState = pagerState,
                    libraryTab = libraryTab,
                    libraryReload = libraryReload,
                    onLibraryTab = { libraryTab = it },
                    onOpenAnime = { nav.navigate(Routes.detail(it.slug)) },
                    onOpenAnimeSlug = { nav.navigate(Routes.detail(it)) },
                    onOpenEpisode = { nav.navigate(Routes.watch(it)) },
                    onSeeAll = { nav.navigate(Routes.list(it)) },
                    onOpenGenre = { genre -> nav.navigate(Routes.genre(genre.slug)) },
                    onSearch = { nav.navigate(Routes.SEARCH) },
                    onRequireLogin = { nav.navigate(Routes.LOGIN) },
                    onSignedOut = onSignedOut,
                    onOpenPanelTransaksi = { nav.navigate(Routes.PANEL_TRX) },
                    onOpenProfileSettings = { nav.navigate(Routes.SETTINGS) },
                    onOpenFeedback = { nav.navigate(Routes.FEEDBACK) },
                    onOpenPrivacy = { nav.navigate(Routes.PRIVACY) },
                    onOpenChatManager = { nav.navigate(Routes.CHAT_MANAGER) },
                    onOpenGlobalChat = { nav.navigate(Routes.global(null)) },
                    onOpenPremium = { nav.navigate(Routes.PREMIUM) },
                    onOpenEpisodeFromNotif = { episodeSlug, commentId ->
                        nav.navigate(Routes.watch(episodeSlug, commentId))
                    },
                    onOpenDownloads = { nav.navigate(Routes.UNDUHAN) },
                    onOpenLeaderboard = { tab -> nav.navigate(Routes.leaderboard(tab)) },
                    onOpenKyrstal = { nav.navigate(Routes.KYRSTAL) },
                    onOpenAffinity = { openAffinityRequested = true },
                    affinityRequested = openAffinityRequested,
                    affinityRefreshKey = affinityRefreshKey,
                    friendRefreshKey = friendRefreshKey,
                    onOpenProfile = { id -> profileId = id },
                    terkunci = terkunci,
                )
            }

            layarPekat(Routes.KYRSTAL) {
                com.kyora.app.ui.screens.KyrstalScreen(
                    onBack = { nav.popBackStack() },
                    onOpenPremium = { nav.navigate(Routes.PREMIUM) },
                )
            }

            layarPekat(Routes.PREMIUM) {
                com.kyora.app.ui.components.PremiumScreen(
                    onBack = { nav.popBackStack() },
                )
            }

            layarPekat(Routes.PANEL_TRX) {
                com.kyora.app.ui.components.PanelTrxScreen(
                    onBack = { nav.popBackStack() },
                )
            }

            layarPekat(
                route = Routes.CHAT,
                arguments = listOf(
                    navArgument("peer") { type = NavType.StringType },
                    navArgument("name") {
                        type = NavType.StringType; defaultValue = "Pengguna"
                    },
                    navArgument("avatar") {
                        type = NavType.StringType; defaultValue = ""
                    },
                    // Perbaikan #4: pesan yang harus dilihat (opsional).
                    navArgument("pesan") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                ),
            ) { entry ->
                val args = entry.arguments
                ChatScreen(
                    peerId = args?.getString("peer").orEmpty(),
                    peerName = args?.getString("name").orEmpty().ifBlank { "Pengguna" },
                    peerAvatar = args?.getString("avatar")?.takeIf { it.isNotBlank() },
                    // Perbaikan #4: membawa tujuan agar percakapan langsung melompat ke pesannya.
                    initialFocusId = args?.getString("pesan")?.takeIf { it.isNotBlank() },
                    onBack = { nav.popBackStack() },
                    onOpenProfile = { id -> profileId = id },
                )
            }

            // Chat Manager — terbuka untuk SEMUA pengguna, bukan hanya Developer.
            layarPekat(Routes.CHAT_MANAGER) {
                ChatManagerScreen(
                    onBack = { nav.popBackStack() },
                    onOpenChat = { peer, name, avatar ->
                        nav.bukaChat(peer, name, avatar)
                    },
                    onOpenGlobal = { roomId -> nav.bukaGlobal(roomId) },
                    onOpenFeedback = { nav.navigate(Routes.FEEDBACK) },
                    onOpenSystem = { nav.navigate(Routes.SYSTEM) },
                    onOpenProfile = { id -> profileId = id },
                    onOpenPremium = { nav.navigate(Routes.PREMIUM) },
                )
            }

            layarPekat(Routes.SYSTEM) {
                SystemScreen(onBack = { nav.popBackStack() })
            }

            layarPekat(
                route = Routes.GLOBAL_CHAT,
                arguments = listOf(
                    navArgument("room") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                    // Perbaikan #4: pesan yang harus dilihat di dalam room (opsional).
                    navArgument("pesan") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                ),
            ) { entry ->
                GlobalChatScreen(
                    initialRoomId = entry.arguments?.getString("room"),
                    initialFocusId = entry.arguments?.getString("pesan")?.takeIf { it.isNotBlank() },
                    onBack = { nav.popBackStack() },
                    onOpenProfile = { id -> profileId = id },
                )
            }

            layarPekat(
                route = Routes.LIST,
                arguments = listOf(navArgument("action") { type = NavType.StringType }),
            ) { entry ->
                val action = entry.arguments?.getString("action") ?: "ongoing"
                ListScreen(
                    action = action,
                    onOpen = { nav.navigate(Routes.detail(it.slug)) },
                )
            }

            layarPekat(Routes.SEARCH) {
                SearchScreen(
                    onOpen = { nav.navigate(Routes.detail(it.slug)) },
                    onBack = { nav.popBackStack() },
                )
            }

            layarPekat(
                route = Routes.BROWSE_GENRE,
                arguments = listOf(
                    navArgument("slug") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                ),
            ) { entry ->
                GenreBrowseScreen(
                    initialSlug = entry.arguments?.getString("slug"),
                    onOpen = { nav.navigate(Routes.detail(it.slug)) },
                    onBack = { nav.popBackStack() },
                )
            }

            layarPekat(Routes.BROWSE_TYPE) {
                TypeBrowseScreen(
                    onOpen = { nav.navigate(Routes.detail(it.slug)) },
                    onBack = { nav.popBackStack() },
                )
            }

            layarPekat(Routes.BROWSE_AZ) {
                AzBrowseScreen(
                    onOpen = { nav.navigate(Routes.detail(it.slug)) },
                    onBack = { nav.popBackStack() },
                )
            }

            layarPekat(
                route = Routes.DETAIL,
                arguments = listOf(navArgument("slug") { type = NavType.StringType }),
            ) { entry ->
                val slug = entry.arguments?.getString("slug").orEmpty()
                DetailScreen(
                    slug = slug,
                    onWatch = { nav.navigate(Routes.watch(it.slug)) },
                    onOpenAnimeSlug = { nav.navigate(Routes.detail(it)) },
                    onOpenGenre = { genre -> nav.navigate(Routes.genre(genre.slug)) },
                    onBack = { nav.popBackStack() },
                )
            }

            layarPekat(
                route = Routes.WATCH,
                arguments = listOf(
                    navArgument("slug") { type = NavType.StringType },
                    navArgument("comment") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                ),
            ) { entry ->
                val slug = entry.arguments?.getString("slug").orEmpty()
                val hostActivity = LocalContext.current.findActivity()
                // Kembalikan orientasi ke default saat meninggalkan pemutar.
                DisposableEffect(Unit) {
                    onDispose {
                        runCatching {
                            hostActivity?.requestedOrientation =
                                ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                        }
                    }
                }
                WatchScreen(
                    episodeSlug = slug,
                    focusCommentId = entry.arguments?.getString("comment"),
                    onRequireLogin = { nav.navigate(Routes.LOGIN) },
                    onOpenProfile = { id -> profileId = id },
                    onOpenPremium = { nav.navigate(Routes.PREMIUM) },
                    onBackToDetail = { animeSlug ->
                        if (nav.previousBackStackEntry?.destination?.route == Routes.DETAIL) {
                            nav.popBackStack()
                        } else {
                            nav.navigate(Routes.detail(animeSlug)) {
                                popUpTo(entry.destination.id) { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    },
                    onBack = { nav.popBackStack() },
                )
            }

            layarPekat(Routes.LOGIN) {
                LoginScreen(onSignedIn = { nav.popBackStack() })
            }

            layarPekat(Routes.SETTINGS) {
                com.kyora.app.ui.screens.SettingsScreen(
                    onBack = { nav.popBackStack() },
                    onEditProfile = { nav.navigate(Routes.PROFILE_SETTINGS) },
                    onOpenPremium = { nav.navigate(Routes.PREMIUM) },
                )
            }

            layarPekat(Routes.PROFILE_SETTINGS) {
                ProfileSettingsScreen(
                    onBack = { nav.popBackStack() },
                    onOpenFeedback = { nav.navigate(Routes.FEEDBACK) },
                    onOpenPrivacy = { nav.navigate(Routes.PRIVACY) },
                    onOpenPremium = { nav.navigate(Routes.PREMIUM) },
                )
            }

            layarPekat(Routes.FEEDBACK) {
                FeedbackScreen(onBack = { nav.popBackStack() })
            }

            layarPekat(Routes.PRIVACY) {
                PrivacyPolicyScreen(onBack = { nav.popBackStack() })
            }

            // Halaman Unduhan: semua episode yang ada di perangkat. Saat tanpa internet halaman
            // ini sekaligus menjadi tempat yang terisolasi — lihat [terkunci].
            layarPekat(Routes.UNDUHAN) {
                DownloadsScreen(
                    offline = offline,
                    terkunci = terkunci,
                    onPlay = { episodeSlug -> nav.navigate(Routes.watch(episodeSlug)) },
                    onBack = { nav.popBackStack() },
                )
            }

            layarPekat(
                Routes.LEADERBOARD_POLA,
                arguments = listOf(navArgument("tab") { type = NavType.IntType; defaultValue = 0 }),
            ) { entri ->
                LeaderboardScreen(
                    onBack = { nav.popBackStack() },
                    tabAwal = entri.arguments?.getInt("tab") ?: 0,
                    onOpenProfile = { id -> profileId = id },
                )
            }
        }

        // Tumpukan bawah: Mini Player (kalau ada yang diputar) di atas navbar.
        // Di layar chat, Mini Player ikut naik bersama keyboard dan tetap di atas kolom tulis.
        val diChat = route == Routes.CHAT || route == Routes.GLOBAL_CHAT
        var tinggiBilahBawah by remember { mutableStateOf(0.dp) }
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .onSizeChanged { ukuran ->
                    tinggiBilahBawah = with(density) { ukuran.height.toDp() }
                }
                .then(
                    // Di layar chat, tumpukan (Mini Player) naik setinggi kolom tulis sehingga
                    // Mini Player berada DI ATAS kolom input, tidak menutupi atau di bawahnya.
                    if (diChat) Modifier
                        .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
                        .padding(bottom = com.kyora.app.ui.components.RuangBawah.kolomChat)
                    else Modifier
                ),
        ) {
            val nowPlaying = PlayerHub.nowPlaying
            if (nowPlaying != null && route != Routes.WATCH) {
                val player = remember { PlayerHub.player(context) }
                MiniPlayer(
                    nowPlaying = nowPlaying,
                    player = player,
                    onExpand = { nav.navigate(Routes.watch(nowPlaying.episodeSlug)) },
                    onClose = { PlayerHub.close() },
                    onPrev = nowPlaying.prevSlug?.let { slug -> { nav.navigate(Routes.watch(slug)) } },
                    onNext = nowPlaying.nextSlug?.let { slug -> { nav.navigate(Routes.watch(slug)) } },
                    modifier = Modifier
                        // Jendela video kecil, menempel di kanan bawah.
                        .align(Alignment.End)
                        // Diukur SEBELUM padding supaya jaraknya ikut dihitung.
                        .onSizeChanged { ukuran ->
                            com.kyora.app.ui.components.RuangBawah.mini =
                                if (showTabs) 0.dp else with(density) { ukuran.height.toDp() }
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .then(
                            if (showTabs || diChat) Modifier else Modifier.navigationBarsPadding()
                        ),
                )
            } else {
                com.kyora.app.ui.components.RuangBawah.mini = 0.dp
            }
            // Selama terkunci (luring di halaman Unduhan) bilah tab tidak ditampilkan sama
            // sekali — tidak ada tujuan yang bisa dibuka, jadi tidak ada yang perlu ditawarkan.
            if (showTabs && !terkunci) {
                KyoraNavBar(
                    selectedIndex = pagerState.currentPage,
                    onSelect = { index -> scope.launch { pagerState.animateScrollToPage(index) } },
                )
            }
        }

        // Popup chat mengambang kecil di dalam aplikasi. Ikonnya tidak ditampilkan di layar yang
        // sudah berisi chat (Chat Manager, chat pribadi, chat global) maupun layar masuk, tempat
        // belum ada akun.
        val layarChatTersembunyi = route in setOf(
            Routes.CHAT_MANAGER,
            Routes.CHAT,
            Routes.GLOBAL_CHAT,
            Routes.LOGIN,
        )
        com.kyora.app.ui.components.FloatingChatPopupOverlay(
            visible = repo.isSignedIn && repo.chatPopupAktif && profileId == null && !layarChatTersembunyi,
            // Di layar chat, tumpukan bawah sudah memuat inset keyboard (dan overlay menambahkan
            // `imePadding` sendiri), jadi jaraknya dihitung dari kolom tulis + Mini Player saja.
            bottomClearance = if (diChat) {
                val ekstraNav = with(density) {
                    (WindowInsets.navigationBars.getBottom(density) - WindowInsets.ime.getBottom(density))
                        .coerceAtLeast(0).toDp()
                }
                com.kyora.app.ui.components.RuangBawah.kolomChat +
                    com.kyora.app.ui.components.RuangBawah.mini + ekstraNav
            } else tinggiBilahBawah,
            onOpenProfile = { id -> profileId = id },
            onOpenFeedback = { nav.navigate(Routes.FEEDBACK) },
            onOpenSystem = { nav.navigate(Routes.SYSTEM) },
            onOpenPremium = { nav.navigate(Routes.PREMIUM) },
        )

        // Halaman profil tampil di lapisan paling atas, dari layar mana pun. Masuk dan keluar
        // dengan geser samping seperti halaman biasa (bukan popup bawah).
        val idProfilAktif = profileId
        var idProfilTampil by remember { mutableStateOf<String?>(null) }
        if (idProfilAktif != null) idProfilTampil = idProfilAktif
        androidx.compose.animation.AnimatedVisibility(
            visible = idProfilAktif != null,
            enter = androidx.compose.animation.slideInHorizontally(
                androidx.compose.animation.core.tween(260),
            ) { it } + androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(200)),
            exit = androidx.compose.animation.slideOutHorizontally(
                androidx.compose.animation.core.tween(220),
            ) { it } + androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(180)),
        ) {
            val id = idProfilTampil
            if (id != null) {
                UserProfileScreen(
                    profile = profile,
                    error = profileError,
                    isSelf = id == repo.currentUser?.id,
                    onBack = { profileId = null },
                    onChat = {
                        val p = profile
                        profileId = null
                        // Halaman sendiri tidak menawarkan chat; tombolnya hanya muncul untuk
                        // orang lain.
                        nav.bukaChat(id, p?.displayName ?: "Pengguna", p?.avatarUrl)
                    },
                    onEditProfile = {
                        profileId = null
                        nav.navigate(Routes.PROFILE_SETTINGS)
                    },
                    aktivitas = aktivitasProfil,
                    memuatAktivitas = memuatAktivitas,
                    affinity = affinityProfile,
                    friend = friendProfile,
                    onFriendRequest = { jalankanAksiTeman { repo.cloud.requestFriend(id) } },
                    onFriendDecision = { entry, accept -> jalankanAksiTeman { repo.cloud.decideFriend(entry.id, accept) } },
                    onFriendCancel = { entry -> jalankanAksiTeman { repo.cloud.cancelFriend(entry.id) } },
                    onAffinityRequest = { kind ->
                        jalankanAksiAfinitas { repo.cloud.requestAffinity(id, kind) }
                    },
                    onAffinityDecision = { entry, accept ->
                        jalankanAksiAfinitas { repo.cloud.decideAffinity(entry.id, entry.kind, accept) }
                    },
                    onAffinityCancel = { entry ->
                        jalankanAksiAfinitas { repo.cloud.cancelAffinity(entry.id) }
                    },
                    onAffinityEnd = { entry ->
                        jalankanAksiAfinitas { repo.cloud.endAffinity(entry.id) }
                    },
                    onOpenAffinityProfile = { otherId -> profileId = otherId },
                    onBukaEpisode = { episodeSlug, komentarId ->
                        profileId = null
                        nav.navigate(Routes.watch(episodeSlug, komentarId))
                    },
                )
            }
        }

        // Badge clan yang diketuk (chat, komentar, profil, dll) langsung membuka clan-nya.
        com.kyora.app.data.PembukaClan.clanId?.let { idClan ->
            androidx.compose.runtime.key(idClan) {
                androidx.compose.foundation.layout.Box(
                    Modifier
                        .fillMaxSize()
                        .background(com.kyora.app.ui.theme.KyoraBackground),
                ) {
                    com.kyora.app.ui.screens.ClanDetailLayar(
                        clanId = idClan,
                        onBack = { com.kyora.app.data.PembukaClan.clanId = null },
                        onOpenProfile = { id ->
                            com.kyora.app.data.PembukaClan.clanId = null
                            profileId = id
                        },
                    )
                }
            }
        }
        }
    }
}

/**
 * Empat tab utama dalam satu `HorizontalPager`.
 *
 * Bisa digeser kiri/kanan, bukan hanya ditekan. Ambang snap dinaikkan (0.6) supaya halaman
 * tidak berpindah karena geseran kecil — jadi tidak terlalu sensitif, dan perpindahannya mulus
 * karena halaman tidak dibangun ulang.
 */
@Composable
private fun MainPagerScreen(
    pagerState: PagerState,
    libraryTab: Int,
    libraryReload: Int,
    onLibraryTab: (Int) -> Unit,
    onOpenAnime: (Anime) -> Unit,
    onOpenAnimeSlug: (String) -> Unit,
    onOpenEpisode: (String) -> Unit,
    onSeeAll: (String) -> Unit,
    onOpenGenre: (Genre) -> Unit,
    onSearch: () -> Unit,
    onRequireLogin: () -> Unit,
    onSignedOut: () -> Unit,
    /** Membuka Panel Transaksi (khusus Developer Utama). */
    onOpenPanelTransaksi: () -> Unit,
    /** Membuka Panel Admin (khusus jenis akun admin; hanya berisi pengguna). */
    onOpenProfileSettings: () -> Unit,
    /** Membuka formulir masukan — dipakai kartu "Kirim Masukan" di Profil. */
    onOpenFeedback: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenChatManager: () -> Unit,
    /** Buka Chat Global langsung (dari header chat global di beranda). */
    onOpenGlobalChat: () -> Unit,
    onOpenPremium: () -> Unit = {},
    /** Membuka Toko Kyrstal (tombol Toko di Explore). */
    onOpenKyrstal: () -> Unit = {},

    onOpenEpisodeFromNotif: (String, String?) -> Unit,
    onOpenDownloads: () -> Unit,
    /** Membuka halaman Leaderboard (donatur Saweria). */
    onOpenLeaderboard: (Int) -> Unit,
    onOpenAffinity: () -> Unit,
    affinityRequested: Boolean,
    affinityRefreshKey: Int,
    friendRefreshKey: Int,
    onOpenProfile: (String) -> Unit,
    /** Benar bila geseran antar tab harus dimatikan (luring di halaman Unduhan). */
    terkunci: Boolean = false,
) {
    HorizontalPager(
        state = pagerState,
        modifier = Modifier.fillMaxSize(),
        // Geseran antar tab dimatikan saat terkunci, supaya pintu masuk lain ke halaman lain
        // ikut tertutup — bukan hanya bilah tabnya.
        userScrollEnabled = !terkunci,
        // Hanya halaman bersebelahan yang ikut terpasang: cukup agar geseran terasa mulus,
        // tanpa membebani frame dengan menahan keempat layar sekaligus (penyebab frame drop).
        beyondViewportPageCount = 1,
        flingBehavior = PagerDefaults.flingBehavior(
            state = pagerState,
            pagerSnapDistance = PagerSnapDistance.atMost(1),
            snapPositionalThreshold = 0.6f,
        ),
    ) { page ->
        when (page) {
            KyoraTab.HOME.ordinal -> HomeScreen(
                onOpenAnime = onOpenAnime,
                onSeeAll = onSeeAll,
                onOpenGenre = onOpenGenre,
                onSearch = onSearch,
                onOpenEpisode = onOpenEpisodeFromNotif,
                onOpenChatManager = onOpenChatManager,
                onOpenGlobalChat = onOpenGlobalChat,
                onOpenPremium = onOpenPremium,
                onOpenAffinity = onOpenAffinity,
            )

            KyoraTab.BROWSE.ordinal -> ExploreScreen(
                onOpenLeaderboard = onOpenLeaderboard,
                onOpenProfile = onOpenProfile,
                onOpenShop = onOpenKyrstal,
                affinityRequested = affinityRequested,
                affinityRefreshKey = affinityRefreshKey,
                friendRefreshKey = friendRefreshKey,
            )

            KyoraTab.SCHEDULE.ordinal -> ScheduleScreen(onOpen = onOpenAnime, onBack = null)

            KyoraTab.LIBRARY.ordinal -> LibraryScreen(
                tab = libraryTab,
                reloadKey = libraryReload,
                onTab = onLibraryTab,
                onOpenAnime = onOpenAnime,
                onOpenAnimeSlug = onOpenAnimeSlug,
                onOpenEpisode = onOpenEpisode,
            )

            // Tab Profil: identitas akun + seluruh pengaturan aplikasi.
            else -> ProfileScreen(
                reloadKey = libraryReload,
                onRequireLogin = onRequireLogin,
                onSignedOut = onSignedOut,
                onOpenPanelTransaksi = onOpenPanelTransaksi,
                onOpenProfileSettings = onOpenProfileSettings,
                onOpenFeedback = onOpenFeedback,
                onOpenPrivacy = onOpenPrivacy,
                onOpenDownloads = onOpenDownloads,
            )
        }
    }
}

/** Pindah tab tanpa menumpuk riwayat navigasi (tidak dipakai lagi, dipertahankan untuk referensi). */
@Suppress("unused")
private fun NavHostController.navigateToTab(tab: KyoraTab) {
    navigate(tab.route) {
        popUpTo(KyoraTab.HOME.route) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}


/**
 * Sama dengan `composable`, tetapi isi rute selalu digambar di atas latar pekat ([latarUtama]).
 * Tanpa ini, layar yang tidak memasang latar sendiri tampil tembus dan layar di bawahnya
 * (mis. komentar di belakang Login) ikut terlihat — terutama saat/selepas animasi pindah layar.
 */
private fun androidx.navigation.NavGraphBuilder.layarPekat(
    route: String,
    arguments: List<androidx.navigation.NamedNavArgument> = emptyList(),
    content: @Composable androidx.compose.animation.AnimatedContentScope.(androidx.navigation.NavBackStackEntry) -> Unit,
) {
    composable(route = route, arguments = arguments) { entry ->
        val lingkup = this
        Box(Modifier.fillMaxSize().latarUtama()) {
            lingkup.content(entry)
        }
    }
}
