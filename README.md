# Kyora — Android

Pemutar anime untuk Android, dibangun di atas **VelyDocs API** (`velydocs.ai.studio`) oleh
**Gxyenn**. Pemutar videonya **bukan** embed/WebView — video diputar langsung dengan
**ExoPlayer (Media3)**.

Project ini sekarang **full Gradle** (Android Gradle Plugin + Kotlin + Compose). Tidak ada lagi
`.platform/` maupun `module.toml` bawaan CodeAssist.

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
| Home | Kolom pencarian, hero populer yang **bergiliran otomatis** antar 3 anime teratas, chip genre, seksi Update Terbaru / Populer / Rekomendasi |
| Browse | Kategori sebagai pil aksen datar, satu **kartu unggulan** besar dari judul teratas, lalu daftar bernomor (sama seperti Jadwal) dengan badge EP kaca. Kategori Populer / Ongoing / Selesai / Terbaru / Rekomendasi / Hype / Semua, dengan paging otomatis |
| List | Layar katalog yang dibuka dari tombol "Lihat Semua" di beranda |
| Jadwal | Jadwal rilis per hari (Senin–Minggu): hari sebagai tab ber-garis bawah, baris anime dipisah garis rambut. Cari dan Browse memakai baris yang sama |
| Cari | Pencarian judul + pintasan jelajah Genre / Tipe / A–Z |
| Jelajah | Filter genre, tipe (TV/Movie/OVA/ONA/Special), dan alfabetis A–Z |
| Detail | Hero: poster di tengah dengan latar poster blur, informasi di bawah poster. Sinopsis, chip skor/status/tipe, tabel info, **genre bergeser horizontal**, daftar episode (pencarian episode, urutan Terlama/Terbaru, daftar menurun, dan tombol Lihat Semua yang menyebut keadaannya), anime terkait, rekomendasi |
| Tonton | Pemutar ExoPlayer dengan kontrol kaca, panel pengaturan popup (resolusi, kecepatan, ukuran layar, subtitle, download), dan daftar episode berbentuk baris angka yang bisa digeser |
| Favorit / Riwayat | Simpanan lokal + riwayat tonton dengan progres dan resume |
| Setelan | Kualitas default, autoplay, gestur, bersihkan cache, info aplikasi |

**Navbar**

Tiga item saja — Home, **Browse**, Jadwal — dan **hanya ikon, tanpa label teks**, supaya tidak ada
lagi tulisan yang menabrak ikon. Tab "Ongoing" dan "Populer" yang dulu terpisah sekarang jadi
pilihan kategori di dalam layar Browse. Navbar tetap tampil di Home, Browse, dan Jadwal.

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
├── MainActivity.kt            NavHost + bottom nav
├── KyoraApplication.kt        pemegang KyoraRepo
├── data/
│   ├── Models.kt              model + parser JSON defensif
│   ├── VelyApi.kt             klien VelyDocs (OkHttp, cache memori + disk)
│   └── KyoraRepo.kt           favorit, riwayat, resume, setelan
├── player/
│   └── KyoraVideoPlayer.kt    ExoPlayer + overlay kontrol kaca
└── ui/
    ├── Pager.kt               paging generik
    ├── icons/KyoraIcons.kt    ikon Material Symbols (path data di-embed)
    ├── theme/                 token warna hasil konversi dari desain web
    ├── components/            AnimeCard, chip genre, navbar, panel kaca, dsb.
    └── screens/               Home, List, Schedule, Search, Browse, Detail, Watch, Library, Settings
```

Warna tema dihitung langsung dari design token web Kyora (dark theme) sehingga paletnya
netral sinematik: **latar hitam pekat `#000000`**, permukaan grafit `#121214` tanpa semburat
biru/ungu, border `#27272A`, aksen tunggal biru `#3B82F6` + teal `#14B8A6`. Gradien neon dan
cahaya berwarna dihapus supaya tampilannya tidak terkesan "hasil AI".

---

## API yang dipakai

Semua lewat `https://velydocs.ai.studio/gxyenn/api/anime`, default `source=kuramanime`.

| Endpoint | Dipakai untuk |
|---|---|
| `recent-updates`, `ongoing`, `popular`, `recommended`, `completed`, `hype`, `anime-list` | daftar katalog |
| `search?q=` | pencarian |
| `genres`, `genre/{slug}` | filter genre |
| `type/{slug}` | filter tipe |
| `az/{letter}` | jelajah alfabetis |
| `schedule` | jadwal rilis |
| `detail/{slug}` | halaman detail |
| `episode/{slug}` | **sumber video** (daftar `streams` MP4) + `download_qualities` |

Dua endpoint sengaja tidak dipakai:

- `random` — untuk `source=kuramanime` API membalas `"No anime found to pick from"`,
  jadi pengacakan diambil dari katalog `popular`.
- `batch` — kuramanime tidak menyediakan batch; API membalas pesan yang menjelaskan itu.

**Kunci API** diisi manual oleh pemilik aplikasi di `app/src/main/kotlin/com/kyora/app/data/VelyApi.kt`
(konstanta `ApiConfig.API_KEY`).
Sengaja **tidak ada di layar Setelan**: kunci itu milik pengembang, bukan isian pengguna.
Kalau dibiarkan kosong, aplikasi tetap jalan dengan kuota publik (60 permintaan/menit);
dengan kunci whitelist, kuota jauh lebih besar. Kunci dikirim sebagai query `key` sekaligus
header `X-API-Key`.

**Sumber data** dikunci di kode (`ApiConfig.DEFAULT_SOURCE`) dan tidak bisa diganti pengguna.
Namanya juga tidak pernah ditampilkan di antarmuka — semua branding aplikasi memakai
Gxyenn / VelyDocs.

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
