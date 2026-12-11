# 液态玻璃电话 · 源码备份

工程名 `GlasmioDialer`（包名 `app.iosdialer`），本包是 `/root/workspace/dialer`
的可独立还原快照，取自 2026-12-11 12:28 最后修改的源码状态。
Glasmio 0.1.6 六个库已随包收在 `./glasmio/`，`settings.gradle.kts`
本来就是相对路径引用，换机器可直接打开。

## 目录

```
液态玻璃电话-src/
├── app/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/app/iosdialer/       拨号器主体
│       │   ├── MainActivity.kt  DialerApp.kt  PhoneViewModel.kt
│       │   ├── CrashFallbackActivity.kt
│       │   ├── calls/    InCallService / InCallActivity / 悬浮层
│       │   ├── data/     通话记录、联系人、区号、拼音
│       │   └── ui/       页面与玻璃组件（PhoneAppSource 等）
│       ├── jniLibs/arm64-v8a/         玻璃 SDF 原生库
│       └── res/                      壁纸、图标、配色、主题
├── glasmio/                 Glasmio 0.1.6 六个库模块源码
├── gradle/wrapper/          Gradle wrapper
├── scripts/
├── build.gradle.kts  settings.gradle.kts  gradle.properties
├── gradlew  gradlew.bat
└── local.properties         sdk.dir=/opt/android-sdk（换机器请改）
```

## 已剔除（可重新生成）

- `build/`、`app/build/`、`glasmio/*/build/`、`.cxx/`
- `.gradle/`、`.kotlin/` 缓存
- APK / idsig / 截图 / 日志等非源码文件

## 还原构建

```bash
tar -xzf 液态玻璃电话-src-*.tar.gz     # 或 unzip
cd 液态玻璃电话-src
echo 'sdk.dir=/你的/android-sdk' > local.properties
./gradlew :app:assembleRelease
```

依赖：JDK 21、Android SDK、NDK（glasmio-glass 的 C++ 部分）。首次构建需联网。
