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
| Alamat publik VPS | `http://IP_VPS` atau `https://api.domain.com` |
| `KYORA_CATALOG_KEY` | secret lama dari Supabase |
| `DANA_WEBHOOK_SECRET` | **wajib** untuk pembayaran otomatis |
| `FIREBASE_PROJECT_ID`, `FIREBASE_CLIENT_EMAIL`, `FIREBASE_PRIVATE_KEY` | push notification |

Yang **tidak** ditanyakan karena dibuat sendiri: password Postgres, password
authenticator, `JWT_SECRET`, `SERVICE_ROLE_KEY`, `KYORA_CRON_TOKEN`, dan
`KYORA_API_TOKEN` (diambil dari `Social.kt` supaya APK tetap cocok).

## Ringkasnya

```bash
git clone -b server-vps https://github.com/Gxyenn/Kyora.git && cd Kyora/vps && ./pasang.sh
```
`pasang.sh` menanyakan connection string Supabase (Session pooler) lalu menyalin datanya sendiri,
dan menawarkan salin Turso. Setelah selesai, buat variabel repo `KYORA_BACKEND_URL` di GitHub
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

Turso (data sosial lama) dipindahkan setelah backend menyala:

```bash
cd vps && ./turso.sh pindah
```

## 4. Urutan yang dijalankan script

1. Cek OS, arsitektur, RAM, disk, CPU, port 80/443, koneksi ke Docker Hub
2. Pasang Docker + compose plugin bila belum ada, urus izin grup `docker`
3. Siapkan `.env` lewat `siapkan.sh` (tidak menimpa nilai yang sudah ada)
4. Wizard untuk secret yang hanya kamu tahu
5. Pulihkan dump bila diberikan
6. `docker compose up -d --build`
7. Tunggu service sehat, uji `GET /health` dengan `x-kyora-token`
8. Pasang backup harian 03:15 ke crontab (idempoten, tidak dobel)
9. Cetak ringkasan + perintah uji siap salin

## 5. Pilihan lain

```bash
./pasang.sh --domain http://1.2.3.4     # alamat publik tanpa tanya
./pasang.sh --dump ~/b.dump             # pulihkan dari dump
./pasang.sh --yes                       # tanpa tanya (pakai .env yang ada)
./pasang.sh --env-file /path/kyora.env  # berkas env alternatif
./pasang.sh --skip-restore              # jangan sentuh data
./pasang.sh --skip-build                # hanya nyalakan, tanpa build ulang
./pasang.sh --no-cron                   # tanpa backup harian
```

Aman dijalankan berulang: nilai `.env` yang sudah terisi tidak ditimpa, entri crontab
tidak diduplikasi.

## 6. Setelah backend menyala

1. Arahkan webhook DANA ke `https://alamatmu/functions/v1/kyora/webhook/dana` dengan header `x-device-secret: <DANA_WEBHOOK_SECRET>`
2. Ubah `CLOUD_BASE_URL` di `app/src/main/kotlin/com/kyora/app/data/Social.kt`
   menjadi `https://alamatmu/functions/v1/kyora`, lalu build ulang APK
3. Punya domain + HTTPS? `./pasang.sh --domain https://api.domainkamu.com`

## Database: aman, hanya menyalin

- `./migrasi.sh` menerapkan skema dengan urutan benar; database berisi data dicadangkan dulu ke `~/backup`. Otomatis dipanggil `pasang.sh`.
- `./pulihkan.sh <dump>` memulihkan ke database salinan. Database aktif baru diganti setelah kamu setuju; yang lama tetap disimpan sebagai `kyora_lama_<waktu>`.
- Kembali ke database lama: `docker compose stop kyora postgrest cron`, lalu di `psql -d template1` ganti nama `postgres` menjadi nama lain dan `kyora_lama_<waktu>` menjadi `postgres`, lalu `docker compose up -d`.

## 7. Kalau gagal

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
