# Kyora · Panduan Pemasangan (Google Sign-In + CockroachDB)

Dokumen ini mengisi semua nilai yang **harus kamu buat sendiri** (tidak bisa saya buatkan karena
butuh akunmu): OAuth Client ID Google, cluster CockroachDB, alamat backend, dan signature
(keystore/SHA-1). Semuanya langkah demi langkah, lengkap dengan **nama berkas** tempat nilainya
ditempel.

Setelah ketiga bagian selesai, aplikasi akan: menampilkan splash → syarat & ketentuan → **login
Google** → masuk ke aplikasi, dengan bookmark, riwayat, dan komentar tersimpan di CockroachDB.

---

## Status saat ini (sudah dikerjakan)

| Bagian | Keadaan |
|---|---|
| Database CockroachDB | ✅ **Sudah dibuat.** Tabel `users`, `bookmarks`, `history`, `episode_comments` sudah ada di database `defaultdb` pada cluster `kyoraapp-34319` (CockroachDB v26.2.6) |
| Skema SQL | ✅ Sudah dijalankan lewat `backend/scripts/migrate.mjs`. Aman dijalankan ulang |
| Backend REST | ✅ Sudah diuji lokal terhadap cluster itu — **12/12 uji lolos** (profil, komentar + balasan, izin hapus, bookmark, riwayat) |
| Google Web Client ID | ✅ Sudah ditempel di `data/Social.kt` |
| SHA-1 rilis | ✅ Sudah dicatat di `data/Social.kt` (`AccountConfig.RELEASE_SHA1`) |
| Keystore rilis | ✅ Terpasang dan **terverifikasi** (SHA-1 & SHA-256 cocok, kunci RSA valid) |
| Build rilis bertanda tangan di CI | ✅ Workflow `release-apk.yml` — APK terbukti bersertifikat `5F:AE:20:...:50:07` |
| Kredensial CI | ✅ GitHub Secrets sudah diisi: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` |
| **Deploy backend** | ⬜ **Belum** — langkah yang butuh akunmu (Langkah 3) |
| **OAuth client Android** | ⬜ **Pastikan sudah dibuat** di Google Cloud Console (Langkah 1.3) — hanya kamu yang bisa memverifikasi ini |

Jadi: jalan pintasnya, kerjakan **Langkah 1.3** (kalau belum) dan **Langkah 3**, lalu isi
`CLOUD_BASE_URL`.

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
| Alamat backend | `.../data/Social.kt` → `AccountConfig.CLOUD_BASE_URL` | Langkah 3 |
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

## Langkah 2 — Database CockroachDB

### 2.1 Buat cluster

1. Buka <https://cockroachlabs.cloud/> → **Sign up** (ada paket Free/Serverless).
2. **Create Cluster** → pilih **Serverless** → region terdekat (mis. Singapore) → **Create**.
3. Tunggu sampai status **Active**.

### 2.2 Buat database & jalankan SQL

Cluster ini memakai database `defaultdb` (sesuai connection string), dan tabelnya **sudah dibuat**.
Kalau kamu membuat cluster baru atau ingin menjalankannya lagi:

```bash
cd backend
cp .env.example .env      # isi DATABASE_URL
node scripts/migrate.mjs  # menjalankan schema.sql
```

Atau lewat SQL Shell: **Connect → SQL Shell**, tempel seluruh isi
[`backend/schema.sql`](../backend/schema.sql).

Verifikasi:

```sql
SHOW TABLES;
-- harus muncul: bookmarks, episode_comments, history, users
```

### 2.3 Ambil connection string

Di halaman **Connect** → **Connection string** → pilih driver **Node.js / Postgres**.
Bentuknya:

```
postgresql://namamu:PASSWORD@namamu-xxxx.g8z.cockroachlabs.cloud:26257/defaultdb?sslmode=verify-full
```

Pastikan di akhir ada `/<nama-database>` — pada cluster Kyora ini `defaultdb`. Simpan — dipakai di
Langkah 3 (sudah tersimpan di `backend/.env`).

---

## Langkah 3 — Deploy backend (penghubung Android ↔ CockroachDB)

Aplikasi **tidak** menyambung langsung ke CockroachDB. Alasannya: connection string adalah
kredensial penuh; kalau ditaruh di APK, siapa pun bisa mengekstraknya dan menghapus database.
Jadi ada satu server kecil di [`backend/`](../backend/) yang memegang kredensial itu.

### 3.1 Jalankan lokal dulu (untuk tes)

```bash
cd backend
npm install
node --env-file=.env server.mjs
curl http://localhost:8787/health
# → {"data":{"ok":true,...}}
```

Uji cepat seluruh alur (profil, komentar + balasan, izin hapus, bookmark, riwayat):

```bash
bash ../tools/backend-smoke-test.sh
```

Buat `.env` dari contoh:

```bash
cp .env.example .env
# buka .env, isi DATABASE_URL, KYORA_API_TOKEN (acak panjang), KYORA_ADMIN_EMAILS
```

Buat token acak:

```bash
openssl rand -hex 32
```

### 3.2 Deploy ke hosting (pilih salah satu)

**Render.com (paling mudah — ada Blueprint)**

1. Push repo ini ke GitHub (sudah ada).
2. Buka <https://dashboard.render.com/blueprints> → **New Blueprint Instance** → pilih repo
   `Kyora`. Berkas [`render.yaml`](../render.yaml) di root sudah menyetel semuanya
   (root dir `backend`, build `npm install`, start `node server.mjs`, health check `/health`).
3. Render akan meminta nilai untuk `DATABASE_URL` (tempel connection string dari Langkah 2.3)
   dan `KYORA_API_TOKEN` (boleh dikosongkan).
4. Deploy → salin URL-nya, mis. `https://kyora-api.onrender.com`.

**Manual (kalau tidak mau pakai Blueprint)**

Render → **New → Web Service** → repo → **Root Directory** `backend` → Build `npm install` →
Start `node server.mjs` → tambahkan env `DATABASE_URL` + `KYORA_ADMIN_EMAILS`.

**Railway / Fly.io / VPS**: sama — jalankan `npm install` lalu `node server.mjs`,
isi tiga environment variable itu. Butuh koneksi TCP ke CockroachDB, jadi **bukan**
Cloudflare Workers standar.

### 3.3 Tempel ke aplikasi

Di `app/src/main/kotlin/com/kyora/app/data/Social.kt`:

```kotlin
const val CLOUD_BASE_URL: String = "https://kyora-api.onrender.com"
const val CLOUD_API_TOKEN: String = "token-acak-yang-sama-dengan-KYORA_API_TOKEN"
```

Build ulang. Selesai — bookmark, riwayat, dan komentar sekarang tersimpan di CockroachDB.

### 3.4 Cek admin (centang biru)

Saat `gxyenndev@gmail.com` login, backend otomatis memberinya `role = 'admin'`. Kalau barisnya
sudah ada dari sebelumnya (pernah login sebelum aturan admin dipasang), jalankan sekali di SQL
Shell:

```sql
UPDATE users SET role = 'admin' WHERE email = 'gxyenndev@gmail.com';
```

Admin terlihat dari **centang biru + label ADMIN** di komentar dan halaman profil.
Member biasa **tidak** punya tanda apa pun.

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
| Backend gagal konek database | `DATABASE_URL` harus diakhiri `/kyora` dan memakai `?sslmode=verify-full`. |
| Peran tidak jadi admin | Jalankan `UPDATE users SET role='admin' WHERE email='gxyenndev@gmail.com';`. |
| `signingReport` tidak menemukan keystore | Pastikan `keystore.properties` ada di root project, bukan di dalam `app/`. |
