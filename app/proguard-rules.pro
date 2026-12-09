-keep class com.google.i18n.phonenumbers.** { *; }
-dontwarn com.google.i18n.phonenumbers.**
# Glasmio 通过反射/资源加载部分材质配置，保留其公开 API
-keep class io.github.neoruaa.glasmio.** { *; }
-dontwarn io.github.neoruaa.glasmio.**
# 构建环境内存有限：只做裁剪，不做优化与混淆，显著降低 R8 的内存占用
-dontoptimize
-dontobfuscate
