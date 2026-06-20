-dontwarn com.google.errorprone.annotations.**

# Keep serialization
-keepattributes *Annotation*,InnerClasses,Signature,EnclosingMethod
-keep class kotlinx.serialization.** { *; }
-keepclassmembers class kotlinx.serialization.** { *; }
-keepclassmembers class * {
    @kotlinx.serialization.Serializable *;
    @kotlinx.serialization.SerialName *;
}
-keep class com.promptplay.app.data.** { *; }
-keep class com.promptplay.app.domain.model.** { *; }
-keep class com.promptplay.app.navigation.** { *; }

# Keep serializer companion objects/methods
-keepclassmembers class * {
    *** Companion;
    *** $serializer;
}
-keep class * implements kotlinx.serialization.KSerializer {
    public <init>(...);
}

# Ktor
-keep class io.ktor.** { *; }
-keep class io.ktor.client.engine.** { *; }
-dontwarn io.ktor.**
-keepclassmembers class io.ktor.** { volatile <fields>; }
-keep class io.ktor.serialization.** { *; }

# Filament JNI
-keep class com.google.android.filament.** { *; }
-keep class com.google.android.filament.gltfio.** { *; }
-dontwarn com.google.android.filament.**

# Duktape JNI
-keep class com.squareup.duktape.** { *; }
-dontwarn com.squareup.duktape.**

# Coil 3
-keep class coil3.** { *; }
-dontwarn coil3.**
