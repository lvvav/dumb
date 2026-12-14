import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("com.google.gms.google-services")
}

android {
    namespace = "com.dumb.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.dumb.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 25
        versionName = "0.1.24"
        // Только arm64: Jitsi SDK тянет нативные библиотеки для всех архитектур, это главный вес APK
        ndk { abiFilters += listOf("arm64-v8a") }
    }

    // Подпись: постоянный ключ из секретов CI, иначе обновления не установятся поверх друг друга.
    // Без секретов (локальная сборка) используется debug-ключ.
    // Постоянный ключ: лежит в keystore/ и нужен, чтобы обновления ставились поверх старой версии.
    // Если в CI заданы секреты KEYSTORE_PATH, используем их; иначе — ключ из репозитория.
    signingConfigs {
        create("stable") {
            val envKs = System.getenv("KEYSTORE_PATH")
            if (envKs != null) {
                storeFile = file(envKs)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            } else {
                val props = Properties().apply {
                    rootProject.file("keystore/keystore.properties").inputStream().use { load(it) }
                }
                storeFile = rootProject.file("keystore/" + props.getProperty("storeFile"))
                storePassword = props.getProperty("storePassword")
                keyAlias = props.getProperty("keyAlias")
                keyPassword = props.getProperty("keyPassword")
            }
        }
    }
    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("stable")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    defaultConfig {
        buildConfigField("String", "SUPABASE_URL", "\"https://adgjjfsuejizklzhlpoz.supabase.co\"")
        buildConfigField("String", "SUPABASE_KEY", "\"sb_publishable_hLxTC-gw8D4wvf-W0G6Nbg_UE8ZhGTR\"")
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.09.02")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.navigation:navigation-compose:2.8.0")
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.work:work-runtime-ktx:2.9.1")
    // Настоящий блюр фона за стеклянными элементами
    implementation("dev.chrisbanes.haze:haze:0.7.3")
    implementation(platform("io.github.jan-tennert.supabase:bom:3.0.3"))
    implementation("io.github.jan-tennert.supabase:auth-kt")
    implementation("io.github.jan-tennert.supabase:postgrest-kt")
    implementation("io.github.jan-tennert.supabase:realtime-kt")
    implementation("io.github.jan-tennert.supabase:storage-kt")
    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("androidx.camera:camera-core:1.4.0")
    implementation("androidx.camera:camera-camera2:1.4.0")
    implementation("androidx.camera:camera-lifecycle:1.4.0")
    implementation("androidx.camera:camera-video:1.4.0")
    implementation("androidx.camera:camera-view:1.4.0")
    implementation("androidx.media3:media3-exoplayer:1.4.1")
    implementation("androidx.media3:media3-ui:1.4.1")
    implementation(platform("com.google.firebase:firebase-bom:33.5.1"))
    implementation("com.google.firebase:firebase-messaging")
    implementation("org.jitsi.react:jitsi-meet-sdk:2.+") { isTransitive = true }
    implementation("io.ktor:ktor-client-android:3.0.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    // Дальше: Firebase Cloud Messaging, LiveKit Android SDK, CameraX.
}
