# Changelog

## 0.1.0-dev — 2026-12-25

### Added
- Minecraft 1.21.11 Fabric 基線與 Linux x86_64 私人測試 JAR。
- libchewing 0.13.1 JNA 薄橋接、大千原始緩衝、聊天／原版欄位／書本／告示牌 Adapter。
- Mint／Vanilla 等主題的候選框與八分頁原版設定畫面。
- 明確 Tab 生成、Enter 預約、OpenAI-compatible Chat Completions、OpenAI Decisions 重排和匿名公開 History。
- SQLite 個人詞庫、無痕、匯出匯入、固定與時間衰減。
- 21 項無 sleep 自動測試和 X11、XWayland、Wayland 遊戲驗收證據。

### Known limitations
- 尚未完成公開散布授權稽核，不是公開 release。
- Fcitx5 在 compositor 層啟用時可先截走 `T`；需關閉 Fcitx5 或使用系統直通。無可靠跨桌面的強制關閉機制。
- 告示牌／書本 Adapter、多人伺服器、Sodium/Iris/Voxy/光影及除 loopback 外的遠端供應商尚未真人完整驗收。
- 原生 Wayland 需 compositor 支援 relative pointer／pointer constraints；缺少時 Minecraft GLFW 本身會 native crash。

### M5 compatibility and polish
- Candidate overlay now shares pure GUI-pixel geometry with hit testing: lighter border, fixed keycaps, hover/pressed/selected states, edge clamp, editor avoidance, dynamic page reduction, vertical fallback and long-text wrapping.
- Settings now has selected-tab underlines, clear-search control, bounded `− / value / +`, draft indicator, explicit discard/keep-editing controls, backend tooltip and isolated shared-renderer live preview.
- Added animation/reduced-motion options and resource-reload invalidation without animation threads.
- Hardened optional Adapter registration with unregister and fail-closed provider isolation.
- Added geometry, latency, performance and missing-optional-integration tests; documented M5 performance, UI, Adapter API and JAR composition.
- Prepared public source-only distribution; no tag, Release, private native, dictionary, binary or license grant.
