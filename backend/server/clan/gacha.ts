/**
 * Kyora · Clan · modul gacha emblem/warna, pity, refund duplikat, dan riwayat pull.
 */
import { dilarang, keBalasan, tidakDitemukan, tidakValid } from "./errors.ts";
import type { KonteksClan, PenanganRute } from "./types.ts";
import { cekRpcOk, enc, parseLimit, wajibLogin, wajibUuid } from "./validation.ts";

export const penanganGacha: PenanganRute = async (k: KonteksClan) => {
  const { req, path, method, q, deps } = k;

  try {
    // GET /clan/gacha/catalog — katalog item gacha aktif
    if (path === "/clan/gacha/catalog" && method === "GET") {
      const items = await deps.rows(
        `clan_gacha_items?select=*&is_active=eq.true&order=rarity.asc,kind.asc,name.asc&limit=200`,
      );
      return deps.ok({ items });
    }

    // GET /clan/:id/gacha — katalog + inventori + terpasang + pity + riwayat
    const matchInfo = path.match(/^\/clan\/([^/]+)\/gacha$/);
    if (matchInfo && method === "GET") {
      const me = await deps.identify(req);
      wajibLogin(me);
      const clanId = wajibUuid(matchInfo[1], "ID clan");
      const clans = await deps.rows(`clans?select=id&id=eq.${enc(clanId)}&status=eq.active&limit=1`);
      if (!clans.length) throw tidakDitemukan("Clan tidak ditemukan.");
      const mem = await deps.rows(`clan_members?select=role&clan_id=eq.${enc(clanId)}&user_id=eq.${enc(me.sub)}&limit=1`);
      if (!mem.length) throw dilarang("Hanya anggota clan yang bisa membuka gacha clan.");

      const [catalog, inventory, equipped, pity, history, settingsRows] = await Promise.all([
        deps.rows(`clan_gacha_items?select=*&is_active=eq.true&order=rarity.asc,kind.asc,name.asc&limit=200`),
        deps.rows(`clan_gacha_inventory?select=*&clan_id=eq.${enc(clanId)}&limit=200`),
        deps.rows(`clan_gacha_equipped?select=*&clan_id=eq.${enc(clanId)}&limit=10`),
        deps.rows(`clan_gacha_pity?select=*&clan_id=eq.${enc(clanId)}&limit=1`),
        deps.rows(`clan_gacha_history?select=*&clan_id=eq.${enc(clanId)}&order=created_at.desc,id.desc&limit=30`),
        deps.rows(`clan_admin_settings?select=gacha_cost_single,gacha_cost_ten,pity_legendary,pity_mythic&id=eq.1&limit=1`),
      ]);
      const settings = settingsRows[0] ?? {};
      // deno-lint-ignore no-explicit-any
      const ownedSet = new Set(inventory.map((o: any) => String(o.item_id)));
      // deno-lint-ignore no-explicit-any
      const equippedMap = new Map(equipped.map((e: any) => [String(e.kind), String(e.item_id)]));
      // deno-lint-ignore no-explicit-any
      const itemMap = new Map(catalog.map((c: any) => [String(c.id), c]));
      // Rate dasar per rarity; hanya rarity yang punya item aktif yang dihitung, lalu
      // dinormalisasi ke 100% — sama dengan kyora_clan_gacha_rarity_available di SQL.
      const baseRates: Record<string, number> = { C: 60, R: 25, E: 10, L: 4, M: 1 };
      const jumlahRarity: Record<string, number> = {};
      const bobotRarity: Record<string, number> = {};
      // deno-lint-ignore no-explicit-any
      for (const c of catalog as any[]) {
        const r = String(c.rarity);
        jumlahRarity[r] = (jumlahRarity[r] ?? 0) + 1;
        bobotRarity[r] = (bobotRarity[r] ?? 0) + Math.max(1, Number(c.weight ?? 1));
      }
      const totalRate = Object.keys(baseRates).reduce(
        (n, r) => n + (jumlahRarity[r] ? baseRates[r] : 0),
        0,
      );
      const rates: Record<string, number> = {};
      for (const r of Object.keys(baseRates)) {
        rates[r] = jumlahRarity[r] && totalRate > 0
          ? Math.round((baseRates[r] / totalRate) * 100 * 10000) / 10000
          : 0;
      }
      // deno-lint-ignore no-explicit-any
      const items = catalog.map((c: any) => {
        const r = String(c.rarity);
        const w = Math.max(1, Number(c.weight ?? 1));
        const chance = (rates[r] ?? 0) * (w / Math.max(1, bobotRarity[r] ?? 1));
        return {
          ...c,
          weight: w,
          icon: String(c.icon ?? (c.kind === "warna" ? "warna" : "perisai")),
          chance_percent: Math.round(chance * 10000) / 10000,
          owned: ownedSet.has(String(c.id)),
          equipped: equippedMap.get(String(c.kind)) === String(c.id),
        };
      });
      // deno-lint-ignore no-explicit-any
      const historyLengkap = (history as any[]).map((h) => {
        const it = itemMap.get(String(h.item_id));
        return {
          ...h,
          item_name: String(h.item_name || it?.name || h.item_id),
          kind: String(it?.kind ?? ""),
          icon: String(it?.icon ?? (it?.kind === "warna" ? "warna" : "perisai")),
          color_hex: String(it?.color_hex ?? "#8B5CF6"),
        };
      });
      return deps.ok({
        items,
        inventory,
        equipped,
        pity: pity[0] ?? { pulls_since_legendary: 0, pulls_since_mythic: 0, total_pulls: 0 },
        history: historyLengkap,
        rates,
        costs: {
          single: Number(settings.gacha_cost_single ?? 100),
          ten: Number(settings.gacha_cost_ten ?? 900),
        },
        pity_config: {
          legendary: Number(settings.pity_legendary ?? 50),
          mythic: Number(settings.pity_mythic ?? 100),
        },
        refunds: { C: 10, R: 25, E: 60, L: 150, M: 400 },
      });
    }

    // POST /clan/:id/gacha/pull — tarik 1x atau 10x dari kas clan
    const matchPull = path.match(/^\/clan\/([^/]+)\/gacha\/pull$/);
    if (matchPull && method === "POST") {
      const me = await deps.identify(req);
      wajibLogin(me);
      const clanId = wajibUuid(matchPull[1], "ID clan");
      const mem = await deps.rows(`clan_members?select=role&clan_id=eq.${enc(clanId)}&user_id=eq.${enc(me.sub)}&limit=1`);
      if (!mem.length) throw dilarang("Hanya anggota clan yang bisa melakukan gacha clan.");
      const role = String((mem[0] as { role?: string }).role ?? "");
      if (role !== "leader" && role !== "vice") {
        throw dilarang("Hanya Leader atau Vice yang bisa menarik gacha clan.");
      }
      const body = await deps.readBody();
      const count = body.count === undefined ? 1 : Number(body.count);
      if (!Number.isInteger(count) || (count !== 1 && count !== 10)) {
        throw tidakValid("Jumlah pull harus 1 atau 10.");
      }
      const res = cekRpcOk(
        await deps.rpcJson("kyora_clan_gacha_pull", { p_actor: me.sub, p_clan_id: clanId, p_count: count }),
        "Gagal melakukan gacha clan.",
      );
      return deps.ok(res);
    }

    // POST /clan/:id/gacha/equip — pasang emblem atau warna
    const matchEquip = path.match(/^\/clan\/([^/]+)\/gacha\/equip$/);
    if (matchEquip && method === "POST") {
      const me = await deps.identify(req);
      wajibLogin(me);
      const clanId = wajibUuid(matchEquip[1], "ID clan");
      const mem = await deps.rows(`clan_members?select=role&clan_id=eq.${enc(clanId)}&user_id=eq.${enc(me.sub)}&limit=1`);
      if (!mem.length) throw dilarang("Hanya anggota clan yang bisa memasang item gacha clan.");
      const role = String((mem[0] as { role?: string }).role ?? "");
      if (role !== "leader" && role !== "vice") {
        throw dilarang("Hanya Leader atau Vice yang bisa memasang emblem/warna clan.");
      }
      const body = await deps.readBody();
      const itemId = String(body.item_id ?? "").trim();
      if (!itemId) throw tidakValid("item_id wajib diisi.");
      const res = cekRpcOk(
        await deps.rpcJson("kyora_clan_gacha_equip", { p_actor: me.sub, p_clan_id: clanId, p_item_id: itemId }),
        "Gagal memasang item gacha clan.",
      );
      return deps.ok(res);
    }

    // GET /clan/:id/gacha/history — riwayat pull
    const matchHistory = path.match(/^\/clan\/([^/]+)\/gacha\/history$/);
    if (matchHistory && method === "GET") {
      const me = await deps.identify(req);
      wajibLogin(me);
      const clanId = wajibUuid(matchHistory[1], "ID clan");
      const mem = await deps.rows(`clan_members?select=role&clan_id=eq.${enc(clanId)}&user_id=eq.${enc(me.sub)}&limit=1`);
      if (!mem.length) throw dilarang("Hanya anggota clan yang bisa melihat riwayat gacha.");
      const limit = parseLimit(q, 30, 50);
      const [items, catalog] = await Promise.all([
        deps.rows(`clan_gacha_history?select=*&clan_id=eq.${enc(clanId)}&order=created_at.desc,id.desc&limit=${limit}`),
        deps.rows(`clan_gacha_items?select=id,name,kind,icon,color_hex&limit=200`),
      ]);
      // deno-lint-ignore no-explicit-any
      const itemMap = new Map((catalog as any[]).map((c) => [String(c.id), c]));
      // deno-lint-ignore no-explicit-any
      const lengkap = (items as any[]).map((h) => {
        const it = itemMap.get(String(h.item_id));
        return {
          ...h,
          item_name: String(h.item_name || it?.name || h.item_id),
          kind: String(it?.kind ?? ""),
          icon: String(it?.icon ?? (it?.kind === "warna" ? "warna" : "perisai")),
          color_hex: String(it?.color_hex ?? "#8B5CF6"),
        };
      });
      return deps.ok({ items: lengkap });
    }

    return null;
  } catch (err) {
    return keBalasan(err, deps.fail);
  }
};
