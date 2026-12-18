/**
 *  Kyora · Clan · role dan izin
 *
 *  Daftar role, peringkat, dan matriks izin harus SAMA dengan tabel `public.clan_roles` dan
 *  `public.clan_role_permissions` di migrasi SQL.
 */
export const ROLE_CLAN = ["leader", "officer", "member"] as const;
export type RoleClan = (typeof ROLE_CLAN)[number];

/** Makin besar = makin berwenang. */
export const PERINGKAT_ROLE: Readonly<Record<RoleClan, number>> = {
  leader: 50,
  officer: 20,
  member: 10,
};

export const IZIN_CLAN = [
  "edit_clan",
  "edit_settings",
  "disband_clan",
  "transfer_leader",
  "invite_member",
  "review_requests",
  "kick_member",
  "change_role",
  "post_announcement",
  "pin_announcement",
  "manage_wallet",
  "buy_cosmetic",
  "moderate_chat",
] as const;
export type IzinClan = (typeof IZIN_CLAN)[number];

export const MATRIKS_IZIN: Readonly<Record<RoleClan, readonly IzinClan[]>> = {
  leader: [
    "edit_clan",
    "edit_settings",
    "disband_clan",
    "transfer_leader",
    "invite_member",
    "review_requests",
    "kick_member",
    "change_role",
    "post_announcement",
    "pin_announcement",
    "manage_wallet",
    "buy_cosmetic",
    "moderate_chat",
  ],
  officer: [
    "edit_clan",
    "edit_settings",
    "invite_member",
    "review_requests",
    "kick_member",
    "manage_wallet",
    "buy_cosmetic",
    "moderate_chat",
  ],
  member: [],
};

export const roleSah = (v: unknown): v is RoleClan =>
  typeof v === "string" && Object.hasOwn(PERINGKAT_ROLE, v);

export const punyaIzin = (role: unknown, izin: IzinClan): boolean =>
  roleSah(role) && MATRIKS_IZIN[role].includes(izin);

export const bisaKelolaTarget = (actorRole: RoleClan, targetRole: RoleClan): boolean =>
  PERINGKAT_ROLE[actorRole] > PERINGKAT_ROLE[targetRole];

export const bisaUbahKeRole = (
  actorRole: RoleClan,
  targetRole: RoleClan,
  newRole: RoleClan,
): boolean =>
  newRole !== "leader" &&
  PERINGKAT_ROLE[actorRole] > PERINGKAT_ROLE[targetRole] &&
  PERINGKAT_ROLE[actorRole] > PERINGKAT_ROLE[newRole];
