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

---

## Paket Premium (selaras Wibuku)

Daftar paket di backend (`PREMIUM_PACKAGES`), tabel `public.packages` (migrasi
`20270104_kyora_premium_wibuku.sql`), panel, dan aplikasi memakai durasi & harga yang sama
dengan halaman Premium Wibuku (`https://premium.wibuku.app`):

| Paket | Durasi | Harga |
|---|---|---|
| 1 Bulan | 30 hari | Rp12.000 |
| 3 Bulan | 90 hari | Rp30.000 |
| 6 Bulan | 180 hari | Rp55.000 |
| 12 Bulan | 360 hari | Rp99.000 |
| 60 Bulan | 1800 hari | Rp475.000 |
| 120 Bulan | 3600 hari | Rp900.000 |
| 240 Bulan | 7200 hari | Rp1.700.000 |
| 360 Bulan | 10800 hari | Rp2.600.000 |

## Limit gift & klaim Premium (menu **Limit & Reset**)

Semua jendela limit memakai **satu jam reset** (`reset_jam`, WIB) dan bisa diatur dari Panel
(**Premium & Gift → Limit & Reset**) atau dari `.env`. Angka limit dihitung dalam **hari Premium**,
bukan jumlah kiriman.

| Setelan Panel (`app_settings.gift_limits`) | Env VPS | Bawaan | Arti |
|---|---|---|---|
| `jendela_gift_hari` | `KYORA_GIFT_JENDELA_HARI` | 7 | Panjang hitungan ulang SEMUA limit: gift, giveaway, klaim (1–30 hari). Selaras batas klaim 7 hari Wibuku |
| `pribadi_hari` | `KYORA_GIFT_MAKS_HARI_PRIBADI` | 7 | Maks hari dalam **satu** gift pribadi |
| `gift_maks_hari_chat_global` | `KYORA_GIFT_MAKS_HARI_CHAT_GLOBAL` | 7 | Total hari giveaway per pemberi per jendela di **Chat Global** |
| `gift_maks_hari_komentar` | `KYORA_GIFT_MAKS_HARI_KOMENTAR` | 7 | Total hari giveaway per pemberi per jendela di **Komentar** |
| `klaim_hari` | `KYORA_KLAIM_HARI` | 7 | Maks hari yang boleh **diterima** satu akun per jendela klaim (selaras Wibuku) |
| `premium_maks_hari` | `KYORA_PREMIUM_MAKS_HARI` | 30 | Klaim/gift ditutup bila sisa Premium penerima **≥ N hari**; `0` = nonaktif |
| `reset_jam` | `KYORA_JAM_RESET` | 6 | Jam reset **semua** jendela, 0–23 WIB |

Urutan prioritas: **Panel (`app_settings`) → env `.env` → bawaan kode**. Nilai Panel menang,
jadi mengubah env tidak akan berpengaruh selama kuncinya sudah diisi dari Panel.

Catatan perilaku:

- Sisa jatah yang lebih kecil dari permintaan **dipotong otomatis**, kiriman tetap jalan
  (mis. sisa 1 hari, minta 2 → terkirim 1 hari). Server mengembalikan `days`, `trimmed`,
  `remaining_days`, dan `reset_in_ms`.
- Gift pribadi dibatasi dua lapis: jatah terima PENERIMA (`klaim_hari`, gift + klaim) dan sisa
  Premium maksimum penerima (`premium_maks_hari`). Bila sisa jatah/ruang lebih kecil dari permintaan,
  hari dipotong otomatis dan pemberi hanya membayar hari yang benar-benar terkirim.
- Klaim giveaway hanya mengisi sampai `premium_maks_hari`: sisa 29 hari + klaim 7 hari = jadi 30 hari
  (masuk 1 hari, selebihnya hangus). Aturan yang sama berlaku untuk gift langsung ke satu user.
- Aplikasi membaca `GET /premium/gift/quota?to=<id>&context=<chat_global|komentar|profil>` untuk
  membatasi pilihan hari dan menampilkan sisa jatah + waktu reset.
- Klaim/gift yang ditolak karena batas Premium memakai pesan dalam **hari**:
  `Premium kamu masih X hari, klaim ditutup sampai sisanya di bawah 30 hari.` dan ditampilkan di kartu
  klaim (bukan toast).
- Konteks gift dikirim aplikasi lewat field `context` (`profil`, `chat_global`, `komentar`).
  APK lama tanpa field itu ditebak server: ke user = `profil`, room = `chat_global`, sisanya
  `komentar`.

Membuka menu ini langsung (tanpa lewat menu utama): `./start.sh --limit`

Gift Kyrstal: **Premium & Gift → Gift Kyrstal**, atau `./start.sh --kyrstal` (menu) dan
`./start.sh --kyrstal <ID publik> <jumlah>` (langsung, tetap minta konfirmasi).

