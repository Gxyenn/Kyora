# Kyora · Panduan Pemasangan (Google Sign-In + Supabase)

Dokumen ini mengisi semua nilai yang **harus kamu buat sendiri** (tidak bisa saya buatkan karena
butuh akunmu): OAuth Client ID Google, cluster Supabase, alamat backend, dan signature
(keystore/SHA-1). Semuanya langkah demi langkah, lengkap dengan **nama berkas** tempat nilainya
ditempel.

Setelah ketiga bagian selesai, aplikasi akan: menampilkan splash → syarat & ketentuan → **login
Google** → masuk ke aplikasi, dengan bookmark, riwayat, dan komentar tersimpan di Supabase.

---

## Keadaan sekarang: aplikasi tetap jalan tanpa backend

Katalog anime **wajib lewat backend** (Edge Function `kyora`). API katalog VelyDocs sekarang
**privat**: setiap permintaan harus memakai API key, dan kunci itu tidak boleh tertanam di APK.

Jadi backend (Edge Function di Supabase) diperlukan untuk **katalog**, **komentar**, dan
**sinkronisasi akun** (bookmark & riwayat antar perangkat). `AccountConfig.CLOUD_BASE_URL` sudah
terisi, dan fungsi `kyora` sudah di-deploy — jadi aplikasi siap dipakai setelah APK di-build ulang.

> Alur katalog: APK → `.../functions/v1/kyora/anime/...` (header `x-kyora-token`) → Edge Function
> menambahkan header `X-API-Key: KYORA_CATALOG_KEY` → VelyDocs. Kunci hanya ada di secret server,
> tidak pernah di APK/repo. Parameter `source` **tidak** dikirim lagi karena kini membuat 404.

---

## Status saat ini (sudah dikerjakan)

