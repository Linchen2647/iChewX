# 測試

## 自動化（最後一次：2026-12-25）

```bash
./tools/prepare-linux.sh
./gradlew --offline clean test
./gradlew --offline clean build -PpersonalNative
```

| Suite | 測試 | 通過 | 涵蓋 |
|---|---:|---:|---|
| CompositionTest | 5 | 5 | X11 press/char/release replay、長按 Enter、Unicode 游標、拒絕寫入、原子設定與動畫選項 |
| NativeTest | 3 | 3 | ABI、UTF-8、真實候選與個人詞庫建立 |
| RaceTest | 7 | 7 | 零隱性請求、Tab/Enter 1 ms、同 tick、失效、逆序、換欄位、錯誤資料 |
| DecoderTest | 4 | 4 | loopback HTTP、無 retry、strict/bounded JSON、隱私與 Decisions |
| LexiconTest | 3 | 3 | SQLite persistence、排序、匯入匯出、敏感拒存、損毀降級 |
| OverlayGeometryTest | 8 | 8 | 四邊 clamp、上翻、窄窗直向、hitbox、換頁、GUI scale、長句、高度限制 |
| LatencyStatsTest | 2 | 2 | bounded ring、P50/P95/P99/max、空樣本與負值 clamp |
| PerformanceTest | 2 | 2 | 組字、layout、payload、snapshot、libchewing 可重複分布與 P99 guard |
| TextInputAdapterTest | 1 | 1 | 缺少 optional dependency／LinkageError fail closed |
| **私人 native 測試總計** | **35** | **35** | failures 0、errors 0、skipped 0 |
| **普通／公開 build** | **35** | **32 通過** | failures 0、errors 0、skipped 3（native ABI 2、native benchmark 1） |

測試報告在 `build/test-results/test/`。效能方法與結果見 `docs/PERFORMANCE.md`。自動測試使用 `CompletableFuture` 手動完成和 JDK `HttpServer`，不使用 sleep 斷言。

## 遊戲驗收

隔離目錄與匿名帳號 `LocalTest`；未修改 Prism、正式存檔、桌面 IME 或系統套件。

| 後端／組合 | 結果 | 實測 |
|---|---|---|
| Xvfb X11 + Loom | 通過 | 建立 `ime` 世界；真實 XTest `T s u 3 c l 3`；候選、滑鼠、數字、長按 Enter、F8、預覽、指令補全 |
| Xvfb X11 + 正式 remap JAR | 通過 | 乾淨 mods 只有 iChewX + Fabric API；自內附 cache 解出核心；兩次 Enter 送出「你好」 |
| Sway nested Wayland + 正式 JAR | 通過 | GLFW 回報 `Wayland`；`T s u 3 c l 3` 後兩次 Enter 送出「你好」 |
| Cage nested XWayland + 正式 JAR | 通過 | GLFW 回報 `X11`；同樣送出「你好」 |
| Cage/Weston headless Wayland | 失敗（環境） | compositor 缺 pointer constraints；Minecraft 於 GLFW `glfwSetInputMode` native crash；系統 GLFW 3.5.1 對照亦同 |
| Fcitx5 5.1.25 停用 + Sway | 通過 | iChewX 正常；無重複字元 |
| Fcitx5 Rime 啟用 + Sway | 部分 | Fcitx compositor protocol 在遊戲前攔截 `T`，遊戲未開聊天；需先切關或選系統直通 |

實際模型合成服務測試：本機 `127.0.0.1`，收到 **1** 次 `/v1/chat/completions`；Tab 後 Enter 顯示「已預約」，回覆後欄位填入一次、CHAT 送出 0；放開再按才可送。SQLite 唯一新增 `ㄨㄧㄑㄨㄎ → 我要去挖礦`。`/gamem` + Tab 被原版補成 `/gamemode` 且 HTTP 次數不增加。

證據：`docs/evidence/local.png`、`waiting.png`、`reserved.png`、`decoded.png`、`command.png`、`mouse.png`、`selection.png`、`preview.png`。都是實際遊戲擷取，非生成圖。

## 尚待真人／外部環境

- Prism 正式登入、多人伺服器簽章流程、Alt+Tab 和 240 Hz 長時間操作。
- 鐵砧、創造搜尋、世界／伺服器名稱、告示牌、書與羽毛筆每一欄的互動驗收；Adapter 已編譯但不能宣稱全通過。
- GUI Scale 1、3、4、Auto，720p／1080p／1440p、替代字型資源包完整實機矩陣；窄視窗、邊界、長句與 hitbox 已由純 geometry tests 覆蓋。
- Sodium、Iris、Voxy、光影、Mod Menu 及規格列出的其他模組；目前只編譯 Mod Menu API，沒有把它放入乾淨 runtime。
- 真實 OpenAI-compatible 與 Decisions 端點（避免在無授權情況計費）；只依 2026-12-24 官方 Decisions 文件實作並用假服務驗證格式。
- Heap/native/RSS 基準、P99 與網路 P50/P95；設定診斷目前只顯示最近一次 key/first-frame/API 樣本，不宣稱達成統計目標。
