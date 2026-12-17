// Uji modul Clan tahap 1–5: deno test --allow-read backend/server/clan/
function assert(kondisi: unknown, pesan = "assert gagal"): asserts kondisi {
  if (!kondisi) throw new Error(pesan);
}
function assertEquals(aktual: unknown, harap: unknown, pesan = ""): void {
  const a = JSON.stringify(aktual), h = JSON.stringify(harap);
  if (a !== h) throw new Error(`${pesan} harap ${h}, dapat ${a}`.trim());
}
import { tanganiRuteClan } from "./index.ts";
import {
  bisaKelolaTarget,
  bisaUbahKeRole,
  MATRIKS_IZIN,
  PERINGKAT_ROLE,
  punyaIzin,
  ROLE_CLAN,
  roleSah,
} from "./permission.ts";
import { GalatClan, keBalasan } from "./errors.ts";
import { badgeTier, infoProgresXp, levelDariXp, nextBadgeLevel, xpMinimalLevel } from "./xp.ts";
import { hitungDailyReward } from "./reward.ts";
import { sanitasiPesan } from "./chat.ts";
import {
  decodeCursor,
  encodeCursor,
  validasiNamaClan,
  validasiTagClan,
  validasiUrlMedia,
} from "./validation.ts";
import type { ClanDeps, Identitas } from "./types.ts";

function buatDeps(opsi?: {
  user?: Identitas | null;
  // deno-lint-ignore no-explicit-any
  rowsFn?: (path: string, init?: RequestInit) => Promise<any[]>;
  // deno-lint-ignore no-explicit-any
  rpcFn?: (name: string, payload: Record<string, unknown>) => Promise<any>;
  // deno-lint-ignore no-explicit-any
  body?: any;
}): ClanDeps {
  return {
    ok: (data) => new Response(JSON.stringify({ data }), { status: 200 }),
    fail: (status, error) => new Response(JSON.stringify({ error }), { status }),
    rows: opsi?.rowsFn ?? (() => Promise.resolve([])),
    rpcJson: opsi?.rpcFn ?? (() => Promise.resolve({ ok: true })),
    identify: () => Promise.resolve(opsi?.user ?? null),
    readBody: () => Promise.resolve(opsi?.body ?? {}),
  };
}

const konteks = (path: string, method = "GET", deps = buatDeps()) => ({
  req: new Request(`http://x${path}`, { method }),
  path,
  method,
  q: new URL(`http://x${path}`).searchParams,
  deps,
});

Deno.test("rute non-clan tidak disentuh dan rute clan tak dikenal menjawab 404", async () => {
  for (const p of ["/health", "/friends", "/clanx", "/clans"]) {
    assertEquals(await tanganiRuteClan(konteks(p)), null, p);
  }
  const r404 = await tanganiRuteClan(konteks("/clan/tidak-ada/rute-palsu"));
  assert(r404 !== null);
  assertEquals(r404.status, 404);
});

