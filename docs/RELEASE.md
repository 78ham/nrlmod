# 🚀 版本命名与发布流程

> 本文档面向仓库维护者（78han 团队），描述版本号规则与标准发布流程。

## 1. 版本命名规则

### 1.1 模组版本（SemVer）

`gradle.properties` 中的 `mod_version` 遵循 [语义化版本](https://semver.org/lang/zh-CN/)：

```
MAJOR.MINOR.PATCH
   │     │    └── Bug 修复、小调整
   │     └─────── 新功能、UI 改进、协议适配（向后兼容）
   └───────────── 不兼容的大改动（协议破坏性变更、重大重构）
```

### 1.2 发布版本号与 jar 文件名

发布版本号 = `模组版本 + 适配的 Minecraft 版本`：

```
1.17.0+mc26.2
└─┬─┘ └─┬──┘
 │     └── Minecraft 26.2
 └──────── 模组语义化版本
```

jar 文件名由构建自动生成：`nrlmod-1.17.0+mc26.2.jar`。

### 1.3 Git Tag 与 Release

- Tag 命名：`v<发布版本号>`，例如 `v1.17.0+mc26.2`
- 每适配一个新的 Minecraft 版本，发布一个**独立 Release**（不覆盖旧版本）
- 同一 Minecraft 版本内的迭代，更新 `mod_version` 后发布新 Release

### 1.4 版本发布清单（Release Body 模板）

每个 Release 页面应包含：

- **适配版本**：Minecraft / Fabric Loader / Fabric API / Java
- **下载**：`nrlmod-x.y.z+mc26.2.jar` 与 `-sources.jar`
- **更新内容**（从 CHANGELOG.md 复制）
- **SHA256 校验值**（见 `SHA256SUMS.txt`）

## 2. 标准发布流程

1. **准备版本**
   - 修改 `gradle.properties` 中的 `mod_version`
   - 在 `CHANGELOG.md` 顶部新增版本条目
   - 如适配新 MC 版本，同时更新 `minecraft_version` / `loader_version` / `fabric_version`
     以及 README 两份兼容性矩阵表格
2. **构建**
   ```bash
   ./gradlew build
   ```
3. **整理发布目录**（产物不进 git，仅用于上传）
   ```bash
   mkdir -p releases/v1.17.0+mc26.2
   cp build/libs/nrlmod-1.17.0+mc26.2*.jar releases/v1.17.0+mc26.2/
   cd releases/v1.17.0+mc26.2
   sha256sum *.jar > SHA256SUMS.txt
   ```
4. **提交 & 打 Tag**
   ```bash
   git add -A && git commit -m "release: v1.17.0+mc26.2"
   git tag "v1.17.0+mc26.2"
   git push origin main --tags
   ```
5. **创建 GitHub Release**
   ```bash
   gh release create "v1.17.0+mc26.2" \
     releases/v1.17.0+mc26.2/nrlmod-1.17.0+mc26.2.jar \
     releases/v1.17.0+mc26.2/nrlmod-1.17.0+mc26.2-sources.jar \
     releases/v1.17.0+mc26.2/SHA256SUMS.txt \
     --title "v1.17.0 for Minecraft 26.2" \
     --notes "见 CHANGELOG.md"
   ```
   > 推送 `v*` Tag 后，CI（`.github/workflows/release.yml`）也会自动构建并创建 Release，二选一即可。

## 3. 新 Minecraft 版本适配检查单

- [ ] `gradle.properties`：更新 `minecraft_version` / `loader_version` / `fabric_version`
- [ ] Fabric Loom 插件版本是否需要升级（`settings.gradle`）
- [ ] 源码中 Minecraft API 变更点（GUI / 渲染 / 输入）逐个编译修复
- [ ] `fabric.mod.json` 的 `minecraft` 依赖范围
- [ ] `run/` 目录下开发实例验证：连接、PTT、收听、面板、HUD 全流程
- [ ] 更新 README / README.en.md 兼容性矩阵
- [ ] `CHANGELOG.md` 新条目

---

> NRL Radio Communicator · 78han 团队研发
