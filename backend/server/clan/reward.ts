/**
 *  Kyora · Clan · modul daily reward berdasarkan level clan
 */
import { dilarang, keBalasan, tidakDitemukan } from "./errors.ts";
import type { KonteksClan, PenanganRute } from "./types.ts";
import { cekRpcOk, enc, wajibLogin, wajibUuid } from "./validation.ts";

export function hitungDailyReward(level: number) {
  const lvl = Math.max(1, level);
  return {
    reward_kyrstal: Math.min(10 + (lvl - 1) * 5, 200),
    reward_xp: 50 + (lvl - 1) * 10,
  };
}

export const penanganReward: PenanganRute = async (k: KonteksClan) => {
  const { req, path, method, deps } = k;

  try {
    // GET /clan/:id/daily-reward — status klaim hari ini (Asia/Jakarta)
    const matchStatus = path.match(/^\/clan\/([^/]+)\/daily-reward$/);
    if (matchStatus && method === "GET") {
      const me = await deps.identify(req);
      wajibLogin(me);
      const clanId = wajibUuid(matchStatus[1], "ID clan");

      const clans = await deps.rows(`clans?select=id&id=eq.${enc(clanId)}&status=eq.active&limit=1`);
      if (!clans.length) throw tidakDitemukan("Clan tidak ditemukan.");

      const mem = await deps.rows(`clan_members?select=role&clan_id=eq.${enc(clanId)}&user_id=eq.${enc(me.sub)}&limit=1`);
      if (!mem.length) throw dilarang("Kamu bukan anggota clan ini.");

      const todayJakarta = new Date(Date.now() + 7 * 3600_000).toISOString().slice(0, 10);
      const [progRows, claimRows] = await Promise.all([
        deps.rows(`clan_progression?select=level&clan_id=eq.${enc(clanId)}&limit=1`),
        deps.rows(`clan_daily_claims?select=*&user_id=eq.${enc(me.sub)}&claim_date=eq.${enc(todayJakarta)}&limit=1`),
      ]);

      const level = Number(progRows[0]?.level ?? 1);
      const estimasi = hitungDailyReward(level);
      const claimed = claimRows.length > 0;

      return deps.ok({
        claim_date: todayJakarta,
        timezone: "Asia/Jakarta",
        claimed,
        clan_level: level,
        ...estimasi,
        claim: claimed ? claimRows[0] : null,
      });
    }

    // POST /clan/:id/daily-reward/claim — klaim hadiah harian
    const matchClaim = path.match(/^\/clan\/([^/]+)\/daily-reward\/claim$/);
    if (matchClaim && method === "POST") {
      const me = await deps.identify(req);
      wajibLogin(me);
      const clanId = wajibUuid(matchClaim[1], "ID clan");

      const res = cekRpcOk(
        await deps.rpcJson("kyora_clan_claim_daily", {
          p_actor: me.sub,
          p_clan_id: clanId,
        }),
        "Gagal mengklaim hadiah harian clan.",
      );
      return deps.ok(res);
    }

    return null;
  } catch (err) {
    return keBalasan(err, deps.fail);
  }
};
