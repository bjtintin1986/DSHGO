# DSHGO · DeepSeek Harness 安卓客户端 & 宿主插件

[![Release](https://img.shields.io/badge/release-v1.3.3-blue.svg)](https://github.com/bjtintin1986/DSHGO/releases)
[![License](https://img.shields.io/badge/license-GPL--3.0--or--later%20%7C%20Apache--2.0%20%7C%20MIT-blue.svg)](LICENSE-GPLv3)
[![DSH](https://img.shields.io/badge/DeepSeek%20Harness-plugin-4D6BFE.svg)](https://platform.deepseek.com/)
[![Kotlin](https://img.shields.io/badge/Kotlin-1.9.24-7F52FF.svg)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material3-4285F4.svg)](https://developer.android.com/jetpack/compose)
[![Platform](https://img.shields.io/badge/platform-Android%208.0%2B-lightgrey.svg)](#)


简体中文 | [English](README.en.md)
> DeepSeek Harness（dsh）的安卓客户端 + 电脑端宿主插件，**一套程序两半**：
> 手机端 `app/`（DSHGO APK）与电脑端 `dshgo-connector/`（DeepSeek Harness 插件），同仓库发布、同版本号。
> 支持**一键登录云端 DSH**、**自定义局域网地址**、**会话消息推送通知**、**文件选择上传**、横竖屏自适应与**全新自绘矢量图标**。

```
[DSHGO]   com.dsh.android · v1.3.3
[DSH]     DSH Web UI  · 127.0.0.1:6528
[Plugin]  dshgo-connector 1.3.3 → 反向隧道 20001 → 中继 → 手机
```

---

## 目录

- [一、直接下载](#一直接下载)
- [二、这是什么](#二这是什么)
- [三、软件介绍](#三软件介绍)
- [四、核心能力](#四核心能力)
- [五、界面预览](#五界面预览)
- [六、架构与原理](#六架构与原理)
- [七、安装](#七安装)
- [八、快速开始](#八快速开始)
- [九、DSH 端插件 dshgo-connector](#九dsh-端插件-dshgo-connector)
- [十、配置说明](#十配置说明)
- [十一、中继与口令门](#十一中继与口令门)
- [十二、开发与构建](#十二开发与构建)
- [十三、更新日志](#十三更新日志)
- [十四、许可](#十四许可)
- [十五、免责声明](#十五免责声明)

---

## 一、直接下载

**发布页**：<https://github.com/bjtintin1986/DSHGO/releases>

**国内镜像（同步）**：

- Gitee：<https://gitee.com/tintin1986/DSHGO>
- GitCode：<https://gitcode.com/tintin1986/DSHGO>
- CNB：<https://cnb.cool/tintin1986/DSHGO>

### 1. 安卓客户端（手机装这个）

| 文件 | 说明 |
|---|---|
| `dshgo-1.3.4.apk` | 安卓客户端安装包（8.7 MB，Android 8.0+，debug 签名可直接装） |

```bash
adb install -r dshgo-1.3.4.apk
# 或把 apk 传进手机，点开直接安装
```

### 2. DSH 宿主插件（电脑装这个）

| 文件 | 说明 |
|---|---|
| `dshgo-connector-1.3.3.tgz` | DeepSeek Harness 宿主插件安装包（5.6 KB，含 `index.js`、`client.js`、`cordis.patch.yml`、`locale/`、`icon.svg`、`docs/`） |

```bash
dsh plugin --profile desktop add ./dshgo-connector-1.3.3.tgz
# 或：DeepSeek Harness → 插件 → 添加插件 → 选本地目录 dshgo-connector/
```

数据卡：不存在（插件与手机均直连你自己的中继，不收集数据）。

## 二、这是什么

DSHGO 把 DeepSeek Harness 自带的 Web UI 装进一个原生安卓外壳，让你在手机上使用电脑上的 Harness：

- 电脑端 `dshgo-connector` 插件维持一条反向 SSH 隧道，把本机 DSH Web UI（默认 `127.0.0.1:6528`）送到中继；
- 中继带访问码口令门：外人裸访问只会看到一个要访问码的登录页；
- 手机 App 点「一键登录云端 DSH」，自动带上口令进到你的主机页面；
- 同一 Wi‑Fi 时也可以直接填 `http://<电脑IP>:3080` 连接。

### 适用场景

| 场景 | 使用方式 |
|---|---|
| 在外面用手机连着家里的电脑 | 一键登录云端 DSH（走中继 + 口令门） |
| 手机和电脑在同一个 Wi‑Fi | 填 `http://<电脑局域网IP>:3080`，点「连接」 |
| 想把会话提醒推到手边 | App 前台服务轮询中继，弹系统通知 |
| 自己搭中继 | 中继只要求 3 个接口，详见[第十一节](#十一中继与口令门) |

## 三、软件介绍

| 项目 | 说明 |
| --- | --- |
| 应用名 | DSHGO |
| 包名 | `com.dsh.android` |
| 版本 | v1.3.3（versionCode 13） |
| 平台 | Android 8.0+（minSdk 26，targetSdk 34） |
| 语言/框架 | Kotlin 1.9.24 · Jetpack Compose（Material 3） · Android WebView |
| 手机端入口 | `app/`（Gradle 工程） |
| 电脑端插件 | `dshgo-connector/`（DeepSeek Harness Host-only bundle，Node.js ESM） |
| 连接方式 | 一键登录云端（中继 + 口令门）或自定义 Web UI 地址 |

## 四、核心能力

| 能力 | 说明 | 位置 |
|---|---|---|
| 一键登录云端 | 点主按钮直达你的 DSH 主机，不填地址 | `MainActivity.kt` → `cloudEntryUrl()` |
| 地址不外露 | 云端入口地址+口令十六进制混淆保存；顶栏只显示「云端 DSH · 已连接」 | `MainActivity.kt` |
| 自定义地址 | 自动补全 `http://`，填入即可连接局域网 DSH | `normalizeUrl()` |
| 记住地址 | 地址保存在本机 `SharedPreferences` | `dsh_prefs` |
| 文件上传 | 支持 Web UI 中的 `<input type=file>` | `onShowFileChooser` |
| 会话消息推送 | 前台服务每 15 秒拉中继 `/__pull`，新消息弹系统通知 | `PushService.kt` |
| 深链唤起 | `dshgo://open?url=...` 直接跳到指定地址 | `AndroidManifest.xml` |
| 反向隧道 | 插件自动拉起并看护 `ssh -R` 隧道，断线 5 秒重连 | `dshgo-connector/index.js` |

## 五、界面预览

| 连接页（新图标 + 推送通知） | 云端登录后进入 DSH 主机页 |
| --- | --- |
| ![连接](app/src/test/snapshots/images/com.dsh.android_ScreenshotTest_setupScreen.png) | ![主机](app/src/test/snapshots/images/com.dsh.android_ScreenshotTest_setupScreenWithUrl.png) |

## 六、架构与原理

```mermaid
flowchart LR
  APP[DSHGO 安卓端 app/] -->|一键登录云端: 口令| RELAY[中继服务器<br/>口令门 + /__push /__pull]
  APP -->|局域网 http://IP:3080| DSHWEB
  RELAY -->|127.0.0.1:20001| TUN[反向 SSH 隧道]
  TUN -->|dshgo-connector 插件| DSHWEB[DSH Web UI<br/>127.0.0.1:6528]
```

1. **插件侧**：`dshgo-connector` 激活时执行 `ssh -N -R 20001:127.0.0.1:6528 用户@中继`，断开 5 秒后重连。
2. **中继侧**：路由把 `30001` 收到的请求转发到隧道；未带口令时只返回访问码登录页。
3. **手机侧**：WebView 带口令访问中继 → 302 下发 cookie → 打开 DSH 主机页；顶栏隐藏 URL。

## 七、安装

1. 电脑上装好 DeepSeek Harness，确认 Web UI 在跑（默认端口 `6528`）。
2. 电脑端装入 `dshgo-connector` 插件（见上）。
3. 手机安装 `dshgo-1.3.3.apk`。
4. 确认中继可达、口令一致。

## 八、快速开始

1. 在电脑 DSH **设置 → DSHGO 手机配对** 里看 6 位配对码。
2. 手机打开 DSHGO，把 6 位配对码填进「配对码」点 **配对**；App 校验通过后自动进入你电脑上的 DSH（无需在电脑上再点批准，插件会自动批准 DSH 的配对请求）。
3. 已绑定主机时可点 **云端直连登录** 一步到位；也可以填「电脑 DSH 地址」点 **连接** 走局域网。
4. 在 Web UI 里正常使用；需要改连其他地址时点右上角 **改地址**。

### 登录与配对（主推：申请配对）

| 方式 | 操作 | 说明 |
| --- | --- | --- |
| **申请配对**（主推） | 手机「连接到此 Host」页点 **申请配对** → 拿到 6 位配对码 → 电脑上 **设置 → 远程连接 → 配对请求** 点批准 | 一次批准，之后自动登录；不用复制令牌 |
| 登录令牌（备用） | 电脑浏览器打开 `http://127.0.0.1:6528/` → **设置 → 远程连接** → 复制「登录链接」→ 手机粘贴 | 令牌跟 Host 进程绑定，DSH 重启就换新 |

> DSH 桌面窗口里没有「远程连接」面板，要在浏览器打开 Web UI 才能看到配对请求和登录链接。

## 九、DSH 端插件 dshgo-connector

完整说明见 [dshgo-connector/README.md](dshgo-connector/README.md)。

| 字段 | 默认值 | 说明 |
| --- | --- | --- |
| `sshHost` | `134.175.134.173` | 中继服务器地址 |
| `sshUser` | `administrator` | 中继服务器登录用户 |
| `sshKey` | `~/.ssh/id_ed25519_main` | 登录中继用的私钥 |
| `remotePort` | `20001` | 中继上隧道监听端口 |
| `localPort` | `6528` | 本机 DSH Web UI 端口 |
| `retryMs` | `5000` | 断开重连间隔 |
| `enabled` | `true` | 置 `false` 临时关闭 |

## 十、配置说明

`cordis.patch.yml` 给默认值，也可以在插件行里覆盖：

```yaml
- insert:
    - id: dshgo-connector
      name: dshgo-connector
      config:
        sshHost: 134.175.134.173
        sshUser: administrator
        sshKey: "C:/Users/<you>/.ssh/id_ed25519_main"
        remotePort: 20001
        localPort: 6528
        enabled: true
```

## 十一、中继与口令门

中继是一个 Node.js 单文件服务（`router.js`），只做三件事：

| 路径 | 方法 | 作用 |
| --- | --- | --- |
| `/` | GET | 无 cookie → 访问码登录页；有 cookie → 转发到 DSH 主机 |
| `/__gate` | POST | 校验访问码，种下 HttpOnly cookie |
| `/__push` `/__pull` | POST / GET | 口令保护的会话消息推 / 拉接口 |

## 十二、开发与构建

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
dshgo-android/
├── app/                      # 安卓客户端（Kotlin + Compose + WebView）
│   └── src/main/java/com/dsh/android/
│       ├── MainActivity.kt   # 连接页 / 浏览器页 / 主题 / 深链
│       └── PushService.kt    # 会话消息推送前台服务
└── dshgo-connector/          # DeepSeek Harness 宿主插件
    ├── index.js              # 反向隧道守护
    ├── cordis.patch.yml      # 插件注册
    ├── locale/               # 中英文展示元数据
    ├── docs/DETAIL.md        # 插件详情页
    └── icon.svg
```

## 十三、更新日志

### v1.4.0
- 在线升级实测版本：启动自动检查 → 弹「发现新版本 1.4.0」→ 立即更新 → 下载并拉起安装器
- 登录页输入框占位文字「配对码（6 位数字）」「电脑 DSH 地址」居中显示，输入内容也居中
- 其余同 1.3.10

### v1.3.10
- 全新扁平化图标：深蓝底 + 蓝色大肥鱼（鲸）造型，肚子上带终端提示符 `>_`，一眼认出是 DSH 又不撞官方鲸鱼标
- 插件面板图标同步换成同一只鲸

### v1.3.9
- 中转地址改为由 `dsh.hubgeek.top` 下发：App 与插件启动时拉取 `dshgo-relays.json`，按列表顺序探测/接入，第一台不通自动切下一台（多 IP 冗余）
- 拉取失败回落上次缓存的列表，再回落到内置默认地址
- 插件 v1.3.8：隧道按中转列表轮换，短命退出（<15s）自动切下一个中转并每轮启动前刷新列表

### v1.3.8
- 普通更新与强制更新分离：`latest.json` 的 `app.force` 或 `app.minVersion` 命中时，App 启动后自动下载并拉起安装（强制更新）；否则只弹确认框（立即更新 / 稍后）
- App 启动时静默检查一次更新，手动「检查更新」照旧可用

### v1.3.7
- 在线更新：App 登录页「检查更新」→ 读 latest.json（国内 CNB → GitCode，国外 GitHub）→ 下载 APK 并拉起安装
- 电脑端插件启动及每 6 小时读 latest.json，有新版自动下载 dshgo-connector tgz 覆盖并记日志（重启 DSH 生效）
- latest.json 放在仓库根目录，四平台各自的下载链接都在里面

### v1.3.3
- 新自绘矢量图标（深海军蓝底 + 蓝色 D 环 + 青色 chevron + 橙色下划线），通知栏配同款单色图标
- 登录页简化：「一键登录云端 DSH」直达，下面是「电脑 DSH 地址 + 连接」
- 中继口令门：裸访问只出访问码登录页，App 内不显示任何 URL
- 云端入口改走 IP + 口令，绕开未备案拦页
- 新增 Capy 会话消息推送：前台服务每 15 秒轮询中继，弹系统通知
- 附带 DeepSeek Harness 宿主插件 `dshgo-connector` 1.3.3：自动维持反向 SSH 隧道

### v1.3.1
- 新图标、登录页改版、中继口令门、云端入口隐藏地址

### v1.3.0
- Remote 账号登录、深链 `dshgo://open?url=`、WebView 输入框光标修复

## 十四、许可

本项目采用 **GPL-3.0-or-later / Apache-2.0 / MIT** 三重许可，三项许可同时适用、必须同时遵守（不是任选其一）：

- [GNU General Public License v3.0 or later (GPL-3.0-or-later)](LICENSE-GPLv3)
- [Apache License 2.0](LICENSE-APACHE)
- [MIT License](LICENSE-MIT)

Copyright © 2026 bjtintin1986

## 十五、免责声明

- 本项目为 DeepSeek Harness 的非官方移动端容器与第三方社区插件，与 DeepSeek AI 官方无隶属关系。
- 使用本软件产生的账号、数据与费用由使用者自行承担。
- 连接地址、中继与网络环境由使用者自行配置，请勿将 DSH Web 暴露在不可信网络中。
