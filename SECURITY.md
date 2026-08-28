# 🔒 安全策略

## 支持的版本

| 版本 | 是否支持 |
|---|---|
| 1.17.0+mc26.2 | ✅ 支持 |
| < 1.17.0 | ❌ 已停止支持（内部版本） |

## 报告漏洞

我们（78han 团队）非常重视安全问题。

- ⚠️ **请不要在公开 Issue、PR 或 Discussion 中报告安全漏洞。**
- 请通过 GitHub 私密渠道报告：前往 **https://github.com/78han** 私信联系我们；
  或使用 GitHub 的「私密漏洞报告」功能（仓库 Security → Report a vulnerability）。

请在报告中包含：

- 受影响的 mod 版本（jar 文件名即可，如 `nrlmod-1.17.0+mc26.2.jar`）
- 漏洞的详细描述与复现步骤
- 影响范围评估（本地配置泄露 / 服务器伪造 / 语音劫持 等）

我们会在 **72 小时内**确认收到报告，并在修复发布前与你保持沟通。
修复发布后会在 Release Notes 中致谢报告者（除非你希望匿名）。

## 已知的安全考量

以下为设计上的已知事项（非漏洞，使用时请知悉）：

- `config/nrlmod.json` 中的 `auth.password` 与 `device.password` 以**明文**存储在本机，
  请勿分享你的配置文件。
- 本模组与 NRLLink 服务器之间的语音（UDP）与 HTTP API 通道如未启用 TLS，
  理论上可被同网络监听者还原，请在可信网络中使用。

---

> NRL Radio Communicator · 78han 团队研发
