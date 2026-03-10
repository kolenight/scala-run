# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.

# Keep MapKit classes
-keep class com.yandex.** { *; }
-dontwarn com.yandex.**

# Keep Room entities
-keep class com.runsocial.app.data.local.entity.** { *; }

# Keep serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep data classes
-keep class com.runsocial.app.data.remote.dto.** { *; }
-keep class com.runsocial.app.domain.model.** { *; }
