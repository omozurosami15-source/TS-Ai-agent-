# TS Agent release rules: keep what must keep its names at run time.
# Firebase, ZXing and Media3 ship their own rules.
-keep class com.tsagent.app.** { *; }
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-dontwarn javax.annotation.**
