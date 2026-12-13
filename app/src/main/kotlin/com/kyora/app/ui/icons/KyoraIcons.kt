package com.kyora.app.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.group
import androidx.compose.ui.unit.dp

/**
 * Ikon Kyora.
 *
 * Material Symbols (rounded, FILL=1) dengan path data yang di-embed langsung di sini — sama persis
 * dengan `Icons.Rounded.*` bawaan Compose, tetapi tanpa menarik `material-icons-extended` yang
 * beratnya puluhan MB dan sangat mahal saat dexing di perangkat.
 *
 * Setiap ikon memakai viewport 960x960 mengikuti grid Material Symbols, dan digeser `translateY`
 * sebesar 960 supaya koordinatnya jatuh di rentang 0..960 yang dipakai Android.
 *
 * Semuanya `ImageVector` biasa (bukan `@Composable`), jadi aman dipakai di konstanta enum,
 * nilai default parameter, maupun helper non-composable lainnya.
 */
object KyoraIcons {

    /** `apps` — Material Symbols rounded, filled. */
    val Apps: ImageVector by lazy {
        materialIcon(
            name = "Apps",
            pathData = listOf(
            "M240-160q-33 0-56.5-23.5T160-240q0-33 23.5-56.5T240-320q33 0 56.5 23.5T320-240q0 33-23.5 56.5T240-160Zm240 0q-33 0-56.5-23.5T400-240q0-33 23.5-56.5T480-320q33 0 56.5 23.5T560-240q0 33-23.5 56.5T480-160Zm240 0q-33 0-56.5-23.5T640-240q0-33 23.5-56.5T720-320q33 0 56.5 23.5T800-240q0 33-23.5 56.5T720-160ZM240-400q-33 0-56.5-23.5T160-480q0-33 23.5-56.5T240-560q33 0 56.5 23.5T320-480q0 33-23.5 56.5T240-400Zm240 0q-33 0-56.5-23.5T400-480q0-33 23.5-56.5T480-560q33 0 56.5 23.5T560-480q0 33-23.5 56.5T480-400Zm240 0q-33 0-56.5-23.5T640-480q0-33 23.5-56.5T720-560q33 0 56.5 23.5T800-480q0 33-23.5 56.5T720-400ZM240-640q-33 0-56.5-23.5T160-720q0-33 23.5-56.5T240-800q33 0 56.5 23.5T320-720q0 33-23.5 56.5T240-640Zm240 0q-33 0-56.5-23.5T400-720q0-33 23.5-56.5T480-800q33 0 56.5 23.5T560-720q0 33-23.5 56.5T480-640Zm240 0q-33 0-56.5-23.5T640-720q0-33 23.5-56.5T720-800q33 0 56.5 23.5T800-720q0 33-23.5 56.5T720-640Z",
            ),
        )
    }

    /** `arrow_back` — Material Symbols rounded, filled. */
    val ArrowBack: ImageVector by lazy {
        materialIcon(
            name = "ArrowBack",
            pathData = listOf(
            "m313-440 196 196q12 12 11.5 28T508-188q-12 11-28 11.5T452-188L188-452q-6-6-8.5-13t-2.5-15q0-8 2.5-15t8.5-13l264-264q11-11 27.5-11t28.5 11q12 12 12 28.5T508-715L313-520h447q17 0 28.5 11.5T800-480q0 17-11.5 28.5T760-440H313Z",
            ),
        )
    }

    /** `aspect_ratio` — Material Symbols rounded, filled. */
    val AspectRatio: ImageVector by lazy {
        materialIcon(
            name = "AspectRatio",
            pathData = listOf(
            "M680-360h-80q-17 0-28.5 11.5T560-320q0 17 11.5 28.5T600-280h120q17 0 28.5-11.5T760-320v-120q0-17-11.5-28.5T720-480q-17 0-28.5 11.5T680-440v80ZM280-600h80q17 0 28.5-11.5T400-640q0-17-11.5-28.5T360-680H240q-17 0-28.5 11.5T200-640v120q0 17 11.5 28.5T240-480q17 0 28.5-11.5T280-520v-80ZM160-160q-33 0-56.5-23.5T80-240v-480q0-33 23.5-56.5T160-800h640q33 0 56.5 23.5T880-720v480q0 33-23.5 56.5T800-160H160Z",
            ),
        )
    }

    /** `brightness_6` — Material Symbols rounded, filled. */
    val Brightness6: ImageVector by lazy {
        materialIcon(
            name = "Brightness6",
            pathData = listOf(
            "M346-160H240q-33 0-56.5-23.5T160-240v-106l-77-78q-11-12-17-26.5T60-480q0-15 6-29.5T83-536l77-78v-106q0-33 23.5-56.5T240-800h106l78-77q12-11 26.5-17t29.5-6q15 0 29.5 6t26.5 17l78 77h106q33 0 56.5 23.5T800-720v106l77 78q11 12 17 26.5t6 29.5q0 15-6 29.5T877-424l-77 78v106q0 33-23.5 56.5T720-160H614l-78 77q-12 11-26.5 17T480-60q-15 0-29.5-6T424-83l-78-77Zm134-120q83 0 141.5-58.5T680-480q0-83-58.5-141.5T480-680v400Z",
            ),
        )
    }

    /** `broken_image` — Material Symbols rounded, filled. */
    val BrokenImage: ImageVector by lazy {
        materialIcon(
            name = "BrokenImage",
            pathData = listOf(
            "M200-120q-33 0-56.5-23.5T120-200v-264l92 92q12 12 28 12t28-12l132-132 132 132q12 12 28 12t28-12l132-132 120 120v184q0 33-23.5 56.5T760-120H200Zm0-720h560q33 0 56.5 23.5T840-760v263l-92-92q-12-12-28-12t-28 12L560-457 428-589q-12-12-28-12t-28 12L240-457 120-577v-183q0-33 23.5-56.5T200-840Z",
            ),
        )
    }

    /** `calendar_month` — Material Symbols rounded, filled. */
    val CalendarMonth: ImageVector by lazy {
        materialIcon(
            name = "CalendarMonth",
            pathData = listOf(
            "M200-80q-33 0-56.5-23.5T120-160v-560q0-33 23.5-56.5T200-800h40v-40q0-17 11.5-28.5T280-880q17 0 28.5 11.5T320-840v40h320v-40q0-17 11.5-28.5T680-880q17 0 28.5 11.5T720-840v40h40q33 0 56.5 23.5T840-720v560q0 33-23.5 56.5T760-80H200Zm0-80h560v-400H200v400Zm280-240q-17 0-28.5-11.5T440-440q0-17 11.5-28.5T480-480q17 0 28.5 11.5T520-440q0 17-11.5 28.5T480-400Zm-160 0q-17 0-28.5-11.5T280-440q0-17 11.5-28.5T320-480q17 0 28.5 11.5T360-440q0 17-11.5 28.5T320-400Zm320 0q-17 0-28.5-11.5T600-440q0-17 11.5-28.5T640-480q17 0 28.5 11.5T680-440q0 17-11.5 28.5T640-400ZM480-240q-17 0-28.5-11.5T440-280q0-17 11.5-28.5T480-320q17 0 28.5 11.5T520-280q0 17-11.5 28.5T480-240Zm-160 0q-17 0-28.5-11.5T280-280q0-17 11.5-28.5T320-320q17 0 28.5 11.5T360-280q0 17-11.5 28.5T320-240Zm320 0q-17 0-28.5-11.5T600-280q0-17 11.5-28.5T640-320q17 0 28.5 11.5T680-280q0 17-11.5 28.5T640-240Z",
            ),
        )
    }

