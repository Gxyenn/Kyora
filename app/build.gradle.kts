import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.gms.google-services")
}

/**
 * Kredensial penandatanganan rilis.
 *
 * Bisa datang dari **dua tempat**, supaya build berjalan sama di mana pun:
 *
 *  1. berkas `keystore.properties` di root project (cara lokal / Codemagic) — berkas ini
 *     **tidak** di-commit (lihat `.gitignore`);
 *  2. **variabel lingkungan** (cara CI/VPS yang tidak mau menulis berkas ke dalam repo):
 *     `KYORA_KEYSTORE_FILE`, `KYORA_STORE_PASSWORD`, `KYORA_KEY_ALIAS`, `KYORA_KEY_PASSWORD`.
 *
 * Isi keystore.properties:
 *     storeFile=kyora-release.jks
 *     storePassword=…
 *     keyAlias=kyora
 *     keyPassword=…
 *
 * Kalau keduanya tidak ada, build **tetap berhasil**: APK rilis hanya tidak ditandatangani
 * (`app-release-unsigned.apk`). Sebelumnya jalur ini rapuh — satu properti yang kosong membuat
 * seluruh build gagal dengan pesan yang membingungkan, dan itu yang membuat build di VPS/CI
 * berbeda hasilnya dari build lokal.
 */
val keystorePropsFile = rootProject.file("keystore.properties")
val keystoreProps = Properties().apply {
    if (keystorePropsFile.exists()) {
        keystorePropsFile.inputStream().use { load(it) }
    }
}

/** Satu kredensial: menang `keystore.properties`, kalau kosong baru variabel lingkungan. */
fun kredensial(nama: String, env: String): String? =
    keystoreProps.getProperty(nama)?.takeIf { it.isNotBlank() }
        ?: System.getenv(env)?.takeIf { it.isNotBlank() }

val storeFileProp = kredensial("storeFile", "KYORA_KEYSTORE_FILE")
val storePassProp = kredensial("storePassword", "KYORA_STORE_PASSWORD")
val keyAliasProp = kredensial("keyAlias", "KYORA_KEY_ALIAS")
val keyPassProp = kredensial("keyPassword", "KYORA_KEY_PASSWORD")

/**
 * Benar hanya bila **keempat** kredensial lengkap **dan** berkas keystore-nya benar-benar ada.
 *
 * Pemeriksaan berkas ini yang membuat build tidak gagal ketika keystore tidak tersedia: bagian
 * penandatanganan cukup dilewati, dan `assembleRelease` tetap menghasilkan APK.
 */
val signingSiap: Boolean = run {
    val berkas = storeFileProp?.let { rootProject.file(it) }
    berkas != null && berkas.exists() &&
        storePassProp != null && keyAliasProp != null && keyPassProp != null
}

