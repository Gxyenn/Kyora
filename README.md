# Kyora — Android

Pemutar anime untuk Android, dibangun di atas **VelyDocs API** (`velydocs.ai.studio`) oleh
**Gxyenn**. Pemutar videonya **bukan** embed/WebView — video diputar langsung dengan
**ExoPlayer (Media3)**.

Project ini sekarang **full Gradle** (Android Gradle Plugin + Kotlin + Compose). Tidak ada lagi
`.platform/` maupun `module.toml` bawaan CodeAssist.

---

## Yang perlu kamu isi sendiri

Tiga hal butuh akunmu dan tidak bisa dibuat di dalam repo: **OAuth Client ID Google**,
**cluster Supabase**, dan **keystore (signature)**. Panduan langkah demi langkah beserta
nama berkas tempat menempel nilainya ada di:

➡️ **[`docs/SETUP.md`](docs/SETUP.md)**

Ringkasnya:

| Nilai | Ditempel di |
|---|---|
| Web Client ID Google | `data/Social.kt` → `AccountConfig.GOOGLE_WEB_CLIENT_ID` |
| Alamat backend | `data/Social.kt` → `AccountConfig.CLOUD_BASE_URL` |
| Token backend | `data/Social.kt` → `AccountConfig.CLOUD_API_TOKEN` |
| Password & SHA-1 keystore | `keystore.properties` + `app/build.gradle.kts` |

Tanpa mengisi apa pun aplikasi tetap jalan: login menampilkan panduan singkat, komentar
menampilkan "Backend belum dikonfigurasi", dan bookmark/riwayat disimpan lokal.

---

## Cara build

**Lewat Android Studio**

1. Buka folder project ini di Android Studio (Giraffe/terbaru).
2. Tunggu sinkronisasi Gradle selesai (unduhan pertama butuh waktu).
3. Jalankan konfigurasi `app` ke perangkat/emulator, atau **Build → Build APK(s)**.

**Lewat baris perintah**

```bash
./gradlew assembleDebug
```

Hasil APK ada di `app/build/outputs/apk/debug/`.

Prasyarat: **JDK 17**, Android SDK dengan `compileSdk 35`, dan koneksi internet untuk mengunduh
dependensi.

**Lewat GitHub Actions**

Workflow `.github/workflows/build-apk.yml` sudah disetel untuk Gradle: setiap push ke `main`
menjalankan `./gradlew assembleDebug` di runner Ubuntu dan mengunggah APK sebagai artifact.

---

## Detail build

| | |
|---|---|
| Namespace / Application ID | `com.kyora.app` |
| compileSdk / targetSdk | 35 |
| minSdk | 26 |
| JDK | 17 |
| AGP | 8.7.3 |
| Gradle | 8.9 (via wrapper) |
| Kotlin | 2.0.21 (+ Compose Compiler plugin) |
| Compose | BOM `2024.12.01` |

`gradlew`, `gradlew.bat`, dan `gradle/wrapper/` sudah disertakan, jadi tidak perlu memasang
Gradle secara terpisah.

---

## Catatan teknis lain

- `local.properties` (berisi `sdk.dir`) **tidak** ikut di-commit; Android Studio membuatnya
  sendiri.
- Ikon peluncur memakai `mipmap-anydpi-v26` + PNG di tiap densitas.
- Subtitle: berkas MP4 dari sumber ini umumnya sudah memuat sub Indo menyatu di dalam video,
  jadi daftar subtitle bisa kosong — pemilih subtitle menampilkan penjelasan dalam kasus itu.
- Tanpa `material-icons-extended`: ikon Material di-embed sebagai path data di `KyoraIcons.kt`.

## Yang ada di dalamnya

**Layar**

