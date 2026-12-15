/**
 *  Kyora · Clan · role dan izin
 *
 *  Daftar role dan peringkatnya harus SAMA dengan baris awal `public.clan_roles` di
 *  `backend/migrations/20261222_kyora_clan_fondasi.sql` (dijaga oleh clan_test.ts).
 *  Matriks izin per role (siapa boleh kick, invite, dst.) ditetapkan di tahap 2 dan dicek di
 *  server pada setiap endpoint.
 */
export const ROLE_CLAN = ["leader", "vice", "admiral", "officer", "member"] as const;
export type RoleClan = (typeof ROLE_CLAN)[number];

/** Makin besar = makin berwenang. */
export const PERINGKAT_ROLE: Readonly<Record<RoleClan, number>> = {
  leader: 50,
  vice: 40,
  admiral: 30,
  officer: 20,
  member: 10,
};

export const roleSah = (v: unknown): v is RoleClan =>
  typeof v === "string" && Object.hasOwn(PERINGKAT_ROLE, v);
