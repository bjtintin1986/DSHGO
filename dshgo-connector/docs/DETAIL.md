# DSHGO 连接器

这个插件让 DeepSeek Harness 主机保持一条到 DSHGO 中转服务器的反向 SSH 隧道，
手机上的 DSHGO 客户端就能在任何网络下打开这台主机的 Web UI。

## 它做什么

- 宿主插件启动时拉起一条反向隧道：`ssh -N -R <remotePort>:127.0.0.1:<localPort> <sshUser>@<sshHost>`
- 隧道断开或 ssh 退出后每 5 秒自动重连
- 插件停用或 DSH 退出时自动关掉隧道进程

## 配置项

| 字段 | 默认值 | 说明 |
| --- | --- | --- |
| `sshHost` | `134.175.134.173` | 中转服务器地址 |
| `sshUser` | `administrator` | 中转服务器登录用户 |
| `sshKey` | `~/.ssh/id_ed25519_main` | 登录中转服务器用的私钥 |
| `remotePort` | `20001` | 中转服务器上隧道监听的端口 |
| `localPort` | `6528` | 本机 DeepSeek Harness Web UI 端口 |
| `enabled` | `true` | 置为 `false` 可临时关闭 |

## 使用步骤

1. 在 **插件** 页面安装本目录（**添加插件** → 选择本地目录）。
2. 确认中转服务器上 `remotePort` 对应的转发已指向本插件建立的反向隧道。
3. 在 DSH **设置 → DSHGO 手机配对** 面板里取 6 位配对码；手机 DSHGO 输入这个码点「配对」→ App 校验通过后进入主机页面，插件在后台自动批准 DSH 的配对请求（日志 `auto-approved pairing <code>`），几秒后直接进入会话。

## 说明

- 插件只负责打通网络，登录到主机仍由 DeepSeek Harness 自己的「连接到此 Host」页管理；主推「申请配对」一次批准，之后自动登录（登录令牌链接作为备用）。
- 如果中转与本机端口不同，在插件配置里改 `sshHost`、`sshUser`、`sshKey`、`remotePort`、`localPort` 即可。