    /** `chevron_right` — Material Symbols rounded, filled. */
    val ChevronRight: ImageVector by lazy {
        materialIcon(
            name = "ChevronRight",
            pathData = listOf(
            "M504-480 348-636q-11-11-11-28t11-28q11-11 28-11t28 11l184 184q6 6 8.5 13t2.5 15q0 8-2.5 15t-8.5 13L404-268q-11 11-28 11t-28-11q-11-11-11-28t11-28l156-156Z",
            ),
        )
    }

    /** `close` — Material Symbols rounded, filled. */
    val Close: ImageVector by lazy {
        materialIcon(
            name = "Close",
            pathData = listOf(
            "M480-424 284-228q-11 11-28 11t-28-11q-11-11-11-28t11-28l196-196-196-196q-11-11-11-28t11-28q11-11 28-11t28 11l196 196 196-196q11-11 28-11t28 11q11 11 11 28t-11 28L536-480l196 196q11 11 11 28t-11 28q-11 11-28 11t-28-11L480-424Z",
            ),
        )
    }

    /** `cloud_off` — Material Symbols rounded, filled. */
    val CloudOff: ImageVector by lazy {
        materialIcon(
            name = "CloudOff",
            pathData = listOf(
            "M260-160q-92 0-156-64T40-380q0-77 47.5-137T210-594q3-8 6-15.5t6-16.5L84-764q-11-11-11-28t11-28q11-11 28-11t28 11l680 680q11 11 11.5 27.5T820-84q-11 11-27.5 11.5T764-83l-78-77H260Zm604-50L322-751q35-24 74.5-36.5T480-800q117 0 198.5 81.5T760-520q69 8 114.5 59.5T920-340q0 39-15 72.5T864-210Z",
            ),
        )
    }

    /** `delete_sweep` — Material Symbols rounded, filled. */
    val DeleteSweep: ImageVector by lazy {
        materialIcon(
            name = "DeleteSweep",
            pathData = listOf(
            "M200-200q-33 0-56.5-23.5T120-280v-360q-17 0-28.5-11.5T80-680q0-17 11.5-28.5T120-720h120v-20q0-17 11.5-28.5T280-780h80q17 0 28.5 11.5T400-740v20h120q17 0 28.5 11.5T560-680q0 17-11.5 28.5T520-640v360q0 33-23.5 56.5T440-200H200Zm440-40q-17 0-28.5-11.5T600-280q0-17 11.5-28.5T640-320h80q17 0 28.5 11.5T760-280q0 17-11.5 28.5T720-240h-80Zm0-160q-17 0-28.5-11.5T600-440q0-17 11.5-28.5T640-480h160q17 0 28.5 11.5T840-440q0 17-11.5 28.5T800-400H640Zm0-160q-17 0-28.5-11.5T600-600q0-17 11.5-28.5T640-640h200q17 0 28.5 11.5T880-600q0 17-11.5 28.5T840-560H640Z",
            ),
        )
    }

    /** `download` — Material Symbols rounded, filled. */
    val Download: ImageVector by lazy {
        materialIcon(
            name = "Download",
            pathData = listOf(
            "M480-337q-8 0-15-2.5t-13-8.5L308-492q-12-12-11.5-28t11.5-28q12-12 28.5-12.5T365-549l75 75v-286q0-17 11.5-28.5T480-800q17 0 28.5 11.5T520-760v286l75-75q12-12 28.5-11.5T652-548q11 12 11.5 28T652-492L508-348q-6 6-13 8.5t-15 2.5ZM240-160q-33 0-56.5-23.5T160-240v-80q0-17 11.5-28.5T200-360q17 0 28.5 11.5T240-320v80h480v-80q0-17 11.5-28.5T760-360q17 0 28.5 11.5T800-320v80q0 33-23.5 56.5T720-160H240Z",
            ),
        )
    }

    /** `favorite` — Material Symbols rounded, filled. */
    val Favorite: ImageVector by lazy {
        materialIcon(
            name = "Favorite",
            pathData = listOf(
            "M480-147q-14 0-28.5-5T426-168l-69-63q-106-97-191.5-192.5T80-634q0-94 63-157t157-63q53 0 100 22.5t80 61.5q33-39 80-61.5T660-854q94 0 157 63t63 157q0 115-85 211T602-230l-68 62q-11 11-25.5 16t-28.5 5Z",
            ),
        )
    }

    /** `favorite_border` — Material Symbols rounded, filled. */
    val FavoriteBorder: ImageVector by lazy {
        materialIcon(
            name = "FavoriteBorder",
            pathData = listOf(
            "M480-147q-14 0-28.5-5T426-168l-69-63q-106-97-191.5-192.5T80-634q0-94 63-157t157-63q53 0 100 22.5t80 61.5q33-39 80-61.5T660-854q94 0 157 63t63 157q0 115-85 211T602-230l-68 62q-11 11-25.5 16t-28.5 5Zm-38-543q-29-41-62-62.5T300-774q-60 0-100 40t-40 100q0 52 37 110.5T285.5-410q51.5 55 106 103t88.5 79q34-31 88.5-79t106-103Q726-465 763-523.5T800-634q0-60-40-100t-100-40q-47 0-80 21.5T518-690q-7 10-17 15t-21 5q-11 0-21-5t-17-15Zm38 189Z",
            ),
        )
    }

    /** `forward_10` — Material Symbols rounded, filled. */
    val Forward10: ImageVector by lazy {
        materialIcon(
            name = "Forward10",
            pathData = listOf(
            "M480-80q-75 0-140.5-28.5t-114-77q-48.5-48.5-77-114T120-440q0-75 28.5-140.5t77-114q48.5-48.5 114-77T480-800h6l-34-34q-12-12-11.5-28t11.5-28q12-12 28.5-12.5T509-891l103 103q12 12 12 28t-12 28L509-629q-12 12-28.5 11.5T452-630q-11-12-11.5-28t11.5-28l34-34h-6q-117 0-198.5 81.5T200-440q0 117 81.5 198.5T480-160q117 0 198.5-81.5T760-440q0-17 11.5-28.5T800-480q17 0 28.5 11.5T840-440q0 75-28.5 140.5t-77 114q-48.5 48.5-114 77T480-80ZM360-500h-30q-13 0-21.5-8.5T300-530q0-13 8.5-21.5T330-560h60q13 0 21.5 8.5T420-530v180q0 13-8.5 21.5T390-320q-13 0-21.5-8.5T360-350v-150Zm140 180q-17 0-28.5-11.5T460-360v-160q0-17 11.5-28.5T500-560h80q17 0 28.5 11.5T620-520v160q0 17-11.5 28.5T580-320h-80Zm20-60h40v-120h-40v120Z",
            ),
        )
    }

    /** `fullscreen` — Material Symbols rounded, filled. */
    val Fullscreen: ImageVector by lazy {
        materialIcon(
            name = "Fullscreen",
            pathData = listOf(
            "M200-200h80q17 0 28.5 11.5T320-160q0 17-11.5 28.5T280-120H160q-17 0-28.5-11.5T120-160v-120q0-17 11.5-28.5T160-320q17 0 28.5 11.5T200-280v80Zm560 0v-80q0-17 11.5-28.5T800-320q17 0 28.5 11.5T840-280v120q0 17-11.5 28.5T800-120H680q-17 0-28.5-11.5T640-160q0-17 11.5-28.5T680-200h80ZM200-760v80q0 17-11.5 28.5T160-640q-17 0-28.5-11.5T120-680v-120q0-17 11.5-28.5T160-840h120q17 0 28.5 11.5T320-800q0 17-11.5 28.5T280-760h-80Zm560 0h-80q-17 0-28.5-11.5T640-800q0-17 11.5-28.5T680-840h120q17 0 28.5 11.5T840-800v120q0 17-11.5 28.5T800-640q-17 0-28.5-11.5T760-680v-80Z",
            ),
        )
    }

