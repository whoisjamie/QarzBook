# QarzBook — ProGuard / R8 rules for Google Play release
# Covers Hilt, Room, DataStore, Navigation Compose, Coroutines, JSON (backup codec)

# ---------------------------------------------------------------------------
# Hilt (Dagger)
# ---------------------------------------------------------------------------
-keep class * extends android.app.Application
-keep class androidx.hilt.navigation.compose.* { *; }
-keep class androidx.hilt.work.* { *; }
-keep class androidx.hilt.lifecycle.* { *; }
-keep class androidx.hilt.ext.* { *; }

# Hilt-generated code
-keep class * extends dagger.hilt.android.*
-keep class * extends dagger.internal.*

# Dagger annotations
-keep @interface dagger.hilt.android.*
-keep @interface dagger.*

# Do not warn about Hilt / Dagger
-dontwarn dagger.**
-dontwarn androidx.hilt.**
-dontwarn com.google.dagger.**

# ---------------------------------------------------------------------------
# Room
# ---------------------------------------------------------------------------
-keep class androidx.room.** { *; }
-keep class androidx.sqlite.db.** { *; }

# Room entities and DAOs are referenced via reflection / KSP
-keep class uz.neopulsar.qarzbook.data.db.** { *; }
-keep class uz.neopulsar.qarzbook.data.db.entity.** { *; }
-keep class uz.neopulsar.qarzbook.data.db.dao.** { *; }
-keep class uz.neopulsar.qarzbook.data.db.relation.** { *; }

-dontwarn androidx.room.**
-dontwarn androidx.sqlite.**

# Keep @Entity / @Dao annotated classes and their constructors
-keep class * extends androidx.room.Entity {}
-keepclassmembers class * {
    @androidx.room.Entity <init>(...);
    @androidx.room.Dao <init>(...);
}

# ---------------------------------------------------------------------------
# DataStore Preferences
# ---------------------------------------------------------------------------
-keep class androidx.datastore.preferences.** { *; }
-dontwarn androidx.datastore.**

# ---------------------------------------------------------------------------
# Navigation Compose
# ---------------------------------------------------------------------------
-keep class androidx.navigation.** { *; }
-dontwarn androidx.navigation.**

# ---------------------------------------------------------------------------
# Coroutines
# ---------------------------------------------------------------------------
-keep class kotlinx.coroutines.** { *; }
-dontwarn kotlinx.coroutines.**

# ---------------------------------------------------------------------------
# JSON (Gson — used in backup codec)
# ---------------------------------------------------------------------------
-keep class com.google.gson.** { *; }
-dontwarn com.google.gson.**
-keep class com.google.gson.stream.** { *; }

# Keep generic collection types used by Gson
-keep class sun.misc.Unsafe { *; }

# ---------------------------------------------------------------------------
# App classes (reflection from XML / Hilt / Intents)
# ---------------------------------------------------------------------------
-keepnames class uz.neopulsar.qarzbook.** { *; }
-keepclassmembers class uz.neopulsar.qarzbook.** {
    <init>(...);
}

# Keep enum values and their methods
-keep class * extends java.lang.Enum {
    *;
}

# Keep Parcelable creators
-keepclassmembers class * implements android.os.Parcelable {
    public static final android.os.Parcelable$Creator *;
}

# ---------------------------------------------------------------------------
# Keep attributes needed by annotations / reflection
# ---------------------------------------------------------------------------
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keepattributes SourceFile,LineNumberTable
-keepattributes Exceptions

# ---------------------------------------------------------------------------
# Suppress non-critical warnings
# ---------------------------------------------------------------------------
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.jetbrains.kotlin.**

# ---------------------------------------------------------------------------
# Assume no side effects for logging (optional, reduces APK size)
# ---------------------------------------------------------------------------
# -assumenosideeffects class android.util.Log {
#     public static int d(java.lang.String, java.lang.String);
#     public static int i(java.lang.String, java.lang.String);
#     public static int w(java.lang.String, java.lang.String);
#     public static int e(java.lang.String, java.lang.String);
# }
