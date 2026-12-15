# Progres Fitur Clan Kyora

Jika terkena limit: baca berkas ini, lanjutkan dari tahap terakhir yang berstatus **Belum selesai**,
jangan ulangi pekerjaan yang sudah **Selesai**. Audit lengkap: [`AUDIT.md`](AUDIT.md).

## Rencana 7 tahap

| # | Tahap | Status |
|---|---|---|
| 1 | Audit, rancangan database, dan fondasi API | **Selesai** (lihat di bawah) |
| 2 | Clan, membership, role, dan permission | Belum mulai |
| 3 | Ekonomi clan: XP, level, kontribusi, wallet, reward | Belum mulai |
| 4 | Leaderboard, season, dan kosmetik | Belum mulai |
| 5 | Clan chat, announcement, dan activity | Belum mulai |
| 6 | UI/UX, sistem ikon, dan integrasi Explore | Belum mulai |
| 7 | Testing akhir dan regresi | Belum mulai |

## Perubahan database

| Migrasi | Tahap | Isi |
|---|---|---|
| `backend/migrations/20261222_kyora_clan_fondasi.sql` | 1 | `clans`, `clan_roles` (5 role, terisi), `clan_role_permissions` (kosong; diisi tahap 2), `clan_members`, `clan_join_requests`, `clan_invites`, `clan_settings` |

Cara kerja migrasi ini: terdaftar di `vps/migrasi.sh` (database lama), digabung ke `sql/penuh-basic.sql`
(pasang baru), rollback manual di `docs/clan/rollback/20261222_kyora_clan_fondasi.down.sql`.

Constraint penting: nama dan tag unik (tanpa beda huruf, hanya untuk clan aktif); satu pengguna satu clan
(`clan_members_one_clan_idx`); satu Leader per clan (`clan_members_one_leader_idx`); satu request dan satu invite
terbuka per pasangan (clan, pengguna); invite ke diri sendiri ditolak; RLS menyala, `anon`/`authenticated` tanpa akses.

## Perubahan API

Belum ada rute Clan. `backend/server/clan/index.ts` adalah pintu masuk (`/clan/*`) dan sengaja mengembalikan `null`
di tahap 1, sehingga balasan server tidak berubah. Titik sambung di `backend/server/index.ts`: 1 impor + 1 pemanggilan
(12 baris tambahan, tanpa penghapusan), tepat setelah pemeriksaan token dan pemblokiran.

## Struktur modul backend (`backend/server/clan/`)

`types.ts` (kontrak `ClanDeps`), `errors.ts` (format galat `{error}` + status), `permission.ts` (role dan peringkat),
`index.ts` (router), lalu kerangka kosong per modul: `clan`, `membership`, `xp`, `wallet`, `reward`, `leaderboard`,
`kosmetik`, `chat`, `activity`. Tiap tahap mengisi modulnya sendiri.

## Tahap 1: hasil tes (dijalankan 2026-12-15, PostgreSQL 16, Deno 2.9)

| Tes | Hasil |
|---|---|
| Migrasi naik pada DB dari baseline lama (via `vps/migrasi.sh` asli, data pengguna lama utuh) | Lulus |
| Migrasi dijalankan ulang (idempoten) dan `migrasi.sh` kedua kali ("Skema sudah terbaru") | Lulus |
| Rollback manual (turun) menghapus 7 tabel Clan, 31 tabel lain utuh; naik lagi | Lulus |
| Pasang baru dari `sql/penuh-basic.sql` (7 tabel Clan ada, migrasi tercatat, tidak dijalankan dobel) | Lulus |
| `tools/clan-db-test.sh`: 33 uji constraint/relasi/cascade/akses, pada DB upgrade dan DB pasang baru | 33/33 lulus, 33/33 lulus |
| `deno test backend/server/clan/`: 5 uji (router tidak menjawab, role sama dengan seed SQL, `roleSah`, galat) | 5/5 lulus |
| Server Deno dijalankan sebelum dan sesudah perubahan; balasan `/clan`, `/clan/me`, `/clan/list`, `/clanx`, `/tidak-ada`, `/friends`, `/me`, `/health` dibandingkan | Identik |
| `deno check index.ts`: galat tipe sebelum dan sesudah perubahan | 9 galat lama, identik, tidak ada galat baru |

### Sisa masalah dan catatan

- `deno check index.ts` memiliki 9 galat tipe yang sudah ada sebelum Clan (di `index.ts`, bukan di kode Clan). Tidak diperbaiki karena di luar cakupan; build Docker memakai `deno cache` sehingga tidak terpengaruh.
- `/health` menjawab 500 pada uji lokal karena PostgREST tidak tersedia di lingkungan uji; sama persis sebelum dan sesudah perubahan, jadi bukan regresi. Uji lewat PostgREST sungguhan dan build APK ada di GitHub Actions / VPS.
- Belum diuji: pemasangan di VPS produksi. Terapkan lewat alur `start.sh`: `./start.sh --update`, lalu `cd vps && ./migrasi.sh` (atau `./sql-jalan.sh`); pasang baru lewat `./start.sh --pasang`.
- Keputusan yang menunggu pemilik: penyimpanan logo/banner Clan (R2 di `AUDIT.md`), sebelum tahap 2 membuat unggahan.
