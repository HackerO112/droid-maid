# Room rules
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-dontwarn androidx.room.paging.**

# Coroutines rules
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}

# Shizuku binder & AIDL
-keep class rikka.shizuku.** { *; }
-keep class moe.shizuku.** { *; }
-dontwarn rikka.shizuku.**
-dontwarn moe.shizuku.**

# WorkManager & ProfileInstaller
-keep class androidx.work.** { *; }
-keep class androidx.profileinstaller.** { *; }

# Keep app entry points & services referenced in Manifest
-keep class com.freedroid.maid.DroidMaidApp
-keep class com.freedroid.maid.MainActivity
-keep class com.freedroid.maid.service.** { *; }
-keep class com.freedroid.maid.worker.** { *; }