| Layar | Isi |
|---|---|
| **Splash** | Logo Kyora muncul dengan animasi membesar halus. Tidak langsung masuk aplikasi |
| **Onboarding** | Tiga halaman "berikutnya" (pemutar, komentar, koleksi) + **persetujuan syarat & ketentuan** di langkah terakhir. Tombol lanjut mati sampai kotak dicentang |
| **Login** | Gerbang wajib: tombol "Lanjutkan dengan Google" yang membuka **Google Account Picker** lewat Credential Manager API |
| Home | Kolom pencarian, hero populer bergiliran antar 3 anime teratas, chip genre, seksi Update Terbaru / Populer / Rekomendasi. Header hanya punya logo + **ikon info** (popup Tentang Kyora) |
| Browse | Kategori sebagai pil aksen datar, satu kartu unggulan besar dari judul teratas, lalu daftar bernomor dengan badge EP kaca. Paging otomatis |
| List | Layar katalog dari tombol "Lihat Semua" di beranda |
| Jadwal | Jadwal rilis per hari (Senin–Minggu), hari sebagai tab ber-garis bawah |
| Cari | Pencarian judul + pintasan jelajah Genre / Tipe / A–Z |
| Jelajah | Filter genre, tipe (TV/Movie/OVA/ONA/Special), dan alfabetis A–Z |
| Detail | Hero poster dengan latar blur, **ikon tanda seru** di kanan atas → bottom sheet **Informasi**. Tabel info panjang di halaman **dihapus**. Sinopsis, chip, genre horizontal, daftar episode, lalu **Anime Terkait & Rekomendasi sebagai rail horizontal** |
| Tonton | Pemutar ExoPlayer + panel pengaturan. Di bawah pemutar: satu baris **Download** (ikon + judul) yang membuka bottom sheet kualitas/server, daftar episode, dan **kolom Komentar per episode** |
| Koleksi | Bookmark + riwayat tonton dengan progres & resume, disinkronkan ke Supabase |
| Profil | Foto profil, nama (bisa diubah), email, peran (**centang biru admin**), statistik, lalu seluruh pengaturan: kualitas default, autoplay, gestur, notifikasi komentar, bersihkan cache, sinkronkan ulang, Tentang Aplikasi, dan Keluar |

**Navbar**

Lima item — Home, **Browse**, Jadwal, Koleksi, **Profil** — dan **hanya ikon, tanpa label teks**,
supaya tidak ada tulisan yang menabrak ikon. Setelan yang dulu jadi ikon gerigi di header beranda
sudah dipindahkan ke dalam tab Profil.

**Komentar per episode**

Satu tingkat balasan saja (induk + balasan menjorok dengan garis penghubung), balasan bisa
disembunyikan ("Lihat 3 balasan"), penulis bisa membalas/hapus, admin bisa menghapus apa pun.
Admin ditandai **centang biru + label ADMIN**; member biasa tidak punya tanda apa pun.
Data tersimpan di tabel `episode_comments` Supabase.

**Logo & ikon aplikasi**

Tanda Kyora = kotak membulat bergradien biru → teal dengan monogram **K** dari tiga goresan
putih berujung bulat. Geometri yang sama dipakai di tiga tempat sehingga tidak pernah berbeda:
`KyoraLogoMark` (Compose), `ic_launcher_foreground.xml` + `ic_launcher_background.xml` (vektor
ikon adaptif), dan PNG `mipmap-*/ic_launcher.png`.

Permukaan navbar memakai `GlassNavSurface` yang jauh lebih opak (≈96%) daripada panel kaca
biasa, sehingga isi halaman tidak lagi menembus dan mengganggu ikon.

**Pemutar (ExoPlayer)**

Pemutar selalu jadi anak pertama sebuah `Column` di layar Tonton — **bukan** di dalam item daftar
yang bisa di-scroll. Daftar memberi tinggi tak terbatas, sehingga `fillMaxHeight()` diabaikan dan
di mode layar penuh kotak videonya ambruk jadi strip sempit di tengah layar. Dengan `Column`,
pemutar memakai `weight(1f)` saat layar penuh sehingga tingginya terbatas dan pasti.

