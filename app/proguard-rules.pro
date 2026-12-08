# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile

# Gson builds the AlAdhan DTOs by reflection, so keep their fields and the
# generic signatures (AlAdhanResponse<T>) intact.
-keepattributes Signature, *Annotation*
-keep class com.reyaz.islamiccalendar.data.remote.dto.** { *; }

# Keep readable stack traces in crash reports.
-keepattributes SourceFile,LineNumberTable