| Bagian | Keadaan |
|---|---|
| Database | ✅ **Supabase** `exroacinloirouierqkj` (PostgreSQL 17.6, region `ap-southeast-1`). Tabel `users`, `bookmarks`, `history`, `episode_comments` sudah ada di schema `public` |
| Skema SQL | ✅ Sudah dijalankan lewat `backend/scripts/migrate.mjs`. Aman dijalankan ulang |
| Keamanan tabel | ✅ RLS aktif di keempat tabel, tanpa policy, dan hak `anon`/`authenticated` dicabut — REST Supabase tidak bisa menyentuhnya |
| Jalur koneksi | ✅ Memakai connection **pooler** IPv4 `aws-0-ap-southeast-1.pooler.supabase.com` (koneksi langsung `db.<ref>.supabase.co` IPv6-only dan gagal dari hosting) |
| Proksi katalog | ✅ Endpoint `/anime/*` sudah diuji: daftar, detail, dan episode (termasuk `stream_headers`) jalan; klien tidak bisa menimpa nama sumber |
| Backend (dua bentuk, endpoint sama) | ✅ **Edge Function** `supabase/functions/kyora/index.ts` diuji terhadap Supabase sungguhan · ✅ versi Node `backend/` juga diuji |
| Edge Function sudah di-deploy? | ✅ **Sudah** — versi 4, `verify_jwt` mati, dan kodenya sama dengan repo |
| Autentikasi identitas | ✅ **ID token Google diverifikasi** ke Google (`aud`, `exp`, `iss`, `email_verified`). `sub`/`email` diambil dari token, bukan dari isi permintaan |
| Token bersama APK↔backend | ✅ `KYORA_API_TOKEN` diisi di Supabase Secrets, dan nilai yang sama ada di `AccountConfig.CLOUD_API_TOKEN` |
| Uji backend terbaru | ✅ **22/22 lolos** (12 fungsional + 10 keamanan) lewat `tools/backend-smoke-test.sh` |
| Google Web Client ID | ✅ Sudah ditempel di `data/Social.kt` |
| SHA-1 rilis | ✅ Sudah dicatat di `data/Social.kt` (`AccountConfig.RELEASE_SHA1`) |
| Keystore rilis | ✅ Terpasang dan **terverifikasi** (SHA-1 & SHA-256 cocok, kunci RSA valid) |
| Build rilis bertanda tangan di CI | ✅ Workflow `release-apk.yml` — APK terbukti bersertifikat `5F:AE:20:...:50:07` |
| Kredensial CI | ✅ GitHub Secrets sudah diisi: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` |
| **Deploy backend** | ⬜ **Belum** — langkah yang butuh akunmu (Langkah 3) |
| OAuth client Android (`com.kyora.app`) | ✅ Kamu sudah menambahkannya di Google Cloud Console |
| Info sensitif di antarmuka | ✅ Nama database, penyedia katalog, dan nama layanan backend sudah dihapus dari semua teks yang dilihat pengguna |

Jadi tinggal **satu langkah**: deploy backend (Langkah 3), lalu isi `CLOUD_BASE_URL` di
`data/Social.kt`.

### Sertifikat yang perlu didaftarkan

Hanya **satu** SHA-1 yang perlu kamu daftarkan di Google Cloud Console, karena APK rilis **dan**
APK debug dari CI sama-sama ditandatangani dengan keystore rilis:

```
SHA-1   : 5F:AE:20:C7:0E:72:DD:51:C9:F2:C1:84:36:79:83:59:8C:4C:50:07
SHA-256 : E6:47:85:CD:64:1F:0D:5C:4A:44:88:F0:EE:CD:E2:0E:1D:B4:49:B5:45:7D:63:70:AA:80:3F:7D:D5:20:08:BD
```

> APK debug lama yang pernah terpasang dari CI sebelumnya memakai `debug.keystore` runner, jadi
> tanda tangannya berbeda — **uninstall dulu** sebelum memasang APK dari workflow yang baru.

### Membuat APK rilis

Dua cara:

1. **Manual** — tab Actions → **Build Release APK** → **Run workflow**.
2. **Otomatis** — push tag versi, mis. `git tag v1.0 && git push origin v1.0`.

Hasilnya ada di artifact `kyora-release`. Workflow ini juga memverifikasi tanda tangan dengan
`apksigner` dan **menggagalkan build** kalau APK ternyata tidak bertanda tangan valid.

> Tanpa mengisi apa pun, aplikasi tetap bisa di-build dan dibuka: login akan menampilkan pesan
> "GOOGLE_WEB_CLIENT_ID belum diisi", dan komentar menampilkan "Backend belum dikonfigurasi".
> Bookmark & riwayat tetap berfungsi (disimpan lokal di perangkat).

---

## Ringkasan nilai yang harus diisi

| Nilai | Berkasi & konstanta | Dari mana |
|---|---|---|
| Web Client ID | `app/src/main/kotlin/com/kyora/app/data/Social.kt` → `AccountConfig.GOOGLE_WEB_CLIENT_ID` | Langkah 1 |
| Alamat backend | `.../data/Social.kt` → `AccountConfig.CLOUD_BASE_URL` (`https://<ref>.supabase.co/functions/v1/kyora`) | Langkah 3 |
| Token backend | `.../data/Social.kt` → `AccountConfig.CLOUD_API_TOKEN` | Langkah 2 |
| Email admin | `.../data/Social.kt` → `AccountConfig.ADMIN_EMAILS` (sudah terisi `gxyenndev@gmail.com`) | — |
| Keystore + password | `app/build.gradle.kts` (blok `signingConfigs`) | Langkah 4 |

---

## Langkah 1 — Login Google (Google Account Picker)

Aplikasi memakai **Credential Manager API** dengan `GetGoogleIdOption` — inilah "Google Account
Picker" yang kamu minta: sheet akun asli milik sistem Android.

### 1.1 Buat project & OAuth consent screen

1. Buka <https://console.cloud.google.com/> → **Select a project** → **New Project**.
   Beri nama misalnya `Kyora`, klik **Create**.
2. Menu **APIs & Services → OAuth consent screen**.
   - **User type**: *External* → **Create**.
   - **App name**: `Kyora`, **User support email**: emailmu, **Developer contact**: emailmu.
   - **Save and continue**.
   - **Scopes**: cukup `.../auth/userinfo.email`, `.../auth/userinfo.profile`, `openid`
     (biasanya sudah ditambahkan otomatis). **Save and continue**.
   - **Test users**: tambahkan akun Google yang akan kamu pakai untuk tes
     (mis. `gxyenndev@gmail.com`). **Save**.
   - Kalau aplikasi belum dipublikasikan, hanya test user yang bisa login. Untuk publik:
     **Publish app**.

### 1.2 Ambil SHA-1 aplikasi (signature)

Google perlu tahu "tanda tangan" aplikasi-mu. Caranya di **Langkah 4** (bagian keystore).
Sementara ini, ambil SHA-1 debug dulu:

```bash
# macOS / Linux
keytool -list -v -keystore ~/.android/debug.keystore \
  -alias androiddebugkey -storepass android -keypass android
```

Atau dari dalam project (paling akurat, sekaligus untuk release):

```bash
./gradlew signingReport
```

Cari baris `SHA1:` (dan `SHA-256:`). Salin nilainya.

