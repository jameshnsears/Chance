# Kotlinx.serialization
# Keep the generated serializers for the app's @Serializable data classes.
-keep,includedescriptorclasses class com.github.jameshnsears.chance.**$serializer { *; }
-keepclassmembers class com.github.jameshnsears.chance.** {
    *** Companion;
}
-keepclasseswithmembers class com.github.jameshnsears.chance.** {
    kotlinx.serialization.KSerializer serializer(...);
}
