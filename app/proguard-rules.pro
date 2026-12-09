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

# The AlAdhan DTOs are decoded with kotlinx.serialization (generated serializers,
# covered by the library's bundled R8 rules). The converter looks serializers up
# from Retrofit's reflected return types, so keep generic signatures.
-keepattributes Signature, *Annotation*, InnerClasses

# Keep readable stack traces in crash reports.
-keepattributes SourceFile,LineNumberTable
