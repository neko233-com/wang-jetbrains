# Wang for Rider and IntelliJ IDEA

Rider first. Target: IntelliJ Platform 262+ with TextMate Bundles enabled.
Install the **wang-jetbrains** ZIP using Settings → Plugins → ⚙ → Install Plugin from Disk.
Do not unpack it. Set `WANG_CLI` to the absolute path of the matching Wang executable or add it to PATH before starting the IDE.

Open a .wang file and use Tools, the editor context menu, or Find Action:

- **Format Wang File** runs `wang format` on a temporary snapshot.
- **Wang: Go to Definition** and **Wang: Find Usages in File** use the CLI's AST index.
- **Wang: Rename Local** updates a parameter, loop variable or local and its bound uses as one undoable change.

These are independent actions, not native ReSharper commands. Bind shortcuts under Keymap. Requires a CLI with `wang editor --help`. No cross-file rename or LSP.
Build from the [Wang parent checkout](https://github.com/neko233-com/wang/blob/main/docs/editor-plugins.md), which supplies the shared grammar, CLI, tests and version. MIT.
