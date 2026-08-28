<div align="center">

# 📻 NRL Radio Communicator

**在 Minecraft 中接入 NRLLink 业余无线电语音互联系统**

由 **78han 团队** 研发 · 基于 NRLLink v2.0.0 接口文档

[![Release](https://img.shields.io/github/v/release/78han/nrlmod?sort=semver&logo=github)](https://github.com/78han/nrlmod/releases)
[![Minecraft](https://img.shields.io/badge/Minecraft-26.2-green?logo=minecraft)](#-版本与兼容性)
[![Fabric](https://img.shields.io/badge/Fabric%20Loader-0.19.3+-brown?logo=data:image/png;base64,iVBORw0KGgo=)](https://fabricmc.net/)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
[![CI](https://github.com/78han/nrlmod/actions/workflows/build.yml/badge.svg?branch=main)](https://github.com/78han/nrlmod/actions/workflows/build.yml)
[![Issues](https://img.shields.io/github/issues/78han/nrlmod)](https://github.com/78han/nrlmod/issues)

[功能特性](#-功能特性) · [下载安装](#-下载与安装) · [快速上手](#-快速上手) · [文档](#-文档) · [参与贡献](#-参与贡献)

[English](README.en.md) | 简体中文

</div>

---

## 📖 简介

**NRL Radio Communicator**（`nrlmod`）是一个 [Fabric](https://fabricmc.net/) 客户端模组，让你在 Minecraft 游戏内直接连接 [NRLLink](https://github.com/78han/nrlmod) 业余无线电语音互联系统：像操作真实电台一样按住 PTT 发射语音、收听全球HAM的通联、切换频道群组、收发文本消息 —— 全部在不离开游戏的情况下完成。

> 💡 本模组完整实现了 NRL21 二进制通信协议（UDP）与 NRLLink HTTP API，支持 G.711 A-law 8kHz 实时语音。

## ✨ 功能特性

### 🎙️ 语音通联
- **按键发射 (PTT)** — 按住 `Left Alt` 即时发射语音，管理面板打开时依然有效
- **实时收听** — 接收 G.711 A-law 编码语音并低延迟播放
- **音频设备选择** — 自由指定麦克风/扬声器，独立调节输入增益与输出音量
- **一键静音** — `M` 键快速切换收听状态

### 🖥️ 游戏内管理面板（`N` 键）
- **服务器** — 自动拉取 NRLLink 平台服务器列表，一键切换；账号密码自动保存、自动登录
- **频道** — 浏览/搜索全部频道，点击即切换，实时刷新
- **消息** — 收发文本消息，带时间戳、自己消息高亮、系统消息、滚动查看
- **配置** — 音频设备、增益音量、HUD、自动连接等全部开关

### 🧩 细节体验
- **SSID 自动后缀** — 呼号冲突时自动递增（`BH4RPN-1` → `BH4RPN-2`）
- **HUD 覆盖层** — 游戏画面上显示连接状态、PTT 状态、当前说话者、频道信息
- **设备呼号显示** — 登录后自动获取用户信息并填充设备呼号
- **双语言** — 内置简体中文界面与按键提示

## 📦 版本与兼容性

| Mod 版本 | Minecraft | Fabric Loader | Fabric API | Java | 下载 |
|:---:|:---:|:---:|:---:|:---:|:---|
| 1.17.0 | 26.2 | 0.18.4+ | 0.158.0+26.2 | 17+ | [Releases](https://github.com/78han/nrlmod/releases/tag/v1.17.0%2Bmc26.2) |

> 📌 版本号规则：`模组语义化版本 + 适配的 Minecraft 版本`，例如 `1.17.0+mc26.2`。
> 新 Minecraft 版本适配会追加新行，历史版本请前往 [Releases 页面](https://github.com/78han/nrlmod/releases) 查找。
> 详细规则见 [docs/RELEASE.md](docs/RELEASE.md)。

## 📥 下载与安装

1. 安装 [Fabric Loader](https://fabricmc.net/use/installer/) **(≥ 0.18.4)**，并选择 **Minecraft 26.2**
2. 下载 [Fabric API](https://modrinth.com/mod/fabric-api) **(0.158.0+26.2)** 放入 `.minecraft/mods` 文件夹
3. 从 [Releases](https://github.com/78han/nrlmod/releases) 下载 `nrlmod-x.y.z+mc26.2.jar` 放入 `.minecraft/mods` 文件夹
4. 启动游戏，按 `N` 打开管理面板，填入呼号即可开始通联

> 🔐 建议首次使用前在面板「服务器」页配置你的业余无线电呼号与 DMR ID。

## 🚀 快速上手

| 按键 | 功能 | 说明 |
|:---:|---|---|
| `Left Alt` | **PTT 发射** | 按住说话，松开结束；屏幕 HUD 显示发射状态 |
| `N` | **管理面板** | 打开服务器 / 频道 / 消息 / 配置 四个标签页 |
| `M` | **收听开关** | 快速静音/恢复收听，屏幕有提示 |

所有按键均可在 **Minecraft 设置 → 按键绑定 → NRL 无线电** 中自定义。

**三步开始第一次通联：**

1. 按 `N` 打开面板 → 在「服务器」页确认服务器地址（默认已内置）
2. 填写你的**呼号**（如 `BH4RPN`）与 **DMR ID** → 点击「连接」
3. 在「频道」页选择一个频道，按住 `Left Alt` 说话 🎙️

## 📚 文档

| 文档 | 内容 |
|---|---|
| [docs/CONFIG.md](docs/CONFIG.md) | 配置文件完整参考（`config/nrlmod.json` 全部字段） |
| [docs/PROTOCOL.md](docs/PROTOCOL.md) | NRL21 二进制协议与 NRLLink HTTP API 实现说明 |
| [docs/BUILD.md](docs/BUILD.md) | 从源码构建（环境要求 / 命令 / 产物说明） |
| [docs/RELEASE.md](docs/RELEASE.md) | 版本命名规则与发布流程（维护者） |
| [CHANGELOG.md](CHANGELOG.md) | 版本更新日志 |
| [CONTRIBUTING.md](CONTRIBUTING.md) | 参与贡献指南 |

## 🏗️ 从源码构建

```bash
git clone https://github.com/78han/nrlmod.git
cd nrlmod
./gradlew build          # Windows: gradlew.bat build
```

构建产物位于 `build/libs/nrlmod-<版本>+mc26.2.jar`，直接放入 `mods` 文件夹即可使用。

> 需要 JDK 25（编译工具链，字节码目标为 Java 17）。详见 [docs/BUILD.md](docs/BUILD.md)。

## 📁 项目结构

```
nrlmod/
├── .github/                  # CI 工作流 / Issue 模板
├── docs/                     # 项目文档
├── gradle/                   # Gradle Wrapper
├── src/main/
│   ├── java/com/nrl/nrlmod/
│   │   ├── NRLMod.java               # 常量与日志
│   │   ├── config/
│   │   │   └── NRLConfig.java        # 配置定义
│   │   ├── network/
│   │   │   ├── NRLProtocol.java      # NRL21 协议常量
│   │   │   ├── NRLPacket.java        # 报文编解码
│   │   │   ├── NRLUDPClient.java     # UDP 通信客户端
│   │   │   └── NRLHttpClient.java    # HTTP API 客户端
│   │   ├── audio/
│   │   │   ├── G711ALaw.java         # G.711 A-law 编解码
│   │   │   ├── AudioCapture.java     # 麦克风采集
│   │   │   └── AudioPlayer.java      # 音频播放
│   │   └── client/
│   │       ├── NRLClient.java        # 客户端入口 / 按键 / 事件
│   │       ├── NRLRadioManager.java  # 无线电管理器（核心）
│   │       └── gui/
│   │           ├── NRLSettingsScreen.java  # 管理面板
│   │           └── NRLHUDOverlay.java      # HUD 覆盖层
│   └── resources/
│       ├── fabric.mod.json
│       └── assets/nrlmod/lang/       # zh_cn / en_us 语言文件
├── build.gradle
├── gradle.properties
├── CHANGELOG.md
├── LICENSE
└── README.md
```

## ❓ 常见问题

<details>
<summary><b>连接不上服务器？</b></summary>

检查「服务器」页的地址与 UDP 端口（默认 `60050`），点击「刷新服务器列表」确认服务器在线；公司/校园网络可能拦截 UDP。
</details>

<details>
<summary><b>听得到别人，别人听不到我？</b></summary>

先确认 PTT 期间 HUD 显示「发射中」；再到「配置」页检查麦克风设备与输入增益（建议 ≥ 1.0x）。Windows 下需在系统设置中授予 Minecraft 麦克风权限。
</details>

<details>
<summary><b>呼号冲突提示 SSID 已占用？</b></summary>

开启「SSID自动后缀」开关即可自动递增为 `-2`、`-3`…，多开客户端同时使用同一呼号时也适用。
</details>

<details>
<summary><b>按键冲突（Alt/N/M）？</b></summary>

所有按键均可在 Minecraft「按键绑定 → NRL 无线电」中重新绑定。
</details>

更多问题请到 [Issues](https://github.com/78han/nrlmod/issues) 搜索或提问。

## 🤝 参与贡献

欢迎一切形式的贡献：Bug 报告、功能建议、协议适配、代码 PR、文档改进、翻译。请先阅读 [CONTRIBUTING.md](CONTRIBUTING.md)。寻找可上手的工作？看看 [good first issue](https://github.com/78han/nrlmod/labels/good%20first%20issue) 标签。

## 🔒 安全

如发现安全漏洞，请**不要**在公开 Issue 中提交，参考 [SECURITY.md](SECURITY.md) 私下报告。

## 📄 许可证

本项目基于 [MIT License](LICENSE) 开源。

```
Copyright (c) 2026 78han Team (78han团队研发)
```

## 👥 关于 78han 团队

**NRL Radio Communicator 由 78han 团队研发**，致力于把业余无线电带入更多场景。

- 🏠 项目主页：https://github.com/78han/nrlmod
- 🐛 问题反馈：https://github.com/78han/nrlmod/issues

---

<div align="center">

**NRL Radio Communicator** · 78han 团队研发 · MIT License

</div>
