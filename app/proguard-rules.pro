# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Keep model classes intact for Firestore toObject() reflection & @PropertyName/@Keep
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*
-keep class com.example.model.** { *; }
-keepclassmembers class com.example.model.** { *; }

# Keep enum values intact for safeEnum serialization
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Keep @Keep-annotated classes & members intact
-keep @androidx.annotation.Keep class * { *; }

# Keep Room database entities/DAOs/converters safe while letting R8 shrink LocalMarketplaceRepository & helpers
-keep class com.example.data.local.TradePostDatabase { *; }
-keep class com.example.data.local.TradePostDao { *; }
-keep class com.example.data.local.RoomTypeConverters { *; }
-keep class com.example.data.local.*Entity { *; }
-keep class * extends androidx.room.RoomDatabase

# Preserve line numbers for clean release stack traces
-keepattributes SourceFile,LineNumberTable