Pengaturan pemutaran tampil sebagai **popup**: kartu kaca melayang di atas scrim, memakai jendela
`Dialog` agar tingginya tidak dibatasi kotak video (di portrait kotak 16:9 hanya ~200 dp). Isinya
resolusi, kecepatan, ukuran layar (Fit / Full), subtitle, dan download multi-host.
Resolusi dan download sengaja tinggal di dalam pemutar, jadi halaman di bawahnya tidak lagi
memerlukan baris chip sendiri.

- Memutar **URL MP4 langsung** dari endpoint `episode` — bukan iframe, bukan WebView.
- Header Kuramanime dikirim di setiap permintaan segmen:

  ```kotlin
  "Referer"    -> "https://v20.kuramanime.ing/"
  "User-Agent" -> "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 ... Mobile Safari/537.36"
  ```

  Diterapkan lewat `OkHttpDataSource.Factory.setDefaultRequestProperties(...)`
  (lihat `player/KyoraVideoPlayer.kt`).
- Tema kontrol **kaca transparan + blur** (blur GPU aktif di Android 12+), animasi
  fade/slide yang halus, dan kontrol yang hilang sendiri.
- Fitur: kecepatan putar 0,25×–2×, pemilih kualitas, ukuran layar (Fit / Fill — Fit menampilkan
  gambar utuh, Fill memenuhi layar), subtitle (aktif kalau video menyertakan track terpisah),
  kunci layar, layar penuh, ±10 detik (ketuk-dua kali), episode sebelumnya/berikutnya, daftar
  episode, resume posisi, autoplay episode berikutnya.
- Tombol ukuran layar (Fit / Fill) **hanya tampil di layar penuh**; di portrait disembunyikan.
  Tombol layar penuh sendiri tetap tampil di portrait supaya bisa dimasuki. Ikon
  Picture-in-Picture dihapus.
- Masuk layar penuh otomatis menaikkan resolusi ke yang tertinggi.
- **Geser kanan/kiri untuk melompati waktu dihapus** — sebelumnya gerakan itu tanpa sengaja
  menggeser posisi video. Yang tersisa hanya geser vertikal (kiri = kecerahan, kanan = volume).
- **Pindah episode tidak keluar dari layar penuh.** Episode berikutnya/sebelumnya memuat ulang
  stream di tempat (bukan membuka halaman baru), jadi tetap fullscreen dan video langsung ganti.
- **Tombol kembali pemutar:** saat bukan layar penuh → halaman detail anime; saat layar penuh →
  kembali ke sebelum layar penuh (bukan keluar dari layar tonton).
- Kueri/hasil Cari, kategori Browse, dan hari Jadwal memakai `rememberSaveable`, jadi tetap utuh
  saat pengguna membuka detail lalu kembali.
- **Mini Player.** Pemutar dimiliki satu `PlayerHub` (ExoPlayer tunggal) yang dipakai bersama
  layar Tonton. Saat pengguna membuka halaman lain, video mengecil jadi kartu mengambang di atas
  navbar dan **tetap berjalan** (bukan diputar ulang). Kartunya menampilkan judul + episode,
  tombol putar/jeda, tombol tutup, dan mengetuknya kembali ke layar Tonton.
- Latar seluruh halaman **hitam pekat `#000000`** (`kyoraBackdropBrush` kini warna solid).
- Gestur: ketuk untuk kontrol, ketuk-dua kali kiri/kanan untuk lompat 10 detik,
  geser vertikal kiri untuk kecerahan dan kanan untuk volume.

**Arsitektur**

