# 上游參考（核對日期 2026-12-24）

- Fabric developer versions: https://fabricmc.net/develop/ — Minecraft 1.21.11；Loader 0.20.1；Fabric API 0.141.6+1.21.11；Loom 1.17.2。
- Yarn Keyboard: https://maven.fabricmc.net/docs/yarn-1.21.11+build.4/net/minecraft/client/Keyboard.html — 專案一致使用較新的 build.6；以本機 remap JAR 的 `Keyboard.onKey/onChar`、`ChatScreen.keyPressed`、`TextFieldWidget` 位元碼核對 descriptor。
- GLFW input: https://www.glfw.org/docs/latest/input_guide.html — 分離 key／char／release，實際後端使用 `glfwGetPlatform()`。
- Mod Menu: https://github.com/TerraformersMC/ModMenu — API 17.0.1 compile-only；選配 entrypoint。
- libchewing: https://codeberg.org/chewing/libchewing/src/tag/v0.13.1 — `chewing_new3`、borrowed `*_static` strings、`chewing_delete`；LGPL-2.1-or-later，詳細見 notices。
- libchewing-data pinned submodule: https://codeberg.org/chewing/libchewing-data/src/commit/bfba418ea8a4bd2fe10b9bf80b4bf81ec01af5f4 — 公開散布條款尚待確認。
- OpenAI Decisions: https://developers.openai.com/api/docs/guides/decisions — 2026-12-24 文件為 `POST /v1/decisions`、僅 `gpt-6-luna`、choice 需提供 value/description，答案含 choice 與各 value probability；不假設一般 compatible endpoint 支援。
- IMBlocker behavior reference: https://modrinth.com/mod/imblocker-original — 僅參考責任邊界，未複製程式碼、名稱或資產。
- SQLite JDBC 3.50.3.0: https://github.com/xerial/sqlite-jdbc/releases/tag/3.50.3.0 — nested runtime dependency。
