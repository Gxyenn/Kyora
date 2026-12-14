# PANDUAN — memasang backend Kyora di VPS

Installer satu perintah untuk branch `server-vps`. Kamu clone sendiri, jalankan sendiri;
tidak ada token atau kredensial yang ikut di dalam berkas ini.

---

## 1. Taruh berkasnya

`pasang.sh` harus berada **di dalam folder `vps/`** repo, sejajar dengan
`docker-compose.yml`, `siapkan.sh`, `pulihkan.sh`, `backup.sh`, dan `.env.example`.
Script menolak jalan kalau `docker-compose.yml` tidak ada di sebelahnya.

```bash
git clone https://github.com/Gxyenn/Kyora.git
cd Kyora
git checkout server-vps

# salin pasang.sh hasil unduhan ke sini
cp /path/ke/pasang.sh vps/pasang.sh

chmod +x vps/pasang.sh
```

## 2. Jalankan

```bash
cd vps
./pasang.sh
```

Yang ditanyakan (sisanya otomatis):

| Ditanya | Keterangan |
|---|---|
| Database: **Baru** atau **Import** | Baru = Postgres & Turso mulai kosong (0 data). Import = langkah 1 Supabase, langkah 2 Turso (mau / lewati). Pilihan **tersimpan** di `.pasang-pilihan` |
| Connection string Supabase | hanya mode Import (Session pooler) |
| Turso: lewati / Turso lama / **berkas .db** | hanya mode Import. 1 = lewati (Turso baru, 0 data) · 2 = Turso lama (alamat + token) · 3 = berkas `.db` hasil *Export Database → Download SQLite File* di dasbor Turso |
| `KYORA_CATALOG_KEY` | secret lama dari Supabase |
| `DANA_WEBHOOK_SECRET` | **wajib** untuk pembayaran otomatis |
| `FIREBASE_PROJECT_ID`, `FIREBASE_CLIENT_EMAIL`, `FIREBASE_PRIVATE_KEY` | push notification |

**Alamat backend tidak ditanya di awal.** Backend menyala dulu dengan IP VPS (`http://IP`, terdeteksi otomatis).
Setelah `/health` menjawab 200, baru ditanya alamat final `http://` atau `https://` (Enter = tetap pakai IP).
Bila memilih domain HTTPS dan ternyata gagal (DNS/port belum siap), alamat dikembalikan ke yang lama otomatis.

Yang **tidak** ditanyakan karena dibuat sendiri: password Postgres, password
authenticator, `JWT_SECRET`, `SERVICE_ROLE_KEY`, `KYORA_CRON_TOKEN`, dan
`KYORA_API_TOKEN` (diambil dari `Social.kt` supaya APK tetap cocok).

## Ringkasnya

```bash
git clone -b server-vps https://github.com/Gxyenn/Kyora.git && cd Kyora/vps && ./pasang.sh
```
`pasang.sh` menanyakan pilihan database (Baru / Import). Mode Import: connection string Supabase
(Session pooler) disalin otomatis, lalu Turso ditawarkan (mau / lewati). Setelah selesai, buat variabel repo `KYORA_BACKEND_URL` di GitHub
(alamatnya dicetak installer) lalu jalankan workflow **Build App** di branch `server-vps`.
Secret lama Supabase (Firebase, katalog, DANA) tidak bisa disalin otomatis: isi saat ditanya.

## 3. Kalau punya data lama

```bash
# cadangkan dulu dari Supabase (baca-saja, tidak mengubah apa pun di sana)
mkdir -p ~/backup
docker run --rm postgres:17-alpine \
  pg_dump "<connection string session pooler>" \
  --schema=public --no-owner --no-privileges -Fc > ~/backup/supabase_public.dump

# pasang sekaligus memulihkan
cd vps && ./pasang.sh --dump ~/backup/supabase_public.dump
```

Tanpa `--dump`, script tetap jalan tapi memberi peringatan tegas bahwa database kosong,
dan menanyakan konfirmasi sebelum lanjut.

Turso (data sosial lama) ikut ditawarkan di langkah 2 mode Import. Impor dilakukan **sebelum**
backend pertama menyala. Mau menyusul belakangan:

> **10 tabel yang ada di dua sisi** (`global_messages`, `inbox`, `history`, `episode_comments`,
> `global_reads`, `bookmarks`, `comment_likes`, `global_poll_votes`, `premium_requests`,
> `premium_checkouts`) memakai data **Turso**, bukan Supabase — isi Turso lebih baru. Karena itu
> `pulihkan.sh` (dipanggil `pasang.sh` mode import) memulihkan skema tabelnya tetapi **membuang
> datanya** dari dump Supabase (`pg_restore --exclude-table-data`). Impor Turso memakai
> `INSERT OR IGNORE`, jadi kalau data basi Supabase masuk lebih dulu, baris yang sudah dihapus
> akan hidup lagi. Kalau salah satu tabel itu masih berisi baris, pemulihan dibatalkan.

