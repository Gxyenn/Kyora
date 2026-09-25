package com.kyora.app

import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.kyora.app.player.MiniPlayer
import com.kyora.app.player.PlayerHub
import com.kyora.app.player.findActivity
import com.kyora.app.ui.components.KyoraNavBar
import com.kyora.app.ui.components.KyoraTab
import com.kyora.app.ui.screens.AzBrowseScreen
import com.kyora.app.ui.screens.BrowseScreen
import com.kyora.app.ui.screens.DetailScreen
import com.kyora.app.ui.screens.FavouritesScreen
import com.kyora.app.ui.screens.GenreBrowseScreen
import com.kyora.app.ui.screens.HistoryScreen
import com.kyora.app.ui.screens.HomeScreen
import com.kyora.app.ui.screens.ListScreen
import com.kyora.app.ui.screens.ScheduleScreen
import com.kyora.app.ui.screens.SearchScreen
import com.kyora.app.ui.screens.SettingsScreen
import com.kyora.app.ui.screens.TypeBrowseScreen
import com.kyora.app.ui.screens.WatchScreen
import com.kyora.app.ui.theme.KyoraBackground
import com.kyora.app.ui.theme.KyoraTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            KyoraTheme {
                KyoraApp()
            }
        }
    }
}

private object Routes {
    const val HOME = "home"
    const val BROWSE = "browse"
    const val LIST = "list/{action}"
    const val SCHEDULE = "schedule"
    const val SEARCH = "search"
    const val BROWSE_GENRE = "browse/genre"
    const val BROWSE_TYPE = "browse/type"
    const val BROWSE_AZ = "browse/az"
    const val DETAIL = "detail/{slug}"
    const val WATCH = "watch/{slug}"
    const val FAVOURITES = "favourites"
    const val HISTORY = "history"
    const val SETTINGS = "settings"

    fun list(action: String) = "list/$action"
    fun detail(slug: String) = "detail/$slug"
    fun watch(slug: String) = "watch/$slug"
}

/**
 * Layar yang menampilkan navbar bawah.
 *
 * `list/{action}` sengaja TIDAK ada di sini: layar itu sekarang hanya dibuka lewat tombol
 * "Lihat Semua" di beranda, bukan sebagai tab.
 */
private val TAB_ROUTES = setOf(
    KyoraTab.HOME.route,
    KyoraTab.BROWSE.route,
    KyoraTab.SCHEDULE.route,
)

