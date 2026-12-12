package com.kyora.app.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import com.kyora.app.ui.theme.KyoraTagTeks
import com.kyora.app.ui.theme.KyoraPrimaryBrush
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraGarisPopup
import com.kyora.app.ui.theme.KacaDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground

/**
 * Satu-satunya tampilan untuk fitur yang **terkunci Premium**.
 *
 * Sebelumnya tiap tempat memasang sendiri-sendiri: baris di dialog Pengaturan Chat memakai
 * `KyoraCard.copy(alpha = 0.55f)` — dan di Compose `copy(alpha = …)` **mengganti** alpha, bukan
 * mengalikannya. Karena `KyoraCard` adalah kaca putih tipis (`0x1AFFFFFF`), hasilnya menjadi putih
 * 55%: satu blok abu-abu pucat menutupi seluruh baris. Lencana emas di baris itu juga tidak punya
 * lebar minimum, sehingga teks "Premium" terlipat menjadi pita kuning tegak.
 *
 * Komponen ini memakai permukaan kartu normal (tanpa `copy(alpha)`), gembok emas di lencana kecil,
 * pil "Premium" satu baris, dan ajakan **"Buka Premium"** yang jelas di kanan — bukan sakelar mati
 * yang terlihat rusak. Seluruh baris tetap bisa diketuk dan memanggil [onClick].
 */
@Composable
fun BarisTerkunciPremium(
    judul: String,
    deskripsi: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    ikon: ImageVector = KyoraIcons.Lock,
    aksi: String = "Buka Premium",
) {
    val bentuk = RoundedCornerShape(20.dp)
    Row(
        modifier
            .fillMaxWidth()
            .clip(bentuk)
            .background(KacaDialog)
            // Semburat aksen dari kiri atas supaya terasa satu keluarga dengan banner Premium.
            .background(Brush.linearGradient(listOf(KyoraPrimary.copy(alpha = 0.24f), Color.Transparent)))
            .border(1.dp, KyoraGarisPopup, bentuk)
            .clickable(onClick = onClick)
            .padding(13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(KyoraPrimaryBrush),
            contentAlignment = Alignment.Center,
        ) {
            Icon(ikon, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            LencanaPremium()
            Text(
                judul,
                color = KyoraForeground,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                deskripsi,
                color = KyoraMutedForeground,
                fontSize = 11.sp,
                lineHeight = 15.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            // Ajakan ditaruh di bawah teks: di dialog yang sempit judul tidak lagi terhimpit.
            Row(
                Modifier
                    .padding(top = 5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(KyoraPrimaryBrush)
                    .padding(start = 12.dp, end = 8.dp, top = 5.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    aksi,
                    color = Color.White,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                )
                Spacer(Modifier.width(3.dp))
                Icon(KyoraIcons.ChevronRight, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
            }
        }
    }
}

/**
 * Pil kecil "PREMIUM" berwarna aksen Kyora — selalu satu baris.
 *
 * `maxLines = 1` + `softWrap = false` penting: dulu lencana ini bisa terhimpit sampai beberapa dp
 * dan labelnya terlipat huruf per huruf.
 */
@Composable
fun LencanaPremium(modifier: Modifier = Modifier) {
    Row(
        modifier
            .clip(RoundedCornerShape(50))
            .background(KyoraPrimary.copy(alpha = 0.22f))
            .padding(horizontal = 7.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(KyoraIcons.Star, contentDescription = null, tint = KyoraTagTeks, modifier = Modifier.size(9.dp))
        Spacer(Modifier.width(3.dp))
        Text(
            "PREMIUM",
            color = KyoraTagTeks,
            fontSize = 8.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.6.sp,
            maxLines = 1,
            softWrap = false,
        )
    }
}
