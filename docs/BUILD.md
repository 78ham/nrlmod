# 从源码构建与自测

## 选择目标

安装 JDK 25，再用项目的 Gradle 9.9.4 Wrapper。首次构建需要访问 Gradle、Mojang、Fabric Maven 和 Maven Central。1.0 至 1.13.2 还需访问 GitHub 上固定提交的 Calamus 映射。可选的批量脚本需要 Python 3.9 或更新版本。

```bash
git clone https://github.com/78ham/nrlmod.git
cd nrlmod
./gradlew build
./gradlew build -Pminecraft_version=1.20.1
./gradlew build -Pminecraft_version=1.8.9
```

在 Windows 上使用 `gradlew.bat`。默认版本在 `gradle.properties` 中设置，当前为 26.2。
[目标表](../gradle/targets.properties)逐行列出可用的 Minecraft 正式版、运行时 Java 版本和 Fabric API 版本。请按完整版本号选择，例如 `1.21` 和 `1.21.1` 分别构建。

每次构建生成两个文件。将 `build/libs/nrlmod-<模组版本>+mc<Minecraft版本>.jar` 放进对应实例的 `mods` 目录。`-sources.jar` 供开发者阅读。不同目标的产物可以共存于 `build/libs`，游戏实例中只放一份匹配的运行包。

## 批量构建

```bash
python3 scripts/build_matrix.py --list
python3 scripts/build_matrix.py 1.8.9 1.20.1 26.2
python3 scripts/build_matrix.py --smoke
python3 scripts/build_matrix.py
```

最后一条命令会依次验证全部目标。可以用 `--shard 1/5` 选择其中一组。请在不同工作目录中并行构建，同一目录内的构建会共用中间文件。PR 会在五个任务中检查接口变化点，手动运行 Build 工作流并选择 `all_versions` 可覆盖整张表。脚本会汇总失败版本并返回非零退出码。

## 测试

`./gradlew test` 运行无窗口的 JUnit 测试，使用本机回环 UDP、HTTP 服务和模拟音频设备。测试包含编码向量、采样率转换、配置边界、连接取消、PTT 松键、频道回执、长消息换行、中英文字宽、焦点与 HUD 边界。测试无需真实电台或麦克风。

`./gradlew build` 还会执行 `verifyModJar`，检查分发 JAR 的游戏及 Java 依赖、客户端入口、语言资源和目标所需的 Mixin。测试与检查通过后，仍应在对应的实际客户端确认输入和渲染。

### 客户端检查表

- 在独立测试实例中切换中文、英文和界面缩放，用 960×540 和 640×480 等窗口尺寸检查四个标签页。Linux 上可以在 Xvfb 虚拟显示器中操作。
- 新建或复制一份测试配置，使用已获准的测试服务。未启用自动连接时开关面板应保持离线。检查无效端口、设备密码遮罩、输入值跨页和缩放保留。
- 连接后核对实际服务器、有效 SSID、频道列表、搜索结果和回执。测试长列表滚动、键盘聚焦、回车发送、离线草稿和消息回看。
- 进入消息页直接键入，再点空白处退出编辑，确认此时输入的字符不会进入草稿。重新点击输入框并立刻打字。低帧率下连续输入 `aa11`、`bb22`、`cc33`，每条以回车结束，核对回环服务器收到了三条完整且独立的消息。
- 用测试音频设备验证 PTT 按下、释放、失焦、切台与断开。检查静音、HUD 四角定位、准星、快捷栏及教程提示的可见性。按 F1 或打开聊天、背包时，HUD 应隐藏。关闭面板后，原版聊天框应能正常输入。
- 在历史版本检查按键是否出现在控制设置中，关闭再打开实例后应保留用户绑定。

## 分层与映射

- `src/main/java` 中的面板、HUD、无线电和音频代码由所有版本共用。`gradle/compat.gradle` 为每个目标选择 `src/compat` 下的输入、文本框、绘制及客户端事件适配器。编辑时在 IDE 的 Gradle 参数中设置相同的 `-Pminecraft_version`。
- 1.0 至 1.13.2 使用 [Ornithe](https://ornithemc.net/) Fabric 的 Calamus Gen 2。Loom 从 [Calamus 的固定提交](https://github.com/OrnitheMC/calamus/tree/5927044ea7871e2eb8532b04654433b6520c6ea5/mappings)读取中间名。[精简命名表](../gradle/ornithe.tiny)只标出适配器依赖的游戏接口，命名参考 [Feather Gen 2](https://github.com/OrnitheMC/feather/tree/249d8c431e57a84c6255496b6293d300000d0b24/mappings)。两套映射均以 CC0 提供。1.0 的映射版本名为 `1.0.0`。1.5.2 及以前的运行包内嵌 Gson。
- 1.14 至 1.14.3 使用 Yarn。1.14.4 至 1.21.11 使用 Mojang 官方名。Loom 在分发前将模组重映射到启动器使用的中间名。
- 26.1 起直接使用游戏类名。1.17 起的各版本使用与目标匹配的 Fabric API。
- JDK 25 负责构建。早期客户端按 Java 8 或 16 输出字节码，其余目标按 Java 17 输出。游戏自身仍须满足目标表中的 Java 要求。
