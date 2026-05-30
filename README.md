# 再见黑边 (CropBlackBars) - 智能截图去黑边工具

[![Kotlin](https://img.shields.io/badge/Kotlin-Android-purple.svg)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-green.svg)](https://developer.android.com/jetpack/compose)
[![Min SDK](https://img.shields.io/badge/minSdk-28-blue.svg)](https://developer.android.com/about/versions/pie)

**再见黑边 (CropBlackBars)** 是一款专为安卓用户设计的轻量级、自动化图片裁剪工具。它能智能识别截图中由于屏幕比例不匹配而产生的黑边，并进行一键批量裁剪，还原图片纯净内容。

---

## 核心功能

- **智能识别**：自动检测图片顶部和底部的黑边区域，实现像素级裁剪。
- **批量处理**：支持多选图片，一键开启自动化处理流程。
- **拖拽选择**：内置图片选择器，支持通过长按后拖拽快速勾选多张图片。
- **原图管理**：提供处理完成后自动删除原图的选项，节省手机存储空间。
- **现代 UI**：基于 Material 3 设计，交互清爽流畅。

---

## 技术栈

| 分类 | 技术 / 依赖 |
| :--- | :--- |
| 开发语言 | Kotlin |
| UI 框架 | Jetpack Compose + Material 3 |
| 异步处理 | Kotlin Coroutines |
| 图像处理 | Android Graphics (`Bitmap`) |
| 图片加载 | Coil Compose (`io.coil-kt:coil-compose:2.4.0`) |
| 系统组件 | `ActivityResultContracts`（媒体存储权限与删除请求） |
| 构建与兼容 | Gradle Kotlin DSL · `minSdk 28` / `targetSdk 34` / `compileSdk 34` · Java 8 |

---

## 项目结构

```text
CropBlackBars/
├── app/
│   ├── build.gradle.kts                    # 应用模块依赖与 SDK 配置
│   └── src/main/java/com/example/myapplication/
│       ├── MainActivity.kt                 # 主界面逻辑（Compose UI 与图片获取）
│       ├── ImageProcessor.kt               # 核心算法：黑边识别与图片裁剪
│       └── ui/theme/                       # Material 3 主题配置
├── build.gradle.kts                        # 根项目构建配置
└── README.md                               # 项目说明文档
```

---

## 如何使用

1. **刷新图库**：打开应用，点击右上角的刷新按钮获取本机图片。
2. **选择图片**：点击单张图片或**长按并滑动**快速批量选择需要处理的截图。
3. **设置选项**：在底部操作栏勾选“完成后删除原图”（可选）。
4. **开始处理**：点击“开始处理”，去黑边后的图片将自动保存至相册。

---

## 贡献与反馈

如有建议、Bug 反馈或想要贡献代码，欢迎提交 Issue 或 Pull Request。
