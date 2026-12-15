# Progres Fitur Clan Kyora

Audit lengkap: [`AUDIT.md`](AUDIT.md).

## Rencana 7 tahap

| # | Tahap | Status |
|---|---|---|
| 1 | Audit, rancangan database, dan fondasi API | **Selesai** |
| 2 | Clan, membership, role, dan permission | **Selesai** |
| 3 | Ekonomi clan: XP, level, kontribusi, wallet, reward | **Selesai** |
| 4 | Leaderboard, season, dan kosmetik | **Selesai** |
| 5 | Clan chat, announcement, dan activity | **Selesai** |
| 6 | UI/UX, sistem ikon, dan integrasi Explore | **Selesai** |
| 7 | Testing akhir dan regresi | **Selesai** |

## Perubahan database

| Migrasi | Tahap | Isi |
|---|---|---|
| `backend/migrations/20261222_kyora_clan_fondasi.sql` | 1 | `clans`, `clan_roles`, `clan_role_permissions`, `clan_members`, `clan_join_requests`, `clan_invites`, `clan_settings` |
| `backend/migrations/20261223_kyora_clan_tahap2.sql` | 2 | Seed `clan_role_permissions` (13 permission), `kyora_clan_has_perm`, RPC `kyora_clan_create/update/update_settings/join/request/decide_request/cancel_request/invite/respond_invite/cancel_invite/leave/kick/change_role/transfer_leader/disband` |
| `backend/migrations/20261224_kyora_clan_tahap3.sql` | 3 | `clan_progression`, `clan_wallets`, `clan_wallet_ledger`, `clan_member_contributions`, `clan_daily_claims`, `clan_level_rewards`, kurva level `kyora_clan_level_for_xp`, `kyora_clan_donate`, `kyora_clan_wallet_spend`, `kyora_clan_claim_daily` |
| `backend/migrations/20261225_kyora_clan_tahap4.sql` | 4 | `clan_seasons`, `clan_season_standings`, `clan_cosmetics` (+6 seed), `clan_owned_cosmetics`, `clan_equipped_cosmetics`, `kyora_clan_leaderboard`, `kyora_clan_close_season`, `kyora_clan_buy_cosmetic`, `kyora_clan_equip_cosmetic` |
| `backend/migrations/20261226_kyora_clan_tahap5.sql` | 5 | `clan_chat_messages`, `clan_chat_mutes`, `clan_announcements`, `clan_activity`, trigger pencatatan activity otomatis, `kyora_clan_mute_member`, `kyora_clan_unmute_member` |

Semua migrasi terdaftar di `vps/migrasi.sh` dan digabung ke `sql/penuh-basic.sql`. Tabel `clan_chat_messages` juga didaftarkan di `backend/server/turso.ts` agar otomatis memakai sqld saat `KYORA_SQLD_URL` aktif.

## Perubahan API (`backend/server/clan/`)

