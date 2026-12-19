package com.kyora.app.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import kotlinx.coroutines.delay
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.chatAksen
import com.kyora.app.ui.theme.kyoraFieldStyle
import com.kyora.app.ui.theme.safeAreaHorizontal

/** Warna polos percakapan, dipakai tombol kirim dan tab room. */
@Composable
fun gradienChat(): Brush =
    if (chatAksen() == KyoraPrimary) com.kyora.app.ui.theme.KyoraPrimaryBrush else SolidColor(chatAksen())

/** Tombol ikon bulat untuk area percakapan. */
@Composable
fun ChatIconButton(
    ikon: ImageVector,
    keterangan: String,
    onClick: () -> Unit,
    ukuran: Dp = 44.dp,
    aktif: Boolean = true,
) {
    Box(
        Modifier
            .size(ukuran)
            .clip(CircleShape)
            .background(KyoraPrimary.copy(alpha = if (aktif) 0.14f else 0.06f))
            .clickable(enabled = aktif, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            ikon,
            contentDescription = keterangan,
            // Tombol aksi ungu-biru; navigasi (kembali/tutup) tetap putih.
            tint = when {
                !aktif -> KyoraMutedForeground
                ikon == KyoraIcons.ArrowBack || ikon == KyoraIcons.Close -> KyoraForeground
                else -> KyoraPrimary
            },
            modifier = Modifier.size(ukuran * 0.45f),
        )
    }
}

/**
 * Header percakapan ringkas: kembali, avatar, nama, satu baris keterangan, dan aksi.
 * Bila [bisaSembunyi], header dapat dilipat sehingga tinggal tombol kembali dan tombol tampilkan.
 */
