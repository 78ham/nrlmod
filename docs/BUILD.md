# 🏗️ 从源码构建

本文档介绍如何从源码构建 NRL Radio Communicator。

## 环境要求

| 组件 | 要求 | 说明 |
|---|---|---|
| JDK | **25**（Temurin 等任意发行版均可） | Gradle 工具链使用 25；产出的字节码兼容 **Java 17+** |
| Gradle | 不需要单独安装 | 项目自带 Gradle Wrapper (9.7.1)，首次构建自动下载 |
| 网络 | 可访问 Maven Central / Fabric Maven | 首次构建需要下载 Minecraft 与依赖 |

> ℹ️ MC 26.2 本体不再混淆（无官方 mappings / Yarn），本项目使用 Fabric Loom 的
> no-remap 插件（`net.fabricmc.fabric-loom-no-remap`），**无需任何 mappings 配置**，
 Fabric Loader / Fabric API 也直接以官方名发布。

## 构建步骤

```bash
# 1. 克隆仓库
git clone https://github.com/78han/nrlmod.git
cd nrlmod

# 2. 构建
./gradlew build            # Linux / macOS
gradlew.bat build          # Windows
```

Windows 用户也可以直接使用仓库内的辅助脚本 `build.bat`（自动定位 JAVA_HOME）。

## 构建产物

| 文件 | 用途 |
|---|---|
| `build/libs/nrlmod-<mod版本>+mc<MC版本>.jar` | **发布用 jar**，放入 `mods` 文件夹即可 |
| `build/libs/nrlmod-<mod版本>+mc<MC版本>-sources.jar` | 源码 jar（开发/存档用途） |

例如 `1.17.0` 版本构建后得到：

```
build/libs/
├── nrlmod-1.17.0+mc26.2.jar
└── nrlmod-1.17.0+mc26.2-sources.jar
```

## 常用命令

```bash
./gradlew build      # 完整构建（含测试与检查）
./gradlew build -x test   # 跳过测试
./gradlew runClient  # 启动开发客户端测试模组（游戏目录 run/）
./gradlew clean      # 清理构建产物
```

## IDE 支持

- **IntelliJ IDEA**：直接以 Gradle 项目导入即可；建议安装 Minecraft Development 插件。
- **VS Code**：安装 *Extension Pack for Java* + *Gradle for Java*，导入 Gradle 项目。

## 常见问题

<details>
<summary><b>构建报错找不到 JDK 25？</b></summary>

Gradle 会通过 Java Toolchain 自动探测本机 JDK。确保安装了 JDK 25，或在
`org.gradle.java.installations.paths`（`~/.gradle/gradle.properties`）中指定其路径，
也可以设置 `JAVA_HOME` 环境变量后重新构建。
</details>

<details>
<summary><b>首次构建下载依赖很慢？</b></summary>

依赖来自 Maven Central 与 Fabric Maven，国内网络可为其配置镜像或代理。
</details>

---

> 本模组由 78han 团队研发。
