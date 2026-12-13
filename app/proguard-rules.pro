# Keep kotlinx.serialization generated serializers and models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.gunplan.app.data.**$$serializer { *; }
-keepclassmembers class com.gunplan.app.data.** {
    *** Companion;
}
-keepclasseswithmembers class com.gunplan.app.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.gunplan.app.sync.**$$serializer { *; }
-keepclassmembers class com.gunplan.app.sync.** {
    *** Companion;
}
-keepclasseswithmembers class com.gunplan.app.sync.** {
    kotlinx.serialization.KSerializer serializer(...);
}