    /** `fullscreen_exit` — Material Symbols rounded, filled. */
    val FullscreenExit: ImageVector by lazy {
        materialIcon(
            name = "FullscreenExit",
            pathData = listOf(
            "M240-240h-80q-17 0-28.5-11.5T120-280q0-17 11.5-28.5T160-320h120q17 0 28.5 11.5T320-280v120q0 17-11.5 28.5T280-120q-17 0-28.5-11.5T240-160v-80Zm480 0v80q0 17-11.5 28.5T680-120q-17 0-28.5-11.5T640-160v-120q0-17 11.5-28.5T680-320h120q17 0 28.5 11.5T840-280q0 17-11.5 28.5T800-240h-80ZM240-720v-80q0-17 11.5-28.5T280-840q17 0 28.5 11.5T320-800v120q0 17-11.5 28.5T280-640H160q-17 0-28.5-11.5T120-680q0-17 11.5-28.5T160-720h80Zm480 0h80q17 0 28.5 11.5T840-680q0 17-11.5 28.5T800-640H680q-17 0-28.5-11.5T640-680v-120q0-17 11.5-28.5T680-840q17 0 28.5 11.5T720-800v80Z",
            ),
        )
    }

    /** `high_quality` — Material Symbols rounded, filled. */
    val HighQuality: ImageVector by lazy {
        materialIcon(
            name = "HighQuality",
            pathData = listOf(
            "M590-360v30q0 13 8.5 21.5T620-300q13 0 21.5-8.5T650-330v-30h30q17 0 28.5-11.5T720-400v-160q0-17-11.5-28.5T680-600H560q-17 0-28.5 11.5T520-560v160q0 17 11.5 28.5T560-360h30Zm-290-80h80v50q0 13 8.5 21.5T410-360q13 0 21.5-8.5T440-390v-180q0-13-8.5-21.5T410-600q-13 0-21.5 8.5T380-570v70h-80v-70q0-13-8.5-21.5T270-600q-13 0-21.5 8.5T240-570v180q0 13 8.5 21.5T270-360q13 0 21.5-8.5T300-390v-50Zm280 20v-120h80v120h-80ZM160-160q-33 0-56.5-23.5T80-240v-480q0-33 23.5-56.5T160-800h640q33 0 56.5 23.5T880-720v480q0 33-23.5 56.5T800-160H160Z",
            ),
        )
    }

    /** `history` — Material Symbols rounded, filled. */
    val History: ImageVector by lazy {
        materialIcon(
            name = "History",
            pathData = listOf(
            "M480-120q-126 0-223-76.5T131-392q-4-15 6-27.5t27-14.5q16-2 29 6t18 24q24 90 99 147t170 57q117 0 198.5-81.5T760-480q0-117-81.5-198.5T480-760q-69 0-129 32t-101 88h70q17 0 28.5 11.5T360-600q0 17-11.5 28.5T320-560H160q-17 0-28.5-11.5T120-600v-160q0-17 11.5-28.5T160-800q17 0 28.5 11.5T200-760v54q51-64 124.5-99T480-840q75 0 140.5 28.5t114 77q48.5 48.5 77 114T840-480q0 75-28.5 140.5t-77 114q-48.5 48.5-114 77T480-120Zm40-376 100 100q11 11 11 28t-11 28q-11 11-28 11t-28-11L452-452q-6-6-9-13.5t-3-15.5v-159q0-17 11.5-28.5T480-680q17 0 28.5 11.5T520-640v144Z",
            ),
        )
    }

    /** `home` — Material Symbols rounded, filled. */
    val Home: ImageVector by lazy {
        materialIcon(
            name = "Home",
            pathData = listOf(
            "M160-200v-360q0-19 8.5-36t23.5-28l240-180q21-16 48-16t48 16l240 180q15 11 23.5 28t8.5 36v360q0 33-23.5 56.5T720-120H600q-17 0-28.5-11.5T560-160v-200q0-17-11.5-28.5T520-400h-80q-17 0-28.5 11.5T400-360v200q0 17-11.5 28.5T360-120H240q-33 0-56.5-23.5T160-200Z",
            ),
        )
    }

    /** `live_tv` — Material Symbols rounded, filled. */
    val LiveTv: ImageVector by lazy {
        materialIcon(
            name = "LiveTv",
            pathData = listOf(
            "m442-380 166-106q18-12 18-34t-18-34L442-660q-20-13-41-2t-21 35v214q0 24 21 35t41-2ZM160-200q-33 0-56.5-23.5T80-280v-480q0-33 23.5-56.5T160-840h640q33 0 56.5 23.5T880-760v480q0 33-23.5 56.5T800-200H640v40q0 17-11.5 28.5T600-120H360q-17 0-28.5-11.5T320-160v-40H160Z",
            ),
        )
    }

    /** `lock` — Material Symbols rounded, filled. */
    val Lock: ImageVector by lazy {
        materialIcon(
            name = "Lock",
            pathData = listOf(
            "M240-80q-33 0-56.5-23.5T160-160v-400q0-33 23.5-56.5T240-640h40v-80q0-83 58.5-141.5T480-920q83 0 141.5 58.5T680-720v80h40q33 0 56.5 23.5T800-560v400q0 33-23.5 56.5T720-80H240Zm240-200q33 0 56.5-23.5T560-360q0-33-23.5-56.5T480-440q-33 0-56.5 23.5T400-360q0 33 23.5 56.5T480-280ZM360-640h240v-80q0-50-35-85t-85-35q-50 0-85 35t-35 85v80Z",
            ),
        )
    }

    /** `lock_open` — Material Symbols rounded, filled. */
    val LockOpen: ImageVector by lazy {
        materialIcon(
            name = "LockOpen",
            pathData = listOf(
            "M240-80q-33 0-56.5-23.5T160-160v-400q0-33 23.5-56.5T240-640h360v-80q0-50-35-85t-85-35q-42 0-73.5 25.5T364-751q-4 14-16.5 22.5T320-720q-17 0-28.5-11t-8.5-26q11-68 66.5-115.5T480-920q83 0 141.5 58.5T680-720v80h40q33 0 56.5 23.5T800-560v400q0 33-23.5 56.5T720-80H240Zm240-200q33 0 56.5-23.5T560-360q0-33-23.5-56.5T480-440q-33 0-56.5 23.5T400-360q0 33 23.5 56.5T480-280Z",
            ),
        )
    }

    /** `movie` — Material Symbols rounded, filled. */
    val MovieCreation: ImageVector by lazy {
        materialIcon(
            name = "MovieCreation",
            pathData = listOf(
            "m160-800 65 130q7 14 20 22t28 8q30 0 46-25.5t2-52.5l-41-82h80l65 130q7 14 20 22t28 8q30 0 46-25.5t2-52.5l-41-82h80l65 130q7 14 20 22t28 8q30 0 46-25.5t2-52.5l-41-82h120q33 0 56.5 23.5T880-720v480q0 33-23.5 56.5T800-160H160q-33 0-56.5-23.5T80-240v-480q0-33 23.5-56.5T160-800Z",
            ),
        )
    }

    /** `new_releases` — Material Symbols rounded, filled. */
    val NewReleases: ImageVector by lazy {
        materialIcon(
            name = "NewReleases",
            pathData = listOf(
            "m438-452-58-57q-11-11-27.5-11T324-508q-11 11-11 28t11 28l86 86q12 12 28 12t28-12l170-170q12-12 11.5-28T636-592q-12-12-28.5-12.5T579-593L438-452ZM326-90l-58-98-110-24q-15-3-24-15.5t-7-27.5l11-113-75-86q-10-11-10-26t10-26l75-86-11-113q-2-15 7-27.5t24-15.5l110-24 58-98q8-13 22-17.5t28 1.5l104 44 104-44q14-6 28-1.5t22 17.5l58 98 110 24q15 3 24 15.5t7 27.5l-11 113 75 86q10 11 10 26t-10 26l-75 86 11 113q2 15-7 27.5T802-212l-110 24-58 98q-8 13-22 17.5T584-74l-104-44-104 44q-14 6-28 1.5T326-90Z",
            ),
        )
    }

