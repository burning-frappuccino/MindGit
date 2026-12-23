# MindGit

**一段对话，一棵树。** MindGit 是 Windows 上的轻量桌面浮窗，把 Codex 对话整理成可以展开和追溯的主题树。不同会话不共享记忆，无需额外模型或 API Key。

[下载 Windows 预发布版](https://github.com/burning-frappuccino/MindGit/releases/tag/v0.1.0)

## 快速开始

1. 安装 Java 21 或更高版本，设置 JAVA_HOME 或将 Java 加入 PATH。解压发布包到一个可写的目录。
2. 双击 **run.cmd** 试用示例。屏幕右侧的绿色光点就是 MindGit，点击查看最近三条，点摘句读原文，点「查看记忆树」展开全图。
3. 在全图右键节点打开工具栏 → 文件夹 → 连接 Codex 对话，选中一个本地会话 JSONL。无需安装 Hook。
4. 拖动移动，滚轮缩放，Ctrl+F 搜索，Esc 收起。右键绿点可暂停采集或退出。

## 自动跟随项目

先退出已运行的实例。**把解压目录中的文件放到要跟随的项目根目录**，不要覆盖已有的同名文件。建议先在空项目中试用。

- 运行 `run.cmd --follow`：不安装 Hook。按会话头中的工作目录筛选新建的本地 Codex 对话；右键绿点 → 对话树可手动切换。
- 双击 **follow.cmd**：需 Node.js，安装项目级 UserPromptSubmit Hook 并启动跟随。已有不同配置时不会覆盖。请先检查 `hooks/focus.cjs` 和 `hooks/hooks.json`，在 Codex 中按提示信任；CLI 可通过 `/hooks` 审核。[Codex Hooks 文档](https://developers.openai.com/codex/hooks)
- Hook 收到用户消息后更新本项目的会话标记。只切换标签页不一定触发。工作目录必须与项目根目录一致。切回旧会话时重新读取其日志并补充遗漏的消息。
- 停用时退出程序，并移除本程序创建的 Hook 或合并配置中的对应条目。不要删除其他插件的配置。

## 数据边界与限制

- 自动跟随会枚举 CODEX_HOME（默认用户目录下的 .codex）中 sessions 文件的头部元数据，仅解析匹配当前工作目录的对话正文。会话树在内存中；重启后依赖源 JSONL 重建。暂停后恢复会跳过期间的追加内容，重新打开源文件时仍可能重放。
- Hook 只在 `.mindgit/active.local` 写入会话 ID、路径、工作目录和随机标记，不保存提示词。本地手工输入及示例保存在明文 mindgit.db。请勿提交这些文件。手动选择 Codex Memory 时单独读取本机记忆摘要。
- 当前为关键词规则版，只处理可识别的用户输入和助手最终答案，未接入 Claude Code 或 Antigravity。助手回答附在对应提问下，不从回答举例自动创建新分支。日志格式变化、缺失或超大单行可能导致漏读。桌面浮窗可能在屏幕共享中可见。

## 从源码构建

Windows + JDK 21+ + PowerShell。运行 `./build.ps1`，从本地 Maven 缓存或 Maven Central 获取锁定的依赖并校验 SHA-256。首次构建需要允许执行已审核的本地脚本。预编译发布包不需要此步骤。

```powershell
.\build.ps1
java --enable-native-access=ALL-UNNAMED -cp "out;lib/*" GrowthTest
java --enable-native-access=ALL-UNNAMED "-Dmindgit.sandbox=true" -cp "out;lib/*" ConversationsCheck
```

桌面验证程序会短暂显示测试浮窗。项目目录：src 为应用，test 为单元及界面测试，sandbox 中仅发布合成会话测试，hooks 为可选适配器。依赖详见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。

