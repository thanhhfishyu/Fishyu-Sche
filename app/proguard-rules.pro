# Add project specific ProGuard rules here.
-keepclassmembers class * {
    @androidx.room.Entity <fields>;
}
-keepattributes Signature,InnerClasses,EnclosingMethod
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}
