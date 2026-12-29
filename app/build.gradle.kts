import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kotlin.serialization)
}

// Credenciales públicas de Supabase (Project URL + anon/publishable key).
// Se leen de local.properties (ignorado por Git) o de variables de entorno.
// Si están vacías, la app usa el modo local de demostración.
val localProperties = Properties().apply {
    val archivo = rootProject.file("local.properties")
    if (archivo.exists()) archivo.inputStream().use { load(it) }
}

fun configValue(nombre: String): String =
    (localProperties.getProperty(nombre) ?: System.getenv(nombre) ?: "").trim()

fun kotlinString(valor: String): String =
    "\"${valor.replace("\\", "\\\\").replace("\"", "\\\"")}\""

val supabaseUrl = configValue("SUPABASE_URL")
val supabaseAnonKey = configValue("SUPABASE_ANON_KEY")

android {
    namespace = "pe.condominio.app"
    compileSdk = 37

    defaultConfig {
        applicationId = "pe.condominio.app"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.1.0-prototype"

        buildConfigField("String", "SUPABASE_URL", kotlinString(supabaseUrl))
        buildConfigField("String", "SUPABASE_ANON_KEY", kotlinString(supabaseAnonKey))
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        aidl = false
        buildConfig = true
        shaders = false
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    val composeBom = platform(libs.androidx.compose.bom)
    implementation(composeBom)

    // Android base
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    // Compose + Material 3
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.material.icons.extended)
    debugImplementation(libs.androidx.compose.ui.tooling)

    // Navegación
    implementation(libs.androidx.navigation.compose)

    // Datos locales (JSON), imágenes y backend Supabase
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.exifinterface)
    implementation(libs.supabase.auth.kt)
    implementation(libs.supabase.postgrest.kt)
    implementation(libs.supabase.realtime.kt)
    implementation(libs.supabase.storage.kt)
    implementation(libs.ktor.client.okhttp)

    // Mapa comercial (OpenStreetMap nativo)
    implementation(libs.osmdroid.android)

    // Pruebas unitarias
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
