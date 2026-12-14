# Add project specific ProGuard rules here.

# The launcher and its game activities are entry points (manifest, native glue, reflection done by
# the Java engine). Keep them whole so an R8 release cannot rename or remove anything Horizon needs.
-keep class com.domrei.launcher.** { *; }

# androidx.security:security-crypto pulls in Google Tink, whose classes reference annotation-only
# types that are not on the runtime classpath. They are safe to ignore.
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**
-dontwarn javax.annotation.concurrent.**
