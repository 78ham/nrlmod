<div align="center">

# 📻 NRL Radio Communicator

**在 Minecraft 中接入 NRLLink 业余无线电语音互联系统**

由 **78han 团队** 研发 · 基于 NRLLink v2.0.0 接口文档

[![Release](https://img.shields.io/github/v/release/78ham/nrlmod?sort=semver&logo=github)](https://github.com/78ham/nrlmod/releases)
[![Minecraft](https://img.shields.io/badge/Minecraft%20Java-1.0%20to%2026.4.1-green?logo=minecraft)](#-版本与兼容性)
[![Fabric](https://img.shields.io/badge/Fabric%20Loader-0.20.1+-brown)](https://fabricmc.net/)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
[![CI](https://github.com/78ham/nrlmod/actions/workflows/build.yml/badge.svg?branch=main)](https://github.com/78ham/nrlmod/actions/workflows/build.yml)
[![Issues](https://img.shields.io/github/issues/78ham/nrlmod)](https://github.com/78ham/nrlmod/issues)

[功能特性](#-功能特性) · [下载安装](#-下载与安装) · [快速上手](#-快速上手) · [文档](#-文档) · [参与贡献](#-参与贡献)

[English](README.en.md) | 简体中文

</div>

---

## 📖 简介

**NRL Radio Communicator**（`nrlmod`）是一个 [Fabric](https://fabricmc.net/) 客户端模组，让你在 Minecraft 游戏内直接连接 [NRLLink](https://github.com/78ham/nrlmod) 业余无线电语音互联系统：像操作真实电台一样按住 PTT 发射语音、收听全球HAM的通联、切换频道群组、收发文本消息 —— 全部在不离开游戏的情况下完成。

> 面板使用 NRL21 UDP 协议收发语音、频道指令和消息。服务器目录通过单独的 HTTP 接口获取。语音使用 G.711 A-law，采样率为 8 kHz。

![潮汐面板显示本地测试台的频道列表和当前频道](docs/images/channels.png)

*此图为 Minecraft 26.4.1 的实际客户端，使用本地模拟服务。另见 26.2 的 [小窗口消息页](docs/images/messages.png) 和 [发射时的 HUD](docs/images/hud.png)。*

## ✨ 功能特性

### 🎙️ 语音通联
- **按键发射 (PTT)** — 按住 `Left Alt` 发射，松开或窗口失焦即停止。编辑文字或等待切台确认时暂停发射
- **实时收听** — 接收 G.711 A-law 编码语音并低延迟播放
- **音频设备选择** — 自由指定麦克风/扬声器，独立调节输入增益与输出音量
- **一键静音** — `M` 键快速切换收听状态

### 🖥️ 游戏内管理面板（`N` 键）
- **服务器** — 手动连接、保存参数或刷新目录，选择列表中的服务器即可切换
- **频道** — 按名称或 ID 搜索，用方向键选择，回车或点击后等待服务器确认
- **消息** — 收发文本消息，带时间戳、自己消息高亮、系统消息、滚动查看
- **配置** — 音频设备、增益音量、HUD、自动连接等全部开关

### 🧩 细节体验
- **SSID 自动后缀** — 呼号冲突时自动递增（`BH4RPN-1` → `BH4RPN-2`）
- **HUD 覆盖层** — 游戏画面上显示连接状态、PTT 状态、当前说话者、频道信息
- **设备呼号显示** — 显示当前连接实际使用的呼号和 SSID
- **双语言** — 简体中文和英文，随游戏语言切换

## 📦 版本与兼容性

本分支按 [Mojang 版本清单](https://piston-meta.mojang.com/mc/game/version_manifest_v2.json) 中的 Java 版正式版分别构建。**每个游戏版本使用单独的 JAR**，例如 1.21 和 1.21.1 需要不同的文件。当前 [目标表](gradle/targets.properties) 包含 105 个版本，记录了各版对应的 Java 和 Fabric API。快照、预发布版、基岩版、Forge 和 NeoForge 不在此表内。

| Minecraft Java 正式版 | 游戏所用 Java | 安装环境 |
|---|---|---|
| 1.0 至 1.13.2 | 8 | [Ornithe](https://ornithemc.net/download/) 的 Fabric 实例，使用 Calamus Gen 2 |
| 1.14 至 1.16.5 | 8 | Fabric Loader |
| 1.17 至 1.17.1 | 16 | Fabric Loader 和匹配的 Fabric API |
| 1.18 至 1.20.4 | 17 | Fabric Loader 和匹配的 Fabric API |
| 1.20.5 至 1.21.11 | 21 | Fabric Loader 和匹配的 Fabric API |
| 26.1 至 26.4.1 | 25 | Fabric Loader 和匹配的 Fabric API |

## 📥 下载与安装

1. 为目标游戏版本创建独立实例，使用 [Fabric Loader](https://fabricmc.net/use/installer/) 0.20.1 或更新版本。1.13.2 及以前请按上表选择 Ornithe Fabric Gen 2，确保实例传入 JVM 参数 `-Dfabric.fixPackageAccess=true`。1.0 在映射工具中称作 1.0.0。
2. 1.17 及以后需要 [Fabric API](https://modrinth.com/mod/fabric-api)。例如 26.2 的测试组合为 Java 25、Loader 0.20.1 和 Fabric API `0.161.2+26.2`。
3. 从 [Releases](https://github.com/78ham/nrlmod/releases) 或 [构建产物](https://github.com/78ham/nrlmod/actions/workflows/build.yml) 中选择对应版本，尚未发布的版本可[自行构建](docs/BUILD.md)。将一份 `nrlmod-<模组版本>+mc<游戏版本>.jar` 放入该实例的 `mods` 目录。去掉旧副本，保留 `-sources.jar` 在游戏目录外。
4. 进入世界按 `N`。首次使用请确认服务器、UDP 端口、呼号、SSID 和 DMR ID。点击「保存」仅保存配置，「连接」会保存并连接。密码在界面中遮罩，在本地配置文件中以明文保存。

> 1.0 没有原生 Unicode 字库，面板按系统语言和已安装字体选择简体中文或英文。缺失字形用 Unicode 码点表示。

## 🚀 快速上手

| 按键 | 功能 | 说明 |
|:---:|---|---|
| `Left Alt` | **PTT 发射** | 按住说话，松开结束；屏幕 HUD 显示发射状态 |
| `N` | **管理面板** | 打开服务器 / 频道 / 消息 / 配置 四个标签页 |
| `M` | **收听开关** | 快速静音/恢复收听，屏幕有提示 |

所有按键均可在 Minecraft 控制设置中自定义。旧版可在「杂项」或按键列表中寻找带 NRL 的条目。

**三步开始第一次通联：**

1. 按 `N` 打开面板 → 在「服务器」页确认服务器地址（默认已内置）
2. 填写你的**呼号**（如 `BH4RPN`）与 **DMR ID** → 点击「连接」
3. 等待状态变为「在线」，在「频道」页选择频道。「当前」标记更新后按住 `Left Alt` 说话。

**潮汐面板操作**

- 方向键移动列表焦点，白框表示键盘焦点，青色条和「当前」表示已生效的选择。滚轮、滚动条和 Page Up / Page Down 用于浏览。
- Tab / Shift + Tab 切换焦点。设备选择页按 Esc 返回，再按 Esc 关闭面板。编辑时切页或缩放会保留草稿。
- 切到「消息」页即可直接输入，回车发送。点击空白处可退出编辑，恢复面板内的 PTT。消息会自动换行。向上滚动可回看，点击「回到最新」继续跟随新消息。发送失败会保留输入。
- 「配置」可调整音量、增益、输入和输出设备以及 HUD 所在角落。打开聊天、背包等游戏界面或按 F1 时，电台 HUD 自动隐藏。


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
git clone https://github.com/78ham/nrlmod.git
cd nrlmod
./gradlew build
./gradlew build -Pminecraft_version=1.20.1
```

使用 JDK 25 构建，Windows 下可将 `./gradlew` 替换为 `gradlew.bat`。默认目标为 26.2，产物在 `build/libs/`。批量构建、测试和映射说明见 [docs/BUILD.md](docs/BUILD.md)。

## 📁 项目结构

| 位置 | 用途 |
|---|---|
| `src/main/java/com/nrl/nrlmod/` | 无线电、音频、配置、网络、面板布局与 HUD |
| `src/compat/` | 按游戏接口选择的渲染、输入、按键及客户端适配器 |
| `src/legacy/`、`src/ornithe/` | 旧版语言加载和 Mixin 配置 |
| `src/main/resources/assets/nrlmod/lang/` | 简体中文和英文 |
| `src/test/` | 无窗口界面测试及本地通信回归测试 |
| `gradle/targets.properties`、`gradle/compat.gradle` | 版本表与适配器选择 |

## ❓ 常见问题

<details>
<summary><b>连接不上服务器？</b></summary>

检查「服务器」页的地址与 UDP 端口（默认 `60050`），「刷新」只获取服务器目录。连接后收到有效的 UDP 回包才会显示「在线」。持续「等待响应」时请检查服务器和网络。
</details>

<details>
<summary><b>听得到别人，别人听不到我？</b></summary>

先确认 PTT 期间 HUD 显示「发射中」；再到「配置」页检查麦克风设备与输入增益（建议 ≥ 1.0x）。Windows 下需在系统设置中授予 Minecraft 麦克风权限。
</details>

<details>
<summary><b>呼号冲突提示 SSID 已占用？</b></summary>

开启「SSID 自动后缀」后，检测到相同呼号和 SSID、不同型号或 DMR ID 的设备时会尝试下一个空闲后缀。设备信息完全相同的多个客户端请手动设置不同 SSID。
</details>

<details>
<summary><b>按键冲突（Alt/N/M）？</b></summary>

所有按键均可在 Minecraft「按键绑定 → NRL 无线电」中重新绑定。
</details>

更多问题请到 [Issues](https://github.com/78ham/nrlmod/issues) 搜索或提问。

## 🤝 参与贡献

欢迎一切形式的贡献：Bug 报告、功能建议、协议适配、代码 PR、文档改进、翻译。请先阅读 [CONTRIBUTING.md](CONTRIBUTING.md)。寻找可上手的工作？看看 [good first issue](https://github.com/78ham/nrlmod/labels/good%20first%20issue) 标签。

## 🔒 安全

如发现安全漏洞，请**不要**在公开 Issue 中提交，参考 [SECURITY.md](SECURITY.md) 私下报告。

## 📄 许可证

本项目基于 [MIT License](LICENSE) 开源。

```
Copyright (c) 2026 78han Team (78han团队研发)
```

## 👥 关于 78han 团队

**NRL Radio Communicator 由 78han 团队研发**，致力于把业余无线电带入更多场景。

- 🏠 项目主页：https://github.com/78ham/nrlmod
- 🐛 问题反馈：https://github.com/78ham/nrlmod/issues

---

<div align="center">

**NRL Radio Communicator** · 78han 团队研发 · MIT License

</div>
