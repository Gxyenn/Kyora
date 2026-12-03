package com.kyora.app.ui.components

import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraInput
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.chatAksen
import com.kyora.app.ui.theme.kyoraFieldStyle

/** Warna polos percakapan, dipakai tombol kirim dan tab room. */
@Composable
fun gradienChat(): Brush = SolidColor(chatAksen())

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
            tint = if (aktif) KyoraForeground else KyoraMutedForeground,
            modifier = Modifier.size(ukuran * 0.45f),
        )
    }
}

/** Header percakapan: panel membulat berisi tombol kembali, identitas, dan aksi. */
@Composable
fun ChatTopBar(
    judul: String,
    onBack: () -> Unit,
    subjudul: String? = null,
    onIdentitas: (() -> Unit)? = null,
    avatar: (@Composable () -> Unit)? = null,
    lencana: @Composable () -> Unit = {},
    /** `true` = online (titik hijau), `false` = offline (titik merah), `null` = tidak diketahui. */
    online: Boolean? = null,
    aksi: @Composable RowScope.() -> Unit = {},
) {
    val bentuk = RoundedCornerShape(bottomStart = 26.dp, bottomEnd = 26.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .background(KyoraCard, bentuk)
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ChatIconButton(KyoraIcons.ArrowBack, "Kembali", onBack, ukuran = 40.dp)
        Spacer(Modifier.width(10.dp))
        Row(
            Modifier
                .weight(1f)
                // Tanpa clip: bingkai avatar (sayap/mahkota) harus tampil utuh, tidak terpotong.
                .then(if (onIdentitas != null) Modifier.clickable(onClick = onIdentitas) else Modifier)
                .padding(start = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (avatar != null) {
                avatar()
                Spacer(Modifier.width(10.dp))
            }
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        judul,
                        color = KyoraForeground,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    lencana()
                }
                if (online != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TitikStatus(online)
                        Spacer(Modifier.width(5.dp))
                        Text(
                            if (online) "Online" else "Offline",
                            color = if (online) Color(0xFF22C55E) else Color(0xFFEF4444),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                if (subjudul != null) {
                    Text(
                        subjudul,
                        color = KyoraMutedForeground,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        aksi()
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

/** Panel "Membalas …" di atas kolom tulis. */
@Composable
fun ChatBalasBar(nama: String, cuplikan: String, adaFoto: Boolean, onBatal: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(KyoraCard)
            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(20.dp))
            .padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.1f)),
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
                "Membalas $nama",
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 11.sp,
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
        ChatIconButton(KyoraIcons.Close, "Batal membalas", onBatal, ukuran = 32.dp)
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
) {
    Row(verticalAlignment = Alignment.Bottom) {
        Row(
            Modifier
                .weight(1f)
                .heightIn(min = 52.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(KyoraInput)
                .border(1.dp, KyoraPrimary.copy(alpha = 0.22f), RoundedCornerShape(26.dp))
                .padding(start = 6.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            ChatIconButton(KyoraIcons.Image, "Lampirkan gambar", onLampir, ukuran = 40.dp, aktif = bisaLampir)
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f).padding(vertical = 10.dp)) {
                if (nilai.isBlank()) {
                    Text(
                        petunjuk,
                        color = KyoraMutedForeground,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = nilai,
                    onValueChange = onUbah,
                    textStyle = kyoraFieldStyle(KyoraForeground, 13.sp),
                    cursorBrush = SolidColor(chatAksen()),
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        // Tombol kirim "meloncat" begitu pesannya siap.
        val skala by animateFloatAsState(
            if (bisaKirim) 1f else 0.88f,
            spring(dampingRatio = 0.45f, stiffness = 420f),
            label = "skalaKirim",
        )
        val warnaKirim by animateColorAsState(
            if (bisaKirim) chatAksen() else KyoraCard,
            label = "warnaKirim",
        )
        Box(
            Modifier
                .size(52.dp)
                .graphicsLayer {
                    scaleX = skala
                    scaleY = skala
                }
                .clip(CircleShape)
                .background(warnaKirim)
                .clickable(enabled = bisaKirim, onClick = onKirim),
            contentAlignment = Alignment.Center,
        ) {
            when {
                mengirim -> KyoraFaceLoadingRing(size = 34.dp)
                jeda > 0 -> Text(
                    "$jeda",
                    color = KyoraMutedForeground,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                )
                else -> Icon(
                    KyoraIcons.Send,
                    contentDescription = "Kirim",
                    tint = if (bisaKirim) Color.White else KyoraMutedForeground,
                    modifier = Modifier.size(20.dp),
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
}

/** Inset bawah layar chat: yang terbesar dari keyboard, navbar, atau Mini Player. */
@Composable
fun Modifier.insetChatBawah(): Modifier {
    val ime = androidx.compose.foundation.layout.WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val nav = androidx.compose.foundation.layout.WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return this.padding(bottom = maxOf(ime, nav, RuangBawah.mini))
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
