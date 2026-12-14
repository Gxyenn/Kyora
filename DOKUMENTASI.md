# Dokumentasi Server Kyora (VPS)

Branch `server-vps` adalah server Kyora yang berjalan di VPS sendiri. Tidak ada Supabase atau Turso
yang dipakai untuk menjalankannya. Keduanya hanya muncul di fitur **import data lama**.

## Daftar isi
1. [Isi server](#1-isi-server)
2. [Persiapan](#2-persiapan)
3. [Cara pasang](#3-cara-pasang)
4. [Env yang harus diisi](#4-env-yang-harus-diisi)
5. [Mengelola server (panel.sh)](#5-mengelola-server-panelsh)
6. [Backup dan pulihkan](#6-backup-dan-pulihkan)
7. [Ganti domain atau IP](#7-ganti-domain-atau-ip)
8. [Update backend](#8-update-backend)
9. [Build APK](#9-build-apk)
10. [Pemecahan masalah](#10-pemecahan-masalah)

---

## 1. Isi server

Semua berjalan lewat Docker Compose (`vps/docker-compose.yml`):

| Service | Fungsi |
|---|---|
| `db` | Postgres 17, data utama (pengguna, profil, dll.) |
| `postgrest` | REST untuk Postgres |
| `sqld` | libSQL lokal: chat, komentar, riwayat, bookmark, gift, transaksi |
| `kyora` | Backend Deno (`backend/server/index.ts`) |
| `caddy` | Pintu masuk HTTP/HTTPS, sertifikat otomatis bila pakai domain |
| `cron` | Tugas berkala |

Struktur penting:

```
backend/server/      kode backend (Deno)
backend/migrations/  migrasi SQL
backend/schema.sql   skema dasar
vps/                 pasang.sh, panel.sh, backup.sh, pulihkan.sh, migrasi.sh, docker-compose.yml, Caddyfile
app/                 aplikasi Android
```

## 2. Persiapan

- VPS Ubuntu 22.04 atau 24.04, minimal 2 vCPU dan 2 GB RAM.
- Akses `ssh` dan hak `sudo`.
- Port **80** dan **443** terbuka.
- (Opsional) Domain yang A record-nya mengarah ke IP VPS. Tanpa domain, server jalan di `http://IP_VPS`.
- Isi `.env` bisa disiapkan sebelum pasang (lihat bagian 4).

## 3. Cara pasang

### Cara tercepat: satu perintah

```bash
git clone -b server-vps https://github.com/Gxyenn/Kyora.git
cd Kyora
chmod +x start.sh
./start.sh
```

- **Belum terpasang:** muncul formulir pemasangan bergaya panel (pilih dengan panah atau angka, Enter untuk
  membuka, `q` untuk keluar). Isi: data baru atau import, alamat (IP atau domain), sumber Supabase/Turso lama
  bila import, `KYORA_CATALOG_KEY`, webhook DANA, Firebase (bisa dari berkas JSON), email Developer dan admin.
  Lalu pilih **▶ MULAI PASANG**. `start.sh` membuat `.env` (semua password dan token dibuat otomatis) dan
  menjalankan `pasang.sh` untuk memasang Docker, membangun, menyalakan service, dan memasang backup harian.
- **Sudah terpasang:** `./start.sh` langsung membuka panel kelola (bagian 5).
- Pemasangan terputus? Jalankan `./start.sh` lagi. Isian di `.env` terbawa dan prosesnya aman diulang.
- `./start.sh --pasang` memaksa formulir pemasangan tampil lagi.

Bagian A dan B di bawah adalah cara manual lewat `pasang.sh`, untuk yang butuh kontrol penuh.

### A. Server baru (database kosong)

```bash
git clone -b server-vps https://github.com/Gxyenn/Kyora.git
cd Kyora/vps
chmod +x *.sh
./pasang.sh --baru
```

`pasang.sh` aman dijalankan ulang. Nilai rahasia yang sudah ada di `.env` tidak ditimpa. Ia akan:
memasang Docker bila belum ada, membuat `.env` (password, JWT, token otomatis), membangun dan
menyalakan service, menerapkan skema, lalu memasang backup harian.

Lanjut dengan alamat akhir:

```bash
./pasang.sh --domain https://api.domainkamu.com
```

### B. Pindahan dari Supabase dan Turso (import)

```bash
./pasang.sh --import
```

Urutannya: **Supabase dulu** (dump Postgres), **lalu Turso**. Setiap langkah boleh dilewati.

| Kebutuhan | Perintah |
|---|---|
| Pulihkan Postgres dari dump yang sudah ada | `./pasang.sh --dump ~/backup/supabase.dump` |
| Salin Turso lama (butuh URL `libsql://...` dan token) | `./pasang.sh turso pindah` |
| Turso dari berkas `.db` (Export Database di dasbor Turso) | `./pasang.sh turso db ~/kyora.db` |
| Turso dibuat baru, tanpa data | `./pasang.sh --import --turso-lewati` |

Catatan: lakukan impor Turso **sebelum** backend pertama kali menyala, supaya catatan penyalinan ikut
terbawa. Berkas asli tidak diubah, dan isi sqld dicadangkan dulu sebelum ditimpa.

### Opsi `pasang.sh` lainnya

| Opsi | Arti |
|---|---|
| `--baru` | Database baru, 0 data |
| `--import` | Mode import data lama |
| `--yes` | Tanpa pertanyaan (pakai `.env` dan pilihan tersimpan) |
| `--env-file /path/kyora.env` | Pakai berkas env lain |
| `--no-cron` | Jangan pasang backup harian |
| `--skip-restore` | Lewati pemulihan |
| `--skip-build` | Jangan build ulang image |
| `--ulang-pilihan` | Tanya ulang pilihan database yang tersimpan |

Setelah pasang, cek isi `.env`:

```bash
sudo ./cek.sh
```

## 4. Env yang harus diisi

Berkas: `vps/.env` (dibuat dari `vps/.env.example`, jangan di-commit).

### Dibuat otomatis (tidak perlu diisi manual)

| Variabel | Fungsi |
|---|---|
| `PUBLIC_URL` | Alamat server (`http://IP` atau `https://domain`) |
| `DOMAIN` | Domain untuk HTTPS otomatis. Kosong = HTTP port 80 |
| `POSTGRES_PASSWORD` | Password Postgres |
| `AUTHENTICATOR_PASSWORD` | Password role PostgREST |
| `JWT_SECRET` | Rahasia JWT PostgREST |
| `SERVICE_ROLE_KEY` | Kunci service backend ke PostgREST |
| `KYORA_API_TOKEN` | Token app ke server. **Harus sama** dengan `CLOUD_API_TOKEN` di `app/.../data/Social.kt` |
| `KYORA_CRON_TOKEN` | Token tugas cron |
| `KYORA_PANEL_TOKEN` | Token `panel.sh` (dipasang otomatis saat pertama kali panel dibuka) |

### Wajib diisi sendiri

| Variabel | Fungsi | Bila kosong |
|---|---|---|
| `KYORA_CATALOG_KEY` | API key katalog anime (VelyDocs) | Daftar anime di app tidak muncul |
| `DANA_WEBHOOK_SECRET` | Rahasia webhook pembayaran DANA | Premium otomatis mati |
| `FIREBASE_PROJECT_ID` | ID project Firebase. Harus sama dengan `project_id` di `app/google-services.json` | Notifikasi push mati |
| `FIREBASE_CLIENT_EMAIL` | Email service account (`...@...gserviceaccount.com`) | Notifikasi push mati |
| `FIREBASE_PRIVATE_KEY` | Private key service account. Satu baris, tanda kutip tunggal, biarkan tulisan `\n` apa adanya | Notifikasi push mati |

### Opsional

| Variabel | Fungsi |
|---|---|
| `KYORA_OWNER_EMAILS` | Email Developer utama (pisahkan koma). Akunnya harus sudah pernah login |
| `KYORA_ADMIN_EMAILS` | Email admin bawaan (pisahkan koma) |
| `KYORA_GITHUB_TOKEN` | Hanya bila repo rilis APK bersifat privat |
| `KYORA_CATALOG_BASE`, `KYORA_CATALOG_PATH` | Alamat katalog kustom |

Variabel opsional dikomentari di `.env.example`. Jangan diisi kosong, karena nilai bawaan malah hilang.

Setelah mengubah `.env`:

```bash
sudo docker compose up -d kyora
```

Atau ubah lewat `./panel.sh` → **Setelan (.env)**, yang menyalakan ulang backend otomatis.

### Variabel build (di GitHub, bukan di VPS)

| Variabel | Fungsi |
|---|---|
| `KYORA_BACKEND_URL` | Repo → Settings → Variables. Contoh `https://api.domainkamu.com/functions/v1/kyora`. Kosong = app offline |

## 5. Mengelola server (panel.sh)

```bash
cd Kyora
./start.sh        # atau: cd vps && ./panel.sh
```

Navigasi: `↑/↓` atau `j/k` untuk memilih, `Enter` untuk membuka, angka `1-9` untuk langsung pilih,
`q` untuk kembali.

| Menu | Isi |
|---|---|
| Cari pengguna | Cari akun, beri Premium atau Kyrstal, cabut Premium, jadikan admin, blokir |
| Premium & Gift | Gift ke semua, giveaway, daftar Premium, transaksi, QRIS |
| Blokir akun | Blokir dan buka blokir |
| Admin | Kelola admin |
| Aplikasi | Perawatan, pengumuman, popup, notifikasi, donasi, masukan |
| Server & Domain | Ganti domain/IP, cek DNS, restart, log, backup, impor `.db`, edit `.env`, update backend |
| Database & Backup | Backup penuh, daftar, pulihkan, jalankan SQL (Postgres/sqld/berkas `.sql`), psql, ukuran tabel |
| Setelan (.env) | Lihat, ubah, tambah, hapus variabel |
| Dashboard real-time | Status service, health, CPU dan memori |

Tanpa menu:

```bash
./panel.sh --sekali                          # satu potret status
./panel.sh --interval 5                      # refresh tiap 5 detik
./panel.sh --alamat https://api.domain.com   # ganti alamat langsung
```

Jika `docker` butuh sudo, jalankan `sudo ./panel.sh`.

## 6. Backup dan pulihkan

Backup harian otomatis (cron) disimpan 14 hari di `~/backup`. Backup manual: `./backup.sh` atau
`./panel.sh` → Database & Backup → Backup penuh.

Isi satu backup:

| Berkas | Isi |
|---|---|
| `postgres-<waktu>.dump` | Postgres schema `public` (untuk dipulihkan) |
| `postgres-penuh-<waktu>.sql.gz` | `pg_dumpall`: semua database dan role |
| `sqld-<waktu>.jsonl` | Seluruh isi sqld |
| `env-<waktu>.bak` | Salinan `.env` (berisi rahasia, hanya bisa dibaca pemilik) |

Pulihkan Postgres:

```bash
./pulihkan.sh ~/backup/postgres-YYYYMMDD-HHMM.dump
```

Dump dipulihkan ke database salinan dulu, lalu diganti hanya bila kamu setuju. Database lama
tidak dihapus, hanya diganti nama menjadi `kyora_lama_<waktu>`.

Pulihkan sqld: `./pasang.sh turso db <berkas.db>` untuk `.db`, atau gunakan menu Impor di panel.

Simpan salinan `~/backup` di tempat lain (unduh dengan `scp`). Backup yang hanya ada di VPS hilang
bersama VPS.

## 7. Ganti domain atau IP

1. Arahkan A record domain ke IP VPS.
2. `./panel.sh` → Server & Domain → **Cek DNS domain**.
3. **Ganti domain / IP**, atau langsung: `./panel.sh --alamat https://api.domainkamu.com`.
4. Build APK baru dengan `KYORA_BACKEND_URL` yang sesuai (bagian 9).

Jika penerapan gagal, panel kembali ke alamat lama.

## 8. Update backend

```bash
./panel.sh        # Server & Domain → Perbarui backend
```

Setara dengan:

```bash
git pull --ff-only && sudo docker compose up -d --build kyora && sudo docker compose restart caddy
```

## 9. Build APK

1. Di GitHub: Settings → Secrets and variables → Actions → Variables → tambah `KYORA_BACKEND_URL`.
2. Pastikan `CLOUD_API_TOKEN` di `app/src/main/kotlin/com/kyora/app/data/Social.kt` sama dengan
   `KYORA_API_TOKEN` di `.env` server.
3. Jalankan workflow `build-apk` (atau push ke branch).

## 10. Pemecahan masalah

| Gejala | Cek |
|---|---|
| App tidak terhubung | `sudo ./cek.sh`, lalu `curl <PUBLIC_URL>/functions/v1/kyora/health` |
| Token app berbeda | `KYORA_API_TOKEN` harus sama dengan `CLOUD_API_TOKEN` di `Social.kt` |
| Anime tidak muncul | Isi `KYORA_CATALOG_KEY` |
| Notifikasi push mati | Isi tiga variabel `FIREBASE_*`, dan `FIREBASE_PROJECT_ID` harus cocok dengan `google-services.json` |
| Premium tidak otomatis | Isi `DANA_WEBHOOK_SECRET` |
| HTTPS tidak terbit | DNS belum mengarah ke VPS, atau port 80/443 tertutup |
| Lihat log | `./panel.sh` → Server & Domain → Lihat log |
| Status service | `sudo docker compose ps` |
