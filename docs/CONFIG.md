# ⚙️ 配置文件参考

配置文件位于 `<游戏目录>/config/nrlmod.json`，JSON 格式。绝大多数配置可直接在游戏内管理面板（`N` 键 →「配置」页 /「服务器」页）修改，保存后立即生效并自动写入该文件。

## 完整字段

```json
{
  "server.host": "m.nrlptt.com",
  "server.udp_port": 60050,
  "server.web_port": 8080,
  "server.use_https": false,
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
  "hud.enabled": true,
  "hud.x": 4,
  "hud.y": 4
}
```

## 字段说明

### 服务器（server.*）

| 字段 | 类型 | 默认值 | 说明 |
|---|---|---|---|
| `server.host` | string | `m.nrlptt.com` | NRLLink 服务器地址（域名或 IP） |
| `server.udp_port` | int | `60050` | 语音/协议 UDP 端口 |
| `server.web_port` | int | `8080` | HTTP API 端口 |
| `server.use_https` | bool | `false` | HTTP API 是否使用 HTTPS |
| `platform.host` | string | `nrlptt.com` | 服务器列表（平台中心）拉取地址 |

### 设备（device.*）

| 字段 | 类型 | 默认值 | 说明 |
|---|---|---|---|
| `device.callsign` | string | `N0CALL` | 设备呼号，请填写你的业余无线电呼号 |
| `device.ssid` | int | `1` | 呼号 SSID 后缀 |
| `device.dmrid` | string | `123456` | DMR ID |
| `device.password` | string | `""` | 设备密码（留空则不验证） |
| `device.ssid_auto_suffix` | bool | `true` | 呼号-SSID 冲突时自动递增 SSID（`BH4RPN-1` → `BH4RPN-2`） |

### 频道（group.*）

| 字段 | 类型 | 默认值 | 说明 |
|---|---|---|---|
| `group.default_group_id` | int | — | 连接后自动切换到的默认频道 ID |

### 认证（auth.*）

| 字段 | 类型 | 默认值 | 说明 |
|---|---|---|---|
| `auth.username` | string | `""` | 平台登录用户名 |
| `auth.password` | string | `""` | 平台登录密码 |
| `auth.auto_login` | bool | `true` | 连接后自动登录并获取用户信息 |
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
| `hud.x` | int | `4` | HUD 左上角 X 坐标 |
| `hud.y` | int | `4` | HUD 左上角 Y 坐标 |

## 注意事项

- ⚠️ `auth.password` / `device.password` 以**明文**保存在本机配置文件中，请勿分享配置文件。
- 手动编辑 JSON 后重启游戏或在面板内任意修改一次即可生效。
- 配置字段以实际版本为准：完整定义见 [`src/main/java/com/nrl/nrlmod/config/NRLConfig.java`](../src/main/java/com/nrl/nrlmod/config/NRLConfig.java)。

---

> 本模组由 78han 团队研发。
