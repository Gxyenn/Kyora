package com.kyora.app.ui.components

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
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraGold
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
    val bentuk = RoundedCornerShape(18.dp)
    Row(
        modifier
            .fillMaxWidth()
            .clip(bentuk)
            // Kaca kartu apa adanya — JANGAN `copy(alpha = …)`.
            .background(KyoraCard)
            .border(1.dp, KyoraGold.copy(alpha = 0.22f), bentuk)
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(KyoraGold.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                ikon,
                contentDescription = null,
                tint = KyoraGold,
                modifier = Modifier.size(17.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    judul,
                    color = KyoraForeground,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Spacer(Modifier.width(6.dp))
                LencanaPremium()
            }
            Text(
                deskripsi,
                color = KyoraMutedForeground,
                fontSize = 11.sp,
                lineHeight = 15.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                aksi,
                color = KyoraGold,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                softWrap = false,
            )
            Spacer(Modifier.width(2.dp))
            Icon(
                KyoraIcons.ChevronRight,
                contentDescription = null,
                tint = KyoraGold,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

/**
 * Pil kecil "PREMIUM" — emas, selalu satu baris.
 *
 * `maxLines = 1` + `softWrap = false` penting: dulu lencana ini bisa terhimpit sampai beberapa dp
 * dan labelnya terlipat huruf per huruf, tampak seperti garis kuning tegak.
 */
@Composable
fun LencanaPremium(modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(6.dp))
            .background(KyoraGold.copy(alpha = 0.18f))
            .padding(horizontal = 5.dp, vertical = 1.dp),
    ) {
        Text(
            "PREMIUM",
            color = KyoraGold,
            fontSize = 7.5.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.3.sp,
            maxLines = 1,
            softWrap = false,
        )
    }
}