    /** `open_in_new` — Material Symbols rounded, filled. */
    val OpenInNew: ImageVector by lazy {
        materialIcon(
            name = "OpenInNew",
            pathData = listOf(
            "M200-120q-33 0-56.5-23.5T120-200v-560q0-33 23.5-56.5T200-840h240q17 0 28.5 11.5T480-800q0 17-11.5 28.5T440-760H200v560h560v-240q0-17 11.5-28.5T800-480q17 0 28.5 11.5T840-440v240q0 33-23.5 56.5T760-120H200Zm560-584L416-360q-11 11-28 11t-28-11q-11-11-11-28t11-28l344-344H600q-17 0-28.5-11.5T560-800q0-17 11.5-28.5T600-840h200q17 0 28.5 11.5T840-800v200q0 17-11.5 28.5T800-560q-17 0-28.5-11.5T760-600v-104Z",
            ),
        )
    }

    /** `pause` — Material Symbols rounded, filled. */
    val Pause: ImageVector by lazy {
        materialIcon(
            name = "Pause",
            pathData = listOf(
            "M640-200q-33 0-56.5-23.5T560-280v-400q0-33 23.5-56.5T640-760q33 0 56.5 23.5T720-680v400q0 33-23.5 56.5T640-200Zm-320 0q-33 0-56.5-23.5T240-280v-400q0-33 23.5-56.5T320-760q33 0 56.5 23.5T400-680v400q0 33-23.5 56.5T320-200Z",
            ),
        )
    }

    /** `picture_in_picture_alt` — Material Symbols rounded, filled. */
    val PictureInPictureAlt: ImageVector by lazy {
        materialIcon(
            name = "PictureInPictureAlt",
            pathData = listOf(
            "M160-160q-33 0-56.5-23.5T80-240v-480q0-33 23.5-56.5T160-800h640q33 0 56.5 23.5T880-720v480q0 33-23.5 56.5T800-160H160Zm320-120h240q17 0 28.5-11.5T760-320v-160q0-17-11.5-28.5T720-520H480q-17 0-28.5 11.5T440-480v160q0 17 11.5 28.5T480-280Zm120-120Z",
            ),
        )
    }

    /** `play_arrow` — Material Symbols rounded, filled. */
    val PlayArrow: ImageVector by lazy {
        materialIcon(
            name = "PlayArrow",
            pathData = listOf(
            "M320-273v-414q0-17 12-28.5t28-11.5q5 0 10.5 1.5T381-721l326 207q9 6 13.5 15t4.5 19q0 10-4.5 19T707-446L381-239q-5 3-10.5 4.5T360-233q-16 0-28-11.5T320-273Z",
            ),
        )
    }

    /** `play_circle` — Material Symbols rounded, filled. */
    val PlayCircle: ImageVector by lazy {
        materialIcon(
            name = "PlayCircle",
            pathData = listOf(
            "m426-330 195-125q14-9 14-25t-14-25L426-630q-15-10-30.5-1.5T380-605v250q0 18 15.5 26.5T426-330Zm54 250q-83 0-156-31.5T197-197q-54-54-85.5-127T80-480q0-83 31.5-156T197-763q54-54 127-85.5T480-880q83 0 156 31.5T763-763q54 54 85.5 127T880-480q0 83-31.5 156T763-197q-54 54-127 85.5T480-80Z",
            ),
        )
    }

    /** `playlist_play` — Material Symbols rounded, filled. */
    val PlaylistPlay: ImageVector by lazy {
        materialIcon(
            name = "PlaylistPlay",
            pathData = listOf(
            "M160-320q-17 0-28.5-11.5T120-360q0-17 11.5-28.5T160-400h240q17 0 28.5 11.5T440-360q0 17-11.5 28.5T400-320H160Zm0-160q-17 0-28.5-11.5T120-520q0-17 11.5-28.5T160-560h400q17 0 28.5 11.5T600-520q0 17-11.5 28.5T560-480H160Zm0-160q-17 0-28.5-11.5T120-680q0-17 11.5-28.5T160-720h400q17 0 28.5 11.5T600-680q0 17-11.5 28.5T560-640H160Zm511 499q-5 3-10 3t-10-2q-5-2-8-6.5t-3-10.5v-246q0-6 3-10.5t8-6.5q5-2 10-2t10 3l184 122q5 3 7 7.5t2 9.5q0 5-2 9.5t-7 7.5L671-141Z",
            ),
        )
    }

    /** `replay_10` — Material Symbols rounded, filled. */
    val Replay10: ImageVector by lazy {
        materialIcon(
            name = "Replay10",
            pathData = listOf(
            "M360-500h-30q-13 0-21.5-8.5T300-530q0-13 8.5-21.5T330-560h60q13 0 21.5 8.5T420-530v180q0 13-8.5 21.5T390-320q-13 0-21.5-8.5T360-350v-150Zm140 180q-17 0-28.5-11.5T460-360v-160q0-17 11.5-28.5T500-560h80q17 0 28.5 11.5T620-520v160q0 17-11.5 28.5T580-320h-80Zm20-60h40v-120h-40v120ZM480-80q-75 0-140.5-28.5t-114-77q-48.5-48.5-77-114T120-440q0-17 11.5-28.5T160-480q17 0 28.5 11.5T200-440q0 117 81.5 198.5T480-160q117 0 198.5-81.5T760-440q0-117-81.5-198.5T480-720h-6l34 34q12 12 11.5 28T508-630q-12 12-28.5 12.5T451-629L348-732q-12-12-12-28t12-28l103-103q12-12 28.5-11.5T508-890q11 12 11.5 28T508-834l-34 34h6q75 0 140.5 28.5t114 77q48.5 48.5 77 114T840-440q0 75-28.5 140.5t-77 114q-48.5 48.5-114 77T480-80Z",
            ),
        )
    }

    /** `search` — Material Symbols rounded, filled. */
    val Search: ImageVector by lazy {
        materialIcon(
            name = "Search",
            pathData = listOf(
            "M380-320q-109 0-184.5-75.5T120-580q0-109 75.5-184.5T380-840q109 0 184.5 75.5T640-580q0 44-14 83t-38 69l224 224q11 11 11 28t-11 28q-11 11-28 11t-28-11L532-372q-30 24-69 38t-83 14Zm0-80q75 0 127.5-52.5T560-580q0-75-52.5-127.5T380-760q-75 0-127.5 52.5T200-580q0 75 52.5 127.5T380-400Z",
            ),
        )
    }

    /** `search_off` — Material Symbols rounded, filled. */
    val SearchOff: ImageVector by lazy {
        materialIcon(
            name = "SearchOff",
            pathData = listOf(
            "m280-252 56 57q6 6 14 6t14-6q6-6 6-14.5t-6-14.5l-56-56 57-57q6-6 6-14t-6-14q-6-6-14-6t-14 6l-57 57-57-57q-6-6-14-6t-14 6q-6 6-6 14t6 14l57 57-57 57q-6 6-6 14t6 14q6 6 14 6t14-6l57-57Zm0 172q-83 0-141.5-58.5T80-280q0-83 58.5-141.5T280-480q83 0 141.5 58.5T480-280q0 83-58.5 141.5T280-80Zm288-296q-12-13-25.5-26.5T516-428q38-24 61-64t23-88q0-75-52.5-127.5T420-760q-75 0-127.5 52.5T240-580q0 6 .5 11.5T242-557q-18 2-39.5 8T164-535q-2-11-3-22t-1-23q0-109 75.5-184.5T420-840q109 0 184.5 75.5T680-580q0 43-13.5 81.5T629-428l223 224q11 11 11.5 27.5T852-148q-11 11-28 11t-28-11L568-376Z",
            ),
        )
    }

