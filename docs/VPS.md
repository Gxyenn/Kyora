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

## Clan (aplikasi + panel VPS)

Menu **Clan** di `panel.sh` menyediakan statistik keseluruhan, daftar & pencarian clan,
detail clan & anggota, riwayat transaksi kas, riwayat aktivitas, moderasi (suspend/aktifkan),
suspend & hapus dengan alasan, pengaturan ekonomi & gacha, katalog item & statistik gacha
(`GET /panel/clan/gacha`), dan audit log administrator.
Semua aksi admin memakai endpoint `/panel/clan/*` yang dilindungi `x-kyora-panel` dan dicatat
di tabel `clan_admin_audit`.

Aturan inti clan (dicek di backend/SQL): 5 role (Leader/Vice/Admiral/Officer/Member), buat clan
Level 20 + 1.000 Kyrstal, cooldown keluar/dikeluarkan 24 jam, syarat level minimal clan berlaku
untuk join/request/approve/undangan, donasi 1 Kyrstal = 10 XP clan, level maks 50, bonus naik
level 50 × level baru, batas donasi harian 100 + grade × 50, grade maks 30 (50 × grade²),
klaim harian maks 1×, gacha 1× = 100 / 10× = 900 dengan pity L 50 & M 100 dari kas clan.

Migrasi baru: `backend/migrations/20270108_kyora_clan_revisi.sql` dan
`backend/migrations/20270109_kyora_clan_gacha_katalog.sql` (idempoten, terdaftar di
`vps/migrasi.sh` dan `sql/penuh-basic.sql`).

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

## Paket Premium

Daftar paket di backend (`PREMIUM_PACKAGES`), tabel `public.packages` (migrasi
`20270107_kyora_paket_harga_baru.sql`), panel, dan aplikasi memakai harga yang sama:

| Paket | Durasi | Harga | Bonus Kyrstal |
|---|---|---|---|
| 1 Minggu | 7 hari | Rp5.000 | 500 |
| 1 Bulan | 30 hari | Rp10.000 | 1.000 |
| 2 Bulan | 60 hari | Rp16.000 | 3.500 |
| 4 Bulan | 120 hari | Rp30.000 | 6.500 |
| 6 Bulan | 180 hari | Rp45.000 | 10.000 |
| 1 Tahun | 365 hari | Rp65.000 | 20.000 |

Giveaway: 1 hari Premium = 3 level untuk pemberi (3.000 XP, 120 Kyrstal) tiap ada yang klaim.

Hadiah level diatur di `./panel.sh` → Premium & Gift → **Hadiah naik level** (hanya dua angka): Kyrstal per level (bawaan 40, sama untuk tonton dan gift) dan level pemberi per 1 hari Premium (bawaan 3).

## Limit gift & klaim Premium (menu **Limit & Reset**)

Pengiriman gift **tidak berkuota**:

- **Gift pribadi**: bebas hari dan jumlah kirim (dibatasi saldo Premium pemberi), tanpa bonus
  LV/Kyrstal. Potongan 0,5 hari tiap 1 hari tetap berlaku.
- **Giveaway Chat Global & Komentar**: maks 30 hari per orang, bebas jumlah kirim.

Yang bisa diatur dari Panel (**Premium & Gift → Limit & Reset**) atau `.env` hanya batas **klaim**:

| Setelan Panel (`app_settings.gift_limits`) | Env VPS | Bawaan | Arti |
|---|---|---|---|
| `jendela_gift_hari` | `KYORA_GIFT_JENDELA_HARI` | 7 | Panjang jendela klaim (1–30 hari) |
| `klaim_hari` | `KYORA_KLAIM_HARI` | 30 | Maks hari yang boleh **diklaim** satu akun per jendela. Gift pribadi tidak dihitung |
| `premium_maks_hari` | `KYORA_PREMIUM_MAKS_HARI` | 30 | Klaim ditutup bila sisa Premium pengklaim **≥ N hari**; `0` = nonaktif |
| `reset_jam` | `KYORA_JAM_RESET` | 6 | Jam reset jendela klaim, 0–23 WIB |

Urutan prioritas: **Panel (`app_settings`) → env `.env` → bawaan kode**. Nilai Panel menang,
jadi mengubah env tidak akan berpengaruh selama kuncinya sudah diisi dari Panel.

Catatan perilaku:

- Klaim giveaway hanya mengisi sampai `premium_maks_hari`: sisa 29 hari + klaim 7 hari = jadi 30 hari
  (masuk 1 hari, selebihnya hangus).
- Klaim yang ditolak karena batas Premium memakai pesan dalam **hari**:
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
           --klaim-hari 30 --premium-maks-hari 30
```

Backend dinyalakan ulang otomatis bila server sudah terpasang. Migrasi database:
`backend/migrations/20270106_kyora_gift_tanpa_limit.sql` (idempoten; `klaim_hari` diset 30).

### Nilai bawaan ditulis otomatis

Tidak perlu menyebut semua flag. Saat `./start.sh` dijalankan pada server yang sudah terpasang
(dan selesai pemasangan), `start.sh` menulis nilai bawaan ke `vps/.env` **hanya untuk kunci yang
belum ada** — nilai dari Panel atau hasil edit manual tidak pernah ditimpa:

```bash
./start.sh --limit-bawaan    # tulis/lengkapi nilai bawaan sekarang, lalu tampilkan isinya
```

Bawaannya: `reset_jam 6`, `jendela_gift_hari 7`, `klaim_hari 30`, `premium_maks_hari 30`.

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
