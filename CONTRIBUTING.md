# 🤝 参与贡献指南

首先感谢你考虑为 **NRL Radio Communicator**（78han 团队研发）做出贡献！
本文档介绍如何搭建开发环境、提交 Issue 与 Pull Request。

## 行为准则

参与本项目即表示你同意遵守 [行为准则](CODE_OF_CONDUCT.md)。

## 我可以做什么？

| 贡献类型 | 说明 |
|---|---|
| 🐛 报告 Bug | 通过 [Bug 反馈模板](.github/ISSUE_TEMPLATE/bug_report.yml) 提交 |
| 💡 功能建议 | 通过 [功能建议模板](.github/ISSUE_TEMPLATE/feature_request.yml) 提交 |
| 🌐 新版本适配 | 参考 [docs/RELEASE.md](docs/RELEASE.md) 的适配检查单 |
| 📡 协议相关工作 | 阅读 [docs/PROTOCOL.md](docs/PROTOCOL.md) 后提交 PR |
| 📖 文档 / 翻译 | 修正文档、补充 README、新增语言文件 |
| 💻 代码 PR | 见下文开发环境章节 |

## 开发环境搭建

1. **Fork 并克隆仓库**
   ```bash
   git clone https://github.com/<你的用户名>/nrlmod.git
   cd nrlmod
   ```
2. **安装 JDK 25**（Temurin 等均可）。Gradle Wrapper (9.9.4) 会自动处理其余依赖。
3. **导入 IDE**：IntelliJ IDEA 直接以 Gradle 项目导入（推荐安装 Minecraft Development 插件）。
4. **本地运行测试**
   ```bash
   ./gradlew build                       # 不启动游戏的测试与分发包检查
   ./gradlew build -Pminecraft_version=1.20.1
   python3 scripts/build_matrix.py --smoke
   ./gradlew runClient                   # 可选，启动带窗口的开发客户端（目录 run/）
   ```
5. 验证点：连接服务器 → PTT 发射/收听 → 频道切换 → 消息收发 → HUD 显示。

## 提交 Pull Request

1. 从 `main` 拉出特性分支：
   ```bash
   git checkout -b feat/your-feature
   ```
2. 开发并提交（推荐 [Conventional Commits](https://www.conventionalcommits.org/zh-hans/) 风格）：
   - `feat: 新增 XXX` / `fix: 修复 XXX` / `docs: 文档 XXX` / `refactor: 重构 XXX`
3. 确保构建通过：
   ```bash
   ./gradlew build
   ```
4. Push 并发起 PR，描述中请说明：改了什么、为什么、如何验证。
5. 等待 78han 团队 Review；可能需要根据意见修改，请保持耐心与友好 🙂

## 代码风格约定

- Java 源码编码 **UTF-8**，工具链 JDK 25，共用逻辑需兼容 Java 8。游戏 API 差异放在 `src/compat` 的对应适配器中
- 缩进 4 空格；类/方法 Javadoc 使用中文注释（与现有代码风格保持一致）
- 新增用户可见文案时，同步更新 `zh_cn.json` 和 `en_us.json`，并检查两种语言下的小窗口布局
- 不引入重量级第三方依赖；保持纯 Fabric + JDK 标准库的技术栈
- 提交前不要包含 `run/`、`build/` 产物（已在 [.gitignore](.gitignore) 中排除）

## 版本与发布

版本号规则与发布流程由维护者执行，见 [docs/RELEASE.md](docs/RELEASE.md)。普通贡献者无需关心。

## 问题求助

- 开发问题：发起 [Discussion](https://github.com/78ham/nrlmod/discussions) 或在 Issue 中讨论
- 协议细节：见 [docs/PROTOCOL.md](docs/PROTOCOL.md)
- 安全问题：**不要公开提交**，见 [SECURITY.md](SECURITY.md)

---

再次感谢你的贡献！**NRL Radio Communicator · 78han 团队研发**
