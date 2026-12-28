<div align="center">

# 📻 NRL Radio Communicator

**Amateur radio voice interconnect (NRLLink) inside Minecraft**

Developed by the **78han Team** · Based on the NRLLink v2.0.0 API specification

[![Release](https://img.shields.io/github/v/release/78ham/nrlmod?sort=semver&logo=github)](https://github.com/78ham/nrlmod/releases)
[![Minecraft](https://img.shields.io/badge/Minecraft%20Java-1.0%20to%2026.4.1-green?logo=minecraft)](#-versions--compatibility)
[![Fabric](https://img.shields.io/badge/Fabric%20Loader-0.20.1+-brown)](https://fabricmc.net/)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
[![CI](https://github.com/78ham/nrlmod/actions/workflows/build.yml/badge.svg?branch=main)](https://github.com/78ham/nrlmod/actions/workflows/build.yml)
[![Issues](https://img.shields.io/github/issues/78ham/nrlmod)](https://github.com/78ham/nrlmod/issues)

[Features](#-features) · [Download & Install](#-download--install) · [Quick Start](#-quick-start) · [Docs](#-documentation) · [Contributing](#-contributing)

English | [简体中文](README.md)

</div>

---

## 📖 About

**NRL Radio Communicator** (`nrlmod`) is a [Fabric](https://fabricmc.net/) client mod that connects Minecraft to the **NRLLink amateur radio voice interconnect system**: hold PTT to transmit your voice, listen to hams around the world, switch channels and groups, exchange text messages — all without leaving the game.

> The panel uses NRL21 UDP for voice, channel operations and text messages. It loads the directory separately over HTTP. Audio uses G.711 A-law at 8 kHz.

![The channel directory and the active channel in the Tide panel](docs/images/channels.png)

*Minecraft 26.4.1 client using a local test station. See the 26.2 [compact message view](docs/images/messages.png) and [in-game transmit HUD](docs/images/hud.png).*

## ✨ Features

### 🎙️ Voice
- **Push-To-Talk (PTT)** — hold `Left Alt` to transmit. Editing text, switching channels or losing focus stops transmission
- **Real-time listening** — receives and plays G.711 A-law encoded voice with low latency
- **Audio device picker** — choose any microphone/speaker, independent input gain and output volume
- **One-key mute** — `M` toggles receiving instantly

### 🖥️ In-game management panel (`N`)
- **Servers** — connect manually or refresh the NRLLink directory and select a server
- **Channels** — browse/search all channels, click to switch, auto refresh
- **Messages** — send/receive text messages with timestamps, self-highlight, system messages and scrolling
- **Settings** — audio devices, gain/volume, HUD, auto-connect and more

### 🧩 Extras
- **SSID auto-suffix** — auto-increments on callsign conflict (`BH4RPN-1` → `BH4RPN-2`)
- **HUD overlay** — connection state, PTT state, current speaker and channel info on screen
- **Station identity** — see the call sign and effective SSID for the current connection
- **Localization** — Simplified Chinese and English

## 📦 Versions & Compatibility

Each Java Edition release has its own JAR. The [target list](gradle/targets.properties) covers 105 release IDs from the [Mojang version manifest](https://piston-meta.mojang.com/mc/game/version_manifest_v2.json). Snapshots, prereleases, Bedrock Edition, Forge and NeoForge are outside this matrix.

| Minecraft Java Edition | Java runtime | Required platform |
|---|---|---|
| 1.0 through 1.13.2 | 8 | [Ornithe Fabric](https://ornithemc.net/download/) with Calamus Gen 2 |
| 1.14 through 1.16.5 | 8 | Fabric Loader |
| 1.17 through 1.17.1 | 16 | Fabric Loader and Fabric API |
| 1.18 through 1.20.4 | 17 | Fabric Loader and Fabric API |
| 1.20.5 through 1.21.11 | 21 | Fabric Loader and Fabric API |
| 26.1 through 26.4.1 | 25 | Fabric Loader and Fabric API |

## 📥 Download & Install

1. Create a separate instance for your game version with [Fabric Loader](https://fabricmc.net/use/installer/) 0.20.1 or later. For 1.13.2 and earlier use Ornithe Fabric Gen 2 with the JVM argument `-Dfabric.fixPackageAccess=true`. Ornithe refers to 1.0 as 1.0.0.
2. Starting with 1.17, add the matching [Fabric API](https://modrinth.com/mod/fabric-api). For example, 26.2 uses Java 25 and Fabric API `0.161.2+26.2`.
3. Find the exact game version in [Releases](https://github.com/78ham/nrlmod/releases) or [CI artifacts](https://github.com/78ham/nrlmod/actions/workflows/build.yml), or build locally. Put only the matching `nrlmod-<version>+mc<game>.jar` in the instance's `mods` folder. Keep source JARs and other versions outside the folder.
4. Enter a world, press `N`, check the host and port, and enter your call sign, SSID and DMR ID. Save writes the settings. Connect saves them and opens the connection. The masked device password is stored as plain text in your local configuration.

Minecraft 1.0 uses system fonts to display non-ASCII characters. Missing glyphs appear as Unicode code points.

## 🚀 Quick Start

| Key | Action | Notes |
|:---:|---|---|
| `Left Alt` | **PTT** | Hold to talk, release to stop; HUD shows TX state |
| `N` | **Panel** | Opens the Server / Channel / Message / Settings tabs |
| `M` | **Mute** | Toggles receiving with an on-screen hint |

Wait for **Online** and the **Current** marker before talking. You can rebind the keys under Controls. Older versions list the NRL bindings under Miscellaneous or directly in Controls.

Use Tab and Shift + Tab to move focus. The white outline follows focus and the teal marker tracks the confirmed channel. Use the arrow keys and Enter to select, or scroll with the mouse wheel and Page Up / Page Down. Escape returns from the audio device list or closes the panel. The HUD hides while chat or another screen is open. The Messages tab focuses the draft as soon as it opens. Press Enter to send or click outside the field to use PTT again. Messages wrap automatically. Choose Latest to resume following incoming messages.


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
git clone https://github.com/78ham/nrlmod.git
cd nrlmod
./gradlew build
./gradlew build -Pminecraft_version=1.20.1
```

Use JDK 25 to build. Windows users can substitute `gradlew.bat`. The default target is 26.2. Find the output in `build/libs`. Run `python3 scripts/build_matrix.py --smoke` to check API boundaries or omit `--smoke` for all releases. See [docs/BUILD.md](docs/BUILD.md).

## ❓ FAQ

<details>
<summary><b>Can't connect to the server?</b></summary>

Check the server address and UDP port (default `60050`) on the Server tab and wait for a UDP response. A successful directory refresh only confirms HTTP access.
</details>

<details>
<summary><b>Others can't hear me?</b></summary>

Look for “On air” during PTT. Check the microphone and input gain on the Settings tab. On Windows, grant Minecraft microphone permission in system settings.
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

- 🏠 Project: https://github.com/78ham/nrlmod
- 🐛 Issues: https://github.com/78ham/nrlmod/issues

---

<div align="center">

**NRL Radio Communicator** · Developed by 78han Team · MIT License

</div>
