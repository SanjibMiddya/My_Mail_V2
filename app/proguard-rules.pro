-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,Exceptions,SourceFile,LineNumberTable
-keepattributes RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations,RuntimeVisibleTypeAnnotations

-keep class com.mail.my.data.** { *; }

# Kyant0 Backdrop & Haze 2.1 optical refraction
-keep class com.kyant.backdrop.** { *; }
-keep interface com.kyant.backdrop.** { *; }
-keep class dev.chrisbanes.haze.** { *; }
-dontwarn com.kyant.backdrop.**
-dontwarn dev.chrisbanes.haze.**

# Compose runtime & Coroutines
-keep @androidx.compose.runtime.Immutable class * { *; }
-keep @androidx.compose.runtime.Stable class * { *; }
-keep class androidx.compose.runtime.** { *; }
-dontwarn androidx.compose.**
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keep class kotlin.Metadata { *; }
-dontwarn kotlinx.coroutines.**
