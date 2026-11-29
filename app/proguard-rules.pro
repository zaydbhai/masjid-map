# Release R8 / ProGuard keep rules for Masjid Map

# Keep Kotlin reflection metadata used by Moshi KotlinJsonAdapterFactory
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,SourceFile,LineNumberTable
-keep class kotlin.Metadata { *; }

# Moshi & KotlinJsonAdapterFactory
-keep class com.squareup.moshi.** { *; }
-keepclassmembers class * {
    @com.squareup.moshi.Json <fields>;
    @com.squareup.moshi.FromJson <methods>;
    @com.squareup.moshi.ToJson <methods>;
}

# Domain and Data network/persistence models serialized via Moshi or Android components
-keep class com.example.data.** { *; }
-keep class com.example.domain.** { *; }

# Retrofit & OkHttp
-dontwarn retrofit2.**
-keepattributes Exceptions
-keepclasseswithmembers interface * {
    @retrofit2.http.* <methods>;
}
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}
-dontwarn okhttp3.**
-dontwarn okio.**

# OSMDroid map views, tile writers & SQLite tile cache
-keep class org.osmdroid.** { *; }
-dontwarn org.osmdroid.**

# AndroidX Glance Widgets
-keep class androidx.glance.** { *; }
