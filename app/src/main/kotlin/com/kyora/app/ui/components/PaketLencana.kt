package com.kyora.app.ui.components

/**
 * **Paket lencana** — gaya siap pakai, bukan pilihan satuan (warna/bentuk/ikon).
 *
 * Disimpan sebagai kode [GayaTagDev] biasa, jadi perangkat lain tetap menggambarnya dengan
 * [gayaTagDev] tanpa perlu tahu soal paket.
 *
 *  • **Admin**: rapi, tanpa sayap, hanya kilau halus.
 *  • **Developer**: megah — sayap mengepak, medali berbingkai, kerlip. Kode paket Developer selalu
 *    memuat bingkai medali (segmen ke-5) — itulah penanda "khusus Developer" yang juga dipakai server.
 */
data class PaketLencana(
    val id: String,
    val nama: String,
    val kode: String,
    val khususDev: Boolean,
)

val PAKET_ADMIN: List<PaketLencana> = listOf(
    PaketLencana("a_biru", "Biru Perisai", "azure.kapsul.perisai", false),
    PaketLencana("a_zamrud", "Zamrud", "emerald.kapsul.verified.hutan", false),
    PaketLencana("a_laut", "Laut", "teal.pita.star.laut", false),
    PaketLencana("a_ungu", "Ungu Kilau", "violet.kapsul.kilau.galaksi", false),
    PaketLencana("a_emas", "Emas", "amber.kapsul.kilau.emas", false),
    PaketLencana("a_sakura", "Sakura", "rose.kapsul.hati.sakura", false),
    PaketLencana("a_malam", "Malam", "slate.kapsul.kode.malam", false),
    PaketLencana("a_lava", "Lava", "crimson.kapsul.api.lava", false),
    PaketLencana("a_es", "Es Jernih", "cyan.kapsul.kilau.es", false),
    PaketLencana("a_senja", "Senja", "orange.pita.star.senja", false),
)

val PAKET_DEV: List<PaketLencana> = listOf(
    PaketLencana("d_kaisar", "Kaisar Emas", "amber.walet.mahkota.emas.kaisar", true),
    PaketLencana("d_aurora", "Aurora Agung", "violet.lancip.mahkota.aurora.aurora", true),
    PaketLencana("d_kosmik", "Kosmik", "magenta.walet.permata.kosmik.orbit", true),
    PaketLencana("d_naga", "Naga Api", "crimson.lancip.api.lava.api", true),
    PaketLencana("d_kristal", "Kristal Es", "cyan.walet.kilau.es.berlian", true),
    PaketLencana("d_petir", "Petir Galaksi", "indigo.walet.petir.galaksi.cincin", true),
    PaketLencana("d_dewi", "Sakura Dewi", "pink.walet.hati.sakura.glow", true),
    PaketLencana("d_rimba", "Rimba Raja", "lime.walet.star.hutan.orbit", true),
    PaketLencana("d_spektrum", "Spektrum", "teal.walet.permata.spektrum.aurora", true),
    PaketLencana("d_obsidian", "Obsidian", "slate.lancip.kode.obsidian.kaisar", true),
    PaketLencana("d_utama", "Cahaya Utama", "amber.walet.mahkota.utama.kaisar", true),
    PaketLencana("d_senja", "Senja Agung", "orange.lancip.api.senja.api", true),
)

/** Kode gaya memakai bingkai medali (segmen ke-5 terisi) → khusus Developer. */
fun kodeKhususDev(kode: String): Boolean =
    kode.trim().lowercase().split(".").getOrNull(4).orEmpty().let { it.isNotBlank() && it != "bawaan" }
