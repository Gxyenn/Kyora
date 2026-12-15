/**
 *  Kyora · Clan · pintu masuk rute
 *
 *  Dipanggil sekali dari `Deno.serve` di `../index.ts`, SETELAH pemeriksaan token aplikasi dan
 *  pemblokiran (jadi semua rute Clan otomatis ikut terlindungi). Awalan rute: `/clan`.
 *
 *  Tahap 1: belum ada rute, selalu mengembalikan `null` sehingga perilaku server tidak berubah.
 *  Tiap tahap berikutnya menambah penangannya ke [PENANGAN] tanpa menyentuh `../index.ts` lagi.
 */
import type { KonteksClan, PenanganRute } from "./types.ts";

/** Daftar penangan rute, dicoba berurutan. Diisi mulai tahap 2. */
const PENANGAN: PenanganRute[] = [];

export const awalanClan = "/clan";

/** `Response` bila rute milik Clan dan tertangani; `null` bila bukan (lanjut ke rute lain). */
export async function tanganiRuteClan(k: KonteksClan): Promise<Response | null> {
  if (k.path !== awalanClan && !k.path.startsWith(`${awalanClan}/`)) return null;
  for (const penangan of PENANGAN) {
    const balasan = await penangan(k);
    if (balasan) return balasan;
  }
  return null;
}
