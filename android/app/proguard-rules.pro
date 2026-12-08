# Go mobile resolves these classes and callback methods across JNI.
-keep class go.** { *; }
-keep class libv2ray.** { *; }
-keep class * implements libv2ray.CoreCallbackHandler { *; }
-keepattributes Signature,InnerClasses,EnclosingMethod