```bash
cd vps && ./pasang.sh turso pindah      # (dulu ./turso.sh pindah)
./pasang.sh turso cadangan              # cadangan sqld ke vps/backup/
```

### Turso dari berkas `.db` (tanpa alamat + token)

Cocok bila akun Turso lama diblokir (kuota habis) tapi kamu masih bisa menekan
**Export Database → Download SQLite File** di dasbor. Unggah berkasnya ke VPS, lalu:

```bash
scp kyora.db USER@IP_VPS:~/kyora.db          # dari laptop/HP (Termux)
cd vps && ./pasang.sh turso db ~/kyora.db    # setelah ./pasang.sh pertama selesai
# atau sekaligus saat memasang:
./pasang.sh --turso-db ~/kyora.db
```

Yang dilakukan: berkas diperiksa (header SQLite + `integrity_check`), dibuka **read-only**
(berkas asli tidak diubah), diubah ke `vps/backup/turso-berkas-*.jsonl`, isi sqld sekarang
dicadangkan dulu ke `vps/backup/sqld-sebelum-berkas-*.jsonl`, lalu dimasukkan ke sqld.
Impor memakai `INSERT OR IGNORE`: baris yang sudah ada di sqld **tidak ditimpa**. Karena itu
paling bersih dilakukan **sebelum backend pertama menyala** (opsi `--turso-db` / menu 3).
Kalau backend sudah jalan dan sqld sempat terisi, jalankan `docker compose restart kyora` setelahnya.

## 4. Urutan yang dijalankan script

1. Cek OS, arsitektur, RAM, disk, CPU, port 80/443, koneksi ke Docker Hub
2. Pasang Docker + compose plugin bila belum ada, urus izin grup `docker`
3. Pilih database: Baru atau Import (tersimpan di `.pasang-pilihan`)
4. Siapkan `.env` lewat `siapkan.sh` dengan alamat sementara = IP VPS (tidak menimpa nilai yang sudah ada)
5. Wizard untuk secret yang hanya kamu tahu
6. Mode Import: langkah 1/2 Supabase, langkah 2/2 Turso (mau / lewati)
7. Nyalakan db, terapkan skema, nyalakan sqld + PostgREST, **salin Turso** (bila dipilih), baru build & nyalakan backend
8. Tunggu service sehat, uji `GET /health` dengan `x-kyora-token`
9. **Baru sekarang** tanya alamat final http/https (Enter = tetap IP); diuji dan di-rollback bila gagal
10. Pasang backup harian 03:15 ke crontab (idempoten, tidak dobel)
11. Cetak ringkasan + perintah uji siap salin

## 5. Panel (`panel.sh`)

```bash
cd vps && ./panel.sh            # atau: ./pasang.sh panel
```

Menu pilihan: panah ↑/↓ atau angka, Enter untuk membuka, `q` kembali.

| Menu | Isi |
|---|---|
| Cari pengguna | gift Premium, cabut Premium, kirim Kyrstal, blokir/buka, jadikan/cabut admin |
| Premium & Gift | gift satu / semua pengguna, giveaway Chat Global, pelanggan, transaksi, QRIS |
| Blokir akun | cari lalu blokir, daftar blokir |
| Admin | tambah, cabut, setujui permintaan |
| Aplikasi | mode perawatan, popup, notifikasi ke semua, tautan donasi, masukan |
| Server & Domain | ganti domain/IP, cek DNS, restart, log, backup, impor `.db`, email pemilik/admin, `.env`, perbarui backend |
| Dashboard real-time | CPU/RAM/disk, service, `/health`, database, log error |

Saat pertama dibuka, panel membuat `KYORA_PANEL_TOKEN` dan membangun ulang backend sekali.
Akun pemilik harus sudah pernah login di aplikasi.

**Ganti IP ⇄ domain** (`a`): pilih IP / domain / ketik sendiri. Untuk domain, panel mengecek A record
dulu, menerapkan ke `.env`, menyalakan ulang `kyora` + `caddy`, lalu menguji `/health`. Kalau
alamat baru tidak menjawab, otomatis **dikembalikan** ke alamat lama. Tanpa dashboard:

```bash
./panel.sh --alamat api.domainmu.com   # ganti ke domain (HTTPS otomatis)
./panel.sh --alamat ip                 # kembali ke IP VPS (http)
./panel.sh --sekali                    # satu potret status (aman untuk ssh/cron/log)
```

