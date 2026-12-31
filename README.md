# DSHGO · DeepSeek Harness 安卓客户端

[![License: GPL-3.0-or-later](https://img.shields.io/badge/license-GPL--3.0--or--later-blue.svg)](LICENSE-GPLv3)
[![License: Apache 2.0](https://img.shields.io/badge/license-Apache%202.0-green.svg)](LICENSE-APACHE)
[![License: MIT](https://img.shields.io/badge/license-MIT-yellow.svg)](LICENSE-MIT)
[![Kotlin](https://img.shields.io/badge/Kotlin-1.9.24-7F52FF.svg)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material3-4285F4.svg)](https://developer.android.com/jetpack/compose)
[![Platform](https://img.shields.io/badge/platform-Android%208.0%2B-lightgrey.svg)](#)

> DeepSeek Harness 的安卓客户端：在手机上打开你电脑/服务器上运行的 DSH Web UI。
> 支持**DSH 账号登录**（DeepSeek 账号登录页）、**自定义 Harness 地址**、**Remote 账号登录（dsh.r2049.cn）**、**返回/前进/刷新**、**文件选择上传**，横屏竖屏自适应。

```
[DSHGO]   com.dsh.android · v1.2.3
[DSH]     npx @deepseek-ai/dsh web --no-open → http://127.0.0.1:3080
```

---

## 目录

- [一、这是什么](#一这是什么)
- [二、软件介绍](#二软件介绍)
- [三、核心能力](#三核心能力)
- [四、界面预览](#四界面预览)
- [五、安装与使用](#五安装与使用)
- [六、构建](#六构建)
- [七、许可证](#七许可证)
- [八、免责声明](#八免责声明)

---

## 一、这是什么

DSHGO 是 **DeepSeek Harness（dsh）的安卓客户端**。它把 DeepSeek Harness 自带的 Web UI 装进一个原生安卓外壳里，让你在手机上直接使用电脑或服务器上的 Harness：

- 电脑端执行 `npx @deepseek-ai/dsh web --no-open` 启动 DSH Web UI
- 手机与电脑处于同一局域网时，填入 `http://<电脑IP>:3080`
- 使用隧道 / Remote 时，填入对应的转发地址

App 会记住上次的连接地址，下次打开直达工作界面。

## 二、软件介绍

| 项目 | 说明 |
| --- | --- |
| 应用名 | DSHGO |
| 包名 | `com.dsh.android` |
| 版本 | v1.1.0 |
| 平台 | Android 8.0+（minSdk 26，targetSdk 34） |
| 语言/框架 | Kotlin 1.9.24 · Jetpack Compose（Material 3） · Android WebView |
| 连接方式 | 自定义 Web UI 地址（默认 `http://<主机>:3080`）或 dmirror Remote 账号登录（`https://dsh.r2049.cn`） |

## 三、核心能力

- **一键连接**：输入 DSH Web UI 地址 → 自动补全 `http://` → 进入工作界面
- **Remote 账号登录**：不连自己的电脑时，点「Remote 账号登录」打开 `dsh.r2049.cn`，登录同一账号后选择在线 Host 即可远程使用
- **原生体验**：沉浸式状态栏、深/浅色主题跟随系统、返回键优先 WebView 历史
- **文件上传**：支持 Harness Web UI 中的 `<input type=file>` 选择图片/文件上传
- **连接容错**：地址无法访问时给出错误页，可一键重试或修改地址
- **记住地址**：地址保存在本机 `SharedPreferences`

## 四、界面预览

| 连接页 | 连接页（已填地址） |
| --- | --- |
| ![连接](app/src/test/snapshots/images/com.dsh.android_ScreenshotTest_setupScreen.png) | ![连接-已填](app/src/test/snapshots/images/com.dsh.android_ScreenshotTest_setupScreenWithUrl.png) |

## 五、安装与使用

1. 下载最新 `app-debug.apk` 并安装到手机
2. 在电脑/服务器上启动 DeepSeek Harness Web：
   ```bash
   npx @deepseek-ai/dsh web --no-open
   ```
   默认监听 `http://127.0.0.1:3080`
3. 手机打开 DSHGO，输入可达的地址（同一 Wi‑Fi 用 `http://<电脑局域网IP>:3080`；远程用隧道地址）
4. 点击「连接」即可进入 DeepSeek Harness

## 六、构建

环境要求：JDK 17、Gradle 8.7、Android SDK 34（`platform-tools`、`platforms;android-34`、`build-tools;34.0.0`）。

```bash
echo "sdk.dir=/path/to/android-sdk" > local.properties
gradle assembleDebug
# 产物：app/build/outputs/apk/debug/app-debug.apk
```

界面截图由 Paparazzi 在 JVM 上渲染：

```bash
gradle recordPaparazziDebug
# 快照输出：app/src/test/snapshots/images/
```

工程结构：

```
app/src/main/java/com/dsh/android/
└── MainActivity.kt    # 连接页 / WebView 浏览器页 / 主题
```

## 七、许可证

本项目采用 **GPL-3.0-or-later / Apache-2.0 / MIT** 三重许可，三项许可同时适用、必须同时遵守（不是任选其一）：

- [GNU General Public License v3.0 or later (GPL-3.0-or-later)](LICENSE-GPLv3)
- [Apache License 2.0](LICENSE-APACHE)
- [MIT License](LICENSE-MIT)

Copyright © 2026 bjtintin1986

## 八、免责声明

- 本项目为 DeepSeek Harness 的非官方移动端容器，与 DeepSeek AI 官方无隶属关系。
- 使用本软件产生的账号、数据与费用由使用者自行承担。
- 连接地址及网络环境由使用者自行配置，请勿将 DSH Web 暴露在不可信网络中。
