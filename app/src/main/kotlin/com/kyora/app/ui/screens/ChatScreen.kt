package com.kyora.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Brush
import coil.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.layout.heightIn
import com.kyora.app.data.ImageUpload
import com.kyora.app.KyoraApplication
import com.kyora.app.data.InboxItem
import com.kyora.app.ui.components.UserAvatar
import com.kyora.app.ui.components.kyoraBackdropBrush
import com.kyora.app.ui.components.KyoraTopBar
import com.kyora.app.ui.components.waktuRingkas
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraAccent
import com.kyora.app.ui.theme.KyoraBorder
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraInput
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Percakapan pribadi antara pengguna dan pemilik aplikasi.
 *
 * Aturan yang berlaku (dijaga server, bukan hanya tampilan):
 *
 *  • Pengguna biasa hanya bisa mengirim **ke pemilik** — tidak ada jalur pengguna ke pengguna.
 *  • Pemilik bisa membalas siapa pun.
 *  • Kedua arah memakai satu "kunci percakapan", jadi balasan selalu masuk ke percakapan yang sama.
 *
 * Pembaruan berkala: percakapan diambil ulang setiap 10 detik selama layar ini terbuka, jadi
 * balasan muncul sendiri tanpa perlu keluar-masuk layar.
 */
@Composable
fun ChatScreen(
    peerId: String,
    peerName: String,
    peerAvatar: String?,
    /** `true` bila yang membuka adalah pemilik (menentukan ke mana pesan ditujukan). */
    ownerView: Boolean,
    onBack: () -> Unit,
) {
    val repo = KyoraApplication.repo
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var pesan by remember { mutableStateOf<List<InboxItem>>(emptyList()) }
    var draft by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var mengunggah by remember { mutableStateOf(false) }

    suspend fun muat() {
        repo.cloud.chatThread(peerId)
            .onSuccess { pesan = it }
            .onFailure { error = it.message }
    }

    // Pemilih gambar bawaan Android. Berkasnya langsung diunggah ke layanan gambar; yang dikirim
    // ke backend hanya URL-nya, jadi database chat tetap ringan.
    val pilihGambar = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.GetContent(),
    ) { uri ->
        if (uri != null) {
            mengunggah = true
            error = null
            scope.launch {
                ImageUpload.upload(context, uri)
                    .onSuccess { url ->
                        repo.sendChat(url, to = if (ownerView) peerId else null)
                            .onSuccess { muat() }
                            .onFailure { error = it.message }
                    }
                    .onFailure { error = it.message ?: "Gagal mengunggah gambar" }
                mengunggah = false
            }
        }
    }

    LaunchedEffect(peerId) {
        muat()
        // Tandai pesan masuk sudah dibaca begitu percakapan dibuka.
        runCatching { repo.markInboxRead() }
        while (true) {
            delay(8_000)
            muat()
        }
    }

    // Selalu turun ke pesan terbaru saat daftar bertambah.
    LaunchedEffect(pesan.size) {
        if (pesan.isNotEmpty()) listState.animateScrollToItem(pesan.lastIndex)
    }

    val aku = repo.currentUser

    Column(
        Modifier
            .fillMaxSize()
            .background(kyoraBackdropBrush())
            .imePadding(),
    ) {
        KyoraTopBar(
            title = if (ownerView) peerName else "Chat dengan Pemilik",
            subtitle = if (ownerView) peerId.take(18) + "…" else "Hanya pemilik yang bisa mengirim pesan",
            onBack = onBack,
        )

        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            UserAvatar(peerAvatar, peerName, size = 26.dp)
            Spacer(Modifier.width(8.dp))
            Text(
                if (ownerView) "Percakapan dengan $peerName" else "Pemilik Kyora",
                color = KyoraMutedForeground,
                fontSize = 10.5.sp,
            )
            if (!ownerView) {
                Spacer(Modifier.width(6.dp))
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(KyoraAccent.copy(alpha = 0.18f))
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                ) {
                    Text("PEMILIK", color = KyoraAccent, fontSize = 8.5.sp, fontWeight = FontWeight.Black)
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 16.dp, end = 16.dp, top = 14.dp, bottom = 14.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (pesan.isEmpty()) {
                item {
                    Box(
                        Modifier.fillMaxWidth().padding(top = 60.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            if (ownerView) "Belum ada pesan dari $peerName."
                            else "Belum ada pesan. Tulis pertanyaanmu ke pemilik di bawah.",
                            color = KyoraMutedForeground,
                            fontSize = 11.5.sp,
                        )
                    }
                }
            }
            items(pesan, key = { it.id }) { item ->
                val dariAku = item.fromId == aku?.id
                Bubble(item = item, dariAku = dariAku, ownerView = ownerView)
            }
        }

        error?.let {
            Text(
                it,
                color = androidx.compose.ui.graphics.Color(0xFFF43F5E),
                fontSize = 10.5.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }

        // Kolom tulis. Sama pola dengan kotak komentar: teks lalu tombol kirim.
        Row(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Lampiran gambar. Saat mengunggah, tombolnya berubah jadi penanda cincin.
            Box(
                Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(KyoraCard)
                    .border(1.dp, KyoraBorder, RoundedCornerShape(15.dp))
                    .clickable(enabled = !mengunggah) { pilihGambar.launch("image/*") },
                contentAlignment = Alignment.Center,
            ) {
                if (mengunggah) {
                    com.kyora.app.ui.components.KyoraFaceLoadingRing(size = 32.dp)
                } else {
                    Icon(
                        KyoraIcons.MovieCreation,
                        contentDescription = "Kirim gambar",
                        tint = KyoraMutedForeground,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(KyoraInput)
                    .border(1.dp, KyoraBorder, RoundedCornerShape(16.dp))
                    .padding(horizontal = 13.dp, vertical = 11.dp),
            ) {
                if (draft.isBlank()) {
                    Text("Tulis pesan…", color = KyoraMutedForeground, fontSize = 12.sp)
                }
                BasicTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    textStyle = TextStyle(color = KyoraForeground, fontSize = 12.5.sp),
                    cursorBrush = SolidColor(KyoraPrimary),
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.width(9.dp))
            val bisaKirim = draft.isNotBlank() && !sending
            Box(
                Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(if (bisaKirim) KyoraPrimary else KyoraCard)
                    .border(1.dp, if (bisaKirim) KyoraPrimary else KyoraBorder, RoundedCornerShape(15.dp))
                    .clickable(enabled = bisaKirim) {
                        val isi = draft.trim()
                        draft = ""
                        sending = true
                        scope.launch {
                            repo.sendChat(isi, to = if (ownerView) peerId else null)
                                .onSuccess { error = null; muat() }
                                .onFailure { error = it.message; draft = isi }
                            sending = false
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    KyoraIcons.Send,
                    contentDescription = "Kirim",
                    tint = if (bisaKirim) KyoraForeground else KyoraMutedForeground,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

/**
 * Satu gelembung pesan.
 *
 * Dua arah dibedakan dengan tiga hal sekaligus supaya tidak pernah ambigu: posisi (kanan/kiri),
 * warna (aksen lembut untuk pesan sendiri, permukaan netral untuk pesan lawan), dan bentuk sudut
 * (sisi yang "menempel" ke pengirim lebih tajam). Isinya bisa teks, atau gambar bila pesannya
 * berupa URL gambar hasil unggahan.
 */
@Composable
private fun Bubble(item: InboxItem, dariAku: Boolean, ownerView: Boolean) {
    val bentuk = RoundedCornerShape(
        topStart = 18.dp,
        topEnd = 18.dp,
        bottomStart = if (dariAku) 18.dp else 6.dp,
        bottomEnd = if (dariAku) 6.dp else 18.dp,
    )
    val gambar = ImageUpload.isImageUrl(item.body)
    val pembukaTautan = androidx.compose.ui.platform.LocalUriHandler.current

    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = if (dariAku) Arrangement.End else Arrangement.Start,
    ) {
        if (!dariAku) {
            UserAvatar(item.fromAvatar, item.fromName, size = 28.dp)
            Spacer(Modifier.width(8.dp))
        }

        Column(
            Modifier.fillMaxWidth(0.8f),
            horizontalAlignment = if (dariAku) Alignment.End else Alignment.Start,
        ) {
            // Nama pengirim hanya di sisi lawan — pesan sendiri tidak perlu menyebut diri sendiri.
            if (!dariAku) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        item.fromName,
                        color = KyoraMutedForeground,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (ownerView) {
                        Spacer(Modifier.width(5.dp))
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .background(KyoraAccent.copy(alpha = 0.16f))
                                .padding(horizontal = 6.dp, vertical = 1.dp),
                        ) {
                            Text("PEMILIK", color = KyoraAccent, fontSize = 7.5.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
            }

            Box(
                Modifier
                    .clip(bentuk)
                    .background(
                        if (dariAku) {
                            Brush.linearGradient(
                                listOf(
                                    KyoraPrimary.copy(alpha = 0.30f),
                                    KyoraPrimary.copy(alpha = 0.16f),
                                ),
                            )
                        } else {
                            Brush.linearGradient(listOf(KyoraCard, KyoraCard))
                        },
                    )
                    .border(
                        1.dp,
                        if (dariAku) KyoraPrimary.copy(alpha = 0.40f) else KyoraBorder,
                        bentuk,
                    )
                    .padding(if (gambar) 5.dp else 12.dp),
            ) {
                if (gambar) {
                    AsyncImage(
                        model = item.body,
                        contentDescription = "Gambar dari ${item.fromName}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { runCatching { pembukaTautan.openUri(item.body) } },
                    )
                } else {
                    Text(
                        item.body,
                        color = KyoraForeground,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                    )
                }
            }

            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (gambar) {
                    // Beri tahu bahwa yang dikirim adalah gambar, bukan tautan mentah.
                    Text("Gambar · ", color = KyoraMutedForeground.copy(alpha = 0.85f), fontSize = 9.sp)
                }
                Text(
                    (if (dariAku) "Kamu · " else "") + waktuRingkas(item.createdAt),
                    color = KyoraMutedForeground.copy(alpha = 0.85f),
                    fontSize = 9.sp,
                )
            }
        }
    }
}
