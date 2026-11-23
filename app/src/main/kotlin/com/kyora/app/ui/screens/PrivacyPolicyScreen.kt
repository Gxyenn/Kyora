package com.kyora.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.kyora.app.data.KyoraLinks
import com.kyora.app.ui.components.KyoraTopBar
import com.kyora.app.ui.components.kyoraAmbientGlow
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraBackground
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraRose

/**
 * Kebijakan Privasi — dibaca langsung dari situs resmi Kyora.
 *
 * Halaman web dipilih (bukan teks yang ditanam di APK) supaya isinya **selalu versi terbaru**:
 * kalau kebijakannya diperbarui, pengguna tidak perlu menunggu rilis aplikasi baru.
 *
 * Alamatnya berasal dari [KyoraLinks.PRIVACY] (`/privasi`), yang dipetakan ke `privasi.html` baik
 * di Netlify maupun Vercel. Kalau halaman gagal dimuat — misalnya perangkat sedang luring — yang
 * tampil bukan layar kosong, melainkan penjelasan singkat plus tombol **Coba lagi** dan
 * **Buka di peramban**, jadi pengguna selalu punya jalan keluar.
 */
@Composable
fun PrivacyPolicyScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var memuat by remember { mutableStateOf(true) }
    var gagal by remember { mutableStateOf(false) }
    var webView by remember { mutableStateOf<WebView?>(null) }

    /** Buka halaman di peramban bawaan — selalu tersedia sebagai jalan terakhir. */
    fun bukaDiPeramban() {
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(KyoraLinks.PRIVACY)),
            )
        }
    }

    Box(Modifier.fillMaxSize().kyoraAmbientGlow()) {
        Column(Modifier.fillMaxSize()) {
            KyoraTopBar(
                title = "Kebijakan Privasi",
                subtitle = "kyorastream.netlify.app/privasi",
                onBack = onBack,
                actions = {
                    Box(
                        Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(com.kyora.app.ui.theme.KacaBrush)
                            .clickable { bukaDiPeramban() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            KyoraIcons.OpenInNew,
                            contentDescription = "Buka di peramban",
                            tint = KyoraForeground,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                },
            )

            Box(Modifier.fillMaxSize()) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            webViewClient = object : WebViewClient() {
                                override fun onPageFinished(view: WebView?, url: String?) {
                                    memuat = false
                                }

                                override fun onReceivedError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    error: WebResourceError?,
                                ) {
                                    // Hanya kesalahan halaman utama yang dianggap gagal total —
                                    // satu gambar yang gagal tidak boleh menutup seluruh halaman.
                                    if (request?.isForMainFrame == true) {
                                        memuat = false
                                        gagal = true
                                    }
                                }

                                /**
                                 * Halaman yang **dijawab server dengan kode galat** (mis. 404 saat
                                 * `/privasi` belum terbit di situs) tidak memicu `onReceivedError` —
                                 * WebView menganggapnya halaman biasa. Tanpa penanganan ini yang
                                 * tampil adalah halaman 404 milik penyedia hosting, bukan penjelasan
                                 * dan tombol "Buka di peramban" milik Kyora.
                                 */
                                override fun onReceivedHttpError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    errorResponse: WebResourceResponse?,
                                ) {
                                    val kode = errorResponse?.statusCode ?: 0
                                    if (request?.isForMainFrame == true && kode >= 400) {
                                        memuat = false
                                        gagal = true
                                    }
                                }
                            }
                            // Halaman ini murni teks: JavaScript dan penyimpanan lokal dimatikan.
                            settings.javaScriptEnabled = false
                            settings.domStorageEnabled = false
                            settings.setSupportZoom(true)
                            settings.builtInZoomControls = true
                            settings.displayZoomControls = false
                            settings.loadWithOverviewMode = true
                            settings.useWideViewPort = true
                            setBackgroundColor(0xFF07070C.toInt())
                            loadUrl(KyoraLinks.PRIVACY)
                            webView = this
                        }
                    },
                )

                if (memuat) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = KyoraPrimary, strokeWidth = 2.5.dp)
                    }
                }

                if (gagal) {
                    GagalMuat(
                        onRetry = {
                            gagal = false
                            memuat = true
                            webView?.loadUrl(KyoraLinks.PRIVACY)
                        },
                        onBrowser = { bukaDiPeramban() },
                    )
                }
            }
        }
    }
}

/** Kartu yang tampil saat halaman tidak bisa dimuat — bukan layar kosong. */
@Composable
private fun GagalMuat(onRetry: () -> Unit, onBrowser: () -> Unit) {
    Box(
        Modifier.fillMaxSize().background(KyoraBackground).padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(com.kyora.app.ui.theme.KacaBrush)
                .border(1.dp, com.kyora.app.ui.theme.KacaGarisBrush, RoundedCornerShape(20.dp))
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                KyoraIcons.CloudOff,
                contentDescription = null,
                tint = KyoraRose,
                modifier = Modifier.size(26.dp),
            )
            Spacer(Modifier.height(14.dp))
            Text(
                "Halaman tidak bisa dibuka",
                color = KyoraForeground,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(7.dp))
            Text(
                "Periksa koneksi internetmu, lalu coba lagi. Halaman ini juga bisa dibuka di peramban.",
                color = KyoraMutedForeground,
                fontSize = 11.5.sp,
                lineHeight = 17.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(com.kyora.app.ui.theme.KyoraPrimaryBrush)
                        .clickable { onRetry() }
                        .padding(horizontal = 16.dp, vertical = 11.dp),
                ) {
                    Text("Coba lagi", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Box(
                    Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Transparent)
                        .border(1.dp, com.kyora.app.ui.theme.KacaGarisBrush, RoundedCornerShape(12.dp))
                        .clickable { onBrowser() }
                        .padding(horizontal = 16.dp, vertical = 11.dp),
                ) {
                    Text("Buka di peramban", color = KyoraForeground, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