    /** `settings` — Material Symbols rounded, filled. */
    val Settings: ImageVector by lazy {
        materialIcon(
            name = "Settings",
            pathData = listOf(
            "M433-80q-27 0-46.5-18T363-142l-9-66q-13-5-24.5-12T307-235l-62 26q-25 11-50 2t-39-32l-47-82q-14-23-8-49t27-43l53-40q-1-7-1-13.5v-27q0-6.5 1-13.5l-53-40q-21-17-27-43t8-49l47-82q14-23 39-32t50 2l62 26q11-8 23-15t24-12l9-66q4-26 23.5-44t46.5-18h94q27 0 46.5 18t23.5 44l9 66q13 5 24.5 12t22.5 15l62-26q25-11 50-2t39 32l47 82q14 23 8 49t-27 43l-53 40q1 7 1 13.5v27q0 6.5-2 13.5l53 40q21 17 27 43t-8 49l-48 82q-14 23-39 32t-50-2l-60-26q-11 8-23 15t-24 12l-9 66q-4 26-23.5 44T527-80h-94Zm49-260q58 0 99-41t41-99q0-58-41-99t-99-41q-59 0-99.5 41T342-480q0 58 40.5 99t99.5 41Z",
            ),
        )
    }

    /** `skip_next` — Material Symbols rounded, filled. */
    val SkipNext: ImageVector by lazy {
        materialIcon(
            name = "SkipNext",
            pathData = listOf(
            "M660-280v-400q0-17 11.5-28.5T700-720q17 0 28.5 11.5T740-680v400q0 17-11.5 28.5T700-240q-17 0-28.5-11.5T660-280Zm-440-35v-330q0-18 12-29t28-11q5 0 11 1t11 5l248 166q9 6 13.5 14.5T548-480q0 10-4.5 18.5T530-447L282-281q-5 4-11 5t-11 1q-16 0-28-11t-12-29Z",
            ),
        )
    }

    /** `skip_previous` — Material Symbols rounded, filled. */
    val SkipPrevious: ImageVector by lazy {
        materialIcon(
            name = "SkipPrevious",
            pathData = listOf(
            "M220-280v-400q0-17 11.5-28.5T260-720q17 0 28.5 11.5T300-680v400q0 17-11.5 28.5T260-240q-17 0-28.5-11.5T220-280Zm458-1L430-447q-9-6-13.5-14.5T412-480q0-10 4.5-18.5T430-513l248-166q5-4 11-5t11-1q16 0 28 11t12 29v330q0 18-12 29t-28 11q-5 0-11-1t-11-5Z",
            ),
        )
    }

    /** `speed` — Material Symbols rounded, filled. */
    val Speed: ImageVector by lazy {
        materialIcon(
            name = "Speed",
            pathData = listOf(
            "M418-340q25 25 63 23.5t55-27.5l169-253q9-14-2.5-25.5T677-625L424-456q-26 18-28.5 54.5T418-340ZM204-160q-22 0-40.5-9.5T134-198q-26-47-40-97.5T80-400q0-83 31.5-156T197-683q54-54 127-85.5T480-800q82 0 154 31t126 84.5q54 53.5 86 125T879-406q1 55-12.5 107.5T825-198q-11 19-29.5 28.5T755-160H204Z",
            ),
        )
    }

    /** `star` — Material Symbols rounded, filled. */
    val Star: ImageVector by lazy {
        materialIcon(
            name = "Star",
            pathData = listOf(
            "M480-269 314-169q-11 7-23 6t-21-8q-9-7-14-17.5t-2-23.5l44-189-147-127q-10-9-12.5-20.5T140-571q4-11 12-18t22-9l194-17 75-178q5-12 15.5-18t21.5-6q11 0 21.5 6t15.5 18l75 178 194 17q14 2 22 9t12 18q4 11 1.5 22.5T809-528L662-401l44 189q3 13-2 23.5T690-171q-9 7-21 8t-23-6L480-269Z",
            ),
        )
    }

    /** `gift` — kado dengan pita, dipakai untuk Gift/Giveaway Premium. */
    val Gift: ImageVector by lazy {
        materialIcon(
            name = "Gift",
            pathData = listOf(
            "M160 -660 H450 V-520 H120 V-620 Q120 -660 160 -660 Z",
            "M510 -660 H800 Q840 -660 840 -620 V-520 H510 Z",
            "M160 -480 H450 V-160 H200 Q160 -160 160 -200 Z",
            "M510 -480 H800 V-200 Q800 -160 760 -160 H510 Z",
            "M470 -670 C400 -670 300 -710 300 -770 C300 -820 360 -830 410 -800 C450 -775 470 -720 470 -670 Z",
            "M490 -670 C560 -670 660 -710 660 -770 C660 -820 600 -830 550 -800 C510 -775 490 -720 490 -670 Z",
            ),
        )
    }

    /** `shop` — tas belanja, dipakai tombol Toko di Explore. */
    val Shop: ImageVector by lazy {
        materialIcon(
            name = "Shop",
            pathData = listOf(
            "M320 -720 V-760 C320 -846 390 -880 480 -880 C570 -880 640 -846 640 -760 V-720 H580 V-760 C580 -800 540 -820 480 -820 C420 -820 380 -800 380 -760 V-720 Z",
            "M180 -680 H780 Q800 -680 802 -660 L840 -200 Q842 -160 800 -160 H160 Q118 -160 120 -200 L158 -660 Q160 -680 180 -680 Z",
            ),
        )
    }

    /** `subtitles` — Material Symbols rounded, filled. */
    val Subtitles: ImageVector by lazy {
        materialIcon(
            name = "Subtitles",
            pathData = listOf(
            "M160-160q-33 0-56.5-23.5T80-240v-480q0-33 23.5-56.5T160-800h640q33 0 56.5 23.5T880-720v480q0 33-23.5 56.5T800-160H160Zm120-160h240q17 0 28.5-11.5T560-360q0-17-11.5-28.5T520-400H280q-17 0-28.5 11.5T240-360q0 17 11.5 28.5T280-320Zm160-160h240q17 0 28.5-11.5T720-520q0-17-11.5-28.5T680-560H440q-17 0-28.5 11.5T400-520q0 17 11.5 28.5T440-480Zm-160 0q17 0 28.5-11.5T320-520q0-17-11.5-28.5T280-560q-17 0-28.5 11.5T240-520q0 17 11.5 28.5T280-480Zm400 160q17 0 28.5-11.5T720-360q0-17-11.5-28.5T680-400q-17 0-28.5 11.5T640-360q0 17 11.5 28.5T680-320Z",
            ),
        )
    }

    /** `volume_off` — Material Symbols rounded, filled. */
    val VolumeOff: ImageVector by lazy {
        materialIcon(
            name = "VolumeOff",
            pathData = listOf(
            "M671-177q-11 7-22 13t-23 11q-15 7-30.5 0T574-176q-6-15 1.5-29.5T598-227q7-3 13-6.5t12-7.5L480-368v111q0 27-24.5 37.5T412-228L280-360H160q-17 0-28.5-11.5T120-400v-160q0-17 11.5-28.5T160-600h88L84-764q-11-11-11-28t11-28q11-11 28-11t28 11l680 680q11 11 11 28t-11 28q-11 11-28 11t-28-11l-93-93Zm89-304q0-83-44-151.5T598-735q-15-7-22-21.5t-2-29.5q6-16 21.5-23t31.5 0q97 43 155 131t58 197q0 33-6 65.5T817-353q-8 22-24.5 27.5t-30.5.5q-14-5-22.5-18t-.5-30q11-26 16-52.5t5-55.5ZM591-623q33 21 51 63t18 80v10q0 5-1 10-2 13-14 17t-22-6l-51-51q-6-6-9-13.5t-3-15.5v-77q0-12 10.5-17.5t20.5.5Zm-201-59q-6-6-6-14t6-14l22-22q19-19 43.5-8.5T480-703v63q0 14-12 19t-22-5l-56-56Z",
            ),
        )
    }

