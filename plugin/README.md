# dshgo-connector

DeepSeek Harness 的宿主插件：给 DSHGO 安卓客户端保持一条到中转服务器的反向 SSH 隧道。

## 安装

1. 打开 DeepSeek Harness 的 **插件** 页面。
2. 点 **添加插件**，选择本目录（`plugin/`）。
3. 确认插件行已启用。

## 配置

`cordis.patch.yml` 里给默认值，也可以在插件行里覆盖：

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

## 工作方式

插件激活时启动 `ssh -N -R <remotePort>:127.0.0.1:<localPort> <sshUser>@<sshHost>`，
断开后 5 秒重连；插件停用或 DSH 退出时结束进程。

## 许可

GPL-3.0-or-later / Apache-2.0 / MIT 三重许可，三者同时适用。
