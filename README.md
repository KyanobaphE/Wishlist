# Wishlist

> **44.75 KB** · 零第三方依赖 · 零权限 · 原生 Material Design 3 愿望清单 Android 应用

[English](README_EN.md)

Wishlist 是一款极简、现代的离线愿望清单应用，完全基于 Android 原生 Framework API（纯 Java）编写，不依赖 AppCompat、Material Components、Kotlin stdlib、Compose 或任何第三方库，经 R8 裁剪与 `aapt2 optimize` 优化后，最终签名 APK 仅 **45,820 字节（44.75 KB）**。

## 特性

- **完整 Material Design 3 体验**
  - **动态取色**：Android 14+ 直接调用系统 Material 3 语义色（`system_primary_*` / `system_surface_container_*` 等）；Android 12–13 自动基于壁纸色阶推导；Android 8–11 回退至 MD3 Baseline（`#6750A4`）。
  - **深浅色自动适配**：随系统自动切换深浅色主题，无白屏冷启动背景。
  - **Edge-to-Edge 沉浸布局**：透明状态栏/导航栏，自动适配状态栏图标反色、挖孔屏及软键盘高度。
  - **原生 MD3 组件细节**：折叠变色顶栏、等宽数字（`tnum`）排版、带缺口浮动标签的 Outlined 输入框、Modal Bottom Sheet（下滑关闭 + 软键盘跟随）、筛选标签、水波纹、Emphasized 动效曲线及自适应单色主题图标。
- **简洁实用的功能**
  - 底部居中 `+ 添加愿望` 按钮，支持自定义**商品名称**与**价格**（精确到“分”的整数运算，避免浮点误差）。
  - 顶部汇总卡片在**仍有待购项时**支持点击切换 **`待购总额` / `已购总额`**（并同步切换数量角标与底部互补金额）。
  - 支持 `全部` / `待购` / `已购` 筛选、勾选标记已购、点击卡片编辑或删除。
  - 左右滑动删除（带触觉反馈与红底删除图标）及带**撤销**按钮的 MD3 Snackbar。
  - 右上角菜单支持按最新添加 / 价格高低排序及一键清空已购（带确认弹窗）。
- **极致轻量与隐私友好**
  - **零权限申请**，所有数据仅保存于本地 `SharedPreferences`（JSON 格式）。
  - 纯矢量 XML 图标与自适应图标，无任何 PNG 资源。
  - 仅 1 个 Activity、约 5 个源码类，冷启动飞快。
  - 内置简体中文（默认）与英文（`values-en`）资源。

## 环境要求

- Android 8.0（API 26）及以上设备（已在 **Android 16** 真机与 **WSA Android 13** 上实测）
- **体积明细（`v1.0.3`）**：
  - `Wishlist.apk`：**45,820 字节（44.75 KB）**，启用 APK Signature Scheme v2 + v3
  - `classes.dex`：54,024 字节原始 / 约 28 KB 压缩
  - `resources.arsc`：约 5.8 KB

## 从源码构建（Windows PowerShell）

本项目不依赖 Gradle，直接使用 JDK + Android SDK 命令行工具即可在数秒内完成编译、R8 压缩、资源优化与签名。

准备条件：
- **JDK 17+**（设置 `JAVA_HOME`）
- **Android SDK**（设置 `ANDROID_HOME`，需安装 `platforms;android-35`、`build-tools;35.0.0` 及 `cmdline-tools;latest`）

```powershell
# 使用默认调试签名构建（输出 dist/Wishlist.apk）
.\build.ps1

# 或指定自己的发布签名构建
$env:KEYSTORE_PATH = "C:\path\to\your-release.keystore"
$env:KEYSTORE_PASS = "your-store-password"
$env:KEY_ALIAS     = "your-key-alias"
$env:KEY_PASS      = "your-key-password"
.\build.ps1
```

> 请勿将 `.keystore` / `.jks` 等签名私钥文件提交到仓库（已加入 `.gitignore`）。

## 项目结构

```text
app/src/main/
├── AndroidManifest.xml
├── java/app/wishlist/md3/
│   ├── MainActivity.java      # 主界面、顶栏、汇总卡片切换、筛选、菜单与弹窗
│   ├── Md3.java               # Material Design 3 色彩/字体/圆角/水波纹引擎
│   ├── Md3OutlinedField.java  # 自定义带缺口浮动标签的 Outlined 输入框
│   ├── WishSheet.java         # Modal Bottom Sheet（新增/编辑愿望）
│   ├── SwipeRow.java          # 左右滑动删除容器
│   ├── WishItem.java          # 数据模型与精确金额解析/格式化
│   └── WishStore.java         # 本地 SharedPreferences + JSON 持久化
└── res/
    ├── drawable/              # 纯矢量图标与自适应图标图层
    ├── mipmap-anydpi-v26/     # Adaptive Icon（含 Android 13+ monochrome）
    ├── values/ & values-night/
    ├── values-v31/ & values-night-v31/
    └── values-en/             # 英文多语言资源
```

## 开源协议

本项目基于 [MIT License](LICENSE) 开源。
