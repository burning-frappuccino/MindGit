<p align="center">
  <a href="./README.md">简体中文</a>　·　<strong>English</strong>
</p>

<p align="center">
  <img src="./docs/assets/mindgit-en.gif" width="100%" alt="MindGit: One chat, one tree. Explore an expense tracker conversation, collapse it to a dot, then open a recent message.">
</p>

<p align="center">
  <strong>Explore each Codex conversation as its own tree. Open a branch to read the original exchange.</strong>
</p>

<p align="center">
  <a href="https://github.com/burning-frappuccino/MindGit/releases/download/v0.1.0/MindGit-v0.1.0-windows.zip"><strong>↓ Download for Windows</strong></a>　 · 　<a href="https://github.com/burning-frappuccino/MindGit/releases/tag/v0.1.0">v0.1.0 pre-release</a>　 · 　<a href="https://github.com/burning-frappuccino/MindGit/issues">Feedback</a>
</p>

## Why did we choose SQLite again?

You and Codex have been building an expense tracker. The conversation has moved on to budget alerts and CSV exports. A few days later, you need to remember **why you chose local storage**.

In the demo, open **Engineering → Storage** to find the answer:

> Keep the first version offline. Use SQLite so people can log an expense even without a connection.

MindGit is a small Windows desktop overlay. It stays out of the way as a green dot until you need it. Start a new conversation for a fresh tree, or switch back to revisit an earlier decision. **No extra model, API key, or shared knowledge base required.**

<sub>The demo uses real UI components with sample messages and predefined topic paths. Automatic grouping uses keyword rules. The current interface is primarily in Chinese.</sub>

## Try it without connecting a real chat

1. Install **Java 21 or newer on Windows**. Download the Windows ZIP above and extract it to a writable directory.
2. Double-click **`run.cmd`**. Click the green dot on the right of your screen to see three recent memories. Select an excerpt to read the original message.
3. Choose **查看记忆树** to open the tree. To try your own conversation, right-click a node to show the toolbar, open the folder menu, select **连接 Codex 对话**, and choose a local session `.jsonl` file.

| Goal | Action |
| :--- | :--- |
| Find a message | Press `Ctrl + F` in the tree and click a node label to see its source |
| Focus on a branch | Click its dot to collapse or expand it. Drag to pan and scroll to zoom |
| Get back to work | Press `Esc` to step back or click the root dot to collapse |
| Pause or quit | Pause at the bottom left of the preview. Right-click the green dot to quit |

## Follow conversations in a project

For one chat, the file picker is enough. For project discovery, quit MindGit and place the extracted files in the **project root**. Start with an empty project to avoid overwriting existing files.

| Mode | How to start | What switches the tree |
| :--- | :--- | :--- |
| Discovery | Run `.\run.cmd --follow` from the project root | New sessions in this directory. Right-click the green dot → **对话树** to revisit an older chat |
| Follow on send | Install Node.js, then double-click `follow.cmd` | Submitting a prompt in a trusted project. Changing tabs alone may not trigger a switch |

<details>
<summary><strong>Enable or remove the Codex hook</strong></summary>

Review the [hook script](hooks/focus.cjs) and [configuration](hooks/hooks.json) first. The launcher creates `.codex/hooks.json` in this project and stops if a different configuration exists. Review and trust the hook in Codex. In the CLI, use `/hooks`. See [Codex Hooks](https://developers.openai.com/codex/hooks).

Codex must provide a transcript path and the working directory must match the project root. To disable the integration, quit MindGit, remove only its hook entries, and optionally delete `.mindgit/active.local`.

</details>

<details>
<summary><strong>Privacy and limitations</strong></summary>

- Single-file mode reads the selected transcript. Discovery scans file headers under `CODEX_HOME/sessions` (by default `.codex/sessions` under your home directory). It reads conversation bodies only for matching working directories.
- Trees live in memory. Restarting rebuilds them from the original JSONL files. Resuming skips messages added while paused, but reopening a transcript may replay them. Deleted or truncated logs limit recovery.
- The hook writes a session ID, paths and a nonce to `.mindgit/active.local`, not your prompt. Manual entries and samples use a plaintext `mindgit.db`. Do not commit these files. Selecting Codex Memory separately reads the local memory summary.
- Recognized user messages and final answers are included. Tool output and progress updates are filtered out. Answers stay with their prompts. Format changes, missing data or oversized lines can cause omissions. The overlay may be visible during screen sharing.
- This release targets local Codex sessions on Windows. Claude Code and Antigravity are not integrated.

</details>

<details>
<summary><strong>Build and test from source</strong></summary>

Use Windows, JDK 21+ and PowerShell. Review the build script before running it. It resolves [pinned dependencies](dependencies.lock) from the local Maven cache or Maven Central and checks their SHA-256 hashes. The prebuilt ZIP skips this step.

```powershell
.\build.ps1
java --enable-native-access=ALL-UNNAMED -cp "out;lib/*" GrowthTest
java --enable-native-access=ALL-UNNAMED "-Dmindgit.sandbox=true" -cp "out;lib/*" ConversationsCheck
```

The session test uses synthetic data and briefly displays the desktop overlay. [Source](src/) · [Tests](test/) · [Third-party notices](THIRD_PARTY_NOTICES.md)

</details>

---

**Did a message land on the wrong branch?** [Open an issue](https://github.com/burning-frappuccino/MindGit/issues/new) with a short, anonymized example and the branch you expected. Please leave private transcripts out.
