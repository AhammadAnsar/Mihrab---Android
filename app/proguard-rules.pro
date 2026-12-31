# Mihrab Android — R8 / ProGuard keep rules for release builds

# Preserve Room generated database & DAO implementations and entities
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**
-keep class com.example.core.database.** { *; }

# Preserve ViewModel factories and custom models used with reflection/state restoration
-keep class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}
-keepclassmembers class com.example.core.model.** { *; }

# Preserve line numbers for cleaner crash diagnostics
-keepattributes SourceFile,LineNumberTable
