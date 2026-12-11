# iOS 27 风格拨号器（Android）

一个真实可用的 Android 拨号应用，界面按 iOS 27 电话应用的布局复刻（键盘 / 最近通话 / 通讯录 / 来电 / 通话中），
所有玻璃控件使用 **Glasmio** 库的真实 Liquid Glass 材质（背景采样 + 折射高光 + 细边缘描边），不是简单的透明度 + 模糊。

> 界面语言：中文。目标设备：ColorOS 17 / Android 16（最低 Android 13 / API 33）。

---

## 1. 包里有什么

```
glasmio-dialer/
├── README.md                  本文件
├── RESTORE.md                 备份与还原说明
├── settings.gradle.kts        :app + 6 个 :glasmio-* 模块（相对路径引用 glasmio/）
├── app/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── java/app/iosdialer/
│       │   ├── MainActivity.kt            入口、权限请求、默认电话角色、tel: 预填
│       │   ├── DialerApp.kt               应用级状态
│       │   ├── PhoneViewModel.kt          页面状态与数据流
│       │   ├── CrashFallbackActivity.kt   崩溃兜底页
│       │   ├── calls/                     InCallService / 来电界面 / 悬浮层
│       │   ├── data/                      通话记录、联系人、号码归属地、拼音检索
│       │   └── ui/                        页面与玻璃组件
│       │       ├── PhoneAppSource.kt      主界面、标签栏、dock 收展
│       │       ├── KeypadPageSource.kt    拨号键盘页
│       │       ├── RecentsPageSource.kt   最近通话页
│       │       ├── PagesSource.kt / ContactParts.kt   通讯录页
│       │       ├── DetailPartSource.kt    号码详情页
│       │       └── PageKit / MiniGlass / GlassSegmented / PageTitle / Symbols
│       ├── jniLibs/arm64-v8a/             玻璃渲染预编译库 libglasmio_liquid_menu_sdf.so
│       └── res/                           壁纸、图标、配色、主题
└── glasmio/                   Glasmio 0.1.6 六个库模块源码
    ├── glasmio-core/  glasmio-glass/  glasmio-icons/
    └── glasmio-preference/  glasmio-scaffold/  glasmio-ui/
```

## 2. 如何打开

1. 安装 **Android Studio（Koala 2024.3 或更新）**，在 SDK Manager 中勾选 **Android SDK Platform 37.1** 与 **Android SDK Build-Tools 36.0.0**。
2. 安装 **JDK 21**（Android Studio 自带的 JBR 也可以，版本需 ≥ 21）。
3. `File → Open`，选择包含 `settings.gradle.kts` 的那一层目录（仓库根）。
4. 等待 Gradle Sync 完成。首次同步会从 Google Maven 和 Maven Central 下载依赖，需要能访问这两个仓库。

工程不需要 NDK：Glasmio 的玻璃渲染核心是预编译好的 `.so`，直接放在 `app/src/main/jniLibs/arm64-v8a/`；
以源码引入的 Glasmio 模块不再触发 CMake 构建。

## 3. 如何编译

在 Android Studio 中：`Build → Build App Bundle(s) / APK(s) → Build APK(s)`，产物在
`app/build/outputs/apk/debug/app-debug.apk`。

命令行：

```bash
cd 仓库根目录
./gradlew :app:assembleDebug        # 需要 services.gradle.org 可访问（Gradle 9.9.3）
```

如果 `services.gradle.org` 无法访问，可以用本地 Gradle 9.9.3 代替：
`gradle :app:assembleDebug`。

> 版本固定：AGP 9.5.3、Kotlin / Compose Compiler 2.4.21、Compose BOM 2026.09.00、Glasmio 0.1.6（**源码引入**，见 `glasmio/`）。
> AGP 9 自带 Kotlin 编译，因此工程里 **没有** `org.jetbrains.kotlin.android` 插件，只保留了 Compose 编译器插件，请不要手动再加回去。

发布版（`assembleRelease`）需要你自己在 `app/build.gradle.kts` 里配置签名；工程没有附带任何签名文件。

## 4. 如何安装

**安装**

本压缩包不含 APK（调试版约 154 MB，超过发布通道的单文件上限）。请先按第 3 节编译，再安装：

```bash
adb install -r app/build/outputs/apk/release/app-release.apk
```

发布版使用调试证书签名，可直接侧载；系统会提示“未知来源”，属正常现象。

**安装后建议的设置**

1. 首次启动会出现权限说明，点“继续”授予以下权限：
   - 通话记录（读取）—— 显示最近通话
   - 通讯录 —— 显示联系人姓名、头像并搜索
   - 拨打电话 —— 从键盘直接呼叫
   - 通话记录（写入）—— 删除 / 清空记录
   - 通知 —— 来电时显示界面
2. 在“最近通话”页底部点 **“设为默认电话应用”**（或系统设置 → 应用 → 默认应用 → 电话应用），选择“电话”。
   设为默认后，来电界面与通话中界面才会由本应用接管；**不设为默认时，键盘拨号、最近通话、通讯录都照常可用**，
   只是来电和通话中仍由系统电话显示。

