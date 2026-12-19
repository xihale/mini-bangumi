-keepattributes Signature
-keepattributes Exceptions
-keepattributes *Annotation*

# Repackage classes to bgm
-repackageclasses bgm

# Strip verbose/debug/info logs in release builds
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

# Lists classes and members that are not confused
-printseeds build/proguard/seeds.txt
# List the code that was removed from the apk
-printusage build/proguard/unused.txt
# Lists the mapping before and after the obfuscation
-printmapping build/proguard/mapping.txt

-dontwarn com.google.android.gms.common.annotation.NoNullnessRewrite

# Keep Compose reflection utility if referenced
-keep class androidx.compose.ui.text.platform.ReflectionUtil { *; }

# We're excluding Material 2 from the project as we're using Material 3
-dontwarn androidx.compose.material.**

-dontwarn io.ktor.network.sockets.**

# Okhttp
-dontwarn java.lang.management.**
-dontwarn javax.annotation.**
-dontwarn org.codehaus.mojo.animal_sniffer.*
-dontwarn okhttp3.internal.platform.**
-dontwarn okhttp3.internal.Util
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**