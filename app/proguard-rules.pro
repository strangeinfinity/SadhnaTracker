# Keep kotlinx.serialization classes
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.sadhna.tracker.data.model.**$$serializer { *; }
-keepclassmembers class com.sadhna.tracker.data.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.sadhna.tracker.data.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