Deno.test("role & peringkat sama dengan seed clan_roles di migrasi", async () => {
  const sql = await Deno.readTextFile(new URL("../../migrations/20261222_kyora_clan_fondasi.sql", import.meta.url));
  const blok = sql.match(/INSERT INTO public\.clan_roles[\s\S]*?ON CONFLICT/)?.[0] ?? "";
  const seed = [...blok.matchAll(/\('(\w+)',\s*(\d+),/g)].map((m) => [m[1], Number(m[2])]);
  assertEquals(seed.length, ROLE_CLAN.length);
  for (const [role, rank] of seed) assertEquals(PERINGKAT_ROLE[role as keyof typeof PERINGKAT_ROLE], rank, String(role));
});

Deno.test("matriks izin TypeScript sama dengan seed clan_role_permissions di migrasi tahap 2", async () => {
  const sql = await Deno.readTextFile(new URL("../../migrations/20261223_kyora_clan_tahap2.sql", import.meta.url));
  const blok = sql.match(/INSERT INTO public\.clan_role_permissions[\s\S]*?ON CONFLICT/)?.[0] ?? "";
  // 20270110 mencabut edit_clan/edit_settings dari vice — ikuti keadaan terbaru.
  const pairs = [...blok.matchAll(/\('(\w+)',\s*'([a-z_]+)'\)/g)]
    .map((m) => `${m[1]}:${m[2]}`)
    .filter((p) => !["vice:edit_clan", "vice:edit_settings"].includes(p));
  const tsPairs: string[] = [];
  for (const r of ROLE_CLAN) {
    for (const p of MATRIKS_IZIN[r]) tsPairs.push(`${r}:${p}`);
  }
  assertEquals(pairs.sort(), tsPairs.sort());
});

Deno.test("hierarki role dan permission bekerja tegas", () => {
  const n = ROLE_CLAN.map((r) => PERINGKAT_ROLE[r]);
  for (let i = 1; i < n.length; i++) assert(n[i - 1] > n[i]);
  assert(roleSah("leader"));
  for (const v of ["raja", "", null, undefined, 3, "__proto__", "toString"]) assertEquals(roleSah(v), false, String(v));

  assert(punyaIzin("leader", "disband_clan"));
  assertEquals(punyaIzin("vice", "disband_clan"), false);
  assert(punyaIzin("vice", "manage_wallet"));
  assertEquals(punyaIzin("officer", "manage_wallet"), false);
  assertEquals(punyaIzin("member", "invite_member"), false);

  assert(bisaKelolaTarget("vice", "admiral"));
  assertEquals(bisaKelolaTarget("admiral", "vice"), false);
  assertEquals(bisaKelolaTarget("vice", "vice"), false);
  assert(bisaUbahKeRole("vice", "member", "officer"));
  assertEquals(bisaUbahKeRole("vice", "member", "vice"), false);
  assertEquals(bisaUbahKeRole("leader", "vice", "leader"), false);
});

Deno.test("validasi nama, tag, URL, kata terlarang, XSS, dan cursor", () => {
  assertEquals(validasiNamaClan("  Nebula   Sky  "), "Nebula Sky");
  assertEquals(validasiTagClan("neb1"), "NEB1");
  assertEquals(validasiUrlMedia("https://example.com/a.png"), "https://example.com/a.png");
  assertEquals(validasiUrlMedia(""), "");

  let kena = false;
  try { validasiNamaClan("Kyora Official"); } catch (e) { kena = e instanceof GalatClan && e.status === 400; }
  assert(kena, "kata terlarang harus ditolak");

  kena = false;
  try { validasiUrlMedia("javascript:alert(1)"); } catch (e) { kena = e instanceof GalatClan && e.status === 400; }
  assert(kena, "URL non-https harus ditolak");

  assertEquals(sanitasiPesan("Halo <b>semua</b> <script>alert(1)</script>!"), "Halo semua alert(1)!");
  const c = encodeCursor("2026-12-15T00:00:00Z", "id-1");
  assertEquals(decodeCursor(c), { t: "2026-12-15T00:00:00Z", id: "id-1" });
});

Deno.test("kurva XP & daily reward sesuai spesifikasi", () => {
  assertEquals(xpMinimalLevel(1), 0);
  assertEquals(xpMinimalLevel(2), 1000);
  assertEquals(xpMinimalLevel(3), 3000);
  assertEquals(levelDariXp(0), 1);
  assertEquals(levelDariXp(999), 1);
  assertEquals(levelDariXp(1000), 2);
  assertEquals(levelDariXp(2999), 2);
  assertEquals(levelDariXp(3000), 3);

  const p = infoProgresXp(2000);
  assertEquals(p.level, 2);
  assertEquals(p.progress, 0.5);

  assertEquals(hitungDailyReward(1), { reward_kyrstal: 10, reward_xp: 50 });
  assertEquals(hitungDailyReward(5), { reward_kyrstal: 30, reward_xp: 90 });
});

Deno.test("endpoint butuh login menjawab 401 dan endpoint terautentikasi memanggil RPC", async () => {
  const unauth = await tanganiRuteClan(konteks("/clan/me"));
  assert(unauth !== null);
  assertEquals(unauth.status, 401);

  const rCreate = await tanganiRuteClan(konteks("/clan", "POST", buatDeps({
    user: { sub: "u1", email: "u1@t.test", name: "U1", avatar: "" },
    body: { name: "Moonlight", tag: "MOON", membership_type: "public" },
    rpcFn: (name) => {
      assertEquals(name, "kyora_clan_create");
      return Promise.resolve({ ok: true, clan_id: "00000000-0000-0000-0000-000000000001" });
    },
    rowsFn: (p) => {
      if (p.startsWith("clans?")) {
        return Promise.resolve([{
          id: "00000000-0000-0000-0000-000000000001",
          name: "Moonlight",
          tag: "MOON",
          description: "",
          logo_url: "",
          banner_url: "",
          membership_type: "public",
          max_members: 30,
          status: "active",
          created_by: "u1",
          created_at: "2026-12-15T00:00:00Z",
          updated_at: "2026-12-15T00:00:00Z",
        }]);
      }
      return Promise.resolve([]);
    },
  })));
  assert(rCreate !== null);
  assertEquals(rCreate.status, 200);
  const json = await rCreate.json();
  assertEquals(json.data.clan.tag, "MOON");
  assertEquals(json.data.role, "leader");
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

Deno.test("Fase 1: kandidat undang hanya teman yang belum punya clan", async () => {
  const r = await tanganiRuteClan(konteks("/clan/invite-candidates", "GET", buatDeps({
    user: { sub: "u1", email: "u1@t.test", name: "U1", avatar: "" },
    rowsFn: (p) => {
      if (p.startsWith("friendships?")) {
        return Promise.resolve([
          { requester_id: "u1", addressee_id: "u2" },
          { requester_id: "u3", addressee_id: "u1" },
        ]);
      }
      if (p.startsWith("clan_members?")) return Promise.resolve([{ user_id: "u2" }]);
      if (p.startsWith("users?")) {
        return Promise.resolve([{ id: "u3", public_id: "3", name: "Tiga", username: "tiga", avatar_url: "", last_seen_at: null }]);
      }
      return Promise.resolve([]);
    },
  })));
  assert(r !== null);
  assertEquals(r.status, 200);
  const json = await r.json();
  assertEquals(json.data.items.length, 1);
  assertEquals(json.data.items[0].user_id, "u3");
});

Deno.test("Fase 1: notifikasi clan dan tandai dibaca", async () => {
  const r = await tanganiRuteClan(konteks("/clan/notifications", "GET", buatDeps({
    user: { sub: "u1", email: "u1@t.test", name: "U1", avatar: "" },
    rowsFn: () => Promise.resolve([{ id: "n1", title: "Hai", body: "Isi", read_at: null, created_at: "2026-12-16T00:00:00Z" }]),
  })));
  assert(r !== null);
  assertEquals(r.status, 200);
  assertEquals((await r.json()).data.unread, 1);

  let dipanggil = "";
  const r2 = await tanganiRuteClan(konteks("/clan/notifications/read", "POST", buatDeps({
    user: { sub: "u1", email: "u1@t.test", name: "U1", avatar: "" },
    rpcFn: (name) => { dipanggil = name; return Promise.resolve({ ok: true, updated: 1 }); },
  })));
  assert(r2 !== null);
  assertEquals(r2.status, 200);
  assertEquals(dipanggil, "kyora_clan_mark_notifications_read");
});

Deno.test("Fase 1: batalkan permintaan dan transfer leader mengirim push", async () => {
  let rpcName = "";
  const r = await tanganiRuteClan(konteks("/clan/requests/00000000-0000-0000-0000-000000000002/cancel", "POST", buatDeps({
    user: { sub: "u1", email: "u1@t.test", name: "U1", avatar: "" },
    rpcFn: (name) => { rpcName = name; return Promise.resolve({ ok: true, status: "cancelled" }); },
  })));
  assert(r !== null);
  assertEquals(r.status, 200);
  assertEquals(rpcName, "kyora_clan_cancel_request");

  let pushKe = "";
  const deps = buatDeps({
    user: { sub: "u1", email: "u1@t.test", name: "U1", avatar: "" },
    body: { user_id: "u2" },
    rpcFn: () => Promise.resolve({ ok: true, new_leader_id: "u2", previous_leader_role: "vice" }),
    rowsFn: (p) => p.startsWith("clans?") ? Promise.resolve([{ name: "Nebula" }]) : Promise.resolve([]),
  });
  deps.push = (uid) => { pushKe = uid; return Promise.resolve(); };
  const r2 = await tanganiRuteClan(konteks("/clan/00000000-0000-0000-0000-000000000001/transfer", "POST", deps));
  assert(r2 !== null);
  assertEquals(r2.status, 200);
  assertEquals(pushKe, "u2");
});

Deno.test("Fase 1: detail clan mengembalikan join_policy dan status permintaan", async () => {
  const r = await tanganiRuteClan(konteks("/clan/00000000-0000-0000-0000-000000000001", "GET", buatDeps({
    user: { sub: "u1", email: "u1@t.test", name: "U1", avatar: "" },
    rowsFn: (p) => {
      if (p.startsWith("clans?")) {
        return Promise.resolve([{
          id: "00000000-0000-0000-0000-000000000001", name: "Nebula", tag: "NEB",
          description: "Deskripsi", logo_url: "", banner_url: "", membership_type: "approval",
          join_policy: "approval", max_members: 30, min_level: 1, status: "active",
          created_at: "2026-12-16T00:00:00Z", updated_at: "2026-12-16T00:00:00Z",
        }]);
      }
      if (p.startsWith("clan_join_requests?")) return Promise.resolve([{ id: "req-1", status: "pending" }]);
      return Promise.resolve([]);
    },
  })));
  assert(r !== null);
  assertEquals(r.status, 200);
  const json = await r.json();
  assertEquals(json.data.clan.join_policy, "approval");
  assertEquals(json.data.clan.description, "Deskripsi");
  assertEquals(json.data.viewer.pending_request_id, "req-1");
});

Deno.test("Fase 1: daftar clan mendukung section dan sort", async () => {
  let pathDipakai = "";
  const deps = buatDeps({ rowsFn: (p) => { pathDipakai = p; return Promise.resolve([]); } });
  const r = await tanganiRuteClan({
    req: new Request("http://x/clan/list?section=open&sort=name"),
    path: "/clan/list",
    method: "GET",
    q: new URL("http://x/clan/list?section=open&sort=name").searchParams,
    deps,
  });
  assert(r !== null);
  assertEquals(r.status, 200);
  assert(pathDipakai.includes("join_policy=eq.open"), pathDipakai);
  assert(pathDipakai.includes("order=name.asc,id.asc"), pathDipakai);
});

Deno.test("Fase 2: daily-reward memakai status grade dan daily-target tervalidasi", async () => {
  const r = await tanganiRuteClan(konteks("/clan/00000000-0000-0000-0000-000000000001/daily-reward", "GET", buatDeps({
    user: { sub: "u1", email: "u1@t.test", name: "U1", avatar: "" },
    rowsFn: (p) => {
      if (p.startsWith("clans?")) return Promise.resolve([{ id: "00000000-0000-0000-0000-000000000001" }]);
      if (p.startsWith("clan_members?")) return Promise.resolve([{ role: "leader" }]);
      return Promise.resolve([]);
    },
    rpcFn: (name) => {
      assertEquals(name, "kyora_clan_daily_status");
      return Promise.resolve({ ok: true, claim_date: "2026-12-16", grade: 2, daily_limit: 200, today_donated: 20, reward_kyrstal: 37, target_kyrstal: 19, target_met: false });
    },
  })));
  assert(r !== null);
  assertEquals(r.status, 200);
  const json = await r.json();
  assertEquals(json.data.grade, 2);
  assertEquals(json.data.daily_limit, 200);
  assertEquals(json.data.claimed, false);

  const r400 = await tanganiRuteClan(konteks("/clan/00000000-0000-0000-0000-000000000001/daily-target", "POST", buatDeps({
    user: { sub: "u1", email: "u1@t.test", name: "U1", avatar: "" },
    body: { pct: 120 },
  })));
  assert(r400 !== null);
  assertEquals(r400.status, 400);

  let dipanggil = "";
  const r200 = await tanganiRuteClan(konteks("/clan/00000000-0000-0000-0000-000000000001/daily-target", "POST", buatDeps({
    user: { sub: "u1", email: "u1@t.test", name: "U1", avatar: "" },
    body: { pct: 50 },
    rpcFn: (name) => { dipanggil = name; return Promise.resolve({ ok: true, daily_target_pct: 50 }); },
  })));
  assert(r200 !== null);
  assertEquals(r200.status, 200);
  assertEquals(dipanggil, "kyora_clan_set_daily_target");
});

Deno.test("Fase 2: laporan donasi mendukung filter belum donasi & belum target", async () => {
  const deps = buatDeps({
    user: { sub: "u1", email: "u1@t.test", name: "U1", avatar: "" },
    rowsFn: (p) => p.startsWith("clan_members?") ? Promise.resolve([{ role: "member" }]) : Promise.resolve([]),
    rpcFn: (name) => {
      assertEquals(name, "kyora_clan_donations_report");
      return Promise.resolve({
        ok: true, daily_target_pct: 50, items: [
          { user_id: "a", today_donated: 0, target_met: false },
          { user_id: "b", today_donated: 10, target_met: false },
          { user_id: "c", today_donated: 20, target_met: true },
        ],
      });
    },
  });
  const r = await tanganiRuteClan({
    req: new Request("http://x/clan/00000000-0000-0000-0000-000000000001/donations?filter=belum_donasi"),
    path: "/clan/00000000-0000-0000-0000-000000000001/donations",
    method: "GET",
    q: new URL("http://x/clan/00000000-0000-0000-0000-000000000001/donations?filter=belum_donasi").searchParams,
    deps,
  });
  assert(r !== null);
  assertEquals(r.status, 200);
  const json = await r.json();
  assertEquals(json.data.items.length, 1);
  assertEquals(json.data.items[0].user_id, "a");
});

Deno.test("Fase 3: gacha pull tervalidasi dan memanggil RPC server", async () => {
  const r400 = await tanganiRuteClan(konteks("/clan/00000000-0000-0000-0000-000000000001/gacha/pull", "POST", buatDeps({
    user: { sub: "u1", email: "u1@t.test", name: "U1", avatar: "" },
    body: { count: 3 },
    rowsFn: (p) => p.startsWith("clan_members?") ? Promise.resolve([{ role: "leader" }]) : Promise.resolve([]),
  })));
  assert(r400 !== null);
  assertEquals(r400.status, 400);

  let payload: Record<string, unknown> = {};
  const r200 = await tanganiRuteClan(konteks("/clan/00000000-0000-0000-0000-000000000001/gacha/pull", "POST", buatDeps({
    user: { sub: "u1", email: "u1@t.test", name: "U1", avatar: "" },
    body: { count: 10 },
    rowsFn: (p) => p.startsWith("clan_members?") ? Promise.resolve([{ role: "leader" }]) : Promise.resolve([]),
    rpcFn: (name, p) => {
      assertEquals(name, "kyora_clan_gacha_pull");
      payload = p;
      return Promise.resolve({ ok: true, cost: 900, refund_total: 0, balance_after: 100, results: [] });
    },
  })));
  assert(r200 !== null);
  assertEquals(r200.status, 200);
  assertEquals(payload.p_count, 10);

  const r403 = await tanganiRuteClan(konteks("/clan/00000000-0000-0000-0000-000000000001/gacha/pull", "POST", buatDeps({
    user: { sub: "u1", email: "u1@t.test", name: "U1", avatar: "" },
    body: { count: 1 },
    rowsFn: (p) => p.startsWith("clan_members?") ? Promise.resolve([{ role: "member" }]) : Promise.resolve([]),
    rpcFn: () => Promise.resolve({ ok: false, status: 403, error: "Hanya Leader atau Vice yang bisa membuka gacha clan." }),
  })));
  assert(r403 !== null);
  assertEquals(r403.status, 403);
});

Deno.test("Fase 3: katalog gacha publik, info gacha butuh anggota, dan tier badge", async () => {
  const rCat = await tanganiRuteClan(konteks("/clan/gacha/catalog", "GET", buatDeps({
    rowsFn: () => Promise.resolve([{ id: "emblem_c_1", kind: "emblem", rarity: "C" }]),
  })));
  assert(rCat !== null);
  assertEquals(rCat.status, 200);
  assertEquals((await rCat.json()).data.items.length, 1);

  const rInfo = await tanganiRuteClan(konteks("/clan/00000000-0000-0000-0000-000000000001/gacha", "GET", buatDeps({
    user: { sub: "u1", email: "u1@t.test", name: "U1", avatar: "" },
    rowsFn: (p) => {
      if (p.startsWith("clans?")) return Promise.resolve([{ id: "00000000-0000-0000-0000-000000000001" }]);
      if (p.startsWith("clan_members?")) return Promise.resolve([{ role: "member" }]);
      return Promise.resolve([]);
    },
  })));
  assert(rInfo !== null);
  assertEquals(rInfo.status, 200);
  const info = await rInfo.json();
  // Katalog kosong -> tidak ada rarity tersedia, rate 0 (bukan rate hardcoded).
  assertEquals(info.data.rates.M, 0);
  assertEquals(info.data.costs.ten, 900);
  assertEquals(info.data.refunds.M, 400);

  const rDenied = await tanganiRuteClan(konteks("/clan/00000000-0000-0000-0000-000000000001/gacha", "GET", buatDeps({
    user: { sub: "u1", email: "u1@t.test", name: "U1", avatar: "" },
    rowsFn: (p) => p.startsWith("clans?") ? Promise.resolve([{ id: "00000000-0000-0000-0000-000000000001" }]) : Promise.resolve([]),
  })));
  assert(rDenied !== null);
  assertEquals(rDenied.status, 403);

  assertEquals(badgeTier(1), "bulat");
  assertEquals(badgeTier(10), "perisai");
  assertEquals(badgeTier(20), "bintang");
  assertEquals(badgeTier(35), "kristal");
  assertEquals(badgeTier(50), "mahkota");
  assertEquals(nextBadgeLevel(1), 10);
  assertEquals(nextBadgeLevel(50), null);
});

Deno.test("Fase 4: identitas check, ganti nama/tag, dan bulletin", async () => {
  const rCheck = await tanganiRuteClan({
    req: new Request("http://x/clan/identity/check?name=Baru&tag=BR"),
    path: "/clan/identity/check",
    method: "GET",
    q: new URL("http://x/clan/identity/check?name=Baru&tag=BR").searchParams,
    deps: buatDeps({
      rpcFn: (name, p) => {
        assertEquals(name, "kyora_clan_identity_check");
        assertEquals(p.p_name, "Baru");
        assertEquals(p.p_tag, "BR");
        return Promise.resolve({ ok: true, name_available: true, tag_available: false, tag_reason: "Tag clan sudah dipakai." });
      },
    }),
  });
  assert(rCheck !== null);
  assertEquals(rCheck.status, 200);
  const c = await rCheck.json();
  assertEquals(c.data.name_available, true);
  assertEquals(c.data.tag_available, false);

  const rBad = await tanganiRuteClan(konteks("/clan/00000000-0000-0000-0000-000000000001/identity", "POST", buatDeps({
    user: { sub: "u1", email: "u1@t.test", name: "U1", avatar: "" },
    body: { name: "AB" },
  })));
  assert(rBad !== null);
  assertEquals(rBad.status, 400);

  let payload: Record<string, unknown> = {};
  const rChange = await tanganiRuteClan(konteks("/clan/00000000-0000-0000-0000-000000000001/identity", "POST", buatDeps({
    user: { sub: "u1", email: "u1@t.test", name: "U1", avatar: "" },
    body: { name: "Nama Baru", tag: "NB1" },
    rpcFn: (name, p) => {
      assertEquals(name, "kyora_clan_change_identity");
      payload = p;
      return Promise.resolve({ ok: true, name: "Nama Baru", tag: "NB1", cost_total: 800, balance_after: 200 });
    },
  })));
  assert(rChange !== null);
  assertEquals(rChange.status, 200);
  assertEquals(payload.p_name, "Nama Baru");
  assertEquals(payload.p_tag, "NB1");

  let bulletinPayload: Record<string, unknown> = {};
  const rBul = await tanganiRuteClan(konteks("/clan/00000000-0000-0000-0000-000000000001/bulletin", "POST", buatDeps({
    user: { sub: "u1", email: "u1@t.test", name: "U1", avatar: "" },
    body: { text: "Halo <b>semua</b>", pinned: true },
    rpcFn: (name, p) => {
      assertEquals(name, "kyora_clan_set_bulletin");
      bulletinPayload = p;
      return Promise.resolve({ ok: true, bulletin_text: "Halo semua", bulletin_pinned: true });
    },
  })));
  assert(rBul !== null);
  assertEquals(rBul.status, 200);
  assertEquals(bulletinPayload.p_text, "Halo semua");
  assertEquals(bulletinPayload.p_pinned, true);
});

Deno.test("Fase 4: log aktivitas mendukung kategori dan pencarian pelaku/target", async () => {
  const pathDipakai: string[] = [];
  const deps = buatDeps({
    user: { sub: "u1", email: "u1@t.test", name: "U1", avatar: "" },
    rowsFn: (p) => {
      pathDipakai.push(p);
      if (p.startsWith("clans?")) return Promise.resolve([{ id: "00000000-0000-0000-0000-000000000001" }]);
      if (p.startsWith("clan_members?")) return Promise.resolve([{ role: "member" }]);
      if (p.startsWith("users?")) return Promise.resolve([{ id: "u2" }]);
      if (p.startsWith("clan_activity?")) return Promise.resolve([{
        id: "a1", action_type: "wallet_donation", category: "ekonomi", actor_id: "u2",
        target_id: "x", summary: "Berdonasi", metadata: {}, created_at: "2026-12-16T00:00:00Z",
      }]);
      return Promise.resolve([]);
    },
  });
  const r = await tanganiRuteClan({
    req: new Request("http://x/clan/00000000-0000-0000-0000-000000000001/activity?category=ekonomi&q=u2"),
    path: "/clan/00000000-0000-0000-0000-000000000001/activity",
    method: "GET",
    q: new URL("http://x/clan/00000000-0000-0000-0000-000000000001/activity?category=ekonomi&q=u2").searchParams,
    deps,
  });
  assert(r !== null);
  assertEquals(r.status, 200);
  const json = await r.json();
  assertEquals(json.data.items[0].category, "ekonomi");
  const actPath = pathDipakai.find((p) => p.startsWith("clan_activity?")) ?? "";
  assert(actPath.includes("category=eq.ekonomi"), actPath);
  assert(actPath.includes("actor_id.in.(u2)"), actPath);

  const rBad = await tanganiRuteClan({
    req: new Request("http://x/clan/00000000-0000-0000-0000-000000000001/activity?category=ngawur"),
    path: "/clan/00000000-0000-0000-0000-000000000001/activity",
    method: "GET",
    q: new URL("http://x/clan/00000000-0000-0000-0000-000000000001/activity?category=ngawur").searchParams,
    deps,
  });
  assert(rBad !== null);
  assertEquals(rBad.status, 400);
});

Deno.test("Fase 5: Clan Hall — GET state, update host tervalidasi, heartbeat, chat", async () => {
  const depsHall = buatDeps({
    user: { sub: "u1", email: "u1@t.test", name: "U1", avatar: "" },
    rowsFn: (p) => {
      if (p.startsWith("clans?")) return Promise.resolve([{ id: "00000000-0000-0000-0000-000000000001" }]);
      if (p.startsWith("clan_members?")) return Promise.resolve([{ role: "leader" }]);
      if (p.startsWith("clan_hall_rooms?")) return Promise.resolve([{
        clan_id: "00000000-0000-0000-0000-000000000001", anime_slug: "a", anime_title: "A",
        episode_slug: "e", episode_title: "E", position_seconds: 12, is_playing: true,
        host_id: "u1", updated_by: "u1", updated_at: new Date().toISOString(),
      }]);
      if (p.startsWith("clan_hall_viewers?")) return Promise.resolve([{ user_id: "u1", last_seen_at: new Date().toISOString() }]);
      if (p.startsWith("clan_hall_messages?")) return Promise.resolve([{ id: "m1", user_id: "u1", body: "Halo", created_at: new Date().toISOString() }]);
      if (p.startsWith("users?")) return Promise.resolve([{ id: "u1", public_id: "1", name: "U1", username: "u1", avatar_url: "", last_seen_at: null }]);
      return Promise.resolve([]);
    },
  });
  const rGet = await tanganiRuteClan(konteks("/clan/00000000-0000-0000-0000-000000000001/hall", "GET", depsHall));
  assert(rGet !== null);
  assertEquals(rGet.status, 200);
  const g = await rGet.json();
  assertEquals(g.data.room.anime_slug, "a");
  assertEquals(g.data.viewers.length, 1);
  assertEquals(g.data.messages.length, 1);
  assert(typeof g.data.server_time === "string");

  const rBadPos = await tanganiRuteClan(konteks("/clan/00000000-0000-0000-0000-000000000001/hall/update", "POST", buatDeps({
    user: { sub: "u1", email: "u1@t.test", name: "U1", avatar: "" },
    body: { position_seconds: -1 },
  })));
  assert(rBadPos !== null);
  assertEquals(rBadPos.status, 400);

  let rpcName = "";
  const rUpdate = await tanganiRuteClan(konteks("/clan/00000000-0000-0000-0000-000000000001/hall/update", "POST", buatDeps({
    user: { sub: "u1", email: "u1@t.test", name: "U1", avatar: "" },
    body: { anime_slug: "a", anime_title: "A", episode_slug: "e", episode_title: "E", position_seconds: 30, is_playing: true },
    rpcFn: (name, p) => {
      rpcName = name;
      assertEquals(p.p_position_seconds, 30);
      return Promise.resolve({ ok: true, room: { position_seconds: 30 } });
    },
  })));
  assert(rUpdate !== null);
  assertEquals(rUpdate.status, 200);
  assertEquals(rpcName, "kyora_clan_hall_update");

  const rBeat = await tanganiRuteClan(konteks("/clan/00000000-0000-0000-0000-000000000001/hall/heartbeat", "POST", buatDeps({
    user: { sub: "u1", email: "u1@t.test", name: "U1", avatar: "" },
    rpcFn: (name) => { rpcName = name; return Promise.resolve({ ok: true }); },
  })));
  assert(rBeat !== null);
  assertEquals(rBeat.status, 200);
  assertEquals(rpcName, "kyora_clan_hall_heartbeat");

  const rChatBad = await tanganiRuteClan(konteks("/clan/00000000-0000-0000-0000-000000000001/hall/chat", "POST", buatDeps({
    user: { sub: "u1", email: "u1@t.test", name: "U1", avatar: "" },
    body: { body: "" },
  })));
  assert(rChatBad !== null);
  assertEquals(rChatBad.status, 400);

  const rChat = await tanganiRuteClan(konteks("/clan/00000000-0000-0000-0000-000000000001/hall/chat", "POST", buatDeps({
    user: { sub: "u1", email: "u1@t.test", name: "U1", avatar: "" },
    body: { body: "Halo <b>semua</b>" },
    rpcFn: (name, p) => {
      rpcName = name;
      assertEquals(p.p_body, "Halo semua");
      return Promise.resolve({ ok: true, id: "m1", body: "Halo semua" });
    },
  })));
  assert(rChat !== null);
  assertEquals(rChat.status, 200);
  assertEquals(rpcName, "kyora_clan_hall_chat_send");

  const rDenied = await tanganiRuteClan(konteks("/clan/00000000-0000-0000-0000-000000000001/hall", "GET", buatDeps({
    user: { sub: "u1", email: "u1@t.test", name: "U1", avatar: "" },
    rowsFn: (p) => p.startsWith("clans?") ? Promise.resolve([{ id: "00000000-0000-0000-0000-000000000001" }]) : Promise.resolve([]),
  })));
  assert(rDenied !== null);
  assertEquals(rDenied.status, 403);
});

Deno.test("Fase 6: daftar level clan dari konstanta backend + kuota wakil", async () => {
  const r = await tanganiRuteClan(konteks("/clan/00000000-0000-0000-0000-000000000001/levels", "GET", buatDeps({
    rowsFn: (p) => {
      if (p.startsWith("clans?")) return Promise.resolve([{ id: "00000000-0000-0000-0000-000000000001", max_members: 45 }]);
      if (p.startsWith("clan_progression?")) return Promise.resolve([{ xp: 1000, level: 2 }]);
      return Promise.resolve([]);
    },
  })));
  assert(r !== null);
  assertEquals(r.status, 200);
  const d = (await r.json()).data;
  assertEquals(d.current_level, 2);
  assertEquals(d.max_members, 45);
  const lv1 = d.groups[0].levels[0];
  assertEquals(lv1.level, 1);
  assertEquals(lv1.min_xp, 0);
  assertEquals(lv1.max_vice, 1);
  assertEquals(lv1.achieved, true);
  const lv3 = d.groups[0].levels[2];
  assertEquals(lv3.min_xp, 3000);
  assertEquals(lv3.achieved, false);
  assertEquals(d.groups.length, 5);
});

Deno.test("Fase 6: config publik & riwayat gacha membawa nama item", async () => {
  const rCfg = await tanganiRuteClan(konteks("/clan/config", "GET", buatDeps({
    rowsFn: (p) => p.startsWith("clan_admin_settings?")
      ? Promise.resolve([{ create_cost_kyrstal: 1200, create_min_level: 25, gacha_cost_single: 110, gacha_cost_ten: 950, pity_legendary: 50, pity_mythic: 100 }])
      : Promise.resolve([]),
  })));
  assert(rCfg !== null);
  assertEquals(rCfg.status, 200);
  const cfg = (await rCfg.json()).data;
  assertEquals(cfg.create_cost_kyrstal, 1200);
  assertEquals(cfg.create_min_level, 25);

  const rHist = await tanganiRuteClan(konteks("/clan/00000000-0000-0000-0000-000000000001/gacha/history", "GET", buatDeps({
    user: { sub: "u1", email: "u1@t.test", name: "U1", avatar: "" },
    rowsFn: (p) => {
      if (p.startsWith("clan_members?")) return Promise.resolve([{ role: "member" }]);
      if (p.startsWith("clan_gacha_history?")) return Promise.resolve([{ id: "h1", item_id: "emblem_c_1", item_name: "", rarity: "C", is_duplicate: false, refund_kyrstal: 0, created_at: "2026-12-17T00:00:00Z" }]);
      if (p.startsWith("clan_gacha_items?")) return Promise.resolve([{ id: "emblem_c_1", name: "Emblem Biru Senja", kind: "emblem", icon: "perisai", color_hex: "#8B5CF6" }]);
      return Promise.resolve([]);
    },
  })));
  assert(rHist !== null);
  assertEquals(rHist.status, 200);
  const h = (await rHist.json()).data.items[0];
  assertEquals(h.item_name, "Emblem Biru Senja");
  assertEquals(h.icon, "perisai");
});


Deno.test("Audit gacha: rate dinormalisasi 100% dan peluang item mengikuti bobot", async () => {
  const katalog = [
    { id: "c1", kind: "emblem", rarity: "C", weight: 1, name: "C1" },
    { id: "c2", kind: "emblem", rarity: "C", weight: 3, name: "C2" },
    { id: "r1", kind: "emblem", rarity: "R", weight: 1, name: "R1" },
    { id: "e1", kind: "emblem", rarity: "E", weight: 1, name: "E1" },
    { id: "l1", kind: "emblem", rarity: "L", weight: 1, name: "L1" },
    { id: "m1", kind: "emblem", rarity: "M", weight: 1, name: "M1" },
  ];
  const r = await tanganiRuteClan(konteks("/clan/00000000-0000-0000-0000-000000000001/gacha", "GET", buatDeps({
    user: { sub: "u1", email: "u1@t.test", name: "U1", avatar: "" },
    rowsFn: (p) => {
      if (p.startsWith("clans?")) return Promise.resolve([{ id: "00000000-0000-0000-0000-000000000001" }]);
      if (p.startsWith("clan_members?")) return Promise.resolve([{ role: "member" }]);
      if (p.startsWith("clan_gacha_items?")) return Promise.resolve(katalog);
      return Promise.resolve([]);
    },
  })));
  assert(r !== null);
  const info = (await r.json()).data;
  const total = ["C", "R", "E", "L", "M"].reduce((n, k) => n + Number(info.rates[k]), 0);
  assertEquals(Math.round(total * 100) / 100, 100);
  const c1 = info.items.find((i: { id: string }) => i.id === "c1");
  const c2 = info.items.find((i: { id: string }) => i.id === "c2");
  // C = 60% dibagi bobot 1:3 -> c1 15%, c2 45%.
  assertEquals(c1.chance_percent, 15);
  assertEquals(c2.chance_percent, 45);
});

Deno.test("Audit gacha: rarity tanpa item aktif tidak diberi rate dan total tetap 100%", async () => {
  const katalog = [
    { id: "c1", kind: "emblem", rarity: "C", weight: 1, name: "C1" },
    { id: "r1", kind: "emblem", rarity: "R", weight: 1, name: "R1" },
  ];
  const r = await tanganiRuteClan(konteks("/clan/00000000-0000-0000-0000-000000000001/gacha", "GET", buatDeps({
    user: { sub: "u1", email: "u1@t.test", name: "U1", avatar: "" },
    rowsFn: (p) => {
      if (p.startsWith("clans?")) return Promise.resolve([{ id: "00000000-0000-0000-0000-000000000001" }]);
      if (p.startsWith("clan_members?")) return Promise.resolve([{ role: "member" }]);
      if (p.startsWith("clan_gacha_items?")) return Promise.resolve(katalog);
      return Promise.resolve([]);
    },
  })));
  assert(r !== null);
  const info = (await r.json()).data;
  assertEquals(info.rates.M, 0);
  assertEquals(info.rates.L, 0);
  assertEquals(info.rates.E, 0);
  // 60/(60+25) = 70.5882%, 25/85 = 29.4118%
  assertEquals(Math.round((info.rates.C + info.rates.R) * 100) / 100, 100);
});

Deno.test("Audit gacha: SQL tidak punya fallback lintas rarity dan memakai rarity tersedia", async () => {
  const sql = await Deno.readTextFile(new URL("../../migrations/20270111_kyora_clan_audit.sql", import.meta.url));
  assert(sql.includes("kyora_clan_gacha_rarity_available"));
  assert(!sql.includes("SELECT * INTO v_item FROM public.clan_gacha_items WHERE is_active = true ORDER BY random() LIMIT 1"));
  assert(sql.includes("RAISE EXCEPTION 'Item gacha untuk rarity % tidak tersedia.'"));
  assert(sql.includes("pg_advisory_xact_lock(hashtext('clan_donate:'"));
});

Deno.test("Audit: kurva XP SQL dan backend identik", async () => {
  const sql = await Deno.readTextFile(new URL("../../migrations/20261224_kyora_clan_tahap3.sql", import.meta.url));
  assert(sql.includes("500::BIGINT * v_lvl * (v_lvl + 1)"));
  for (const lvl of [1, 2, 3, 10, 20, 35, 50]) {
    assertEquals(xpMinimalLevel(lvl), 500 * (lvl - 1) * lvl);
    assertEquals(levelDariXp(xpMinimalLevel(lvl)), lvl);
  }
  assertEquals(levelDariXp(xpMinimalLevel(50) - 1), 49);
});
