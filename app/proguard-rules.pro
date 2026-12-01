# R8 / ProGuard keep rules for SolarArc (io.appfactory.solararc)
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod, RuntimeVisibleAnnotations, AnnotationDefault
-dontwarn kotlin.annotations.jvm.**

# kotlinx.serialization (models, enums, serializers & Companions)
-dontwarn kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class io.appfactory.solararc.**.**$$serializer { *; }
-keepclassmembers class io.appfactory.solararc.**.** {
    *** Companion;
}
-keepclasseswithmembers class io.appfactory.solararc.**.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> {
    static <1>$Companion Companion;
}
-keepclassmembers enum io.appfactory.solararc.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Room database, entities, DAOs & type converters
-keep class * extends androidx.room.RoomDatabase { *; }
-keep class io.appfactory.solararc.data.local.db.SolarArcDatabase_Impl { *; }
-keep class io.appfactory.solararc.data.local.db.SolarArcConverters { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }

# Glance AppWidgets, WorkManager Workers & Manifest components
-keep class io.appfactory.solararc.MainActivity { *; }
-keep class io.appfactory.solararc.SolarArcApplication { *; }
-keep class io.appfactory.solararc.platform.widget.** { *; }
-keep class io.appfactory.solararc.platform.alerts.** { *; }
-keep class io.appfactory.solararc.platform.PlatformAccountAuthRepository { *; }
-keep class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver {
    public <init>();
}
-keep class * extends androidx.work.CoroutineWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# CameraX, Coroutines & optional Play Auth classes
-dontwarn kotlinx.coroutines.debug.**
-dontwarn androidx.camera.**
-dontwarn androidx.credentials.**
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**
-dontwarn org.bouncycastle.**
