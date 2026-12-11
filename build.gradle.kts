import com.android.build.api.dsl.LibraryExtension

// 顶层构建脚本：只声明插件版本。AGP 9 自带 Kotlin 支持，不需要 kotlin-android 插件。
plugins {
    id("com.android.application") version "9.5.3" apply false
    id("com.android.library") version "9.5.3" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.21" apply false
}

allprojects {
    group = providers.gradleProperty("GROUP").get()
    version = providers.gradleProperty("VERSION_NAME").get()
}

// Glasmio 源码模块原本由库自己的根脚本配置 SDK 版本与 Compose。
// 现在它们作为本工程的子项目，需要在这里补回同样的配置。
subprojects {
    plugins.withId("com.android.library") {
        configure<LibraryExtension> {
            compileSdk { version = release(37) { minorApiLevel = 1 } }
            defaultConfig { minSdk = 31 }
            compileOptions {
                sourceCompatibility = JavaVersion.VERSION_21
                targetCompatibility = JavaVersion.VERSION_21
            }
            buildFeatures { compose = true }
            lint { abortOnError = false; checkReleaseBuilds = false }
        }
    }
}