### 1.3 Buat **Android** OAuth Client

**APIs & Services → Credentials → Create credentials → OAuth client ID**

- **Application type**: `Android`
- **Package name**: `com.kyora.app` (harus persis — ini `applicationId` di `app/build.gradle.kts`)
- **SHA-1 certificate fingerprint**: tempel dari Langkah 1.2
- **Create**

> Kalau nanti kamu ganti keystore (release), ulangi langkah ini dengan SHA-1 release —
> atau tambahkan sebagai client ID Android kedua. Satu client per (package + SHA-1).

### 1.4 Buat **Web** OAuth Client

**Create credentials → OAuth client ID**

- **Application type**: `Web application`
- **Name**: `Kyora Android`
- **Authorized redirect URIs**: tidak perlu diisi untuk alur ini.
- **Create**

Salin **Client ID** yang muncul (bentuknya `1234567890-abc....apps.googleusercontent.com`).

### 1.5 Tempel ke aplikasi

Buka `app/src/main/kotlin/com/kyora/app/data/Social.kt`, cari:

```kotlin
const val GOOGLE_WEB_CLIENT_ID: String = ""
```

Isi dengan Client ID **Web** dari Langkah 1.4:

```kotlin
const val GOOGLE_WEB_CLIENT_ID: String = "1234567890-abc....apps.googleusercontent.com"
```

> Yang dipakai di kode adalah Client ID **Web** (karena `setServerClientId` menerima audiens
> token). Client ID **Android** tetap wajib dibuat supaya Google Play Services mengizinkan
> aplikasi meminta token.

---

## Langkah 2 — Database Supabase

### 2.1 Kondisi sekarang

Proyek Supabase `exroacinloirouierqkj` **sudah dipakai dan tabelnya sudah dibuat**:
`public.users`, `public.bookmarks`, `public.history`, `public.episode_comments`.
Jalankan ulang kapan pun dengan:

```bash
cd backend
node scripts/migrate.mjs   # membaca DATABASE_URL dari backend/.env
```

Atau lewat **SQL Editor** di dashboard Supabase: tempel seluruh isi
[`backend/schema.sql`](../backend/schema.sql) → Run.

### 2.2 ⚠️ Wajib pakai connection POOLER (IPv4)

Ini bagian yang paling mudah salah dan sulit dilacak:

| Cara | Hasil |
|---|---|
| `db.<project-ref>.supabase.co:5432` | ❌ **Hanya IPv6.** Dari kebanyakan hosting (Render/Railway/Fly) gagal dengan `ENETUNREACH` |
| `aws-0-<region>.pooler.supabase.com:5432` | ✅ Punya IPv4, dipakai backend Kyora |

Bentuk connection string yang benar (perhatikan `postgres.<project-ref>` sebagai user):

```
postgresql://postgres.<project-ref>:<password>@aws-0-<region>.pooler.supabase.com:5432/postgres
```

Ambil di dashboard: tombol **Connect** → bagian **Connection Pooling** → pilih mode **Session**.
Region Kyora ini `ap-southeast-1`, jadi host-nya
`aws-0-ap-southeast-1.pooler.supabase.com`.

> Kalau ragu region-nya, jalankan backend lalu lihat log start-up: backend mencetak host database
yang benar-benar dipakai (tanpa password), mis.
> `database : aws-0-ap-southeast-1.pooler.supabase.com:5432/postgres`.

### 2.3 Keamanan: tabel tertutup dari REST API Supabase

Supabase otomatis memaparkan semua tabel di schema `public` lewat REST (PostgREST) yang bisa
diakses siapa pun yang memegang **anon key** — dan anon key memang dirancang untuk dibagikan ke
klien. Tanpa pengaman, tabel Kyora bisa ditulis orang lain **menembus backend**.

Karena itu `backend/schema.sql` juga:

1. mengaktifkan **Row Level Security** di keempat tabel,
2. **tidak** membuat satu pun policy → defaultnya menolak,
3. mencabut hak `anon` dan `authenticated` dari tabel-tabel itu.

Periksa hasilnya kapan pun (harus `rls = true` semuanya):

```sql
SELECT n.nspname AS schema, c.relname, c.relrowsecurity AS rls
  FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace
 WHERE c.relname IN ('users','bookmarks','history','episode_comments')
 ORDER BY n.nspname, c.relname;
```

Backend memakai role `postgres` (pemilik tabel), sehingga **tidak terpengaruh** RLS dan tetap bisa
baca/tulis normal.

---