@Composable
fun ChatTopBar(
    judul: String,
    onBack: () -> Unit,
    subjudul: String? = null,
    onIdentitas: (() -> Unit)? = null,
    avatar: (@Composable () -> Unit)? = null,
    /** `true` = online, `false` = offline, `null` = tidak diketahui. */
    online: Boolean? = null,
    bisaSembunyi: Boolean = false,
    aksi: @Composable RowScope.() -> Unit = {},
) {
    val repo = com.kyora.app.KyoraApplication.repo
    var tersembunyi by remember { mutableStateOf(bisaSembunyi && repo.headerChatTersembunyi) }
    fun atur(sembunyi: Boolean) {
        tersembunyi = sembunyi
        repo.headerChatTersembunyi = sembunyi
    }

    val dalamPopup = LocalChatDalamPopup.current
    val dimens = com.kyora.app.ui.theme.LocalKyoraDimens.current
    val dasar = Modifier
        .fillMaxWidth()
        .then(if (dalamPopup) Modifier else Modifier.statusBarsPadding().safeAreaHorizontal())
        .padding(horizontal = if (dalamPopup) 8.dp else (dimens.chatPaddingH - 4.dp).coerceAtLeast(8.dp), vertical = 4.dp)

    if (tersembunyi) {
        Row(dasar, verticalAlignment = Alignment.CenterVertically) {
            ChatIconButton(KyoraIcons.ArrowBack, "Kembali", onBack, ukuran = 34.dp)
            Spacer(Modifier.weight(1f))
            TombolLipat("Tampilkan header", putar = 90f) { atur(false) }
        }
        return
    }

    Row(dasar, verticalAlignment = Alignment.CenterVertically) {
        ChatIconButton(KyoraIcons.ArrowBack, "Kembali", onBack, ukuran = if (dalamPopup || dimens.kompak) 34.dp else 38.dp)
        Spacer(Modifier.width(8.dp))
        Row(
            Modifier
                .weight(1f)
                // Tanpa clip: bingkai avatar (sayap/mahkota) harus tampil utuh, tidak terpotong.
                .then(if (onIdentitas != null) Modifier.clickable(onClick = onIdentitas) else Modifier),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (avatar != null) {
                avatar()
                Spacer(Modifier.width(10.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    judul,
                    color = KyoraForeground,
                    fontSize = if (dimens.kompak) 14.sp else 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val status = online?.let { if (it) "Online" else "Offline" }
                val keterangan = listOfNotNull(status, subjudul).joinToString(" · ")
                if (keterangan.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (online != null) {
                            TitikStatus(online, 7.dp)
                            Spacer(Modifier.width(5.dp))
                        }
                        Text(
                            keterangan,
                            color = KyoraMutedForeground,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
        aksi()
        if (bisaSembunyi) {
            Spacer(Modifier.width(6.dp))
            TombolLipat("Sembunyikan header", putar = -90f) { atur(true) }
        }
    }
}

/** Tombol panah atas/bawah untuk melipat header percakapan. */
@Composable
private fun TombolLipat(keterangan: String, putar: Float, onClick: () -> Unit) {
    Box(
        Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(KyoraPrimary.copy(alpha = 0.14f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            KyoraIcons.ChevronRight,
            contentDescription = keterangan,
            tint = KyoraForeground,
            modifier = Modifier.size(18.dp).rotate(putar),
        )
    }
}

/** Tampilan saat percakapan masih kosong. */
@Composable
fun ChatKosong(judul: String, keterangan: String) {
    Column(
        Modifier.fillMaxWidth().padding(top = 72.dp, start = 24.dp, end = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(76.dp)
                .clip(CircleShape)
                .background(KyoraPrimary.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                KyoraIcons.Forum,
                contentDescription = null,
                tint = KyoraPrimary,
                modifier = Modifier.size(34.dp),
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(judul, color = KyoraForeground, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(
            keterangan,
            color = KyoraMutedForeground,
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * Satu wadah untuk lampiran, kutipan balasan, dan kolom tulis: satu permukaan solid dengan garis
 * aksen, bukan tiga kotak bergaris yang bertumpuk.
 */
@Composable
fun ChatDock(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    val dimens = com.kyora.app.ui.theme.LocalKyoraDimens.current
    // Dock melayang seperti navbar: kapsul solid sedikit lebih terang dari kartu, bayangan
    // lembut (bukan garis tepi) supaya tampak mengapung di atas percakapan.
    val bentuk = RoundedCornerShape(if (dimens.kompak) 24.dp else 28.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .shadow(14.dp, bentuk, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(bentuk)
            .background(Color(0xF71C1B26))
            .padding(if (dimens.kompak) 5.dp else 6.dp),
        content = content,
    )
}

/** Panel "Membalas …" di atas kolom tulis. */
@Composable
fun ChatBalasBar(
    nama: String,
    cuplikan: String,
    adaFoto: Boolean,
    onBatal: () -> Unit,
    judul: String = "Membalas $nama",
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 6.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(chatAksen().copy(alpha = 0.14f))
            .padding(start = 10.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(chatAksen().copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (adaFoto) KyoraIcons.Image else KyoraIcons.Reply,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.9f),
                modifier = Modifier.size(15.dp),
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                judul,
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                cuplikan,
                color = KyoraMutedForeground,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        ChatIconButton(KyoraIcons.Close, "Batal", onBatal, ukuran = 32.dp)
    }
}

/** Kolom tulis: tombol lampiran, kotak teks membulat, dan tombol kirim beranimasi. */
@Composable
fun ChatKolomTulis(
    nilai: String,
    onUbah: (String) -> Unit,
    petunjuk: String,
    bisaLampir: Boolean,
    onLampir: () -> Unit,
    bisaKirim: Boolean,
    mengirim: Boolean,
    jeda: Int,
    onKirim: () -> Unit,
    /** Tombol stiker; `null` = tidak ditampilkan. */
    onStiker: (() -> Unit)? = null,
    fokus: FocusRequester? = null,
    onFokusTeks: () -> Unit = {},
    /** `false` = sembunyikan tombol lampiran (mis. Chat Clan yang hanya teks). */
    tampilLampir: Boolean = true,
) {
    val dimens = com.kyora.app.ui.theme.LocalKyoraDimens.current
    val ukuranTombol = dimens.chatTombolIkon
    val jarakTombol = if (dimens.kompak) 5.dp else 6.dp
    // Satu panel membulat: lampiran, teks, dan tombol kirim menyatu di dalamnya.
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = ukuranTombol + 8.dp)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        if (tampilLampir) {
            ChatIconButton(KyoraIcons.Image, "Lampirkan gambar", onLampir, ukuran = ukuranTombol, aktif = bisaLampir)
        }
        if (onStiker != null) {
            Spacer(Modifier.width(jarakTombol))
            ChatIconButton(KyoraIcons.Sticker, "Stiker", onStiker, ukuran = ukuranTombol)
        }
        Spacer(Modifier.width(if (tampilLampir) (if (dimens.kompak) 8.dp else 10.dp) else 6.dp))
        Box(
            Modifier
                .weight(1f)
                .heightIn(min = ukuranTombol)
                .padding(horizontal = 2.dp, vertical = 8.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (nilai.isBlank()) {
                Text(
                    petunjuk,
                    color = KyoraMutedForeground,
                    fontSize = dimens.chatInputSp,
                    lineHeight = dimens.chatInputLineHeight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = nilai,
                onValueChange = onUbah,
                textStyle = kyoraFieldStyle(KyoraForeground, dimens.chatInputSp, dimens.chatInputLineHeight),
                cursorBrush = SolidColor(chatAksen()),
                maxLines = 5,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 20.dp)
                    .then(if (fokus != null) Modifier.focusRequester(fokus) else Modifier)
                    .onFocusChanged { if (it.isFocused) onFokusTeks() },
            )
        }
        Spacer(Modifier.width(if (dimens.kompak) 6.dp else 8.dp))
        // Tombol kirim "meloncat" begitu pesannya siap.
        val skala by animateFloatAsState(
            if (bisaKirim) 1f else 0.94f,
            tween(durationMillis = 160),
            label = "skalaKirim",
        )
        val warnaKirim by animateColorAsState(
            if (bisaKirim) chatAksen() else com.kyora.app.ui.theme.KyoraSecondary,
            label = "warnaKirim",
        )
        Box(
            Modifier
                .size(ukuranTombol)
                .graphicsLayer {
                    scaleX = skala
                    scaleY = skala
                }
                .clip(CircleShape)
                .then(
                    if (bisaKirim) Modifier.background(gradienChat())
                    else Modifier.background(warnaKirim),
                )
                .clickable(enabled = bisaKirim, onClick = onKirim),
            contentAlignment = Alignment.Center,
        ) {
            when {
                mengirim -> KyoraFaceLoadingRing(size = ukuranTombol * 0.7f)
                jeda > 0 -> Text(
                    "$jeda",
                    color = KyoraMutedForeground,
                    fontSize = if (dimens.kompak) 12.sp else 13.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                )
                else -> Icon(
                    KyoraIcons.Send,
                    contentDescription = "Kirim",
                    tint = if (bisaKirim) Color.White else KyoraMutedForeground,
                    modifier = Modifier.size(ukuranTombol * 0.48f),
                )
            }
        }
    }
}


/**
 * Tinggi tumpukan bawah (Mini Player + jarak) yang menutupi layar. Diisi oleh MainActivity;
 * layar chat memakainya supaya kolom tulis tidak tertutup mini player.
 */
object RuangBawah {
    var mini by androidx.compose.runtime.mutableStateOf(0.dp)

    /**
     * Tinggi kolom tulis layar chat (tanpa inset keyboard/navbar). Diisi oleh [ukurKolomTulis];
     * MainActivity memakainya untuk menaruh Mini Player **tepat di atas kolom tulis**, bukan di
     * bawahnya.
     */
    var kolomChat by androidx.compose.runtime.mutableStateOf(0.dp)
}

/**
 * Melaporkan tinggi kolom tulis ke [RuangBawah.kolomChat] dan meresetnya saat layar chat ditutup.
 * Dipasang SETELAH [insetChatBawah] supaya inset keyboard/navbar tidak ikut terhitung.
 */
@Composable
fun Modifier.ukurKolomTulis(): Modifier {
    if (LocalChatDalamPopup.current) return this
    val density = androidx.compose.ui.platform.LocalDensity.current
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose { RuangBawah.kolomChat = 0.dp }
    }
    return this.onSizeChanged { ukuran ->
        RuangBawah.kolomChat = with(density) { ukuran.height.toDp() }
    }
}

/**
 * `true` bila layar chat sedang disematkan di dalam popup chat mengambang. Popup sudah mengatur
 * sendiri jarak keyboard/navbar/Mini Player di sekelilingnya, jadi [insetChatBawah] tidak boleh
 * menambahkannya lagi (kalau tidak, ada ruang kosong ganda di bawah kolom tulis).
 */
val LocalChatDalamPopup = androidx.compose.runtime.compositionLocalOf { false }

/** Inset bawah layar chat: keyboard atau navbar, ditambah tinggi Mini Player. */
@Composable
fun Modifier.insetChatBawah(panelStiker: Boolean = false): Modifier {
    if (LocalChatDalamPopup.current) return this
    val ime = androidx.compose.foundation.layout.WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val nav = androidx.compose.foundation.layout.WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    // Mini Player kini duduk DI ATAS kolom tulis (lihat MainActivity), jadi kolom tulis tidak lagi
    // menyisakan ruang untuknya: ia langsung menempel di atas keyboard/navbar.
    // Saat panel stiker terbuka, panel itulah yang menempati tempat keyboard.
    return this
        .safeAreaHorizontal()
        .padding(bottom = if (panelStiker) nav else maxOf(ime, nav))
}


/** Titik status: hijau berdenyut = online, merah = offline. */
@Composable
fun TitikStatus(online: Boolean, ukuran: androidx.compose.ui.unit.Dp = 8.dp) {
    val warna = if (online) Color(0xFF22C55E) else Color(0xFFEF4444)
    val denyut by androidx.compose.animation.core.rememberInfiniteTransition(label = "titikStatus").animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            androidx.compose.animation.core.tween(900),
            androidx.compose.animation.core.RepeatMode.Reverse,
        ),
        label = "denyutTitik",
    )
    Box(Modifier.size(ukuran).background(warna.copy(alpha = if (online) denyut else 1f), CircleShape))
}

/**
 * Titik status di pojok kanan bawah avatar (dipakai di Chat Manager dan Chat Global).
 * Membaca [com.kyora.app.data.Kehadiran]; kalau status orangnya belum diketahui, tidak digambar.
 * Dipasang di dalam `Box` yang membungkus avatar.
 */
@Composable
fun androidx.compose.foundation.layout.BoxScope.TitikStatusAvatar(
    userId: String,
    ukuran: androidx.compose.ui.unit.Dp = 10.dp,
    latar: Color = com.kyora.app.ui.theme.KyoraCard,
) {
    val online = com.kyora.app.data.Kehadiran[userId] ?: return
    Box(
        Modifier
            .align(androidx.compose.ui.Alignment.BottomEnd)
            .background(latar, CircleShape)
            .padding(2.dp),
    ) {
        TitikStatus(online, ukuran)
    }
}

/**
 * Tombol bulat mengambang untuk kembali ke pesan paling bawah saat pengguna menggulir ke atas.
 * Dipisah ke fungsi tingkat atas supaya pemanggilan di dalam `Box` yang berada di dalam `Column`
 * tidak bentrok dengan receiver implisit `ColumnScope.AnimatedVisibility` (dipakai di ChatScreen,
 * GlobalChatScreen, dan FloatingChatPopup).
 */
@Composable
fun ChatScrollBottomButton(
    visible: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 38.dp,
    onClick: () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(160)) + scaleIn(tween(160), initialScale = 0.8f),
        exit = fadeOut(tween(130)) + scaleOut(tween(130), targetScale = 0.8f),
        modifier = modifier,
    ) {
        Box(
            Modifier
                .size(size)
                .shadow(10.dp, CircleShape, ambientColor = Color.Black, spotColor = Color.Black)
                .clip(CircleShape)
                .background(com.kyora.app.ui.theme.KacaDialog)
                .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                KyoraIcons.KeyboardArrowDown,
                contentDescription = "Ke pesan terbaru",
                tint = KyoraForeground,
                modifier = Modifier.size(size * 0.53f),
            )
        }
    }
}

/** Tinggi keyboard terakhir (dp, tanpa navbar), dipakai bersama semua layar chat. */
private var tinggiKeyboard by mutableFloatStateOf(280f)

/** Keadaan panel stiker yang bergantian tempat dengan keyboard. */
class PanelStikerState(
    val terbuka: Boolean,
    val tinggi: Dp,
    val fokus: FocusRequester,
    val alih: () -> Unit,
    /** Dipanggil saat kolom teks diketuk: panel bertahan sampai keyboard selesai naik. */
    val keKeyboard: () -> Unit,
    val tutup: () -> Unit,
)

@Composable
fun rememberPanelStiker(): PanelStikerState {
    val density = LocalDensity.current
    val keyboard = LocalSoftwareKeyboardController.current
    val fokusManager = LocalFocusManager.current
    val fokus = remember { FocusRequester() }
    var terbuka by remember { mutableStateOf(false) }
    var menungguKeyboard by remember { mutableStateOf(false) }
    val ime = with(density) { WindowInsets.ime.getBottom(density).toDp() }
    val nav = with(density) { WindowInsets.navigationBars.getBottom(density).toDp() }
    LaunchedEffect(ime) {
        if (!terbuka && ime > 200.dp) {
            // Tunggu animasi keyboard selesai supaya yang tercatat tinggi penuhnya.
            delay(300)
            tinggiKeyboard = (ime - nav).value
        }
    }
    LaunchedEffect(menungguKeyboard) {
        if (menungguKeyboard) {
            delay(350)
            terbuka = false
            menungguKeyboard = false
        }
    }
    BackHandler(enabled = terbuka) { terbuka = false }
    val tinggiLayarDp = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp
    val tinggiPanelMaks = (tinggiLayarDp * 0.40f).coerceIn(180f, 320f)
    val tinggiPanel = tinggiKeyboard.coerceIn(180f, tinggiPanelMaks).dp
    return PanelStikerState(
        terbuka = terbuka,
        tinggi = tinggiPanel,
        fokus = fokus,
        alih = {
            if (terbuka) {
                menungguKeyboard = true
                fokus.requestFocus()
                keyboard?.show()
            } else {
                terbuka = true
                keyboard?.hide()
                // Fokus dilepas supaya mengetuk kolom teks memunculkan keyboard lagi.
                fokusManager.clearFocus()
            }
        },
        keKeyboard = { if (terbuka) menungguKeyboard = true },
        tutup = {
            terbuka = false
            menungguKeyboard = false
        },
    )
}
