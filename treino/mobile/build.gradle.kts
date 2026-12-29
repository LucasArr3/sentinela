plugins {
    id("com.android.application")
    kotlin("android")
    kotlin("plugin.compose")
}

val chave = System.getenv("KEYSTORE_FILE")

android {
    namespace = "com.lucasarr.treino"
    compileSdk = 35
    defaultConfig {
        // O app do relógio usará este mesmo identificador e a mesma chave.
        applicationId = "com.lucasarr.treino"
        minSdk = 26
        targetSdk = 35
        versionCode = System.getenv("GITHUB_RUN_NUMBER")?.toInt() ?: 1
        versionName = "1.0.${versionCode}"
    }
    signingConfigs {
        if (chave != null) create("treino") {
            storeFile = file(chave)
            storePassword = System.getenv("KEYSTORE_PASSWORD")
            keyAlias = "treino"
            keyPassword = System.getenv("KEYSTORE_PASSWORD")
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            if (chave != null) signingConfig = signingConfigs.getByName("treino")
        }
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    buildFeatures { compose = true }
}

kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }

dependencies {
    implementation(project(":shared"))
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.9.3")
}
