package com.kyora.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.data.BanInfo
import com.kyora.app.ui.components.KyoraFaceAvatar
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraAccent
import com.kyora.app.ui.theme.KyoraBackground
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraRose
import kotlinx.coroutines.delay

/**
 * Layar **pemblokiran akun**.
 *
 * Muncul menggantikan seluruh aplikasi ketika akun yang sedang masuk diblokir Developer. Yang
 * penting dari layar ini:
 *
 *  • **Tidak bisa ditutup.** Ia bukan dialog, jadi tombol kembali perangkat tidak menutupnya, dan
 *    tidak ada tombol "nanti". Ini memang disengaja: pemblokiran berarti aplikasi tidak bisa
 *    dipakai.
 *  • **Alasannya ditampilkan.** Alasan ditulis Developer dan wajib diisi, sehingga pengguna tahu
 *    sebabnya — bukan sekadar "kamu diblokir".
 *  • **Ada keterangan waktunya**: permanen, atau sisa waktu yang dihitung mundur.
 *  • **Tetap ada tombol keluar akun**, karena tanpa itu pengguna tidak punya jalan apa pun
 *    (mis. ingin masuk dengan akun lain yang tidak diblokir).
 *  • Ada tombol "Periksa lagi": kalau Developer mencabut blokirnya, aplikasi langsung terbuka
 *    tanpa perlu dipasang ulang.
 */
