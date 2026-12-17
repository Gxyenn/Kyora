# Dokumentasi Server Kyora (VPS)

Branch `main` adalah server Kyora yang berjalan di VPS sendiri. Database dimulai dari skema
standar di folder [`sql/`](sql/) (skema penuh + data dasar). **Impor dari database lain sudah
dihapus**; satu-satunya jalur impor yang didukung adalah `sql/penuh-basic.sql`.

## Daftar isi
1. [Isi server](#1-isi-server)
2. [Persiapan](#2-persiapan)
3. [Cara pasang](#3-cara-pasang)
4. [Env yang harus diisi](#4-env-yang-harus-diisi)
5. [Mengelola server (panel.sh)](#5-mengelola-server-panelsh)
5b. [Media di database sendiri](#5b-media-di-database-sendiri)
6. [Backup dan pulihkan](#6-backup-dan-pulihkan)
7. [Ganti domain atau IP](#7-ganti-domain-atau-ip)
8. [Update backend](#8-update-backend)
9. [Build APK](#9-build-apk)
10. [Catatan migrasi untuk pengguna lama](#10-catatan-migrasi-untuk-pengguna-lama)
11. [Pemecahan masalah](#11-pemecahan-masalah)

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
sql/penuh-basic.sql  skema penuh + data dasar (satu-satunya jalur impor)
sql/README.md        aturan impor & berkas SQL baru
vps/                 pasang.sh, panel.sh, backup.sh, pulihkan.sh, sql-jalan.sh, migrasi.sh, docker-compose.yml, Caddyfile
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
git clone -b main https://github.com/Gxyenn/Kyora.git
cd Kyora
chmod +x start.sh
./start.sh
```

- **Belum terpasang:** muncul formulir pemasangan bergaya panel (pilih dengan panah atau angka, Enter untuk
  membuka, `q` untuk keluar). Isi: alamat (IP atau domain), `KYORA_CATALOG_KEY`, webhook DANA,
  Firebase (bisa dari berkas JSON), email Developer dan admin. Database selalu dimulai kosong
  dengan skema standar dari `sql/`.
  Lalu pilih **▶ MULAI PASANG**. `start.sh` membuat `.env` (semua password dan token dibuat otomatis) dan
  menjalankan `pasang.sh` untuk memasang Docker, membangun, menyalakan service, dan memasang backup harian.
- **Sudah terpasang:** `./start.sh` langsung membuka panel kelola (bagian 5).
- Pemasangan terputus? Jalankan `./start.sh` lagi. Isian di `.env` terbawa dan prosesnya aman diulang.
- `./start.sh --pasang` memaksa formulir pemasangan tampil lagi.

Bagian A dan B di bawah adalah cara manual lewat `pasang.sh`, untuk yang butuh kontrol penuh.

### A. Server baru (database kosong)

```bash
git clone -b main https://github.com/Gxyenn/Kyora.git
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

### B. Impor lokal/basic (sql standar)

Jalur impor yang didukung hanya `sql/penuh-basic.sql`. Berkas itu berisi seluruh skema
(`backend/schema.sql` + semua migrasi) dan data dasar yang dipakai aplikasi.

```bash
# database kosong
psql -v ON_ERROR_STOP=1 -1 -f sql/penuh-basic.sql

# di VPS, cara yang disarankan (sekaligus migrasi + restart backend)
cd vps && ./sql-jalan.sh
```

Aturan lengkap: [`sql/README.md`](sql/README.md). Impor dari Supabase, Turso, atau berkas
`.db`/dump pihak ketiga **tidak lagi tersedia** di `pasang.sh` maupun panel.

### Opsi `pasang.sh` lainnya

### Opsi `pasang.sh` lainnya

| Opsi | Arti |
|---|---|
| `--baru` | Database baru, 0 data (dipertahankan untuk kompatibilitas) |
| `--yes` | Tanpa pertanyaan (pakai `.env` yang ada) |
| `--env-file /path/kyora.env` | Pakai berkas env lain |
| `--no-cron` | Jangan pasang backup harian |
| `--skip-build` | Jangan build ulang image |
| `--domain https://...` | Alamat final setelah backend jalan |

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
| Premium & Gift | Gift ke semua, giveaway, daftar Premium, pengajuan Premium (setujui/tolak + lihat bukti `/media/<id>`), riwayat, unggah QRIS, **Limit & Reset** (limit gift per user / Chat Global / Komentar, batas klaim, batas Premium untuk klaim, jam reset) |
| Blokir akun | Blokir dan buka blokir |
| Admin | Kelola admin |
| Aplikasi | Perawatan, pengumuman, popup, notifikasi, donasi, masukan |
| Server & Domain | Ganti domain/IP, cek DNS, restart, log, backup, Run SQL, edit `.env`, update backend |
| Database & Backup | Backup penuh, daftar, pulihkan, jalankan SQL, Run SQL (`sql/` + migrasi), psql, ukuran tabel, media (database vs layanan luar, pindah & bersihkan) |
| Setelan (.env) | Lihat, ubah, tambah, hapus variabel |
| Dashboard real-time | Status service, health, CPU dan memori |

Tanpa menu:

```bash
./panel.sh --sekali                          # satu potret status
./panel.sh --interval 5                      # refresh tiap 5 detik
./panel.sh --alamat https://api.domain.com   # ganti alamat langsung
```

Jika `docker` butuh sudo, jalankan `sudo ./panel.sh`.

## 5c. Clan Kyora

Fitur Clan memiliki 4 tab utama di aplikasi: **Beranda, Chat, Anggota, Peringkat**.
Donasi, Gacha, Hall, dan Kelola dibuka sebagai halaman/tombol sekunder.

- **Role (5 tingkat):** Leader, Vice, Admiral, Officer, Member. Semua hak akses (ubah profil,
  kick, ubah role, pengumuman, moderasi chat, wallet, gacha) diperiksa di backend/SQL, bukan
  hanya di UI.
- **Syarat & keanggotaan:** buat clan minimal Level 20 + biaya 1.000 Kyrstal; bergabung
  mengikuti metode penerimaan (`public` / `approval` / `invite_only`), level minimal clan, dan
  cooldown 24 jam setelah keluar/dikeluarkan.
- **Ekonomi:** 1 Kyrstal donasi = 10 XP clan; level maks 50; bonus kas naik level = 50 × level
  baru; batas donasi harian = 100 + (grade × 50); grade maks 30 dengan total donasi
  50 × grade²; klaim harian maksimal 1× per hari (Asia/Jakarta). XP hanya progression internal.
  Semua transaksi kas tercatat di `clan_wallet_ledger`.
- **Gacha:** 1× = 100 Kyrstal, 10× = 900 Kyrstal dari kas clan; pity Legendary 50 dan Mythic 100;
  hasil & riwayat dapat dilihat anggota. Katalog item aktif (`clan_gacha_items`) berisi 34 item
  emblem/warna lintas rarity Common/Rare/Epic/Legendary/Mythic dengan bobot `weight`, ikon, dan
  peluang per item (rate rarity dibagi jumlah item rarity); riwayat menyimpan `item_id` +
  `item_name`. UI Gacha punya tab Katalog, hasil 1×/10× menampilkan item + rarity, dan riwayat
  menampilkan nama item. Tab **Level** menampilkan daftar tingkat (syarat XP, kapasitas anggota
  clan, kuota wakil, status tercapai) dari endpoint `/clan/:id/levels` yang membaca konstanta
  kurva XP & badge yang sama dengan SQL.
- **Hall:** status pemutaran tersinkron via polling, daftar penonton, dan chat Hall; video tidak
  diputar langsung di dalam Hall.
- **Panel VPS:** menu **Clan** di `vps/panel.sh` berisi statistik, daftar/pencarian, detail &
  anggota, riwayat transaksi kas, riwayat aktivitas, moderasi, suspend/hapus dengan alasan,
  pengaturan ekonomi & gacha, katalog item & statistik gacha (`/panel/clan/gacha`), serta audit
  log tindakan administrator (`clan_admin_audit`).
  Endpoint panel memakai header `x-kyora-panel` (`KYORA_PANEL_TOKEN`).

Migrasi terkait: `20261222`–`20270109_kyora_clan_gacha_katalog.sql` (sudah masuk `vps/migrasi.sh` dan
`sql/penuh-basic.sql`).

## 5b. Media di database sendiri

**Kebijakan media hibrida** (migrasi `20261220_kyora_media_hibrida.sql`):

| Tujuan | Jenis | Disimpan di |
|---|---|---|
| Database | `avatar` (foto profil), `bukti` (bukti transfer/TRX), `qris` (gambar QRIS statis) | `public.media`, tautan `/media/<id>` |
| Layanan luar | chat global, gift, `background`, stiker, avatar GIF animasi, jenis tak terdaftar | Imgur → catbox.moe (cadangan) |

Avatar GIF tetap di layanan luar karena `POST /media` hanya menerima JPEG/PNG/WebP statis dan
tabel `media` tidak menyimpan animasi. Ini satu-satunya pengecualian untuk jenis `avatar`.

Satu fungsi kebijakan (`tujuanMedia`) menjadi sumber kebenaran: backend menolak `POST /media`
untuk jenis di luar `avatar|bukti|qris` dengan **400** dan pesan yang menyebut jalur yang benar.
Jalur `/upload` (APK lama) tetap meneruskan ke layanan luar dengan urutan Imgur → catbox.

| Hal | Aturan |
|---|---|
| Jenis (`X-Jenis`) | `avatar`, `bukti`, `qris` |
| Format | `image/jpeg`, `image/png`, `image/webp` (dicek dari magic bytes) |
| Batas ukuran | avatar **2 MiB**; bukti & qris **4 MiB** |
| Kuota per akun | maksimal **30 berkas** dan **15 MiB** total (media `qris` tidak dihitung) |
| Dedupe | biner sama (SHA-256) milik pengguna yang sama tidak disimpan dua kali |
| Tautan | `/media/<id>` — id UUID acak, `GET` publik (dipakai `<img>`/Coil), `DELETE` hanya pemilik/Developer Utama |

Unggah lewat curl (token aplikasi + sesi/ID token wajib):

```bash
curl -X POST "$PUBLIC_URL/functions/v1/kyora/media" \
  -H "x-kyora-token: $KYORA_API_TOKEN" \
  -H "x-kyora-session: $SESI" \
  -H "Content-Type: image/jpeg" -H "X-Jenis: avatar" \
  --data-binary @foto.jpg
# → {"id":"…","url":"…/media/…","mime":"image/jpeg","ukuran":123456,"lebar":1024,"tinggi":1024}
```

**URL lama (catbox/imgur) tetap tampil** lewat proksi `/img?u=…`. Foto profil lama boleh
dipindahkan ke database (hanya avatar dan bukti):

```bash
cd vps
./media-impor.sh --dry-run   # lihat rencana
./media-impor.sh             # unduh → simpan ke media → ganti nilainya dengan /media/<id>
```

Baris warisan hasil commit `4a0412f` yang terlanjur menyimpan **chat/gift/background** di
database dipindahkan **keluar** (bukan diimpor):

```bash
./media-pindah.sh --dry-run   # lihat rencana, tidak mengubah apa pun
./media-pindah.sh --terapkan  # unggah ke Imgur/catbox, ganti rujukan, hapus baris media
```

Skrip ini idempotent, meminta konfirmasi `YA`, dan tidak menghapus baris bila unggahan atau
penggantian rujukan gagal. Statistik (database vs layanan luar) dan pembersihan media yatim:

```bash
./media.sh statistik
./media.sh daftar-yatim
./media.sh bersihkan --dry-run
./media.sh bersihkan                 # avatar/bukti/lain (qris tidak pernah dihapus otomatis)
./media.sh bersihkan --termasuk-bukti  # ikut bukti (sqld harus hidup)
```

**QRIS:** Panel → Premium → Ganti/unggah QRIS menerima teks payload atau berkas gambar.
Gambarnya disimpan ke `media.kind='qris'` lewat `POST /panel/qris`, payload teksnya tetap di
`app_settings.premium_qris` (ditambah `media_id`). Panel tidak lagi bergantung pada berkas gambar
di disk VPS; fallback lama (payload teks saja) tetap didukung.

**Database akan tumbuh lebih lambat.** Perkiraan: avatar terkompresi ±150–300 KB, bukti bayar
±200–800 KB, gambar QRIS ±100–500 KB (satu untuk semua paket). Background dan chat tidak lagi
masuk Postgres. Pantau dengan `./media.sh statistik` atau panel (Database & Backup → Ukuran
tabel Postgres).

**Backup:** tabel `media` ikut di `pg_dump`, jadi `./backup.sh` / backup harian sudah menyertakan
semua gambar. Tidak ada langkah tambahan. Memulihkan backup juga memulihkan medianya.

## 6. Backup dan pulihkan

Backup harian otomatis (cron) disimpan 14 hari di `~/backup`. Backup manual: `./backup.sh` atau
`./panel.sh` → Database & Backup → Backup penuh.

Isi satu backup:

| Berkas | Isi |
|---|---|
| `postgres-<waktu>.dump` | Postgres schema `public`, format custom (untuk dipulihkan) |
| `postgres-sql-<waktu>.sql.gz` | SQL teks **skema + data**, siap dijalankan |
| `postgres-data-<waktu>.sql.gz` | SQL teks **data saja** (untuk database yang sudah punya skema) |
| `postgres-penuh-<waktu>.sql.gz` | `pg_dumpall`: semua database dan role |
| `sqld-<waktu>.jsonl` | Seluruh isi sqld |
| `env-<waktu>.bak` | Salinan `.env` (berisi rahasia, hanya bisa dibaca pemilik) |

Rincian tiap berkas dan perintah pemulihannya: [`vps/BACKUP-README.md`](vps/BACKUP-README.md).

Pulihkan Postgres:

```bash
./pulihkan.sh ~/backup/postgres-YYYYMMDD-HHMM.dump
```

Dump dipulihkan ke database salinan dulu, lalu diganti hanya bila kamu setuju. Database lama
tidak dihapus, hanya diganti nama menjadi `kyora_lama_<waktu>`.

Pulihkan SQL teks: `./pulihkan.sh ~/backup/postgres-sql-YYYYMMDD-HHMM.sql.gz`.
Pulihkan data saja: lihat `vps/BACKUP-README.md` (dijalankan ke database yang sudah punya skema).
Pulihkan sqld: lihat bagian sqld di `vps/BACKUP-README.md`.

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

Untuk menerapkan berkas SQL baru sekaligus (git pull → `sql/` baru → migrasi → restart):
`./panel.sh` → **Database & Backup → Run SQL**, atau `cd vps && ./sql-jalan.sh`.

## 9. Build APK

1. Di GitHub: Settings → Secrets and variables → Actions → Variables → tambah `KYORA_BACKEND_URL`.
2. Pastikan `CLOUD_API_TOKEN` di `app/src/main/kotlin/com/kyora/app/data/Social.kt` sama dengan
   `KYORA_API_TOKEN` di `.env` server.
3. Jalankan workflow `build-apk` (atau push ke branch).

## 10. Catatan migrasi untuk pengguna lama

- Fitur impor dari Supabase/Turso (`./pasang.sh --import`, `--dump`, `turso pindah`,
  `turso db`) sudah dihapus. Database yang sudah berjalan **tidak perlu** diimpor ulang.
- Jalankan `cd vps && ./sql-jalan.sh --dry-run` untuk melihat rencana, lalu `./sql-jalan.sh`.
  Pada database lama, baseline `sql/penuh-basic.sql` dilewati otomatis supaya `public_id`
  pengguna tidak dinomori ulang; migrasi baru tetap diterapkan.
- Backup lama tetap bisa dipulihkan dengan `vps/pulihkan.sh` (format `.dump` atau `.sql.gz`).
- **Media pengguna lama:** foto yang masih menunjuk catbox/imgur tetap tampil lewat proksi.
  Avatar/bukti lama boleh dipindah ke database dengan `cd vps && ./media-impor.sh` (dry-run dulu);
  background/chat/gift tetap di layanan luar. Baris warisan di DB dipindahkan keluar dengan
  `./media-pindah.sh`.

## 11. Pemecahan masalah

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
