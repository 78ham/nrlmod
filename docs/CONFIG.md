# ⚙️ 配置文件参考

配置文件位于 `<游戏目录>/config/nrlmod.json`，JSON 格式。在游戏中按 `N` 打开面板。服务器页输入内容先保留为草稿，点击「保存」「连接」或选择目录条目后才写入文件。「保存」不会改变当前会话。音量、设备与 HUD 选项即时更新。

## 完整字段

```json
{
  "server.host": "m.nrlptt.com",
  "server.udp_port": 60050,
  "server.web_port": 8080,
  "server.use_https": false,
  "platform.host": "nrlptt.com",
  "device.callsign": "N0CALL",
  "device.ssid": 1,
  "device.dmrid": "123456",
  "device.password": "",
  "device.ssid_auto_suffix": true,
  "auth.username": "",
  "auth.password": "",
  "auth.auto_login": true,
  "auth.save_credentials": true,
  "audio.auto_connect": false,
  "audio.muted_on_start": false,
  "audio.input_device": "",
  "audio.output_device": "",
  "audio.input_gain": 1.0,
  "audio.output_volume": 1.0,
  "group.default_group_id": 0,
  "hud.enabled": true,
  "hud.corner": 0,
  "hud.x": 4,
  "hud.y": 4
}
```

## 字段说明

### 服务器（server.*）

| 字段 | 类型 | 默认值 | 说明 |
|---|---|---|---|
| `server.host` | string | `m.nrlptt.com` | NRLLink 服务器地址（域名或 IP） |
| `server.udp_port` | int | `60050` | UDP 端口，1 至 65535 |
| `server.web_port` | int | `8080` | HTTP API 端口 |
| `server.use_https` | bool | `false` | HTTP API 是否使用 HTTPS |
| `platform.host` | string | `nrlptt.com` | 服务器列表（平台中心）拉取地址 |

### 设备（device.*）

| 字段 | 类型 | 默认值 | 说明 |
|---|---|---|---|
| `device.callsign` | string | `N0CALL` | 1 至 6 个英文字母、数字或斜杠，保存为大写 |
| `device.ssid` | int | `1` | 呼号 SSID 后缀，0 至 255 |
| `device.dmrid` | string | `123456` | 十进制 DMR ID，0 至 16777215 |
| `device.password` | string | `""` | 最多 11 个可打印 ASCII 字符，可留空 |
| `device.ssid_auto_suffix` | bool | `true` | 呼号-SSID 冲突时自动递增 SSID（`BH4RPN-1` → `BH4RPN-2`） |

### 频道（group.*）

| 字段 | 类型 | 默认值 | 说明 |
|---|---|---|---|
| `group.default_group_id` | int | `0` | 0 为公共大厅，正数为连接后请求的频道 ID |

### 认证（auth.*）

以下为旧配置保留字段。面板使用设备参数建立 UDP 会话，服务器目录只使用 `platform.host`。打开面板不会自动发起 HTTP 账号登录。

| 字段 | 类型 | 默认值 | 说明 |
|---|---|---|---|
| `auth.username` | string | `""` | 平台登录用户名 |
| `auth.password` | string | `""` | 平台登录密码 |
| `auth.auto_login` | bool | `true` | 保留的自动登录偏好 |
| `auth.save_credentials` | bool | `true` | 本地保存凭据（明文存储于本机，请知悉） |

### 音频（audio.*）

| 字段 | 类型 | 默认值 | 说明 |
|---|---|---|---|
| `audio.auto_connect` | bool | `false` | 启动游戏后自动连接服务器 |
| `audio.muted_on_start` | bool | `false` | 启动时保持静音 |
| `audio.input_device` | string | `""` | 麦克风设备名（空 = 系统默认，面板内选择） |
| `audio.output_device` | string | `""` | 扬声器设备名（空 = 系统默认，面板内选择） |
| `audio.input_gain` | double | `1.0` | 输入增益，范围 0.1 – 5.0 |
| `audio.output_volume` | double | `1.0` | 输出音量，范围 0.1 – 5.0 |

### HUD（hud.*）

| 字段 | 类型 | 默认值 | 说明 |
|---|---|---|---|
| `hud.enabled` | bool | `true` | 是否显示 HUD 覆盖层 |
| `hud.corner` | int | `0` | 0 左上、1 右上、2 左下、3 右下 |
| `hud.x` | int | `4` | 距所选角落的水平偏移（GUI 像素） |
| `hud.y` | int | `4` | 距所选角落的垂直偏移（GUI 像素） |

## 界面行为

- HUD 只在游戏画面中显示，打开聊天、背包或其他界面时会暂时隐藏。右上角预留原版教程通知区域。窗口较窄时，底部 HUD 向上避开快捷栏和状态条，必要时自动收窄，为准星留出空间。原偏移值仍保存在配置中。
- 输入设备在下一次按下 PTT 时打开。切换输出设备会重新打开播放线路。没有可用设备时仍能管理服务器、频道和消息。
- 勾选自动连接后，客户端初始化时使用已保存的设置连接。仅收到服务器回包后才显示「在线」。

## 注意事项

- ⚠️ `auth.password` / `device.password` 以**明文**保存在本机配置文件中，请勿分享配置文件。
- 手动编辑 JSON 后重启游戏或在面板内任意修改一次即可生效。
- 配置字段以实际版本为准：完整定义见 [`src/main/java/com/nrl/nrlmod/config/NRLConfig.java`](../src/main/java/com/nrl/nrlmod/config/NRLConfig.java)。

---

> 本模组由 78han 团队研发。
