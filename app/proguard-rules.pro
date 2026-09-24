# Kyora — aturan ProGuard/R8

-keep class com.kyora.app.** { *; }
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod

# OkHttp / Okio
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Media3
-dontwarn androidx.media3.**

# Coil
-dontwarn coil.**
