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

# --- Equilibrio: reglas para R8 ---

# Modelos y entidades que pueden llegar a usarse por reflexión
# (Firestore, Room, widgets) y cuyo coste de mantener es mínimo.
-keep class com.equilibrio.model.** { *; }
-keep class com.equilibrio.data.db.** { *; }

# WorkManager instancia los workers por nombre de clase desde su base de datos.
-keep class * extends androidx.work.ListenableWorker { *; }

# Firestore/Firebase leen anotaciones, firmas y genéricos.
-keepattributes Signature
-keepattributes *Annotation*
-keepattributes EnclosingMethod,InnerClasses

# Stack traces legibles para diagnosticar crashes del build minificado.
-keepattributes SourceFile,LineNumberTable
