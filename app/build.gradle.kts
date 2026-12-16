plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.example.frgmentsbottomnav"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.example.frgmentsbottomnav"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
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

    buildFeatures {
        viewBinding = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.material)
    implementation(libs.navigation.fragment.ktx)
    implementation(libs.navigation.ui.ktx)
    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)

    implementation(libs.mpandroidchart) // <-- COPIA ESTA LÍNEA AQUÍ
    implementation(libs.gson)

    // Base de datos local (Room). En proyectos solo Java el procesador va con annotationProcessor.
    implementation(libs.room.runtime)
    annotationProcessor(libs.room.compiler)
}

// Room guarda aquí una copia del esquema de cada versión de la base (se sube a Git).
// Sirve para escribir y probar migraciones cuando cambie la estructura.
tasks.withType<JavaCompile>().configureEach {
    options.compilerArgs.add("-Aroom.schemaLocation=${projectDir}/schemas")
}