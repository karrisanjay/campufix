# Keep all Firestore data models and their fields/annotations intact
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keep class com.example.campusfix.data.model.** { *; }
-keep class com.example.campusfix.data.repo.OfficeFeedback { *; }
-keep class com.example.campusfix.data.repo.TicketDraft { *; }

# Keep Firebase Firestore / Auth / AI Logic reflection targets
-keep class com.google.firebase.** { *; }
-dontwarn com.google.firebase.**

# Keep ZXing QR encoder
-keep class com.google.zxing.** { *; }
-dontwarn com.google.zxing.**

# Remove verbose debug logs in release builds
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}