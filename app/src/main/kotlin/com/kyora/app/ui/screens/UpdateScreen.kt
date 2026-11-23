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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.kyora.app.data.AppUpdate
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
import com.kyora.app.ui.theme.KyoraSuccess
import com.kyora.app.update.ApkUpdater
import kotlinx.coroutines.delay
import java.io.File

/**
 * Layar **pembaruan wajib**.
 *
 * Alurnya: unduh otomatis → begitu selesai, langsung minta Android memasangnya.
 *
 * Batas platform yang perlu diketahui (dan sebabnya tombolnya seperti ini):
 *
 *  • Unduhan sepenuhnya milik aplikasi — progres, ulang, lanjut di latar.
 *  • Dialog **"Pasang aplikasi ini?"** milik sistem Android dan **tidak bisa dilewati** aplikasi
 *    mana pun. Karena itu begitu unduhan selesai, Kyora langsung membukanya supaya pengguna
 *    tinggal menekan "Pasang".
 *  • Android modern mematikan izin "pasang aplikasi tidak dikenal". Kalau itu keadaannya, layar
 *    ini menampilkan tombol menuju Setelan, dan **tetap terbuka** — jadi aplikasi tidak bisa
 *    dipakai sebelum pembaruan selesai.
 *
 * Kalau rilis tidak ditandai wajib, layar ini masih muncul (karena pembaruan tersedia) tetapi
 * boleh ditutup lewat tombol "Nanti".
 */
private enum class UpdatePhase { Menyiapkan, Mengunduh, SiapDipasang, Memasang, Gagal }

