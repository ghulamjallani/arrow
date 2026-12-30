# Keep Room entities, DAOs, and generated database implementations
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keepclassmembers class * {
    @androidx.room.* <methods>;
}

# Keep Kotlin Compose metadata
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-keep class androidx.navigation.** { *; }

# Keep AdMob / Billing metadata references when SDKs are activated
-keep public class com.google.android.gms.ads.** { public *; }
-keep public class com.android.billingclient.** { public *; }

# Strip debug logs in release builds
-assumenosideeffects class android.util.Log {
    public static int d(...);
    public static int v(...);
}
