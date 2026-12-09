// 顶层构建脚本：只声明插件版本。AGP 9 自带 Kotlin 支持，不需要 kotlin-android 插件。
plugins {
    id("com.android.application") version "9.5.3" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.21" apply false
}
