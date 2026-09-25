# Kyora — Android

Pemutar anime untuk Android, dibangun di atas **VelyDocs API** (`velydocs.ai.studio`) oleh
**Gxyenn**. Pemutar videonya **bukan** embed/WebView — video diputar langsung dengan
**ExoPlayer (Media3)**.

Project ini berformat **CodeAssist**: model project ada di `.platform/workspace.json` dan
`app/module.toml`. Tidak ada `build.gradle`.

---

## Cara build

**1. Di CodeAssist**

> ### Jangan salin-tempel ke project lama
>
> Kalau kamu sudah punya project Kyora dari zip sebelumnya, **hapus dulu foldernya**, lalu ekstrak
> zip ini sebagai project baru. Kalau isi zip ini disalin *ke atas* project lama, berkas bawaan yang
> tidak ada padanannya di zip ini akan tertinggal dan aapt2 gagal menautkannya.
>
> Yang tertinggal dan harus dihapus kalau kamu memilih menyalin ke project lama:
>
> ```
> app/src/main/res/layout/                       (Kyora memakai Compose, tanpa layout XML)
> app/src/main/res/mipmap/ic_launcher.xml
> app/src/main/res/mipmap/ic_launcher_round.xml
> ```
>
> Zip ini sudah mengirim alias `@color/primary` dan `@string/hello_world`, jadi walau ketiga
> berkas itu masih tertinggal, build tetap jalan. Tapi memulai dari folder bersih lebih rapi.

1. Ekstrak folder `kyora/` ini ke penyimpanan perangkat (folder baru, kosong).
2. Buka CodeAssist → **Open project** → pilih folder `kyora`.
3. Tunggu proses *resolve dependencies* selesai (pertama kali butuh waktu — Compose + Media3
   cukup banyak artefak, jadi sediakan koneksi yang stabil).
4. Jalankan task `assemble` → varian `debug`.

Hasil APK ada di `app/build/outputs/apk/debug/`.

**2. Di runner GitHub (paling andal, tanpa HP)**

Workflow `.github/workflows/build-apk.yml` sudah disertakan. Push project ini apa adanya
(termasuk folder `.platform/`) ke GitHub, lalu jalankan workflow dari tab **Actions**.
APK akan terbit sebagai artifact.

Ini jalur yang paling kecil kemungkinan gagalnya, karena:

- dijalankan dengan Gradle-free CodeAssist engine yang sama, tetapi di runner Linux;
- jaringan stabil, tidak ada batas kuota mobile;
- tidak ada batas heap ART di perangkat;
- tanpa perlu menyalin `.platform/caches/`.

---

## Kalau dependensi gagal diunduh

Pesan `Couldn't download from the configured repositories` di CodeAssist bisa berasal dari dua hal
yang berbeda. Urutan penanganannya:

**1. Tekan "Coba lagi" dulu.**

Ini bukan saran kosong — ini juga tes diagnostik:

- kalau daftar dependensi yang gagal **berubah atau berkurang** setelah dicoba ulang → masalahnya
  jaringan/timeout saat menarik closure yang besar (Compose + Media3 memang ratusan berkas);
- kalau dependensi yang gagal **persis sama** lagi → resolver-nya yang bermasalah, lanjut ke poin 3.

**2. Yakinkan repositori Google Maven aktif.**

Sebagian besar AndroidX hanya ada di `https://maven.google.com`, bukan Maven Central. Kalau repo itu
belum ada di daftar repositori, tambahkan lewat pengaturan Library/Repositories di CodeAssist.

**3. Soal koordinat `-android`.**

Compose/AndroidX dipublikasikan sebagai library multiplatform. Pada koordinat **root**, mis.
`androidx.compose.ui:ui:1.7.6`, AAR-nya hanya stub kosong ~283 byte tanpa `classes.jar` dan POM-nya
cuma menunjuk ke varian `-android`:

| koordinat | ukuran AAR | isi |
|---|---|---|
| `androidx.compose.ui:ui:1.7.6` | 283 B | stub kosong |
| `androidx.compose.ui:ui-android:1.7.6` | 5.031.134 B | kode sebenarnya |

`module.toml` di project ini **sudah memakai koordinat `-android`** untuk seluruh artefak Compose,
lifecycle, dan material3, supaya resolver tidak perlu membuka AAR stub sama sekali. Kalau sebelumnya
kamu memakai koordinat root, ganti ke bentuk `-android` seperti di berkas ini.

**4. Kalau masih gagal, pakai jalur runner.**

Lihat cara nomor 2 di atas (`tyron12233/CodeAssist@v1` action). Jalur ini melewati resolver di
perangkat sepenuhnya dan sudah terbukti dipakai CodeAssist sendiri untuk CI.

---

## Kenapa `module.toml` memakai koordinat root

Sempat ada percobaan mengganti seluruh artefak Compose ke varian `-android`
(mis. `androidx.compose.ui:ui-android:1.7.6`), dengan alasan bahwa AAR di koordinat root
hanya stub ~283 byte. **Itu terbukti salah di CodeAssist.**

