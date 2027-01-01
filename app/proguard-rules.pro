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

-keepattributes Signature,*Annotation*,InnerClasses,EnclosingMethod

# Retrofit/Gson DTOs depend on reflective field access and generic signatures.
#
# Any class Gson reads back and that holds a COLLECTION field must be listed here. Without a keep
# rule, R8 (full mode) rewrites the declared type of such a field -- `List<SiteHsEntity>` became a
# raw `ArrayList` in 2.0.11 -- so Gson loses the element type, fills the list with LinkedTreeMap,
# and the first read crashes with a ClassCastException.
#
# Persisted local JSON models read back via Gson: keeping them freezes their field names across
# release builds so R8 never renames keys between updates (which previously caused Gson to leave
# Kotlin non-null String fields as null and crash with a NullPointerException in
# NotificationHistoryScreen).
-keep class fr.geotower.data.share.ShareHistoryEntry { *; }
-keep class fr.geotower.data.notifications.NotificationHistoryEntry { *; }
-keep class fr.geotower.data.community.PhotoReportHistoryEntry { *; }
-keep class fr.geotower.data.upload.ExternalPhotoUploadHistoryEntry { *; }
-keep class fr.geotower.widget.WidgetSiteData { *; }
-keep class fr.geotower.data.api.** { *; }
-keep class fr.geotower.data.models.** { *; }
-keep class fr.geotower.data.CaIsedSiteDetails { *; }
-keep class fr.geotower.data.CaIsedSectorDetail { *; }
-keep class fr.geotower.data.outages.CachedOutages { *; }
-keep class fr.geotower.data.outages.CachedServerOutages { *; }
-keep class fr.geotower.data.config.RemoteHomeAnnouncement* { *; }
-keep class fr.geotower.data.config.RemoteFeatureFlagConfig { *; }
-keep class fr.geotower.data.upload.SignalQuestUploadManifest { *; }
-keep class fr.geotower.data.upload.SignalQuestUploadFile { *; }

# Cache d'antennes et marqueurs ecran (SharedMapAntennaCacheHolder) : contient List<LocalisationEntity>
# et List<RadioMapMarker>. Sans regle keep, R8 supprime les signatures generiques et Gson
# deserialise en ArrayList<LinkedTreeMap>, declenchant un ClassCastException a la lecture.
-keep class fr.geotower.utils.SharedMapAntennaCacheHolder* { *; }
-keep class fr.geotower.utils.CachedScreenData { *; }

# Trajets enregistres : TripPlan porte `steps`, `legs` et `reminderOffsetsMinutes`, donc la regle
# est obligatoire (voir plus haut). Poser cette regle des la premiere version qui ecrit le fichier :
# la garder fige les noms de champs, et l'ajouter apres coup rendrait illisibles les trajets deja
# enregistres sur les telephones.
-keep class fr.geotower.data.trip.TripPlan { *; }
-keep class fr.geotower.data.trip.TripStep { *; }
-keep class fr.geotower.data.trip.TripLeg { *; }
-keep class fr.geotower.data.trip.TripManeuver { *; }

# Room entities and generated database glue.
-keep @androidx.room.Entity class * { *; }
-keep class * extends androidx.room.RoomDatabase { *; }

# Android Auto entry points are discovered through app/service metadata.
-keep class fr.geotower.services.** { *; }
-keep class fr.geotower.ui.screens.car.** { *; }

# Garmin Connect IQ Companion App SDK
# Les classes (IQDevice, IQApp, etc.) sont deserialisees depuis des Broadcast Intents inter-processus
# emis par l'application Garmin Connect Mobile. Sans regle keep, R8 renomme ces classes et declenche
# BadParcelableException: ClassNotFoundException when unmarshalling: com.garmin.android.connectiq.IQDevice
-keep class com.garmin.android.connectiq.** { *; }
-keepclassmembers class com.garmin.android.connectiq.** { *; }
-keep class com.garmin.android.apps.connectmobile.connectiq.** { *; }
-keepclassmembers class com.garmin.android.apps.connectmobile.connectiq.** { *; }
-keep class com.garmin.monkeybrains.** { *; }
-keepclassmembers class com.garmin.monkeybrains.** { *; }

-dontwarn javax.annotation.**
-dontwarn kotlin.Unit
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**

# ML Kit Text Recognition (OCR hors-ligne pour les speedtests)
-keep class com.google.mlkit.** { *; }
-keep class com.google.android.gms.internal.mlkit_vision_text_common.** { *; }
-keep class com.google.android.gms.internal.mlkit_common.** { *; }
-keep class com.google.android.libraries.vision.visionkit.** { *; }
-dontwarn com.google.mlkit.**
-dontwarn com.google.android.gms.internal.mlkit_vision_text_common.**

# Rust JNI bridge (libgeotower_builder.so)
-keep class fr.geotower.data.build.RustDbBuilder* { *; }
-keep class * implements fr.geotower.data.build.RustDbBuilder$ProgressCallback { *; }
-keep class fr.geotower.data.RustNativeEngine { *; }

# Supprimer les journaux debug/verbose en release
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}