```
app/src/main/kotlin/com/kyora/app/
├── MainActivity.kt            Gerbang (splash→syarat→login→app) + NavHost + bottom nav
├── KyoraApplication.kt        pemegang KyoraRepo
├── data/
│   ├── Models.kt              model + parser JSON defensif
│   ├── VelyApi.kt             klien VelyDocs (OkHttp, cache memori + disk)
│   ├── Social.kt              model user/komentar/peran + AccountConfig (nilai yang kamu isi)
│   ├── KyoraCloud.kt          klien REST backend Supabase
│   ├── Account.kt             login Google (Credential Manager / Account Picker)
│   ├── DownloadStore.kt       catatan unduhan + berkas lokal (per akun)
│   ├── KyoraDownloads.kt      mesin unduhan: antrean, fallback resolusi, lanjut-unduh
│   ├── DownloadService.kt     layanan latar depan + notifikasi unduhan
│   ├── WatchHistoryStore.kt   riwayat tontonan lokal (resume tanpa internet)
│   └── KyoraRepo.kt           sesi, favorit, riwayat, resume, setelan, sinkron cloud
├── player/
│   └── KyoraVideoPlayer.kt    ExoPlayer + overlay kontrol kaca
└── ui/
    ├── Pager.kt               paging generik
    ├── icons/KyoraIcons.kt    ikon Material Symbols (path data di-embed)
    ├── theme/                 token warna hasil konversi dari desain web
    ├── components/            AnimeCard, chip genre, navbar, logo, sheet, avatar/badge, dsb.
    └── screens/               Splash/Auth, Home, List, Schedule, Search, Browse,
                               Detail, Watch, Downloads, Comments, Library, Profile

backend/                       REST di depan Supabase (Node + pg)
├── server.mjs                 endpoint profil, bookmark, riwayat, komentar
├── schema.sql                 skema Supabase (jalankan di SQL Shell)
├── package.json
└── .env.example

docs/SETUP.md                  panduan Google + Supabase + signature, langkah demi langkah
```

Warna tema dihitung langsung dari design token web Kyora (dark theme) sehingga paletnya
netral sinematik: **latar hitam pekat `#000000`**, permukaan grafit `#121214` tanpa semburat
biru/ungu, border `#27272A`, aksen tunggal biru `#3B82F6` + teal `#14B8A6`. Gradien neon dan
cahaya berwarna dihapus supaya tampilannya tidak terkesan "hasil AI".

---

## Unduhan offline

Episode bisa disimpan ke perangkat lalu ditonton **tanpa internet**. Ada tiga bagian yang bekerja
sama, dan ketiganya memakai URL stream yang sama dengan yang diputar (bukan tautan pihak ketiga
dari API):

| Berkas | Perannya |
|---|---|
| `DownloadStore.kt` | catatan unduhan per akun; berkasnya di `filesDir/kyora_downloads/<anime>/<episode>.mp4` |
| `KyoraDownloads.kt` | antrean, pemilihan resolusi, jeda/lanjut-unduh, coba ulang |
| `DownloadService.kt` | layanan latar depan + **satu** notifikasi ringkas untuk semua episode |

**Pemilihan resolusi tidak pernah menggagalkan unduhan.** Kalau 1080p tidak tersedia, dipakai yang
terdekat di bawahnya (720p), lalu 480p; kalau label kualitasnya tidak baku (`HD`, `SD`, `FHD`),
angkanya tetap dibaca sehingga urutannya benar. Aturannya ada di `KyoraDownloads.pilihKualitas()`.

Karena berkasnya disimpan di penyimpanan internal aplikasi, **tidak ada izin penyimpanan yang
dibutuhkan** di versi Android mana pun, dan berkas itu ikut terhapus saat aplikasi di-uninstall.
Unduhan sengaja **tidak** mendarat di folder Download publik: di sana Kyora tidak bisa melacaknya,
sehingga status, lanjut-unduh, dan putar-offline tidak mungkin dijalankan.

Alur pemakaian:

- **Halaman detail anime** → tombol unduh di samping "Tonton Sekarang" → pilih episode
  (satu per satu atau semua sekaligus) + kualitas.
- **Pemutar** → baris "Download" di panel pengaturan → pilih kualitas untuk episode yang
  sedang ditonton (mengarah ke catatan unduhan yang sama).
- **Profil → Unduhan** → kartu per judul, daftar episode beserta statusnya, tombol putar/hapus/
  coba lagi, serta **jeda** dan **lanjutkan** per episode.

**Jeda & lanjutkan.** Unduhan yang sedang berjalan bisa dijeda dari halaman Unduhan atau dari
notifikasi; berkas sisa (`.part`) sengaja dibiarkan, jadi menekan **Lanjutkan** meneruskan dari
posisi terakhir lewat permintaan `Range: bytes=<posisi>-` — bukan mengulang dari nol.

