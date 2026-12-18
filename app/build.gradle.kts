import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Módulo único de la app: contiene las capas core, features, datos y ajustes.

// Firma opcional: keystore.properties (local, ignorado por git) o las
// variables de entorno de los secretos de GitHub Actions. Sin datos de firma,
// el release se genera sin firmar y el build no se rompe.
val keystoreProperties = Properties().apply {
    val keystorePropertiesFile = rootProject.file("keystore.properties")
    if (keystorePropertiesFile.exists()) {
        keystorePropertiesFile.inputStream().use { load(it) }
    }
}

fun signingValue(propertyName: String, environmentName: String): String? =
    keystoreProperties.getProperty(propertyName) ?: System.getenv(environmentName)

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

android {
    namespace = "com.alexandersv010.asvtools"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.alexandersv010.asvtools"
        minSdk = 26
        targetSdk = 35
        versionCode = 37
        versionName = "1.25.0"
    }

    signingConfigs {
        create("release") {
            val storePath = signingValue("storeFile", "SIGNING_KEY_PATH")
            if (!storePath.isNullOrBlank()) {
                val storeFileCandidate = rootProject.file(storePath)
                if (storeFileCandidate.exists()) {
                    storeFile = storeFileCandidate
                    storePassword = signingValue("storePassword", "SIGNING_STORE_PASSWORD")
                    keyAlias = signingValue("keyAlias", "SIGNING_KEY_ALIAS")
                    keyPassword = signingValue("keyPassword", "SIGNING_KEY_PASSWORD")
                }
            }
        }
    }

    buildTypes {
        release {
            // Release real: R8 con las reglas que protegen Room, Hilt y las
            // rutas @Serializable de Navigation Compose.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            // Solo firma si hay keystore local o secretos en la nube; sin
            // ellos el APK sale sin firmar, sin romper el build.
            val releaseSigning = signingConfigs.findByName("release")
            signingConfig = if (releaseSigning?.storeFile != null) {
                releaseSigning
            } else {
                null
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        // Compose activo desde la base de la app.
        compose = true
        // BuildConfig.VERSION_NAME lo usa la pantalla de Ajustes.
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

ksp {
    // Room exporta sus esquemas aquí para revisar migraciones en el futuro.
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    // Núcleo y ciclo de vida
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.splashscreen)

    // Jetpack Compose
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)

    // Navegación con rutas tipadas
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.serialization.json)

    // Inyección de dependencias con Hilt
    implementation(libs.hilt.android)
    implementation(libs.androidx.hilt.navigation.compose)
    ksp(libs.hilt.compiler)

    // Room: entidades, DAOs y base de datos
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // Ajustes persistentes y helpers de permisos
    implementation(libs.androidx.datastore.preferences)

    // Trabajo en segundo plano del monitor de velocidad programado
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.accompanist.permissions)

    // Cámara (CameraX) y lectura de códigos con ZXing (Java puro)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    implementation(libs.zxing.core)

    // Mapa OpenStreetMap con osmdroid (Apache 2.0, sin clave de API)
    implementation(libs.osmdroid.android)

    // EXIF de las copias de imagen (metadatos y orientación)
    implementation(libs.androidx.exifinterface)

    // Pruebas JVM puras (GPX/CSV, estadísticas y filtro)
    testImplementation(libs.junit)

    // Solo para depurar: previsualizaciones de Compose
    debugImplementation(libs.androidx.compose.ui.tooling)
}
