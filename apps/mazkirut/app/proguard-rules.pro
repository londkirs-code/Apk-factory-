# Room and Compose ship their own consumer rules. Keep entity field names readable in crash logs.
-keepattributes SourceFile,LineNumberTable
-keep class com.londkirs.mazkirut.data.** { *; }

# Credential Manager finds its Play Services provider by reflection.
-if class androidx.credentials.CredentialManager
-keep class androidx.credentials.playservices.** { *; }
