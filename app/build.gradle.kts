plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.gms.google-services")
    id("com.google.devtools.ksp")
    id("org.jetbrains.kotlin.plugin.serialization") version "1.9.23"
}

android {
    namespace = "com.jobpilot"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.jobpilot"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        debug {
            isDebuggable = true
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
        freeCompilerArgs += listOf(
            "-Xopt-in=kotlin.RequiresOptIn",
            "-Xopt-in=kotlinx.coroutines.ExperimentalCoroutinesApi",
            "-Xopt-in=androidx.compose.material3.ExperimentalMaterial3Api"
        )
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.12"
    }

    buildFeatures {
        compose = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.12"
    }

    packagingOptions {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1,LICENSE,LICENSE.txt,NOTICE,NOTICE.txt}"
        }
    }

    buildFeatures {
        dataBinding = true
    }
}

dependencies {
    // AndroidX Core & Activity
    val activity_version = "1.9.0"
    val core_ktx_version = "1.12.0"
    val lifecycle_version = "2.7.0"
    val navigation_version = "2.7.6"
    val room_version = "2.6.1"
    val work_version = "2.9.0"
    val datastore_version = "1.0.0"
    val security_version = "1.1.0-alpha03"
    val material_version = "1.12.0"
    val material3_version = "1.2.1"
    val compose_bom_version = "2024.06.00"
    val coil_version = "2.5.0"
    val okhttp_version = "4.12.0"
    val moshi_version = "1.15.1"
    val play_services_auth_version = "20.7.0"
    val junit_version = "4.13.2"
    val mockk_version = "1.13.13"
    val turbine_version = "1.0.0"
    val robolectric_version = "4.11"
    val compose_ui_test_version = "1.5.12"
    val kotlinx_coroutines_version = "1.7.3"
    val kotlinx_serialization_version = "1.6.3"
    val gson_version = "2.10.1"

    // Core
    implementation("androidx.core:core-ktx:$core_ktx_version")
    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation("androidx.activity:activity-compose:$activity_version")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:$lifecycle_version")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:$lifecycle_version")
    implementation("androidx.lifecycle:lifecycle-livedata-ktx:$lifecycle_version")

    // Navigation
    implementation("androidx.navigation:navigation-compose:$navigation_version")

    // Room Database
    implementation("androidx.room:room-runtime:$room_version")
    implementation("androidx.room:room-ktx:$room_version")
    ksp("androidx.room:room-compiler:$room_version")

    // DataStore
    implementation("androidx.datastore:datastore-preferences:$datastore_version")
    implementation("androidx.datastore:datastore-preferences-rxjava3:$datastore_version")

    // WorkManager
    implementation("androidx.work:work-runtime-ktx:$work_version")

    // EncryptedSharedPreferences
    implementation("androidx.security:security-crypto:$security_version")

    // Material & Compose
    implementation(platform("androidx.compose:compose-bom:$compose_bom_version"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material3:material3-window-size-class")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.window:window:1.3.0")

    // Coil for images
    implementation("io.coil-kt:coil-compose:$coil_version")

    // Network
    implementation("com.squareup.okhttp3:okhttp:$okhttp_version")
    implementation("com.squareup.okhttp3:logging-interceptor:$okhttp_version")
    implementation("com.squareup.moshi:moshi:$moshi_version")
    implementation("com.squareup.moshi:moshi-kotlin:$moshi_version")
    implementation("com.squareup.moshi:moshi-adapters:$moshi_version")

    // Google Play Services Auth (Gmail OAuth)
    implementation("com.google.android.gms:play-services-auth:$play_services_auth_version")

    // Google Services (for OAuth config)
    implementation("com.google.gms:google-services:4.4.1")

    // Coroutines & Flow
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:$kotlinx_coroutines_version")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-rx3:$kotlinx_coroutines_version")

    // Serialization
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:$kotlinx_serialization_version")

    // RxJava3 for DataStore
    implementation("io.reactivex.rxjava3:rxjava:3.1.8")
    // implementation("io.reactivex.rxjava3:rxandroid:3.1.6") // Add when available

    // Gson (for Room converters)
    implementation("com.google.code.gson:gson:$gson_version")

    // Testing
    testImplementation("junit:junit:$junit_version")
    testImplementation("org.mockito:mockito-core:5.7.0")
    testImplementation("org.mockito.kotlin:mockito-kotlin:5.1.0")
    testImplementation("io.mockk:mockk:$mockk_version")
    testImplementation("app.cash.turbine:turbine:$turbine_version")
    testImplementation("org.robolectric:robolectric:$robolectric_version")

    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4:$compose_ui_test_version")
    androidTestImplementation("androidx.compose.ui:ui-test-manifest:$compose_ui_test_version")
    debugImplementation("androidx.compose.ui:ui-tooling:$compose_ui_test_version")
    debugImplementation("androidx.compose.ui:ui-tooling-data:$compose_ui_test_version")
}

// Ensure java 17 toolchain (matching our JAVA_HOME)
java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(17))
    }
}

// KSP Configuration
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}