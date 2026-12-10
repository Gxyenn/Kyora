package com.kyora.app.ui.components

import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.R
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary

/**
 * Identitas visual Kyora.
 *
 * Ada dua gambar, dan pembagiannya disengaja:
 *
 *  - **Ikon aplikasi di layar HP** memakai potret maskot bulat (berkas `mipmap-*`), karena di
 *    ukuran 48 dp yang terbaca hanya bentuk dan warna besarnya.
 *  - **Maskot** (potret berkotak, `drawable-nodpi/kyora_mascot.webp`) dipakai di splash, layar
 *    login, dan header — di sana ada ruang untuk menikmati gambarnya.
 *
 * Gambar disimpan di `drawable-nodpi` supaya sistem **tidak** memperbesarnya mengikuti kepadatan
 * layar; kalau ditaruh di folder biasa, gambar akan dinaikkan resolusinya dan terlihat pecah.
 */

/** Maskot dalam kartu bersudut membulat — untuk splash dan layar login. */
@Composable
fun KyoraMascotCard(
    size: Dp,
    modifier: Modifier = Modifier,
    cornerPercent: Float = 0.26f,
) {
    val shape = RoundedCornerShape(size * cornerPercent)
    Image(
        painter = painterResource(R.drawable.kyora_mascot),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .clip(shape),
    )
}

/** Potret maskot bulat kecil — untuk header dan daftar. */
@Composable
fun KyoraFaceAvatar(
    size: Dp,
    modifier: Modifier = Modifier,
    border: Boolean = true,
) {
    Image(
        painter = painterResource(R.drawable.kyora_face),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .then(
                if (border) Modifier
                else Modifier
            ),
    )
}

/**
 * Potret maskot bulat dengan **cincin kemajuan** yang berputar di sisinya.
 *
 * Dipakai untuk memuat satu halaman penuh (mis. halaman detail anime) — di situ pengguna menunggu
 * cukup lama, sehingga cincin berputar lebih informatif daripada sekadar gambar berdenyut.
 * Cincinnya diberi jarak 6 dp dari gambar supaya tidak menempel dan tetap terbaca sebagai dua
 * lapisan.
 */
@Composable
fun KyoraFaceLoadingRing(
    size: Dp = 72.dp,
    modifier: Modifier = Modifier,
    /**
     * Keterangan singkat di bawah animasi, mis. "Memuat detail anime…".
     *
     * Sebelumnya penanda memuat hanya berupa gambar berputar tanpa penjelasan, sehingga pengguna
     * tidak tahu sedang menunggu apa. Sekarang teksnya menyatu dengan penandanya.
     */
    label: String? = null,
) {
    Column(
        modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(size), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                color = KyoraPrimary,
                strokeWidth = 2.5.dp,
                trackColor = KyoraBorder.copy(alpha = 0.30f),
                modifier = Modifier.size(size),
            )
            KyoraFaceAvatar(size = size - 12.dp, border = false)
        }
        if (!label.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                label,
                color = KyoraMutedForeground,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * Indikator memuat: potret maskot yang berdenyut sangat halus.
 *
 * Sengaja tanpa putaran atau lompatan — hanya skala 0,94–1,03 dan opasitas yang berayun pelan,
 * sehingga mata tidak tertarik ke arahnya saat menunggu.
 */
@Composable
fun KyoraFaceLoading(
    size: Dp = 34.dp,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "kyoraPulse")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = EaseInOut),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse",
    )

    Image(
        painter = painterResource(R.drawable.kyora_face),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .graphicsLayer {
                val s = 0.94f + 0.09f * pulse
                scaleX = s
                scaleY = s
                alpha = 0.72f + 0.28f * pulse
            }
            .clip(CircleShape),
    )
}

/** Animasi GIF 16:9 bersudut bulat untuk splash dan layar memuat. */
@Composable
fun KyoraGifLoading(modifier: Modifier = Modifier) {
    coil.compose.AsyncImage(
        model = R.drawable.kyora_loading,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(24.dp)),
    )
}

/** Logo lengkap: potret maskot + tulisan "Kyora". */
@Composable
fun KyoraLogo(
    markSize: Dp = 38.dp,
    titleSize: Int = 19,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        KyoraFaceAvatar(size = markSize)
        Spacer(Modifier.width(10.dp))
        Column {
            Text(
                "Kyora",
                color = KyoraForeground,
                fontSize = titleSize.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = (-0.4).sp,
            )
            if (subtitle != null) {
                Text(subtitle, color = KyoraMutedForeground, fontSize = 10.5.sp)
            }
        }
    }
}