@Composable
private fun KyoraApp() {
    val nav = rememberNavController()
    val context = LocalContext.current
    val backStackEntry by nav.currentBackStackEntryAsState()
    val route = backStackEntry?.destination?.route
    val showNavBar = route in TAB_ROUTES

    Box(
        Modifier
            .fillMaxSize()
            .background(KyoraBackground)
    ) {
        NavHost(
            navController = nav,
            startDestination = Routes.HOME,
            modifier = Modifier.fillMaxSize(),
            enterTransition = { slideInHorizontally(tween(260)) { it / 8 } + fadeIn(tween(200)) },
            exitTransition = { fadeOut(tween(160)) },
            popEnterTransition = { fadeIn(tween(200)) },
            popExitTransition = { slideOutHorizontally(tween(240)) { it / 8 } + fadeOut(tween(160)) },
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    onOpenAnime = { nav.navigate(Routes.detail(it.slug)) },
                    onSeeAll = { nav.navigate(Routes.list(it)) },
                    onOpenGenre = { nav.navigate(Routes.BROWSE_GENRE) },
                    onSearch = { nav.navigate(Routes.SEARCH) },
                    onFavourites = { nav.navigate(Routes.FAVOURITES) },
                    onHistory = { nav.navigate(Routes.HISTORY) },
                    onSettings = { nav.navigate(Routes.SETTINGS) },
                )
            }

            composable(Routes.BROWSE) {
                BrowseScreen(onOpen = { nav.navigate(Routes.detail(it.slug)) })
            }

            composable(
                route = Routes.LIST,
                arguments = listOf(navArgument("action") { type = NavType.StringType }),
            ) { entry ->
                val action = entry.arguments?.getString("action") ?: "recent-updates"
                ListScreen(
                    action = action,
                    onOpen = { nav.navigate(Routes.detail(it.slug)) },
                )
            }

            composable(Routes.SCHEDULE) {
                ScheduleScreen(onOpen = { nav.navigate(Routes.detail(it.slug)) })
            }

            composable(Routes.SEARCH) {
                SearchScreen(
                    onOpen = { nav.navigate(Routes.detail(it.slug)) },
                    onBrowseGenre = { nav.navigate(Routes.BROWSE_GENRE) },
                    onBrowseType = { nav.navigate(Routes.BROWSE_TYPE) },
                    onBrowseAz = { nav.navigate(Routes.BROWSE_AZ) },
                    onBack = { nav.popBackStack() },
                )
            }

            composable(Routes.BROWSE_GENRE) {
                GenreBrowseScreen(
                    initialSlug = null,
                    onOpen = { nav.navigate(Routes.detail(it.slug)) },
                    onBack = { nav.popBackStack() },
                )
            }

            composable(Routes.BROWSE_TYPE) {
                TypeBrowseScreen(
                    onOpen = { nav.navigate(Routes.detail(it.slug)) },
                    onBack = { nav.popBackStack() },
                )
            }

            composable(Routes.BROWSE_AZ) {
                AzBrowseScreen(
                    onOpen = { nav.navigate(Routes.detail(it.slug)) },
                    onBack = { nav.popBackStack() },
                )
            }

            composable(
                route = Routes.DETAIL,
                arguments = listOf(navArgument("slug") { type = NavType.StringType }),
            ) { entry ->
                val slug = entry.arguments?.getString("slug").orEmpty()
                DetailScreen(
                    slug = slug,
                    onWatch = { nav.navigate(Routes.watch(it.slug)) },
                    onOpenAnimeSlug = { nav.navigate(Routes.detail(it)) },
                    onOpenGenre = { nav.navigate(Routes.BROWSE_GENRE) },
                    onBack = { nav.popBackStack() },
                )
            }

            composable(
                route = Routes.WATCH,
                arguments = listOf(navArgument("slug") { type = NavType.StringType }),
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
                    onBackToDetail = { animeSlug ->
                        // Kalau pemutar dibuka dari detail (kasus paling umum), cukup kembali
                        // supaya tidak menumpuk halaman detail yang sama.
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

            composable(Routes.FAVOURITES) {
                FavouritesScreen(
                    onOpen = { nav.navigate(Routes.detail(it.slug)) },
                    onBack = { nav.popBackStack() },
                )
            }

            composable(Routes.HISTORY) {
                HistoryScreen(
                    onOpenEpisode = { nav.navigate(Routes.watch(it)) },
                    onOpenAnime = { nav.navigate(Routes.detail(it)) },
                    onBack = { nav.popBackStack() },
                )
            }

            composable(Routes.SETTINGS) {
                SettingsScreen(onBack = { nav.popBackStack() })
            }
        }

        // Tumpukan bawah: Mini Player (kalau ada yang diputar) di atas navbar.
        Column(Modifier.align(Alignment.BottomCenter)) {
            val nowPlaying = PlayerHub.nowPlaying
            if (nowPlaying != null && route != Routes.WATCH) {
                val player = remember { PlayerHub.player(context) }
                MiniPlayer(
                    nowPlaying = nowPlaying,
                    player = player,
                    onExpand = { nav.navigate(Routes.watch(nowPlaying.episodeSlug)) },
                    onClose = { PlayerHub.close() },
                    modifier = Modifier
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .then(
                            if (showNavBar) Modifier else Modifier.navigationBarsPadding()
                        ),
                )
            }
            if (showNavBar) {
                KyoraNavBar(
                    currentRoute = route,
                    onSelect = { tab -> nav.navigateToTab(tab) },
                )
            }
        }
    }
}

/** Pindah tab tanpa menumpuk riwayat navigasi. */
private fun NavHostController.navigateToTab(tab: KyoraTab) {
    navigate(tab.route) {
        popUpTo(KyoraTab.HOME.route) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
