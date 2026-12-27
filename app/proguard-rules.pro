# Keep kotlinx.serialization classes used for backup JSON
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.focusgate.app.data.repository.**$$serializer { *; }
-keepclassmembers class com.focusgate.app.data.repository.** {
    *** Companion;
}
-keepclasseswithmembers class com.focusgate.app.data.repository.** {
    kotlinx.serialization.KSerializer serializer(...);
}