android {
    namespace = "com.kyora.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.kyora.app"
        minSdk = 26
        targetSdk = 35

        //
        // Versi bisa ditimpa dari workflow GitHub Actions tanpa mengubah berkas ini:
        //     ./gradlew assembleRelease -PkyoraVersionName=1.2 -PkyoraVersionCode=10200
        //
        // Dipakai oleh workflow "APK Rilis" yang punya isian versi. Kalau tidak diisi, nilai
        // bawaan di bawah yang dipakai.
        //
        //
        // Skema versionCode: major*10000 + minor*100 + patch.
        //    1.0.0 → 10000      1.2   → 10200      2.0 → 20000
        // Skema ini harus SAMA dengan yang dipakai Edge Function saat membaca tag rilis
        // (`/update/check`). Kalau berbeda, aplikasi akan mengira ada pembaruan terus-menerus.
        //
        versionCode = providers.gradleProperty("kyoraVersionCode").orNull?.toIntOrNull() ?: 29211
        versionName = providers.gradleProperty("kyoraVersionName").orNull ?: "2.92.11"

        // Alamat server Kyora (VPS). Isi variabel KYORA_BACKEND_URL, contoh https://domain-kamu.com/functions/v1/kyora
        val backendUrl = (System.getenv("KYORA_BACKEND_URL")?.trim()?.trimEnd('/'))
            ?.takeIf { it.matches(Regex("https?://[A-Za-z0-9._:/-]+")) }
            ?: ""
        buildConfigField("String", "KYORA_BACKEND_URL", "\"$backendUrl\"")
    }

    signingConfigs {
        create("release") {
            if (signingSiap) {
                storeFile = rootProject.file(storeFileProp!!)
                storePassword = storePassProp
                keyAlias = keyAliasProp
                keyPassword = keyPassProp
            }
        }
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
            //
            // PENTING untuk Google Sign-In.
            //
            // Secara bawaan Gradle menandatangani debug dengan `~/.android/debug.keystore`.
            // Di runner CI, berkas itu tidak ada sehingga dibuat baru **setiap kali build**,
            // artinya SHA-1 APK debug berubah-ubah tiap run — dan Google hanya mengenali SHA-1
            // yang terdaftar, jadi login akan gagal dengan "tidak ada akun Google".
            //
            // Karena itu, kalau keystore rilis tersedia, APK debug ikut ditandatangani dengan
            // kunci itu. Hasilnya: satu SHA-1 saja yang perlu didaftarkan (lihat
            // AccountConfig.RELEASE_SHA1), dan APK debug dari CI langsung bisa dipakai tes login.
            //
            // Catatan: APK debug lama (yang bertanda tangan debug.keystore) harus di-uninstall
            // dulu karena tanda tangannya berbeda.
            if (signingSiap) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
        release {
            //
            // R8 aktif: menyusutkan kode + sumber daya. Inilah yang membuat APK rilis jauh lebih
            // kecil dan aplikasinya lebih cepat dibuka dibanding APK debug.
            //
            // `isShrinkResources` hanya bekerja kalau `isMinifyEnabled` juga aktif — keduanya
            // harus menyala bersamaan.
            //
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                // `-optimize` mengaktifkan optimasi lanjutan (inlining, penghapusan kelas mati,
                // penyederhanaan enum) — hasilnya lebih kecil daripada profil bawaan biasa.
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            // Hanya tanda tangani kalau kredensialnya benar-benar ada. Kalau tidak, Gradle
            // menghasilkan `app-release-unsigned.apk` — build tetap sukses di mana pun.
            if (signingSiap) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        // Aplikasi membaca versinya sendiri (BuildConfig.VERSION_CODE) untuk memeriksa pembaruan.
        buildConfig = true
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
        // Berkas debug/versi yang tidak dipakai aplikasi hanya menambah ukuran.
        resources.excludes += "/META-INF/*.version"
        resources.excludes += "/META-INF/*.kotlin_module"
        resources.excludes += "/META-INF/com/android/build/gradle/**"
        resources.excludes += "DebugProbesKt.bin"
        resources.excludes += "kotlin-tooling-metadata.json"
    }
}

dependencies {
    // Compose BOM menyamakan versi seluruh artefak Compose.
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))

    implementation("androidx.core:core-ktx:1.15.0")
    // QRIS Premium (QR bernominal digambar di perangkat).
    implementation("com.google.zxing:core:3.5.3")
    implementation("androidx.activity:activity-compose:1.9.3")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.foundation:foundation-layout")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-ripple")

    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.navigation:navigation-compose:2.8.5")

    implementation("androidx.media3:media3-exoplayer:1.5.1")
    implementation("androidx.media3:media3-exoplayer-hls:1.5.1")
    implementation("androidx.media3:media3-ui:1.5.1")
    implementation("androidx.media3:media3-datasource-okhttp:1.5.1")

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("io.coil-kt:coil-compose:2.7.0")
    // GIF beranimasi untuk background profil.
    implementation("io.coil-kt:coil-gif:2.7.0")
    implementation("io.coil-kt:coil-video:2.7.0")

    // Notifikasi push (Firebase Cloud Messaging) — kabar episode baru & rilis aplikasi.
    implementation("com.google.firebase:firebase-messaging:24.1.0")

    // Login Google lewat Google Account Picker (Credential Manager API).
    // credentials → API inti; credentials-play-services-auth → jembatan ke Google Play Services;
    // googleid → tipe kredensial ID token Google + parser JWT-nya.
    implementation("androidx.credentials:credentials:1.5.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.5.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")
}
