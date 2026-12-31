# Keep line numbers for crash stack traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# kotlinx.serialization models & serializers
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class cz.jonas.bakaplus.data.model.**$$serializer { *; }
-keep,includedescriptorclasses class cz.jonas.bakaplus.data.qero.**$$serializer { *; }
-keep,includedescriptorclasses class cz.jonas.bakaplus.ui.navigation.**$$serializer { *; }
-keepclassmembers class cz.jonas.bakaplus.data.model.** {
    *** Companion;
}
-keepclassmembers class cz.jonas.bakaplus.data.qero.** {
    *** Companion;
}
-keepclassmembers class cz.jonas.bakaplus.ui.navigation.** {
    *** Companion;
}
-keepclasseswithmembers class cz.jonas.bakaplus.data.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclasseswithmembers class cz.jonas.bakaplus.data.qero.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclasseswithmembers class cz.jonas.bakaplus.ui.navigation.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> {
    static <1>$Companion Companion;
}
-if @kotlinx.serialization.Serializable class ** {
    static **$* *;
}
-keepclassmembers class <2>$<3> {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep Android entry points, widgets, notifications & receivers
-keep class cz.jonas.bakaplus.notifications.** { *; }
-keep class cz.jonas.bakaplus.widget.** { *; }

# Keep WebView JavascriptInterface methods for Cloudflare Turnstile
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# Optional transitive classes referenced by OkHttp / KMP libraries
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-dontwarn top.yukonga.miuix.**
-dontwarn java.lang.instrument.**
-dontwarn com.google.mlkit.**
