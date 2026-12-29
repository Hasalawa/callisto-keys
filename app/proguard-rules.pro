# Keep Hilt & IME service classes cleanly
-keep class com.callisto.keys.keyboard.service.CallistoKeyboardService { *; }
-keep class androidx.core.content.FileProvider { *; }
-keepclassmembers class * extends androidx.room.RoomDatabase { *; }
-keepattributes *Annotation*

# Strip verbose/debug/info Android Log calls in release builds
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
