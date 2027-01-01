# DSHGO 连接器 · DeepSeek Harness 宿主插件

[![License: GPL-3.0-or-later](https://img.shields.io/badge/license-GPL--3.0--or--later-blue.svg)](../LICENSE-GPLv3)
[![License: Apache 2.0](https://img.shields.io/badge/license-Apache%202.0-green.svg)](../LICENSE-APACHE)
[![License: MIT](https://img.shields.io/badge/license-MIT-yellow.svg)](../LICENSE-MIT)
[![DSH](https://img.shields.io/badge/DeepSeek%20Harness-plugin-4D6BFE.svg)](https://platform.deepseek.com/)
[![Node](https://img.shields.io/badge/Node.js-ESM-5FA04E.svg)](https://nodejs.org)

> DeepSeek Harness 的宿主插件：给 DSHGO 安卓客户端养着一条到中转服务器的反向 SSH 隧道。
> 装上它，手机在任何网络下点「一键登录云端 DSH」都能找到这台电脑上的 DSH。

```
[DSHGO connector] tunnel up: 134.175.134.173:20001 -> 127.0.0.1:6528
[DSHGO connector] tunnel exited (255), retrying in 5s...
[DSHGO connector] tunnel up: 134.175.134.173:20001 -> 127.0.0.1:6528
```

---

## 目录

- [一、直接安装](#一直接安装)
- [二、这是什么](#二这是什么)
- [三、软件介绍](#三软件介绍)
- [四、核心能力](#四核心能力)
- [五、工作方式](#五工作方式)
- [六、安装与运行](#六安装与运行)
- [七、配置项](#七配置项)
- [八、验证](#八验证)
- [九、许可](#九许可)
- [十、免责声明](#十免责声明)

---

## 一、直接安装

插件就在本目录，装进 DeepSeek Harness 的 Desktop 配置档即可：

```powershell
# 方式 A：命令行塞进配置档（与 DSH 桌面版同款 pnpm 安装）
$dsh = "C:\Users\<你>\AppData\Local\Programs\DeepSeek Harness\resources\runtime\cli\bin\dsh.cmd"
& $dsh plugin --profile desktop add "C:\path\to\dshgo-connector"

# 方式 B：图形界面（少一条命令）
# DeepSeek Harness → 插件 → 添加插件 → 选中本目录
```

装完在 **插件** 页面能看到「DSHGO 连接器」这一行，带图标和中文说明。

## 二、这是什么

`dshgo-connector` 是一个 **DeepSeek Harness 宿主插件（Host-only bundle）**，它只干一件事——把电脑上的 DSH Web UI 通过反向隧道送出去：

- 宿主（这台电脑）主动连中转服务器，**不需要公网 IP、不用开路由器端口**
- 手机上的 DSHGO 通过中转 + 口令门进到这台主机的 DSH
- 隧道挂了自动重连，DSH 退出自动收尾

它和 DSHGO 的分工：

| 侧 | 角色 | 负责 |
| --- | --- | --- |
| 手机端 | DSHGO（`com.dsh.android`） | 一键登录云端 DSH、展示会话、发系统通知 |
| 中转 | 134 服务器上的中继 | 口令门 + 推拉消息接口 + 转发到隧道 |
| 主机端 | **本插件** | 维持 `ssh -R` 反向隧道，保证中转那头始终有入口 |

## 三、软件介绍

| 项目 | 说明 |
| --- | --- |
| 插件名 | `dshgo-connector`（显示为「DSHGO 连接器」） |
| 类型 | DeepSeek Harness 宿主插件（Host-only bundle，无需依赖、无需构建） |
| 语言 | Node.js ESM 单文件 `index.js` |
| 依赖 | 系统自带 `ssh`（Windows OpenSSH 或 Git 自带 ssh 均可） |
| 配置文件 | `cordis.patch.yml`（插入插件行并给默认配置） |
| 详情页 | `docs/DETAIL.md`（插件详情页展示） |
| 图标 | `icon.svg`（自绘 D 标，不涉及第三方素材） |

## 四、核心能力

- **自动拉起反向隧道**：激活即执行 `ssh -N -R <remotePort>:127.0.0.1:<localPort> <sshUser>@<sshHost>`
- **断线自愈**：ssh 退出或启动失败后 5 秒重连，key 缺失时退避 60 秒再试
- **随插件生命周期收尾**：插件停用 / DSH 退出时自动 kill 掉 ssh 进程，不留僵尸
- **可配置**：主机、端口、用户名、私钥路径、本地端口都能在插件行里覆盖
- **完整展示元数据**：中英文标题描述、图标、详情文档，插件页里是人看得懂的一行

## 五、工作方式

```mermaid
sequenceDiagram
    participant P as DSH 主机（本插件）
    participant R as 中转服务器
    participant A as DSHGO 手机端
    P->>R: ssh -N -R 20001:127.0.0.1:6528
    A->>R: GET /?k=<口令>
    R-->>A: 302 + 会话 cookie
    A->>R: GET /（带 cookie）
    R->>P: 转发到 127.0.0.1:6528
    P-->>A: DSH Web UI
```

- 中转端口上的口令门由中转端管（裸访问只出登录页，不暴露主机）
- 插件只负责网络通路 + 主机侧自动批准：DSH 自己的配对请求由插件在后台 `decide(id, 'allow')`，手机端不需要人在电脑上点批准
- 设置面板「DSHGO 手机配对」只展示一个 6 位配对码（取自中继 `/__paircode`），手机 DSHGO 输入同一个码即可连接

## 六、安装与运行

1. 确认这台电脑的 DSH Web UI 在跑（默认 `127.0.0.1:6528`，可在插件配置里改 `localPort`）
2. 确认私钥存在：`~/.ssh/id_ed25519_main`（或在配置里填 `sshKey`）
3. 安装插件（见上）
4. 在 DSH 里确认插件行已启用，日志里看到 `tunnel up:` 即成功

## 七、配置项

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

| 字段 | 默认值 | 说明 |
| --- | --- | --- |
| `sshHost` | `134.175.134.173` | 中转服务器地址 |
| `sshUser` | `administrator` | 中转服务器登录用户 |
| `sshKey` | `~/.ssh/id_ed25519_main` | 登录中转服务器用的私钥 |
| `remotePort` | `20001` | 中转服务器上隧道监听的端口 |
| `localPort` | `6528` | 本机 DSH Web UI 端口 |
| `retryMs` | `5000` | 断开后重连间隔（毫秒） |
| `enabled` | `true` | 置 `false` 可临时关闭 |

## 八、验证

- 插件激活后进程列表里能看到它拉起的 `ssh … -R 20001:127.0.0.1:6528 …`
- 从外网访问中转：裸地址返回访问码登录页；带口令进入后拿到 DSH 主机页
- 手机 DSHGO 点「一键登录云端 DSH」能开到主机页面

## 九、许可

本项目采用 **GPL-3.0-or-later / Apache-2.0 / MIT** 三重许可，三项许可同时适用、必须同时遵守（不是任选其一）：

- [GNU General Public License v3.0 or later (GPL-3.0-or-later)](../LICENSE-GPLv3)
- [Apache License 2.0](../LICENSE-APACHE)
- [MIT License](../LICENSE-MIT)

Copyright © 2026 bjtintin1986

## 十、免责声明

- 本插件是 DeepSeek Harness 的第三方社区插件，与 DeepSeek AI 官方无隶属关系。
- 中转服务器、端口与私钥由使用者自行准备，请勿把 DSH 暴露在不可信网络中。
- 使用本插件产生的网络流量与账号数据由使用者自行承担。
