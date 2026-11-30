package com.kyora.app.ui.components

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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kyora.app.ui.theme.KacaDialog
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraSecondary

/**
 * Permukaan bersama semua popup: sudut besar, cahaya aksen yang turun dari atas, dan bingkai
 * bergradien. Dipasang sebelum `padding` pemanggil.
 */
@Composable
fun Modifier.permukaanPopup(): Modifier {
    val bentuk = RoundedCornerShape(30.dp)
    return this
        .clip(bentuk)
        .background(KacaDialog)
        .background(
            Brush.verticalGradient(
                colors = listOf(KyoraPrimary.copy(alpha = 0.22f), Color.Transparent),
                endY = 360f,
            )
        )
        .border(
            1.dp,
            Brush.verticalGradient(
                listOf(KyoraPrimary.copy(alpha = 0.75f), KyoraPrimary.copy(alpha = 0.14f))
            ),
            bentuk,
        )
}

/** Garis kecil bergradien di puncak popup dan sheet. */
@Composable
fun KyoraDragHandle() {
    Box(
        Modifier
            .padding(top = 12.dp, bottom = 10.dp)
            .size(width = 46.dp, height = 5.dp)
            .clip(RoundedCornerShape(50))
            .background(com.kyora.app.ui.theme.KyoraPrimaryBrush)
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
            if (title != null) {
                Spacer(Modifier.height(6.dp))
                title()
            }
            if (text != null) {
                Spacer(Modifier.height(12.dp))
                Box(Modifier.weight(1f, fill = false)) { text() }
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
                TombolPopup(KyoraPrimary.copy(alpha = 0.20f), Modifier.weight(1f), confirmButton)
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
    ) { isi() }
}
