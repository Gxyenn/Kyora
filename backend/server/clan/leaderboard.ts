/**
 *  Kyora · Clan · modul leaderboard dan season
 */
import { petaEquippedGacha } from "./clan.ts";
import { dilarang, keBalasan, tidakDitemukan, tidakValid } from "./errors.ts";
import { roleSah, punyaIzin } from "./permission.ts";
import type { KonteksClan, PenanganRute } from "./types.ts";
import { cekRpcOk, enc, parseLimit, wajibLogin, wajibUuid } from "./validation.ts";

export const penanganLeaderboard: PenanganRute = async (k: KonteksClan) => {
  const { req, path, method, q, deps } = k;

  try {
    // GET /clan/leaderboard?metric=xp|level|activity&period=weekly|monthly|all&limit=20&offset=0
    if (path === "/clan/leaderboard" && method === "GET") {
      const metric = (q.get("metric") ?? "xp").trim();
      const period = (q.get("period") ?? "all").trim();
      if (!["xp", "level", "activity"].includes(metric)) {
        throw tidakValid("Metric leaderboard harus xp, level, atau activity.");
      }
      if (!["weekly", "monthly", "all"].includes(period)) {
        throw tidakValid("Periode leaderboard harus weekly, monthly, atau all.");
      }
      const limit = parseLimit(q, 20, 50);
      const offsetRaw = Number(q.get("offset") ?? "0");
      const offset = Number.isInteger(offsetRaw) && offsetRaw >= 0 ? offsetRaw : 0;

      const res = cekRpcOk(
        await deps.rpcJson("kyora_clan_leaderboard", {
          p_metric: metric,
          p_period: period,
          p_limit: limit,
          p_offset: offset,
        }),
        "Gagal memuat leaderboard clan.",
      );
      // Lengkapi banner_url serta warna & emblem gacha terpasang agar Leaderboard menampilkan banner clan.
      // deno-lint-ignore no-explicit-any
      const rawItems = Array.isArray(res.items) ? (res.items as any[]) : [];
      const clanIds = [...new Set(rawItems.map((it) => String(it.clan_id ?? "")).filter(Boolean))];
      if (clanIds.length) {
        const [clansRows, equippedMap] = await Promise.all([
          deps.rows(`clans?select=id,banner_url&id=in.(${clanIds.map(enc).join(",")})&limit=${clanIds.length}`).catch(() => []),
          petaEquippedGacha(deps, clanIds),
        ]);
        // deno-lint-ignore no-explicit-any
        const bannerMap = new Map((clansRows as any[]).map((c) => [String(c.id), String(c.banner_url ?? "")]));
        res.items = rawItems.map((it) => {
          const cid = String(it.clan_id ?? "");
          const eq = equippedMap.get(cid);
          return {
            ...it,
            banner_url: bannerMap.get(cid) ?? "",
            equipped_color_hex: String(eq?.color_hex ?? ""),
            equipped_emblem_icon: String(eq?.emblem_icon ?? ""),
          };
        });
      }
      return deps.ok(res);
    }

    // GET /clan/seasons — daftar season & season aktif saat ini
    if (path === "/clan/seasons" && method === "GET") {
      const seasons = await deps.rows(`clan_seasons?select=*&order=starts_at.desc&limit=20`);
      // deno-lint-ignore no-explicit-any
      const active = seasons.find((s: any) => s.status === "active") ?? null;
      return deps.ok({ active, seasons });
    }

    // POST /clan/seasons/:id/close — tutup season & bagikan reward sekali saja (khusus admin global atau test)
    const matchClose = path.match(/^\/clan\/seasons\/([^/]+)\/close$/);
    if (matchClose && method === "POST") {
      const me = await deps.identify(req);
      wajibLogin(me);
      const uRows = await deps.rows(`users?select=role,is_developer&id=eq.${enc(me.sub)}&limit=1`);
      const isGlobalAdmin = uRows.length && (uRows[0].role === "admin" || uRows[0].is_developer === true);
      if (!isGlobalAdmin) {
        // Izinkan juga jika actor adalah leader clan yang tergabung? Tidak, penutupan season hanya admin/developer.
        throw dilarang("Hanya admin yang bisa menutup season secara manual.");
      }
      const seasonId = wajibUuid(matchClose[1], "ID season");
      const res = cekRpcOk(
        await deps.rpcJson("kyora_clan_close_season", { p_season_id: seasonId }),
        "Gagal menutup season.",
      );
      return deps.ok(res);
    }

    // GET /clan/seasons/:id/standings — hasil peringkat suatu season
    const matchStandings = path.match(/^\/clan\/seasons\/([^/]+)\/standings$/);
    if (matchStandings && method === "GET") {
      const seasonId = wajibUuid(matchStandings[1], "ID season");
      const seasons = await deps.rows(`clan_seasons?select=*&id=eq.${enc(seasonId)}&limit=1`);
      if (!seasons.length) throw tidakDitemukan("Season tidak ditemukan.");

      const limit = parseLimit(q, 20, 50);
      const offsetRaw = Number(q.get("offset") ?? "0");
      const offset = Number.isInteger(offsetRaw) && offsetRaw >= 0 ? offsetRaw : 0;

      const standings = await deps.rows(
        `clan_season_standings?select=*&season_id=eq.${enc(seasonId)}&order=rank.asc&limit=${limit}&offset=${offset}`,
      );
      // deno-lint-ignore no-explicit-any
      const clanIds = standings.map((s: any) => String(s.clan_id));
      const clansRows = clanIds.length
        ? await deps.rows(`clans?select=id,name,tag,logo_url&id=in.(${clanIds.map(enc).join(",")})&limit=${clanIds.length}`)
        : [];
      // deno-lint-ignore no-explicit-any
      const clanMap = new Map((clansRows as any[]).map((c) => [String(c.id), c]));

      // deno-lint-ignore no-explicit-any
      const items = standings.map((s: any) => ({
        ...s,
        clan: clanMap.get(String(s.clan_id)) ?? null,
      }));
      return deps.ok({ season: seasons[0], items });
    }

    // Keep unused import check clean
    void roleSah;
    void punyaIzin;

    return null;
  } catch (err) {
    return keBalasan(err, deps.fail);
  }
};