@Composable
fun BanScreen(
    info: BanInfo,
    checking: Boolean,
    onCheckAgain: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var sekarang by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val adaBatas = !info.permanent
    LaunchedEffect(adaBatas) {
        while (adaBatas) {
            delay(1000)
            sekarang = System.currentTimeMillis()
        }
    }

    Box(
        modifier
            .fillMaxSize()
            .background(KyoraBackground)
            .systemBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 26.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(contentAlignment = Alignment.Center) {
                KyoraFaceAvatar(size = 92.dp)
                Box(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .size(30.dp)
                        .clip(RoundedCornerShape(50))
                        .background(KyoraRose),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        KyoraIcons.Lock,
                        contentDescription = null,
                        tint = KyoraBackground,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            Text(
                "Akun ini diblokir",
                color = KyoraForeground,
                fontSize = 19.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(6.dp))

            Text(
                if (info.bannedBy.isNotBlank()) "Diblokir oleh ${info.bannedBy}" else "Diblokir oleh Developer",
                color = KyoraMutedForeground,
                fontSize = 11.sp,
            )

            Spacer(Modifier.height(18.dp))

            // Alasan dari Developer — bagian terpenting di layar ini.
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(com.kyora.app.ui.theme.KacaBrush)
                    .border(1.dp, KyoraRose.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                    .padding(15.dp),
            ) {
                Text(
                    "ALASAN",
                    color = KyoraRose,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.6.sp,
                )
                Spacer(Modifier.height(7.dp))
                Text(
                    info.reason.ifBlank { "Tidak ada alasan yang dituliskan." },
                    color = KyoraForeground,
                    fontSize = 12.5.sp,
                    lineHeight = 19.sp,
                )
            }

            Spacer(Modifier.height(12.dp))

            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(com.kyora.app.ui.theme.KacaBrush)
                    .border(1.dp, com.kyora.app.ui.theme.KacaGarisBrush, RoundedCornerShape(14.dp))
                    .padding(13.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(KyoraIcons.Info, contentDescription = null, tint = KyoraPrimary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        "Lama pemblokiran",
                        color = KyoraMutedForeground,
                        fontSize = 10.sp,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        if (info.permanent) "Permanen (sampai dicabut Developer)"
                        else "Berakhir dalam " + sisaWaktuBan(info.untilMs - sekarang),
                        color = if (info.permanent) KyoraRose else KyoraAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            TextButton(onClick = onCheckAgain, enabled = !checking) {
                if (checking) {
                    CircularProgressIndicator(color = KyoraPrimary, strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    if (checking) "Memeriksa…" else "Periksa lagi",
                    color = KyoraPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.5.sp,
                )
            }

            // Jalan keluar: keluar dari akun, supaya pengguna tidak terjebak tanpa pilihan.
            TextButton(onClick = onSignOut) {
                Icon(KyoraIcons.Logout, contentDescription = null, tint = KyoraRose, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(7.dp))
                Text(
                    "Keluar dari akun ini",
                    color = KyoraRose,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp,
                )
            }

            Spacer(Modifier.height(10.dp))
            Text(
                "Aplikasi tidak bisa dipakai selama akun ini diblokir. Kamu tetap bisa keluar " +
                    "lalu masuk dengan akun lain.",
                color = KyoraMutedForeground.copy(alpha = 0.85f),
                fontSize = 10.sp,
                lineHeight = 15.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(26.dp))
        }
    }
}

/** Sisa waktu pemblokiran dalam bahasa manusia: "2 hari 3 jam", "45 menit", "30 detik". */
internal fun sisaWaktuBan(ms: Long): String {
    if (ms <= 0L) return "sebentar lagi"
    val detik = ms / 1000
    val hari = detik / 86_400
    val jam = (detik % 86_400) / 3_600
    val menit = (detik % 3_600) / 60
    val sisaDetik = detik % 60
    return when {
        hari > 0 -> "$hari hari $jam jam"
        jam > 0 -> "$jam jam $menit menit"
        menit > 0 -> "$menit menit $sisaDetik detik"
        else -> "$sisaDetik detik"
    }
}

/** Pilihan lama pemblokiran di panel Developer. */
internal data class BanDuration(val label: String, val hours: Long)

internal val BAN_DURATIONS = listOf(
    BanDuration("1 jam", 1L),
    BanDuration("6 jam", 6L),
    BanDuration("1 hari", 24L),
    BanDuration("7 hari", 24L * 7),
    BanDuration("30 hari", 24L * 30),
    BanDuration("Permanen", 0L),
)

/**
 * Layar **sesi tidak sah** — muncul ketika server menolak identitas kita (mis. token sesi hilang
 * setelah pembaruan aplikasi, atau sudah terlalu tua).
 *
 * Dipisahkan dari layar pemblokiran karena sebabnya berbeda: ini bukan hukuman, hanya butuh masuk
 * ulang sekali. Sebelumnya keadaan ini tidak punya tampilan sendiri, sehingga pengguna hanya
 * melihat "Login Google diperlukan" di dalam panel — padahal ia jelas sudah login.
 */
@Composable
fun PerluMasukUlangScreen(onSignInAgain: () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(KyoraBackground)
            .systemBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            KyoraFaceAvatar(size = 84.dp)
            Spacer(Modifier.height(18.dp))
            Text(
                "Sesi login perlu diperbarui",
                color = KyoraForeground,
                fontSize = 17.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Server tidak mengenali sesi di perangkat ini, jadi data akun tidak bisa " +
                    "disinkronkan. Masuk ulang sekali dengan Google untuk memperbaikinya — " +
                    "koleksi dan riwayatmu tidak hilang.",
                color = KyoraMutedForeground,
                fontSize = 12.sp,
                lineHeight = 18.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(10.dp))
            // Menegaskan bahwa aplikasi berusaha sendiri dulu, supaya layar ini tidak terasa
            // seperti jalan buntu yang harus selalu diselesaikan manual.
            Text(
                "Aplikasi mencoba memulihkan sesi otomatis…",
                color = KyoraPrimary.copy(alpha = 0.85f),
                fontSize = 10.5.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(20.dp))
            TextButton(onClick = onSignInAgain) {
                Icon(KyoraIcons.Logout, contentDescription = null, tint = KyoraPrimary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text("Masuk ulang dengan Google", color = KyoraPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
