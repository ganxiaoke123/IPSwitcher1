# Add project specific ProGuard rules here.
-keep class com.ipswitcher.app.** { *; }
-keepclassmembers class * {
    public <init>(android.content.Context);
}
