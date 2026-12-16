package com.kyora.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import com.kyora.app.data.StatusGiftCache
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.geometry.Offset
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kyora.app.KyoraApplication
import com.kyora.app.data.GIFT_MAKS_HARI
import com.kyora.app.data.GIFT_MAKS_ORANG
import com.kyora.app.data.HasilKlaimGift
import com.kyora.app.data.JatahGift
import com.kyora.app.data.KONTEKS_GIFT_CHAT
import com.kyora.app.data.KONTEKS_GIFT_KOMENTAR
import com.kyora.app.data.KONTEKS_GIFT_PROFIL
import com.kyora.app.data.StatusGift
import com.kyora.app.data.XP_GIFT_PER_HARI
import com.kyora.app.data.XpStore
import com.kyora.app.data.potonganGiftHari
import com.kyora.app.data.labelBonusGift
import com.kyora.app.ui.icons.KyoraIcons
import com.kyora.app.ui.theme.KyoraBiruPopup
import com.kyora.app.ui.theme.KyoraForeground
import com.kyora.app.ui.theme.KyoraMutedForeground
import com.kyora.app.ui.theme.KyoraPrimary
import com.kyora.app.ui.theme.KyoraPrimaryBrush
import com.kyora.app.ui.theme.KyoraRose
import com.kyora.app.ui.theme.KyoraSecondary
import com.kyora.app.ui.theme.KyoraSuccess
import com.kyora.app.ui.theme.KyoraTagTeks
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Gift & Giveaway Premium — memakai bahasa visual Kyora yang sama dengan profil dan popup lain:
 * kaca putih tipis, sudut bulat, satu aksen ungu, tanpa garis tepi tebal. Ikon kado di
 * gelembung ungu jadi penanda tetap di tombol, popup, dan kartu.
 */

/** Gelembung ungu berisi ikon kado — penanda visual semua elemen gift. */
@Composable
private fun IkonGift(ukuran: Dp) {
    Box(
        Modifier.size(ukuran).clip(CircleShape).background(KyoraPrimaryBrush),
        contentAlignment = Alignment.Center,
    ) {
        Icon(KyoraIcons.Gift, contentDescription = null, tint = Color.White, modifier = Modifier.size(ukuran * 0.52f))
    }
}