**Berkas hasil unduhan selalu diverifikasi.** Sebelum dianggap selesai, tipe konten balasan dan
beberapa byte pertama berkas diperiksa; halaman galat HTML/JSON yang dikirim server dengan status
200 ditolak sebagai "bukan berkas video", bukan disimpan diam-diam sebagai `.mp4` yang baru
ketahuan rusak saat diputar.

**Pemutar mengenali berkas lokal.** Sumber data pemutar memakai `DefaultDataSource`, sehingga
`file://` dibaca langsung dari penyimpanan sementara `http(s)://` tetap lewat OkHttp dengan header
`Referer`/`User-Agent` dari API. Episode unduhan diputar tanpa menyentuh jaringan sama sekali.

Riwayat tontonan juga disimpan lokal (`WatchHistoryStore.kt`), jadi posisi terakhir tetap
terpulihkan walaupun perangkat sedang tanpa internet, dan episode unduhan bisa dibuka kembali
dari riwayat itu tanpa menyentuh jaringan.

**Banner koneksi terputus — pemberitahuan, bukan pengalihan.** Saat perangkat tanpa internet dan
aplikasi sudah terbuka, sebuah banner **satu baris** muncul di bagian atas: ikon, keterangan
"Internet terputus", pintasan **Unduhan**, dan tombol tutup. Banner ini diletakkan **di dalam alur
tata letak** (bukan melayang di atas konten), jadi tingginya mendorong halaman di bawahnya turun —
tidak ada header, konten, atau tombol yang tertutup. Aplikasi **tidak pernah melompat sendiri** ke
halaman mana pun — saat dibuka luring yang tampil tetap beranda biasa dengan banner ini di atasnya.
Pengguna yang memutuskan: menekan pintasan **Unduhan** untuk masuk, atau menutup bannernya. Begitu
ditekan (cara apa pun) bannernya hilang, dan pemberitahuannya muncul lagi saat koneksi putus lagi.
Banner tidak ditampilkan di atas halaman Unduhan, karena isinya sudah terlihat di sana. Kalau belum
ada satu pun episode tersimpan, popup "Tidak ada internet" yang tampil — sebab memang belum ada
yang bisa dipakai.

**Navigasi terkunci saat luring di halaman Unduhan.** Selama perangkat tanpa internet **dan**
pengguna berada di halaman Unduhan, halaman itu sengaja diisolasi: bilah tab bawah dan tombol
kembali disembunyikan, geseran antar tab dimatikan, dan tombol/gestur kembali ditahan. Satu-satunya
yang bisa dilakukan memang menonton episode yang sudah tersimpan — sebab halaman lain hanya akan
menampilkan daftar kosong atau memuat tanpa henti di keadaan itu. Kuncinya dibuka sendiri begitu
koneksi kembali, dan keterangan kecil di halaman Unduhan menjelaskan kenapa navigasinya tertutup,
jadi tidak terasa seperti aplikasi yang rusak.

**Pembuka (splash) tertahan saat luring.** Kalau aplikasi dibuka tanpa internet, pembuka **tetap
di layar loading** — tidak masuk ke beranda atau halaman lain, sebab tanpa koneksi katalog dan akun
tidak bisa dimuat sama sekali. Yang tampil adalah keterangan **"Menunggu koneksi…"** beserta tombol
**Coba lagi** (memeriksa ulang segera, bukan menunggu putaran berikutnya), dan begitu internet
kembali pembuka lanjut sendiri. Jadi tidak ada penantian tanpa akhir, tidak ada jalan buntu, dan
tidak ada permintaan API berulang saat luring.

**Keluar dari akun = kembali seperti baru dipasang.** Menekan **Keluar** menjalankan
`KyoraRepo.bersihkanUntukKeluar()`: sesi & token, bendera pemblokiran, preferensi pemutar,
penanda onboarding/splash/pengumuman, angka belum-dibaca, **cache katalog** (memori + disk), dan
riwayat tontonan lokal dibersihkan. Karena syarat & ketentuan ikut terhapus, halaman penyambut
(onboarding) muncul lagi persis seperti pemasangan pertama, lalu berhenti di bagian login.
Berkas episode yang sudah diunduh **tidak** dihapus — unduhan adalah milik perangkat, bukan akun,
jadi membuangnya berarti membuang kuota dan tontonan offline yang sudah disiapkan.

