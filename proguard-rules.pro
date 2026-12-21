-allowaccessmodification
-dontusemixedcaseclassnames
-keepattributes *Annotation*

-keep public class app.wishlist.md3.MainActivity {
    public void <init>();
    protected void onCreate(android.os.Bundle);
    protected void onDestroy();
    public void onConfigurationChanged(android.content.res.Configuration);
    public void onBackPressed();
}

-dontwarn android.window.**
-dontwarn android.graphics.**
-dontwarn android.view.**
-dontwarn android.content.**
