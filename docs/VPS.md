# Kyora di VPS sendiri

Server Kyora di VPS sendiri. Backend `backend/server/index.ts` dijalankan lewat Deno di Docker.
Impor data lama dari Supabase/Turso bersifat opsional (lihat langkah di bawah).

```
APK ──► Caddy (:80/:443) ──► kyora (Deno) ──► PostgREST ──► Postgres 17
                                   └────────► sqld (libSQL lokal)
```

Semua berkas ada di folder `vps/`.

## Cara cepat (satu perintah)

Semua langkah di bawah sudah otomatis lewat `vps/pasang.sh` — cek prasyarat, pasang Docker,
buat `.env`, tanya secret, pulihkan dump, build & nyalakan, uji `/health`, pasang backup harian:

```bash
cd Kyora/vps
chmod +x pasang.sh
./pasang.sh
```

Idempoten (aman diulang). Alamat tidak ditanya di awal: backend menyala dulu dengan IP VPS, lalu
setelah sehat baru ditanya alamat http/https final. Di awal kamu memilih database **Baru** (0 data)
atau **Import** (langkah 1 Supabase, langkah 2 Turso mau/lewati); pilihan tersimpan di `vps/.pasang-pilihan`. Rincian & pemecahan masalah: `vps/PANDUAN-PASANG.md`.
Pantau & kelola setelah terpasang (real-time, ganti IP ⇄ domain, restart, log, backup): `cd vps && ./panel.sh`.

## Urutan manual (bila ingin kendali per langkah)

1. **Pasang Docker** di VPS: `curl -fsSL https://get.docker.com | sudo sh && sudo usermod -aG docker $USER` (logout-login lagi).
2. **Clone** repo (branch `server-vps`) dan masuk ke `vps/`.
3. **Cadangkan data lama** ke VPS:
   - Postgres Supabase: `docker run --rm postgres:17-alpine pg_dump "<connection string session pooler>" --schema=public --no-owner --no-privileges -Fc > ~/backup/supabase_public.dump`
   - Turso: dilakukan oleh `./pasang.sh turso pindah` (langkah 7).
4. `./siapkan.sh http://IP_VPS` → membuat `.env` (password, JWT, token cron, token API dari `Social.kt`).
5. `nano .env` → isi bagian **ISI SENDIRI** (secret lama dari Supabase: `KYORA_CATALOG_KEY`, Firebase, DANA, dst).
6. `docker compose up -d db sqld postgrest` lalu `./pulihkan.sh ~/backup/supabase_public.dump`.
7. `./pasang.sh turso pindah` (isi alamat + token Turso lama). Data lama disalin ke `backup/` **dan** dimasukkan ke sqld.
   Tanpa alamat + token (mis. akun diblokir)? Pakai berkas `.db` dari *Export Database* di dasbor Turso:
   `./pasang.sh turso db ~/kyora.db` (atau `./pasang.sh --turso-db ~/kyora.db` saat memasang).
8. `docker compose up -d --build` → cek `curl http://IP_VPS/health -H "x-kyora-token: <KYORA_API_TOKEN>"`.
9. Ganti `CLOUD_BASE_URL` di `app/src/main/kotlin/com/kyora/app/data/Social.kt` ke `http://IP_VPS/functions/v1/kyora`, build APK baru.
10. Jadwalkan cadangan harian: `crontab -e` → `15 3 * * * /home/USER/Kyora/vps/backup.sh >> /home/USER/backup/cron.log 2>&1`.

Catatan:
- Impor Turso harus dilakukan **sebelum** backend pertama kali menyala, supaya catatan `salin_*` di `kyora_meta` ikut terbawa dan backend tidak menyalin ulang data lama dari Postgres.
- APK mengizinkan HTTP biasa (`usesCleartextTraffic`), jadi domain/HTTPS tidak wajib. Bila nanti punya domain: `./siapkan.sh https://api.domainkamu.com` lalu `docker compose up -d`.
- Port 5432 (Postgres) dan 8080 (sqld) **tidak** dibuka ke luar; hanya 80/443 lewat Caddy.
- `/push/scan` (notifikasi episode baru) dipanggil otomatis tiap 5 menit oleh service `cron`.
