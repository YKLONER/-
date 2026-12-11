plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "app.iosdialer"
    compileSdk = 37
    compileSdkMinor = 1

    defaultConfig {
        applicationId = "app.iosdialer.glass"
        minSdk = 33
        targetSdk = 36
        versionCode = 1
        versionName = "2.0.0-glasmio-src"
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("debug")
            isMinifyEnabled = false
            isShrinkResources = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    buildFeatures { compose = true }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2026.09.00")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.4")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.4")

    // 液态玻璃材质与 iOS 控件：直接编译本地上传的 Glasmio 0.1.6 源码
    implementation(project(":glasmio-ui"))
    implementation(project(":glasmio-scaffold"))

    implementation("com.googlecode.libphonenumber:libphonenumber:9.0.45")
    implementation("com.googlecode.libphonenumber:geocoder:3.45")
    implementation("com.googlecode.libphonenumber:carrier:2.45")
}
