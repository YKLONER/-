plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "app.iosdialer"
    compileSdk = 37
    compileSdkMinor = 1

    defaultConfig {
        // 以用户上传的「电话·动效测试」APK 为本体：沿用其包名，交付物可直接覆盖安装
        applicationId = "app.iosdialer.motiontest"
        minSdk = 33
        targetSdk = 36
        versionCode = 30
        versionName = "1.0.27-motion-test7"
    }

    buildTypes {
        release {
            // 用调试证书签名，方便直接安装；上架商店前请换成自己的签名
            signingConfig = signingConfigs.getByName("debug")
            // 关闭代码与资源裁剪：Glasmio 在运行时通过反射/资源加载玻璃材质配置，
            // 裁剪与资源名改写后会在部分 ROM 上启动崩溃。保持与 debug 一致的运行时行为。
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
    implementation("androidx.activity:activity-compose:1.11.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.4")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.4")

    // Liquid Glass 材质与 iOS 控件：Glasmio（Apache-2.0）
    implementation("io.github.neoruaa.glasmio:glasmio-ui:0.1.6")
    implementation("io.github.neoruaa.glasmio:glasmio-scaffold:0.1.6")

    // 号码归属地 / 运营商（libphonenumber，Apache-2.0）
    implementation("com.googlecode.libphonenumber:libphonenumber:9.0.45")
    implementation("com.googlecode.libphonenumber:geocoder:3.45")
    implementation("com.googlecode.libphonenumber:carrier:2.45")
}
