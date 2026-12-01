# Room
-keep class * extends androidx.room.RoomDatabase
-keep class * implements androidx.room.RoomDatabase
-keepclassmembers class * {
    @androidx.room.* *;
}

# Hilt
-keep class dagger.hilt.** { *; }
-keep class * extends dagger.hilt.android.HiltAndroidApp
-keep class * extends dagger.hilt.android.HiltApplication

# Kotlinx Serialization
-keep class kotlinx.serialization.** { *; }
-keep class * implements kotlinx.serialization.KSerializer

# Compose
-keep class androidx.compose.** { *; }

# App classes
-keep class com.voicenotes.app.** { *; }