@Composable
fun UpdateScreen(
    update: AppUpdate,
    installedVersion: String,
    mandatory: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var phase by remember { mutableStateOf(UpdatePhase.Menyiapkan) }
    var progress by remember { mutableFloatStateOf(0f) }
    var error by remember { mutableStateOf<String?>(null) }
    var apk by remember { mutableStateOf<File?>(null) }
    var canInstall by remember { mutableStateOf(ApkUpdater.canInstall(context)) }
    var attempt by remember { mutableStateOf(0) }
    // Menandai bahwa layar izin pemasangan sudah dibuka otomatis, supaya tidak membuka berulang.
    var izinOtomatis by remember { mutableStateOf(false) }

    // Unduh otomatis: pengguna tidak perlu menekan apa pun untuk mulai.
    LaunchedEffect(update.url, attempt) {
        phase = UpdatePhase.Mengunduh
        progress = 0f
        error = null
        ApkUpdater.download(context, update.url, update.version) { progress = it }
            .onSuccess {
                apk = it
                phase = UpdatePhase.SiapDipasang
            }
            .onFailure {
                error = it.message ?: "Unduhan gagal"
                phase = UpdatePhase.Gagal
            }
    }

    // Kalau unduhan sudah selesai tetapi izin pemasangan belum aktif, Kyora membuka layar izin
    // itu SENDIRI — pengguna tidak perlu menekan apa pun. Begitu izin diberikan dan aplikasi
    // kembali, pemasang langsung terbuka lewat efek di bawah ini.
    LaunchedEffect(phase, canInstall) {
        if (phase == UpdatePhase.SiapDipasang && !canInstall && !izinOtomatis) {
            izinOtomatis = true
            delay(500)
            ApkUpdater.openInstallPermission(context)
        }
    }

    // Begitu berkas siap — dan izin pemasangan ada — langsung serahkan ke pemasang Android.
    LaunchedEffect(phase, canInstall, apk) {
        val file = apk
        if (phase == UpdatePhase.SiapDipasang && canInstall && file != null) {
            phase = UpdatePhase.Memasang
            // Jeda kecil supaya pesan "unduhan selesai" sempat terbaca sebelum dialog sistem.
            delay(700)
            ApkUpdater.install(context, file)
                .onFailure {
                    error = it.message ?: "Tidak bisa membuka pemasang paket"
                    phase = UpdatePhase.Gagal
                }
        }
    }

    // Pengguna mungkin baru memberi izin di Setelan lalu kembali: periksa ulang saat layar aktif.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) canInstall = ApkUpdater.canInstall(context)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Box(
        modifier
            .fillMaxSize()
            
            .systemBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            KyoraFaceAvatar(size = 84.dp)

            Spacer(Modifier.height(16.dp))

            Text(
                "Pembaruan Kyora",
                color = KyoraForeground,
                fontSize = 18.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Versi ${update.version} sudah tersedia · kamu memakai $installedVersion",
                color = KyoraMutedForeground,
                fontSize = 11.5.sp,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(18.dp))

            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(com.kyora.app.ui.theme.KacaBrush)
                    .border(1.dp, com.kyora.app.ui.theme.KacaGarisBrush, RoundedCornerShape(16.dp))
                    .padding(14.dp),
            ) {
                Column {
                    Text(
                        "Yang baru",
                        color = KyoraForeground,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        update.notes.takeIf { it.isNotBlank() } ?: "Perbaikan dan peningkatan.",
                        color = KyoraMutedForeground,
                        fontSize = 11.sp,
                        lineHeight = 17.sp,
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            when (phase) {
                UpdatePhase.Mengunduh, UpdatePhase.Menyiapkan -> {
                    LinearProgressIndicator(
                        progress = { progress },
                        color = KyoraPrimary,
                        trackColor = KyoraBorder,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50)),
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Mengunduh… ${(progress * 100).toInt()}%",
                        color = KyoraMutedForeground,
                        fontSize = 11.sp,
                    )
                }

                UpdatePhase.SiapDipasang -> {
                    if (!canInstall) {
                        Text(
                            "Android perlu izin pemasangan dulu. Kyora sudah membuka layar izinnya " +
                                "otomatis — aktifkan di sana, lalu pemasangnya langsung terbuka.",
                            color = KyoraMutedForeground,
                            fontSize = 11.sp,
                            lineHeight = 17.sp,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = { ApkUpdater.openInstallPermission(context) },
                            colors = ButtonDefaults.buttonColors(containerColor = KyoraPrimary),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(KyoraIcons.Settings, contentDescription = null, tint = KyoraBackground, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Buka izin pemasangan", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                        }
                        Spacer(Modifier.height(10.dp))
                        TextButton(onClick = {
                            canInstall = ApkUpdater.canInstall(context)
                            if (!canInstall) error = "Izin pemasangan belum aktif"
                        }) {
                            Text("Saya sudah mengizinkan", color = KyoraPrimary, fontSize = 12.sp)
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(KyoraIcons.CheckCircle, contentDescription = null, tint = KyoraSuccess, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Unduhan selesai — membuka pemasang…", color = KyoraSuccess, fontSize = 11.5.sp)
                        }
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = { ApkUpdater.install(context, apk!!) },
                            colors = ButtonDefaults.buttonColors(containerColor = KyoraPrimary),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text("Pasang sekarang", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                        }
                    }
                }

                UpdatePhase.Memasang -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(color = KyoraPrimary, strokeWidth = 2.dp, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(9.dp))
                        Text(
                            "Menunggu konfirmasi pemasangan…",
                            color = KyoraMutedForeground,
                            fontSize = 11.5.sp,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    TextButton(onClick = { apk?.let { ApkUpdater.install(context, it) } }) {
                        Text("Buka lagi dialog pemasangan", color = KyoraPrimary, fontSize = 11.5.sp)
                    }
                }

                UpdatePhase.Gagal -> {
                    Text(
                        error ?: "Unduhan gagal",
                        color = KyoraRose,
                        fontSize = 11.5.sp,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { attempt++ },
                        colors = ButtonDefaults.buttonColors(containerColor = KyoraPrimary),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(KyoraIcons.Download, contentDescription = null, tint = KyoraBackground, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Coba unduh lagi", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Text(
                "Pembaruan ini wajib. Aplikasi bisa dipakai lagi setelah selesai dipasang.",
                color = KyoraMutedForeground,
                fontSize = 10.5.sp,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(24.dp))
        }
    }
}

/** Baris ringkas "versi terpasang vs versi rilis" untuk dipakai di panel pemilik. */
@Composable
fun UpdateStatusCard(
    installedVersion: String,
    latest: AppUpdate?,
    onCheck: () -> Unit,
    checking: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(com.kyora.app.ui.theme.KacaBrush)
            .border(1.dp, com.kyora.app.ui.theme.KacaGarisBrush, RoundedCornerShape(14.dp))
            .padding(13.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(KyoraIcons.NewReleases, contentDescription = null, tint = KyoraAccent, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(8.dp))
            Text("Rilis aplikasi", color = KyoraForeground, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Text("Terpasang: $installedVersion", color = KyoraMutedForeground, fontSize = 11.sp)
        Text(
            latest?.let { "Terbaru di GitHub: ${it.version}" } ?: "Belum ada info rilis dari server.",
            color = if (latest != null) KyoraSuccess else KyoraMutedForeground,
            fontSize = 11.sp,
        )
        TextButton(onClick = onCheck, enabled = !checking) {
            if (checking) {
                CircularProgressIndicator(color = KyoraPrimary, strokeWidth = 2.dp, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(7.dp))
            }
            Text(
                if (checking) "Memeriksa…" else "Segarkan info rilis dari GitHub",
                color = KyoraPrimary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}
