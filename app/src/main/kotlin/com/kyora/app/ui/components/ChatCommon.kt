// `combinedClickable` (tekan lama pada pesan) masih ditandai eksperimental di Compose Foundation.
// Opt-in ini disengaja: API-nya stabil dipakai dan tidak ada penggantinya untuk "tekan lama".
@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.kyora.app.ui.components

import androidx.compose.foundation.layout.FlowRow
import com.kyora.app.ui.theme.KyoraGold
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.animation.AnimatedVisibility
import com.kyora.app.data.KyoraCloud
import com.kyora.app.data.ImageUpload
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.key
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Animatable
import android.net.Uri
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kyora.app.data.UserRole
import com.kyora.app.data.censorImageBody
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraAdminBadge
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraChatAccent
import com.kyora.app.ui.theme.KyoraChatFrom
import com.kyora.app.ui.theme.chatDari
import com.kyora.app.ui.theme.chatAksen
import com.kyora.app.ui.theme.KyoraChatTo
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraRose
import com.kyora.app.ui.theme.LocalKyoraDimens
import com.kyora.app.ui.theme.TemaChat
import com.kyora.app.ui.theme.temaChat

/* ════════════════════════════════════════════════════════════════════════════════════════════
 *  Komponen bersama untuk percakapan.
 *
 *  Dipakai **dua layar** — chat pribadi (ChatScreen) dan Chat Global (GlobalChatScreen) — supaya
 *  keduanya berperilaku persis sama: gelembung kiri/kanan, geser untuk balas, tekan lama untuk
 *  daftar aksi, kutipan yang bisa ditekan, dan foto yang bisa digeser.
 * ════════════════════════════════════════════════════════════════════════════════════════════ */

/** Lampiran yang belum dikirim (masih di atas kolom tulis). */
data class Lampiran(
    val uri: Uri,
    val ukuran: Long,
    val progres: Float = 0f,
    val selesai: Boolean = false,
    val error: String? = null,
    /** Alamat hasil unggah; `null` selama belum selesai. */
    val url: String? = null,
    /** Dinaikkan untuk mengulang unggahan yang gagal. */
    val percobaan: Int = 0,
)

/**
 * Mengunggah setiap lampiran begitu dipilih, dengan pembersihan pintar:
 *  • Bila lampiran dibuang saat unggahan baru saja selesai, berkas di server langsung dihapus.
 *  • Bila pengguna meninggalkan layar sebelum menekan Kirim, semua lampiran yang belum terkirim
 *    otomatis ikut dihapus dari server.
 */
@Composable
fun UnggahOtomatis(
    lampiran: SnapshotStateList<Lampiran>,
    cloud: KyoraCloud,
    jenis: String = "lain",
) {
    val context = LocalContext.current
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose {
            val batal = lampiran.mapNotNull { it.url }
            if (batal.isNotEmpty()) ImageUpload.hapusSemuaDiLatar(cloud, batal)
        }
    }
    lampiran.forEach { item ->
        key(item.uri, item.percobaan) {
            LaunchedEffect(Unit) {
                fun ubah(aksi: (Lampiran) -> Lampiran): Boolean {
                    val i = lampiran.indexOfFirst { it.uri == item.uri }
                    if (i < 0) return false
                    lampiran[i] = aksi(lampiran[i])
                    return true
                }
                if (item.url != null) return@LaunchedEffect
                ImageUpload.upload(context, item.uri, cloud, jenis = jenis) { p -> ubah { it.copy(progres = p) } }
                    .onSuccess { u ->
                        // Jika lampiran sudah dibuang pengguna selagi unggahan berlangsung, langsung hapus di server.
                        if (!ubah { it.copy(progres = 1f, selesai = true, url = u) }) {
                            ImageUpload.hapusDiLatar(cloud, u)
                        }
                    }
                    .onFailure { e -> ubah { it.copy(error = e.message ?: "Gagal") } }
            }
        }
    }
}

fun ulangiUnggah(lampiran: SnapshotStateList<Lampiran>, item: Lampiran) {
    val i = lampiran.indexOfFirst { it.uri == item.uri }
    if (i >= 0) lampiran[i] = lampiran[i].copy(error = null, progres = 0f, percobaan = item.percobaan + 1)
}

