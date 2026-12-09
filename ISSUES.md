# 已知问题清单（待修复）

对应成品基线：`releases/app-1.0.27-motion-test7.apk`
- 包名：`app.iosdialer.motiontest`
- 版本：`1.0.27-motion-test7`（versionCode 30）
- SHA256：`b603f308831b7fd3cd78e58594508bf7d5ac45cea3e555cc7486c91f353dd44d`

> 身份以本地 APK 为准，未联网比对。

## 用户反馈的三个 UI 问题

1. **筛选分段不居中**：最近通话页的「全部/未接/呼出/拦截」分段控件，选中指示块与分段文字未对齐居中。
2. **材质不一致**：分段控件的玻璃材质与底部 dock 导航栏的玻璃材质观感不同（透明度/折射/描边不统一）。
3. **联系人页多余分段**：「通讯录」标签页也出现了同一分段筛选控件，按 iOS 电话 App 的行为，该控件只应出现在「最近通话」页，联系人页不应显示。

## 重要发现：源码与成品不同步

- 仓库 `app/src/main/java/app/iosdialer/ui/PhoneApp.kt` 中**没有**分段筛选控件源码，也没有「全部/未接/呼出/拦截」标签。
- 成品 APK 的 `classes*.dex` 中能搜到这些中文标签，说明**现有源码比成品 APK 旧**，分段筛选是后加的、源码尚未更新入库。
- 后果：直接在当前源码上修复，可能改不到用户实际看到的界面。

## 下一步

- 优先找回/同步包含分段筛选的最新源码（构建出这个 APK 的那份）。
- 若找不到源码：从 base.apk 反编译定位分段控件（jadx），在 smali/资源层打补丁修复居中与材质，并将反编译源码回填仓库。
- 修复点参考（现行源码中相关控件）：
  - 底部 dock 药丸：`PhoneApp.kt` 约 677-686 行 `IosTabBar()` 中的 `GlassSurface(... emphasis = Prominent, navigationSurfaceColor = ...)`。
  - 材质统一：分段控件应与 dock 使用相同的 `GlassSurface` + `GlassEmphasis` 组合。
