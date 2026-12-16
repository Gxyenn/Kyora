/**
 *  Kyora · Clan · modul XP, level, profil ekonomi, dan kontribusi anggota
 *
 *  Sumber XP ditentukan server (donasi, daily reward, aksi server). Kurva level harus SAMA
 *  dengan `kyora_clan_level_for_xp` di migrasi tahap 3.
 */
import { keBalasan, tidakDitemukan } from "./errors.ts";
import type { KonteksClan, PenanganRute } from "./types.ts";
import {
  decodeCursor,
  encodeCursor,
  enc,
  parseLimit,
  petaPengguna,
  wajibUuid,
} from "./validation.ts";

export const LEVEL_MAKS = 50;

/** Tier bentuk badge clan sesuai level: bulat/perisai/bintang/kristal/mahkota. */
export function badgeTier(level: number): string {
  if (level >= 50) return "mahkota";
  if (level >= 35) return "kristal";
  if (level >= 20) return "bintang";
  if (level >= 10) return "perisai";
  return "bulat";
}

export function nextBadgeLevel(level: number): number | null {
  if (level < 10) return 10;
  if (level < 20) return 20;
  if (level < 35) return 35;
  if (level < 50) return 50;
  return null;
}

export function xpMinimalLevel(level: number): number {
  const l = Math.max(1, Math.min(level, LEVEL_MAKS));
  return 500 * (l - 1) * l;
}

export function levelDariXp(xp: number): number {
  let lvl = 1;
  const x = Math.max(0, Math.floor(xp));
  while (lvl < LEVEL_MAKS && x >= 500 * lvl * (lvl + 1)) {
    lvl += 1;
  }
  return lvl;
}

export function infoProgresXp(xp: number) {
  const level = levelDariXp(xp);
  const currentFloor = xpMinimalLevel(level);
  const nextFloor = level < LEVEL_MAKS ? xpMinimalLevel(level + 1) : currentFloor;
  const span = Math.max(1, nextFloor - currentFloor);
  const progress = level >= LEVEL_MAKS ? 1 : Math.min(1, Math.max(0, (xp - currentFloor) / span));
  return {
    xp,
    level,
    current_level_xp: currentFloor,
    next_level_xp: nextFloor,
    xp_to_next_level: Math.max(0, nextFloor - xp),
    progress,
  };
}

export const penanganXp: PenanganRute = async (k: KonteksClan) => {
  const { path, method, q, deps } = k;

  try {
    // GET /clan/:id/profile — profil lengkap + statistik ekonomi clan
    const matchProfile = path.match(/^\/clan\/([^/]+)\/profile$/);
    if (matchProfile && method === "GET") {
      const clanId = wajibUuid(matchProfile[1], "ID clan");
      const clans = await deps.rows(`clans?select=*&id=eq.${enc(clanId)}&status=eq.active&limit=1`);
      if (!clans.length) throw tidakDitemukan("Clan tidak ditemukan.");

      const [progRows, walletRows, membersRows, topContrib] = await Promise.all([
        deps.rows(`clan_progression?select=*&clan_id=eq.${enc(clanId)}&limit=1`),
        deps.rows(`clan_wallets?select=*&clan_id=eq.${enc(clanId)}&limit=1`),
        deps.rows(`clan_members?select=user_id&clan_id=eq.${enc(clanId)}&limit=500`),
        deps.rows(`clan_member_contributions?select=user_id,total_xp,total_donated&clan_id=eq.${enc(clanId)}&order=total_xp.desc,user_id.asc&limit=5`),
      ]);

      const prog = progRows[0] ?? { xp: 0, level: 1 };
      const wallet = walletRows[0] ?? { balance: 0, total_in: 0, total_out: 0 };
      // deno-lint-ignore no-explicit-any
      const usersMap = await petaPengguna(deps, topContrib.map((c: any) => String(c.user_id)));

      const infoProg = infoProgresXp(Number(prog.xp ?? 0));
      return deps.ok({
        clan: clans[0],
        member_count: membersRows.length,
        progression: infoProg,
        badge_tier: badgeTier(infoProg.level),
        next_badge_level: nextBadgeLevel(infoProg.level),
        wallet: {
          balance: Number(wallet.balance ?? 0),
          total_in: Number(wallet.total_in ?? 0),
          total_out: Number(wallet.total_out ?? 0),
        },
        // deno-lint-ignore no-explicit-any
        top_contributors: topContrib.map((c: any) => {
          const u = usersMap.get(String(c.user_id));
          return {
            user_id: String(c.user_id),
            name: u ? String(u.name ?? "") : "Pengguna",
            avatar_url: u ? String(u.avatar_url ?? "") : "",
            total_xp: Number(c.total_xp ?? 0),
            total_donated: Number(c.total_donated ?? 0),
          };
        }),
      });
    }

    // GET /clan/:id/contributions — kontribusi anggota dengan paginasi cursor
    const matchContrib = path.match(/^\/clan\/([^/]+)\/contributions$/);
    if (matchContrib && method === "GET") {
      const clanId = wajibUuid(matchContrib[1], "ID clan");
      const clans = await deps.rows(`clans?select=id&id=eq.${enc(clanId)}&status=eq.active&limit=1`);
      if (!clans.length) throw tidakDitemukan("Clan tidak ditemukan.");

      const limit = parseLimit(q, 20, 50);
      const cursor = decodeCursor(q.get("cursor"));

      let filter = `clan_id=eq.${enc(clanId)}`;
      if (cursor) {
        filter += `&or=(total_xp.lt.${enc(cursor.t)},and(total_xp.eq.${enc(cursor.t)},user_id.gt.${enc(cursor.id)}))`;
      }

      const list = await deps.rows(
        `clan_member_contributions?select=*&${filter}&order=total_xp.desc,user_id.asc&limit=${limit + 1}`,
      );
      const hasMore = list.length > limit;
      const slice = hasMore ? list.slice(0, limit) : list;
      // deno-lint-ignore no-explicit-any
      const usersMap = await petaPengguna(deps, slice.map((c: any) => String(c.user_id)));

      const todayJakarta = new Date(Date.now() + 7 * 3600_000).toISOString().slice(0, 10);
      // deno-lint-ignore no-explicit-any
      const items = slice.map((c: any) => {
        const u = usersMap.get(String(c.user_id));
        const sameDay = String(c.last_daily_date ?? "") === todayJakarta;
        return {
          user_id: String(c.user_id),
          name: u ? String(u.name ?? "") : "Pengguna",
          username: u?.username ? String(u.username) : null,
          avatar_url: u ? String(u.avatar_url ?? "") : "",
          total_xp: Number(c.total_xp ?? 0),
          daily_xp: sameDay ? Number(c.daily_xp ?? 0) : 0,
          total_donated: Number(c.total_donated ?? 0),
          daily_donated: sameDay ? Number(c.daily_donated ?? 0) : 0,
        };
      });
      const last = slice.at(-1);
      const next_cursor = hasMore && last ? encodeCursor(String(last.total_xp), String(last.user_id)) : null;

      return deps.ok({ items, next_cursor });
    }

    return null;
  } catch (err) {
    return keBalasan(err, deps.fail);
  }
};
