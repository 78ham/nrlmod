# 按 Minecraft 版本发布

模组版本由维护者在 `gradle.properties` 的 `mod_version` 中设置。每个发布包的版本由模组版本、`+mc` 和准确的游戏版本组成。例如 `1.17.0+mc26.2` 对应标签 `v1.17.0+mc26.2`。同一 Minecraft 版本再次发版时应更新模组版本。

## 发布前检查

1. 在 [gradle/targets.properties](../gradle/targets.properties) 确认目标及依赖。新增版本时先核对游戏、Java、映射、Loader 和 Fabric API，再更新 [适配器选择](../gradle/compat.gradle)、测试和两份 README。
2. 执行 `./gradlew build -Pminecraft_version=26.2`，在测试实例中完成 [客户端检查表](BUILD.md#客户端检查表)。可用 `python3 scripts/build_matrix.py --smoke` 验证相邻接口边界。
3. 更新 [CHANGELOG.md](../CHANGELOG.md)，核对版本、安装环境、运行包与源码包。不要提交本地构建目录或个人配置。

## 发布工作流

推送 `v<mod_version>+mc<Minecraft版本>` 标签时，Release 工作流会从标签读取游戏版本，校验它在目标表中，并调用对应的 Gradle 构建。仅上传该版本的运行包、源码包及 `SHA256SUMS.txt`。旧格式 `v<mod_version>` 使用 `gradle.properties` 的默认游戏版本。手动重跑 Release 时也请选择对应标签。

发布说明中应区分 Ornithe Fabric、只需要 Fabric Loader 的历史版本与依赖 Fabric API 的版本。构建验证和 PR 不会自动创建发布标签。