    /** `volume_up` — Material Symbols rounded, filled. */
    val VolumeUp: ImageVector by lazy {
        materialIcon(
            name = "VolumeUp",
            pathData = listOf(
            "M760-481q0-83-44-151.5T598-735q-15-7-22-21.5t-2-29.5q6-16 21.5-23t31.5 0q97 43 155 131.5T840-481q0 108-58 196.5T627-153q-16 7-31.5 0T574-176q-5-15 2-29.5t22-21.5q74-34 118-102.5T760-481ZM280-360H160q-17 0-28.5-11.5T120-400v-160q0-17 11.5-28.5T160-600h120l132-132q19-19 43.5-8.5T480-703v446q0 27-24.5 37.5T412-228L280-360Zm380-120q0 42-19 79.5T591-339q-10 6-20.5.5T560-356v-250q0-12 10.5-17.5t20.5.5q31 25 50 63t19 80Z",
            ),
        )
    }

    /** `bookmark` — Material Symbols rounded, filled. Dipakai untuk tab Koleksi. */
    val Bookmark: ImageVector by lazy {
        materialIcon(
            name = "Bookmark",
            pathData = listOf(
            "M200-120v-640q0-33 23.5-56.5T280-840h400q33 0 56.5 23.5T760-760v640L480-240 200-120Z",
            ),
        )
    }

    /** `bookmark` (garis tepi saja) — tombol Simpan di halaman detail saat anime belum disimpan. */
    val BookmarkBorder: ImageVector by lazy {
        materialIcon(
            name = "BookmarkBorder",
            pathData = listOf(
            "M200-120v-640q0-33 23.5-56.5T280-840h400q33 0 56.5 23.5T760-760v640L480-240 200-120Zm80-122 200-86 200 86v-518H280v518Zm0-518h400-400Z",
            ),
        )
    }

    /** `sort` — tiga garis menyusut, tombol urutan daftar episode. */
    val Sort: ImageVector by lazy {
        materialIcon(
            name = "Sort",
            pathData = listOf(
            "M160-760h640q17 0 28.5 11.5T840-720q0 17-11.5 28.5T800-680H160q-17 0-28.5-11.5T120-720q0-17 11.5-28.5T160-760Z",
            "M160-520h400q17 0 28.5 11.5T600-480q0 17-11.5 28.5T560-440H160q-17 0-28.5-11.5T120-480q0-17 11.5-28.5T160-520Z",
            "M160-280h160q17 0 28.5 11.5T360-240q0 17-11.5 28.5T320-200H160q-17 0-28.5-11.5T120-240q0-17 11.5-28.5T160-280Z",
            ),
        )
    }

    /* ------------------------------------------------------------------ sosial & profil ---- */

    /** `person` — avatar generik / tab Profil. */
    val Person: ImageVector by lazy {
        materialIcon(
            name = "Person",
            pathData = listOf(
            "M367-527q-47-47-47-113t47-113q47-47 113-47t113 47q47 47 47 113t-47 113q-47 47-113 47t-113-47ZM160-240v-32q0-34 17.5-62.5T224-378q62-31 126-46.5T480-440q66 0 130 15.5T736-378q29 15 46.5 43.5T800-272v32q0 33-23.5 56.5T720-160H240q-33 0-56.5-23.5T160-240Z",
            ),
        )
    }

    /** `mood` — tombol stiker. */
    val Sticker: ImageVector by lazy {
        materialIcon(
            name = "Sticker",
            pathData = listOf(
            "M620-520q25 0 42.5-17.5T680-580q0-25-17.5-42.5T620-640q-25 0-42.5 17.5T560-580q0 25 17.5 42.5T620-520Zm-280 0q25 0 42.5-17.5T400-580q0-25-17.5-42.5T340-640q-25 0-42.5 17.5T280-580q0 25 17.5 42.5T340-520Zm140 260q68 0 123.5-38.5T684-400H276q25 63 80.5 101.5T480-260Zm0 180q-83 0-156-31.5T197-197q-54-54-85.5-127T80-480q0-83 31.5-156T197-763q54-54 127-85.5T480-880q83 0 156 31.5T763-763q54 54 85.5 127T880-480q0 83-31.5 156T763-197q-54 54-127 85.5T480-80Zm0-80q134 0 227-93t93-227q0-134-93-227t-227-93q-134 0-227 93t-93 227q0 134 93 227t227 93Z",
            ),
        )
    }

    /** `edit` — ikon pensil untuk tombol Edit profil. */
    val Edit: ImageVector by lazy {
        materialIcon(
            name = "Edit",
            pathData = listOf(
            "M200-200h57l391-391-57-57-391 391v57Zm-80 80v-170l528-527q12-11 26.5-17t30.5-6q16 0 31 6t26 18l55 56q12 11 17.5 26t5.5 30q0 16-5.5 30.5T817-647L290-120H120Zm640-584-56-56 56 56Zm-141 85-28-29 57 57-29-28Z",
            ),
        )
    }

    /** `account_circle` — avatar bulat. */
    val AccountCircle: ImageVector by lazy {
        materialIcon(
            name = "AccountCircle",
            pathData = listOf(
            "M234-276q51-39 114-61.5T480-360q69 0 132 22.5T726-276q35-41 54.5-93T800-480q0-133-93.5-226.5T480-800q-133 0-226.5 93.5T160-480q0 59 19.5 111t54.5 93Zm146.5-204.5Q340-521 340-580t40.5-99.5Q421-720 480-720t99.5 40.5Q620-639 620-580t-40.5 99.5Q539-440 480-440t-99.5-40.5ZM480-80q-83 0-156-31.5T197-197q-54-54-85.5-127T80-480q0-83 31.5-156T197-763q54-54 127-85.5T480-880q83 0 156 31.5T763-763q54 54 85.5 127T880-480q0 83-31.5 156T763-197q-54 54-127 85.5T480-80Z",
            ),
        )
    }

    /** `info` — tombol informasi aplikasi / anime. */
    val Info: ImageVector by lazy {
        materialIcon(
            name = "Info",
            pathData = listOf(
            "M508.5-291.5Q520-303 520-320v-160q0-17-11.5-28.5T480-520q-17 0-28.5 11.5T440-480v160q0 17 11.5 28.5T480-280q17 0 28.5-11.5Zm0-320Q520-623 520-640t-11.5-28.5Q497-680 480-680t-28.5 11.5Q440-657 440-640t11.5 28.5Q463-600 480-600t28.5-11.5ZM480-80q-83 0-156-31.5T197-197q-54-54-85.5-127T80-480q0-83 31.5-156T197-763q54-54 127-85.5T480-880q83 0 156 31.5T763-763q54 54 85.5 127T880-480q0 83-31.5 156T763-197q-54 54-127 85.5T480-80Z",
            ),
        )
    }

    /** `verified` — centang biru khusus admin. */
    val Verified: ImageVector by lazy {
        materialIcon(
            name = "Verified",
            pathData = listOf(
            "m438-452-58-57q-11-11-27.5-11T324-508q-11 11-11 28t11 28l86 86q12 12 28 12t28-12l170-170q12-12 11.5-28T636-592q-12-12-28.5-12.5T579-593L438-452ZM326-90l-58-98-110-24q-15-3-24-15.5t-7-27.5l11-113-75-86q-10-11-10-26t10-26l75-86-11-113q-2-15 7-27.5t24-15.5l110-24 58-98q8-13 22-17.5t28 1.5l104 44 104-44q14-6 28-1.5t22 17.5l58 98 110 24q15 3 24 15.5t7 27.5l-11 113 75 86q10 11 10 26t-10 26l-75 86 11 113q2 15-7 27.5T802-212l-110 24-58 98q-8 13-22 17.5T584-74l-104-44-104 44q-14 6-28 1.5T326-90Z",
            ),
        )
    }

