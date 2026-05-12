# # ✨ 再见黑边 (CropBlackBars) - 智能截图去黑边工具

[![Kotlin](https://img.shields.io/badge/Kotlin-1.9.0-purple.svg)](https://kotlinlang.org/)
[![Compose](https://img.shields.io/badge/Jetpack%20Compose-2023.10.01-green.svg)](https://developer.android.com/jetpack/compose)
[![License](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

**再见黑边 (CropBlackBars)** 是一款专为安卓用户设计的轻量级、自动化的图片裁剪工具。它能智能识别截图中由于屏幕比例不匹配而产生的黑边，并进行一键批量裁剪，还原图片最纯净的内容。

---

## ## 🚀 核心功能

- **🎯 智能识别**：自动检测图片顶部和底部的黑边区域，实现像素级精准裁剪.
- **⚡ 批量处理**：支持多选图片，一键开启高效自动化处理流程。
- **🖱️ 拖拽选择**：精心设计的图片选择器，支持通过长按后拖拽快速勾选多张图片。
- **🗑️ 原图管理**：提供处理完成后自动删除原图的选项，节省手机存储空间。
- **✨ 现代 UI**：基于 Material 3 设计，拥有丝滑的动画效果和清爽的视觉风格。

---

## ## 🛠️ 相关技术栈

本项目采用了当前最前沿的安卓开发技术栈：

- **UI 框架**：[Jetpack Compose](https://developer.android.com/jetpack/compose) - 声明式 UI 编程，实现高性能、响应式的界面。
- **核心语言**：[Kotlin](https://kotlinlang.org/) - 现代化的编程语言，利用协程（Coroutines）处理异步图片处理任务。
- **图像处理**：[Android Graphics (Bitmap)](https://developer.android.com/reference/android/graphics/Bitmap) - 底层像素分析与高效图片裁剪逻辑。
- **图片加载**：[Coil](https://coil-kt.github.io/coil/) - 轻量级的 Kotlin 优先图片加载库。
- **架构组件**：
    - `Scaffold`, `TopAppBar`, `LazyVerticalGrid` 等 Material 3 组件。
    - `ActivityResultContracts` 处理媒体存储权限和文件删除请求。

---

## ## 📂 项目结构

```text
CropBlackBars/
├── app/
│   └── src/
│       └── main/
│           └── java/com/example/myapplication/
│               ├── MainActivity
.kt      # 主界面逻辑，包含 Compose UI 和图片获取
│               ├── ImageProcessor.kt   # 核心算法：黑边识别与图片裁剪逻辑
│               └── ui/theme/           # 主题配置：颜色 (Color.kt)、字体 (Type.kt) 等
├── build.gradle.kts                    # 项目构建配置
└── README.md                           # 项目说明文档
```

---

## ## 💡 如何使用

1. **刷新图库**：打开应用，点击右上角的刷新按钮获取本机图片。
2. **选择图片**：点击单张图片或**长按并滑动**来快速批量选择需要处理的截图。
3. **设置选项**：在底部操作栏勾选“完成后删除原图”（可选）。
4. **开始处理**：点击“开始处理”，稍等片刻，去黑边后的图片将自动保存至您的相册。

---

## ## 🤝 贡献与反馈

如果您有任何建议、Bug 反馈或想要贡献代码，欢迎提交 Issue 或 Pull Request！

---

## ## 📄 开源协议

本项目采用 [MIT License](LICENSE) 开源协议。
