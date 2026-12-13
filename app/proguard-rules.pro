# Keep Hilt & IME service classes cleanly
-keep class com.callisto.keys.keyboard.service.CallistoKeyboardService { *; }
-keep class androidx.core.content.FileProvider { *; }
-keepclassmembers class * extends androidx.room.RoomDatabase { *; }
-keepattributes *Annotation*
