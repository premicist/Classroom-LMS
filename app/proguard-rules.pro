# Classroom LMS — release R8 / ProGuard rules
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Kotlin
-dontwarn kotlin.**
-keep class kotlin.Metadata { *; }

# Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}

# Jetpack Compose
-dontwarn androidx.compose.**

# Room
-keep class * extends androidx.room.RoomDatabase

# SQLCipher
-keep class net.zetetic.database.** { *; }
-dontwarn net.zetetic.database.**
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# Moshi
-keep @com.squareup.moshi.JsonClass class * { *; }
-keepclassmembers class * {
    @com.squareup.moshi.Json <fields>;
}
-keepclassmembers class * {
    @com.squareup.moshi.FromJson <methods>;
    @com.squareup.moshi.ToJson <methods>;
}
-dontwarn com.squareup.moshi.**

# OkHttp / Retrofit
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**
-keepattributes Signature
-keepattributes *Annotation*
-keep class retrofit2.** { *; }
-keepclasseswithmembers class * {
    @retrofit2.http.* <methods>;
}

# Firebase & Play Services (rely on AAR consumer ProGuard rules)
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**

# App domain entities (Room + Moshi / backup JSON)
-keep class com.aistudio.classroomlms.data.entity.** { *; }

# Enums used in DB converters
-keepclassmembers enum com.aistudio.classroomlms.data.entity.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Parcelable
-keepclassmembers class * implements android.os.Parcelable {
    public static final ** CREATOR;
}

# Hilt
-dontwarn dagger.hilt.**

