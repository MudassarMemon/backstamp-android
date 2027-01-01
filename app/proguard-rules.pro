# Backstamp release shrinking.
-keepattributes *Annotation*, InnerClasses, Signature, EnclosingMethod
-keep class com.backstamp.app.BackstampApplication { *; }
-keep class com.backstamp.app.MainActivity { *; }

# EXIF rewrite uses AndroidX ExifInterface attribute names.
-keep class androidx.exifinterface.media.ExifInterface { *; }

# CameraX binds lifecycle use cases by generated adapters.
-keep class androidx.camera.** { *; }
-dontwarn androidx.camera.**

# DataStore Preferences is reflective around serializer/protobuf internals.
-keep class androidx.datastore.** { *; }
-keepclassmembers class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite {
    <fields>;
}

# Navigation Compose restores destinations by route names.
-keep class androidx.navigation.** { *; }

# Coil decode path.
-keep class coil.** { *; }
-dontwarn coil.**

# Keep Kotlin metadata used by coroutines and Compose.
-keep class kotlin.Metadata { *; }
-dontwarn kotlinx.**
