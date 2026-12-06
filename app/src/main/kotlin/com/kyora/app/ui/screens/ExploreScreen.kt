package com.kyora.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.ui.components.KyoraPageTitle
import com.kyora.app.ui.components.RuangBawah
import com.kyora.app.ui.components.kyoraAmbientGlow
import com.kyora.app.ui.components.kyoraClickable
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraGold
import com.kyora.app.ui.theme.KyoraMutedForeground

/** Status sebuah fitur di Explore. */
private enum class StatusFitur(val label: String) {
    TERSEDIA("Tersedia"),
    PENGEMBANGAN("Dalam pengembangan"),
}

private class FiturExplore(
    val judul: String,
    val keterangan: String,
    val ikon: ImageVector,
    val warna: Color,
    val status: StatusFitur,
    /** Benar bila kartu sudah punya layar tujuan. */
    val siap: Boolean = false,
)

/**
 * Fitur komunitas di Explore. Kartu yang belum punya layar tujuan hanya memunculkan
 * pemberitahuan; yang sudah siap diarahkan lewat [ExploreScreen].
 */
private val FITUR = listOf(
    FiturExplore(
        judul = "Leaderboard",
        keterangan = "Peringkat pendukung developer utama lewat Saweria",
        ikon = KyoraIcons.Star,
        warna = Color(0xFFFFC53D),
        status = StatusFitur.TERSEDIA,
        siap = true,
    ),
    FiturExplore(
        judul = "Afinitas",
        keterangan = "Temukan pengguna dengan selera anime yang paling cocok denganmu",
        ikon = KyoraIcons.Favorite,
        warna = Color(0xFFFF6B9D),
        status = StatusFitur.PENGEMBANGAN,
    ),
)

/**
 * Tab **Explore**: pintu masuk ke fitur komunitas (Leaderboard, Afinitas). Menggantikan layar
 * Jelajah anime yang lama; katalog anime tetap bisa dibuka lewat Beranda, Cari, Genre, Tipe, dan A–Z.
 */
@Composable
fun ExploreScreen(onOpenLeaderboard: () -> Unit = {}) {
    val context = LocalContext.current
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .kyoraAmbientGlow(),
        contentPadding = PaddingValues(bottom = 120.dp + RuangBawah.mini),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            KyoraPageTitle(
                title = "Explore",
                modifier = Modifier.padding(horizontal = 16.dp),
                ringkas = true,
            )
        }
        item {
            Text(
                "Fitur komunitas Kyora",
                color = KyoraMutedForeground,
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
        items(FITUR) { fitur ->
            KartuFitur(fitur) {
                if (fitur.siap) {
                    onOpenLeaderboard()
                } else {
                    Toast.makeText(context, "${fitur.judul} sedang dalam pengembangan", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}

@Composable
private fun KartuFitur(fitur: FiturExplore, onClick: () -> Unit) {
    val bentuk = RoundedCornerShape(22.dp)
    Row(
        Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .kyoraClickable(onClick = onClick)
            .clip(bentuk)
            .background(KyoraCard)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Brush.linearGradient(listOf(fitur.warna.copy(alpha = 0.35f), fitur.warna.copy(alpha = 0.12f)))),
            contentAlignment = Alignment.Center,
        ) {
            Icon(fitur.ikon, contentDescription = null, tint = fitur.warna, modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(fitur.judul, color = KyoraForeground, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(2.dp))
            Text(fitur.keterangan, color = KyoraMutedForeground, fontSize = 12.sp, lineHeight = 17.sp)
            Spacer(Modifier.height(8.dp))
            Text(
                fitur.status.label,
                color = KyoraGold,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(KyoraGold.copy(alpha = 0.14f))
                    .padding(horizontal = 9.dp, vertical = 3.dp),
            )
        }
    }
}
