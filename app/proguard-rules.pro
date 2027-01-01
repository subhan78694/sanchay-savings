# Keep Room entities, DAOs, database & generated impls
-keep class com.sanchay.savings.data.db.** { *; }
-keep class * extends androidx.room.RoomDatabase { *; }

# Keep Kotlinx Serialization models & serializers
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.sanchay.savings.domain.**$$serializer { *; }
-keepclassmembers class com.sanchay.savings.domain.** { *** Companion; }
-keepclasseswithmembers class com.sanchay.savings.domain.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.sanchay.savings.data.remote.**$$serializer { *; }
-keepclassmembers class com.sanchay.savings.data.remote.** { *** Companion; }
-keepclasseswithmembers class com.sanchay.savings.data.remote.** { kotlinx.serialization.KSerializer serializer(...); }

# Keep WorkManager Workers & Glance Receivers/Actions
-keep class * extends androidx.work.ListenableWorker { public <init>(android.content.Context, androidx.work.WorkerParameters); }
-keep class * extends androidx.glance.appwidget.action.ActionCallback { public <init>(); }
-keep class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver { public <init>(); }
