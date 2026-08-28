<div align="center">

# 📻 NRL Radio Communicator

**Amateur radio voice interconnect (NRLLink) inside Minecraft**

Developed by the **78han Team** · Based on the NRLLink v2.0.0 API specification

[![Release](https://img.shields.io/github/v/release/78han/nrlmod?sort=semver&logo=github)](https://github.com/78han/nrlmod/releases)
[![Minecraft](https://img.shields.io/badge/Minecraft-26.2-green?logo=minecraft)](#-versions--compatibility)
[![Fabric](https://img.shields.io/badge/Fabric%20Loader-0.19.3+-brown)](https://fabricmc.net/)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
[![CI](https://github.com/78han/nrlmod/actions/workflows/build.yml/badge.svg?branch=main)](https://github.com/78han/nrlmod/actions/workflows/build.yml)
[![Issues](https://img.shields.io/github/issues/78han/nrlmod)](https://github.com/78han/nrlmod/issues)

[Features](#-features) · [Download & Install](#-download--install) · [Quick Start](#-quick-start) · [Docs](#-documentation) · [Contributing](#-contributing)

English | [简体中文](README.md)

</div>

---

## 📖 About

**NRL Radio Communicator** (`nrlmod`) is a [Fabric](https://fabricmc.net/) client mod that connects Minecraft to the **NRLLink amateur radio voice interconnect system**: hold PTT to transmit your voice, listen to hams around the world, switch channels and groups, exchange text messages — all without leaving the game.

> 💡 The mod fully implements the NRL21 binary protocol (UDP) and the NRLLink HTTP API, with real-time G.711 A-law 8 kHz audio.

## ✨ Features

### 🎙️ Voice
- **Push-To-Talk (PTT)** — hold `Left Alt` to transmit; works even with the management panel open
- **Real-time listening** — receives and plays G.711 A-law encoded voice with low latency
- **Audio device picker** — choose any microphone/speaker, independent input gain and output volume
- **One-key mute** — `M` toggles receiving instantly

### 🖥️ In-game management panel (`N`)
- **Servers** — auto-fetches the NRLLink platform server list, one-click switching; credentials saved, auto login
- **Channels** — browse/search all channels, click to switch, auto refresh
- **Messages** — send/receive text messages with timestamps, self-highlight, system messages and scrolling
- **Settings** — audio devices, gain/volume, HUD, auto-connect and more

### 🧩 Extras
- **SSID auto-suffix** — auto-increments on callsign conflict (`BH4RPN-1` → `BH4RPN-2`)
- **HUD overlay** — connection state, PTT state, current speaker and channel info on screen
- **Auto callsign fill** — fetches user info after login and fills the device callsign
- **Localization** — built-in Simplified Chinese UI

## 📦 Versions & Compatibility

| Mod Version | Minecraft | Fabric Loader | Fabric API | Java | Download |
|:---:|:---:|:---:|:---:|:---:|:---|
| 1.17.0 | 26.2 | 0.18.4+ | 0.158.0+26.2 | 17+ | [Releases](https://github.com/78han/nrlmod/releases/tag/v1.17.0%2Bmc26.2) |

> 📌 Versioning: `mod semver + target Minecraft version`, e.g. `1.17.0+mc26.2`. See [docs/RELEASE.md](docs/RELEASE.md).

## 📥 Download & Install

1. Install [Fabric Loader](https://fabricmc.net/use/installer/) **(≥ 0.18.4)** for **Minecraft 26.2**
2. Download [Fabric API](https://modrinth.com/mod/fabric-api) **(0.158.0+26.2)** into `.minecraft/mods`
3. Grab `nrlmod-x.y.z+mc26.2.jar` from [Releases](https://github.com/78han/nrlmod/releases) into the same folder
4. Launch the game, press `N`, enter your callsign and start talking

## 🚀 Quick Start

| Key | Action | Notes |
|:---:|---|---|
| `Left Alt` | **PTT** | Hold to talk, release to stop; HUD shows TX state |
| `N` | **Panel** | Opens the Server / Channel / Message / Settings tabs |
| `M` | **Mute** | Toggles receiving with an on-screen hint |

All keys are rebindable under **Options → Controls → NRL Radio**.

## 📚 Documentation

| Document | Content |
|---|---|
| [docs/CONFIG.md](docs/CONFIG.md) | Full config file reference (`config/nrlmod.json`) |
| [docs/PROTOCOL.md](docs/PROTOCOL.md) | NRL21 binary protocol & NRLLink HTTP API notes |
| [docs/BUILD.md](docs/BUILD.md) | Building from source |
| [docs/RELEASE.md](docs/RELEASE.md) | Versioning & release process (maintainers) |
| [CHANGELOG.md](CHANGELOG.md) | Changelog |
| [CONTRIBUTING.md](CONTRIBUTING.md) | Contributing guide |

## 🏗️ Building from Source

```bash
git clone https://github.com/78han/nrlmod.git
cd nrlmod
./gradlew build          # Windows: gradlew.bat build
```

Output: `build/libs/nrlmod-<version>+mc26.2.jar`. Requires JDK 25 (toolchain; bytecode targets Java 17). See [docs/BUILD.md](docs/BUILD.md).

## ❓ FAQ

<details>
<summary><b>Can't connect to the server?</b></summary>

Check the server address and UDP port (default `60050`) on the Server tab and click "Refresh server list". Corporate/school networks often block UDP.
</details>

<details>
<summary><b>Others can't hear me?</b></summary>

Make sure the HUD shows "transmitting" during PTT; check microphone device and input gain (≥ 1.0x) on the Settings tab. On Windows, grant Minecraft microphone permission in system settings.
</details>

<details>
<summary><b>Callsign conflict / SSID taken?</b></summary>

Enable "SSID auto suffix" to auto-increment to `-2`, `-3`, …
</details>

## 🤝 Contributing

Bug reports, feature ideas, protocol work, code, docs and translations are all welcome — start with [CONTRIBUTING.md](CONTRIBUTING.md).

## 🔒 Security

Please do **not** report security issues publicly — see [SECURITY.md](SECURITY.md).

## 📄 License

Released under the [MIT License](LICENSE).

```
Copyright (c) 2026 78han Team (developed by 78han Team)
```

## 👥 About the 78han Team

**NRL Radio Communicator is developed by the 78han Team**, bringing amateur radio to more places.

- 🏠 Project: https://github.com/78han/nrlmod
- 🐛 Issues: https://github.com/78han/nrlmod/issues

---

<div align="center">

**NRL Radio Communicator** · Developed by 78han Team · MIT License

</div>
