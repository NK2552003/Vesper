# Vesper release ProGuard / R8 optimization rules

# Keep line numbers for clean release stack traces
-keepattributes SourceFile,LineNumberTable

# Jetpack Media3 (ExoPlayer, HLS, RTSP, MediaSession)
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

# Room local database entities & generated DAOs
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }

# Keep MediaSessionService entry point declared in AndroidManifest.xml
-keep class com.example.playback.VesperPlaybackService { *; }