## Langkah 3 — Aktifkan backend DI DALAM Supabase (Edge Function)

**Tidak perlu Render, tidak perlu akun hosting apa pun.** Backend Kyora berjalan sebagai Edge
Function di project Supabase yang sudah kamu punya.

### Kenapa masih perlu server kecil sama sekali?

Tiga hal, dan ketiganya tidak boleh ada di dalam APK:

1. **Kredensial database.** Password/connection string tidak mungkin dirahasiakan di APK.
2. **Keputusan yang tidak boleh dipercaya klien:** siapa admin (ditentukan dari email di server,
   bukan dari klaim aplikasi), siapa yang boleh menghapus komentar, penggabungan riwayat,
   penyusunan pohon komentar.
3. **Proxy katalog** — supaya alamat penyedia dan kunci API tidak ikut ke APK.

Edge Function menjalankan ketiganya, tapi **di dalam project Supabase-mu**, jadi tidak ada
layanan pihak ketiga dan tidak ada server yang "tidur" seperti free tier hosting.

> Kredensial database pun tidak perlu diisi manual: Supabase otomatis menyuntikkan
> `SUPABASE_URL` dan `SUPABASE_SERVICE_ROLE_KEY` ke setiap Edge Function.

### 3.1 Deploy (cara termudah — dari dashboard)

1. Supabase → **Edge Functions** → **Deploy a new function** → **Via Editor**.
2. Nama fungsi: **`kyora`** (harus persis).
3. Hapus isi contoh, lalu tempel **seluruh** isi
   [`supabase/functions/kyora/index.ts`](../supabase/functions/kyora/index.ts).
4. **Deploy**.
5. Buka fungsi itu → **Settings** → **matikan** *Enforce JWT Verification*.

   Langkah 5 penting: aplikasi tidak memakai JWT Supabase, melainkan header `x-kyora-token`
   (kalau kamu mengisinya). Kalau JWT masih diwajibkan, semua permintaan akan ditolak `401`.

### 3.2 Deploy lewat CLI (alternatif)

```bash
supabase functions deploy kyora --no-verify-jwt
```

### 3.3 Variabel opsional (Edge Functions → Secrets)

Semuanya boleh dikosongkan — nilai defaultnya sudah benar untuk Kyora.

| Variabel | Default | Guna |
|---|---|---|
| `KYORA_API_TOKEN` | (kosong) | token yang harus dikirim aplikasi lewat header `x-kyora-token` |
| `KYORA_ADMIN_EMAILS` | `gxyenndev@gmail.com` | email yang otomatis dapat centang biru admin |
| `KYORA_CATALOG_BASE` / `_PATH` | `https://velydocs.ai.studio` · `/gxyenn/api/anime` | alamat & prefix penyedia katalog |
| `KYORA_CATALOG_KEY` | (kosong → rute katalog balas 503) | **wajib**: kunci API katalog privat; hanya di secret server, tidak pernah di APK |
| `KYORA_CATALOG_SOURCE` | — | **tidak dipakai lagi**; parameter `source` membuat penyedia balas 404 |

### 3.4 Tempel ke aplikasi

Di `app/src/main/kotlin/com/kyora/app/data/Social.kt`:

```kotlin
const val CLOUD_BASE_URL: String = "https://<project-ref>.supabase.co/functions/v1/kyora"
const val CLOUD_API_TOKEN: String = ""   // samakan dengan KYORA_API_TOKEN kalau diisi
```

Build ulang. Setelah ini katalog, login, komentar, bookmark, dan riwayat semuanya aktif.

> URL itu memang harus ada di aplikasi — ia **alamat servernya**, bukan kredensial. Tidak ada
> password, kunci, maupun nama layanan apa pun di dalam APK.

### 3.5 Cek admin (centang biru)

Saat `gxyenndev@gmail.com` login, server otomatis memberinya `role = 'admin'`. Kalau barisnya
sudah ada dari sebelumnya, jalankan sekali di SQL Editor:

```sql
UPDATE public.users SET role = 'admin' WHERE email = 'gxyenndev@gmail.com';
```

Admin terlihat dari **centang biru + label ADMIN**. Member biasa **tidak** punya tanda apa pun.

### 3.6 Alternatif: backend Node (`backend/`)

Folder [`backend/`](../backend/) berisi versi Node dari server yang sama (endpoint identik).
Pakai ini hanya kalau kamu memang ingin menyimpan backend di tempat lain (VPS sendiri, Railway,
Fly.io). Jalankan lokal untuk menguji perubahan tanpa deploy:

```bash
cd backend && npm install && node --env-file=.env server.mjs
bash ../tools/backend-smoke-test.sh   # 12 uji: profil, komentar, izin, bookmark, riwayat
```

### 3.7 Leaderboard Donatur (Saweria)

Fitur ini menampilkan peringkat pendukung developer utama. Tautan donasi Saweria dan leaderboard
donaturnya **tetap ada**, tetapi **webhook Saweria sudah DICABUT** (2026-12): rute
`POST /webhook/saweria` beserta verifikasi tanda tangannya sudah dihapus dari Edge Function.
Artinya donasi baru **tidak lagi tercatat otomatis**; yang tetap tampil adalah data historis
yang sudah tersimpan.

Tabel `saweria_donations` dan seluruh isinya **tidak dihapus**, dan leaderboard tetap membacanya.
Jangan menjalankan migrasi yang menjatuhkan tabel itu.

**a. Jalankan migrasi (sekali saja, kalau belum)**

Tempel isi kedua berkas migrasi berikut ke Supabase → **SQL Editor** → **Run** (keduanya aman
dijalankan berulang), atau lewat CLI:

```bash
supabase db push
```

- [`supabase/migrations/20261206_kyora_saweria_donations.sql`](../supabase/migrations/20261206_kyora_saweria_donations.sql)
  — tabel `public.saweria_donations` (unik pada `external_id`) dan fungsi leaderboard versi pertama.
- [`supabase/migrations/20261206_kyora_donation_link.sql`](../supabase/migrations/20261206_kyora_donation_link.sql)
  — kolom penautan `user_id`, `link_status`, `link_source`, backfill donasi lama, dan **fungsi
  leaderboard baru** yang hanya menampilkan donasi tertaut.

Setelah migrasi, fungsi `public.kyora_donation_leaderboard(period)` hanya mengembalikan baris
dengan `link_status = 'verified'`, digabung per `user_id`, memakai username akun (fallback nama),
avatar, dan `public_id`. Maksimal 100 baris.

**Aturan penautan (wajib dua-duanya)**

Donasi hanya masuk leaderboard bila:

1. kolom **nama/username** pada form Saweria diisi **ID Kyora** donatur (`public_id`; boleh
   ditulis `12`, `#12`, atau `ID 12`), **dan**
2. **email** donatur di Saweria **sama** dengan email akun Kyora (case-insensitive, trim).

Kalau hanya ID yang cocok tetapi email berbeda, donasi **tidak** ditautkan dan **tidak** tampil
di leaderboard — ini mencegah orang memakai ID orang lain.

**b. Isi tautan Saweria di pengaturan**

Tautan Saweria **tidak ditebak** oleh aplikasi. Isi lewat Panel (atau `PUT /settings`) dengan
kunci `donation`:

```json
{ "saweria_url": "https://saweria.co/<username>" }
```

Bila `saweria_url` kosong, tombol **Donate** tetap tampil tetapi dialog menampilkan
"Donasi belum dibuka" dan tombol buka Saweria nonaktif. Jangan memakai URL cadangan karangan.

**c. Deploy ulang Edge Function**

```bash
supabase functions deploy kyora --no-verify-jwt
```

**d. Endpoint yang tersedia**

| Route | Akses | Guna |
|---|---|---|
| `GET /leaderboard/donations?period=all\|month\|week` | publik | peringkat donatur tertaut (maks 100), di-cache 30 detik |
| `GET /leaderboard/donations/pending?limit=50` | Developer/admin | daftar donasi belum tertaut (tanpa email) untuk moderasi |
| `POST /leaderboard/donations/hide` | Developer/admin | menyembunyikan donasi spam (`{ "id": "...", "hidden": true }`) |

Catatan: `POST /webhook/saweria` sudah tidak ada. URL webhook lama di dashboard Saweria sebaiknya
dimatikan supaya Saweria tidak terus mengirim permintaan ke rute yang sekarang menjawab 404.

---

### 3.8 Pembayaran Premium otomatis (QRIS + notifikasi DANA)

Alurnya:

1. Aplikasi memanggil `POST /premium/checkout` dengan `package_id`. Server membuat **QRIS dinamis**
   dari QRIS yang diisi di Panel Transaksi: nominal paket ditambah 1–999 rupiah supaya **unik**
   (mis. Rp5.347), lalu tag 54 dan CRC QRIS dihitung ulang. Nominal unik inilah yang dipakai untuk
   mencocokkan pembayaran.
2. Pembeli membayar QRIS itu. Aplikasi memantau `GET /premium` tiap 5 detik sampai transaksinya
   `approved`.
