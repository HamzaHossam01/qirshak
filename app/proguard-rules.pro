# Masrofi ProGuard / R8 Rules
-keepattributes SourceFile,LineNumberTable,*Annotation*,Signature,InnerClasses,EnclosingMethod

# Room Entities, DAOs, and Database
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keepclassmembers class * {
    @androidx.room.TypeConverter <methods>;
}

# Moshi Codegen & Models
-keep @com.squareup.moshi.JsonClass class * { *; }
-keepclassmembers class * {
    @com.squareup.moshi.Json <fields>;
}

# Retrofit & OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**
-keepattributes Exceptions
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}

# Koin
-keep class org.koin.** { *; }
-dontwarn org.koin.**

# SQLCipher: native library reached from Java through JNI
-keep class net.zetetic.database.sqlcipher.** { *; }
-keep class net.zetetic.database.** { *; }
-dontwarn net.zetetic.database.**

# Tesseract4Android (the only OCR engine in the app; Vosk and ML Kit are not dependencies)
-keep class com.googlecode.tesseract.** { *; }
-keep class com.googlecode.leptonica.** { *; }
-dontwarn com.googlecode.tesseract.**

# Masrofi Domain, Parsers, and Backup DTOs
-keep class com.qirshak.app.data.local.entity.** { *; }
-keep class com.qirshak.app.data.remote.dto.** { *; }
-keep class com.qirshak.app.domain.model.** { *; }
-keep class com.qirshak.app.domain.parser.** { *; }

# Strip verbose debug logs in release builds
-assumenosideeffects class android.util.Log {
    public static int d(...);
    public static int v(...);
    public static int i(...);
}

# PDFBox has an optional JPEG2000 decoder (com.gemalto.jp2) that is not shipped with it.
# Qirshak only reads text out of statement PDFs and never decodes JPX images, so the class
# is never loaded: R8 is told not to fail the build for the missing reference.
-dontwarn com.gemalto.jp2.**
