# Kyora — aturan ProGuard/R8
#
# Dipakai hanya untuk build **release** (R8 aktif). Semakin sedikit aturan yang dibutuhkan,
# semakin kecil APK-nya, jadi daftar ini sengaja dirapikan: hanya hal yang benar-benar dibaca
# lewat refleksi atau dipanggil sistem yang dijaga.

# ── Atribut yang harus dipertahankan ────────────────────────────────────────────────────────
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod

# ── Kode Kyora sendiri ──────────────────────────────────────────────────────────────────────
# Model (Anime, User, Comment, …) hanya diurai manual, tanpa refleksi. Tetap dijaga supaya
# perubahan kecil di masa depan tidak diam-diam merusak serialisasi JSON.
-keep class com.kyora.app.data.** { *; }
-keep class com.kyora.app.KyoraApplication { *; }

# ── Kotlin ──────────────────────────────────────────────────────────────────────────────────
-dontwarn kotlin.**
-dontwarn kotlinx.**
-keepclassmembers class kotlin.Metadata { public <methods>; }

# ── OkHttp / Okio ───────────────────────────────────────────────────────────────────────────
# OkHttp membawa aturan sendiri, tetapi sebagian rujukan platform opsional tetap perlu
# dibungkam agar R8 tidak berhenti karena kelas yang memang tidak ada di Android.
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# ── Media3 / ExoPlayer ──────────────────────────────────────────────────────────────────────
-dontwarn androidx.media3.**

# ── Coil ────────────────────────────────────────────────────────────────────────────────────
-dontwarn coil.**

# ── Google Sign-In (Credential Manager) ─────────────────────────────────────────────────────
# GoogleIdTokenCredential diurai dari data kredensial, jadi namanya harus tetap utuh.
-keep class com.google.android.libraries.identity.googleid.** { *; }
-keep class androidx.credentials.** { *; }
-dontwarn androidx.credentials.**

# ── Compose ─────────────────────────────────────────────────────────────────────────────────
# Composable yang dipanggil dari kode lain tidak boleh dihapus/diubah namanya.
-keepclassmembers class * {
    @androidx.compose.runtime.Composable <methods>;
}
-keep class androidx.credentials.playservices.** { *; }
-keep class com.google.android.gms.auth.api.identity.** { *; }
-keep class * extends androidx.credentials.CredentialProvider { *; }
