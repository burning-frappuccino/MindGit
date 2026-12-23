<p align="center">
  <strong>简体中文</strong>　·　<a href="./README.en.md">English</a>
</p>

<p align="center">
  <img src="./docs/assets/mindgit-zh.gif" width="100%" alt="MindGit｜一段对话，一棵树。展开记账 App 的主题树，收起为绿点，再从最近三条消息回看原文。">
</p>

<p align="center">
  <strong>把每段 Codex 对话整理成一棵独立的树，点开分支就能找到当时的原话。</strong><br>
  <sub>One chat, one tree. Find the original message behind a decision.</sub>
</p>

<p align="center">
  <a href="https://github.com/burning-frappuccino/MindGit/releases/download/v0.1.0/MindGit-v0.1.0-windows.zip"><strong>↓ 下载 Windows 版</strong></a>　 · 　<a href="https://github.com/burning-frappuccino/MindGit/releases/tag/v0.1.0">v0.1.0 预发布</a>　 · 　<a href="https://github.com/burning-frappuccino/MindGit/issues">反馈问题</a>
</p>

## 当时为什么选了 SQLite？

和 Codex 做一个记账 App，聊着聊着，从预算提醒聊到了数据导出。隔了几天想起一个问题：**当时为什么决定把账单存到本地？**

在上面的示例里，展开 **技术实现 → 本地存储**，就能找到这句回答：

> 首版用 SQLite 保存在本地。这样即使没有网络，也能随时记账。

MindGit 是一个 Windows 桌面浮窗。平时只留一颗绿点，需要时再展开。新对话有自己的树，切回旧对话，继续看它原来的分支。**不需要额外模型、API Key 或共享知识库。**

<sub>动图由实际程序组件和示例数据渲染。示例预设了主题路径，自动分组使用关键词规则，结果会因对话内容而异。</sub>

## 先试一下，不用接入聊天记录

1. 准备 **Windows + Java 21 或更高版本**。下载上方的 Windows ZIP，完整解压到可写目录。
2. 双击 **`run.cmd`**，找到屏幕右侧的绿点。单击查看最近三条记忆，点摘句读原文。
3. 点 **查看记忆树** 展开全图。想用自己的对话？右键节点打开工具栏，点文件夹 → **连接 Codex 对话**，选择本地会话 `.jsonl` 文件。

| 想做什么 | 怎么操作 |
| :--- | :--- |
| 找到一句原话 | 在全图按 `Ctrl + F` 搜索，点击节点标题看来源 |
| 只看某个方向 | 点分支圆点折叠或展开；拖动平移，滚轮缩放 |
| 回到工作界面 | 按 `Esc` 逐层返回，或点根圆点收起 |
| 暂停或退出 | 轻览左下角暂停；右键绿点退出 |

## 让它跟随项目里的对话

只看一段对话，用上面的单文件模式就够了。想让 MindGit 发现新会话，先退出程序，把解压包中的文件放进要跟随的**项目根目录**。首次建议用空项目试跑，不要覆盖同名文件。

| 模式 | 启动方式 | 切换行为 |
| :--- | :--- | :--- |
| 自动发现 | 在项目根目录运行 `.\run.cmd --follow` | 发现同目录的新会话；右键绿点 → **对话树** 可切回旧树 |
| 发送时跟随 | 安装 Node.js，双击 `follow.cmd` | 在已授权的项目中，发送消息时切到对应会话。仅点击标签页不一定触发 |

<details>
<summary><strong>启用和停用 Codex Hook</strong></summary>

先检查 [钩子脚本](hooks/focus.cjs) 和 [配置模板](hooks/hooks.json)。`follow.cmd` 会在项目中创建 `.codex/hooks.json`，遇到不同配置时停止，不会覆盖。按 Codex 提示审核并信任；CLI 可用 `/hooks` 检查。[Codex Hooks 文档](https://developers.openai.com/codex/hooks)

该模式需要 Codex 提供会话文件路径，并且工作目录与项目根目录匹配。停用时退出 MindGit，再移除它添加的 Hook 条目。不要删除其他插件的设置。可一并移除本地标记 `.mindgit/active.local`。

</details>

<details>
<summary><strong>数据存在哪里？哪些内容不会进入树？</strong></summary>

- 单文件模式读取你选择的会话。自动跟随会枚举 `CODEX_HOME/sessions`（默认在用户目录的 `.codex/sessions`）并检查文件头，只解析匹配当前工作目录的会话正文。
- 对话树保存在内存，重启后从原始 JSONL 重建。暂停后恢复会跳过期间追加的消息，但重新打开源文件时仍可能回放。删除或截断源文件会影响恢复。
- Hook 在 `.mindgit/active.local` 记录会话 ID、路径、工作目录和随机标记，不保存提示词。手动输入与示例保存在明文 `mindgit.db`。请勿提交这些文件。手动选择 Codex Memory 时会单独读取本机记忆摘要。
- 当前版本只处理可识别的用户文本与助手最终回复，过滤工具输出和过程说明。助手回答挂在相应提问下。日志格式变化、超大单行或缺失内容可能导致漏读。屏幕共享时请留意浮窗中的原文。
- 目前支持 Windows 上的本地 Codex 对话。尚未接入 Claude Code 或 Antigravity。

</details>

<details>
<summary><strong>从源码构建和测试</strong></summary>

Windows、JDK 21+、PowerShell。构建脚本从本地 Maven 缓存或 Maven Central 获取 [锁定依赖](dependencies.lock) 并核验 SHA-256。请先审核脚本。预编译包无需此步骤。

```powershell
.\build.ps1
java --enable-native-access=ALL-UNNAMED -cp "out;lib/*" GrowthTest
java --enable-native-access=ALL-UNNAMED "-Dmindgit.sandbox=true" -cp "out;lib/*" ConversationsCheck
```

会话测试使用合成数据并短暂显示浮窗。[应用源码](src/) · [测试](test/) · [第三方声明](THIRD_PARTY_NOTICES.md)

</details>

---

**有一段对话分错了枝？** [提交反馈](https://github.com/burning-frappuccino/MindGit/issues/new)，附上脱敏后的两三句示例和你期望的分支就好，不必上传整份聊天记录。
