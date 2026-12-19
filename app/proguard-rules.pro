# MotorLog R8 / ProGuard Keep Rules

# Keep data models used for Kotlin Serialization (Gemini API JSON response)
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

-keepclassmembers class * {
    @kotlinx.serialization.SerialName <fields>;
    @kotlinx.serialization.Serializable <fields>;
}

-keep class com.motorlog.app.data.model.** { *; }
-keepclassmembers class com.motorlog.app.data.model.** { *; }

# Keep Room Database entities and DAOs
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**