/** Buang satu lampiran sebelum dikirim dan langsung hapus berkasnya dari server. */
fun hapusLampiran(lampiran: SnapshotStateList<Lampiran>, item: Lampiran, cloud: KyoraCloud) {
    lampiran.remove(item)
    item.url?.let { ImageUpload.hapusDiLatar(cloud, it) }
}

/** Kosongkan seluruh lampiran batal kirim dan hapus berkasnya di server sekaligus. */
fun bersihkanLampiran(lampiran: SnapshotStateList<Lampiran>, cloud: KyoraCloud) {
    val urls = lampiran.mapNotNull { it.url }
    lampiran.clear()
    if (urls.isNotEmpty()) ImageUpload.hapusSemuaDiLatar(cloud, urls)
}

/** Ganti foto sebuah lampiran (hasil potong); berkas lama di server langsung dihapus, lalu [UnggahOtomatis] mengunggah yang baru. */
fun gantiLampiran(lampiran: SnapshotStateList<Lampiran>, item: Lampiran, uri: Uri, cloud: KyoraCloud? = null) {
    val i = lampiran.indexOfFirst { it.uri == item.uri }
    if (i >= 0) {
        val urlLama = lampiran[i].url
        lampiran[i] = Lampiran(uri = uri, ukuran = java.io.File(uri.path.orEmpty()).length())
        if (cloud != null && urlLama != null) ImageUpload.hapusDiLatar(cloud, urlLama)
    }
}

/**
 * Pratinjau lampiran di atas kolom tulis: cincin kemajuan selama diunggah, centang saat siap,
 * ketuk untuk mengulang bila gagal, dan tombol buang.
 */
