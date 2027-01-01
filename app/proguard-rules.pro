# My Mail v2 — Glasmio 0.1.8 R8 / ProGuard Rules
-keep class io.github.neoruaa.glasmio.glass.LiquidMenuNativeField { *; }
-keep class io.github.neoruaa.glasmio.** { *; }
-dontwarn io.github.neoruaa.glasmio.**
-dontwarn com.kyant.**
-dontwarn top.yukonga.miuix.**
-dontwarn io.github.nevodev.**
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
