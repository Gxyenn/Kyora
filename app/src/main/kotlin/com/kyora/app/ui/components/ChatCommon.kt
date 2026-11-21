// `combinedClickable` (tekan lama pada pesan) masih ditandai eksperimental di Compose Foundation.
// Opt-in ini disengaja: API-nya stabil dipakai dan tidak ada penggantinya untuk "tekan lama".
@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.kyora.app.ui.components

import android.net.Uri
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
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
import com.kyora.app.ui.theme.chatKe
import com.kyora.app.ui.theme.chatAksen
import com.kyora.app.ui.theme.KyoraChatTo
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraRose
import com.kyora.app.ui.theme.TemaChat
import com.kyora.app.ui.theme.temaChat

/* ════════════════════════════════════════════════════════════════════════════════════════════
 *  Komponen bersama untuk percakapan.
 *
 *  Dipakai **dua layar** — chat pribadi (ChatScreen) dan Chat Global (GlobalChatScreen) — supaya
 *  keduanya berperilaku persis sama: gelembung kiri/kanan, geser untuk balas, tekan lama untuk
 *  daftar aksi, kutipan yang bisa ditekan, dan foto yang bisa digeser.
 * ════════════════════════════════════════════════════════════════════════════════════════════ */

/** Ukuran tampil maksimum satu gambar di dalam gelembung. */
private val FOTO_LEBAR_MAKS = 168.dp
private val FOTO_TINGGI_MAKS = 210.dp

/** Lampiran yang belum dikirim (masih di atas kolom tulis). */
data class Lampiran(
    val uri: Uri,
    val ukuran: Long,
    val progres: Float = 0f,
    val selesai: Boolean = false,
    val error: String? = null,
)

/**
 * Pratinjau lampiran di atas kolom tulis: gambar kecil, ukuran berkas, progres unggah, dan tombol
 * buang. Karena berada di daftar ini (bukan langsung terkirim), kamu masih bisa menambah pesan.
 */
