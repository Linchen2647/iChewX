# 相容性矩陣

目標：Minecraft 1.21.11、Java 21、Fabric Loader 0.20.1、Fabric API 0.141.6+1.21.11、Arch Linux x86_64。

| 元件 | 版本 | 狀態 | 備註 |
|---|---|---|---|
| Minecraft/Fabric 最小組合 | 1.21.11 / 0.20.1 | 通過 | X11、XWayland、Sway Wayland；正式 remap JAR |
| Java | Microsoft OpenJDK 21.0.7 | 通過 | Prism 既有 runtime，沒有安裝系統套件 |
| libchewing | Arch 0.13.1-1 | 通過（私人） | JNA 5.17.0；單 client thread owner；hash cache；公開散布待稽核 |
| SQLite JDBC | 3.50.3.0 | 通過 | nested JAR；資料庫 I/O 單背景 owner |
| Mod Menu | 17.0.1 | 編譯通過、runtime 未測 | 選配；缺少時 F8 仍可進設定 |
| Fcitx5 / Rime | 5.1.25 / 5.1.17 | 部分 | 停用通過；Wayland compositor IM 啟用會先截普通鍵。無法安全全域關閉 |
| Sodium / Iris / Voxy / 光影 | — | 未測 | 只使用原版 Screen、DrawContext、TextRenderer；仍需實機矩陣 |
| 其他文字框／模組 | — | 未測 | 可註冊最小 `TextInputAdapter`；第三方 Adapter 限離線 |
| Windows/macOS/Linux arm64 | — | 不支援 | 會原版直通並顯示平台錯誤 |

## GLFW 後端辨識

設定相容性頁使用執行中的 `glfwGetPlatform()`，不是 `$XDG_SESSION_TYPE`。測得 nested Sway 為 Wayland、Cage XWayland 和 Xvfb 為 X11。

原生 Wayland 必須有 relative-pointer 與 pointer-constraints。缺少時，Minecraft 1.21.11 隨附的 GLFW 3.4.0，以及 Arch GLFW 3.5.1 對照，都在 `glfwSetInputMode` 進入 libwayland native crash；iChewX 尚未處理任何鍵盤事件。這是 compositor 能力限制，不能在 JVM 捕捉後安全降級；Prism 可先選 XWayland。

## 外部輸入法

iChewX 不修改全域 Fcitx5。建議遊戲中把 Fcitx5 切到英文／停用，使用內建注音；需要 Fcitx5 時在 iChewX 選「系統輸入法直通」。在 Wayland compositor-level input-method protocol 下，Fcitx5 可能先於 GLFW 取得 `T`，模組無法保證攔截或自動切換；這會顯示為聊天未開啟，而非重複上屏。

## M5 原版文字編輯器矩陣

狀態不以「成功啟動」冒充輸入驗收。所有 Adapter 都保留原 widget validator、selection replacement 與 ticket identity；不直接發封包。

| 畫面 | 實作 | M5 狀態 | 備註 |
|---|---|---|---|
| ChatScreen | TextFieldWidget | PASS | 真實注音、候選、滑鼠、命令補全、Enter safety、mock AI |
| Command Suggestions | Chat adapter + vanilla priority | PASS | `/gamem` + Tab 原版補全；HTTP 0 |
| 鐵砧 | focused TextFieldWidget | NOT TESTED | 已編譯，缺 M5 真人互動矩陣 |
| 創造搜尋 | active TextFieldWidget 探測 | NOT TESTED | 已編譯，缺 M5 真人互動矩陣 |
| 世界／伺服器名稱 | focused TextFieldWidget | NOT TESTED | 已編譯，缺 M5 真人互動矩陣 |
| 一般／懸掛告示牌 | Sign SelectionManager | NOT TESTED | 共用 AbstractSignEditScreen accessor；長度仍由原 manager 決定 |
| 書與羽毛筆內文 | EditBox | NOT TESTED | 支援 selection/current line；翻頁／標題未完整驗收 |
| 指令方塊 | 無 | UNAVAILABLE | 目前預設不攔截，避免與 command suggestor／封包流程衝突 |
| 其他多行／自訂 editor | optional TextInputAdapter | PARTIAL | API 與 fail-closed test 完成；需各模組 provider |

## M5 第三方模組版本可用性（2026-12-25）

版本是 Modrinth metadata 查詢結果，不代表已下載或實測。此輪沒有把第三方 JAR、shader 或資源包加入倉庫。

| 優先 | 項目 | 1.21.11 Fabric metadata | Runtime 輸入驗收 |
|---|---|---|---|
| P0 | Mod Menu | 17.1.0-beta.2；另以 17.0.1 API compile-only | PARTIAL（compile only） |
| P0 | Sodium / Iris / Voxy | 0.8.15 / 1.10.8 / 0.2.16-beta | NOT TESTED |
| P0 | Tweakeroo / MaLiLib / Cloth Config | 0.27.16 / 0.27.21 / 21.11.169 | NOT TESTED |
| P0 | Complementary Unbound / Euphoria | shader/resource，未帶入測試 | UNAVAILABLE |
| P1 | REI / JEI | 21.11.816 / 27.55.0.122 | NOT TESTED |
| P1 | EMI | 無 1.21.11 Fabric metadata | UNAVAILABLE |
| P1 | Chat Heads / Chat Patches / Reese's | 1.3.3 / 8.0.0 / 2.2.9 | NOT TESTED |
| P1 | Xaero's Minimap | 搜尋結果未可靠辨認官方 1.21.11 項目 | UNAVAILABLE |
| P2 | Axiom / Replay Mod | 6.2.1 / 2.6.28 | NOT TESTED |
| P2 | FTB Library / LibGui | 未可靠找到 1.21.11 Fabric 主項目 | UNAVAILABLE |
| IME | IMBlocker / Fcitx5 Enhancer / NeoCocoa / caramelChat | 6.2.4 / 0.2.5+hotfix.6 / 1.0.1 / 1.2.2 | NOT TESTED；與 iChewX 分開使用 |
| IME | InlineIME | 無 1.21.11 Fabric metadata | UNAVAILABLE |

第三方 API 不直接引用這些模組類別；未安裝時正常啟動。Provider registry 對 `RuntimeException` 與 optional `LinkageError` fail closed，並可 unregister。詳見 `docs/ADAPTER_API.md`。

## M5 Wayland / Fcitx5 匿名事件序列

- Fcitx5 停用／未執行：XTest `T` → GLFW key → ChatScreen → char → iChewX；**PASS**，無重複輸入。
- Sway Wayland + Rime compositor IM 啟用：`T` → compositor input-method → Fcitx5；GLFW/ChatScreen 沒收到開啟鍵；**PARTIAL**。
- iChewX 無法回復從未送達 GLFW 的事件。沒有實作自動 D-Bus 切換：跨 compositor 的 owner/state/lifecycle 與其他視窗手動切換無法安全保證。使用者可停用 Fcitx5 或切「系統輸入法直通」。
- KDE Plasma Wayland 實體 session：**UNAVAILABLE**；沒有修改正式桌面、Fcitx5 或 Prism。
