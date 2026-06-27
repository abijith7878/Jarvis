# Add project specific ProGuard rules here.
-keepattributes *Annotation*
-keep class com.godcutlate.jarvis.** { *; }
-keep class okhttp3.** { *; }
-dontwarn okhttp3.**
-dontwarn javax.annotation.**