## 5. 功能与验证状态

| 功能 | 实现方式 | 状态 |
| --- | --- | --- |
| 键盘拨号 | 按键 DTMF 音 + 触感；`ACTION_CALL` 直接呼叫，无“拨打电话”权限时自动回退到系统拨号确认界面（`ACTION_DIAL`） | 已实现，**未在真机验证** |
| 最近通话 | 读取系统 `CallLog`，按“今天 / 昨天 / 日期”分组，显示姓名（或号码）、号码归属地 / 运营商、呼入 / 呼出 / 未接图标、时间；左滑删除，“编辑 → 清除”支持全部清空（带确认） | 已实现，**未在真机验证** |
| 通讯录 | 读取系统联系人，按首字母分组（中文按拼音首字母），顶部搜索栏可按姓名或号码搜索，点联系人展开号码，右侧绿色按钮直接拨打 | 已实现，**未在真机验证** |
| 来电 / 通话中 | `InCallService` + `InCallActivity`：来电（接听 / 拒绝 / 提醒我 / 信息）、去电、通话中（静音、键盘、扬声器、联系人、结束通话） | 已实现，**未在真机验证** |
| Liquid Glass | Glasmio 0.1.6：`GlasmioBackdropHost` 对页面内容做背景采样，`GlassSurface` 渲染折射、高光和边缘描边；标签栏、按键、按钮、搜索栏、弹窗、滑动操作均为玻璃材质 | 已实现，**未在真机验证** |
| 权限流程 | 首次启动说明弹窗 → 系统权限请求；未授权的页面显示“允许访问”按钮 | 已实现，**未在真机验证** |

**诚实说明**

- 本工程在只有 2 核 / 约 2 GB 内存的构建环境中编译，**没有连接真机或模拟器**，因此没有任何运行时测试。
  编译通过只能证明代码可以构建，不能证明在 ColorOS 17 上的实际表现。
- 来电界面在锁屏上的显示方式、ColorOS 对第三方默认电话应用的限制，以及运营商 VoLTE 下的接听行为，
  都需要在你的手机上实际验证。部分 ColorOS 版本可能不允许更换默认电话应用，此时只能使用键盘 / 记录 / 通讯录三个页面。
- 来电界面的“提醒我”“信息”按钮目前只是拒接来电，不会创建提醒或发送短信。

## 6. 与 iOS 27 电话应用的差距

| 方面 | iOS 27 | 本应用 |
| --- | --- | --- |
| 材质 | 系统 Liquid Glass（实时折射、镜面高光、自适应透明度） | Glasmio 的 Liquid Glass 渲染（背景采样 + 折射 + 高光），视觉接近，但不是苹果的运行时，且没有系统级的“透明度”滑块 |
| 图标 | SF Symbols 字体 | 自绘的 SF 风格矢量图标（Glasmio 不能分发苹果字体），形状近似 |
| 来电 | 全屏联系人海报、联系人海报生成、Live Voicemail、来电筛选 | 模糊照片 + 渐变海报；没有语音信箱、来电筛选 |
| 通话中 | 会议通话合并 / 交换、视频通话（FaceTime）、通话录制 | 只有单路通话；“添加通话”“视频”为占位（灰色不可用）；DTMF 键盘可用 |
| 通话记录 | 与 FaceTime、语音信箱合并；联系人详情页 | 只读系统电话记录；没有联系人详情页 |
| 通讯录 | 与 iCloud 同步、联系人编辑 | 只读，不能新建 / 编辑联系人 |
| 语音信箱 | 可视化语音信箱 | 无（运营商语音信箱请用系统电话） |
| 字体 | SF Pro | Android 系统字体（思源黑体 / ColorOS Sans） |

## 7. 权限清单

| 权限 | 用途 | 类型 |
| --- | --- | --- |
| `READ_CALL_LOG` | 读取最近通话 | 运行时 |
| `WRITE_CALL_LOG` | 删除 / 清空通话记录 | 运行时 |
| `READ_CONTACTS` | 读取联系人与头像、搜索 | 运行时 |
| `CALL_PHONE` | 直接发起通话 | 运行时 |
| `POST_NOTIFICATIONS` | 来电时显示界面 | 运行时 |
| `USE_FULL_SCREEN_INTENT` | 锁屏来电全屏显示 | 普通 |
| `VIBRATE` | 按键触感 | 普通 |

应用不联网，不上传任何数据。所有读取都只在本机完成。

## 8. 第三方库与许可

- **Glasmio** 0.1.6 —— Apache-2.0，Liquid Glass 渲染与 iOS 风格控件（本仓库以源码形式放在 `glasmio/`，许可证见 `glasmio/LICENSE`）
- **libphonenumber** 9.0.45 + geocoder 3.45 + carrier 2.45 —— Apache-2.0，号码归属地与运营商离线数据
- AndroidX / Jetpack Compose —— Apache-2.0
