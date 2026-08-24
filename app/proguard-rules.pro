# Default ProGuard rules for the app module.
#
# Room and the Android Gradle Plugin already ship consumer ProGuard rules, so
# this file only needs project-specific additions as they arise.

# Keep Room entity/DAO names out of obfuscation-related surprises.
-keep class com.storehelper.data.** { *; }
