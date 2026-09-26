import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

/**
 * Kredensial penandatanganan rilis.
 *
 * Dibaca dari `keystore.properties` di root project — berkas itu **tidak** di-commit
 * (lihat `.gitignore`). Kalau berkasnya tidak ada (mis. di CI yang hanya build debug), bagian
 * penandatanganan dilewati dan build tetap jalan.
 *
 * Isi keystore.properties:
 *     storeFile=../kyora-release.jks
 *     storePassword=…
 *     keyAlias=kyora
 *     keyPassword=…
 */
val keystorePropsFile = rootProject.file("keystore.properties")
val keystoreProps = Properties().apply {
    if (keystorePropsFile.exists()) {
        keystorePropsFile.inputStream().use { load(it) }
    }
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
        versionCode = providers.gradleProperty("kyoraVersionCode").orNull?.toIntOrNull() ?: 10800
        versionName = providers.gradleProperty("kyoraVersionName").orNull ?: "1.8"
    }

    signingConfigs {
        create("release") {
            if (keystorePropsFile.exists()) {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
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
            if (keystorePropsFile.exists()) {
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
            // Hanya tanda tangani kalau kredensialnya benar-benar ada.
            if (keystorePropsFile.exists()) {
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
    implementation("androidx.media3:media3-ui:1.5.1")
    // Sesi media: dipakai layanan pemutaran latar depan (mode popup) supaya Android tidak
    // menghentikan video begitu aplikasi ditinggalkan, plus notifikasi putar/jeda.
    implementation("androidx.media3:media3-session:1.5.1")
    implementation("androidx.media3:media3-datasource-okhttp:1.5.1")

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("io.coil-kt:coil-compose:2.7.0")

    // Login Google lewat Google Account Picker (Credential Manager API).
    // credentials → API inti; credentials-play-services-auth → jembatan ke Google Play Services;
    // googleid → tipe kredensial ID token Google + parser JWT-nya.
    implementation("androidx.credentials:credentials:1.3.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.3.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.0")
}
