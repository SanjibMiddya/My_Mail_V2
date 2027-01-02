# My Mail v2 — Glasmio 0.1.8 R8 / ProGuard Rules
-keep class io.github.neoruaa.glasmio.glass.LiquidMenuNativeField { *; }
-keep class io.github.neoruaa.glasmio.** { *; }
-dontwarn io.github.neoruaa.glasmio.**
-dontwarn com.kyant.**
-dontwarn top.yukonga.miuix.**
-dontwarn io.github.nevodev.**
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
# --- My Mail v3.2: Keep Eclipse Angus Mail & Jakarta Mail / Activation Providers ---
-keep class jakarta.mail.** { *; }
-keep class jakarta.activation.** { *; }
-keep class org.eclipse.angus.** { *; }
-keep class com.sun.mail.** { *; }
-dontwarn jakarta.mail.**
-dontwarn jakarta.activation.**
-dontwarn org.eclipse.angus.**
-dontwarn javax.security.sasl.**
-dontwarn java.beans.**
