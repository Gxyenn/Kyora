package com.kyora.app.ui.components

import com.kyora.app.ui.theme.KyoraPrimary
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.kacaCairTipis

/**
 * Judul halaman besar — bentuk yang dipakai tab **Profil**, **Jelajah**, **Koleksi**, dan
 * **Jadwal**: 25 sp ExtraBold dengan subjudul abu-abu 11 sp.
 *
 * Halaman katalog (Cari, Genre, Tipe, A–Z, Lihat Semua, Unduhan) memakai komponen ini supaya
 * hierarki judulnya sama di seluruh aplikasi — bukan top bar ringkas 17 sp yang membuat halaman
 * terasa seperti "sub-layar" dari halaman lain.
 *
 * Tombol kembali diletakkan **di atas** judul (bukan menggantikannya), mengikuti pola halaman
 * detail, sehingga judul tetap menjadi fokus pertama mata.
 */
@Composable
fun KyoraPageTitle(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    /** Hanya judul (tanpa garis dan subjudul), dengan jarak yang lebih rapat. */
    ringkas: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Column(
        modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = if (ringkas) 6.dp else 14.dp, bottom = if (ringkas) 10.dp else 12.dp),
    ) {
        if (onBack != null && !ringkas) {
            Box(
                Modifier
                    .size(44.dp)
                    .kacaCairTipis(RoundedCornerShape(14.dp))
                    .clickable { onBack() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    KyoraIcons.ArrowBack,
                    contentDescription = "Kembali",
                    tint = KyoraForeground,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.size(12.dp))
        }
        Row(verticalAlignment = if (ringkas) Alignment.CenterVertically else Alignment.Bottom) {
            if (onBack != null && ringkas) {
                ChatIconButton(KyoraIcons.ArrowBack, "Kembali", onBack, ukuran = 40.dp)
                Spacer(Modifier.size(12.dp))
            }
            Column(Modifier.weight(1f)) {
                if (!ringkas) {
                    // Garis pendek ungu: tanda pengenal Kyora di setiap judul halaman.
                    Box(
                        Modifier
                            .size(width = 28.dp, height = 4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(com.kyora.app.ui.theme.KyoraPrimaryBrush),
                    )
                    Spacer(Modifier.size(8.dp))
                }
                Text(
                    title,
                    color = KyoraForeground,
                    fontSize = if (ringkas) 26.sp else 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.6).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle != null && !ringkas) {
                    Spacer(Modifier.size(1.dp))
                    Text(
                        subtitle,
                        color = KyoraMutedForeground,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            actions()
        }
    }
}