@Composable
fun LampiranPreview(item: Lampiran, onRemove: () -> Unit) {
    Box(
        Modifier
            .size(72.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(KyoraCard)
            .border(
                1.dp,
                when {
                    item.error != null -> KyoraRose.copy(alpha = 0.7f)
                    item.progres > 0f -> chatAksen().copy(alpha = 0.6f)
                    else -> KyoraBorder
                },
                RoundedCornerShape(14.dp),
            ),
    ) {
        AsyncImage(
            model = item.uri,
            contentDescription = "Lampiran",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        if (item.progres > 0f && !item.selesai) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center,
            ) {
                KyoraFaceLoadingRing(size = 34.dp)
            }
        }

        if (item.error != null) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .padding(4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("Gagal", color = KyoraRose, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Tombol buang, selalu terlihat supaya tidak ada yang "terjebak" terkirim.
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .padding(3.dp)
                .size(20.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.Black.copy(alpha = 0.62f))
                .clickable(enabled = !item.selesai) { onRemove() },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                KyoraIcons.Close,
                contentDescription = "Buang lampiran",
                tint = Color.White,
                modifier = Modifier.size(12.dp),
            )
        }

        // Ukuran berkas asli. Gambar akan diperkecil otomatis saat diunggah, jadi angka ini
        // adalah ukuran sebelum dikompres.
        Box(
            Modifier
                .align(Alignment.BottomStart)
                .padding(3.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.Black.copy(alpha = 0.62f))
                .padding(horizontal = 5.dp, vertical = 1.dp),
        ) {
            Text(
                if (item.ukuran > 0) "${item.ukuran / (1024 * 1024)} MB" else "? MB",
                color = Color.White,
                fontSize = 8.sp,
                fontWeight = FontWeight.SemiBold,
            )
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
 *  • **Foto**: satu gambar tampil kecil (maks [FOTO_LEBAR_MAKS]); dua gambar atau lebih menjadi
 *    satu carousel yang digeser, bukan beberapa pesan.
 *  • **Keterangan** menyatu di bawah foto, di dalam gelembung yang sama.
 */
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
    /** Tema obrolan aktif — mengubah warna gradien gelembung pesan sendiri. */
    tema: TemaChat = temaChat(null),
    deleted: Boolean = false,
    deletedLabel: String = "Pesan dihapus",
    replyId: String = "",
    /** Cuplikan pesan yang dibalas (teksnya). Kosong = tidak ada kutipan. */
    replyPreview: String = "",
    /** Benar bila pesan yang dibalas berupa foto → kutipan menampilkan ikon, bukan gambarnya. */
    replyIsFoto: Boolean = false,
    /** Pesan ini sedang disorot (setelah kutipan diketuk). */
    tersorot: Boolean = false,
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
) {
    val bentuk = RoundedCornerShape(
        topStart = 18.dp,
        topEnd = 18.dp,
        bottomStart = if (dariAku) 18.dp else 6.dp,
        bottomEnd = if (dariAku) 6.dp else 18.dp,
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

    // Sorotan: kartu berdenyut lembut sebentar setelah kutipannya diketuk.
    val denyut by rememberInfiniteTransition(label = "sorotPesan").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(650, easing = EaseInOut),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "denyutPesan",
    )
    val alfaSorot = if (tersorot) 0.18f + 0.14f * denyut else 0f

    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = if (dariAku) Arrangement.End else Arrangement.Start,
        // Sejajar KE ATAS: foto profil berada di baris yang sama dengan nama pengirim dan
        // pangkal gelembung. Dulu `Alignment.Bottom` membuat foto turun sampai sejajar dengan
        // stempel waktu di bawah — terlihat "tidak sejajar" dengan pesannya.
        verticalAlignment = Alignment.Top,
    ) {
        if (!dariAku) {
            if (tampilkanIdentitas) {
                Box(
                    Modifier
                        .clip(CircleShape)
                        .clickable { onOpenAuthor() },
                ) {
                    UserAvatar(authorAvatar, authorName, size = 30.dp, frameStyle = authorFrameStyle.ifBlank { null })
                }
            } else {
                // Ruang kosong selebar avatar supaya semua gelembung tetap sejajar.
                Spacer(Modifier.width(38.dp))
            }
            Spacer(Modifier.width(4.dp))
        }

        Column(
            Modifier.fillMaxWidth(0.86f),
            horizontalAlignment = if (dariAku) Alignment.End else Alignment.Start,
        ) {
            // Nama + centang biru + label hanya di sisi lawan.
            if (!dariAku && tampilkanIdentitas) {
                Row(
                    Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onOpenAuthor() },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        authorName,
                        color = KyoraMutedForeground,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (authorIsOwner || authorIsDeveloper) {
                        Spacer(Modifier.width(4.dp))
                        DevBadge(size = 13.dp)
                        Spacer(Modifier.width(5.dp))
                        // Pita DEVELOPER memakai gaya pilihan Developer.
                        DevRoleChip(fontSize = 7.5f, gaya = authorDevTagStyle, denganLencana = false)
                    } else if (authorRole == UserRole.ADMIN) {
                        Spacer(Modifier.width(4.dp))
                        AdminBadge(size = 13.dp)
                        // Admin dengan gaya pita khusus (diatur pemilik): pita bergaya seperti tag Dev.
                        if (authorAdminTagStyle.isNotBlank()) {
                            Spacer(Modifier.width(5.dp))
                            TagDevBanner(
                                style = gayaTagDev(authorAdminTagStyle),
                                teks = authorTag.ifBlank { "ADMIN" }.uppercase(),
                                fontSize = 7.5f,
                            )
                        } else if (authorTag.isNotBlank()) {
                            Spacer(Modifier.width(5.dp))
                            Box(
                                Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(chatAksen().copy(alpha = 0.18f))
                                    .padding(horizontal = 6.dp, vertical = 1.dp),
                            ) {
                                Text(
                                    authorTag.uppercase(),
                                    color = chatAksen(),
                                    fontSize = 7.5.sp,
                                    fontWeight = FontWeight.Black,
                                )
                            }
                        }
                    } else if (authorTag.isNotBlank()) {
                        Spacer(Modifier.width(5.dp))
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .background(chatAksen().copy(alpha = 0.18f))
                                .padding(horizontal = 6.dp, vertical = 1.dp),
                        ) {
                            Text(
                                authorTag.uppercase(),
                                color = chatAksen(),
                                fontSize = 7.5.sp,
                                fontWeight = FontWeight.Black,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
            }

            // Pembungkus gestur: geser ke kiri/kanan untuk membalas pesan ini.
            Box(
                Modifier
                    .background(
                        if (tersorot) {
                            Brush.linearGradient(
                                listOf(
                                    chatAksen().copy(alpha = alfaSorot),
                                    chatKe().copy(alpha = alfaSorot * 0.7f),
                                ),
                            )
                        } else {
                            Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                        },
                        bentuk,
                    )
                    .graphicsLayer { translationX = geser * 0.32f }
                    .pointerInput(pesanId) {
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
                    Icon(
                        KyoraIcons.Reply,
                        contentDescription = null,
                        tint = chatAksen().copy(alpha = alfaBalas),
                        modifier = Modifier
                            .align(if (geser > 0) Alignment.CenterStart else Alignment.CenterEnd)
                            .size(18.dp),
                    )
                }

                Box(
                    Modifier
                        // Bayangan lembut ditempatkan SEBELUM clip: kalau sesudahnya, bayangannya
                        // ikut terpotong dan tidak terlihat. Urutan ini yang membuat gelembung
                        // benar-benar tampak mengapung di atas latar hitam.
                        .shadow(
                            elevation = 6.dp,
                            shape = bentuk,
                            ambientColor = Color.Black.copy(alpha = 0.5f),
                            spotColor = chatKe().copy(alpha = 0.22f),
                        )
                        .clip(bentuk)
                        .combinedClickable(
                            onClick = { },
                            onLongClick = { menu = true },
                        )
                        .background(
                            when {
                                dariAku -> Brush.linearGradient(
                                    // Pesan sendiri: gradien mengikuti aksen global yang dipilih pengguna
                                    // (Pengaturan → Gaya Aplikasi) — hidup tapi tidak menyala.
                                    listOf(chatDari(), chatKe())
                                )
                                else -> Brush.verticalGradient(
                                    // Pesan lawan: permukaan gelap dengan pantulan aksen tema sangat tipis
                                    // di kaki gelembung — tenang tapi tidak datar.
                                    listOf(Color(0xFF1B1826), Color(0xFF171420))
                                )
                            },
                        )
                        .border(
                            1.dp,
                            when {
                                dariAku -> Color.White.copy(alpha = 0.14f)
                                // Garis tepi mengikuti peran: Developer aksen, admin biru.
                                authorIsOwner || authorIsDeveloper -> chatAksen().copy(alpha = 0.55f)
                                authorRole == UserRole.ADMIN -> KyoraAdminBadge.copy(alpha = 0.45f)
                                else -> Color.White.copy(alpha = 0.05f)
                            },
                            bentuk,
                        )
                        .padding(if (adaGambar) 5.dp else 12.dp),
                ) {
                    Column {
                        // Kutipan pesan yang dibalas — bisa diketuk untuk melompat ke aslinya.
                        if (replyId.isNotBlank()) {
                            // Sengaja TANPA `fillMaxWidth`: dulu baris kutipan memaksa gelembung
                            // menjadi selebar kolom, sehingga pesan pendek ("oke") tampil sebagai
                            // kotak lebar. Sekarang gelembung mengikuti isi terpanjangnya.
                            Row(
                                Modifier
                                    .padding(bottom = if (adaGambar) 6.dp else 8.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(
                                        if (dariAku) Color.White.copy(alpha = 0.18f)
                                        else Color.Black.copy(alpha = 0.22f)
                                    )
                                    .clickable { onOpenQuoted(replyId) }
                                    .padding(horizontal = 9.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    Modifier
                                        .width(3.dp)
                                        .height(22.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(if (dariAku) Color.White.copy(alpha = 0.85f) else chatAksen()),
                                )
                                Spacer(Modifier.width(8.dp))
                                // Kalau yang dibalas sebuah foto, tampilkan IKON — bukan
                                // gambarnya, supaya kutipan tetap ringkas.
                                if (replyIsFoto) {
                                    Icon(
                                        KyoraIcons.BrokenImage,
                                        contentDescription = null,
                                        tint = chatAksen(),
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                }
                                Text(
                                    if (replyIsFoto && kutipanAman.isBlank()) "Foto" else kutipanAman.ifBlank { "Pesan" },
                                    color = if (dariAku) Color.White.copy(alpha = 0.9f) else KyoraMutedForeground,
                                    fontSize = 10.5.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        if (deleted) {
                            Text(
                                deletedLabel,
                                color = if (dariAku) Color.White.copy(alpha = 0.85f) else KyoraMutedForeground,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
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
                                    color = if (dariAku) Color.White else KyoraForeground,
                                    fontSize = 13.5.sp,
                                    lineHeight = 19.sp,
                                    modifier = if (adaGambar) {
                                        Modifier.padding(start = 7.dp, end = 7.dp, top = 7.dp, bottom = 4.dp)
                                    } else {
                                        Modifier
                                    },
                                )
                            }
                        }

                        // Daftar aksi tekan-lama.
                        DropdownMenu(
                            expanded = menu,
                            onDismissRequest = { menu = false },
                            containerColor = KyoraCard,
                        ) {
                            DropdownMenuItem(
                                text = { Text("Balas", color = KyoraForeground, fontSize = 12.5.sp) },
                                leadingIcon = {
                                    Icon(
                                        KyoraIcons.Reply,
                                        contentDescription = null,
                                        tint = chatAksen(),
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                onClick = {
                                    menu = false
                                    onReply()
                                },
                            )
                            if (caption.isNotBlank()) {
                                DropdownMenuItem(
                                    text = { Text("Salin teks", color = KyoraForeground, fontSize = 12.5.sp) },
                                    leadingIcon = {
                                        Icon(
                                            KyoraIcons.ContentCopy,
                                            contentDescription = null,
                                            tint = KyoraMutedForeground,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    onClick = {
                                        menu = false
                                        papanKlip.setText(AnnotatedString(caption))
                                    },
                                )
                            }
                            if (onDelete != null) {
                                DropdownMenuItem(
                                    text = { Text("Hapus", color = KyoraRose, fontSize = 12.5.sp) },
                                    leadingIcon = {
                                        Icon(
                                            KyoraIcons.DeleteSweep,
                                            contentDescription = null,
                                            tint = KyoraRose,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    onClick = {
                                        menu = false
                                        onDelete()
                                    },
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (images.size > 1) {
                    Text("${images.size} gambar · ", color = KyoraMutedForeground.copy(alpha = 0.85f), fontSize = 9.5.sp)
                } else if (adaGambar) {
                    Text("Gambar · ", color = KyoraMutedForeground.copy(alpha = 0.85f), fontSize = 9.5.sp)
                }
                Text(
                    (if (dariAku) "Kamu · " else "") + waktuRingkas(createdAt),
                    color = KyoraMutedForeground.copy(alpha = 0.85f),
                    fontSize = 9.5.sp,
                )
                Spacer(Modifier.width(5.dp))
                Icon(
                    KyoraIcons.Reply,
                    contentDescription = null,
                    tint = chatAksen().copy(alpha = 0.55f),
                    modifier = Modifier.size(10.dp),
                )
                Spacer(Modifier.width(3.dp))
                Text(
                    "geser untuk balas",
                    color = KyoraMutedForeground.copy(alpha = 0.7f),
                    fontSize = 8.5.sp,
                )
            }
        }
    }
}

/**
 * Satu gambar di dalam gelembung.
 *
 * Ukurannya **dibatasi** ([FOTO_LEBAR_MAKS] × [FOTO_TINGGI_MAKS]) supaya foto tidak lagi memenuhi
 * layar seperti sebelumnya. Rasio aslinya dipertahankan (dibaca dari gambar setelah termuat),
 * jadi tidak ada bagian yang terpotong maupun ruang kosong di sisinya.
 */
@Composable
private fun FotoPesan(
    url: String,
    keterangan: String,
    onOpen: () -> Unit,
    onLongPress: () -> Unit,
) {
    var rasio by remember(url) { mutableStateOf<Float?>(null) }

    AsyncImage(
        model = url,
        contentDescription = keterangan,
        contentScale = ContentScale.Fit,
        onSuccess = { keadaan ->
            val ukuran = keadaan.painter.intrinsicSize
            if (ukuran.width > 0f && ukuran.height > 0f) {
                rasio = ukuran.width / ukuran.height
            }
        },
        modifier = Modifier
            .widthIn(max = FOTO_LEBAR_MAKS)
            .heightIn(max = FOTO_TINGGI_MAKS)
            .then(rasio?.let { Modifier.aspectRatio(it) } ?: Modifier)
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(onClick = onOpen, onLongClick = onLongPress),
    )
}
