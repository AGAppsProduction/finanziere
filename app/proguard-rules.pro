# Add project specific ProGuard rules here.
# By default, the flags in this file are appended to flags specified
# in H:\Work\_env\android-sdk-windows/tools/proguard/proguard-android.txt
# You can edit the include path and order by changing the proguardFiles
# directive in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# Add any project specific keep options here:

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

-keep class com.woxthebox.draglistview.** { *; }

# ---- Finanziere release rules (R8 shrinking and obfuscation) ----
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod, SourceFile, LineNumberTable
-renamesourcefileattribute SourceFile

# The database mapper (com.agappsproduction.finanziere.orb) reads entity fields and javax.persistence annotations by reflection,
# and entities are also instantiated by class.
-keep @javax.persistence.Table class * { *; }
-keep @javax.persistence.Entity class * { *; }
-keep class com.agappsproduction.finanziere.model.** { *; }
-keep class com.agappsproduction.finanziere.orb.** { *; }
-keep class javax.persistence.** { *; }

# Database columns and backup use enum names.
-keepclassmembers enum * { public static **[] values(); public static ** valueOf(java.lang.String); *; }

# EventBus subscribers
-keepclassmembers class * { @org.greenrobot.eventbus.Subscribe <methods>; }
-keep enum org.greenrobot.eventbus.ThreadMode { *; }

# Google API client (Drive) reads @Key fields by reflection
-keepclassmembers class * { @com.google.api.client.util.Key <fields>; }
-keepclassmembers class * { @com.google.api.client.util.Value <fields>; }
-keep class com.google.api.services.drive.** { *; }
# error replies of Google APIs are parsed by reflection
-keep class com.google.api.client.googleapis.json.** { *; }
-keep class com.google.api.client.json.** { *; }
-dontwarn com.google.api.client.**
-dontwarn org.apache.http.**
-dontwarn javax.annotation.**
-dontwarn org.joda.convert.**
-dontwarn sun.misc.Unsafe

# Vendored libraries that use reflection or resource lookups by name
-keep class org.joda.** { *; }
-keep class com.google.ical.** { *; }
-keep class org.achartengine.** { *; }

# Widgets are looked up by the class name stored in the system
-keep class * extends android.appwidget.AppWidgetProvider { *; }
-keep class * extends android.content.BroadcastReceiver { *; }

# AndroidAnnotations generated subclasses (Foo_) are referenced from the manifest and by name
-keep class **_ { *; }

# OkHttp can use these optional TLS providers when they are on the classpath; they are not bundled
-dontwarn org.bouncycastle.jsse.BCSSLParameters
-dontwarn org.bouncycastle.jsse.BCSSLSocket
-dontwarn org.bouncycastle.jsse.provider.BouncyCastleJsseProvider
-dontwarn org.conscrypt.Conscrypt$Version
-dontwarn org.conscrypt.Conscrypt
-dontwarn org.conscrypt.ConscryptHostnameVerifier
-dontwarn org.openjsse.javax.net.ssl.SSLParameters
-dontwarn org.openjsse.javax.net.ssl.SSLSocket
-dontwarn org.openjsse.net.ssl.OpenJSSE
