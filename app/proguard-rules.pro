# Nothing app-specific yet. The rules that matter arrive with the features:
# - keep the crash handler's entry point, since it is installed from the manifest
# - keep the update gate's JSON model if it is ever parsed reflectively

# InnerTubeX + ktor + kotlinx.serialization on the release build.
-keep class com.metrolist.innertubex.** { *; }
-keep class io.ktor.** { *; }
-dontwarn io.ktor.**
-keepattributes *Annotation*, InnerClasses, Signature, RuntimeVisibleAnnotations
-keep,includedescriptorclasses class kotlinx.serialization.** { *; }
-keepclassmembers class **$$serializer { *; }
-keepclasseswithmembers class * { kotlinx.serialization.KSerializer serializer(...); }
-dontwarn kotlinx.serialization.**
-dontwarn org.slf4j.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
