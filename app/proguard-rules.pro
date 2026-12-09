# Release-build keep rules.
#
# 1.0.16 crashed on open with:
#   kotlinx.serialization.SerializationException: Serializer for class 'wg0' is not found
#   ... SerializersKt.serializersForParameters ... FileDownloadStore.save -> restore()
# The root cause was that the kotlin serialization compiler plugin was never applied to the
# module, so no serializer was generated at all and kotlinx fell back to a reflective lookup by
# type. The plugin is applied now (app/build.gradle.kts) and the two stores name their serializers
# explicitly, but the rules below still matter: R8 sees no direct reference to the generated
# `$$serializer` from code that only names the model, so it renames or strips it and the same
# exception comes back the next time someone adds a model.

# InnerTubeX + ktor.
-keep class com.metrolist.innertubex.** { *; }
-keep class io.ktor.** { *; }
-dontwarn io.ktor.**
-keepattributes *Annotation*, InnerClasses, Signature, RuntimeVisibleAnnotations, AnnotationDefault
-dontwarn org.slf4j.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# --- kotlinx.serialization ---------------------------------------------------
# The canonical set from the kotlinx.serialization README, plus keepnames so a stack trace and a
# crash report still say QueueSnapshot instead of wg0.
-keepattributes RuntimeVisibleAnnotations, AnnotationDefault

-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> {
    static <1>$Companion Companion;
}

-if @kotlinx.serialization.Serializable class ** {
    static **$* *;
}
-keepclassmembers class <2>$<3> {
    kotlinx.serialization.KSerializer serializer(...);
}

-if @kotlinx.serialization.Serializable class ** {
    public static ** INSTANCE;
}
-keepclassmembers class <1> {
    public static <1> INSTANCE;
    kotlinx.serialization.KSerializer serializer(...);
}

-keep,includedescriptorclasses class **$$serializer { *; }
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepnames @kotlinx.serialization.Serializable class **
-keepnames class **$$serializer
-dontnote kotlinx.serialization.**