Mengubah dari CLI (aman, idempoten — hanya baris kunci itu yang diubah di `.env`):

```bash
./start.sh --jam-reset 6 --jendela-gift 7 \
           --gift-chat-global 7 --gift-komentar 7 \
           --klaim-hari 7 --premium-maks-hari 30
```

Backend dinyalakan ulang otomatis bila server sudah terpasang. Migrasi database:
`backend/migrations/20261221_kyora_limit_gift.sql` (idempoten; nilai lama tidak ditimpa).

### Nilai bawaan ditulis otomatis

Tidak perlu menyebut semua flag. Saat `./start.sh` dijalankan pada server yang sudah terpasang
(dan selesai pemasangan), `start.sh` menulis nilai bawaan ke `vps/.env` **hanya untuk kunci yang
belum ada** — nilai dari Panel atau hasil edit manual tidak pernah ditimpa:

```bash
./start.sh --limit-bawaan    # tulis/lengkapi nilai bawaan sekarang, lalu tampilkan isinya
```

Bawaannya (selaras paket & batas klaim Premium Wibuku): `reset_jam 6`, `jendela_gift_hari 7`,
`gift_maks_hari_chat_global 7`, `gift_maks_hari_komentar 7`, `pribadi_hari 7`,
`klaim_hari 7`, `premium_maks_hari 30`.

## Memperbarui server

```bash
./start.sh --update      # git pull --ff-only, bangun ulang backend, periksa sqld
```

- `vps/.env` tidak di-commit, jadi setelan rahasia tidak tersentuh.
- Bila ada perubahan lokal pada berkas yang juga berubah di GitHub, perubahan itu disimpan ke
  `git stash` lebih dulu (bisa dipulihkan dengan `git stash pop`) supaya pull tidak gagal.
- Setelah update, jalankan sekali `cd vps && ./migrasi.sh` untuk migrasi database baru.

## sqld macet — chat/komentar/gift error 429

Gejala di aplikasi: daftar Chat, Chat Global, komentar, atau gift menampilkan

```
sqld HTTP 429: {"error":"Timed out while opening database connection"}
```

Ini **bukan** masalah data atau kolom yang hilang, melainkan bug write-lock pada sqld 0.24.33
(libsql issue #2286): beberapa penulis bersamaan + checkpoint otomatis bisa meninggalkan kunci
tulis di koneksi yang sudah menutup stream. Sejak itu semua tulis membeku — baca dan `/health`
tetap menjawab 200, jadi Docker tidak menyalakan ulang sendiri — lalu koneksi menumpuk sampai
setiap permintaan dijawab 429. Membangun ulang backend tidak memperbaikinya.

Penanganan (urutan):

```bash
cd vps && sudo docker compose restart sqld     # langsung pulih, data aman
cd .. && ./start.sh --sehat-sqld               # periksa dengan tulis sungguhan
```

Penangkal yang sudah terpasang di repo:

| Lapis | Yang dilakukan |
|---|---|
| `vps/docker-compose.yml` | Tag image **dikunci** `v0.24.33` (bukan `:latest`), `SQLD_CHECKPOINT_INTERVAL_S=60` mengganti checkpoint berbasis frame (pemicu bug) dengan berbasis waktu |
| `backend/server/turso.ts` | Pipeline **tulis diserialkan** (satu penulis pada satu waktu) dan 429/5xx yang jelas belum commit dicoba ulang dengan jeda — aplikasi tidak lagi melihat error mentah |
| `vps/sehat-sqld.sh` | Memeriksa dengan `BEGIN IMMEDIATE` + `ROLLBACK` (bukan `/health`), lalu restart sqld otomatis bila tulis macet; sekaligus `wal_checkpoint(TRUNCATE)` |

Pasang pemeriksa berkala di crontab host (tiap 5 menit), supaya macet berikutnya pulih sendiri:

```bash
( crontab -l 2>/dev/null; echo '*/5 * * * * bash '"$PWD"'/vps/sehat-sqld.sh >/dev/null 2>&1' ) | crontab -
```

Log: `vps/sehat-sqld.log` (tidak di-commit).

## Perubahan tidak muncul setelah `git pull`

Jalankan:

```bash
./start.sh --versi
```

Yang dilaporkan: commit yang sedang dipakai, branch, dan **berkas yang masih diubah lokal**.
Berkas lokal selalu menutupi versi repo, jadi perbaikan dari `git pull` bisa tidak terlihat
meskipun pull-nya berhasil. Simpan perubahan lokal dulu, lalu ambil versi repo:

```bash
git stash push -m cadangan     # perubahan lokal disimpan
git pull                       # ambil versi repo
```

Tidak perlu restart untuk perubahan `panel.sh`/`start.sh` — keduanya dibaca setiap dijalankan.