/** Pil kaca ungu penanda bonus XP/level — dipakai di kartu giveaway dan popup gift. */
@Composable
private fun ChipBonusXp(teks: String, modifier: Modifier = Modifier) {
    Row(
        modifier
            .clip(RoundedCornerShape(50))
            .background(KyoraPrimary.copy(alpha = 0.16f))
            .padding(start = 9.dp, end = 13.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(KyoraIcons.Star, contentDescription = null, tint = KyoraTagTeks, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(6.dp))
        Text(teks, color = KyoraTagTeks, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
    }
}

/**
 * Tombol pembuka gift/giveaway. Tampil hanya untuk akun yang punya sisa masa Premium.
 *
 *  - [penuh] = false: pil kecil berikon (di atas kolom tulis chat dan komentar).
 *  - [penuh] = true: baris selebar kolom dengan gelembung ikon, keterangan, dan kilau ungu
 *    khas elemen Premium (di profil pengguna).
 */
@Composable
fun TombolGift(
    label: String,
    modifier: Modifier = Modifier,
    penuh: Boolean = false,
    keterangan: String? = null,
    onClick: () -> Unit,
) {
    val sampai = KyoraApplication.repo.currentUser?.premiumUntil ?: 0L
    if (sampai <= System.currentTimeMillis()) return
    if (penuh) {
        val bentuk = RoundedCornerShape(50)
        Row(
            modifier
                .heightIn(min = 58.dp)
                .clip(bentuk)
                .background(
                    Brush.horizontalGradient(
                        listOf(KyoraPrimary.copy(alpha = 0.30f), KyoraPrimary.copy(alpha = 0.08f)),
                    ),
                )
                .borderKilau(bentuk, 1.dp)
                .clickable(onClick = onClick)
                .padding(start = 9.dp, end = 16.dp, top = 9.dp, bottom = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IkonGift(40.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(label, color = KyoraForeground, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                if (keterangan != null) {
                    Text(
                        keterangan,
                        color = KyoraMutedForeground,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Icon(
                KyoraIcons.ChevronRight,
                contentDescription = null,
                tint = KyoraMutedForeground,
                modifier = Modifier.size(20.dp),
            )
        }
    } else {
        Row(
            modifier
                .clip(RoundedCornerShape(50))
                .background(KyoraPrimary.copy(alpha = 0.16f))
                .clickable { onClick() }
                .padding(start = 10.dp, end = 14.dp, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(KyoraIcons.Gift, contentDescription = null, tint = KyoraTagTeks, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, color = KyoraTagTeks, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/** Teks ungu–emas dengan kilau yang terus menyapu, penanda khas gift Premium. */
@Composable
fun TeksKilau(teks: String, fontSize: TextUnit, modifier: Modifier = Modifier) {
    val waktu by rememberInfiniteTransition(label = "kilauGift").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing)),
        label = "waktuKilauGift",
    )
    val lebar = 260f
    val x = waktu * lebar * 2f
    Text(
        teks,
        modifier = modifier,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        style = TextStyle(
            brush = Brush.linearGradient(
                listOf(KyoraPrimary, Color(0xFFFFD76A), Color.White, Color(0xFFFF8AD8), KyoraPrimary),
                start = Offset(x - lebar, 0f),
                end = Offset(x + lebar, 0f),
                tileMode = TileMode.Mirror,
            ),
            fontSize = fontSize,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.6.sp,
        ),
    )
}

/** Popup di atas Chat Global untuk gift yang sedang tidak terlihat di layar. */
@Composable
fun PopupGift(pengirim: String, status: StatusGift, keAtas: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val bentuk = RoundedCornerShape(50)
    Row(
        modifier
            .clip(bentuk)
            .background(Color(0xF21A1426))
            .borderKilau(bentuk, 1.5.dp)
            .clickable(onClick = onClick)
            .padding(start = 8.dp, end = 14.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IkonGift(30.dp)
        Spacer(Modifier.width(9.dp))
        Column(Modifier.weight(1f, fill = false)) {
            TeksKilau("$pengirim kirim Gift Premium", fontSize = 12.sp)
            Text(
                "${status.days} hari · sisa ${status.slots - status.claimed} slot · ketuk untuk lihat ${if (keAtas) "↑" else "↓"}",
                color = KyoraMutedForeground,
                fontSize = 10.5.sp,
                maxLines = 1,
            )
        }
    }
}

/** Kartu giveaway di chat global dan komentar. */
@Composable
fun KartuGiveaway(id: String, modifier: Modifier = Modifier) {
    val repo = KyoraApplication.repo
    val scope = rememberCoroutineScope()
    val status = StatusGiftCache.peta[id]
    var galat by remember(id) { mutableStateOf<String?>(null) }
    var mengklaim by remember(id) { mutableStateOf(false) }
    var hasilKlaim by remember(id) { mutableStateOf<HasilKlaimGift?>(null) }

    LaunchedEffect(id) {
        while (true) {
            repo.cloud.statusGift(id).onSuccess { st ->
                // Giveaway milikku: tiap ada klaim baru, XP pemberi bertambah → popup naik level.
                if (st.own) {
                    val dasar = repo.giftDirayakan(id)
                    if (dasar < 0) {
                        repo.setGiftDirayakan(id, st.claimed)
                    } else if (st.claimed > dasar) {
                        repo.setGiftDirayakan(id, st.claimed)
                        XpStore.catatBonusGift((st.claimed - dasar).toLong() * st.days * st.xpPerHari)
                    }
                }
            }
            if (StatusGiftCache.peta[id]?.selesai == true) break
            delay(15_000)
        }
    }

    val s = status
    val progres by animateFloatAsState(
        targetValue = if (s == null) 0f else (s.claimed.toFloat() / s.slots.coerceAtLeast(1)).coerceIn(0f, 1f),
        animationSpec = tween(420),
        label = "progresGiveaway",
    )

    // Hitung mundur sampai klaim dibuka.
    var sekarang by remember(id) { mutableStateOf(System.currentTimeMillis()) }
    val bukaPada = s?.bukaPada ?: 0L
    LaunchedEffect(bukaPada) {
        sekarang = System.currentTimeMillis()
        while (sekarang < bukaPada) {
            delay(200)
            sekarang = System.currentTimeMillis()
        }
    }
    val tunggu = ((bukaPada - sekarang + 999) / 1000).coerceAtLeast(0L)

    val bentukKartu = RoundedCornerShape(22.dp)
    Column(
        modifier
            .fillMaxWidth()
            .clip(bentukKartu)
            .background(Brush.linearGradient(listOf(KyoraPrimary.copy(alpha = 0.34f), Color(0x33FFC53D), KyoraPrimary.copy(alpha = 0.10f))))
            .borderKilau(bentukKartu, 1.5.dp)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IkonGift(42.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                TeksKilau("GIFT PREMIUM", fontSize = 12.sp)
                Text(
                    if (s == null) "Memuat…" else "${s.days} hari untuk ${s.slots} orang",
                    color = KyoraForeground,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
        }
        if (s == null) return@Column

        if (s.pesan.isNotBlank()) {
            Text(
                s.pesan,
                color = KyoraForeground,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .padding(horizontal = 12.dp, vertical = 9.dp),
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.10f)),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(progres)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(KyoraPrimaryBrush),
                )
            }
            Text("${s.claimed}/${s.slots} sudah diklaim", color = KyoraMutedForeground, fontSize = 11.sp)
        }

        // Bonus XP milik PEMBERI: 5 level (5.000 XP) per hari yang berhasil diklaim orang lain.
        if (s.own) ChipBonusXp("Bonusmu ${labelBonusGift(s.days * s.claimed, s.xpPerHari)}")

        val keterangan = when {
            s.mine -> "Sudah kamu klaim"
            s.own -> "Giveaway milikmu"
            s.claimed >= s.slots -> "Kuota habis"
            s.ended -> "Sudah berakhir"
            s.klaimTutup -> s.alasanKlaimTutup.ifBlank {
                "Premium kamu sudah ${s.premiumJam / 24} hari, klaim ditutup sampai di bawah ${s.klaimMaksHari} hari."
            }
            else -> null
        }
        if (keterangan != null) {
            Row(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.10f))
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (s.mine) {
                    Icon(KyoraIcons.CheckCircle, contentDescription = null, tint = KyoraSuccess, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                }
                Text(keterangan, color = KyoraForeground, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        } else {
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 46.dp)
                    .clip(RoundedCornerShape(50))
                    .background(KyoraPrimaryBrush)
                    .clickable(enabled = !mengklaim && tunggu == 0L) {
                        mengklaim = true
                        galat = null
                        scope.launch {
                            repo.cloud.klaimGift(id)
                                .onSuccess {
                                    hasilKlaim = it
                                    repo.pastikanSesi(paksa = true)
                                }
                                .onFailure { galat = it.message }
                            repo.cloud.statusGift(id)
                            mengklaim = false
                        }
                    },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!mengklaim) {
                    Icon(KyoraIcons.Gift, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    when {
                        mengklaim -> "Mengklaim…"
                        tunggu > 0 -> "Bisa diklaim dalam ${tunggu}s"
                        else -> "Klaim Premium"
                    },
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        hasilKlaim?.let { h ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(KyoraSuccess.copy(alpha = 0.14f))
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(KyoraIcons.CheckCircle, contentDescription = null, tint = KyoraSuccess, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Column {
                    Text("Klaim berhasil", color = KyoraForeground, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    Text(
                        "+${s.days} hari Premium sudah masuk ke akunmu",
                        color = KyoraMutedForeground,
                        fontSize = 11.sp,
                    )
                }
            }
        }
        galat?.let {
            Text(
                it,
                color = KyoraRose,
                fontSize = 11.5.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(KyoraRose.copy(alpha = 0.12f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }
    }
}

/**
 * Popup gift. [keUserId] terisi = gift ke satu orang; kosong = giveaway di [room] atau komentar
 * [episodeSlug]. Rangka popup sama dengan [KyoraAlertDialog] (kaca, sudut 28dp, pegangan di atas,
 * tombol pil), hanya isinya dibuat khusus gift.
 */
@Composable
fun DialogGift(
    onTutup: () -> Unit,
    keUserId: String = "",
    keNama: String = "",
    room: String = "",
    episodeSlug: String = "",
    animeSlug: String = "",
    /** `profil` | `chat_global` | `komentar`; kosong = ditebak dari tujuan. */
    konteks: String = "",
    onTerkirim: () -> Unit = {},
) {
    val repo = KyoraApplication.repo
    val scope = rememberCoroutineScope()
    var hari by remember { mutableStateOf("10") }
    var orang by remember { mutableStateOf("5") }
    var mengirim by remember { mutableStateOf(false) }
    var pesanGift by remember { mutableStateOf("") }
    var jeda by remember { mutableStateOf(0) }
    var galat by remember { mutableStateOf<String?>(null) }
    var info by remember { mutableStateOf<String?>(null) }
    val langsung = keUserId.isNotBlank()
    // Konteks harus sama dengan yang dikenal server; tanpa konteks, tebak dari tujuan (sama seperti backend).
    val konteksKirim = konteks.ifBlank {
        when {
            langsung -> KONTEKS_GIFT_PROFIL
            room.isNotBlank() -> KONTEKS_GIFT_CHAT
            else -> KONTEKS_GIFT_KOMENTAR
        }
    }
    // Sisa jatah jendela dari server: dipakai membatasi pilihan hari & ditampilkan ke pengguna.
    var jatah by remember(konteksKirim, keUserId, room) { mutableStateOf<JatahGift?>(null) }
    LaunchedEffect(konteksKirim, keUserId, room) {
        repo.cloud.jatahGift(keUserId, konteksKirim, room).onSuccess { jatah = it }
    }
    val h = hari.toIntOrNull() ?: 0
    val n = if (langsung) 1 else orang.toIntOrNull() ?: 0
    // Batas hari: batas per gift + sisa jatah (giveaway juga dibatasi batas klaim per orang).
    val batasHari = listOfNotNull(
        GIFT_MAKS_HARI,
        jatah?.batasHari,
        if (langsung) null else jatah?.klaimHari,
    ).min().coerceAtLeast(1)
    val sisa = ((repo.currentUser?.premiumUntil ?: 0L) - System.currentTimeMillis())
        .coerceAtLeast(0L) / 86_400_000.0
    // Semua dalam hari penuh: potongan 0,5 hari per 1 hari, dibulatkan ke atas.
    val dibagikan = h.toLong() * n
    val potongan = potonganGiftHari(dibagikan)
    val total = dibagikan + potongan
    val cukup = total <= sisa
    // Gift maupun giveaway: maks 30 hari per orang, dibatasi sisa jatah jendela dari server.
    val sah = h in 1..batasHari && n in 1..GIFT_MAKS_ORANG && cukup && jatah?.adaJatah != false
    val namaPotongan = if (langsung) "Potongan gift" else "Potongan giveaway"

    Dialog(
        onDismissRequest = { if (!mengirim) onTutup() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            Modifier
                .padding(horizontal = 24.dp, vertical = 24.dp)
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .permukaanPopup()
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
        ) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { KyoraDragHandle() }

            Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                IkonGift(46.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        if (langsung) "Gift Premium" else "Giveaway Premium",
                        color = KyoraForeground,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        when {
                            langsung -> "untuk $keNama"
                            room.isNotBlank() -> "Dibagikan di chat ini"
                            else -> "Dibagikan di komentar episode ini"
                        },
                        color = KyoraMutedForeground,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Column(
                Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(top = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(KyoraPrimary.copy(alpha = 0.14f))
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Sisa Premium-mu", color = KyoraMutedForeground, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    Text(
                        "${sisa.toInt()} hari",
                        color = KyoraTagTeks,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }

                IsianAngka(
                    if (langsung) "Jumlah hari" else "Hari per orang",
                    "Atau ketik jumlah hari",
                    hari,
                    listOf(3, 7, 10, 15, 30).filter { it <= batasHari }.ifEmpty { listOf(batasHari) },
                ) { hari = it }
                if (!langsung) IsianAngka("Jumlah orang", "Atau ketik jumlah orang", orang, listOf(5, 10, 25, 50, 100)) { orang = it }

                // Sisa jatah per jendela: pengguna tahu kenapa pilihan harinya dibatasi.
                jatah?.let { j ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0x12FFFFFF))
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Sisa jatah ${if (langsung) "ke pengguna ini" else "di " + if (konteksKirim == KONTEKS_GIFT_KOMENTAR) "komentar" else "Chat Global"}",
                            color = KyoraMutedForeground,
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            "${j.sisaHari} dari ${j.limitHari} hari",
                            color = KyoraTagTeks,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                    Text(
                        "Jendela ${j.jendelaHari} hari · reset jam ${j.resetJam.toString().padStart(2, '0')}.00 WIB " +
                            "(±${teksSisaJatah(j.resetDalamMs)}). Sisa jatah kecil dipotong otomatis.",
                        color = KyoraMutedForeground,
                        fontSize = 11.sp,
                    )
                }

                if (!langsung) {
                    OutlinedTextField(
                        value = pesanGift,
                        onValueChange = { pesanGift = it.take(100) },
                        placeholder = { Text("Tulis pesan di gift (opsional)", fontSize = 13.sp, color = KyoraMutedForeground) },
                        maxLines = 3,
                        shape = RoundedCornerShape(16.dp),
                        colors = warnaKolomPopup(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("TIMER SEBELUM BISA DIKLAIM", color = KyoraTagTeks, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(0, 3, 5, 10).forEach { d ->
                                TombolPil(
                                    label = if (d == 0) "Tanpa" else "${d}s",
                                    latar = if (jeda == d) KyoraPrimary else Color(0x14FFFFFF),
                                    modifier = Modifier.weight(1f),
                                ) { jeda = d }
                            }
                        }
                    }
                }

                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0x12FFFFFF))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (h > 0 && n > 0) {
                        BarisRingkas(if (langsung) "Penerima dapat" else "Tiap penerima dapat", "$h hari")
                        BarisRingkas(if (langsung) "Bonus XP untukmu" else "Bonus XP untukmu tiap klaim", labelBonusGift(h))
                        BarisRingkas(namaPotongan, "$potongan hari")
                        BarisRingkas("Total dipotong dari Premium-mu", "$total hari")
                        Text(
                            "Potongan 0,5 hari tiap 1 hari yang dibagikan (dibulatkan ke atas), diambil dari Premium-mu.",
                            color = KyoraMutedForeground,
                            fontSize = 11.sp,
                        )
                    } else {
                        Text(
                            if (langsung) "Isi jumlah hari." else "Isi jumlah hari dan orang.",
                            color = KyoraMutedForeground,
                            fontSize = 12.sp,
                        )
                    }
                    if (!langsung) {
                        Text(
                            "Yang tidak diklaim dalam 7 hari kembali ke akunmu.",
                            color = KyoraMutedForeground,
                            fontSize = 11.sp,
                        )
                    }
                    if (h > 0 && n > 0 && !cukup) {
                        Text(
                            "Sisa Premium-mu tidak cukup untuk jumlah ini.",
                            color = KyoraRose,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    if (jatah?.adaJatah == false) {
                        Text(
                            "Jatah gift untuk jendela ini sudah habis. Tunggu reset berikutnya.",
                            color = KyoraRose,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                info?.let {
                    Text(
                        it,
                        color = KyoraSuccess,
                        fontSize = 12.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(KyoraSuccess.copy(alpha = 0.12f))
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                    )
                }

                galat?.let {
                    Text(
                        it,
                        color = KyoraRose,
                        fontSize = 12.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(KyoraRose.copy(alpha = 0.12f))
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TombolPil("Batal", KyoraSecondary, Modifier.weight(1f), enabled = !mengirim) { onTutup() }
                TombolPil(
                    label = if (mengirim) "Mengirim…" else "Kirim",
                    latar = KyoraBiruPopup,
                    modifier = Modifier.weight(1f),
                    ikon = if (mengirim) null else KyoraIcons.Gift,
                    enabled = sah && !mengirim,
                ) {
                    mengirim = true
                    galat = null
                    info = null
                    scope.launch {
                        repo.cloud.kirimGift(
                            h, n, keUserId, room, episodeSlug, animeSlug,
                            pesan = if (langsung) "" else pesanGift.trim(),
                            jedaDetik = if (langsung) 0 else jeda,
                            konteks = konteksKirim,
                        )
                            .onSuccess { hasil ->
                                repo.pastikanSesi(paksa = true)
                                if (langsung) {
                                    // Gift langsung: bonus XP pemberi masuk seketika (sesuai hari yang benar-benar dipakai).
                                    XpStore.catatBonusGift(hasil.hari.toLong() * XP_GIFT_PER_HARI)
                                } else if (hasil.id.isNotBlank()) {
                                    // Giveaway baru: klaim berikutnya yang dirayakan lewat popup.
                                    repo.setGiftDirayakan(hasil.id, 0)
                                }
                                onTerkirim()
                                if (hasil.dipotong) {
                                    // Server memotong jumlahnya agar tetap terkirim (bukan ditolak).
                                    info = "Terkirim ${hasil.hari} hari — dipotong otomatis dari $h hari " +
                                        "karena sisa jatah. Sisa jatah sekarang ${hasil.sisaHari} hari."
                                    hari = "${hasil.hari}"
                                    repo.cloud.jatahGift(keUserId, konteksKirim, room).onSuccess { jatah = it }
                                } else {
                                    onTutup()
                                }
                            }
                            .onFailure { galat = it.message ?: "Gagal mengirim gift" }
                        mengirim = false
                    }
                }
            }
        }
    }
}

/** Sisa waktu sampai jendela reset dalam bahasa sehari-hari: "25 menit", "3 jam", "2 hari". */
private fun teksSisaJatah(ms: Long): String {
    val menit = (ms / 60_000).coerceAtLeast(0)
    return when {
        menit < 1 -> "sebentar lagi"
        menit < 60 -> "$menit menit lagi"
        menit < 1440 -> "${menit / 60} jam lagi"
        else -> "${menit / 1440} hari lagi"
    }
}

@Composable
private fun BarisRingkas(label: String, nilai: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = KyoraMutedForeground, fontSize = 12.sp, modifier = Modifier.weight(1f))
        Text(nilai, color = KyoraForeground, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
    }
}

/** Tombol pil selebar kolomnya; meredup saat [enabled] = false. */
@Composable
private fun TombolPil(
    label: String,
    latar: Color,
    modifier: Modifier,
    ikon: ImageVector? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Row(
        modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(50))
            .background(latar.copy(alpha = if (enabled) latar.alpha else latar.alpha * 0.4f))
            .clickable(enabled = enabled, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (ikon != null) {
            Icon(ikon, contentDescription = null, tint = Color.White.copy(alpha = if (enabled) 1f else 0.5f), modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            label,
            color = Color.White.copy(alpha = if (enabled) 1f else 0.5f),
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

/** Satu isian angka: judul kecil, pil pilihan cepat, lalu kolom ketik bebas. */
@Composable
private fun IsianAngka(
    judul: String,
    petunjuk: String,
    nilai: String,
    pilihan: List<Int>,
    onUbah: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            judul.uppercase(),
            color = KyoraTagTeks,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.2.sp,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            pilihan.forEach { p ->
                val aktif = nilai == "$p"
                Box(
                    Modifier
                        .widthIn(min = 46.dp)
                        .height(38.dp)
                        .clip(RoundedCornerShape(50))
                        .then(
                            if (aktif) Modifier.background(KyoraPrimaryBrush)
                            else Modifier.background(Color(0x14FFFFFF)),
                        )
                        .clickable { onUbah("$p") }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "$p",
                        color = if (aktif) Color.White else KyoraForeground,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
        OutlinedTextField(
            value = nilai,
            onValueChange = { onUbah(it.filter(Char::isDigit).take(3)) },
            placeholder = { Text(petunjuk, fontSize = 13.sp, color = KyoraMutedForeground) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = warnaKolomPopup(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
