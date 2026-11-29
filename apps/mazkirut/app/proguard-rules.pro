# Room and Compose ship their own consumer rules. Keep entity field names readable in crash logs.
-keepattributes SourceFile,LineNumberTable
-keep class com.londkirs.mazkirut.data.** { *; }

# The speech engine's native code reads these classes and fields by name.
-keep class com.k2fsa.sherpa.onnx.** { *; }
