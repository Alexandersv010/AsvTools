# Reglas de ProGuard/R8 de AsvTools 1.1.0.
# El release minifica y recorta recursos: estas reglas protegen lo que se
# resuelve por nombre (Room, Hilt y las rutas @Serializable de Navigation).

# Anotaciones y metadatos que usan la reflexión y la serialización.
-keepattributes *Annotation*,InnerClasses,Signature,Exceptions,RuntimeVisibleAnnotations,AnnotationDefault,EnclosingMethod

# kotlinx.serialization: rutas tipadas de Navigation Compose.
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.alexandersv010.asvtools.**$$serializer { *; }
-keepclassmembers class com.alexandersv010.asvtools.** {
    *** Companion;
}
-keepclasseswithmembers class com.alexandersv010.asvtools.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Room: la implementación de la base y los DAO se referencian por nombre.
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-dontwarn androidx.room.paging.**

# Hilt: componentes y módulos generados en compilación.
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }
-dontwarn dagger.hilt.**
