import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

val localProperties = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

android {
    namespace = "com.example.bible"
    compileSdk = 36

    signingConfigs {
        // Отдельный конфиг (не debug): иначе release помечается testOnly и не ставится с файла.
        create("release") {
            val keystore = File(System.getProperty("user.home"), ".android/debug.keystore")
            storeFile = keystore
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    defaultConfig {
        applicationId = "com.example.bible.sqlite"
        minSdk = 30
        targetSdk = 36
        versionCode = 19
        versionName = "2.5.4"

        val mapkitKey = localProperties.getProperty("MAPKIT_API_KEY", "")
        buildConfigField("String", "MAPKIT_API_KEY", "\"${mapkitKey.replace("\"", "\\\"")}\"")

        // Хост Android App Links. Заглушка: без своего домена и файла
        // https://<хост>/.well-known/assetlinks.json (пакет com.example.bible.sqlite
        // и SHA-256 сертификата) https-ссылки не открывают приложение.
        // Держите строку в синхроне с BibleDeepLinks.DEFAULT_HTTPS_HOST.
        val deepLinkHost = "bible.example.com"
        manifestPlaceholders["deepLinkHost"] = deepLinkHost
        buildConfigField("String", "DEEP_LINK_HOST", "\"$deepLinkHost\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        ndk {
            // Только ARM для физических устройств — экономит ~400MB
            abiFilters += listOf("armeabi-v7a", "arm64-v8a")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            isDebuggable = false
            signingConfig = signingConfigs.getByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            isDebuggable = true
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    ksp {
        arg("room.schemaLocation", "$projectDir/schemas")
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging {
        jniLibs {
            useLegacyPackaging = true
        }
    }
    // MediaPipe / ML: .task в assets должны попадать в APK без сжатия — иначе openFd и загрузка модели падают.
    // .gz файлы уже сжаты — не сжимать повторно.
    androidResources {
        noCompress += "task"
        noCompress += "m4a"
        noCompress += "gz"
    }
}

// ML Kit → work-multiprocess:2.7.0 тянет work-runtime-ktx:2.7.0, а work-runtime уже 2.8.1 —
// в runtime дублируются OneTimeWorkRequestKt / PeriodicWorkRequestKt.
configurations.configureEach {
    resolutionStrategy {
        force(
            "androidx.work:work-runtime:2.8.1",
            "androidx.work:work-runtime-ktx:2.8.1",
            "androidx.work:work-multiprocess:2.8.1",
        )
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation("androidx.media:media:1.7.0")
    implementation(libs.androidx.navigation.compose)
    implementation(libs.reorderable)
    implementation(libs.androidx.datastore.preferences)
    implementation("androidx.security:security-crypto:1.1.0-alpha06")
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation("androidx.compose.material:material-icons-extended")
    implementation("io.coil-kt:coil-compose:2.6.0")
    implementation("io.coil-kt:coil-svg:2.6.0")

    val cameraX = "1.3.4"
    implementation("androidx.camera:camera-core:$cameraX")
    implementation("androidx.camera:camera-camera2:$cameraX")
    implementation("androidx.camera:camera-lifecycle:$cameraX")
    implementation("androidx.camera:camera-view:$cameraX")
    implementation("com.google.mlkit:pose-detection:18.0.0-beta4")
    implementation("com.google.mlkit:face-detection:16.1.7")
    implementation("com.google.mediapipe:tasks-vision:0.10.21")

    implementation("com.google.android.gms:play-services-location:21.3.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.9.0")
    implementation("com.yandex.android:maps.mobile:4.33.1-full")

    val youtubedlAndroid = "0.18.1"
    implementation("io.github.junkfood02.youtubedl-android:library:$youtubedlAndroid")
    implementation("io.github.junkfood02.youtubedl-android:ffmpeg:$youtubedlAndroid")

    debugImplementation(libs.androidx.compose.ui.tooling)
    testImplementation(libs.junit)
    // Локальные тесты видят заглушку org.json из android.jar. Настоящая библиотека нужна, чтобы проверить JSON уровней.
    testImplementation("org.json:json:20240303")
    testImplementation("org.xerial:sqlite-jdbc:3.45.3.0")
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}