---

## API yang dipakai

Aplikasi **tidak** memanggil penyedia langsung. Semua lewat proxy backend Kyora
(`https://exroacinloirouierqkj.supabase.co/functions/v1/kyora/anime/...`), karena API katalog
VelyDocs sekarang **privat** — setiap permintaan wajib memakai API key.

Kuncinya disimpan sebagai **secret server** `KYORA_CATALOG_KEY` (Supabase Edge Function) dan/atau
env `KYORA_CATALOG_KEY` di backend Node. Kunci **tidak pernah** ada di APK, README, `.env.example`,
atau file repo mana pun. Dari aplikasi, key hanya dikirim server sebagai header `X-API-Key`.

Parameter `source` **tidak dikirim lagi** — sejak API diprivatkan, `source` (nilai apa pun)
membuat penyedia membalas **404**.

| Endpoint | Dipakai untuk |
|---|---|
| `ongoing`, `popular`, `recommended`, `completed`, `hype`, `anime-list` | daftar katalog |
| `search?q=` | pencarian |
| `genres`, `genre/{slug}` | filter genre |
| `type/{slug}` | filter tipe |
| `az/{letter}` | jelajah alfabetis |
| `schedule` | jadwal rilis |
| `detail/{slug}` | halaman detail |
| `episode/{slug}` | **sumber video** (daftar `streams` MP4) + `download_qualities` |

Beberapa endpoint sengaja tidak dipakai:

- `recent-updates` — sudah **dihapus dari API** (membalas 404 dan tidak lagi tercantum di
  `/home`). Beranda, deep link notifikasi, dan daftar "Update Terbaru" sekarang memakai
  `ongoing`.
- `random` — API membalas `"No anime found to pick from"`,
  jadi pengacakan diambil dari katalog `popular`.
- `batch` — kuramanime tidak menyediakan batch; API membalas pesan yang menjelaskan itu.

**Kunci API katalog bersifat rahasia server.** Nilainya di-set sebagai secret Supabase
`KYORA_CATALOG_KEY` (Edge Functions → Secrets) dan, bila backend Node dipakai, sebagai env
`KYORA_CATALOG_KEY` di hosting (`.env`, tidak di-commit). APK tidak memuat kunci apa pun:

- `ApiConfig.CATALOG_BASE` = `AccountConfig.CLOUD_BASE_URL`, `CATALOG_PATH` = `/anime`
- aplikasi hanya mengirim header `x-kyora-token` (token bersama APK ↔ backend, bukan kunci katalog)
- Edge Function menambahkan `X-API-Key: KYORA_CATALOG_KEY` saat memanggil penyedia
- bila `KYORA_CATALOG_KEY` kosong, proxy membalas **503** dengan pesan jelas

Kunci sengaja **tidak ada di layar Setelan**: itu milik pengembang, bukan isian pengguna.
Nama sumber data juga tidak pernah dikirim klien maupun ditampilkan di antarmuka — semua
branding aplikasi memakai Gxyenn / VelyDocs.

**Notifikasi episode baru** dideteksi dari daftar `ongoing?page=1`: setiap item punya
`episode_slug` (mis. `kr-5231__…__episode-11`) yang dipakai sebagai penanda unik — atau
`<slug>#<episode>` bila kosong. Pemindaian `/push/scan` membandingkan penanda itu dengan state
`push_state.last_episodes` (maksimal 500 penanda terakhir) dan hanya mengirim notifikasi untuk
penanda yang belum pernah terlihat, maksimal 5 per pemindaian.

---

## Backend Kyora (Supabase)

Aplikasi **tidak** menyambung langsung ke Supabase — connection string adalah kredensial penuh
dan tidak boleh ikut di APK.

