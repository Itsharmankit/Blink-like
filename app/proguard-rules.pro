# ML Kit loads its face detector by class name (registrars listed in the manifest).
# R8 can't see that, so without these rules it strips them and the app crashes on start.
-keep class * implements com.google.firebase.components.ComponentRegistrar { <init>(); }
-keep class com.google.mlkit.** { *; }