    /** `check_circle` — penanda biasa. */
    val CheckCircle: ImageVector by lazy {
        materialIcon(
            name = "CheckCircle",
            pathData = listOf(
            "m424-408-86-86q-11-11-28-11t-28 11q-11 11-11 28t11 28l114 114q12 12 28 12t28-12l226-226q11-11 11-28t-11-28q-11-11-28-11t-28 11L424-408Zm56 328q-83 0-156-31.5T197-197q-54-54-85.5-127T80-480q0-83 31.5-156T197-763q54-54 127-85.5T480-880q83 0 156 31.5T763-763q54 54 85.5 127T880-480q0 83-31.5 156T763-197q-54 54-127 85.5T480-80Z",
            ),
        )
    }

    /** `admin_panel_settings` — lambang admin. */
    val AdminPanelSettings: ImageVector by lazy {
        materialIcon(
            name = "AdminPanelSettings",
            pathData = listOf(
            "M680-80q-83 0-141.5-58.5T480-280q0-83 58.5-141.5T680-480q83 0 141.5 58.5T880-280q0 83-58.5 141.5T680-80ZM160-516v-189q0-25 14.5-45t37.5-29l240-90q14-5 28-5t28 5l240 90q23 9 37.5 29t14.5 45v122q0 17-15 27.5t-32 5.5q-18-5-36-7.5t-37-2.5q-116 0-198 82t-82 198q0 32 7.5 62.5T429-156q9 19-5.5 34t-33.5 6q-42-22-77-54t-62-70q-43-59-67-129.5T160-516Zm562.5 218.5Q740-315 740-340t-17.5-42.5Q705-400 680-400t-42.5 17.5Q620-365 620-340t17.5 42.5Q655-280 680-280t42.5-17.5ZM680-160q25 0 47-9.5t39-27.5q5-6 4-13.5t-9-11.5q-19-9-39.5-13.5T680-240q-21 0-41.5 4.5T599-222q-8 4-9 11.5t4 13.5q17 18 39 27.5t47 9.5Z",
            ),
        )
    }

    /** `forum` — ikon komentar (dua gelembung). */
    /**
     * `forum` — Material Symbols **rounded**, filled.
     *
     * Dua gelembung yang saling menumpuk dengan sudut membulat penuh: langsung terbaca sebagai
     * percakapan, dan tidak menyisakan ujung lancip seperti varian lama yang dipakai sebelumnya.
     */
    val Forum: ImageVector by lazy {
        materialIcon(
            name = "Forum",
            pathData = listOf(
                "M280-240q-17 0-28.5-11.5T240-280v-80h520v-360h80q17 0 28.5 11.5T880-680v503q0 27-24.5 37.5T812-148l-92-92H280Zm-40-200-92 92q-19 19-43.5 8.5T80-377v-463q0-17 11.5-28.5T120-880h520q17 0 28.5 11.5T680-840v360q0 17-11.5 28.5T640-440H240Z",
            ),
        )
    }

    /** `comment` — gelembung komentar tunggal. */
    val Comment: ImageVector by lazy {
        materialIcon(
            name = "Comment",
            pathData = listOf(
            "M280-400h400q17 0 28.5-11.5T720-440q0-17-11.5-28.5T680-480H280q-17 0-28.5 11.5T240-440q0 17 11.5 28.5T280-400Zm0-120h400q17 0 28.5-11.5T720-560q0-17-11.5-28.5T680-600H280q-17 0-28.5 11.5T240-560q0 17 11.5 28.5T280-520Zm0-120h400q17 0 28.5-11.5T720-680q0-17-11.5-28.5T680-720H280q-17 0-28.5 11.5T240-680q0 17 11.5 28.5T280-640ZM160-240q-33 0-56.5-23.5T80-320v-480q0-33 23.5-56.5T160-880h640q33 0 56.5 23.5T880-800v623q0 27-24.5 37.5T812-148l-92-92H160Z",
            ),
        )
    }

    /** `reply` — balas komentar. */
    val Reply: ImageVector by lazy {
        materialIcon(
            name = "Reply",
            pathData = listOf(
            "m273-480 116 116q12 12 11.5 28T388-308q-12 11-28 11.5T332-308L148-492q-12-12-12-28t12-28l184-184q11-11 27.5-11t28.5 11q12 12 12 28.5T388-675L273-560h367q83 0 141.5 58.5T840-360v120q0 17-11.5 28.5T800-200q-17 0-28.5-11.5T760-240v-120q0-50-35-85t-85-35H273Z",
            ),
        )
    }

    /** `send` — kirim komentar. */
    val Send: ImageVector by lazy {
        materialIcon(
            name = "Send",
            pathData = listOf(
            "M176-183q-20 8-38-3.5T120-220v-180l320-80-320-80v-180q0-22 18-33.5t38-3.5l616 260q25 11 25 37t-25 37L176-183Z",
            ),
        )
    }

    /** `logout` — keluar akun. */
    val Logout: ImageVector by lazy {
        materialIcon(
            name = "Logout",
            pathData = listOf(
            "M200-120q-33 0-56.5-23.5T120-200v-560q0-33 23.5-56.5T200-840h240q17 0 28.5 11.5T480-800q0 17-11.5 28.5T440-760H200v560h240q17 0 28.5 11.5T480-160q0 17-11.5 28.5T440-120H200Zm487-320H400q-17 0-28.5-11.5T360-480q0-17 11.5-28.5T400-520h287l-75-75q-11-11-11-27t11-28q11-12 28-12.5t29 11.5l143 143q12 12 12 28t-12 28L669-309q-12 12-28.5 11.5T612-310q-11-12-10.5-28.5T613-366l74-74Z",
            ),
        )
    }

    /**
     * `add` — tanda plus.
     *
     * Dipakai sebagai tombol lampiran di chat: tanda plus adalah lambang yang sudah lazim untuk
     * "tambahkan sesuatu", jauh lebih jelas daripada ikon film yang dipakai sebelumnya.
     */
    val Plus: ImageVector by lazy {
        materialIcon(
            name = "Plus",
            pathData = listOf(
            "M440-440H200q-17 0-28.5-11.5T160-480q0-17 11.5-28.5T200-520h240v-240q0-17 11.5-28.5T480-800q17 0 28.5 11.5T520-760v240h240q17 0 28.5 11.5T800-480q0 17-11.5 28.5T760-440H520v240q0 17-11.5 28.5T480-160q-17 0-28.5-11.5T440-200v-240Z",
            ),
        )
    }

    /** `image` — bingkai gambar; dipakai sebagai penanda pesan bergambar. */
    val Image: ImageVector by lazy {
        materialIcon(
            name = "Image",
            pathData = listOf(
            "M200-120q-33 0-56.5-23.5T120-200v-560q0-33 23.5-56.5T200-840h560q33 0 56.5 23.5T840-760v560q0 33-23.5 56.5T760-120H200Zm0-80h560v-560H200v560Zm40-80h480L570-440 450-280l-90-120-120 160Z",
            ),
        )
    }

    /** `notifications` — lonceng, dipakai untuk kotak masuk (balasan komentar & chat pemilik). */
    val Notif: ImageVector by lazy {
        materialIcon(
            name = "Notif",
            pathData = listOf(
                "M480-900c-33 0-56 25-56 56v18C305-801 224-698 224-574v142c0 38-17 70-50 100-36 33-17 92 31 92h550c48 0 67-59 31-92-33-30-50-62-50-100v-142c0-124-81-227-200-252v-18c0-31-23-56-56-56Z M364-180c10 66 57 112 116 112s106-46 116-112Z",
            ),
        )
    }