3. Aplikasi MacroDroid di HP penerima notifikasi mengirim isi notifikasi DANA ke
   `POST /webhook/dana` dengan header `x-device-secret: <DANA_WEBHOOK_SECRET>`.
4. Server mencocokkan nominal dengan checkout yang masih terbuka (15 menit), lalu menyetujui
   transaksi lewat satu jalur (`setujuiTransaksi` → `putuskanPremium`) sehingga Premium dan bonus
   Kyrstal diberikan **tepat sekali**.

Aturan yang berlaku di webhook:

| Aturan | Perilaku |
|---|---|
| `DANA_WEBHOOK_SECRET` kosong | webhook menjawab **503**, semua notifikasi ditolak |
| Header `x-device-secret` salah | **401** (dibandingkan dengan waktu tetap, bukan `===`) |
| Body kosong / tidak terbaca | **400**, bukan 500 |
| Bukan notifikasi uang masuk ("pembayaran ke …", "transfer ke …") | diabaikan, tidak pernah approve |
| Nominal tidak cocok dengan checkout mana pun | `status: "tidak-cocok"`, tidak approve |
| Checkout lewat 15 menit | `status: "kedaluwarsa"`, tidak approve |
| Notifikasi dikirim dua kali | yang kedua `tidak-cocok`; Premium tidak bertambah dua kali |

Setiap notifikasi dicatat di tabel `premium_payment_log` (nominal, hasil, cuplikan teks). Untuk
melihat kenapa sebuah pembayaran tidak masuk:

```sql
select created_at, nominal, hasil, teks
  from public.premium_payment_log
 order by created_at desc
 limit 20;
```

Catatan: bila tabel itu kosong padahal notifikasi dikirim, berarti permintaan tidak sampai ke
Edge Function (URL/secret/MacroDroid), bukan masalah pencocokan nominal.

---

## Langkah 4 — Signature: keystore, password, dan SHA-1

Android menandatangani APK dengan **keystore**. Password keystore inilah "seperti password"
yang kamu tanyakan, dan **SHA-1** dari sertifikatnya itulah "signature" yang harus didaftarkan
ke Google (Langkah 1.3).

> **Keadaan sekarang: sudah selesai.** Keystore `kyora-release.jks` (alias `kyora`) ada di root
> project dan sudah diverifikasi; `app/build.gradle.kts` sudah membaca `keystore.properties`; dan
> keempat nilai itu sudah tersimpan sebagai GitHub Secrets. Bagian di bawah hanya untuk rujukan —
> kalau suatu saat kamu perlu membuat keystore baru.

### Menyiapkan keystore.properties (untuk build di komputermu sendiri)

Buat berkas `keystore.properties` di **root project** (bukan di `app/`):

```properties
storeFile=kyora-release.jks
storePassword=<store password>
keyAlias=kyora
keyPassword=<key password>
```

Berkas ini sudah masuk `.gitignore`, jadi tidak akan pernah ter-commit. Karena `storeFile`
dibaca relatif terhadap root project, taruh `kyora-release.jks` di root juga.

### 4.1 Buat keystore release

```bash
keytool -genkeypair -v \
  -keystore kyora-release.jks \
  -alias kyora \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -storepass KyoraSign2026! \
  -keypass KyoraSign2026! \
  -dname "CN=Gxyenn, OU=Kyora, O=Kyora, L=Jakarta, S=DKI Jakarta, C=ID"
```

**Yang perlu kamu catat (simpan di tempat aman):**

| Item | Nilai yang dipakai di contoh ini |
|---|---|
| Berkas keystore | `kyora-release.jks` |
| Alias | `kyora` |
| Store password | `KyoraSign2026!` |
| Key password | `KyoraSign2026!` |
| Masa berlaku | 10.000 hari |

> **Ganti passwordnya** kalau mau — tapi setelah dipakai untuk rilis ke Play Store, password dan
> berkas `.jks` **tidak boleh hilang**: tanpa itu kamu tidak bisa merilis pembaruan aplikasi.
> Jangan commit `kyora-release.jks` ke GitHub (masukkan ke `.gitignore`).

### 4.2 Ambil SHA-1 / SHA-256 dari keystore itu

```bash
keytool -list -v -keystore kyora-release.jks -alias kyora -storepass KyoraSign2026!
```

Salin `SHA1:` dan `SHA-256:` → daftarkan ke Google (Langkah 1.3) sebagai OAuth client **Android**
dengan package `com.kyora.app`. Kalau kamu juga masih memakai keystore debug, tambahkan SHA-1
debug sebagai client Android kedua.

