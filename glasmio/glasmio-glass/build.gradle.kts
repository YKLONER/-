plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.plugin.compose")
}
android { namespace = "io.github.neoruaa.glasmio.glass" }
dependencies {
    api(platform("androidx.compose:compose-bom:2026.09.00"))
    api("androidx.compose.ui:ui")
    api("androidx.compose.foundation:foundation:1.12.1")
    api("androidx.compose.material3:material3:1.4.0")
    testImplementation("junit:junit:4.13.2")
    api(project(":glasmio-core"))
    api(project(":glasmio-icons"))
    api("io.github.kyant0:shapes:1.2.1")
}

android { defaultConfig { consumerProguardFiles("consumer-rules.pro") } }

// 本机是 aarch64，NDK 自带的 clang 是 x86_64 二进制、无法执行。
// liquid_menu_sdf.cpp 已用系统 clang-18 + NDK 27.1 sysroot 交叉编译为
// app/src/main/jniLibs/arm64-v8a/libglasmio_liquid_menu_sdf.so（导出全部 5 个 JNI 符号）。
// 因此这里不再触发 CMake，改用预编译产物，等价于官方 AAR 内置 .so 的分发方式。
