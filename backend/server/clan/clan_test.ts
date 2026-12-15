// Uji kerangka Clan tahap 1:  deno test --allow-read backend/server/clan/
// Tanpa impor eksternal: sandbox/CI tidak selalu bisa menjangkau jsr.io.
function assert(kondisi: unknown, pesan = "assert gagal"): asserts kondisi {
  if (!kondisi) throw new Error(pesan);
}
function assertEquals(aktual: unknown, harap: unknown, pesan = ""): void {
  const a = JSON.stringify(aktual), h = JSON.stringify(harap);
  if (a !== h) throw new Error(`${pesan} harap ${h}, dapat ${a}`.trim());
}
import { tanganiRuteClan } from "./index.ts";
import { PERINGKAT_ROLE, ROLE_CLAN, roleSah } from "./permission.ts";
import { GalatClan, keBalasan } from "./errors.ts";
import type { ClanDeps } from "./types.ts";

const deps = {} as ClanDeps;
const konteks = (path: string, method = "GET") => ({
  req: new Request(`http://x${path}`, { method }),
  path,
  method,
  q: new URL(`http://x${path}`).searchParams,
  deps,
});

Deno.test("tahap 1: tidak ada rute /clan yang menjawab (perilaku server tidak berubah)", async () => {
  for (const p of ["/clan", "/clan/me", "/clan/list", "/clan/abc/members"]) {
    assertEquals(await tanganiRuteClan(konteks(p)), null, p);
  }
});

Deno.test("rute non-clan tidak disentuh", async () => {
  for (const p of ["/health", "/friends", "/clanx", "/clans"]) {
    assertEquals(await tanganiRuteClan(konteks(p)), null, p);
  }
});

Deno.test("role & peringkat sama dengan seed clan_roles di migrasi", async () => {
  const sql = await Deno.readTextFile(new URL("../../migrations/20261222_kyora_clan_fondasi.sql", import.meta.url));
  const blok = sql.match(/INSERT INTO public\.clan_roles[\s\S]*?ON CONFLICT/)?.[0] ?? "";
  const seed = [...blok.matchAll(/\('(\w+)',\s*(\d+),/g)].map((m) => [m[1], Number(m[2])]);
  assertEquals(seed.length, ROLE_CLAN.length);
  for (const [role, rank] of seed) assertEquals(PERINGKAT_ROLE[role as keyof typeof PERINGKAT_ROLE], rank, String(role));
});

Deno.test("peringkat role berurutan tegas dan roleSah menolak nilai asing", () => {
  const n = ROLE_CLAN.map((r) => PERINGKAT_ROLE[r]);
  for (let i = 1; i < n.length; i++) assert(n[i - 1] > n[i]);
  assert(roleSah("leader"));
  for (const v of ["raja", "", null, undefined, 3, "__proto__", "toString"]) assertEquals(roleSah(v), false, String(v));
});

Deno.test("GalatClan menjadi balasan {error}; galat lain dilempar lagi", async () => {
  const fail = (s: number, m: string) => new Response(JSON.stringify({ error: m }), { status: s });
  const r = keBalasan(new GalatClan(403, "Tidak boleh."), fail);
  assertEquals(r.status, 403);
  assertEquals(await r.json(), { error: "Tidak boleh." });
  let dilempar = false;
  try { keBalasan(new Error("db mati"), fail); } catch { dilempar = true; }
  assert(dilempar);
});