Ada **dua bentuk server dengan endpoint identik**; pilih salah satu:

| Bentuk | Berkas | Kapan dipakai |
|---|---|---|
| **Edge Function** (default) | [`supabase/functions/kyora/index.ts`](supabase/functions/kyora/index.ts) | Berjalan **di dalam project Supabase** — tanpa akun hosting tambahan, tanpa server yang tidur. Kredensial DB disuntik otomatis oleh Supabase |
| Node | [`backend/`](backend/) | Kalau memang ingin host sendiri (VPS/Railway/Fly), atau untuk menguji perubahan secara lokal |

Backend hanya dibutuhkan untuk **komentar** dan **sinkronisasi akun** (bookmark & riwayat).
Katalog anime dipanggil langsung oleh aplikasi, jadi aplikasi tetap berfungsi tanpanya.

Keduanya memakai tabel dan aturan yang sama, jadi aplikasi tidak perlu tahu mana yang dipakai.

| Endpoint | Dipakai untuk |
|---|---|
| `GET/PUT /profile` | profil pengguna (nama, avatar, username, role) |
| `GET/POST/DELETE /bookmarks` | bookmark |
| `GET/POST/DELETE /history` | riwayat tonton + posisi resume |
| `GET/POST/DELETE /comments` | komentar per episode (sudah berbentuk pohon) |
| `GET /anime/*` | **proksi katalog anime** — aplikasi tidak perlu tahu alamat/nama sumbernya |
| `GET /health` | cek koneksi database |

Tabel Supabase: `users`, `bookmarks`, `history`, `episode_comments` — semuanya di
[`backend/schema.sql`](backend/schema.sql). Autentikasi antar aplikasi↔backend memakai header
`x-kyora-token`.

### Turso (libSQL) untuk data sosial ringan — opsional

Data sosial **ringan** (inbox/chat pribadi, permintaan pertemanan, hubungan Afinitas, dan
kehadiran) dibaca-tulis jauh lebih sering daripada sisanya. Versi Node (`backend/`) bisa
menyimpannya di **Turso** supaya pool koneksi Postgres tidak cepat penuh dan query berat tetap
lancar:

- Kalau `TURSO_DATABASE_URL` **kosong** → semua tetap di Postgres, persis seperti sebelumnya.
- Kalau diisi → rute `/inbox*` dan `/feedback` membaca/menulis ke Turso. **Bentuk HTTP dan JSON
  tidak berubah sama sekali**, jadi APK tidak perlu diperbarui.
- Tabel berat/media (komentar, riwayat, bookmark, pengaturan, transaksi) **tidak** dipindah.

Langkah singkat:

```bash
cd backend
cp .env.example .env         # isi DATABASE_URL + TURSO_DATABASE_URL + TURSO_AUTH_TOKEN
npm install
node scripts/migrate-turso.mjs --dry-run   # lihat jumlah baris yang akan disalin
node scripts/migrate-turso.mjs             # salin sungguhan (idempoten, aman diulang)
node server.mjs
```

Skema Turso (tabel + indeks) dibuat otomatis saat server menyala
([`backend/turso.mjs`](backend/turso.mjs)). Penyalinan awal ada di
[`backend/scripts/migrate-turso.mjs`](backend/scripts/migrate-turso.mjs) — memakai
`INSERT … ON CONFLICT` (upsert), punya opsi `--dry-run` dan `--bersih`.

> Catatan: Edge Function (Deno) tetap memakai Postgres untuk semua rute — Turso khusus backend
> Node. Keduanya konsisten karena bentuk datanya sama.

Admin (`gxyenndev@gmail.com`) dinaikkan otomatis ke `role = 'admin'` oleh backend; hanya peran
itu yang mendapat centang biru.

**Tiga hal yang mudah salah di Supabase:**

0. **Edge Function: matikan *Enforce JWT Verification*.** Aplikasi tidak memakai JWT Supabase;
kalau verifikasi JWT dibiarkan aktif, semua permintaan ditolak `401`. Deploy dengan
`--no-verify-jwt` atau matikan di Settings fungsi.

