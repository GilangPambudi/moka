# youtubedl-android reads JSON with Jackson through reflection.
-keep class com.yausername.** { *; }
-keep class com.fasterxml.jackson.** { *; }
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-dontwarn com.fasterxml.jackson.**
-dontwarn org.apache.commons.**
-dontwarn java.beans.**
-keep @kotlinx.serialization.Serializable class dev.pambudi.moka.data.** { *; }
-keep class * extends androidx.room.RoomDatabase { <init>(); }
