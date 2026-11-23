package com.kyora.app.ui.components

import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.kyora.app.data.BroadcastPopup
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.GlassBorder
import com.kyora.app.ui.theme.GlassSurface
import com.kyora.app.ui.theme.KyoraAccent
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import kotlinx.coroutines.delay

/**
 * Popup pengumuman dari pemilik aplikasi.
 *
 * Muncul saat aplikasi dibuka, setelah [BroadcastPopup.delaySeconds] detik (dihitung pemanggil).
 * Isinya bisa judul, pesan, dan satu tautan berikon. Ikonnya bisa:
 *
 *  • **Kyora** — potret maskot Kyora (bawaan),
 *  • **foto pemilik** — bila pengaturan memuat `image_url`,
 *  • atau ikon pilihan (`info`, `link`, `update`).
 *
 * Dipakai `Dialog` supaya tidak terikat tata letak layar mana pun: popup tetap utuh di atas
 * layar detail, pemutar, maupun beranda.
 */
@Composable
fun BroadcastDialog(
    popup: BroadcastPopup,
    onDismiss: () -> Unit,
) {
    val uriHandler = LocalUriHandler.current

    // Animasi masuk halus: skala 0,92 → 1 dan muncul bertahap.
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        shown = true
    }
    val scale by animateFloatAsState(
        targetValue = if (shown) 1f else 0.92f,
        animationSpec = tween(240, easing = EaseOutCubic),
        label = "broadcastScale",
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
        ),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .scale(scale),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(GlassSurface)
                    .border(1.dp, GlassBorder, RoundedCornerShape(24.dp))
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                BroadcastMark(popup)

                if (popup.title.isNotBlank()) {
                    Spacer(Modifier.height(14.dp))
                    Text(
                        popup.title,
                        color = KyoraForeground,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black,
                        textAlign = TextAlign.Center,
                    )
                }

                if (popup.message.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        popup.message,
                        color = KyoraMutedForeground,
                        fontSize = 12.sp,
                        lineHeight = 19.sp,
                        textAlign = TextAlign.Center,
                    )
                }

                if (popup.hasLink) {
                    Spacer(Modifier.height(18.dp))
                    Button(
                        onClick = {
                            runCatching { uriHandler.openUri(popup.link) }
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = KyoraPrimary),
                        shape = RoundedCornerShape(13.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            popupLinkIcon(popup),
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(9.dp))
                        Text(
                            popup.linkLabel.ifBlank { "Buka tautan" },
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))
                TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        if (popup.hasLink) "Tutup" else "Mengerti",
                        color = KyoraMutedForeground,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

/** Ikon popup: foto pemilik kalau ada, kalau tidak potret Kyora atau ikon pilihan. */
@Composable
private fun BroadcastMark(popup: BroadcastPopup) {
    if (popup.imageUrl.isNotBlank()) {
        Box(
            Modifier
                .size(72.dp)
                .clip(RoundedCornerShape(50))
                .background(com.kyora.app.ui.theme.KacaBrush)
                .border(1.5.dp, KyoraPrimary.copy(alpha = 0.55f), RoundedCornerShape(50)),
            contentAlignment = Alignment.Center,
        ) {
            AsyncImage(
                model = popup.imageUrl,
                contentDescription = null,
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(50)),
            )
        }
    } else if (popup.icon == "kyora") {
        KyoraFaceAvatar(size = 72.dp)
    } else {
        Box(
            Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(50))
                .background(KyoraPrimary.copy(alpha = 0.14f))
                .border(1.dp, KyoraPrimary.copy(alpha = 0.35f), RoundedCornerShape(50)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                popupMarkIcon(popup.icon),
                contentDescription = null,
                tint = KyoraPrimary,
                modifier = Modifier.size(28.dp),
            )
        }
    }
}

private fun popupMarkIcon(icon: String) = when (icon) {
    "info" -> KyoraIcons.Info
    "update" -> KyoraIcons.NewReleases
    "link" -> KyoraIcons.OpenInNew
    "gift" -> KyoraIcons.Star
    "admin" -> KyoraIcons.AdminPanelSettings
    else -> KyoraIcons.Info
}

private fun popupLinkIcon(popup: BroadcastPopup) = when {
    popup.link.contains("instagram", true) -> KyoraIcons.Person
    popup.link.contains("github", true) -> KyoraIcons.OpenInNew
    popup.link.contains("youtu", true) -> KyoraIcons.PlayCircle
    popup.link.contains("t.me", true) -> KyoraIcons.Send
    else -> KyoraIcons.OpenInNew
}
