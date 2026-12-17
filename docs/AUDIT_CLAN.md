# Audit Sistem Clan — Kyora

Tanggal: 2026-12-18. Sumber kebenaran: PostgreSQL RPC + backend TypeScript; Android hanya menampilkan data server.

## Ringkasan bug & perbaikan

| # | Prioritas | Area | File penyebab | Masalah | Perbaikan | Status |
|---|-----------|------|---------------|---------|-----------|--------|
| 1 | P0 | Gacha | `backend/migrations/20270109_kyora_clan_gacha_katalog.sql` (`kyora_clan_gacha_pull`) | Fallback `SELECT ... WHERE is_active = true ORDER BY random()` bisa mengeluarkan item dari rarity lain saat rarity terpilih kosong | Fallback dihapus; pull gagal (RAISE) bila item rarity tidak ada. Rarity dipilih lewat `kyora_clan_gacha_rarity_available` yang hanya memakai rarity dengan item aktif | Diperbaiki di `20270111_kyora_clan_audit.sql` |
| 2 | P0 | Gacha | `backend/server/clan/gacha.ts` | Rate hardcoded `{C:60,R:25,E:10,L:4,M:1}` dan `chance_percent = rate / jumlah item` — mengabaikan `weight`, tidak dinormalisasi saat ada rarity kosong, tidak sama dengan SQL | Rate dinormalisasi ke 100% hanya untuk rarity yang punya item aktif; peluang item = rate rarity × (weight item / total weight rarity). Sama dengan SQL | Diperbaiki |
| 3 | P0 | Gacha | `gacha.ts` | Biaya & pity di respons `/gacha` hardcoded (100/900, 50/100), tidak membaca `clan_admin_settings` | Dibaca dari `clan_admin_settings`; ditambah `pity_config` | Diperbaiki |
| 4 | P1 | Gacha | `20270109` `kyora_clan_gacha_pull` | Jaminan 10x mengganti pull pertama jadi `R` walau rarity R tidak punya item aktif; pity tidak dihitung ulang setelah penggantian | Jaminan memilih rarity R+ yang tersedia; pity dihitung ulang dari daftar rarity final | Diperbaiki |
| 5 | P1 | Gacha | `20270109` | Pity Legendary/Mythic memakai `pity_legendary`/`pity_mythic` dari settings — sudah benar, tetapi `kyora_clan_gacha_rarity` lama (dipakai tes/klien) masih ada dan tidak sadar item aktif | Fungsi baru `kyora_clan_gacha_rarity_available`; fungsi lama dibiarkan untuk kompatibilitas | Diperbaiki |
| 6 | P0 | Ekonomi | `20261231_kyora_clan_grade.sql` `kyora_clan_donate` | Dua request donasi bersamaan bisa sama-sama lolos cek batas harian (cek `sum` sebelum lock wallet) | Ditambah `pg_advisory_xact_lock(hashtext('clan_donate:'||clan||':'||user))` sebelum cek batas | Diperbaiki |
| 7 | P1 | Ekonomi | `kyora_clan_donate` | Idempotency key dicek sebelum lock; dua request dengan key sama bisa balapan | Cek idempotency dilakukan setelah advisory lock per (clan,user) | Diperbaiki |
| 8 | P1 | Progression | `xp.ts` vs `20261224_kyora_clan_tahap3.sql` | Kurva XP sudah identik (`500*(L-1)*L`), diverifikasi lewat tes | Tes invarian ditambahkan | Terverifikasi |
| 9 | P1 | Permission | `clan_test.ts` vs `20270110_kyora_clan_pengaturan_leader.sql` | Tes membandingkan matriks TS dengan seed tahap 2 yang masih memberi `vice` izin `edit_clan`/`edit_settings`; `permission.ts` sendiri sudah benar (tanpa izin itu) | Tes disesuaikan mengikuti migrasi 20270110 | Diperbaiki |
| 10 | P2 | Test | `clan_test.ts` | 3 tes gagal: matriks izin usang, filter `membership_type` vs `join_policy`, tes gacha pull tidak menyediakan baris `clan_members` | Tes diperbarui sesuai kontrak terbaru | Lulus |

## Catatan yang belum diverifikasi
- Tidak ada `psql` di sandbox: migrasi `20270111_kyora_clan_audit.sql` belum dijalankan ke PostgreSQL nyata. Hanya diverifikasi secara statis dan lewat tes teks.
- Tidak ada JDK/Android SDK: perubahan Kotlin (`ClanGacha.kt`, `Clan.kt`) belum di-compile.
- `deno test --allow-read backend/server/clan/` lulus 26/26.
