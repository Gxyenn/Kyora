# Backup Kyora — isi berkas & cara pulihkan

Backup dibuat oleh `vps/backup.sh` (dijadwalkan tiap hari pukul 03:15) dan disimpan
14 hari terakhir di `~/backup`. Backup manual: `./backup.sh` atau
panel → **Database & Backup → Backup penuh sekarang**.

Semua perintah di bawah dijalankan dari folder `vps/`.

## Pindah server (satu ZIP)

Tiap backup juga membuat **satu** berkas `kyora-backup-<waktu>.zip` berisi Postgres (termasuk
tabel `media`), sqld (chat, komentar, transaksi, gift), dan salinan `.env`. Semuanya data
self-host sendiri — tidak ada lagi ketergantungan ke Supabase atau Turso.

Di server baru:

```bash
git clone https://github.com/Gxyenn/Kyora.git && cd Kyora/vps
./pasang.sh                       # pasang Docker + layanan (database masih kosong)
scp laptop:kyora-backup-YYYYMMDD-HHMM.zip ~/backup/
./pulihkan.sh ~/backup/kyora-backup-YYYYMMDD-HHMM.zip
```

`pulihkan.sh` membuka ZIP, memulihkan Postgres ke database salinan lalu menggantinya (yang
lama tetap tersimpan), mengimpor sqld, dan menyalakan ulang layanan. `.env` dari server lama
**tidak menimpa** `.env` baru; ia disimpan sebagai `vps/.env.dari-backup`. Kalau ingin token
dan JWT lama tetap berlaku (login pengguna tidak terputus), salin nilai `JWT_SECRET`,
`SERVICE_ROLE_KEY`, dan kunci lain dari sana ke `.env`, lalu `docker compose up -d`.
Lewat panel: **Database & Backup → Pulihkan dari backup (ZIP / dump)**.

## Berkas yang dibuat

| Berkas | Isi | Cara pulihkan |
|---|---|---|
| `postgres-<waktu>.dump` | Postgres schema `public`, format custom `pg_dump -Fc`. | `./pulihkan.sh ~/backup/postgres-<waktu>.dump` |
| `postgres-sql-<waktu>.sql.gz` | SQL teks **skema + data** (siap-jalan). | `./pulihkan.sh ~/backup/postgres-sql-<waktu>.sql.gz` |
| `postgres-data-<waktu>.sql.gz` | SQL teks **data saja** (tanpa skema). | Isi ke database yang sudah punya skema: `gunzip -c ... \| docker compose exec -T db psql -U postgres -d postgres -v ON_ERROR_STOP=1` |
| `postgres-penuh-<waktu>.sql.gz` | `pg_dumpall`: semua database + peran/role. | `gunzip -c ... \| docker compose exec -T db psql -U postgres -d postgres` (hati-hati: menimpa peran) |
| `sqld-<waktu>.jsonl` | Seluruh isi sqld (chat, komentar, transaksi Premium, gift). | Lihat bagian sqld di bawah. |
| `kyora-backup-<waktu>.zip` | Gabungan: dump Postgres + SQL teks + sqld + `.env` + `MANIFEST.txt`. | `./pulihkan.sh ~/backup/kyora-backup-<waktu>.zip` |
| `env-<waktu>.bak` | Salinan `.env` (rahasia, mode 600). | Salin kembali ke `vps/.env`, lalu `docker compose up -d kyora`. |

Tabel `public.media` (foto profil, bukti bayar Premium, gambar QRIS) berisi biner gambar dan
**ikut** di semua dump Postgres di atas — tidak ada langkah backup terpisah untuk media.
Background profil, chat, gift, dan stiker **tidak** ada di tabel ini: semuanya URL layanan luar
(Imgur/catbox), jadi isinya tidak ikut dump. Kalau URL layanan luar hilang, gambarnya tidak bisa
dipulihkan dari backup Postgres.

`postgres-*.dump` dan `postgres-sql-*.sql.gz` adalah pilihan utama untuk memulihkan seluruh
database. `postgres-data-*.sql.gz` berguna bila ingin memindahkan data ke database baru yang
sudah dibuatkan skema.

## Pulihkan Postgres (aman)

```bash
cd vps
./pulihkan.sh ~/backup/postgres-YYYYMMDD-HHMM.dump
```

Skrip memulihkan ke database **salinan** (`kyora_coba_<waktu>`), menjalankan migrasi, lalu
menanyakan apakah hasilnya dijadikan database aktif. Database lama tidak dihapus; namanya
diubah menjadi `kyora_lama_<waktu>` sehingga bisa dikembalikan.

Untuk SQL teks:

```bash
./pulihkan.sh ~/backup/postgres-sql-YYYYMMDD-HHMM.sql.gz
```

## Pulihkan data saja

Jalankan ke database yang **sudah ada skemanya** (mis. setelah `sql/penuh-basic.sql`):

```bash
gunzip -c ~/backup/postgres-data-YYYYMMDD-HHMM.sql.gz \
  | docker compose exec -T db psql -U postgres -d postgres -X -v ON_ERROR_STOP=1
```

Berkas ini dibuat dengan `--disable-triggers`, jadi foreign key tidak menghalangi urutan
pemulihan. Tetap buat backup sebelum menimpanya.

## Pulihkan sqld

`sqld-*.jsonl` berisi skema dan baris sqld. Pemulihan otomatis dari Turso/berkas `.db` sudah
dihapus dari repo; yang tersisa hanya alat ekspor/impor JSONL (`vps/turso-alat.ts`).
Cara aman: hentikan backend, kosongkan sqld, lalu impor berkas JSONL dengan alat itu.

```bash
docker compose stop kyora
docker run --rm --network kyora_default --user "$(id -u):$(id -g)" \
  -e DENO_DIR=/tmp/deno -e DB_URL=http://sqld:8080 -e DB_TOKEN=lokal \
  -v "$PWD/turso-alat.ts:/w/turso-alat.ts:ro" -v "$HOME/backup:/backup" \
  denoland/deno:2.1.4 run --allow-net --allow-env --allow-read --allow-write \
  /w/turso-alat.ts impor /backup/sqld-YYYYMMDD-HHMM.jsonl
docker compose start kyora
```

Berkas JSONL dari backup Kyora sendiri aman diimpor karena dibuat oleh alat yang sama.
Jangan mengimpor dump dari database lain.

## Retensi

Berkas yang lebih tua dari 14 hari dihapus otomatis (`find ... -mtime +14`). Simpan salinan
`~/backup` di tempat lain (mis. `scp` ke laptop) — backup yang hanya ada di VPS ikut hilang
bila VPS hilang.
