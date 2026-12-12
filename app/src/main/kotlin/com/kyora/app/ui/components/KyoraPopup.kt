package com.kyora.app.ui.components

import com.kyora.app.ui.theme.KyoraBiruPopup
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kyora.app.ui.theme.KacaDialog
import com.kyora.app.ui.theme.KyoraGarisPopup
import com.kyora.app.ui.theme.KyoraKolomPopup
import androidx.compose.material3.OutlinedTextFieldDefaults
import com.kyora.app.ui.theme.KyoraSecondary

/**
 * Permukaan bersama semua popup: hitam keunguan pekat, sudut besar, dan bingkai ungu tipis.
 * Dipasang sebelum `padding` pemanggil.
 */
fun Modifier.permukaanPopup(): Modifier {
    val bentuk = RoundedCornerShape(28.dp)
    return this
        .clip(bentuk)
        .background(KacaDialog)
        .border(1.dp, KyoraGarisPopup, bentuk)
}

/** Garis kecil di puncak popup dan sheet — netral, tanpa warna aksen. */
@Composable
fun KyoraDragHandle() {
    Box(
        Modifier
            .padding(top = 12.dp, bottom = 10.dp)
            .size(width = 44.dp, height = 4.dp)
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.22f))
    )
}

/**
 * Pengganti `AlertDialog` bawaan Material dengan gaya Kyora. Nama parameternya sama, jadi
 * pemanggil cukup mengganti nama fungsinya. [containerColor] dan [shape] diterima supaya
 * pemanggil lama tetap cocok, tetapi tampilannya mengikuti [permukaanPopup].
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun KyoraAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    containerColor: Color = Color.Unspecified,
    shape: Shape? = null,
    /** Tindakan yang menghapus atau mencabut sesuatu: tombol utamanya merah. */
    bahaya: Boolean = false,
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier
                .padding(horizontal = 24.dp, vertical = 24.dp)
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .permukaanPopup()
                .padding(start = 22.dp, end = 22.dp, bottom = 20.dp),
        ) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                KyoraDragHandle()
            }
            // Warna dasar yang sama untuk SEMUA popup: judul terang, isi redup. Tanpa ini teks
            // yang tidak diberi warna jatuh ke warna bawaan Material dan terlihat kusam.
            if (title != null) {
                Spacer(Modifier.height(6.dp))
                CompositionLocalProvider(
                    LocalContentColor provides KyoraForeground,
                    LocalTextStyle provides LocalTextStyle.current.merge(
                        TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                    ),
                ) { title() }
            }
            if (text != null) {
                Spacer(Modifier.height(12.dp))
                Box(Modifier.weight(1f, fill = false)) {
                    CompositionLocalProvider(
                        LocalContentColor provides KyoraMutedForeground,
                        LocalTextStyle provides LocalTextStyle.current.merge(
                            TextStyle(fontSize = 12.sp, lineHeight = 18.sp),
                        ),
                    ) { text() }
                }
            }
            Spacer(Modifier.height(20.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (dismissButton != null) {
                    TombolPopup(KyoraSecondary, Modifier.weight(1f), dismissButton)
                }
                TombolPopup(
                    if (bahaya) Color(0xFFDC2626) else KyoraBiruPopup,
                    Modifier.weight(1f),
                    confirmButton,
                )
            }
        }
    }
}

/** Wadah pil selebar kolomnya untuk tombol popup. */
@Composable
private fun TombolPopup(latar: Color, modifier: Modifier, isi: @Composable () -> Unit) {
    Box(
        modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(50))
            .background(latar),
        contentAlignment = Alignment.Center,
        propagateMinConstraints = true,
    ) {
        // TextButton memakai warna `primary` (biru) — di atas pil biru jadi tak terbaca.
        // Dibuat putih supaya semua popup seragam seperti "Keluar dari akun?".
        MaterialTheme(colorScheme = MaterialTheme.colorScheme.copy(primary = Color.White)) {
            CompositionLocalProvider(
                LocalTextStyle provides LocalTextStyle.current.merge(
                    TextStyle(fontWeight = FontWeight.Bold),
                ),
            ) { isi() }
        }
    }
}

/** Warna kolom isian di popup, dipakai semua `OutlinedTextField` di dalam dialog. */
@Composable
fun warnaKolomPopup() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = KyoraKolomPopup,
    unfocusedContainerColor = KyoraKolomPopup,
    focusedBorderColor = com.kyora.app.ui.theme.KyoraPrimary,
    unfocusedBorderColor = KyoraGarisPopup,
    focusedTextColor = KyoraForeground,
    unfocusedTextColor = KyoraForeground,
    focusedLabelColor = com.kyora.app.ui.theme.KyoraPrimary,
    unfocusedLabelColor = KyoraMutedForeground,
    cursorColor = com.kyora.app.ui.theme.KyoraPrimary,
)
