# Safe size optimization: keep all admin, Firebase, and runtime classes without obfuscation.
# Only unused icon classes from material-icons-extended are stripped.
-dontobfuscate
-dontoptimize
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,SourceFile,LineNumberTable

-keep class com.example.admin.** { *; }
-keep class com.google.** { *; }
-keep class kotlin.** { *; }
-keep class kotlinx.** { *; }
-keep class coil.** { *; }
-keep class okhttp3.** { *; }
-keep class okio.** { *; }
-keep class androidx.credentials.** { *; }
-keep class androidx.navigation.** { *; }
-keep class androidx.lifecycle.** { *; }
-keep class androidx.activity.** { *; }
-keep class androidx.fragment.** { *; }
-keep class androidx.core.** { *; }
-keep class androidx.compose.ui.** { *; }
-keep class androidx.compose.runtime.** { *; }
-keep class androidx.compose.foundation.** { *; }
-keep class androidx.compose.animation.** { *; }
-keep class androidx.compose.material3.** { *; }
-keep class androidx.compose.material.ripple.** { *; }
-keep class androidx.compose.material.icons.Icons { *; }
-keep class androidx.compose.material.icons.Icons$* { *; }
-keep class * extends androidx.lifecycle.ViewModel { *; }
-keep class * implements android.os.Parcelable { *; }
-keepclassmembers class * {
    @com.google.firebase.firestore.DocumentId <fields>;
    @com.google.firebase.firestore.ServerTimestamp <fields>;
}
-dontwarn kotlin.**
-dontwarn org.slf4j.**
-dontwarn java.lang.instrument.**
-dontwarn javax.annotation.**
-dontwarn com.google.errorprone.**
