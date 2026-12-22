# JobPilot ProGuard rules
-keepattributes *Annotation*
-keepattributes Signature
-keepattributes InnerClasses
-keep class kotlinx.serialization.** { *; }
-keep class com.jobpilot.app.data.model.** { *; }