@Composable
fun LampiranPreview(
    item: Lampiran,
    onRemove: () -> Unit,
    onUlang: () -> Unit = {},
    onCrop: (Uri) -> Unit = {},
) {
    var lihat by remember(item.uri) { mutableStateOf(false) }
    if (lihat) {
        // Memotong baru bisa setelah unggahan selesai; hasil potongan diunggah ulang otomatis.
        PratinjauFoto(item.uri, onTutup = { lihat = false }, onCrop = if (item.url != null) onCrop else null)
    }
    val progres by animateFloatAsState(item.progres, tween(300), label = "progresUnggah")
    Box(
        Modifier
            .size(86.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(com.kyora.app.ui.theme.KyoraCard)
            .clickable { lihat = true },
    ) {
        AsyncImage(
            model = item.uri,
            contentDescription = "Lampiran",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        if (item.url == null) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.55f))
                    .clickable(enabled = item.error != null, onClick = onUlang),
                contentAlignment = Alignment.Center,
            ) {
                if (item.error != null) {
                    Text("Ulangi", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                } else {
                    Canvas(Modifier.size(40.dp)) {
                        val tebal = Stroke(4.dp.toPx(), cap = StrokeCap.Round)
                        drawCircle(Color.White.copy(alpha = 0.25f), style = tebal)
                        drawArc(Color.White, -90f, 360f * progres, false, style = tebal)
                    }
                    Text(
                        "${(progres * 100).toInt()}%",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        } else {
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(5.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(chatAksen()),
                contentAlignment = Alignment.Center,
            ) {
                Icon(KyoraIcons.CheckCircle, "Siap dikirim", tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }

        Box(
            Modifier
                .align(Alignment.TopEnd)
                .padding(4.dp)
                .size(24.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.66f))
                .clickable { onRemove() },
            contentAlignment = Alignment.Center,
        ) {
            Icon(KyoraIcons.Close, "Buang lampiran", tint = Color.White, modifier = Modifier.size(13.dp))
        }
    }
}

/**
 * Satu gelembung pesan.
 *
 * Yang membuatnya dipakai bersama: semua perilaku percakapan ada di sini, jadi chat pribadi dan
 * Chat Global tidak bisa "berbeda rasa". Parameternya sengaja datar (bukan model pesan tertentu)
 * supaya kedua layar bisa memakainya tanpa saling bergantung pada tipe model masing-masing.
 *
 * Perilaku:
 *  • **Geser kiri/kanan** → membalas pesan ini (berlaku juga untuk pesan sendiri).
 *  • **Tekan lama** → daftar aksi: Balas, Salin teks, Hapus (kalau berhak).
 *  • **Kutipan yang dibalas bisa ditekan** → layar menggulir ke pesan aslinya dan menyorotnya.
 *  • **Foto**: gelembung mengikuti lebar foto ([FOTO_LEBAR]); dua gambar atau lebih menjadi
 *    satu carousel yang digeser, bukan beberapa pesan.
 *  • **Keterangan** menyatu di bawah foto, di dalam gelembung yang sama.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun ChatBubble(
    pesanId: String,
    authorId: String,
    authorName: String,
    authorAvatar: String?,
    authorRole: UserRole,
    images: List<String>,
    caption: String,
    createdAt: Long,
    dariAku: Boolean,
    authorTag: String = "",
    authorIsDeveloper: Boolean = false,
    authorIsOwner: Boolean = false,
    /** Gaya pita tag DEVELOPER milik pengirim (dipilih Developer di pengaturan profil). */
    authorDevTagStyle: String = "",
    authorAdminTagStyle: String = "",
    /** Bingkai foto profil pengirim (khusus Developer & admin). */
    authorFrameStyle: String = "",
    /** ID publik pengirim — tampil kecil di samping nama. */
    authorPublicId: String = "",
    /** Tema obrolan aktif — mengubah warna gradien gelembung pesan sendiri. */
    tema: TemaChat = temaChat(null),
    deleted: Boolean = false,
    deletedLabel: String = "Pesan dihapus",
    replyId: String = "",
    /** Nama penulis pesan yang dibalas; kosong bila pesannya tidak ada di daftar. */
    replyName: String = "",
    /** Cuplikan pesan yang dibalas (teksnya). Kosong = tidak ada kutipan. */
    replyPreview: String = "",
    /** Benar bila pesan yang dibalas berupa foto → kutipan menampilkan ikon, bukan gambarnya. */
    replyIsFoto: Boolean = false,
    /** Pesan ini sedang disorot (setelah kutipan diketuk). */
    tersorot: Boolean = false,
    /** Token penanda untuk memicu ulang animasi sorotan bila kutipan yang sama diketuk lagi. */
    sorotToken: Int = 0,
    /**
     * Tampilkan avatar + nama pengirim.
     *
     * Pesan beruntun dari orang yang sama hanya menampilkan identitasnya sekali — begitu kebiasaan
     * di aplikasi percakapan, dan daftar jadi jauh lebih tenang dibaca.
     */
    tampilkanIdentitas: Boolean = true,
    onReply: () -> Unit = {},
    onOpenImage: (String) -> Unit = {},
    onOpenAuthor: () -> Unit = {},
    onOpenQuoted: (String) -> Unit = {},
    onDelete: (() -> Unit)? = null,
    sticker: String = "",
    edited: Boolean = false,
    onEdit: (() -> Unit)? = null,
    /** Pesan gift: kartunya menggantikan isi gelembung. */
    isiGift: (@Composable () -> Unit)? = null,
    /** Lencana tambahan di baris badge pengirim (mis. peran Leader/Officer di Chat Clan). */
    lencanaTambahan: (@Composable () -> Unit)? = null,
    /** `false` = pesan tidak bisa dibalas: gestur geser dan aksi "Balas" dimatikan (Chat Clan). */
    bisaBalas: Boolean = true,
) {
    val adaStiker = sticker.isNotBlank() && !deleted
    val context = LocalContext.current
    val bentuk = RoundedCornerShape(
        topStart = if (dariAku) 22.dp else 6.dp,
        topEnd = 22.dp,
        bottomStart = 22.dp,
        bottomEnd = if (dariAku) 6.dp else 22.dp,
    )
    val adaGambar = images.isNotEmpty()
    // Pengaman terakhir: apa pun yang sampai ke sini, alamat gambar tidak boleh tampil sebagai
    // teks. Jadi walau pengirimnya aplikasi versi lama atau penandanya berbeda, tetap aman.
    val captionAman = censorImageBody(caption)
    val kutipanAman = censorImageBody(replyPreview)

    // Geser untuk membalas.
    var geser by remember(pesanId) { mutableFloatStateOf(0f) }
    var menu by remember(pesanId) { mutableStateOf(false) }
    val batasGeser = with(LocalDensity.current) { 92.dp.toPx() }
    val papanKlip = LocalClipboardManager.current

    // Sorotan pesan yang dibalas (setelah kutipannya diketuk): gelembung membal, cincin
    // memancar beberapa kali, dan penanda "Pesan yang dibalas".
    val loncat = remember(pesanId) { Animatable(1f) }
    val pancar = remember(pesanId) { Animatable(1f) }
    val nyala by animateFloatAsState(if (tersorot) 1f else 0f, tween(260), label = "nyalaSorot")
    LaunchedEffect(tersorot, sorotToken) {
        if (!tersorot) {
            loncat.snapTo(1f)
            pancar.snapTo(1f)
            return@LaunchedEffect
        }
        // Beri waktu daftar selesai menggulir.
        loncat.animateTo(1.09f, tween(160))
        loncat.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = 380f))
        repeat(3) {
            pancar.snapTo(0f)
            pancar.animateTo(1f, tween(620))
        }
    }
    // Sorotan kutipan memakai PUTIH, bukan kuning: putih adalah warna "penanda" netral di
    // seluruh tema Kyora, jadi tidak bertabrakan dengan aksen yang dipilih pengguna.
    val warnaSorot = Color.White

    // Pesan yang baru tiba masuk dengan pegas lembut; pesan lama langsung tampil.
    val baru = remember(pesanId) {
        pesanId.startsWith("lokal-") ||
            (!dariAku && System.currentTimeMillis() - createdAt < 15_000)
    }
    val masuk = remember(pesanId) { Animatable(if (baru) 0f else 1f) }
    LaunchedEffect(pesanId) {
        masuk.animateTo(1f, spring(dampingRatio = 0.68f, stiffness = 340f))
    }

    val dimens = LocalKyoraDimens.current
    val avatarSize = dimens.chatAvatar
    val avatarSlotWidth = dimens.chatAvatarSlot
    val marginLawan = dimens.chatMarginLawan

    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val ruangGelembung = (maxWidth - avatarSlotWidth - 2.dp - marginLawan).coerceAtLeast(160.dp)
        val lebarMaksGelembung = if (dimens.chatGelembungMaks != Dp.Unspecified) {
            minOf(ruangGelembung, dimens.chatGelembungMaks)
        } else ruangGelembung
        val lebarFoto = minOf(dimens.chatFotoMaks, (lebarMaksGelembung - 8.dp).coerceAtLeast(140.dp))
        val lebarKutipanMaks = minOf(
            if (adaStiker) 150.dp else dimens.chatKutipanMaks,
            (lebarMaksGelembung - dimens.chatGelembungPadH * 2).coerceAtLeast(120.dp),
        )
        val lebarGiftMaks = minOf(
            dimens.chatGiftMaks,
            (lebarMaksGelembung - dimens.chatGelembungPadH * 2).coerceAtLeast(160.dp),
        )

    Row(
        Modifier
            .fillMaxWidth()
            .graphicsLayer {
                val v = masuk.value
                alpha = v.coerceIn(0f, 1f)
                scaleX = 0.85f + 0.15f * v
                scaleY = 0.85f + 0.15f * v
                translationY = (1f - v) * 16.dp.toPx()
                transformOrigin = TransformOrigin(if (dariAku) 1f else 0f, 1f)
            },
        horizontalArrangement = if (dariAku) Arrangement.End else Arrangement.Start,
        // Sejajar KE ATAS: foto profil berada di baris yang sama dengan nama pengirim dan
        // pangkal gelembung. Dulu `Alignment.Bottom` membuat foto turun sampai sejajar dengan
        // stempel waktu di bawah — terlihat "tidak sejajar" dengan pesannya.
        verticalAlignment = Alignment.Top,
    ) {
        // Foto profil: di kiri untuk lawan bicara, dicerminkan ke kanan untuk pesan sendiri.
        val fotoProfil: @Composable () -> Unit = {
            if (tampilkanIdentitas) {
                // Lebar tetap selebar avatar berbingkai supaya semua gelembung sejajar.
                // Tidak ada clip di sini: bingkai (sayap, mahkota) harus tampil utuh.
                Box(Modifier.width(avatarSlotWidth), contentAlignment = Alignment.TopCenter) {
                    Box(
                        Modifier
                            .padding(top = 4.dp)
                            .clickable(
                                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                indication = null,
                            ) { onOpenAuthor() },
                    ) {
                        Box {
                            UserAvatar(
                                authorAvatar,
                                authorName,
                                size = avatarSize,
                                userId = authorId,
                                // Bingkai hanya digambar bila memang dipakai; catatan bersama
                                // (termasuk "tanpa bingkai") menang atas data baris yang basi.
                                frameStyle = kodeBingkaiUntuk(authorId, authorFrameStyle),
                            )
                            TitikStatusAvatar(
                                authorId,
                                ukuran = if (dimens.kompak) 9.dp else 10.dp,
                                latar = com.kyora.app.ui.theme.KyoraBackground,
                            )
                        }
                    }
                }
            } else {
                // Ruang kosong selebar avatar supaya semua gelembung tetap sejajar.
                Spacer(Modifier.width(avatarSlotWidth))
            }
        }

        if (!dariAku) {
            fotoProfil()
            Spacer(Modifier.width(2.dp))
        }

        Column(
            Modifier
                .weight(1f)
                .padding(start = if (dariAku) marginLawan else 0.dp, end = if (dariAku) 0.dp else marginLawan),
            horizontalAlignment = if (dariAku) Alignment.End else Alignment.Start,
        ) {
            AnimatedVisibility(tersorot) {
                Row(
                    Modifier
                        .padding(bottom = 6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(warnaSorot.copy(alpha = 0.12f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        KyoraIcons.Reply,
                        contentDescription = null,
                        tint = warnaSorot,
                        modifier = Modifier.size(12.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        "Pesan yang dibalas",
                        color = warnaSorot,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            // Pembungkus gestur: geser ke kiri/kanan untuk membalas pesan ini.
            Box(
                Modifier
                    .widthIn(max = lebarMaksGelembung)
                    .graphicsLayer {
                        scaleX = loncat.value
                        scaleY = loncat.value
                        transformOrigin = TransformOrigin(if (dariAku) 1f else 0f, 0.5f)
                    }
                    .drawWithContent {
                        drawContent()
                        if (nyala > 0f) {
                            val sudut = CornerRadius(22.dp.toPx())
                            drawRoundRect(
                                warnaSorot.copy(alpha = nyala),
                                cornerRadius = sudut,
                                style = Stroke(2.5.dp.toPx()),
                            )
                            val p = pancar.value
                            if (p < 1f) {
                                val lebar = 12.dp.toPx() * p
                                drawRoundRect(
                                    warnaSorot.copy(alpha = (1f - p) * 0.8f),
                                    topLeft = Offset(-lebar, -lebar),
                                    size = Size(size.width + lebar * 2, size.height + lebar * 2),
                                    cornerRadius = CornerRadius(22.dp.toPx() + lebar),
                                    style = Stroke(3.dp.toPx()),
                                )
                            }
                        }
                    }
                    .pointerInput(pesanId, bisaBalas) {
                        if (!bisaBalas) return@pointerInput
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                if (kotlin.math.abs(geser) > batasGeser * 0.45f) onReply()
                                geser = 0f
                            },
                            onDragCancel = { geser = 0f },
                        ) { _, delta ->
                            geser = (geser + delta).coerceIn(-batasGeser, batasGeser)
                        }
                    },
            ) {
                val alfaBalas = (kotlin.math.abs(geser) / batasGeser).coerceIn(0f, 1f)
                if (alfaBalas > 0.04f) {
                    // Ikon duduk di LUAR gelembung, mengisi celah yang terbuka saat digeser,
                    // jadi tidak menimpa teks atau stiker.
                    Box(
                        Modifier
                            .align(if (geser > 0) Alignment.CenterStart else Alignment.CenterEnd)
                            .graphicsLayer {
                                translationX = geser * 0.32f + (if (geser > 0) -32.dp.toPx() else 32.dp.toPx())
                                alpha = (alfaBalas * 2f).coerceAtMost(1f)
                                val skala = 0.7f + 0.3f * (alfaBalas / 0.45f).coerceAtMost(1f)
                                scaleX = skala
                                scaleY = skala
                            }
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(chatAksen().copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            KyoraIcons.Reply,
                            contentDescription = null,
                            tint = chatAksen(),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                Box(
                    Modifier
                        // Bayangan lembut ditempatkan SEBELUM clip: kalau sesudahnya, bayangannya
                        // ikut terpotong dan tidak terlihat. Urutan ini yang membuat gelembung
                        // benar-benar tampak mengapung di atas latar hitam.
                        .graphicsLayer { translationX = geser * 0.32f }
                        .clip(bentuk)
                        .combinedClickable(
                            onClick = { },
                            onLongClick = { menu = true },
                        )
                        // Warna sama untuk semua pengirim, tanpa garis tepi.
                        // Stiker tampil lepas, tanpa gelembung.
                        .background(if (adaStiker && !tampilkanIdentitas) Color.Transparent else KyoraCard)
                        .padding(
                            horizontal = if (adaStiker && !tampilkanIdentitas) 0.dp else if (adaGambar) 4.dp else dimens.chatGelembungPadH,
                            vertical = if (adaStiker && !tampilkanIdentitas) 0.dp else if (adaGambar) 4.dp else dimens.chatGelembungPadV,
                        ),
                ) {
                    Column(
                        if (adaGambar && !deleted) Modifier.width(lebarFoto) else Modifier,
                        // Isi gelembung selalu rata kiri: kutipan, identitas, lalu pesan.
                        horizontalAlignment = Alignment.Start,
                    ) {
                        // Kutipan pesan yang dibalas — bisa diketuk untuk melompat ke aslinya.
                        if (replyId.isNotBlank()) {
                            // Sengaja TANPA `fillMaxWidth`: dulu baris kutipan memaksa gelembung
                            // menjadi selebar kolom, sehingga pesan pendek ("oke") tampil sebagai
                            // kotak lebar. Sekarang gelembung mengikuti isi terpanjangnya.
                            Row(
                                Modifier
                                    .padding(bottom = if (adaGambar) 6.dp else 8.dp)
                                    // Lebar kutipan dibatasi secara adaptif supaya balasan panjang
                                    // tidak melebarkan gelembung / mendorong stiker ke tengah.
                                    .widthIn(max = lebarKutipanMaks)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(com.kyora.app.ui.theme.KyoraSecondary)
                                    .clickable { onOpenQuoted(replyId) }
                                    .padding(horizontal = 9.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    Modifier
                                        .width(3.dp)
                                        .height(if (replyName.isNotBlank()) 32.dp else 22.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(com.kyora.app.ui.theme.KyoraPrimary),
                                )
                                Spacer(Modifier.width(8.dp))
                                // Kalau yang dibalas sebuah foto, tampilkan IKON — bukan
                                // gambarnya, supaya kutipan tetap ringkas.
                                if (replyIsFoto) {
                                    Icon(
                                        KyoraIcons.BrokenImage,
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.85f),
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                }
                                Column {
                                    if (replyName.isNotBlank()) {
                                        Text(
                                            replyName,
                                            color = com.kyora.app.ui.theme.KyoraForeground,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Text(
                                        if (replyIsFoto && kutipanAman.isBlank()) "Foto"
                                        else kutipanAman.ifBlank { "Pesan" }.replace('\n', ' ').let {
                                            if (it.length > 32) it.take(32).trimEnd() + ".." else it
                                        },
                                        color = Color.White.copy(alpha = 0.7f),
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }

                        if (tampilkanIdentitas) {
                            Column(
                                Modifier
                                    .padding(horizontal = if (adaGambar) 7.dp else 0.dp)
                                    .padding(bottom = 5.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { onOpenAuthor() },
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    NamaBercentang(
                                        name = authorName,
                                        centang = warnaCentang(authorIsOwner, authorRole, authorTag, authorDevTagStyle, authorAdminTagStyle, authorId),
                                        // Nama pengirim selalu putih (bukan warna aksen/ungu).
                                        color = com.kyora.app.ui.theme.KyoraForeground,
                                        fontSize = dimens.chatUsernameSp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    if (authorPublicId.isNotBlank()) {
                                        Spacer(Modifier.width(6.dp))
                                        KyoraIdChip(authorPublicId, fontSize = dimens.chatIdSp)
                                    }
                                }
                                val tambahanLuar = lencanaTambahan
                                LencanaPeran(
                                    isOwner = authorIsOwner,
                                    role = authorRole,
                                    tag = authorTag,
                                    devTagStyle = authorDevTagStyle,
                                    adminTagStyle = authorAdminTagStyle,
                                    userId = authorId,
                                    fontSize = dimens.chatBadgeSp,
                                    jarakAwal = 0.dp,
                                    // Urutan: tag peran → clan → (lencana tambahan, mis. Leader) → level.
                                    // Masing-masing masuk item FlowRow terpisah agar turun baris rapi.
                                    lencanaTambahan = tambahanLuar,
                                    lencanaKedua = { LevelChip(authorId, fontSize = dimens.chatBadgeSp) },
                                )
                            }
                        }

                        if (deleted) {
                            Text(
                                deletedLabel,
                                color = KyoraMutedForeground,
                                fontSize = dimens.chatBodySp,
                                fontWeight = FontWeight.Medium,
                            )
                        } else if (isiGift != null) {
                            Box(Modifier.widthIn(min = 180.dp, max = lebarGiftMaks).fillMaxWidth()) { isiGift() }
                        } else if (adaStiker && stikerVideo(sticker)) {
                            VideoStiker(sticker, Modifier.size(dimens.chatStikerVideo))
                        } else if (adaStiker) {
                            AsyncImage(
                                model = sticker,
                                contentDescription = "Stiker dari $authorName",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(dimens.chatStiker).clip(RoundedCornerShape(18.dp)),
                            )
                        } else {
                            if (images.size == 1) {
                                FotoPesan(
                                    url = images.first(),
                                    keterangan = "Gambar dari $authorName",
                                    onOpen = { onOpenImage(images.first()) },
                                    onLongPress = { menu = true },
                                )
                            } else if (images.size > 1) {
                                // Lebih dari satu gambar = satu carousel yang digeser, bukan
                                // beberapa pesan terpisah.
                                val pager = rememberPagerState(pageCount = { images.size })
                                Box {
                                    HorizontalPager(
                                        state = pager,
                                        pageSpacing = 6.dp,
                                    ) { halaman ->
                                        FotoPesan(
                                            url = images[halaman],
                                            keterangan = "Gambar ${halaman + 1} dari ${images.size}",
                                            onOpen = { onOpenImage(images[halaman]) },
                                            onLongPress = { menu = true },
                                            rasioTetap = 1f,
                                        )
                                    }
                                    Box(
                                        Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(8.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(Color.Black.copy(alpha = 0.55f))
                                            .padding(horizontal = 7.dp, vertical = 2.dp),
                                    ) {
                                        Text(
                                            "${pager.currentPage + 1}/${images.size}",
                                            color = Color.White,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }

                            if (caption.isNotBlank()) {
                                Text(
                                    captionAman,
                                    color = KyoraForeground,
                                    fontSize = dimens.chatBodySp,
                                    lineHeight = dimens.chatBodyLineHeight,
                                    modifier = if (adaGambar) {
                                        Modifier.padding(start = 7.dp, end = 7.dp, top = 7.dp, bottom = 4.dp)
                                    } else {
                                        Modifier
                                    },
                                )
                            }
                        }

                        Text(
                            (if (edited && !deleted) "Edited · " else "") + waktuRingkas(createdAt),
                            color = KyoraMutedForeground,
                            fontSize = dimens.chatWaktuSp,
                            modifier = Modifier
                                .align(Alignment.End)
                                .padding(top = 3.dp, end = if (adaGambar) 6.dp else 0.dp),
                        )

                    }
                }
            }
        }

        if (dariAku) {
            Spacer(Modifier.width(2.dp))
            fotoProfil()
        }
    }
    }

    if (menu) {
        val tutup = { menu = false }
        val cuplikan = when {
            deleted -> deletedLabel
            isiGift != null -> "🎁 Gift Premium"
            adaStiker -> "Stiker"
            captionAman.isNotBlank() -> captionAman
            else -> "Foto"
        }
        MenuPesan(
            nama = if (dariAku) "Pesanmu" else authorName,
            cuplikan = cuplikan,
            sticker = if (adaStiker) sticker else "",
            onTutup = tutup,
            aksi = buildList {
                if (bisaBalas) add(AksiPesan("Balas", KyoraIcons.Reply) { onReply() })
                if (!deleted && captionAman.isNotBlank()) {
                    add(AksiPesan("Salin teks", KyoraIcons.ContentCopy) { papanKlip.setText(AnnotatedString(caption)) })
                }
                if (onEdit != null) add(AksiPesan("Edit pesan", KyoraIcons.Edit) { onEdit() })
                if (adaStiker && !dariAku) {
                    if (!StikerStore.sudahAda(context, sticker)) {
                        add(
                            AksiPesan("Simpan stiker", KyoraIcons.Sticker) {
                                StikerStore.simpan(context, sticker)
                                android.widget.Toast.makeText(context, "Stiker disimpan", android.widget.Toast.LENGTH_SHORT).show()
                            },
                        )
                    } else {
                        // Sudah ada di koleksi perangkat: tampilkan tandanya, bukan tombol simpan lagi.
                        add(
                            AksiPesan("Stiker tersimpan", KyoraIcons.CheckCircle, ditandai = true) {
                                android.widget.Toast.makeText(context, "Stiker ini sudah ada di koleksimu", android.widget.Toast.LENGTH_SHORT).show()
                            },
                        )
                    }
                }
                if (onDelete != null) add(AksiPesan("Hapus", KyoraIcons.DeleteSweep, bahaya = true) { onDelete() })
            },
        )
    }
}

private class AksiPesan(
    val label: String,
    val ikon: androidx.compose.ui.graphics.vector.ImageVector,
    val bahaya: Boolean = false,
    /** Penanda "sudah dilakukan" (mis. stiker tersimpan): ikon dan teks diberi warna aksen. */
    val ditandai: Boolean = false,
    val jalankan: () -> Unit,
)

/** Popup tekan-lama: cuplikan pesan di atas, daftar aksi di bawahnya. */
@Composable
private fun MenuPesan(
    nama: String,
    cuplikan: String,
    sticker: String,
    onTutup: () -> Unit,
    aksi: List<AksiPesan>,
) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onTutup) {
        Column(Modifier.fillMaxWidth().permukaanPopup().padding(12.dp)) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(KyoraCard)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (sticker.isNotBlank()) {
                    AsyncImage(model = sticker, contentDescription = null, modifier = Modifier.size(48.dp))
                    Spacer(Modifier.width(10.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(nama, color = chatAksen(), fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    Text(
                        cuplikan,
                        color = KyoraForeground,
                        fontSize = 12.5.sp,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            aksi.forEach { a ->
                val warna = when {
                    a.bahaya -> KyoraRose
                    a.ditandai -> chatAksen()
                    else -> KyoraForeground
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            onTutup()
                            a.jalankan()
                        }
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background((if (a.bahaya) KyoraRose else chatAksen()).copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(a.ikon, contentDescription = null, tint = warna, modifier = Modifier.size(17.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(a.label, color = warna, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

/**
 * Satu gambar di dalam gelembung: selebar [FOTO_LEBAR], tingginya mengikuti rasio asli (dibatasi
 * supaya foto yang sangat panjang atau lebar tetap rapi). Gelembungnya pas mengelilingi foto.
 */
@Composable
private fun FotoPesan(
    url: String,
    keterangan: String,
    onOpen: () -> Unit,
    onLongPress: () -> Unit,
    /** Rasio tetap untuk carousel; `null` = ikuti gambar. */
    rasioTetap: Float? = null,
) {
    var rasio by remember(url) { mutableStateOf(1f) }

    AsyncImage(
        model = url,
        contentDescription = keterangan,
        contentScale = ContentScale.Crop,
        onSuccess = { keadaan ->
            val ukuran = keadaan.painter.intrinsicSize
            if (ukuran.width > 0f && ukuran.height > 0f) {
                rasio = (ukuran.width / ukuran.height).coerceIn(0.8f, 1.7f)
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(rasioTetap ?: rasio)
            .clip(RoundedCornerShape(18.dp))
            .background(Color.Black.copy(alpha = 0.2f))
            .combinedClickable(onClick = onOpen, onLongClick = onLongPress),
    )
}
