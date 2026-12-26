# 📡 协议实现说明

本文档描述 NRL Radio Communicator 对 **NRLLink v2.0.0** 接口规范的实现细节。
协议常量定义见 [`src/main/java/com/nrl/nrlmod/network/NRLProtocol.java`](../src/main/java/com/nrl/nrlmod/network/NRLProtocol.java)，
报文编解码见 [`NRLPacket.java`](../src/main/java/com/nrl/nrlmod/network/NRLPacket.java)。

## 1. NRL21 二进制协议（UDP）

- 传输层：UDP，默认端口 `60050`
- 报文结构：**48 字节固定头部 + 可变长度数据载荷**
- 字节序：**大端序 (Big-Endian)**
- 版本标识：`"NRL2"`（4 字节魔数）

### 1.1 报文头布局（48 字节）

| 偏移 | 长度 | 字段 | 说明 |
|---:|---:|---|---|
| 0 | 4 | version | 固定 `"NRL2"` |
| 4 | 2 | length | 报文总长度（含头部+载荷） |
| 6 | 3 | dmrid | 设备 DMR ID |
| 9 | 11 | password | 设备密码 |
| 20 | 1 | type | 数据包类型 |
| 21 | 1 | status | 状态标志 |
| 22 | 2 | count | 计数器（循环） |
| 24 | 6 | callSign | 呼号（ASCII，`\0` 结尾） |
| 30 | 1 | ssid | 设备 SSID |
| 31 | 1 | devModel | 设备型号 |
| 32 | 6 | origCallSign | 原始呼号 |
| 38 | 1 | origSsid | 原始 SSID |
| 39 | 4 | origIp | 原始 IP 地址 |
| 43 | 5 | reserved | 保留 |
| 48 | n | data | 数据载荷 |

### 1.2 数据包类型（Type）

| Type | 名称 | 本模组用途 |
|:---:|---|---|
| 0 | CONTROL | 控制 |
| 1 | VOICE_G711 | 语音发射与接收（G.711 A-law，8 kHz，20 ms/帧） |
| 2 | HEARTBEAT | 每秒发送一次，超过 6 秒未收到有效回包时不显示在线 |
| 3 | DEVICE_CONFIG | 设备配置 |
| 5 | TEXT_MESSAGE | 文本消息（支持 `[text]` 等前缀子类型） |
| 6 | CONTROL_CHANNEL | 频道控制 |
| 7 | DEVICE_OP | 设备操作指令 / 群组列表 CSV / 群组切换 |
| 8 | VOICE_OPUS | Opus 语音（预留） |
| 9 | SERVER_VOICE | 服务器下发语音（与 Type=1 共用收听路径） |
| 11 | AT_COMMAND | AT 命令 |
| 12 | COM_PASSTHROUGH | 串口透传 |

### 1.3 设备型号（DevModel）

| 值 | 含义 |
|:---:|---|
| 0 | 硬件电台 |
| 100 | 微信小程序 |
| 101 | Android |
| 102 | iOS |

### 1.4 连接状态与回执

发出心跳只表示客户端可以发送。来自目标地址、端口且版本和总长度完整的响应才更新在线时间。切换服务器会取消旧连接、终止 PTT，并清空旧的频道、消息、发言人和心跳记录。收发计数每个报文只增加一次。

频道列表通过 Type 7 的 `0x02` 子类型获取，按 UTF-8 解析。Type 7 的 `0x01` 请求携带 4 字节大端频道 ID。发出请求后保持当前频道不变，等待 Type 5 的 `ID,名称` 回执。等待期间禁用发射与发送消息，超时后允许重试。普通设备发送的 `[text]123,hello` 按聊天消息显示。

## 2. NRLLink HTTP API

通过 JDK 自带的 `HttpURLConnection` 和 `CompletableFuture` 异步实现（见 [`NRLHttpClient.java`](../src/main/java/com/nrl/nrlmod/network/NRLHttpClient.java)），登录采用 JWT Token 认证。

| 功能 | 方法与路径 | 说明 |
|---|---|---|
| 用户登录 | `POST /user/login` | 获取 JWT Token |
| 用户信息 | `GET /user/info` | 查询用户详情（保留接口） |
| 服务器列表 | `GET /platform/list` | 自动拉取所有可用 NRLLink 服务器 |
| 在线设备 | `POST /device/list` | 设备实时状态列表 |
| 群组列表 | `POST /group/list/mini` | 群组精简列表 |
| 创建房间 | `POST /group/create` | 创建群组（需 admin 权限） |
| 更新房间 | `POST /group/update` | 更新群组（需 admin 权限） |
| 删除房间 | `POST /group/delete` | 删除群组（需 admin 权限） |
| 修改资料 | `POST /user/profile/update` | 更新个人资料（含密码） |
| 修改密码 | `POST /user/password` | 单独修改密码 |
| MDC 反查 | `GET /user/mdcid` | ID 反查呼号 |
| DMR 反查 | `GET /user/dmrid` | DMR ID 反查呼号 |

游戏面板主动访问的 HTTP 接口只有 `/platform/list`。表内其余方法为库接口，面板的语音、频道和聊天直接走 UDP。

## 3. 音频链路

| 环节 | 实现 |
|---|---|
| 编解码 | G.711 A-law（[`G711ALaw.java`](../src/main/java/com/nrl/nrlmod/audio/G711ALaw.java)），A-law ↔ 16-bit PCM |
| 采样率 | 8 kHz，帧长 20 ms |
| 采集 | `javax.sound.sampled`（[`AudioCapture.java`](../src/main/java/com/nrl/nrlmod/audio/AudioCapture.java)），支持设备选择与输入增益 |
| 播放 | `javax.sound.sampled`（[`AudioPlayer.java`](../src/main/java/com/nrl/nrlmod/audio/AudioPlayer.java)），支持设备选择与输出音量 |

麦克风和扬声器优先用 8 kHz 单声道 PCM，设备仅支持 48 或 44.1 kHz 时按 20 ms 帧转换。输入在按下 PTT 后打开，松开时停止采集并发送状态位为 0、载荷为空的语音结束包。切换输入设备和失焦也会停止发射。

---

> 本模组由 78han 团队研发。协议规范如有更新，欢迎提交 Issue / PR。