- **Tahap 2 (`clan.ts`, `membership.ts`, `permission.ts`, `validation.ts`)**: `GET /clan/list`, `GET /clan/me`, `GET /clan/:id`, `POST /clan`, `PATCH /clan/:id`, `PATCH /clan/:id/settings`, `POST /clan/:id/disband`, `GET /clan/:id/members`, `POST /clan/:id/join`, `POST /clan/:id/leave`, `POST /clan/:id/kick`, `POST /clan/:id/members/:userId/role`, `POST /clan/:id/transfer`, `POST /clan/:id/request`, `GET /clan/:id/requests`, `POST /clan/:id/requests/:requestId/decide`, `POST /clan/requests/:requestId/cancel`, `POST /clan/:id/invite`, `GET /clan/:id/invites`, `GET /clan/invites/me`, `POST /clan/invites/:inviteId/respond`, `POST /clan/:id/invites/:inviteId/cancel`.
- **Tahap 3 (`xp.ts`, `wallet.ts`, `reward.ts`)**: `GET /clan/:id/profile`, `GET /clan/:id/contributions`, `POST /clan/:id/donate`, `GET /clan/:id/wallet`, `POST /clan/:id/wallet/spend`, `GET /clan/:id/daily-reward`, `POST /clan/:id/daily-reward/claim`.
- **Tahap 4 (`leaderboard.ts`, `kosmetik.ts`)**: `GET /clan/leaderboard`, `GET /clan/seasons`, `POST /clan/seasons/:id/close`, `GET /clan/seasons/:id/standings`, `GET /clan/cosmetics/catalog`, `GET /clan/:id/cosmetics`, `POST /clan/:id/cosmetics/:cosmeticId/buy`, `POST /clan/:id/cosmetics/:cosmeticId/equip`.
- **Tahap 5 (`chat.ts`, `activity.ts`)**: `GET/POST /clan/:id/chat`, `DELETE /clan/:id/chat/:msgId`, `POST /clan/:id/chat/mute`, `POST /clan/:id/chat/unmute`, `GET/POST /clan/:id/announcements`, `PATCH/DELETE /clan/:id/announcements/:annId`, `POST /clan/:id/announcements/:annId/pin`, `GET /clan/:id/activity`.

## Perubahan UI/UX & Ikon (`app/`)

- `app/src/main/kotlin/com/kyora/app/ui/icons/ClanIcons.kt`: 22 ikon vektor kustom (grid 24dp, stroke 1.75f, rounded, varian aktif) + `RoleBadgeChip` tanpa emoji.
- `app/src/main/kotlin/com/kyora/app/data/Clan.kt` & `KyoraCloud.kt`: model data Clan, `PATCH` support, dan `ClanApi`.
- `app/src/main/kotlin/com/kyora/app/ui/screens/ClanBanner.kt`: `BannerClanProfil` memakai gaya identik banner Explore (`28.dp`, `kilauBanner`, overlay gelap + glow ungu).
- `app/src/main/kotlin/com/kyora/app/ui/screens/ClanScreens.kt` & `ClanSubScreens.kt`: Beranda Clan, Clan Saya / Detail, Chat, Leaderboard & Season, Pengaturan, Preview Ikon, lengkap dengan 4 state (loading, kosong, error, tanpa izin) dan dukungan reduce motion.
- `app/src/main/kotlin/com/kyora/app/ui/screens/ExploreScreen.kt`: menyambungkan kartu menu Clan ke `ClanHubScreen`.

## Hasil tes tahap 7 (2026-12-15, PostgreSQL 15.20, Deno 2.9.9)

| Tes | Hasil |
|---|---|
| `tools/clan-db-test.sh` (33 constraint/relasi/cascade/RLS) | 33/33 lulus |
| `tools/clan-stage2-5-db-test.sh` (transaksi tahap 2–5, role, ekonomi, season, kosmetik, activity, mute) | 4/4 suite lulus |
| Uji paralel konkuren (`kyora_clan_join` slot terakhir 2x, `kyora_clan_claim_daily` 5x, `kyora_clan_donate` 5x) | Lulus (`JOIN_OK=1`, `CLAIM_OK=1`, `DON_OK=2`, `USER_SALDO=10`) |
| `deno test --allow-read backend/server/clan/` | 8/8 lulus |
| `deno check backend/server/clan/*.ts backend/server/turso.ts` | 0 galat |
| `vps/migrasi.sh` pada DB upgrade (`kyora_test`) & DB pasang baru (`sql/penuh-basic.sql` → `kyora_fresh`) + run ulang | Lulus, idempoten ("Skema sudah terbaru.") |

### Sisa catatan

- Build APK Android (`./gradlew assembleDebug`) tidak dijalankan di sandbox karena Android SDK tidak terpasang; kompilasi Kotlin diverifikasi lewat GitHub Actions (`.github/workflows/build-apk.yml`) saat push.
