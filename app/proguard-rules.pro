# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile

# Moshi / Retrofit JSON DTOs & Generated Adapters
-keepclassmembers,allowobfuscation class * {
    @com.squareup.moshi.Json *;
}
-keep @com.squareup.moshi.JsonClass class * { *; }
-keep class *JsonAdapter {
    public <init>(com.squareup.moshi.Moshi);
}
-keep class com.example.data.remote.** { *; }
-keep interface com.example.data.remote.* { *; }
-keep class com.example.domain.** { *; }

# Room Entities, DAOs, and Database
-keep class com.example.data.* { *; }
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }
-dontwarn androidx.room.**

# Manifest Components & BuildConfig
-keep class com.example.HidayatApplication { *; }
-keep class com.example.MainActivity { *; }
-keep class com.example.BuildConfig { *; }
-keep class com.example.ui.AdhanAlertActivity { *; }
-keep class com.example.service.** { *; }
-keep class com.example.notifications.** { *; }
-keep class com.example.widget.** { *; }

# Kotlin Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-dontwarn kotlinx.coroutines.flow.**

# Retrofit / OkHttp / Coil / AndroidX Media3
-dontwarn retrofit2.**
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn coil.**
-dontwarn androidx.media3.**