Hasilnya: tidak ada dialog dependensi yang gagal, tetapi **seluruh classpath kosong** —
resolver tidak mengenali artefak `-android` sebagai library, jadi tidak satu pun yang masuk
classpath. Kompilasi lalu gagal serentak:

```
import androidx.compose.foundation.clickable
                                    ^ Unresolved reference 'compose'
import coil.compose.AsyncImage      ^ Unresolved reference 'coil'
import kotlinx.coroutines.launch    ^ Unresolved reference 'kotlinx'
```

Pola "semua paket eksternal tidak resolve" itu ciri khas classpath kosong, bukan ciri satu
library yang kurang. Karena itu `module.toml` kembali memakai **koordinat root**, dan resolver
yang mengikuti penunjuk root → `-android` sendiri.

Catatan penting: ini juga menunjukkan bahwa yang bermasalah **bukan Compose secara khusus**.
Yang berat adalah penelusuran pohon dependensi AndroidX yang besar. Mengganti UI ke XML Views
pun akan menempuh jalur resolver yang sama (`appcompat`, `material`, `recyclerview` sama-sama
memiliki pohon dependensi besar). Jadi kalau resolver di perangkat mentok, jalur runner di
*Cara build* nomor 2 adalah jawabannya, bukan mengganti toolkit UI.

---

## Kalau aapt2 gagal: `resource ... not found` / `failed linking`

```
error: values-night/values.xml:3: resource color/primary (aka <package>:color/primary) not found.
error: layout/activity_main.xml:7: resource string/hello_world (aka <package>:string/hello_world) not found.
error: failed linking references. / failed linking file resources.
```

**Semuanya berasal dari berkas sisa project CodeAssist bawaan**, bukan dari project ini. Project
awal punya dua berkas di path yang tidak ada padanannya di Kyora, sehingga kalau isi zip disalin
*ke atas* project lama, berkas-berkas ini tertinggal:

| Berkas sisa | Yang direferensikan | Kenapa gagal |
|---|---|---|
| `res/values-night/themes.xml` | `@color/primary` | Kyora memakai nama `kyora_primary` |
| `res/layout/activity_main.xml` | `@string/hello_world` | Kyora tidak punya layout XML sama sekali |
| `res/mipmap/ic_launcher.xml`, `ic_launcher_round.xml` | `@drawable/ic_launcher_*` | **aman**, drawable-nya ada di Kyora |

Kyora memakai skema penamaan `kyora_*` dan seluruh UI-nya Jetpack Compose, jadi resource lama itu
tidak punya target.

**Cara tercepat: mulai dari folder bersih** (lihat catatan di bagian *Cara build* di atas).

**Kalau kamu memilih menyalin ke project lama**, hapus tiga path ini:

```
app/src/main/res/layout/
app/src/main/res/mipmap/ic_launcher.xml
app/src/main/res/mipmap/ic_launcher_round.xml
```

Zip ini juga sudah bersifat defensif, jadi build **tetap jalan** walau berkas sisa itu belum
dihapus:

- `res/values-night/themes.xml` ikut dikirim → menyalin folder `res/` menimpanya;
- `colors.xml` mendefinisikan ulang `primary` + `on_primary` sebagai alias palet Kyora;
- `strings.xml` mendefinisikan ulang `hello_world`.

---

## Peringatan `targetSdk 36 enables edge-to-edge`

Ini **peringatan, bukan error** — build tetap lanjut. Untuk Kyora peringatan ini tidak berlaku,
karena inset-nya sudah ditangani secara manual:

- `MainActivity` memanggil `enableEdgeToEdge()` (yang di dalamnya menjalankan
  `WindowCompat.setDecorFitsSystemWindows(window, false)` — persis yang disarankan pesan itu);
- `HomeHeader` dan `KyoraTopBar` memakai `statusBarsPadding()`;
- `KyoraNavBar` memakai `navigationBarsPadding()`;
- bar atas dan bar bawah pemutar video juga memakai `statusBarsPadding()` /
  `navigationBarsPadding()`.

Manifest merger cuma bisa menilai dari `targetSdk`, jadi ia tidak tahu inset sudah diurus. Kalau
mau peringatannya hilang, turunkan `targetSdk` ke 35 di `app/module.toml` — tapi tidak perlu.

---

## Yang ada di dalamnya

**Layar**

| Layar | Isi |
|---|---|
| Home | Kolom pencarian, hero populer yang **bergiliran otomatis** antar 3 anime teratas, chip genre, seksi Update Terbaru / Populer / Rekomendasi |
| Browse | Kategori sebagai pil bergradien, satu **kartu unggulan** besar dari judul teratas, lalu daftar bernomor (sama seperti Jadwal) dengan badge EP kaca. Kategori Populer / Ongoing / Selesai / Terbaru / Rekomendasi / Hype / Semua, dengan paging otomatis |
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
indigo-ungu seperti versi web: **latar hitam pekat `#000000`**, kartu `hsl(225 15% 11%)`,
primary `hsl(230 70% 65%)`, accent `hsl(260 55% 65%)`.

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
