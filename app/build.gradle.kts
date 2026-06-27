plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "id.mfarhan.project_uas"
    compileSdk = 34

    defaultConfig {
        applicationId = "id.mfarhan.project_uas"
        minSdk = 24
        targetSdk = 34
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
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    // AndroidX Core
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)

    // Fragment
    implementation("androidx.fragment:fragment:1.6.2")

    // MPAndroidChart - Donut & Bar Chart
    implementation("com.github.PhilJay:MPAndroidChart:v3.1.0")

    // Google ML Kit - OCR on-device
    implementation("com.google.mlkit:text-recognition:16.0.0")

    // OkHttp - HTTP client untuk Gemini API
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    // Gson - JSON parsing
    implementation("com.google.code.gson:gson:2.10.1")

    // Testing
    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
}