1. **Pakai connection pooler, bukan koneksi langsung.** `db.<project-ref>.supabase.co:5432`
hanya punya record IPv6, sehingga backend di Render/Railway gagal dengan `ENETUNREACH`.
Yang dipakai: `aws-0-<region>.pooler.supabase.com:5432` dengan user `postgres.<project-ref>`.
2. **Tutup REST publiknya.** Supabase memaparkan semua tabel `public` lewat PostgREST untuk
siapa pun yang memegang anon key. Karena itu skema mengaktifkan RLS di keempat tabel,
tidak membuat policy (default menolak), dan mencabut hak `anon`/`authenticated`.

Aplikasi **tidak pernah** menyimpan satu pun kredensial database — tidak ada connection string,
password, maupun nama layanan di dalam APK, dan tidak ada di teks yang tampil ke pengguna.

### Kenapa katalog sekarang lewat backend

Dulu katalog dipanggil langsung karena endpoint penyedia masih publik dan tanpa kunci. Itu
**sudah tidak berlaku**: VelyDocs mewajibkan API key, sehingga kunci harus disimpan di server —
kunci yang tertanam di APK bisa dibaca siapa pun yang membongkar APK.

Karena itu katalog sekarang **wajib** lewat proxy `/anime/*` di backend Kyora, yang menyimpan
kunci sebagai secret `KYORA_CATALOG_KEY` dan meneruskannya sebagai header `X-API-Key`. Imbasnya
Edge Function harus sudah di-deploy (dan memang sudah). Parameter `source` tidak pernah
diteruskan, karena parameter itu kini membuat penyedia membalas 404.

Backend tetap menjadi tempat satu-satunya untuk hal yang **benar-benar sensitif**: kunci katalog
dan kredensial database tidak pernah menyentuh APK.

Detail teknisnya ada di komentar `ApiConfig` pada `data/VelyApi.kt`.

Header video (`Referer`, `User-Agent`) juga tidak ditulis di kode: API mengirimnya per episode
sebagai `stream_headers`, lalu pemutar memakainya.

---

## Catatan teknis

- **minSdk 26.** OkHttp 4.12 mereferensikan `java.time.Instant`/`Duration`; di API 26+ kelas itu
  sudah ada di platform sehingga tidak perlu *core-library desugaring* (yang tidak tersedia
  di formatter `module.toml`).
- **Tanpa `material-icons-extended`.** Ikon Material (rounded, filled) di-embed sebagai path data
  di `KyoraIcons.kt`. Pustaka ikon bawaan Compose beratnya puluhan MB dan sangat mahal saat
  dexing di perangkat.
- **Versi Compose di-pin** di `module.toml` supaya POM `material3` (yang meminta foundation 1.7.0 /
  ui 1.6.0) tidak menurunkan versi modul Compose lain.
- Subtitle: berkas MP4 dari sumber ini umumnya sudah memuat sub Indo menyatu di dalam video,
  jadi daftar subtitle bisa kosong — pemilih subtitle menampilkan penjelasan dalam kasus itu.

---

## Kredit

- **Dikembangkan oleh:** Gxyenn
- **API & dokumentasi:** [VelyDocs](https://velydocs.ai.studio)
- Aplikasi ini hanya pemutar. Seluruh video dialirkan langsung ke ExoPlayer dari server yang
  disediakan API; tidak ada konten yang di-host oleh aplikasi ini.

---

## Lisensi

Kyora adalah perangkat lunak **proprietary** milik **Gxyenn** — **seluruh hak dilindungi**
(*All Rights Reserved*). Anda boleh memasang dan memakai build resmi Kyora untuk keperluan
pribadi, tetapi **tidak boleh** menyalin, mengubah, mendistribusikan ulang, atau menjualnya
tanpa izin tertulis. Ketentuan lengkap ada di berkas [`LICENSE`](LICENSE).

Komponen pihak ketiga (mis. AndroidX, Kotlin, ExoPlayer/Media3, Coil) tetap tunduk pada lisensi
masing-masing.

