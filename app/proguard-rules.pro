# Foysal Glory R8 / ProGuard hardening rules

# Strip verbose, debug, info & warning logs in release builds
-assumenosideeffects class android.util.Log {
    public static int d(...);
    public static int v(...);
    public static int i(...);
    public static int w(...);
}

# Remove original source filenames and debug metadata
-renamesourcefileattribute ""
-repackageclasses 'o'
-allowaccessmodification

# Keep annotations and @Keep data models (required for Firestore serialization)
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,JavascriptInterface
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers @androidx.annotation.Keep class * { *; }
-keep @com.google.firebase.firestore.IgnoreExtraProperties class * { *; }
-keepclassmembers @com.google.firebase.firestore.IgnoreExtraProperties class * { *; }

# Keep Kotlin coroutines metadata safely
-keepclassmembers class kotlinx.coroutines.** { *; }
-dontwarn kotlinx.coroutines.**

# Keep Firebase Auth / Firestore / Credential Manager safely
-dontwarn com.google.firebase.**
-dontwarn androidx.credentials.**
-dontwarn com.google.android.libraries.identity.googleid.**

# Keep OkHttp / Okio internal classes intact
-dontwarn okhttp3.**
-dontwarn okio.**
-keepnames class okhttp3.internal.publicsuffix.PublicSuffixDatabase

# Keep Compose ViewModel constructors
-keepclassmembers class * extends androidx.lifecycle.AndroidViewModel {
    public <init>(android.app.Application);
}