Setelah alamat berubah, perbarui juga `KYORA_BACKEND_URL` di GitHub Variables (lalu build ulang APK)
dan alamat webhook DANA. Panel mengingatkan langkah ini.

## 6. Pilihan lain

```bash
./pasang.sh --baru                      # database baru, 0 data (Postgres + Turso)
./pasang.sh --import                    # import: Supabase, lalu Turso
./pasang.sh --turso-lewati              # (import) Turso dibuat baru, 0 data
./pasang.sh --ulang-pilihan             # tanya ulang pilihan database tersimpan
./pasang.sh --domain https://api.x.com  # alamat final tanpa tanya (diterapkan setelah backend jalan)
./pasang.sh --dump ~/b.dump             # pulihkan dari dump (otomatis mode import)
./pasang.sh --turso-db ~/kyora.db      # isi Turso dari berkas .db (Export Database dasbor Turso)
./pasang.sh panel                       # dashboard real-time (= ./panel.sh)
./pasang.sh turso pindah|db|cadangan    # alat Turso (gabungan turso.sh); `db BERKAS` = masukkan .db
./pasang.sh --yes                       # tanpa tanya (pakai .env yang ada)
./pasang.sh --env-file /path/kyora.env  # berkas env alternatif
./pasang.sh --skip-restore              # jangan sentuh data
./pasang.sh --skip-build                # hanya nyalakan, tanpa build ulang
./pasang.sh --no-cron                   # tanpa backup harian
```

Aman dijalankan berulang: nilai `.env` yang sudah terisi tidak ditimpa, entri crontab
tidak diduplikasi.

## 7. Setelah backend menyala

1. Arahkan webhook DANA ke `https://alamatmu/functions/v1/kyora/webhook/dana` dengan header `x-device-secret: <DANA_WEBHOOK_SECRET>`
2. Ubah `CLOUD_BASE_URL` di `app/src/main/kotlin/com/kyora/app/data/Social.kt`
   menjadi `https://alamatmu/functions/v1/kyora`, lalu build ulang APK
3. Belum ganti alamat? `./pasang.sh --domain https://api.domainkamu.com` (backend tidak dibangun ulang dari nol)

## Database: aman, hanya menyalin

- `./migrasi.sh` menerapkan skema dengan urutan benar; database berisi data dicadangkan dulu ke `~/backup`. Otomatis dipanggil `pasang.sh`.
- `./pulihkan.sh <dump>` memulihkan ke database salinan. Database aktif baru diganti setelah kamu setuju; yang lama tetap disimpan sebagai `kyora_lama_<waktu>`.
- Kembali ke database lama: `docker compose stop kyora postgrest cron`, lalu di `psql -d template1` ganti nama `postgres` menjadi nama lain dan `kyora_lama_<waktu>` menjadi `postgres`, lalu `docker compose up -d`.

## 8. Kalau gagal

Script berhenti dengan pesan spesifik dan **tidak menghapus apa pun**. Yang paling sering:

| Pesan | Tindakan |
|---|---|
| `docker-compose.yml tidak ditemukan` | jalankan dari dalam folder `vps/`, bukan folder repo |
| `Port 80 sudah dipakai proses lain` | hentikan nginx/apache dulu |
| `siapkan.sh gagal` | token API tidak ditemukan di `Social.kt`; isi `KYORA_API_TOKEN` manual di `.env` |
| `Service 'db' tidak sehat` | lihat 40 baris log yang dicetak script |
| `Backend belum menjawab` | biasanya secret Firebase belum lengkap; cek `docker compose logs kyora` |

Diagnosa manual:

```bash
cd vps
docker compose ps
docker compose logs --tail=100 kyora
docker compose exec db psql -U postgres -c '\dt'
```

---

## Yang belum teruji

Semua pengecekan di atas diuji di sandbox tanpa Docker dan tanpa VPS asli, jadi yang
**sudah** terverifikasi hanya: sintaks bash, tidak ada warning `shellcheck` level
warning, `--help`, penolakan flag asing, penolakan saat `docker-compose.yml` tidak ada,
wizard + `.env` (tidak menimpa nilai lama), validasi dump (tidak ada / kosong), dan
peringatan database kosong.

Yang **belum** teruji dan harus kamu lihat sendiri saat menjalankan: pemasangan Docker
di distro kamu, `docker compose up --build`, kesehatan tiap container, endpoint
`/health`, dan pemulihan dump sungguhan. Kalau ada yang gagal, kirimkan keluarannya ke
sini — perbaikannya cepat karena pesan errornya sudah spesifik.
