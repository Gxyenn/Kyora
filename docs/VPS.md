# Kyora di VPS sendiri

Server Kyora di VPS sendiri. Backend `backend/server/index.ts` dijalankan lewat Deno di Docker.
Database dimulai dari skema standar di folder `sql/`; impor dari database lain sudah dihapus.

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
setelah sehat baru ditanya alamat http/https final. Database selalu dimulai **baru (0 data)**
dengan skema + data dasar dari `sql/penuh-basic.sql`. Rincian & pemecahan masalah: `vps/PANDUAN-PASANG.md`.
Pantau & kelola setelah terpasang (real-time, ganti IP ⇄ domain, restart, log, backup): `cd vps && ./panel.sh`.

## Urutan manual (bila ingin kendali per langkah)

1. **Pasang Docker** di VPS: `curl -fsSL https://get.docker.com | sudo sh && sudo usermod -aG docker $USER` (logout-login lagi).
2. **Clone** repo (branch `main`) dan masuk ke `vps/`.
3. **Terapkan skema** (database kosong): `psql -v ON_ERROR_STOP=1 -1 -f ../sql/penuh-basic.sql`
   (atau nanti lewat `./sql-jalan.sh` setelah backend menyala).
4. `./siapkan.sh http://IP_VPS` → membuat `.env` (password, JWT, token cron, token API dari `Social.kt`).
5. `nano .env` → isi bagian **ISI SENDIRI** (`KYORA_CATALOG_KEY`, Firebase, DANA, dst).
6. `docker compose up -d --build` → cek `curl http://IP_VPS/health -H "x-kyora-token: <KYORA_API_TOKEN>"`.
7. Isi `KYORA_BACKEND_URL` (GitHub Variables) ke `http://IP_VPS/functions/v1/kyora`, build APK baru.
8. Ganti domain/HTTPS bila perlu: `./panel.sh --alamat https://api.domainkamu.com`.
9. Pasang berkas SQL baru kapan saja: `./sql-jalan.sh` (git pull → SQL baru → migrasi → restart).
10. Jadwalkan cadangan harian: `crontab -e` → `15 3 * * * /home/USER/Kyora/vps/backup.sh >> /home/USER/backup/cron.log 2>&1`.

Catatan:
- Impor dari Supabase/Turso/berkas `.db` sudah dihapus. Satu-satunya jalur impor adalah `sql/`.
- APK mengizinkan HTTP biasa (`usesCleartextTraffic`), jadi domain/HTTPS tidak wajib. Bila nanti punya domain: `./siapkan.sh https://api.domainkamu.com` lalu `docker compose up -d`.
- Port 5432 (Postgres) dan 8080 (sqld) **tidak** dibuka ke luar; hanya 80/443 lewat Caddy.
- `/push/scan` (notifikasi episode baru) dipanggil otomatis tiap 5 menit oleh service `cron`.

## Media (kebijakan hibrida)

| Jenis | Disimpan di |
|---|---|
| Foto profil (`avatar`), bukti transfer/TRX (`bukti`), gambar QRIS (`qris`) | Postgres `public.media`, tautan `/media/<id>` |
| Chat global, gift, background profil, stiker | Imgur → catbox.moe (cadangan) |

`POST /media` hanya menerima `avatar`, `bukti`, dan `qris`; jenis lain ditolak **400**. APK
memilih tujuan otomatis (`ImageUpload.tujuanMedia`), dan jalur `/upload` warisan tetap ke
layanan luar.

- Batas DB: avatar 2 MiB, bukti & qris 4 MiB; format JPEG/PNG/WebP.
- Kuota DB per akun: 30 berkas / 15 MiB. Dedupe memakai SHA-256 per pengguna.
- `GET /media/<id>` publik (dipakai `<img>`/Coil) dengan `Cache-Control: immutable` + ETag;
  id UUID acak sehingga tidak bisa ditebak. `DELETE` hanya pemilik atau Developer Utama.
- Foto lama yang masih menunjuk catbox/imgur tetap tampil lewat proksi `/img?u=…`.
- QRIS: Panel mengunggah gambar lewat `POST /panel/qris` ke `media.kind='qris'`; payload teks
  tetap di `app_settings.premium_qris` (`media_id` menunjuk gambarnya). Panel tidak bergantung
  pada berkas gambar di disk VPS.

Pindahkan avatar/bukti lama ke DB (idempotent, ada dry-run):

```bash
cd vps
./media-impor.sh --dry-run
./media-impor.sh
```

Pindahkan baris **warisan** chat/gift/background yang terlanjur di DB (commit `4a0412f`) ke
layanan luar:

```bash
./media-pindah.sh --dry-run    # rencana saja
./media-pindah.sh --terapkan   # unggah → ganti rujukan → hapus baris (minta konfirmasi YA)
```

Statistik (database vs layanan luar) & pembersihan yatim (manual, tidak otomatis saat unggah):

```bash
./media.sh statistik
./media.sh daftar-yatim
./media.sh bersihkan --dry-run
./media.sh bersihkan                  # avatar/bukti/lain; qris tidak pernah dihapus otomatis
./media.sh bersihkan --termasuk-bukti # bukti premium; sqld harus hidup
```

Backup tidak berubah: tabel `media` ikut `pg_dump` (`./backup.sh`, backup harian), jadi media DB
ikut tersimpan dan ikut pulih. Karena background/chat tidak lagi di DB, pertumbuhannya jauh
lebih lambat — pantau dengan `./media.sh statistik` atau panel **Database & Backup → Ukuran
tabel Postgres**.
