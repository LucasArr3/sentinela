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
        // O app do celular usa este mesmo identificador e a mesma chave.
        applicationId = "com.lucasarr.treino"
        minSdk = 30
        targetSdk = 34
        versionCode = System.getenv("GITHUB_RUN_NUMBER")?.toInt() ?: 1
        versionName = "1.0.${versionCode}"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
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
    implementation(project(":comum"))
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.health:health-services-client:1.0.0")
    implementation("com.google.android.gms:play-services-location:21.3.0")
    // O pacote de localização traz uma versão antiga, que não aceita o pedido de permissões.
    implementation("androidx.fragment:fragment:1.8.5")
    implementation("com.google.guava:guava:33.3.1-android")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test:core:1.6.1")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test.uiautomator:uiautomator:2.3.0")
}
