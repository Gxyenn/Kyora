package com.kyora.app.ui.screens

import android.widget.Toast
import com.kyora.app.ui.components.warnaKolomPopup
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyora.app.KyoraApplication
import com.kyora.app.data.ClanApi
import com.kyora.app.data.ClanHallData
import com.kyora.app.ui.components.Icon
import com.kyora.app.ui.components.KyoraPageTitle
import com.kyora.app.ui.components.RuangBawah
import com.kyora.app.ui.components.UserAvatar
import com.kyora.app.ui.components.kyoraAmbientGlow
import com.kyora.app.ui.components.kyoraClickable
import com.kyora.app.ui.icons.ClanIcons
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraAksiIsi
import com.kyora.app.ui.theme.KyoraCard
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraSecondary
import com.kyora.app.ui.theme.KyoraSuccess
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private fun formatDetik(total: Double): String {
    val s = total.coerceAtLeast(0.0).toInt()
    val m = s / 60
    val d = s % 60
    return "%02d:%02d".format(m, d)
}

/**
 * Clan Hall (nobar): state room disinkronkan lewat polling backend (belum ada WebSocket/SSE).
 * Host = Leader/Vice mengatur tontonan, play/pause, dan posisi; anggota melihat posisi & chat.
 */
@Composable
internal fun ClanHallScreen(
    api: ClanApi,
    clanId: String,
    isHost: Boolean,
    onBack: () -> Unit,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var data by remember { mutableStateOf<ClanHallData?>(null) }
    var basePos by remember { mutableStateOf(0.0) }
    var playing by remember { mutableStateOf(false) }
    var localSyncMs by remember { mutableStateOf(System.currentTimeMillis()) }
    var tick by remember { mutableIntStateOf(0) }
    var showPicker by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf("") }
    var sibuk by remember { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }

    LaunchedEffect(clanId, reload) {
        while (true) {
            api.getHall(clanId).onSuccess { d ->
                data = d
                val serverMs = runCatching { java.time.OffsetDateTime.parse(d.serverTime).toInstant().toEpochMilli() }.getOrDefault(System.currentTimeMillis())
                val updMs = runCatching { java.time.OffsetDateTime.parse(d.room.updatedAt).toInstant().toEpochMilli() }.getOrDefault(serverMs)
                val elapsed = if (d.room.isPlaying) ((serverMs - updMs).coerceAtLeast(0L) / 1000.0) else 0.0
                basePos = d.room.positionSeconds + elapsed
                playing = d.room.isPlaying
                localSyncMs = System.currentTimeMillis()
                error = null
                loading = false
            }.onFailure {
                if (data == null) error = it.message ?: "Gagal memuat Clan Hall."
                loading = false
            }
            delay(2000)
        }
    }
    LaunchedEffect(clanId) {
        while (true) {
            api.heartbeatHall(clanId)
            delay(5000)
        }
    }
    LaunchedEffect(Unit) {
        while (true) { delay(500); tick++ }
    }

    val posSekarang = remember(tick, basePos, playing, localSyncMs) {
        basePos + if (playing) ((System.currentTimeMillis() - localSyncMs) / 1000.0).coerceAtLeast(0.0) else 0.0
    }

    fun kirimState(
        animeSlug: String,
        animeTitle: String,
        episodeSlug: String,
        episodeTitle: String,
        pos: Double,
        play: Boolean,
    ) {
        if (sibuk) return
        sibuk = true
        scope.launch {
            api.updateHall(clanId, animeSlug, animeTitle, episodeSlug, episodeTitle, pos, play)
                .onSuccess {
                    basePos = pos
                    playing = play
                    localSyncMs = System.currentTimeMillis()
                    reload++
                }
                .onFailure { Toast.makeText(ctx, it.message ?: "Gagal", Toast.LENGTH_LONG).show() }
            sibuk = false
        }
    }

    BackHandler(onBack = onBack)
    Column(Modifier.fillMaxSize().kyoraAmbientGlow()) {
        KyoraPageTitle(
            title = "Clan Hall",
            subtitle = if (isHost) "Kamu host · Leader/Vice" else "Nobar bareng clan",
            onBack = onBack,
            modifier = Modifier.padding(horizontal = 16.dp),
            ringkas = true,
        )
        when {
            loading -> ClanSkeletonList(4)
            error != null -> ClanStateCard(icon = ClanIcons.ClanCrest, title = "Clan Hall Gagal Dimuat", subtitle = error ?: "Terjadi kesalahan.", actionLabel = "Coba Lagi", onAction = { loading = true; reload++ })
            data == null -> ClanStateCard(icon = ClanIcons.ClanCrest, title = "Clan Hall Kosong", subtitle = "Belum ada data room.")
            else -> {
                val d = data!!
                val room = d.room
                val adaTontonan = room.episodeSlug.isNotBlank()
                Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
                    // Penonton aktif
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Penonton aktif (${d.viewers.size})", color = KyoraForeground, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        if (isHost) {
                            TombolKecil(if (showPicker) "Tutup Picker" else "Pilih Tontonan", KyoraAksiIsi) { showPicker = !showPicker }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    if (d.viewers.isEmpty()) {
                        Text("Belum ada penonton lain.", color = KyoraMutedForeground, fontSize = 11.5.sp)
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            d.viewers.take(5).forEach { v ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    UserAvatar(name = v.name, avatarUrl = v.avatarUrl, size = 34.dp)
                                    Text(v.name.take(8), color = KyoraMutedForeground, fontSize = 9.5.sp, maxLines = 1)
                                }
                            }
                            if (d.viewers.size > 5) Text("+${d.viewers.size - 5}", color = KyoraMutedForeground, fontSize = 11.sp, modifier = Modifier.align(Alignment.CenterVertically))
                        }
                    }
                    Spacer(Modifier.height(12.dp))

                    if (showPicker && isHost) {
                        HallPicker(
                            api = api,
                            onPilih = { animeSlug, animeTitle, episodeSlug, episodeTitle ->
                                showPicker = false
                                kirimState(animeSlug, animeTitle, episodeSlug, episodeTitle, 0.0, false)
                            },
                        )
                        Spacer(Modifier.height(12.dp))
                    }

                    if (!adaTontonan) {
                        ClanStateCard(
                            icon = ClanIcons.ClanCrest,
                            title = "Belum Ada Tayangan",
                            subtitle = if (isHost) "Pilih tontonan dari katalog Kyora untuk memulai nobar." else "Host (Leader/Vice) belum memilih tontonan.",
                            actionLabel = if (isHost) "Pilih Tontonan" else null,
                            onAction = if (isHost) ({ showPicker = true }) else null,
                        )
                    } else {
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(KyoraCard).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(room.animeTitle.ifBlank { room.animeSlug }, color = KyoraForeground, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(room.episodeTitle.ifBlank { room.episodeSlug }, color = KyoraMutedForeground, fontSize = 12.sp)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text(formatDetik(posSekarang), color = KyoraPrimary, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                                Text(if (playing) "Sedang diputar" else "Dijeda", color = if (playing) KyoraSuccess else KyoraMutedForeground, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                            Text("Posisi disinkronkan lewat polling server tiap 2 detik.", color = KyoraMutedForeground, fontSize = 10.sp)
                            if (isHost) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    TombolKecil("-10 dtk", KyoraSecondary, KyoraForeground, Modifier.weight(1f)) {
                                        kirimState(room.animeSlug, room.animeTitle, room.episodeSlug, room.episodeTitle, (posSekarang - 10).coerceAtLeast(0.0), playing)
                                    }
                                    TombolKecil(if (playing) "Jeda" else "Putar", KyoraAksiIsi, modifier = Modifier.weight(1f)) {
                                        kirimState(room.animeSlug, room.animeTitle, room.episodeSlug, room.episodeTitle, posSekarang, !playing)
                                    }
                                    TombolKecil("+10 dtk", KyoraSecondary, KyoraForeground, Modifier.weight(1f)) {
                                        kirimState(room.animeSlug, room.animeTitle, room.episodeSlug, room.episodeTitle, posSekarang + 10, playing)
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    TombolKecil("Ganti Tontonan", KyoraSecondary, KyoraForeground, Modifier.weight(1f)) { showPicker = true }
                                    TombolKecil("Tutup Room", KyoraSecondary, KyoraForeground, Modifier.weight(1f)) {
                                        kirimState("", "", "", "", 0.0, false)
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("Chat Ringkas", color = KyoraForeground, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    if (d.messages.isEmpty()) {
                        Text("Belum ada obrolan di Hall.", color = KyoraMutedForeground, fontSize = 11.5.sp)
                    } else {
                        d.messages.takeLast(20).forEach { m ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.Top) {
                                Column(Modifier.weight(1f)) {
                                    Text("${m.name} · ${waktuRelatifIso(m.createdAt)}", color = KyoraPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                    Text(m.body, color = KyoraForeground, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp + RuangBawah.mini))
                }
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { if (it.length <= 300) draft = it },
                        placeholder = { Text("Tulis pesan Hall...", color = KyoraMutedForeground, fontSize = 12.sp) },
                        singleLine = true,
                        colors = warnaKolomPopup(), shape = RoundedCornerShape(18.dp),
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(
                        Modifier.size(42.dp).clip(RoundedCornerShape(50)).background(if (draft.isNotBlank()) KyoraAksiIsi else KyoraCard).kyoraClickable(enabled = draft.isNotBlank()) {
                            val txt = draft.trim()
                            if (txt.isEmpty()) return@kyoraClickable
                            draft = ""
                            scope.launch {
                                api.sendHallChat(clanId, txt).onFailure {
                                    Toast.makeText(ctx, it.message ?: "Gagal kirim", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(KyoraIcons.Send, contentDescription = "Kirim", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun HallPicker(
    api: ClanApi,
    onPilih: (String, String, String, String) -> Unit,
) {
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var daftar by remember { mutableStateOf<List<com.kyora.app.data.Anime>>(emptyList()) }
    var detail by remember { mutableStateOf<com.kyora.app.data.AnimeDetail?>(null) }
    var memuatDetail by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        loading = true
        error = null
        runCatching { KyoraApplication.repo.api.list("ongoing").items }
            .onSuccess { daftar = it.take(12); loading = false }
            .onFailure { error = it.message ?: "Katalog tidak tersedia."; loading = false }
    }
    val d = detail
    if (d != null) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.kyoraClickable { detail = null }) {
                Icon(KyoraIcons.ArrowBack, contentDescription = "Kembali", tint = KyoraForeground, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Pilih Episode · ${d.title}", color = KyoraForeground, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (d.episodes.isEmpty()) Text("Belum ada episode.", color = KyoraMutedForeground, fontSize = 11.5.sp)
            d.episodes.take(30).forEach { ep ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(KyoraCard)
                        .kyoraClickable { onPilih(d.slug, d.title, ep.slug, ep.title) }.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(ep.number ?: "-", color = KyoraPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(34.dp))
                    Text(ep.title, color = KyoraForeground, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                }
            }
        }
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Picker Tontonan (katalog Kyora)", color = KyoraForeground, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
        when {
            loading -> Text("Memuat katalog...", color = KyoraMutedForeground, fontSize = 11.5.sp)
            error != null -> Text(error ?: "Gagal memuat katalog", color = KyoraMutedForeground, fontSize = 11.5.sp)
            daftar.isEmpty() -> Text("Katalog kosong.", color = KyoraMutedForeground, fontSize = 11.5.sp)
            else -> LazyColumn(Modifier.height(220.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(daftar, key = { it.slug }) { a ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(KyoraCard)
                            .kyoraClickable {
                                if (!memuatDetail) {
                                    memuatDetail = true
                                    scope.launch {
                                        runCatching { KyoraApplication.repo.api.detail(a.slug) }
                                            .onSuccess { detail = it }
                                            .onFailure { error = it.message ?: "Gagal memuat episode." }
                                        memuatDetail = false
                                    }
                                }
                            }.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(a.title, color = KyoraForeground, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${a.status ?: ""} · ${a.episode ?: ""}", color = KyoraMutedForeground, fontSize = 10.5.sp)
                        }
                        if (memuatDetail) Text("Memuat...", color = KyoraMutedForeground, fontSize = 10.sp)
                    }
                }
            }
        }
    }
}