    /** `more_vert` — menu titik tiga. */
    val MoreVert: ImageVector by lazy {
        materialIcon(
            name = "MoreVert",
            pathData = listOf(
            "M480-160q-33 0-56.5-23.5T400-240q0-33 23.5-56.5T480-320q33 0 56.5 23.5T560-240q0 33-23.5 56.5T480-160Zm0-240q-33 0-56.5-23.5T400-480q0-33 23.5-56.5T480-560q33 0 56.5 23.5T560-480q0 33-23.5 56.5T480-400Zm0-240q-33 0-56.5-23.5T400-720q0-33 23.5-56.5T480-800q33 0 56.5 23.5T560-720q0 33-23.5 56.5T480-640Z",
            ),
        )
    }

    /** `whatshot` — Material Symbols rounded, filled. */
    val Whatshot: ImageVector by lazy {
        materialIcon(
            name = "Whatshot",
            pathData = listOf(
            "M480-80q-100 0-183.5-44T158-242l164-164 92 77q12 10 27.5 9t26.5-12l172-172v64q0 17 11.5 28.5T680-400q17 0 28.5-11.5T720-440v-160q0-17-11.5-28.5T680-640H520q-17 0-28.5 11.5T480-600q0 17 11.5 28.5T520-560h64L438-414l-92-77q-12-10-27.5-9T292-488L116-312q-17-38-26.5-80.5T80-480q0-83 31.5-156T197-763q54-54 127-85.5T480-880q83 0 156 31.5T763-763q54 54 85.5 127T880-480q0 83-31.5 156T763-197q-54 54-127 85.5T480-80Z",
            ),
        )
    }

    /** `refresh` — Material Symbols rounded, filled. Dipakai tombol "Coba lagi" saat offline. */
    val Refresh: ImageVector by lazy {
        materialIcon(
            name = "Refresh",
            pathData = listOf(
                "M480-160q-134 0-227-93t-93-227q0-134 93-227t227-93q69 0 132 28.5T720-690v-70q0-17 11.5-28.5T760-800q17 0 28.5 11.5T800-760v200q0 17-11.5 28.5T760-520H560q-17 0-28.5-11.5T520-560q0-17 11.5-28.5T560-600h128q-32-56-87.5-88T480-720q-100 0-170 70t-70 170q0 100 70 170t170 70q68 0 124.5-34.5T692-367q8-14 22.5-19.5t29.5-.5q16 5 23 21t-1 30q-41 80-117 128t-169 48Z",
            ),
        )
    }

    /** `campaign` — Material Symbols rounded, filled. Dipakai untuk channel pengumuman. */
    val Campaign: ImageVector by lazy {
        materialIcon(
            name = "Campaign",
            pathData = listOf(
                "M840-440h-80q-17 0-28.5-11.5T720-480q0-17 11.5-28.5T760-520h80q17 0 28.5 11.5T880-480q0 17-11.5 28.5T840-440ZM664-288q10-14 26-16t30 8l64 48q14 10 16 26t-8 30q-10 14-26 16t-30-8l-64-48q-14-10-16-26t8-30Zm120-424-64 48q-14 10-30 8t-26-16q-10-14-8-30t16-26l64-48q14-10 30-8t26 16q10 14 8 30t-16 26ZM200-360h-40q-33 0-56.5-23.5T80-440v-80q0-33 23.5-56.5T160-600h160l139-84q20-12 40.5 0t20.5 35v338q0 23-20.5 35t-40.5 0l-139-84h-40v120q0 17-11.5 28.5T240-200q-17 0-28.5-11.5T200-240v-120Zm360 14v-268q27 24 43.5 58.5T620-480q0 41-16.5 75.5T560-346Z",
            ),
        )
    }

    /** `content_copy` — Material Symbols rounded, filled. Untuk aksi "Salin teks". */
    val ContentCopy: ImageVector by lazy {
        materialIcon(
            name = "ContentCopy",
            pathData = listOf(
                "M360-240q-33 0-56.5-23.5T280-320v-480q0-33 23.5-56.5T360-880h360q33 0 56.5 23.5T800-800v480q0 33-23.5 56.5T720-240H360ZM200-80q-33 0-56.5-23.5T120-160v-520q0-17 11.5-28.5T160-720q17 0 28.5 11.5T200-680v520h400q17 0 28.5 11.5T640-120q0 17-11.5 28.5T600-80H200Z",
            ),
        )
    }

    /**
     * `chat_bubble` — Material Symbols rounded, filled.
     *
     * Dipakai sebagai ikon percakapan. Sengaja bukan `forum`: bentuknya satu gelembung dengan
     * sudut membulat penuh dan tanpa ujung lancip, jadi terasa lembut saat berdiri sendiri di
     * header (ikon `forum` terlihat kaku karena dua gelembung bertumpuk dengan sudut tajam).
     */
    val ChatBubble: ImageVector by lazy {
        materialIcon(
            name = "ChatBubble",
            pathData = listOf(
                "M480-860C250-860 70-698 70-486c0 80 25 151 69 210l-45 130c-12 36 18 62 50 50l150-55c55 28 119 43 186 43 230 0 410-166 410-378S710-860 480-860Z M300-424a56 56 0 1 1 0-112a56 56 0 1 1 0 112Z M480-424a56 56 0 1 1 0-112a56 56 0 1 1 0 112Z M660-424a56 56 0 1 1 0-112a56 56 0 1 1 0 112Z",
            ),
        )
    }

    /** `groups` — Material Symbols rounded, filled. Dipakai untuk daftar orang / Chat Manager. */
    val Groups: ImageVector by lazy {
        materialIcon(
            name = "Groups",
            pathData = listOf(
                "M40-240q-17 0-28.5-11.5T0-280v-23q0-43 44-70t116-27q13 0 25 .5t23 2.5q-14 21-21 44t-7 48v65H40Zm240 0q-17 0-28.5-11.5T240-280v-25q0-32 17.5-58.5T307-410q32-20 76.5-30t96.5-10q53 0 97.5 10t76.5 30q32 20 49 46.5t17 58.5v25q0 17-11.5 28.5T680-240H280Zm500 0v-65q0-26-6.5-49T754-397q11-2 22.5-2.5t23.5-.5q72 0 116 26.5t44 70.5v23q0 17-11.5 28.5T920-240H780ZM160-440q-33 0-56.5-23.5T80-520q0-34 23.5-57t56.5-23q34 0 57 23t23 57q0 33-23 56.5T160-440Zm640 0q-33 0-56.5-23.5T720-520q0-34 23.5-57t56.5-23q34 0 57 23t23 57q0 33-23 56.5T800-440Zm-320-40q-50 0-85-35t-35-85q0-51 35-85.5t85-34.5q51 0 85.5 34.5T600-600q0 50-34.5 85T480-480Z",
            ),
        )
    }

    /** `keyboard_arrow_down` — Material Symbols rounded, filled. Untuk tombol kembali ke pesan terbaru. */
    val KeyboardArrowDown: ImageVector by lazy {
        materialIcon(
            name = "KeyboardArrowDown",
            pathData = listOf(
                "M480-345q-8 0-15-2.5t-13-8.5L268-540q-11-11-11-28t11-28q11-11 28-11t28 11l156 156 156-156q11-11 28-11t28 11q11 11 11 28t-11 28L508-356q-6 6-13 8.5t-15 2.5Z",
            ),
        )
    }
}

private fun materialIcon(name: String, pathData: List<String>): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 960f,
        viewportHeight = 960f,
    ).group(translationY = 960f) {
        pathData.forEach { d ->
            addPath(
                pathData = PathParser().parsePathString(d).toNodes(),
                fill = SolidColor(Color.White),
            )
        }
    }.build()