### 4.3 Pasang signing di Gradle

Buat `keystore.properties` di root project (jangan di-commit):

```properties
storeFile=../kyora-release.jks
storePassword=KyoraSign2026!
keyAlias=kyora
keyPassword=KyoraSign2026!
```

Lalu tambahkan di `app/build.gradle.kts` (di atas blok `android { }`):

```kotlin
import java.util.Properties
import java.io.FileInputStream

val keystoreProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) FileInputStream(f).use { load(it) }
}

android {
    signingConfigs {
        create("release") {
            if (rootProject.file("keystore.properties").exists()) {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }
    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
            // ...
        }
    }
}
```

Tambahkan ke `.gitignore`:

```
keystore.properties
*.jks
*.keystore
```

---

## Langkah 5 — Build & verifikasi

```bash
./gradlew assembleDebug      # atau assembleRelease
```

Checklist cepat:

1. **Splash** beranimasi, lalu masuk ke **onboarding** (bukan langsung ke beranda).
2. Langkah terakhir onboarding punya **kotak persetujuan**; tombol "Setuju & Lanjut" mati
   sampai dicentang.
3. Setelah itu muncul **layar login** dengan tombol "Lanjutkan dengan Google" →
   membuka **Google Account Picker**.
4. Setelah login, navbar punya **5 tab**: Home, Browse, Jadwal, Koleksi, **Profil**.
5. Header beranda **tidak ada ikon gerigi** lagi; yang ada ikon **info** → membuka popup
   "Tentang Kyora".
6. Tab **Profil**: foto, nama (bisa diubah), email, peran, dan seluruh pengaturan.
7. Di **Tonton**: ada baris **Download** (ikon + judul). Ketuk → bottom sheet kualitas & server.
8. Di **Detail**: tabel informasi yang panjang sudah hilang, diganti **rail horizontal**
   Anime Terkait + Rekomendasi, dan ada **ikon tanda seru** kanan atas hero → sheet informasi.
9. Di **Tonton**, di bawah daftar episode ada **Komentar**: tulis, balas, dan centang biru
   muncul hanya untuk admin.

---

## Kalau ada masalah

| Gejala | Penyebab & solusi |
|---|---|
| "Tidak ada akun Google di perangkat ini" | SHA-1 belum didaftarkan (Langkah 1.3) atau email belum jadi *test user* (Langkah 1.1). |
| "GOOGLE_WEB_CLIENT_ID belum diisi" | Belum mengisi konstanta di `data/Social.kt` (Langkah 1.5). |
| "Backend belum dikonfigurasi" di komentar | `CLOUD_BASE_URL` masih kosong (Langkah 3.3). |
| Komentar "Token tidak valid" | `CLOUD_API_TOKEN` di app ≠ `KYORA_API_TOKEN` di server. |
| Backend gagal konek (`ENETUNREACH`) | Kamu memakai koneksi langsung `db.<ref>.supabase.co` yang IPv6-only. Ganti ke host pooler `aws-0-<region>.pooler.supabase.com:5432` dengan user `postgres.<project-ref>`. |
| Backend gagal konek (`password authentication failed`) | Password salah, atau user belum berbentuk `postgres.<project-ref>` (pooler mewajibkan bentuk itu). |
| Backend jalan tapi error `type "string" does not exist` | Sisa sintaks CockroachDB. Gunakan `::text`, bukan `::string`. |
| Aplikasi menampilkan "Katalog belum aktif" | `CLOUD_BASE_URL` di `data/Social.kt` masih kosong, atau Edge Function belum di-deploy. |
| Edge Function membalas `401` / `Missing authorization header` | *Enforce JWT Verification* masih aktif. Matikan di Settings fungsi (Langkah 3.1 poin 5), atau deploy dengan `--no-verify-jwt`. |
| Edge Function `500 SUPABASE_URL / SERVICE_ROLE_KEY tidak tersedia` | Fungsi dideploy di luar Supabase, atau nama fungsinya bukan `kyora`. |
| Katalog error 502 | Backend tidak bisa menjangkau penyedia katalog. Cek `KYORA_CATALOG_BASE`/`_PATH` dan koneksi keluar server. |
| Katalog error 503 (`KYORA_CATALOG_KEY kosong`) | Secret `KYORA_CATALOG_KEY` belum di-set di Supabase (Edge Functions → Secrets) atau env backend belum diisi. Isi lalu redeploy. |
| Katalog error 401 dari penyedia | `KYORA_CATALOG_KEY` salah/kadaluarsa. Perbarui secret, lalu redeploy Edge Function. |
| Katalog 404 padahal slug benar | Jangan pernah menambahkan `source` ke URL penyedia — parameter itu membuat 404. |
| Tabel tidak ditemukan | `migrate.mjs` dijalankan ke database lain. `DATABASE_URL` harus diakhiri `/postgres`. |
| Peran tidak jadi admin | Jalankan `UPDATE users SET role='admin' WHERE email='gxyenndev@gmail.com';`. |
| `signingReport` tidak menemukan keystore | Pastikan `keystore.properties` ada di root project, bukan di dalam `app/`. |


