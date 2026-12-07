-dontobfuscate

-keepattributes SourceFile,LineNumberTable,Signature,InnerClasses,EnclosingMethod,*Annotation*

# Core reflection, ViewManager, models, prefs, crash reporter
-keep class com.khepilabs.khepitube.common.prefs.** { *; }
-keep class com.khepilabs.khepitube.common.app.models.** { *; }
-keep class com.khepilabs.khepitube.common.app.views.** { *; }
-keep class com.khepilabs.khepitube.tv.ui.main.SplashActivity { *; }
-keep class com.khepilabs.khepitube.mobile.MobileMainApplication { *; }
-keep class com.khepilabs.khepitube.mobile.ui.common.MajaCrashReporter { *; }
-keep class com.liskovsoft.youtubeapi.** { *; }
-keep interface com.liskovsoft.youtubeapi.** { *; }
-keep class com.liskovsoft.googleapi.** { *; }
-keep interface com.liskovsoft.googleapi.** { *; }
-keep class com.liskovsoft.googlecommon.** { *; }
-keep class com.liskovsoft.mediaserviceinterfaces.** { *; }
-keep interface com.liskovsoft.mediaserviceinterfaces.** { *; }
-keep class com.liskovsoft.sharedutils.** { *; }
-keep class com.liskovsoft.appupdatechecker2.** { *; }

# Native JNI bindings (libj2v8.so, libconscrypt_jni.so, libcronet, libffmpegJNI.so)
-keep class com.eclipsesource.v8.** { *; }
-keep class org.conscrypt.** { *; }
-keep class org.chromium.net.** { *; }
-keep class androidx.media3.decoder.ffmpeg.** { *; }

# Networking / Serialization / Annotations
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}
-keepclassmembers class * {
    @com.squareup.otto.Subscribe <methods>;
    @org.greenrobot.eventbus.Subscribe <methods>;
}
-keepattributes Exceptions,InnerClasses,Signature,Deprecated,SourceFile,LineNumberTable,*Annotation*,EnclosingMethod
-keepclasseswithmembers class * {
    @retrofit2.http.* <methods>;
}

-dontwarn org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement
-dontwarn com.jayway.jsonpath.**
-dontwarn retrofit2.**
-dontwarn org.slf4j.**
-dontwarn com.sun.jna.**
-dontwarn javax.naming.**
-dontwarn lombok.Generated
-dontwarn com.eclipsesource.v8.**
-dontwarn org.conscrypt.**
-dontwarn org.chromium.net.**
