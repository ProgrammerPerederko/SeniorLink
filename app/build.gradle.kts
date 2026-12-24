import com.google.android.libraries.mapsplatform.secrets_gradle_plugin.SecretsPluginExtension

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.google.services)
    id("com.google.android.libraries.mapsplatform.secrets-gradle-plugin") version "2.0.1"
}

android {
    namespace = "com.seniorlink.app"

    compileSdk = 37

    defaultConfig {
        applicationId = "com.seniorlink.app"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // Valor neutro só para o manifesto dos testes; no app, o plugin de secrets troca pela chave real.
        manifestPlaceholders["MAPS_API_KEY"] = "SEM_CHAVE"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    // Os testes de tela desenham os componentes reais, com fonte e ícones do app.
    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.all { it.testLogging { exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL } }
    }
}

kotlin {
    jvmToolchain(17)
}

// Configuração do plugin de secrets
configure<SecretsPluginExtension> {
    propertiesFileName = "secrets.properties"
    defaultPropertiesFileName = "local.defaults.properties"
}

dependencies {
    // =========================================================
    // ANDROIDX / COMPOSE
    // =========================================================
    implementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(platform(libs.androidx.compose.bom))

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)

    // ViewModel no Compose
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")

    // =========================================================
    // CREDENTIAL MANAGER (GOOGLE SIGN-IN MODERNO)
    // =========================================================
    implementation("androidx.credentials:credentials:1.3.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.3.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")

    // =========================================================
    // FIREBASE
    // =========================================================
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.database)
    implementation(libs.firebase.messaging)
    implementation(libs.firebase.storage)

    // =========================================================
    // LOCALIZAÇÃO E GOOGLE MAPS
    // =========================================================
    implementation(libs.play.services.location)
    implementation(libs.maps.compose)

    // =========================================================
    // TESTES
    // =========================================================
    testImplementation(libs.junit)
    testImplementation("org.robolectric:robolectric:4.16")
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}