# zxing-cpp creates result objects from native code (JNI) — keep them intact.
-keep class zxingcpp.** { *; }
-keepclasseswithmembernames class * { native <methods>; }
# ZXing core is pure Java with no reflection, but keep parsed-result getters readable in stack traces.
-keep class com.google.zxing.client.result.** { *; }
-dontwarn com.google.zxing.**
