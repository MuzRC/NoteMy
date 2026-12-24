# ============================================================
# NoteMy ProGuard / R8 Rules (Keselamatan & Pengoptimuman)
# ============================================================

# 1. Buang log debug/verbose/info dalam binaan Release supaya tiada
#    kandungan fail kod, URI, atau data sensitif terdedah pada logcat.
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

# 2. Kekalkan kaedah JavascriptInterface (untuk LivePreview WebView Fasa 3)
-keepattributes *Annotation*
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# 3. Kekalkan kelas model asas jika digunakan bersama parcel/reflection
-keep class com.muzrc.notemy.model.** { *; }