---

## Langkah 6 — Menjalankan uji backend (setelah ada perubahan)

Dua mode, dan keduanya memakai database Supabase yang sama seperti produksi:

**Lokal** — fungsi Edge dijalankan dengan Deno terhadap PostgREST sungguhan, tanpa deploy:

```bash
# 1) siapkan env lokal (berisi kunci service role; sudah masuk .gitignore)
cat > supabase/.env.local <<'EOF'
SUPABASE_URL=https://<project-ref>.supabase.co
SUPABASE_SERVICE_ROLE_KEY=<service-role-key>
EOF

# 2) jalankan + uji + bersihkan data uji
KYORA_TEST_MODE=1 KYORA_REQUIRE_GOOGLE=1 KYORA_API_TOKEN="<token>" \
  deno run --allow-net --allow-env --env-file=supabase/.env.local \
  supabase/functions/kyora/index.ts

KYORA_API_TOKEN="<token>" bash tools/backend-smoke-test.sh
```

**Produksi** — hanya uji penolakan, karena tanpa APK tidak ada ID token Google yang asli:

```bash
KYORA_PROD=1 KYORA_API_TOKEN="<token>" \
  KYORA_API_BASE="https://<project-ref>.supabase.co/functions/v1/kyora" \
  bash tools/backend-smoke-test.sh
```

> `KYORA_TEST_MODE=1` membuat header `x-kyora-test-actor` diterima sebagai identitas. **Jangan
> pernah** menyetelnya di Supabase — kalau menyala di produksi, identitas kembali bisa dipalsukan.

### Variabel yang mengatur keamanan

| Variabel | Default | Guna |
|---|---|---|
| `KYORA_API_TOKEN` | kosong | token bersama yang harus dikirim APK. Kalau kosong, gerbang ini dilewati |
| `KYORA_GOOGLE_CLIENT_ID` | Client ID Web Kyora | nilai `aud` yang sah untuk ID token |
| `KYORA_REQUIRE_GOOGLE` | `1` | `0` = mode kompatibilitas darurat untuk APK lama (identitas dipercaya dari isi permintaan). **Jangan dipakai** kecuali darurat |
| `KYORA_TEST_MODE` | tidak diset | khusus pengujian lokal. Jangan diset di Supabase |

## Langkah 7 — Fitur yang diatur pemilik dari aplikasi

Setelah masuk sebagai **pemilik** (`gxyenndev@gmail.com`), tab **Profil** memuat **Panel Pemilik**:

| Bagian | Gunanya |
|---|---|
| Admin | angkat/cabut admin. Hanya pemilik; admin yang diangkat pemilik tidak bisa mengangkat admin lain |
| Pengaturan Sosial | tautan Instagram, X, Discord, Telegram, YouTube, TikTok, website |
| Popup Pengumuman | judul, pesan, tautan berikon, foto pemilik/ikon Kyora, jeda detik |
| Mode Perawatan | mengunci aplikasi sampai dimatikan atau batas waktunya lewat. Pemilik selalu kebal |
| Rilis & Pembaruan | menyegarkan info rilis dari GitHub Release, lalu memasangnya |

Admin yang **bukan** pemilik tidak melihat panel ini, dan backend juga menolak setiap perubahan
pengaturan dari mereka.

## Langkah 8 — Menerbitkan APK

Workflow **APK Rilis** punya tiga isian: **versi**, **versionCode**, dan **release/debug**.

- Push ke `main` → otomatis membangun rilis dengan versi di `app/build.gradle.kts`.
- Manual: jalankan workflow dengan versi/versionCode yang diinginkan.
- Hasilnya diterbitkan ke repo publik `Gxyenn/Kyora-app` lewat `RELEASE_REPO_TOKEN`, sehingga
  aplikasi bisa memeriksa pembaruan tanpa membawa token.

Versi **wajib naik** setiap rilis, karena aplikasi membandingkan `versionCode`. Skema:
`major*10000 + minor*100 + patch` — jadi 1.1 → `10100`.
